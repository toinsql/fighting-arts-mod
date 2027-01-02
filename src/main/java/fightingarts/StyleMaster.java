package fightingarts;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Waits at the edge of the arena, teaches, and steps onto the sand when the time has come. One body for every style. */
public class StyleMaster extends PathfinderMob {
    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(StyleMaster.class, EntityDataSerializers.STRING);
    /** Away while the boss, which is the same person, fights. */
    private static final EntityDataAccessor<Boolean> AWAY = SynchedEntityData.defineId(StyleMaster.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TALKER = SynchedEntityData.defineId(StyleMaster.class, EntityDataSerializers.INT);
    /** Where the middle of the arena is, or null for a master that was placed alone. */
    BlockPos arena;
    Vec3 home;
    float homeYaw;

    public StyleMaster(EntityType<? extends StyleMaster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STYLE, "santoryu").define(AWAY, false).define(TALKER, 0);
    }

    public StyleId style() { StyleId s = Masters.style(entityData.get(STYLE)); return s == null ? StyleId.SANTORYU : s; }
    void teach(StyleId style) { entityData.set(STYLE, style.id()); }
    public boolean away() { return entityData.get(AWAY); }
    void away(boolean gone) { entityData.set(AWAY, gone); }
    void talking(Entity to) { entityData.set(TALKER, to == null ? 0 : to.getId() + 1); }

    /** Whether the crowns of the trees around were cut once. */
    boolean swept;

    void settle(Vec3 at, float yaw, BlockPos middle) {
        home = at;
        homeYaw = yaw;
        arena = middle;
        moveTo(at.x, at.y, at.z, yaw, 0);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    @Override public void tick() {
        super.tick();
        Entity talker = entityData.get(TALKER) == 0 ? null : level().getEntity(entityData.get(TALKER) - 1);
        Player near = talker == null && !level().isClientSide && tickCount % 10 == 0 ? level().getNearestPlayer(this, 7) : null;
        if (!level().isClientSide) {
            if (home == null) { home = position(); homeYaw = getYRot(); }
            if (!swept && arena != null && tickCount % 20 == 5) swept = Dojo.sweep((net.minecraft.server.level.ServerLevel) level(), arena);
            if (talker == null && tickCount % 10 == 0) {
                float want = near == null ? homeYaw : yawTo(near);
                lookYaw = want;
            }
            if (talker != null) lookYaw = yawTo(talker);
            float yaw = Mth.rotLerp(.18f, getYRot(), lookYaw);
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            if (distanceToSqr(home) > .6 && !level().isClientSide) moveTo(home.x, home.y, home.z, yaw, 0);
            if (tickCount % 40 == 1 && level() instanceof ServerLevel world) DojoBook.of(world).know(this);
        }
    }
    private float lookYaw;

    private float yawTo(Entity e) { return (float) Math.toDegrees(Math.atan2(e.getZ() - getZ(), e.getX() - getX())) - 90; }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || away()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) MasterTalk.open(server, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public Component getName() {
        Masters.Master m = level().isClientSide ? null : Masters.of(style());
        return m == null ? super.getName() : Component.translatable(m.name());
    }

    @Override public boolean isInvulnerableTo(DamageSource source) { return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY); }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPickable() { return !away() && super.isPickable(); }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean canBeSeenAsEnemy() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Style", style().id());
        tag.putBoolean("Swept", swept);
        if (arena != null) tag.putLong("Arena", arena.asLong());
        if (home != null) {
            tag.putDouble("HomeX", home.x);
            tag.putDouble("HomeY", home.y);
            tag.putDouble("HomeZ", home.z);
            tag.putFloat("HomeYaw", homeYaw);
        }
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        StyleId style = Masters.style(tag.getString("Style"));
        // A dojo from before this rule may already hold what players built.
        swept = !tag.contains("Swept") || tag.getBoolean("Swept");
        if (style != null) teach(style);
        if (tag.contains("Arena")) arena = BlockPos.of(tag.getLong("Arena"));
        if (tag.contains("HomeX")) {
            home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
            homeYaw = tag.getFloat("HomeYaw");
        }
    }
}
