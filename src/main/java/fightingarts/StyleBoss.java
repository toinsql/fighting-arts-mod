package fightingarts;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The master on the sand. Form 0 is the duel: a person, somewhat larger than others. Form 1 is the full strength: a giant.
 * Each has its own stance. Parries and blows wear it out, and while it is broken the body kneels and takes more.
 */
public class StyleBoss extends PathfinderMob {
    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(StyleBoss.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Component> TITLE = SynchedEntityData.defineId(StyleBoss.class, EntityDataSerializers.COMPONENT);
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(StyleBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(StyleBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> STANCE = SynchedEntityData.defineId(StyleBoss.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(StyleBoss.class, EntityDataSerializers.INT);
    public static final int WAITING = 0, FIGHTING = 1, BROKEN = 2, RISING = 3, LAST_STAND = 4, YIELDED = 5, TURNING = 6;
    /** Between the two lives of the full strength: the master rises, then the player. */
    public static final int TURN_TICKS = 74, TURN_BURST = 32, TURN_PLAYER = 54;
    static final int BROKEN_TICKS = 62;
    /** The full strength comes up from the size of the duel within this time. */
    public static final int RISE_TICKS = 30;
    private static final double[] SCALE = {1.5, 2.4}, HEALTH = {610, 560}, TOUGH = {190, 290};
    /** A whole life should last about this many seconds, for the easiest and the hardest style, however strong the arm is. */
    private static final double[][] PACE = {{120, 170}, {120, 170}};

    MasterTrial trial;
    private double power = 1;
    private long brokenUntil, calm, risen, turnedAt;
    private boolean awakeAtOnce;
    private double hardness, breath = -1;
    private long breathed;
    private int fury;
    private float wanted = 1;

    public StyleBoss(EntityType<? extends StyleBoss> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.MOVEMENT_SPEED, .34)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ARMOR, 4);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STYLE, "santoryu").define(TITLE, Component.empty()).define(FORM, 0).define(PHASE, 1).define(STANCE, 0f).define(STATE, WAITING);
    }

    @Override protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); }

    public StyleId style() { StyleId s = Masters.style(entityData.get(STYLE)); return s == null ? StyleId.SANTORYU : s; }
    public int form() { return entityData.get(FORM); }
    public int phase() { return entityData.get(PHASE); }
    /** At full strength some masters leave their body behind: a scarecrow, an angel, a flower. */
    static boolean beastly(StyleId style) { return style == StyleId.ENXADA || style == StyleId.MATERIA || style == StyleId.FLOWERY || style == StyleId.BASTAO || style == StyleId.YOYO; }
    public boolean beast() {
        return form() == 1 && beastly(style()) && state() != WAITING && state() != YIELDED && (state() != RISING || getScale() > (SCALE[0] + SCALE[1]) / 2);
    }
    public int state() { return entityData.get(STATE); }
    /** How worn out the stance is, 0 to 1. */
    public float stance() { return entityData.get(STANCE); }
    public Component title() { return entityData.get(TITLE); }
    void state(int value) { entityData.set(STATE, value); }

    /** The harder the style, the more the master takes and gives. */
    void prepare(Masters.Master master, int form, int players) {
        entityData.set(STYLE, master.style().id());
        entityData.set(FORM, form);
        entityData.set(TITLE, Component.translatable(form == 0 ? "gui.fightingarts.master.duel" : "gui.fightingarts.master.full", Component.translatable(master.title())));
        setCustomName(Component.translatable(master.name()));
        if (form == 1 && beastly(master.style())) {
            setCustomName(Component.translatable(master.beastName()));
            if (!master.beastTitle().isEmpty()) entityData.set(TITLE, Component.translatable(master.beastTitle()));
        }
        hardness = master.difficulty();
        power = .95 + hardness * .75;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH[form] * master.life(form) * (.75 + master.difficulty() * .9) * (1 + .5 * (players - 1)) * Mastery.BOSS_HEALTH.get());
        getAttribute(Attributes.SCALE).setBaseValue(SCALE[0]);
        setHealth(getMaxHealth());
        MobStyles.assign(this, master.style());
    }

    double power() { return power * Mastery.BOSS_DAMAGE.get(); }
    MasterGoal mind() { return MobStyles.opponent(this) instanceof MasterGoal goal ? goal : null; }
    boolean broken() { return state() == BROKEN; }
    /** 0 to 3: one more for each quarter of a life that is gone. */
    int fury() { return fury; }

    /**
     * Blows that come faster than the fight should go count less, so that a strong arm cannot skip the fight. What is
     * earned by breaking the stance or by waiting for the opening costs only half of it.
     */
    private float paced(float dealt, boolean earned) {
        long now = level().getGameTime();
        double most = getMaxHealth() * .1, second = getMaxHealth() / (PACE[form()][0] + (PACE[form()][1] - PACE[form()][0]) * hardness);
        breath = breath < 0 ? most : Math.min(most, breath + (now - breathed) / 20. * second);
        breathed = now;
        double price = earned ? .5 : 1, free = Math.min(dealt, breath / price);
        breath -= free * price;
        return (float) (free + (dealt - free) * .3);
    }

    /** Every quarter of a life makes it angrier. */
    private void rage() {
        int next = Math.clamp((int) ((1 - getHealth() / getMaxHealth()) * 4), 0, 3);
        if (next <= fury || state() != FIGHTING) return;
        fury = next;
        if (mind() != null) mind().surge(level().getGameTime());
    }
    boolean acting() { return state() == FIGHTING || state() == LAST_STAND; }

    void rise() {
        state(RISING);
        risen = level().getGameTime();
        if (mind() != null) mind().gather(risen, RISE_TICKS / 2, RISE_TICKS);
        if (level() instanceof ServerLevel world)
            MasterNetwork.fx(world, new MasterNetwork.Fx(MasterNetwork.Fx.Kind.RISE, style(), getId(), position(), position(), 9, 1, RISE_TICKS, false));
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        long now = level().getGameTime();
        MasterGoal mind = mind();
        if (state() == RISING) {
            double t = Math.clamp((now - risen) / (double) RISE_TICKS, 0, 1);
            getAttribute(Attributes.SCALE).setBaseValue(SCALE[0] + (SCALE[1] - SCALE[0]) * t * t * (3 - 2 * t));
            if (t >= .5 && !awakeAtOnce) {
                // The full strength is awake before the first blow falls.
                awakeAtOnce = true;
                if (mind != null) mind.awake(now);
            }
        }
        if (state() == TURNING) turning(now, mind);
        if (broken() && now >= brokenUntil) {
            state(FIGHTING);
            entityData.set(STANCE, 0f);
            if (mind != null) mind.stoodUp(now);
            rage();
        } else if (state() == FIGHTING && now > calm && stance() > 0) entityData.set(STANCE, Math.max(0, stance() - .0035f));
        if (form() == 0 && state() == FIGHTING && phase() == 1 && getHealth() < getMaxHealth() * .6f) {
            entityData.set(PHASE, 2);
            if (mind != null) mind.turned(now);
            if (trial != null) trial.heat(2);
        }
        if (mind != null) mind.hazards(now);
    }

    void strain(double points) {
        if (state() != FIGHTING || mind() != null && mind().waking) return;
        calm = level().getGameTime() + 70;
        float next = (float) (stance() + points / TOUGH[form()]);
        entityData.set(STANCE, Math.min(1, next));
        if (next >= 1) shatter(BROKEN_TICKS);
    }

    void shatter(int ticks) {
        long now = level().getGameTime();
        brokenUntil = now + ticks;
        entityData.set(STANCE, 1f);
        state(BROKEN);
        if (mind() != null) mind().knelt(now, ticks);
        if (level() instanceof ServerLevel world)
            MasterNetwork.fx(world, new MasterNetwork.Fx(MasterNetwork.Fx.Kind.BROKEN, style(), getId(), position(), position(), getBbHeight(), 1, ticks, false));
        playSound(CombatSounds.PARRY.get(), 2, .55f);
    }

    /** The prey turned the blade away. The great blows open more. */
    void parried(ServerPlayer player) {
        MasterGoal mind = mind();
        if (mind != null && mind.waking) return;
        strain(mind == null ? 22 : mind.parryWorth());
        if (mind != null) mind.turnedAway(player);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        // Only who stands on the sand may touch the master.
        if (!(source.getEntity() instanceof ServerPlayer player) || trial == null || !trial.fights(player)) return false;
        if (!acting() && !broken()) return false;
        if (state() == LAST_STAND) return false;
        // No single blow decides a duel.
        // Who made the life shorter in the settings wants a shorter fight.
        // Who waited for the own turn strikes harder in it.
        boolean open = mind() != null && mind().hush(level().getGameTime());
        float cap = getMaxHealth() * (broken() ? .045f : open ? .035f : .02f) / (float) Math.min(1, Mastery.BOSS_HEALTH.get());
        float dealt = Math.min(amount * (broken() || open ? 1.5f : mind() != null && mind().waking ? .25f : 1), cap);
        dealt = paced(dealt, broken() || open);
        float before = getHealth();
        boolean last = form() == 1 && phase() == 2;
        if (last && before - dealt <= getMaxHealth() * .12f) dealt = Math.max(0, before - getMaxHealth() * .12f);
        boolean met = super.hurt(source, Math.min(dealt, Math.max(.01f, before - 1)));
        if (!met) return false;
        strain(2.2 + amount * .55);
        MasterGoal mind = mind();
        if (mind != null) mind.touched(player);
        if (last && getHealth() <= getMaxHealth() * .125f) {
            entityData.set(PHASE, 3);
            state(LAST_STAND);
            if (mind != null) mind.lastStand(level().getGameTime());
        } else if (getHealth() <= 1.5f || before - dealt <= 1) { if (form() == 1 && phase() == 1) turn(); else kneel(); }
        else rage();
        return true;
    }

    /** The first life is over. It was only the first. */
    private void turn() {
        if (state() == TURNING) return;
        state(TURNING);
        entityData.set(STANCE, 0f);
        setHealth(1);
        fury = 0;
        breath = -1;
        turnedAt = level().getGameTime();
        if (mind() != null) mind().knelt(turnedAt, TURN_BURST - 12);
        if (trial != null) trial.turn();
    }

    private void turning(long now, MasterGoal mind) {
        long t = now - turnedAt;
        if (t == TURN_BURST - 12) {
            if (mind != null) mind.gather(now, 12, 26);
            if (level() instanceof ServerLevel world)
                MasterNetwork.fx(world, new MasterNetwork.Fx(MasterNetwork.Fx.Kind.RISE, style(), getId(), position(), position(), 11, 1, 12, false));
        }
        if (t == TURN_BURST) {
            entityData.set(PHASE, 2);
            if (mind != null) mind.awake(now);
            if (trial != null) trial.heat(3);
        }
        if (t > TURN_BURST) setHealth(Math.max(getHealth(), getMaxHealth() * Math.min(1, (t - TURN_BURST) / 30f)));
        if (t >= TURN_TICKS) {
            setHealth(getMaxHealth());
            state(FIGHTING);
            if (mind != null) mind.stoodUp(now);
        }
    }

    /** A master does not die, but kneels. */
    private void kneel() {
        if (state() == YIELDED) return;
        state(YIELDED);
        clearFire();
        setHealth(1);
        if (mind() != null) mind().knelt(level().getGameTime(), 20000);
        if (trial != null) trial.bossFell();
    }

    List<ServerPlayer> prey() { return trial == null ? List.of() : trial.fighters(); }

    @Override public void setTarget(net.minecraft.world.entity.LivingEntity target) { super.setTarget(target); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(double x, double y, double z) {}
    @Override public void push(Entity other) {}
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override public boolean shouldShowName() { return false; }
    /** When the clip of this move strikes by itself, or 0. */
    /**
     * A master may use every clip of its style: "=name" plays it as it is, "=name@9" strikes with its ninth tick in the
     * moment of the blow and "=name~" goes round.
     */
    public static String raw(String action) {
        int end = action.indexOf('@');
        return action.substring(1, end > 0 ? end : action.endsWith("~") ? action.length() - 1 : action.length());
    }

    public static int natural(StyleId style, String action, int combo) {
        if (action.startsWith("=")) return action.indexOf('@') > 0 ? Integer.parseInt(action.substring(action.indexOf('@') + 1)) : 0;
        for (MobTechnique t : MobTechnique.kit(style)) if (t.id().equals(action)) return t.contactTick(style, combo);
        return 0;
    }

    Vec3 flat() { return Vec3.directionFromRotation(0, getYRot()); }
}
