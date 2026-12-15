package com.ctnh.ctnhastral.common.machine.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;

import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import com.ctnh.ctnhastral.common.blockentity.RocketFuelTankBlockEntity;
import com.ctnh.ctnhastral.common.entity.RocketContraptionEntity;
import com.ctnh.ctnhastral.common.space.RocketFuelTypes;
import com.ctnh.ctnhastral.common.space.RocketPhysics;
import com.ctnh.ctnhastral.registry.CARocketBlocks;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.mo_guang.ctpp.api.pattern.StaticBlockPattern;
import com.mo_guang.ctpp.dynamicPart.rotation.IContraptionMultiblock;
import com.mo_guang.ctpp.dynamicPart.rotation.SimpleRotatingContraption;
import com.mo_guang.ctpp.dynamicPart.rotation.SimpleRotatingContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RocketAssemblyPlatformMachine extends WorkableMultiblockMachine
                                           implements IDisplayUIMachine,
                                           IContraptionMultiblock<SimpleRotatingContraptionEntity> {

    private static final String ACTION_ASSEMBLE = "ctnhastral:assemble_rocket";
    private static final String ACTION_DISASSEMBLE = "ctnhastral:disassemble_rocket";
    private static final String ACTION_CLEAR = "ctnhastral:clear_rocket";
    private static final String TAG_THRUST = "RocketThrust";
    private static final String TAG_FUEL_CAPACITY = "RocketFuelCapacity";
    private static final String TAG_LAUNCHING = "RocketLaunching";
    private static final String TAG_LAUNCH_TICKS = "RocketLaunchTicks";
    private static final String TAG_REMAINING_FUEL = "RocketRemainingFuel";
    private static final String TAG_FUEL_NAME = "RocketFuelName";
    private static final String TAG_FUEL_MASS = "RocketFuelMass";
    private static final String TAG_DELTA_V = "RocketDeltaV";
    private static final String TAG_FUEL_TIER = "RocketFuelTier";
    private static final int PLATFORM_LOOKUP_RADIUS = 8;
    private static final int ROCKET_SEARCH_HEIGHT = 256;
    private static final int DOCKED_ROCKET_HEIGHT = 32;
    private static final Direction[] ROCKET_SEARCH_DIRECTIONS = Direction.values();
    private static final TagKey<Block> CREATE_SEATS = TagKey.create(BuiltInRegistries.BLOCK.key(),
            ResourceLocation.tryParse("create:seats"));

    @Getter
    @Setter
    private List<SimpleRotatingContraptionEntity> contraptionEntity = new ArrayList<>();

    // rocket state is persisted through LDLib managed fields (same NBT keys as before), so value
    // changes drive both the dirty flag and the save by themselves; no manual markDirty() needed
    @Persisted(key = TAG_THRUST)
    private int rocketThrust;
    @Persisted(key = TAG_FUEL_CAPACITY)
    private long rocketFuelCapacity;
    @Persisted(key = TAG_REMAINING_FUEL)
    private long rocketRemainingFuel;
    @Persisted(key = TAG_FUEL_NAME)
    private String rocketFuelName = "";
    @Persisted(key = TAG_FUEL_MASS)
    private double rocketFuelMassKg;
    @Persisted(key = TAG_DELTA_V)
    private double rocketDeltaVBudget;
    @Persisted(key = TAG_FUEL_TIER)
    private int rocketFuelTier;
    @Persisted(key = TAG_LAUNCHING)
    private boolean launching;
    @Persisted(key = TAG_LAUNCH_TICKS)
    private int launchTicks;
    private BlockPos rocketPivotPos;
    private TickableSubscription rocketTickSubscription;
    private List<BlockPos> rocketAssemblyCandidatePositions = new ArrayList<>();
    private Set<Long> rocketAssemblyCandidateLookup = new HashSet<>();
    private BlockPos rocketAssemblyMinPos;
    private BlockPos rocketAssemblyMaxPos;

    public RocketAssemblyPlatformMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        if (!(self().getLevel() instanceof TrackedDummyWorld) && !self().getLevel().isClientSide) {
            cacheRocketAssemblyArea();
            refreshRocketEntityReference();
            ensureRocketTickSubscription();
        }
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        RocketContraptionEntity entity = findRocketAbovePlatform();
        if (entity != null && isEntityOnPlatform(entity)) {
            disassembleWithFuelRestore(entity);
        }
        clearRocketData();
        clearRocketAssemblyArea();
        if (rocketTickSubscription != null) {
            unsubscribe(rocketTickSubscription);
            rocketTickSubscription = null;
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (self().getLevel() == null || self().getLevel().isClientSide ||
                self().getLevel() instanceof TrackedDummyWorld) {
            return;
        }
        if (isFormed()) {
            if (rocketAssemblyCandidatePositions.isEmpty()) {
                cacheRocketAssemblyArea();
            }
            refreshRocketEntityReference();
            ensureRocketTickSubscription();
        }
    }

    @Key("gui.ctnhastral.rocket.clear")
    @EN("Clear Rocket")
    @CN("清除火箭")
    public static Lang clear;

    @Override
    public void addDisplayText(List<Component> textList) {
        IDisplayUIMachine.super.addDisplayText(textList);
        if (!isFormed()) return;

        findAndReattachEntities();
        RocketContraptionEntity entity = getAttachedRocketEntity();
        textList.add(Component.literal("火箭推力: " + rocketThrust).withStyle(ChatFormatting.AQUA));
        textList.add(Component.literal("燃料容量: " + rocketFuelCapacity + " mB").withStyle(ChatFormatting.AQUA));
        textList.add(Component.literal("剩余燃料: " + rocketRemainingFuel + " mB").withStyle(ChatFormatting.AQUA));
        if (!rocketFuelName.isEmpty()) {
            textList.add(Component.literal("燃料类型: " + rocketFuelName + "（" + rocketFuelTier + " 级）")
                    .withStyle(ChatFormatting.AQUA));
            textList.add(Component.literal(String.format("燃料质量: %.1f t / Δv 预算: %.0f m/s",
                    rocketFuelMassKg / 1000.0D, rocketDeltaVBudget)).withStyle(ChatFormatting.AQUA));
        }
        if (!hasAssembledRocket()) {
            textList.add(Component.literal("状态: 未组装").withStyle(ChatFormatting.GRAY));
            textList.add(ComponentPanelWidget.withButton(Component.literal("[组装火箭]"), ACTION_ASSEMBLE));
        } else {
            textList.add(Component.literal(launching ? "状态: 发射中" : "状态: 已组装").withStyle(ChatFormatting.GREEN));
            var buttons = Component.empty();
            buttons.append(ComponentPanelWidget.withButton(Component.literal("[解组装]"), ACTION_DISASSEMBLE));
            buttons.append(" ");
            buttons.append(ComponentPanelWidget.withButton(clear.translate(), ACTION_CLEAR));
            textList.add(buttons);
        }
    }

    @Override
    public void handleDisplayClick(String componentData, ClickData clickData) {
        if (clickData.isRemote) return;
        switch (componentData) {
            case ACTION_ASSEMBLE -> assembleRocket();
            case ACTION_DISASSEMBLE -> disassembleRocket();
            case ACTION_CLEAR -> clearRocket();
            default -> {}
        }
    }

    @Override
    public void loadCustomPersistedData(@NotNull CompoundTag tag) {
        super.loadCustomPersistedData(tag);
        // legacy saves (written before the fuel field existed) start with a full tank
        if (!tag.contains(TAG_REMAINING_FUEL)) rocketRemainingFuel = rocketFuelCapacity;
        contraptionEntity = new ArrayList<>();
        rocketPivotPos = null;
    }

    @Override
    public java.util.Map<Integer, SimpleRotatingContraptionEntity> assemble(BlockPos pivot) {
        if (self().getLevel() instanceof TrackedDummyWorld) return null;
        if (self().getLevel().isClientSide) return null;
        List<BlockPos> rocketBlocks = collectRocketBlocksForAssembly();
        if (rocketBlocks.isEmpty()) return Map.of();

        // 先量出结构：干重、发动机效率、气罐里的燃料类型；混装不同燃料时拒绝组装
        RocketSpec spec = inspectRocket(rocketBlocks);
        if (spec.error() != null) {
            notifyNearby(Component.literal(spec.error()));
            return Map.of();
        }
        // 储罐会随方块一起离开世界，先把里面的燃料抽出来交给火箭实体，保证「火箭燃料 == 所有储罐燃料之和」
        long storedFuel = RocketFuelTankBlockEntity.drainAll(self().getLevel(), rocketBlocks);

        SimpleRotatingContraption contraption = new SimpleRotatingContraption(rocketBlocks, pivot);
        contraption.assemble(self().getLevel(), self().getPos());
        contraption.removeBlocksFromWorld(self().getLevel(), BlockPos.ZERO);

        RocketContraptionEntity entity = RocketContraptionEntity
                .create(self().getLevel(), contraption, pivot.getCenter());
        entity.setPos(pivot.getX(), pivot.getY(), pivot.getZ());
        entity.setPersistenceAnchor(entity.blockPosition());
        entity.setRocketStructure(spec.dryMassKg(), spec.engineEfficiency(), spec.fuelType());
        entity.setRocketStats(spec.thrust(), spec.fuelCapacity(), storedFuel);
        self().getLevel().addFreshEntity(entity);

        Map<Integer, SimpleRotatingContraptionEntity> assembled = new HashMap<>();
        assembled.put(0, entity);
        return assembled;
    }

    /**
     * 统计火箭的结构数据：推力 / 容量按部件累加，干重按部件与其余方块累加。
     * 发动机效率按推力加权；气罐里的燃料类型必须唯一。
     */
    private RocketSpec inspectRocket(List<BlockPos> rocketBlocks) {
        int thrust = 0;
        long fuelCapacity = 0L;
        double dryMass = 0.0D;
        double thrustWeightedEfficiency = 0.0D;
        RocketFuelTypes.RocketFuelType fuelType = null;
        String conflict = null;

        for (BlockPos pos : rocketBlocks) {
            Block block = self().getLevel().getBlockState(pos).getBlock();
            CARocketBlocks.RocketPartStats stats = CARocketBlocks.getStats(block);
            thrust += stats.thrust();
            fuelCapacity += stats.fuelCapacity();
            if (stats.dryMassKg() > 0.0D) {
                dryMass += stats.dryMassKg();
            } else {
                dryMass += RocketPhysics.STRUCTURE_MASS_PER_BLOCK_KG;
            }
            if (stats.thrust() > 0) {
                thrustWeightedEfficiency += stats.thrust() * stats.engineEfficiency();
            }
            if (self().getLevel().getBlockEntity(pos) instanceof RocketFuelTankBlockEntity tank &&
                    !tank.getFluid().isEmpty()) {
                RocketFuelTypes.RocketFuelType tankFuel = RocketFuelTypes.of(tank.getFluid());
                if (tankFuel == null) {
                    conflict = "储罐里装的是非火箭燃料：" + tank.getFluid().getDisplayName().getString();
                    break;
                }
                if (fuelType == null) {
                    fuelType = tankFuel;
                } else if (fuelType.fluid() != tankFuel.fluid()) {
                    conflict = "储罐里混装了不同燃料：" + fuelType.displayName() + " / " + tankFuel.displayName();
                    break;
                }
            }
        }

        double engineEfficiency = thrust > 0 ? thrustWeightedEfficiency / thrust :
                RocketPhysics.FALLBACK_ENGINE_EFFICIENCY;
        return new RocketSpec(thrust, fuelCapacity, dryMass, engineEfficiency, fuelType, conflict);
    }

    private record RocketSpec(int thrust, long fuelCapacity, double dryMassKg, double engineEfficiency,
                              RocketFuelTypes.RocketFuelType fuelType, String error) {}

    @Override
    public BlockPos getAssemblyPivot() {
        if (rocketPivotPos != null) {
            return rocketPivotPos;
        }
        List<BlockPos> dynamicPositions = getRocketDynamicPositions();
        if (dynamicPositions.isEmpty()) {
            return null;
        }
        return calculatePivot(dynamicPositions);
    }

    @Override
    public void onDebugAssembled() {
        if (!isFormed() || self().getLevel() == null || self().getLevel().isClientSide) {
            return;
        }
        RocketContraptionEntity entity = getAttachedRocketEntity();
        if (entity == null) {
            return;
        }
        List<BlockPos> dynamicPositions = getRocketDynamicPositions();
        if (!dynamicPositions.isEmpty()) {
            RocketStats stats = collectRocketStats(dynamicPositions);
            rocketThrust = stats.thrust();
            rocketFuelCapacity = stats.fuelCapacity();
            // 燃料以火箭实体为准，重新挂载时不再凭空补满
            rocketRemainingFuel = Math.min(entity.getRocketRemainingFuel(), rocketFuelCapacity);
        }
        if (rocketPivotPos == null) {
            rocketPivotPos = getAssemblyPivot();
        }
        launching = false;
        launchTicks = 0;
        mirrorRocketPhysics(entity);
        updateRocketSyncedState(entity);
        self().holder.notifyBlockUpdate();
    }

    @Override
    public void attach(SimpleRotatingContraptionEntity contraption) {
        if (!(contraption instanceof RocketContraptionEntity rocket)) return;
        contraptionEntity = new ArrayList<>(List.of(rocket));
        rocket.setRunning(true);
        if (rocket.getRocketFuelCapacity() > 0) {
            rocketThrust = rocket.getRocketThrust();
            rocketFuelCapacity = rocket.getRocketFuelCapacity();
            rocketRemainingFuel = rocket.getRocketRemainingFuel();
            mirrorRocketPhysics(rocket);
        }
        launching = rocket.isRocketLaunching();
        launchTicks = rocket.getRocketLaunchTicks();
    }

    /** 把火箭实体的燃料类型 / 质量 / Δv 预算镜像到平台字段，供多方块界面显示。 */
    private void mirrorRocketPhysics(RocketContraptionEntity rocket) {
        rocketFuelMassKg = rocket.getRocketFuelMassKg();
        rocketDeltaVBudget = rocket.getRocketDeltaVBudget();
        RocketFuelTypes.RocketFuelType type = rocket.getRocketFuelType();
        rocketFuelName = type == null ? "" : type.displayName();
        rocketFuelTier = type == null ? 0 : type.tier();
    }

    @Override
    public void findAndReattachEntities() {
        if (self().getLevel() == null || self().getLevel().isClientSide) return;
        refreshRocketEntityReference();
    }

    @Override
    public void clearAndDisassembleRotatingEntities() {
        RocketContraptionEntity entity = findRocketAbovePlatform();
        if (entity != null && entity.isAlive()) {
            disassembleWithFuelRestore(entity);
        }
        clearRocketData();
    }

    private void assembleRocket() {
        if (!isFormed() || self().getLevel() == null || self().getLevel().isClientSide) return;
        if (hasAssembledRocket()) return;
        List<BlockPos> dynamicPositions = getRocketDynamicPositions();
        if (dynamicPositions.isEmpty() || !hasCreateSeat(dynamicPositions)) return;

        BlockPos pivot = calculatePivot(dynamicPositions);
        rocketPivotPos = pivot;
        // assemble() 会按动态部分重新统计推力 / 容量，并把所有储罐里的燃料并入火箭实体
        var assembled = assemble(pivot);
        if (assembled == null || assembled.isEmpty()) {
            rocketPivotPos = null;
            return;
        }

        SimpleRotatingContraptionEntity entity = assembled.values().iterator().next();
        contraptionEntity = new ArrayList<>(List.of(entity));
        if (entity instanceof RocketContraptionEntity rocket) {
            rocketThrust = rocket.getRocketThrust();
            rocketFuelCapacity = rocket.getRocketFuelCapacity();
            rocketRemainingFuel = rocket.getRocketRemainingFuel();
            mirrorRocketPhysics(rocket);
        }
        launching = false;
        launchTicks = 0;
        updateRocketSyncedState(entity);
        self().holder.notifyBlockUpdate();
    }

    private void disassembleRocket() {
        RocketContraptionEntity entity = findRocketAbovePlatform();
        if (entity != null && isEntityOnPlatform(entity)) {
            disassembleWithFuelRestore(entity);
        } else {
            return;
        }
        clearRocketData();
        self().holder.notifyBlockUpdate();
    }

    private void clearRocket() {
        RocketContraptionEntity entity = findRocketAbovePlatform();
        if (entity != null && entity.isAlive()) {
            if (isEntityOnPlatform(entity)) {
                disassembleWithFuelRestore(entity);
            } else {
                entity.kill();
            }
        }
        clearRocketData();
        self().holder.notifyBlockUpdate();
    }

    /**
     * 拆解火箭，并把火箭里剩下的燃料按位置灌回重建出来的储罐，避免拆卸后再组装时凭空补满燃料。
     */
    private void disassembleWithFuelRestore(RocketContraptionEntity entity) {
        long remainingFuel = entity.getRocketRemainingFuel();
        RocketFuelTypes.RocketFuelType fuelType = entity.getRocketFuelType();
        List<BlockPos> tankPositions = collectTankWorldPositions(entity);
        entity.disassemble();
        if (remainingFuel > 0L && !tankPositions.isEmpty()) {
            RocketFuelTankBlockEntity.fillAll(self().getLevel(), tankPositions, remainingFuel, fuelType);
        }
    }

    private List<BlockPos> collectTankWorldPositions(RocketContraptionEntity entity) {
        Contraption contraption = entity.getContraption();
        if (contraption == null) {
            return List.of();
        }
        List<BlockPos> positions = new ArrayList<>();
        contraption.getBlocks().forEach((localPos, blockInfo) -> {
            if (blockInfo.state().getBlock() instanceof com.ctnh.ctnhastral.common.block.RocketFuelTankBlock) {
                Vec3 world = entity.toGlobalVector(Vec3.atCenterOf(localPos), 1.0F);
                positions.add(BlockPos.containing(world));
            }
        });
        return positions;
    }

    private void notifyNearby(Component message) {
        if (self().getLevel() == null || self().getLevel().isClientSide) return;
        AABB area = new AABB(self().getPos()).inflate(24.0D);
        for (ServerPlayer nearby : self().getLevel().getEntitiesOfClass(ServerPlayer.class, area)) {
            nearby.displayClientMessage(message, true);
        }
    }

    private void rocketServerTick() {
        if (!isFormed() || self().getLevel() == null || self().getLevel().isClientSide) return;
        if (rocketAssemblyCandidatePositions.isEmpty()) cacheRocketAssemblyArea();
        findAndReattachEntities();
        RocketContraptionEntity entity = getAttachedRocketEntity();
        if (entity == null) {
            if (launching || launchTicks != 0 || rocketThrust != 0 || rocketFuelCapacity != 0 ||
                    rocketRemainingFuel != 0 || !contraptionEntity.isEmpty()) {
                clearRocketData();
            }
            return;
        }
        // 升空完全由火箭实体自己驱动，平台只做镜像 / 补燃料
        launching = entity.isRocketLaunching();
        launchTicks = entity.getRocketLaunchTicks();
        // 燃料归火箭实体所有（燃料界面直接改它），平台只镜像并加注
        if (entity.getRocketFuelCapacity() > 0) {
            rocketThrust = entity.getRocketThrust();
            rocketFuelCapacity = entity.getRocketFuelCapacity();
            rocketRemainingFuel = entity.getRocketRemainingFuel();
        }
        // 停靠状态下，输入仓里的火箭燃料自动灌进火箭（管道 / 桶送进输入仓即可，无需手动搬运）
        if (isEntityOnPlatform(entity)) {
            transferHatchFuelToRocket(entity);
            rocketRemainingFuel = entity.getRocketRemainingFuel();
            mirrorRocketPhysics(entity);
        }
        updateRocketSyncedState(entity);
    }

    private void updateRocketSyncedState(SimpleRotatingContraptionEntity entity) {
        if (entity instanceof RocketContraptionEntity rocket) {
            // 剩余燃料 / 发射状态都归实体自己，平台只同步结构统计
            rocket.setRocketStats(rocketThrust, rocketFuelCapacity, rocket.getRocketRemainingFuel());
        }
    }

    /**
     * 把输入仓里的火箭燃料挪进火箭。
     *
     * <p>
     * 管道或桶把火箭燃料送进平台的流体输入仓后，只要火箭停靠在本平台上，平台每 tick 都会把输入仓里可用的
     * 火箭燃料转移给火箭实体，直到火箭燃料加满；只处理 {@link IO#IN} 的输入仓，不碰输出仓。
     * </p>
     */
    private void transferHatchFuelToRocket(RocketContraptionEntity rocket) {
        long space = rocket.getRocketFuelCapacity() - rocket.getRocketRemainingFuel();
        if (space <= 0L) {
            return;
        }
        for (IMultiPart part : getParts()) {
            if (space <= 0L) {
                return;
            }
            if (!(part instanceof FluidHatchPartMachine hatch)) {
                continue;
            }
            space -= drainHatchIntoRocket(rocket, hatch.tank, space);
            space -= drainHatchIntoRocket(rocket, hatch.getShareTank(), space);
        }
    }

    private long drainHatchIntoRocket(RocketContraptionEntity rocket, NotifiableFluidTank tank, long space) {
        if (tank.getHandlerIO() != IO.IN || space <= 0L) {
            return 0L;
        }
        int request = (int) Math.min(space, Integer.MAX_VALUE);
        for (RocketFuelTypes.RocketFuelType type : RocketFuelTypes.all()) {
            if (!rocket.acceptRocketFuel(new FluidStack(type.fluid(), 1))) {
                continue;
            }
            // 输入仓的 Forge 能力不允许外部抽取，这里走内部抽取，等价于配方逻辑消耗输入
            FluidStack drained = tank.drainInternal(new FluidStack(type.fluid(), request),
                    IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty()) {
                continue;
            }
            return rocket.fillRocketFuel(drained, drained.getAmount(), IFluidHandler.FluidAction.EXECUTE);
        }
        return 0L;
    }

    private List<BlockPos> getRocketDynamicPositions() {
        return collectRocketBlocksForAssembly();
    }

    private boolean hasCreateSeat(List<BlockPos> positions) {
        return positions.stream().map(pos -> self().getLevel().getBlockState(pos))
                .anyMatch(state -> state.is(CREATE_SEATS) || isCreateSeatById(state));
    }

    private boolean isCreateSeatById(BlockState state) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return "create".equals(key.getNamespace()) && key.getPath().endsWith("_seat");
    }

    private RocketStats collectRocketStats(List<BlockPos> positions) {
        int thrust = 0;
        long fuelCapacity = 0;
        for (BlockPos pos : positions) {
            CARocketBlocks.RocketPartStats stats = CARocketBlocks
                    .getStats(self().getLevel().getBlockState(pos).getBlock());
            thrust += stats.thrust();
            fuelCapacity += stats.fuelCapacity();
        }
        return new RocketStats(thrust, fuelCapacity);
    }

    private List<BlockPos> collectRocketBlocksForAssembly() {
        if (self().getLevel() == null) return List.of();
        if (rocketAssemblyCandidatePositions.isEmpty()) {
            cacheRocketAssemblyArea();
        }
        if (rocketAssemblyCandidatePositions.isEmpty() || rocketAssemblyMinPos == null ||
                rocketAssemblyMaxPos == null) {
            return List.of();
        }

        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos candidatePos : rocketAssemblyCandidatePositions) {
            BlockState state = self().getLevel().getBlockState(candidatePos);
            if (state.isAir() || (!state.is(CREATE_SEATS) && !isCreateSeatById(state))) {
                continue;
            }
            if (visited.add(candidatePos)) {
                queue.add(candidatePos);
            }
        }
        if (queue.isEmpty()) {
            return List.of();
        }

        while (!queue.isEmpty()) {
            BlockPos current = queue.removeFirst();
            for (Direction direction : ROCKET_SEARCH_DIRECTIONS) {
                BlockPos next = current.relative(direction);
                if (!isWithinRocketAssemblyBounds(next) || !isRocketAssemblyCandidate(next) || visited.contains(next)) {
                    continue;
                }
                if (self().getLevel().getBlockState(next).isAir()) {
                    continue;
                }
                visited.add(next);
                queue.addLast(next);
            }
        }

        return visited.stream().toList();
    }

    private boolean isWithinRocketAssemblyBounds(BlockPos pos) {
        return pos.getX() >= rocketAssemblyMinPos.getX() && pos.getX() <= rocketAssemblyMaxPos.getX() &&
                pos.getY() >= rocketAssemblyMinPos.getY() && pos.getY() <= rocketAssemblyMaxPos.getY() &&
                pos.getZ() >= rocketAssemblyMinPos.getZ() && pos.getZ() <= rocketAssemblyMaxPos.getZ();
    }

    private boolean isRocketAssemblyCandidate(BlockPos pos) {
        return rocketAssemblyCandidateLookup.contains(pos.asLong());
    }

    private BlockPos calculatePivot(List<BlockPos> positions) {
        int minX = positions.stream().mapToInt(BlockPos::getX).min().orElse(self().getPos().getX());
        int minY = positions.stream().mapToInt(BlockPos::getY).min().orElse(self().getPos().getY() + 1);
        int minZ = positions.stream().mapToInt(BlockPos::getZ).min().orElse(self().getPos().getZ());
        int maxX = positions.stream().mapToInt(BlockPos::getX).max().orElse(minX);
        int maxZ = positions.stream().mapToInt(BlockPos::getZ).max().orElse(minZ);
        return new BlockPos((minX + maxX) / 2, minY, (minZ + maxZ) / 2);
    }

    private RocketContraptionEntity getAttachedRocketEntity() {
        if (contraptionEntity == null) contraptionEntity = new ArrayList<>();
        contraptionEntity.removeIf(entity -> entity == null || !entity.isAlive());
        if (!contraptionEntity.isEmpty()) {
            SimpleRotatingContraptionEntity entity = contraptionEntity.get(0);
            if (entity instanceof RocketContraptionEntity rocket) return rocket;
            contraptionEntity.clear();
        }
        RocketContraptionEntity rocket = findRocketAbovePlatform();
        if (rocket != null) {
            attach(rocket);
        }
        return rocket;
    }

    private boolean hasAssembledRocket() {
        return getAttachedRocketEntity() != null;
    }

    private void refreshRocketEntityReference() {
        if (contraptionEntity == null || contraptionEntity.isEmpty()) {
            RocketContraptionEntity rocket = findRocketAbovePlatform();
            if (rocket != null) {
                attach(rocket);
            }
        }
    }

    private RocketContraptionEntity findRocketAbovePlatform() {
        if (self().getLevel() == null) return null;
        RocketContraptionEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (RocketContraptionEntity rocket : self().getLevel()
                .getEntitiesOfClass(RocketContraptionEntity.class, getRocketSearchBounds())) {
            if (!isRocketAbovePlatform(rocket)) continue;
            double distance = rocket.position().distanceToSqr(self().getPos().getCenter());
            if (distance < nearestDistance) {
                nearest = rocket;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private boolean isRocketAbovePlatform(RocketContraptionEntity rocket) {
        return rocket.getY() >= getPlatformFloorY() && getRocketSearchBounds().contains(rocket.position());
    }

    private boolean isEntityOnPlatform(Entity entity) {
        return entity instanceof RocketContraptionEntity rocket && isRocketAbovePlatform(rocket) &&
                rocket.getY() <= getDockedRocketMaxY();
    }

    private void cacheRocketAssemblyArea() {
        // 区块 onLoad 可能早于多方块控制器绑定；等结构恢复后再建立缓存。
        var state = self().getMultiblockState();
        if (state == null || state.getController() == null) return;
        rocketAssemblyCandidatePositions = new ArrayList<>();
        rocketAssemblyCandidateLookup = new HashSet<>();
        rocketAssemblyMinPos = null;
        rocketAssemblyMaxPos = null;

        var pattern = self().getDefinition().getPatternFactory().get();
        if (!(pattern instanceof StaticBlockPattern staticBlockPattern)) {
            return;
        }

        Map<Integer, List<BlockPos>> dynamicPart = staticBlockPattern.getDynamicPart(self().getMultiblockState());
        List<BlockPos> allDynamicPositions = dynamicPart.values().stream().flatMap(List::stream).toList();
        if (allDynamicPositions.isEmpty()) {
            return;
        }

        int minX = allDynamicPositions.stream().mapToInt(BlockPos::getX).min().orElse(self().getPos().getX());
        int minY = allDynamicPositions.stream().mapToInt(BlockPos::getY).min().orElse(self().getPos().getY());
        int minZ = allDynamicPositions.stream().mapToInt(BlockPos::getZ).min().orElse(self().getPos().getZ());
        int maxX = allDynamicPositions.stream().mapToInt(BlockPos::getX).max().orElse(self().getPos().getX());
        int maxY = allDynamicPositions.stream().mapToInt(BlockPos::getY).max().orElse(self().getPos().getY());
        int maxZ = allDynamicPositions.stream().mapToInt(BlockPos::getZ).max().orElse(self().getPos().getZ());

        rocketAssemblyMinPos = new BlockPos(minX, minY, minZ);
        rocketAssemblyMaxPos = new BlockPos(maxX, maxY, maxZ);
        rocketAssemblyCandidatePositions = allDynamicPositions;
        rocketAssemblyCandidateLookup = allDynamicPositions.stream()
                .map(BlockPos::asLong)
                .collect(HashSet::new, Set::add, Set::addAll);
    }

    private void clearRocketAssemblyArea() {
        rocketAssemblyCandidatePositions = new ArrayList<>();
        rocketAssemblyCandidateLookup = new HashSet<>();
        rocketAssemblyMinPos = null;
        rocketAssemblyMaxPos = null;
    }

    private void ensureRocketTickSubscription() {
        if (rocketTickSubscription == null) {
            rocketTickSubscription = subscribeServerTick(this::rocketServerTick);
        }
    }

    private AABB getRocketSearchBounds() {
        BlockPos min = rocketAssemblyMinPos == null ? self().getPos().offset(-PLATFORM_LOOKUP_RADIUS, -1,
                -PLATFORM_LOOKUP_RADIUS) : rocketAssemblyMinPos;
        BlockPos max = rocketAssemblyMaxPos == null ? self().getPos().offset(PLATFORM_LOOKUP_RADIUS, 1,
                PLATFORM_LOOKUP_RADIUS) : rocketAssemblyMaxPos;
        return new AABB(min.getX() - 1, min.getY() - 1, min.getZ() - 1,
                max.getX() + 2, max.getY() + ROCKET_SEARCH_HEIGHT, max.getZ() + 2);
    }

    private int getPlatformFloorY() {
        return rocketAssemblyMinPos == null ? self().getPos().getY() - 1 : rocketAssemblyMinPos.getY() - 1;
    }

    private int getDockedRocketMaxY() {
        return (rocketAssemblyMaxPos == null ? self().getPos().getY() : rocketAssemblyMaxPos.getY()) +
                DOCKED_ROCKET_HEIGHT;
    }

    private void clearRocketData() {
        contraptionEntity = new ArrayList<>();
        rocketPivotPos = null;
        rocketThrust = 0;
        rocketFuelCapacity = 0;
        rocketRemainingFuel = 0;
        rocketFuelName = "";
        rocketFuelMassKg = 0.0D;
        rocketDeltaVBudget = 0.0D;
        rocketFuelTier = 0;
        launching = false;
        launchTicks = 0;
    }

    /** 兼容旧调用点：实际查找逻辑在火箭实体上（发射不再依赖平台）。 */
    public static RocketContraptionEntity findRocketVehicle(Player player) {
        return RocketContraptionEntity.findVehicle(player);
    }

    private record RocketStats(int thrust, long fuelCapacity) {}
}
