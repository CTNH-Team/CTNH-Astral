package com.ctnh.ctnhastral.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** 服务端提供星图可达性；只有旅行成功后才关闭界面。 */
public record S2COpenCelestialScreenPacket(ResourceLocation fromBodyId, long availableFuel,
                                           Map<ResourceLocation, Long> fuelCosts, boolean completed) {

    public static void encode(S2COpenCelestialScreenPacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.fromBodyId());
        buf.writeLong(msg.availableFuel());
        buf.writeMap(msg.fuelCosts(), FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeLong);
        buf.writeBoolean(msg.completed());
    }

    public static S2COpenCelestialScreenPacket decode(FriendlyByteBuf buf) {
        ResourceLocation origin = buf.readResourceLocation();
        long available = buf.readLong();
        Map<ResourceLocation, Long> costs = buf.readMap(HashMap::new,
                FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readLong);
        return new S2COpenCelestialScreenPacket(origin, available, costs, buf.readBoolean());
    }

    public static void handle(S2COpenCelestialScreenPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.ctnh.ctnhastral.client.gui.screen.CelestialSelectionScreen.receive(msg)));
        context.setPacketHandled(true);
    }
}
