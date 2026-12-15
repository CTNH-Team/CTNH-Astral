package com.ctnh.ctnhastral.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import com.ctnh.ctnhastral.common.event.CelestialTravelHandler;
import com.ctnh.ctnhastral.common.menu.RocketFuelMenu;
import com.ctnh.ctnhastral.common.space.CASpaceConstants;
import com.ctnh.ctnhastral.common.space.RocketFuelTypes;
import com.ctnh.ctnhastral.common.space.RocketPhysics;
import com.ctnh.ctnhastral.common.universe.CACelestialBodies;
import com.ctnh.ctnhastral.common.universe.CelestialBody;
import com.ctnh.ctnhastral.registry.CARocketEntityTypes;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.mo_guang.ctpp.dynamicPart.rotation.IContraptionMultiblock;
import com.mo_guang.ctpp.dynamicPart.rotation.SimpleRotatingContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;
import java.util.UUID;

public class RocketContraptionEntity extends SimpleRotatingContraptionEntity
                                     implements HasCustomInventoryScreen {

    private static final EntityDataAccessor<Vector3f> DATA_MOTION = SynchedEntityData
            .defineId(RocketContraptionEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> DATA_ASSEMBLED = SynchedEntityData
            .defineId(RocketContraptionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_LAUNCHING = SynchedEntityData
            .defineId(RocketContraptionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_LAUNCH_TICKS = SynchedEntityData
            .defineId(RocketContraptionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COUNTDOWN_TICKS = SynchedEntityData
            .defineId(RocketContraptionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LANDING = SynchedEntityData
            .defineId(RocketContraptionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double LANDING_MAX_SPEED = 1.2D;
    private static final double LANDING_ACCELERATION = 0.04D;
    private static final String TAG_ASSEMBLED = "RocketAssembled";
    private static final String TAG_LAUNCHING = "RocketLaunching";
    private static final String TAG_LAUNCH_TICKS = "RocketLaunchTicks";
    private static final String TAG_COUNTDOWN_TICKS = "RocketCountdownTicks";
    private static final String TAG_TRANSFER_PASSENGER = "RocketTransferPassenger";
    private static final String TAG_TRANSFER_SEAT = "RocketTransferSeat";
    private static final String TAG_LANDING = "RocketLanding";
    private static final String TAG_LANDING_PAD = "RocketLandingPad";
    private static final String TAG_THRUST = "RocketThrust";
    private static final String TAG_FUEL_CAPACITY = "RocketFuelCapacity";
    private static final String TAG_REMAINING_FUEL = "RocketRemainingFuel";
    private static final String TAG_DRY_MASS = "RocketDryMass";
    private static final String TAG_ENGINE_EFFICIENCY = "RocketEngineEfficiency";
    private static final String TAG_FUEL_TYPE = "RocketFuelType";
    private static final String LEGACY_CONTROLLER_DATA = "CTNHAstralRocket";

    @Key("message.ctnhastral.rocket.no_thruster")
    @EN("The rocket needs at least one thruster and one fuel tank")
    @CN("火箭至少需要一个推进器和一个燃料储罐")
    public static Lang noThruster;

    @Key("message.ctnhastral.rocket.insufficient_fuel")
    @EN("Not enough fuel: need %s mB (ascent Δv %s m/s), only %s mB left")
    @CN("燃料不足：需要 %s mB（升空 Δv %s m/s），当前只剩 %s mB")
    public static Lang insufficientFuel;

    @Key("message.ctnhastral.rocket.launch_started")
    @EN("Launch sequence started")
    @CN("火箭发射序列启动")
    public static Lang launchStarted;

    /** 火箭升空加速度曲线：约 6 秒后达到顶点。 */
    private static final int LAUNCH_SPOOL_TICKS = 120;
    private static final double LAUNCH_MAX_ACCELERATION = 0.18D;
    private static final double LAUNCH_MAX_SPEED = 1.8D;
    private int rocketThrust;
    private long rocketFuelCapacity;
    private long rocketRemainingFuel;
    private double rocketDryMassKg;
    private double rocketEngineEfficiency;
    private String rocketFuelTypeId = "";
    private boolean seatsRegistered;
    private boolean landing;
    private BlockPos landingPad;
    private UUID transferPassenger;
    private BlockPos transferSeat;
    private double landingVelocity;
    private double lerpTargetX;
    private double lerpTargetY;
    private double lerpTargetZ;
    private float lerpTargetYRot;
    private float lerpTargetXRot;
    private int lerpSteps;

    public RocketContraptionEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static RocketContraptionEntity create(Level level, Contraption contraption, Vec3 pivot) {
        return createDetached(level, contraption, BlockPos.containing(pivot), pivot);
    }

    public static RocketContraptionEntity createDetached(Level level, Contraption contraption,
                                                         BlockPos persistenceAnchor, Vec3 pivot) {
        RocketContraptionEntity entity = new RocketContraptionEntity(
                CARocketEntityTypes.ROCKET_CONTRAPTION.get(), level);
        entity.setPersistenceAnchor(persistenceAnchor);
        initialize(entity, contraption, level, pivot);
        return entity;
    }

    private static void initialize(RocketContraptionEntity entity, Contraption contraption,
                                   Level level, Vec3 pivot) {
        entity.setContraption(contraption);
        entity.ensureSeatsRegistered();
        contraption.startMoving(level);
        entity.setPivot(pivot);
        entity.setRunning(true);
        entity.setRocketLaunchState(true, false, 0, CASpaceConstants.LAUNCH_COUNTDOWN);
    }

    /**
     * SimpleRotatingContraptionEntity serializes this position, so keep an inert
     * anchor for compatibility without making the rocket belong to a controller.
     */
    public void setPersistenceAnchor(BlockPos persistenceAnchor) {
        controllerPos = persistenceAnchor;
    }

    @Override
    @SuppressWarnings("rawtypes")
    protected IContraptionMultiblock getController() {
        return null;
    }

    public void ensureSeatsRegistered() {
        if (seatsRegistered || getContraption() == null) return;

        registerSeats(getContraption());
        seatsRegistered = true;
    }

    /**
     * Carries the rider's seat across a dimension change.
     *
     * <p>
     * Dismounting clears the contraption's seat mapping, and the destination entity is rebuilt from
     * the old one's NBT after that, so the mapping would be lost: the rider stays a passenger while
     * {@code positionRider} cannot find their seat, leaving them behind in mid air. Remembering the
     * pair here makes it travel with the NBT and reach the spawn packet.
     * </p>
     */
    public void rememberTransferSeat(UUID passengerId, @Nullable BlockPos localSeat) {
        this.transferPassenger = localSeat == null ? null : passengerId;
        this.transferSeat = localSeat;
    }

    /** Mounts a passenger onto the seat at {@code localSeat}, or the first seat when it is unknown. */
    public boolean mountAtSeat(Entity passenger, @Nullable BlockPos localSeat) {
        Contraption contraption = getContraption();
        if (contraption == null) return false;
        ensureSeatsRegistered();
        List<BlockPos> seats = contraption.getSeats();
        if (seats.isEmpty()) return false;

        int index = localSeat == null ? 0 : seats.indexOf(localSeat);
        if (index < 0) {
            index = 0;
        }
        addSittingPassenger(passenger, index);
        return contraption.getSeatOf(passenger.getUUID()) != null;
    }

    private static void registerSeats(Contraption contraption) {
        contraption.getBlocks().forEach((localPos, blockInfo) -> {
            if (blockInfo.state().getBlock() instanceof SeatBlock && !contraption.getSeats().contains(localPos)) {
                contraption.getSeats().add(localPos);
            }
        });
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            if (landing) {
                tickLanding();
            } else if (isRocketLaunching()) {
                tickLaunch();
            }
        }
        ensureSeatsRegistered();
        super.tick();
        if (level().isClientSide) {
            tickLerpMovement();
        }
    }

    private void tickLanding() {
        if (landingPad == null) {
            setLanding(false);
            return;
        }
        double targetY = landingPad.getY() + 1.0D;
        if (getY() <= targetY) {
            setPos(landingPad.getX(), targetY, landingPad.getZ());
            setContraptionMotion(Vec3.ZERO);
            setLanding(false);
            return;
        }

        landingVelocity = Math.min(LANDING_MAX_SPEED, landingVelocity + LANDING_ACCELERATION);
        double nextY = Math.max(targetY, getY() - landingVelocity);
        super.setPos(getX(), nextY, getZ());
        setContraptionMotion(Vec3.ZERO);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_MOTION, new Vector3f(0, 0, 0));
        entityData.define(DATA_ASSEMBLED, false);
        entityData.define(DATA_LAUNCHING, false);
        entityData.define(DATA_LAUNCH_TICKS, 0);
        entityData.define(DATA_COUNTDOWN_TICKS, 200);
        entityData.define(DATA_LANDING, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && DATA_MOTION.equals(key)) {
            Vector3f motion = entityData.get(DATA_MOTION);
            super.setContraptionMotion(new Vec3(motion.x(), motion.y(), motion.z()));
        }
    }

    @Override
    protected void tickContraption() {
        if (!level().isClientSide) {
            Vec3 motion = getDeltaMovement();
            if (!motion.equals(Vec3.ZERO)) {
                move(MoverType.SELF, motion);
            }
        }
        super.tickContraption();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int lerpSteps, boolean teleport) {
        if (teleport || lerpSteps <= 0) {
            this.lerpSteps = 0;
            setPos(x, y, z);
            setRot(yRot, xRot);
            return;
        }
        this.lerpTargetX = x;
        this.lerpTargetY = y;
        this.lerpTargetZ = z;
        this.lerpTargetYRot = yRot;
        this.lerpTargetXRot = xRot;
        this.lerpSteps = lerpSteps;
    }

    @OnlyIn(Dist.CLIENT)
    private void tickLerpMovement() {
        if (lerpSteps <= 0) return;
        double t = 1.0D / (double) lerpSteps;
        setPos(Mth.lerp(t, getX(), lerpTargetX), Mth.lerp(t, getY(), lerpTargetY),
                Mth.lerp(t, getZ(), lerpTargetZ));
        setRot((float) Mth.lerp(t, getYRot(), lerpTargetYRot),
                (float) Mth.lerp(t, getXRot(), lerpTargetXRot));
        --lerpSteps;
    }

    @Override
    public void setContraptionMotion(Vec3 motion) {
        super.setContraptionMotion(motion);
        if (!level().isClientSide) {
            entityData.set(DATA_MOTION, new Vector3f((float) motion.x, (float) motion.y, (float) motion.z));
        }
    }

    public void setRocketLaunchState(boolean assembled, boolean launching, int launchTicks, int countdownTicks) {
        if (level().isClientSide) return;
        entityData.set(DATA_ASSEMBLED, assembled);
        entityData.set(DATA_LAUNCHING, launching);
        entityData.set(DATA_LAUNCH_TICKS, launchTicks);
        entityData.set(DATA_COUNTDOWN_TICKS, countdownTicks);
    }

    public boolean isRocketAssembled() {
        return entityData.get(DATA_ASSEMBLED);
    }

    public boolean isRocketLaunching() {
        return entityData.get(DATA_LAUNCHING);
    }

    public int getRocketLaunchTicks() {
        return entityData.get(DATA_LAUNCH_TICKS);
    }

    public int getRocketCountdownTicks() {
        return entityData.get(DATA_COUNTDOWN_TICKS);
    }

    /** 找到玩家当前乘坐的火箭（沿载具链往上找）。 */
    public static @Nullable RocketContraptionEntity findVehicle(Player player) {
        Entity vehicle = player == null ? null : player.getVehicle();
        while (vehicle != null) {
            if (vehicle instanceof RocketContraptionEntity rocket) {
                return rocket;
            }
            vehicle = vehicle.getVehicle();
        }
        return null;
    }

    /** 玩家在座位上按跳跃时触发：不需要组装平台，任何地方都能点火。 */
    public static boolean handlePassengerJump(ServerPlayer player) {
        RocketContraptionEntity rocket = findVehicle(player);
        return rocket != null && rocket.requestLaunch(player);
    }

    /**
     * 点火升空：校验推进器 / 储罐与升空段燃料，扣掉燃料后进入倒计时。
     *
     * <p>
     * 只依赖火箭实体自身的统计，因此起飞不再需要下方有火箭组装平台——降落在任意星球后坐在座位上就能再次发射。
     * </p>
     */
    public boolean requestLaunch(ServerPlayer player) {
        if (level().isClientSide || findVehicle(player) != this ||
                !isRocketAssembled() || isRocketLaunching() || landing) {
            return false;
        }
        if (rocketThrust <= 0 || rocketFuelCapacity <= 0) {
            notifyRiders(noThruster.translate());
            return false;
        }
        CelestialBody origin = CACelestialBodies.get(level().dimension());
        double ascentDeltaV = RocketPhysics.ascentDeltaV(origin);
        long required = requiredFuelMb(ascentDeltaV);
        long available = getRocketRemainingFuel();
        if (required < 0L || required > available) {
            notifyRiders(insufficientFuel.translate(required < 0L ? "∞" : required,
                    (long) Math.ceil(ascentDeltaV), available));
            return false;
        }
        drainRocketFuel(required);
        setRocketLaunchState(true, true, 0, CASpaceConstants.LAUNCH_COUNTDOWN);
        setContraptionMotion(Vec3.ZERO);
        notifyRiders(launchStarted.translate());
        return true;
    }

    private void tickLaunch() {
        int launchTicks = getRocketLaunchTicks() + 1;
        int countdown = Math.max(0, getRocketCountdownTicks());
        setRocketLaunchState(true, true, launchTicks, countdown);
        if (launchTicks <= countdown) {
            setContraptionMotion(Vec3.ZERO);
            return;
        }

        int poweredTicks = launchTicks - countdown;
        double curve = Math.min(1.0D, poweredTicks / (double) LAUNCH_SPOOL_TICKS);
        double acceleration = Math.min(LAUNCH_MAX_ACCELERATION,
                (0.025D + rocketThrust / 140000.0D) * curve);
        Vec3 motion = getDeltaMovement();
        setContraptionMotion(new Vec3(motion.x * 0.88D,
                Math.min(LAUNCH_MAX_SPEED, motion.y + acceleration), motion.z * 0.88D));
        hurtMarked = true;

        if (getY() >= CASpaceConstants.ORBIT_ALTITUDE) {
            setRocketLaunchState(true, false, 0, countdown);
            setContraptionMotion(Vec3.ZERO);
            openCelestialScreen();
        }
    }

    /** 入轨后给每位乘客打开星图（转移 / 降落燃料在选目标时再扣）。 */
    private void openCelestialScreen() {
        CelestialBody body = CACelestialBodies.get(level().dimension());
        ResourceLocation fromBodyId = body == null ? CACelestialBodies.SOL_ID : body.id();
        for (Entity passenger : getIndirectPassengers()) {
            if (passenger instanceof ServerPlayer player) {
                CelestialTravelHandler.openScreen(player, fromBodyId, getUUID());
            }
        }
    }

    private void notifyRiders(Component message) {
        if (level().isClientSide) {
            return;
        }
        for (Entity passenger : getIndirectPassengers()) {
            if (passenger instanceof ServerPlayer player) {
                player.displayClientMessage(message, true);
            }
        }
    }

    public void setRocketStats(int thrust, long fuelCapacity, long remainingFuel) {
        if (level().isClientSide) return;
        rocketThrust = Math.max(0, thrust);
        rocketFuelCapacity = Math.max(0, fuelCapacity);
        rocketRemainingFuel = Math.max(0, Math.min(remainingFuel, rocketFuelCapacity));
    }

    /**
     * 火箭实体的燃料是权威值：发射与旅行消耗它，平台与燃料界面通过这里加注 / 抽取。
     */
    public void setRocketRemainingFuel(long remainingFuel) {
        if (level().isClientSide) return;
        rocketRemainingFuel = Math.max(0, Math.min(remainingFuel, rocketFuelCapacity));
    }

    /** 组装时写入结构数据：干重、发动机效率与气罐里的燃料类型。 */
    public void setRocketStructure(double dryMassKg, double engineEfficiency,
                                   @Nullable RocketFuelTypes.RocketFuelType fuelType) {
        ResourceLocation fuelId = RocketFuelTypes.idOf(fuelType);
        setRocketStructureRaw(dryMassKg, engineEfficiency, fuelId == null ? "" : fuelId.toString());
    }

    /** 直接写入原始结构数据（跨维度重建时原样恢复）。 */
    public void setRocketStructureRaw(double dryMassKg, double engineEfficiency, @Nullable String fuelTypeId) {
        if (level().isClientSide) return;
        rocketDryMassKg = Math.max(0.0D, dryMassKg);
        rocketEngineEfficiency = Math.max(0.0D, engineEfficiency);
        rocketFuelTypeId = fuelTypeId == null ? "" : fuelTypeId;
    }

    public String getRocketFuelTypeId() {
        return rocketFuelTypeId;
    }

    public double getRocketDryMassKg() {
        return rocketDryMassKg > 0.0D ? rocketDryMassKg : RocketPhysics.FALLBACK_DRY_MASS_KG;
    }

    public double getRocketEngineEfficiency() {
        return rocketEngineEfficiency > 0.0D ? rocketEngineEfficiency : RocketPhysics.FALLBACK_ENGINE_EFFICIENCY;
    }

    /** 火箭当前使用的燃料类型；未记录但有燃料的旧存档按默认火箭燃料处理。 */
    public @Nullable RocketFuelTypes.RocketFuelType getRocketFuelType() {
        if (rocketFuelTypeId.isEmpty()) {
            return rocketRemainingFuel > 0L ? RocketFuelTypes.defaultType() : null;
        }
        return RocketFuelTypes.byId(ResourceLocation.tryParse(rocketFuelTypeId));
    }

    /** 该流体能否加注进这枚火箭：空罐时接受任意火箭燃料（可换燃料），有燃料时只接受同一种。 */
    public boolean acceptRocketFuel(FluidStack stack) {
        RocketFuelTypes.RocketFuelType incoming = RocketFuelTypes.of(stack);
        if (incoming == null) {
            return false;
        }
        RocketFuelTypes.RocketFuelType locked = getRocketFuelType();
        if (locked == null || rocketRemainingFuel <= 0L) {
            return true;
        }
        return locked.fluid() == incoming.fluid();
    }

    /**
     * 加注燃料（mB），返回实际接受的量；空罐加注会把燃料类型锁定为这次加入的燃料。
     */
    public long fillRocketFuel(FluidStack stack, long amountMb, IFluidHandler.FluidAction action) {
        if (level().isClientSide || amountMb <= 0L || !acceptRocketFuel(stack)) {
            return 0L;
        }
        long accepted = Math.min(Math.min(amountMb, rocketFuelCapacity - rocketRemainingFuel), Integer.MAX_VALUE);
        if (accepted <= 0L) {
            return 0L;
        }
        if (action.execute()) {
            if (getRocketFuelType() == null || rocketRemainingFuel <= 0L) {
                ResourceLocation fuelId = RocketFuelTypes.idOf(RocketFuelTypes.of(stack));
                rocketFuelTypeId = fuelId == null ? "" : fuelId.toString();
            }
            setRocketRemainingFuel(rocketRemainingFuel + accepted);
        }
        return accepted;
    }

    /** 扣除燃料并返回实际扣掉的量；燃料不足时只扣到 0。 */
    public long drainRocketFuel(long amount) {
        if (amount <= 0) {
            return 0L;
        }
        long drained = Math.min(amount, rocketRemainingFuel);
        setRocketRemainingFuel(rocketRemainingFuel - drained);
        return drained;
    }

    public double getRocketFuelMassKg() {
        return RocketPhysics.massKgForVolume(rocketRemainingFuel, getRocketFuelType());
    }

    /** 当前发动机 + 燃料组合的有效排气速度（m/s）。 */
    public double getRocketExhaustVelocity() {
        return RocketPhysics.exhaustVelocity(getRocketFuelType(), getRocketEngineEfficiency());
    }

    /** 当前燃料能提供的总 Δv 预算（m/s）。 */
    public double getRocketDeltaVBudget() {
        return RocketPhysics.deltaVBudget(getRocketDryMassKg(), getRocketFuelMassKg(),
                getRocketExhaustVelocity());
    }

    /**
     * 完成给定几段 Δv 需要消耗的燃料体积（mB）。
     *
     * @return 需求体积；燃料 / 发动机数据不足或燃料不够时返回 -1
     */
    public long requiredFuelMb(double... deltaVLegs) {
        RocketFuelTypes.RocketFuelType fuel = getRocketFuelType();
        double exhaustVelocity = getRocketExhaustVelocity();
        if (fuel == null || exhaustVelocity <= 0.0D) {
            return -1L;
        }
        double propellant = RocketPhysics.requiredPropellantKg(getRocketDryMassKg(), getRocketFuelMassKg(),
                exhaustVelocity, deltaVLegs);
        if (Double.isNaN(propellant)) {
            return -1L;
        }
        return RocketPhysics.volumeMbForMass(propellant, fuel);
    }

    /** 坐在已组装的火箭上按 E 时由原版 {@code OPEN_INVENTORY} 流程调用。 */
    @Override
    public void openCustomInventoryScreen(Player player) {
        if (level().isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!isRocketAssembled() || getContraption() == null) {
            return;
        }
        RocketFuelMenu.open(serverPlayer, this);
    }

    public int getRocketThrust() {
        return rocketThrust;
    }

    /** 火箭燃料等级；未装填燃料时为 0（去不了任何星球）。 */
    public int getRocketFuelTier() {
        RocketFuelTypes.RocketFuelType fuelType = getRocketFuelType();
        return fuelType == null ? 0 : fuelType.tier();
    }

    public long getRocketFuelCapacity() {
        return rocketFuelCapacity;
    }

    public long getRocketRemainingFuel() {
        return rocketRemainingFuel;
    }

    public void beginLanding(BlockPos landingPad) {
        setRocketLaunchState(true, false, 0, CASpaceConstants.LAUNCH_COUNTDOWN);
        this.landingPad = landingPad;
        this.landingVelocity = 0.0D;
        setLanding(true);
        setContraptionMotion(Vec3.ZERO);
    }

    public boolean isLanding() {
        return entityData.get(DATA_LANDING);
    }

    @Override
    protected void writeAdditional(CompoundTag tag, boolean spawnPacket) {
        if (controllerPos == null) {
            controllerPos = blockPosition();
        }
        ensureSeatsRegistered();
        super.writeAdditional(tag, spawnPacket);
        tag.putBoolean(TAG_ASSEMBLED, isRocketAssembled());
        tag.putBoolean(TAG_LAUNCHING, isRocketLaunching());
        tag.putInt(TAG_LAUNCH_TICKS, getRocketLaunchTicks());
        tag.putInt(TAG_COUNTDOWN_TICKS, getRocketCountdownTicks());
        tag.putBoolean(TAG_LANDING, landing);
        if (landingPad != null) {
            tag.putLong(TAG_LANDING_PAD, landingPad.asLong());
        }
        tag.putInt(TAG_THRUST, rocketThrust);
        tag.putLong(TAG_FUEL_CAPACITY, rocketFuelCapacity);
        tag.putLong(TAG_REMAINING_FUEL, rocketRemainingFuel);
        tag.putDouble(TAG_DRY_MASS, rocketDryMassKg);
        tag.putDouble(TAG_ENGINE_EFFICIENCY, rocketEngineEfficiency);
        tag.putString(TAG_FUEL_TYPE, rocketFuelTypeId);
        if (transferPassenger != null && transferSeat != null) {
            tag.putUUID(TAG_TRANSFER_PASSENGER, transferPassenger);
            tag.putLong(TAG_TRANSFER_SEAT, transferSeat.asLong());
        }
    }

    @Override
    protected void readAdditional(CompoundTag tag, boolean spawnData) {
        super.readAdditional(tag, spawnData);
        controllerPos = blockPosition();
        seatsRegistered = false;
        landing = tag.getBoolean(TAG_LANDING);
        landingPad = tag.contains(TAG_LANDING_PAD, Tag.TAG_LONG) ?
                BlockPos.of(tag.getLong(TAG_LANDING_PAD)) : null;
        rocketThrust = tag.getInt(TAG_THRUST);
        rocketFuelCapacity = tag.getLong(TAG_FUEL_CAPACITY);
        rocketRemainingFuel = tag.contains(TAG_REMAINING_FUEL, Tag.TAG_LONG) ?
                Math.min(tag.getLong(TAG_REMAINING_FUEL), rocketFuelCapacity) : rocketFuelCapacity;
        rocketDryMassKg = tag.getDouble(TAG_DRY_MASS);
        rocketEngineEfficiency = tag.getDouble(TAG_ENGINE_EFFICIENCY);
        rocketFuelTypeId = tag.getString(TAG_FUEL_TYPE);

        if (!level().isClientSide) {
            entityData.set(DATA_ASSEMBLED, tag.getBoolean(TAG_ASSEMBLED));
            entityData.set(DATA_LAUNCHING, tag.getBoolean(TAG_LAUNCHING));
            entityData.set(DATA_LAUNCH_TICKS, tag.getInt(TAG_LAUNCH_TICKS));
            entityData.set(DATA_COUNTDOWN_TICKS, tag.contains(TAG_COUNTDOWN_TICKS, Tag.TAG_INT) ?
                    tag.getInt(TAG_COUNTDOWN_TICKS) : 200);
            entityData.set(DATA_LANDING, landing);
            entityData.set(DATA_MOTION, new Vector3f((float) getDeltaMovement().x,
                    (float) getDeltaMovement().y, (float) getDeltaMovement().z));
            getPersistentData().remove(LEGACY_CONTROLLER_DATA);
            setRunning(true);
        }
        transferPassenger = tag.hasUUID(TAG_TRANSFER_PASSENGER) ? tag.getUUID(TAG_TRANSFER_PASSENGER) : null;
        transferSeat = tag.contains(TAG_TRANSFER_SEAT, Tag.TAG_LONG) ? BlockPos.of(tag.getLong(TAG_TRANSFER_SEAT)) :
                null;
        applyTransferSeat();
    }

    private void applyTransferSeat() {
        Contraption contraption = getContraption();
        if (contraption == null || transferPassenger == null || transferSeat == null) return;
        ensureSeatsRegistered();
        List<BlockPos> seats = contraption.getSeats();
        int index = seats.indexOf(transferSeat);
        contraption.getSeatMapping().put(transferPassenger, index < 0 ? 0 : index);
    }

    private void setLanding(boolean landing) {
        this.landing = landing;
        if (!level().isClientSide) {
            entityData.set(DATA_LANDING, landing);
        }
    }
}
