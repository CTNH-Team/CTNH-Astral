package com.ctnh.ctnhastral.common.event;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.common.entity.RocketContraptionEntity;
import com.ctnh.ctnhastral.common.machine.multiblock.RocketAssemblyPlatformMachine;
import com.ctnh.ctnhastral.common.network.CANetwork;
import com.ctnh.ctnhastral.common.network.S2COpenCelestialScreenPacket;
import com.ctnh.ctnhastral.common.space.RocketPhysics;
import com.ctnh.ctnhastral.common.universe.CACelestialBodies;
import com.ctnh.ctnhastral.common.universe.CelestialBody;
import com.ctnh.ctnhastral.common.universe.CelestialEntityTeleporter;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 星图选择后的服务器传送逻辑。
 * 参考 Galacticraft 1.21.1 的 {@code PlanetTeleportPayload} 处理：
 * 校验目标天体、火箭等级，再执行传送（乘员随火箭一同转移）。
 */
@Mod.EventBusSubscriber(modid = CTNHAstral.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CelestialTravelHandler {

    private static final Map<UUID, TravelSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Set<UUID> IN_FLIGHT = ConcurrentHashMap.newKeySet();

    @Key("message.ctnhastral.rocket.insufficient_transfer_fuel")
    @EN("Not enough fuel for the transfer: need %s mB (Δv %s m/s), only %s mB left")
    @CN("燃料不足，无法完成转移：需要 %s mB（Δv %s m/s），当前只剩 %s mB")
    public static Lang insufficientTransferFuel;

    private CelestialTravelHandler() {}

    public static void openScreen(ServerPlayer player, ResourceLocation fromBodyId, UUID rocketId) {
        if (player == null || rocketId == null) {
            return;
        }
        ResourceKey<Level> origin = player.serverLevel().dimension();
        SESSIONS.put(player.getUUID(), new TravelSession(origin, fromBodyId, rocketId));
        sendDestinations(player, SESSIONS.get(player.getUUID()));
    }

    private static void sendDestinations(ServerPlayer player, TravelSession session) {
        RocketContraptionEntity rocket = RocketContraptionEntity.findVehicle(player);
        if (rocket == null || !rocket.getUUID().equals(session.rocketId())) return;
        Map<ResourceLocation, Long> costs = new java.util.HashMap<>();
        CelestialBody origin = CACelestialBodies.get(session.fromBodyId());
        for (CelestialBody target : CACelestialBodies.all()) {
            if (!target.isTravelTarget() || player.server.getLevel(target.world()) == null) continue;
            // 返回本星球是随时可用的退路，不要求额外携带转移燃料。
            long cost = target.id().equals(session.fromBodyId()) ? 0L :
                    rocket.requiredFuelMb(RocketPhysics.transferDeltaV(origin, target),
                            RocketPhysics.landingDeltaV(target));
            costs.put(target.id(), cost);
        }
        CANetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2COpenCelestialScreenPacket(session.fromBodyId(), rocket.getRocketRemainingFuel(), costs, false));
    }

    private static void completeScreen(ServerPlayer player, TravelSession session) {
        SESSIONS.remove(player.getUUID());
        IN_FLIGHT.remove(player.getUUID());
        CANetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2COpenCelestialScreenPacket(session.fromBodyId(), 0L, Map.of(), true));
    }

    public static void travel(ServerPlayer player, ResourceLocation bodyId) {
        if (player == null) {
            return;
        }
        TravelSession session = SESSIONS.get(player.getUUID());
        if (!isSessionValid(player, session)) {
            player.displayClientMessage(Component.translatable("message.ctnhastral.invalid_destination"), true);
            return;
        }
        CelestialBody target = CACelestialBodies.get(bodyId);
        if (target == null || !target.isTravelTarget()) {
            player.displayClientMessage(Component.translatable("message.ctnhastral.invalid_destination"), true);
            return;
        }
        ServerLevel destination = player.server.getLevel(target.world());
        if (destination == null) return;

        RocketContraptionEntity rocket = RocketAssemblyPlatformMachine.findRocketVehicle(player);
        if (rocket == null || !rocket.getUUID().equals(session.rocketId())) {
            player.displayClientMessage(Component.translatable("message.ctnhastral.invalid_destination"), true);
            return;
        }

        if (rocket.isRocketLaunching() || rocket.isLanding()) return;
        if (target.id().equals(session.fromBodyId()) && destination == player.serverLevel()) {
            RocketDimensionTravelHandler.landOnCurrentPlanet(player, rocket);
            completeScreen(player, session);
            return;
        }
        if (destination == player.serverLevel()) return;

        // 不做等级硬限制：能不能去完全由"转移 + 降落"的 Δv 需求与手头燃料决定

        // 转移段 + 降落段：按距离（霍曼转移）与目标重力消耗燃料，燃料不足直接拒绝起飞
        CelestialBody origin = CACelestialBodies.get(session.fromBodyId());
        double transferDeltaV = RocketPhysics.transferDeltaV(origin, target);
        double landingDeltaV = RocketPhysics.landingDeltaV(target);
        long required = rocket.requiredFuelMb(transferDeltaV, landingDeltaV);
        long available = rocket.getRocketRemainingFuel();
        if (required < 0L || required > available) {
            player.displayClientMessage(insufficientTransferFuel.translate(
                    required < 0L ? "∞" : required,
                    (long) Math.ceil(transferDeltaV + landingDeltaV),
                    available), true);
            sendDestinations(player, session);
            return;
        }
        if (!IN_FLIGHT.add(player.getUUID())) {
            return;
        }
        rocket.drainRocketFuel(required);
        rocket.setContraptionMotion(Vec3.ZERO);
        // 必须带上天体传送器：原版 PortalForcer 对天体维度返回 null 落点，
        // 维度切换会在移出原维度之后中止，玩家被留在没有地形的空维里。
        // 同时触发 EntityTravelToDimensionEvent / PlayerChangedDimensionEvent，
        // RocketDimensionTravelHandler 会携带火箭与落地平台完成转移。
        if (player.changeDimension(destination, CelestialEntityTeleporter.of(target)) == null) {
            rocket.setRocketRemainingFuel(available);
            IN_FLIGHT.remove(player.getUUID());
            sendDestinations(player, session);
        } else {
            completeScreen(player, session);
        }
    }

    private static boolean isSessionValid(ServerPlayer player, TravelSession session) {
        return session != null &&
                !IN_FLIGHT.contains(player.getUUID()) &&
                player.serverLevel().dimension().equals(session.originDimension()) &&
                RocketContraptionEntity.findVehicle(player) != null &&
                RocketContraptionEntity.findVehicle(player).getUUID().equals(session.rocketId());
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SESSIONS.remove(player.getUUID());
            IN_FLIGHT.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
        IN_FLIGHT.remove(event.getEntity().getUUID());
    }

    private record TravelSession(ResourceKey<Level> originDimension, ResourceLocation fromBodyId,
                                 UUID rocketId) {}
}
