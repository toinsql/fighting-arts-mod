package fightingarts;

import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

/**
 * O clone do Nunchaku. Tem a pele, a roupa, a arma e o nome do dono, anda e bate como ele, mas o golpe quase nao doi
 * e qualquer dano desfaz o corpo. E para confundir.
 */
public final class GhostEntity extends LivingEntity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(GhostEntity.class, EntityDataSerializers.INT),
            BLOW = SynchedEntityData.defineId(GhostEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BIRTH = SynchedEntityData.defineId(GhostEntity.class, EntityDataSerializers.LONG),
            BLOW_AT = SynchedEntityData.defineId(GhostEntity.class, EntityDataSerializers.LONG);
    private static final double SEES = 14, NEAR = 1.9;

    private LivingEntity owner;
    private LivingEntity foe;
    private long until;
    /** De que lado do alvo este clone prefere ficar, para eles cercarem em vez de empilhar. */
    private double side;

    public GhostEntity(EntityType<? extends GhostEntity> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder attributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.MOVEMENT_SPEED, .2);
    }

    static GhostEntity spawn(ServerPlayer owner, Vec3 at, double side, long until) {
        var ghost = new GhostEntity(Nunchaku.GHOST.get(), owner.level());
        ghost.owner = owner;
        ghost.until = until;
        ghost.side = side;
        ghost.entityData.set(OWNER, owner.getId());
        ghost.entityData.set(BIRTH, owner.level().getGameTime());
        ghost.moveTo(at.x, at.y, at.z, owner.getYRot(), owner.getXRot());
        ghost.setYBodyRot(owner.getYRot());
        ghost.setYHeadRot(owner.getYRot());
        owner.level().addFreshEntity(ghost);
        return ghost;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(OWNER, -1).define(BLOW, 0).define(BIRTH, 0L).define(BLOW_AT, 0L);
    }

    public LivingEntity owner() {
        if (owner == null && level().getEntity(entityData.get(OWNER)) instanceof LivingEntity living) owner = living;
        return owner;
    }

    public long birth() { return entityData.get(BIRTH); }

    /** Qual clique ele esta dando, de 1 a 3, e desde quando. */
    public int blow() { return entityData.get(BLOW); }

    public long blowAt() { return entityData.get(BLOW_AT); }

    @Override public void tick() {
        if (level() instanceof net.minecraft.server.level.ServerLevel && owner instanceof ServerPlayer p) think(p);
        super.tick();
        if (level().isClientSide) return;
        if (owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != level()) discard();
        else if (level().getGameTime() >= until) pop();
    }

    private void think(ServerPlayer p) {
        long now = level().getGameTime(), age = now - birth(), blow = now - blowAt();
        if (age < 6) return;
        if (foe == null || !foe.isAlive() || !CombatTargets.valid(p, foe) || tickCount % 20 == 0)
            foe = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SEES, 4, SEES), e -> !(e instanceof GhostEntity) && CombatTargets.valid(p, e) && !BasicArea.spared(p, e))
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        // Sem inimigo ele imita quem ainda esta procurando: anda em volta do dono.
        double turn = side + age * .03;
        Vec3 goal = foe == null ? p.position().add(Math.cos(turn) * 3, 0, Math.sin(turn) * 3) : foe.position().add(Math.cos(turn) * 1.5, 0, Math.sin(turn) * 1.5);
        Vec3 way = goal.subtract(position()).multiply(1, 0, 1), face = (foe == null ? way : foe.position().subtract(position())).multiply(1, 0, 1);
        boolean near = foe != null && distanceTo(foe) < NEAR + foe.getBbWidth() / 2;
        if (face.lengthSqr() > .01) {
            float yaw = (float) Math.toDegrees(Math.atan2(-face.x, face.z));
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 24));
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
        }
        if (way.length() > .5) {
            Vec3 step = way.normalize().scale(near ? .05 : .13);
            setDeltaMovement(getDeltaMovement().add(step.x, horizontalCollision && onGround() ? .42 : 0, step.z));
        }
        int combo = blow();
        if (near && blow >= (combo == 0 ? 0 : combo == 3 ? 16 : 8)) {
            entityData.set(BLOW, combo % 3 + 1);
            entityData.set(BLOW_AT, now);
        } else if (near && combo > 0 && blow == Nunchaku.BLOW_AT[combo]) NunchakuSkills.ghostBlow(p, this, foe);
    }

    void pop() {
        if (owner instanceof ServerPlayer p) NunchakuSkills.popped(p, this, false);
        discard();
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { discard(); return true; }
        var by = source.getEntity();
        var owner = owner();
        if (by != null && (by == owner || owner != null && by.isAlliedTo(owner) || by instanceof GhostEntity)) return false;
        if (owner instanceof ServerPlayer p) NunchakuSkills.popped(p, this, true);
        discard();
        return true;
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() {}
    @Override public void knockback(double force, double x, double z) {}
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean isAffectedByPotions() { return false; }
    @Override protected void checkFallDamage(double y, boolean ground, BlockState state, net.minecraft.core.BlockPos at) {}
    @Override public boolean causeFallDamage(float distance, float scale, DamageSource source) { return false; }
    @Override public Component getDisplayName() { var owner = owner(); return owner == null ? super.getDisplayName() : owner.getDisplayName(); }
    @Override public PlayerTeam getTeam() { var owner = owner(); return owner == null ? null : owner.getTeam(); }
    @Override public Iterable<ItemStack> getArmorSlots() { var owner = owner(); return owner == null ? List.of() : owner.getArmorSlots(); }
    @Override public ItemStack getItemBySlot(EquipmentSlot slot) {
        var owner = owner();
        return owner == null || slot.getType() == EquipmentSlot.Type.HAND ? ItemStack.EMPTY : owner.getItemBySlot(slot);
    }
    @Override public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}
    @Override protected void dropAllDeathLoot(net.minecraft.server.level.ServerLevel level, DamageSource source) {}
    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }
}
