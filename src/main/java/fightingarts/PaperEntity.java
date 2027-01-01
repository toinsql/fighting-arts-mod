package fightingarts;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

/**
 * Uma peca de papelao em pe: o duble, um pedaco da parede ou o sol do palco. E um corpo vivo para que toda arma, flecha e
 * criatura saiba bater nela, mas nao tem vida: qualquer golpe vai para PaperProps, que decide o que acontece.
 */
public final class PaperEntity extends LivingEntity {
    public static final int DOUBLE = 0, WALL = 1, SUN = 2;
    /** Um pedaco da parede. Cinco deles lado a lado seguram em qualquer angulo. */
    public static final int PIECES = 5;
    private static final EntityDimensions WALL_SIZE = EntityDimensions.scalable(.98f, 2.9f), SUN_SIZE = EntityDimensions.scalable(2.4f, 2.4f), BODY = EntityDimensions.scalable(.6f, 1.8f).withEyeHeight(1.6f);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(PaperEntity.class, EntityDataSerializers.INT),
            OWNER = SynchedEntityData.defineId(PaperEntity.class, EntityDataSerializers.INT), PIECE = SynchedEntityData.defineId(PaperEntity.class, EntityDataSerializers.INT),
            ACT = SynchedEntityData.defineId(PaperEntity.class, EntityDataSerializers.INT), HITS = SynchedEntityData.defineId(PaperEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BIRTH = SynchedEntityData.defineId(PaperEntity.class, EntityDataSerializers.LONG),
            ACT_AT = SynchedEntityData.defineId(PaperEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(PaperEntity.class, EntityDataSerializers.BOOLEAN);

    private LivingEntity owner;
    /** Onde ela nasceu. Parede e sol nunca saem do lugar. */
    private Vec3 anchor;
    long until;

    public PaperEntity(EntityType<? extends PaperEntity> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder attributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.MOVEMENT_SPEED, .2).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /** Poe a peca no mundo. */
    static PaperEntity spawn(LivingEntity owner, int kind, int piece, Vec3 at, float yaw, boolean awake, long until) {
        var paper = new PaperEntity(Flowery.PAPER.get(), owner.level());
        paper.owner = owner;
        paper.until = until;
        paper.anchor = at;
        paper.entityData.set(KIND, kind);
        paper.entityData.set(PIECE, piece);
        paper.entityData.set(OWNER, owner.getId());
        paper.entityData.set(AWAKE, awake);
        paper.entityData.set(BIRTH, owner.level().getGameTime());
        paper.setNoGravity(kind != DOUBLE);
        paper.refreshDimensions();
        paper.moveTo(at.x, at.y, at.z, yaw, 0);
        paper.setYBodyRot(yaw);
        paper.setYHeadRot(yaw);
        owner.level().addFreshEntity(paper);
        return paper;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(KIND, DOUBLE).define(OWNER, -1).define(PIECE, 0).define(ACT, 0).define(HITS, 0).define(BIRTH, 0L).define(ACT_AT, 0L).define(AWAKE, false);
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) refreshDimensions();
    }

    public int kind() { return entityData.get(KIND); }

    /** Lugar na parede, de -2 a 2. So o do meio e desenhado. */
    public int piece() { return entityData.get(PIECE); }

    public long birth() { return entityData.get(BIRTH); }

    public boolean awake() { return entityData.get(AWAKE); }

    /** O que o duble esta fazendo: 0 parado, 1 andando, 2 e 3 golpes. */
    public int act() { return entityData.get(ACT); }

    public long actAt() { return entityData.get(ACT_AT); }

    public int hits() { return entityData.get(HITS); }

    void act(int what) {
        if (act() == what && what < 2) return;
        entityData.set(ACT, what);
        entityData.set(ACT_AT, level().getGameTime());
    }

    void hit() { entityData.set(HITS, hits() + 1); }

    public LivingEntity owner() {
        if (owner == null && level().getEntity(entityData.get(OWNER)) instanceof LivingEntity living) owner = living;
        return owner;
    }

    /** O dono e quem luta do lado dele passam pela parede. */
    public static boolean passes(Entity who, Entity paper) {
        if (!(paper instanceof PaperEntity p) || p.kind() != WALL) return false;
        if (who instanceof PaperEntity || who instanceof ItemEntity) return true;
        var owner = p.owner();
        return owner == null || who == owner || who.isPassengerOfSameVehicle(owner) || who.isAlliedTo(owner);
    }

    @Override public boolean canBeCollidedWith() { return kind() == WALL && isAlive(); }

    @Override protected EntityDimensions getDefaultDimensions(Pose pose) {
        return switch (entityData == null ? DOUBLE : kind()) { case WALL -> WALL_SIZE; case SUN -> SUN_SIZE; default -> BODY; };
    }

    @Override public void tick() {
        if (kind() != DOUBLE) setDeltaMovement(Vec3.ZERO);
        super.tick();
        if (level().isClientSide) return;
        if (anchor != null && kind() != DOUBLE && position().distanceToSqr(anchor) > 1e-6) setPos(anchor);
        // PaperProps tira a peca do mundo. Isto e para a que ficou sem ninguem cuidando.
        if (owner == null || owner.isRemoved() || owner.level() != level() || level().getGameTime() > until + 20) discard();
    }

    @Override public void travel(Vec3 way) { if (kind() == DOUBLE) super.travel(way); }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { discard(); return true; }
        var by = source.getEntity();
        var owner = owner();
        if (by != null && (by == owner || owner != null && by.isAlliedTo(owner) || by instanceof PaperEntity)) return false;
        return PaperProps.struck(this, by instanceof LivingEntity living ? living : null);
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() {}
    @Override public void knockback(double force, double x, double z) {}
    @Override public void push(double x, double y, double z) {}
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean isAffectedByPotions() { return false; }
    @Override protected void checkFallDamage(double y, boolean ground, BlockState state, BlockPos at) {}
    @Override public boolean causeFallDamage(float distance, float scale, DamageSource source) { return false; }
    @Override public boolean shouldShowName() { return false; }
    @Override public PlayerTeam getTeam() { var owner = owner(); return owner == null ? null : owner.getTeam(); }
    @Override public Iterable<ItemStack> getArmorSlots() { return List.of(); }
    @Override public ItemStack getItemBySlot(EquipmentSlot slot) { return ItemStack.EMPTY; }
    @Override public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}
    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }
    @Override public net.minecraft.world.phys.AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(kind() == WALL ? 3 : 1); }
}
