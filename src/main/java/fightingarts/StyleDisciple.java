package fightingarts;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;

/** A student of a master. Fights with the style, and lives only as long as the trial. */
public class StyleDisciple extends PathfinderMob {
    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(StyleDisciple.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(StyleDisciple.class, EntityDataSerializers.INT);
    /** Only practises: it does not fall, and it strikes softly. */
    boolean sparring;

    public StyleDisciple(EntityType<? extends StyleDisciple> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, .3)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, .2);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STYLE, "santoryu").define(RANK, 0);
    }

    @Override protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); }

    public StyleId style() { StyleId s = Masters.style(entityData.get(STYLE)); return s == null ? StyleId.SANTORYU : s; }
    /** 0 is a student, 1 the one that guards like a wall. */
    public int rank() { return entityData.get(RANK); }

    void dress(StyleId style, int rank) {
        entityData.set(STYLE, style.id());
        entityData.set(RANK, rank);
        if (rank > 0) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(110);
            getAttribute(Attributes.SCALE).setBaseValue(1.3);
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(.8);
        }
        setHealth(getMaxHealth());
        MobStyles.assign(this, style);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (sparring && source.getEntity() instanceof LivingEntity && amount >= getHealth()) {
            super.hurt(source, Math.max(0, getHealth() - 1));
            setHealth(getMaxHealth());
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override public int getBaseExperienceReward() { return rank() > 0 ? 20 : 8; }
}
