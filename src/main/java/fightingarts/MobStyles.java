package fightingarts;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Server thread only. Assignment persists in ForgeData. Combat state belongs to the loaded entity. */
public final class MobStyles {
    private MobStyles() {}
    private static final String KEY = "fightingarts_style";
    private static final Map<Mob, FighterGoal> ACTIVE = new IdentityHashMap<>();
    private static final Map<StyleId, TagKey<EntityType<?>>> TAGS = new EnumMap<>(StyleId.class);
    private static final ModConfigSpec.Builder CONFIG = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue ENABLED = CONFIG.define("enabled", true);
    static final ModConfigSpec.DoubleValue CHANCE = CONFIG.defineInRange("spawnChance", .12, 0, 1);
    static final ModConfigSpec.DoubleValue DAMAGE = CONFIG.defineInRange("damageScale", 1., .01, 10);
    static final ModConfigSpec.DoubleValue DEFENSE = CONFIG.defineInRange("defenseChance", .56, 0, 1);
    static final ModConfigSpec.DoubleValue PARRY = CONFIG.defineInRange("parryPrecision", .36, 0, 1);
    static final ModConfigSpec.DoubleValue HEALTH = CONFIG.defineInRange("awakeningHealth", .55, 0, 1);
    static final ModConfigSpec.IntValue CHARGE = CONFIG.defineInRange("awakeningCharge", 5, 1, 100);
    static final ModConfigSpec.IntValue DURATION = CONFIG.defineInRange("awakeningTicks", 500, 20, 6000);
    static final ModConfigSpec.IntValue DASH = CONFIG.defineInRange("dashCooldown", 38, 5, 600);
    static final ModConfigSpec.IntValue REGEN = CONFIG.defineInRange("energyPerSecond", -1, -1, 200);
    static final Map<StyleId, ModConfigSpec.IntValue> MASK = new EnumMap<>(StyleId.class);
    static final ModConfigSpec.IntValue REACTION = CONFIG.comment("Minimum ticks before reacting to a newly visible opponent (adds 0-3 ticks).")
            .defineInRange("reactionTicks",4,0,40);
    static final ModConfigSpec SPEC;
    static {
        CONFIG.push("skillMasks");
        for (StyleId style : StyleId.values()) {
            TAGS.put(style, TagKey.create(Registries.ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath("fightingarts", "fighters/" + style.id())));
            MASK.put(style, CONFIG.defineInRange(style.id(), 255, 0, 255));
        }
        CONFIG.pop();
        SPEC = CONFIG.build();
    }

    public interface Host { GoalSelector fightingarts$goals(); }

    public static StyleId style(Mob mob) {
        var goal = ACTIVE.get(mob);
        return goal == null ? null : goal.style;
    }

    public static void assign(Mob mob, StyleId style) {
        if (mob.level().isClientSide) throw new IllegalArgumentException("Server only");
        mob.getPersistentData().putString(KEY, style == null ? "off" : style.id());
        if (mob.isAddedToLevel()) install(mob, style);
    }

    private static void install(Mob mob, StyleId style) {
        detach(mob);
        if (style == null) return;
        FighterGoal goal = mob instanceof StyleBoss boss ? new MasterGoal(boss, style) : new FighterGoal(mob, style);
        ACTIVE.put(mob, goal);
        ((Host)mob).fightingarts$goals().addGoal(-10, goal);
    }

    private static void detach(Mob mob) {
        FighterGoal old = ACTIVE.remove(mob);
        if (old != null) {
            ((Host)mob).fightingarts$goals().removeGoal(old);
            if (!mob.isRemoved()) old.detach();
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)) return;
        var data = mob.getPersistentData();
        if (!data.contains(KEY) && ENABLED.get() && !Bodies.unshaken(mob)) {
            List<StyleId> pool = null;
            for (var entry : TAGS.entrySet()) if (mob.getType().is(entry.getValue())) {
                if (pool == null) pool = new ArrayList<>();
                pool.add(entry.getKey());
            }
            if (pool != null) data.putString(KEY, mob.getRandom().nextDouble() < CHANCE.get()
                    ? pool.get(mob.getRandom().nextInt(pool.size())).id() : "off");
        }
        for (StyleId style : StyleId.values()) if (style.id().equals(data.getString(KEY))) install(mob, style);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob mob) detach(mob);
    }

    @SubscribeEvent
    public static void resources(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide && ENABLED.get()) {
            var fighter = ACTIVE.get(mob);
            if (fighter != null) fighter.meters(mob.level().getGameTime());
        }
    }

    static FighterGoal opponent(LivingEntity target) { return ACTIVE.get(target); }

    @SubscribeEvent
    public static void defend(LivingIncomingDamageEvent event) {
        var goal = ACTIVE.get(event.getEntity());
        if (goal != null && goal.canUse()) goal.defend(event);
    }

    /** Modify scores in-place. Nonpositive scores veto a candidate. Only legal actions are offered. */
    public static final class Decision extends Event {
        public final Mob mob;
        public final LivingEntity target;
        public final StyleId style;
        public final int energy;
        public final boolean awakened, fist;
        public final Map<String, Double> scores = new LinkedHashMap<>();

        Decision(Mob mob, LivingEntity target, StyleId style, int energy, boolean awakened, boolean fist) {
            this.mob = mob;
            this.target = target;
            this.style = style;
            this.energy = energy;
            this.awakened = awakened;
            this.fist = fist;
        }
    }
}
