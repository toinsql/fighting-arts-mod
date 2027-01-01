package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Takes every blow, tells how hard it was and stands up again. */
public class TrainingDummy extends Mob {
    private static final EntityDataAccessor<Float> LAST = SynchedEntityData.defineId(TrainingDummy.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TOTAL = SynchedEntityData.defineId(TrainingDummy.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HITS = SynchedEntityData.defineId(TrainingDummy.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FROM = SynchedEntityData.defineId(TrainingDummy.class, EntityDataSerializers.FLOAT);
    /** A row of blows ends after this many ticks of rest. */
    static final int REST = 80;
    private static final int STAND = 1000;
    private long struck = -1000;
    /** Client side: how the post swings. */
    public float lean, leanBefore, push, spin, spinBefore, turn;
    private int seen;

    public TrainingDummy(EntityType<? extends TrainingDummy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, STAND).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LAST, 0f).define(TOTAL, 0f).define(HITS, 0).define(FROM, 0f);
    }

    public float last() { return entityData.get(LAST); }
    public float total() { return entityData.get(TOTAL); }
    public int hits() { return entityData.get(HITS); }
    public float from() { return entityData.get(FROM); }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!(source.getEntity() instanceof Player) || amount <= 0) return false;
        return super.hurt(source, Math.min(amount, getHealth() - 1));
    }

    @Override protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float taken = Math.max(0, lastHealth - getHealth());
        // It stands up again in the next tick: whoever counts the blow looks at the life right after it.
        lastHealth = getHealth();
        long now = level().getGameTime();
        boolean fresh = now - struck > REST;
        struck = now;
        entityData.set(LAST, taken);
        entityData.set(TOTAL, fresh ? taken : total() + taken);
        Vec3 at = source.getSourcePosition();
        if (at != null) entityData.set(FROM, (float) Math.toDegrees(Math.atan2(getZ() - at.z, getX() - at.x)));
        entityData.set(HITS, fresh ? 1 : hits() + 1);
        if (level() instanceof ServerLevel world) {
            world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()),
                    getX(), getY() + 1.2, getZ(), 5 + (int) Math.min(18, taken), .22, .35, .22, .05);
            playSound(SoundEvents.WOOL_BREAK, .8f, .7f + random.nextFloat() * .2f);
            playSound(SoundEvents.BAMBOO_WOOD_HIT, .7f, .8f + random.nextFloat() * .3f);
        }
    }
    private float lastHealth = STAND;

    @Override public void tick() {
        super.tick();
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
        if (!level().isClientSide) {
            if (getHealth() < getMaxHealth()) setHealth(getMaxHealth());
            lastHealth = getMaxHealth();
            if (hits() > 0 && level().getGameTime() - struck > REST) entityData.set(HITS, 0);
            return;
        }
        leanBefore = lean;
        spinBefore = spin;
        if (hits() != seen) {
            if (hits() > 0) {
                push += Math.min(26, 9 + last() * 1.1f);
                turn += (random.nextBoolean() ? 1 : -1) * Math.min(40, last() * 2.2f);
            }
            seen = hits();
        }
        // A spring: fast away from the blow, then back past the middle a few times.
        push += -lean * .42f;
        push *= .74f;
        lean = Math.clamp(lean + push, -55, 55);
        turn *= .86f;
        spin += turn;
        spin *= .93f;
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown() || MasterTrial.keeps(this)) return InteractionResult.PASS;
        if (!level().isClientSide) {
            if (!player.hasInfiniteMaterials() && !player.getInventory().add(new ItemStack(MasterContent.DUMMY_ITEM.get()))) spawnAtLocation(MasterContent.DUMMY_ITEM.get());
            playSound(SoundEvents.WOOD_BREAK, 1, 1);
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override public void push(double x, double y, double z) {}
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean canBeSeenAsEnemy() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public ItemStack getPickResult() { return new ItemStack(MasterContent.DUMMY_ITEM.get()); }
    @Override protected void playHurtSound(DamageSource source) {}
    /** Set by a dojo, so that the place keeps its dummies. */
    void belongs() { getPersistentData().putBoolean("fightingarts_dojo", true); }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHealth(getMaxHealth());
    }

    static final class Placer extends Item {
        Placer(Properties p) { super(p); }

        @Override public InteractionResult useOn(UseOnContext c) {
            if (c.getClickedFace() == Direction.DOWN) return InteractionResult.FAIL;
            Level level = c.getLevel();
            Vec3 at = Vec3.atBottomCenterOf(c.getClickedPos().relative(c.getClickedFace()));
            if (!level.noCollision(MasterContent.DUMMY.get().getDimensions().makeBoundingBox(at))) return InteractionResult.FAIL;
            if (level instanceof ServerLevel world) {
                TrainingDummy dummy = MasterContent.DUMMY.get().create(world);
                if (dummy == null) return InteractionResult.FAIL;
                float yaw = Math.round((c.getRotation() + 180) / 22.5f) * 22.5f;
                dummy.moveTo(at.x, at.y, at.z, yaw, 0);
                dummy.setYBodyRot(yaw);
                dummy.setYHeadRot(yaw);
                world.addFreshEntity(dummy);
                dummy.playSound(SoundEvents.ARMOR_STAND_PLACE, .8f, .8f);
                c.getItemInHand().consume(1, c.getPlayer());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
