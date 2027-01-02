package fightingarts;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import static fightingarts.EnxadaNetwork.Visual.*;

/** Server-side actions for the single-hoe style. */
public final class EnxadaSkills {
    public static final int COMBO_WINDOW = 16;
    public static final int SLIDE_JUMP = -9;
    public static final int CANCEL_AIM = -10;
    public static final int[] COST = {1, 30, 50, 1, 75, 50, 125, 15};
    public static final int CROW_UPGRADE_COST = 5;
    public static final int[] COOLDOWN = {300, 200, 300, 100, 400, 400, 700, 300};
    public static final int BURIED_ACTION = 11;
    public static final double FOG_RADIUS = 20;
    private static final int FOG_AIM = 12;
    private static final int GRAB = 10;
    private static final int STUN_TICKS = 60;
    public static final double GRAB_SPEED = 1.25;
    private static final int GRAB_DURATION = (int)Math.ceil(EnxadaAnimationTiming.seconds("skill1") * 20 / GRAB_SPEED);
    private static final int GRAB_THROW = (int)Math.ceil(29 / GRAB_SPEED);
    private static final double CONE_COS = Math.cos(Math.toRadians(32.5));
    private static final String SOULS = "fightingarts_enxada_souls";
    private static final String READY = "fightingarts_enxada_ready";
    private static final String CROW_READY = "fightingarts_enxada_crow_ready";
    private static final ResourceLocation MOVEMENT = id("enxada_movement");
    private static final ResourceLocation STEP = id("enxada_step");
    static final ResourceKey<DamageType> PERIODIC_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("enxada_periodic"));
    private static final ResourceKey<DamageType> FOLLOW_UP = ResourceKey.create(Registries.DAMAGE_TYPE, id("enxada_follow_up"));
    static final ResourceKey<DamageType> FOG_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("enxada_fog"));
    private static final Map<ServerPlayer, Combat> COMBAT = new WeakHashMap<>();
    private static final Map<LivingEntity, Action> RESTRAINED = new WeakHashMap<>();
    private static final Map<LivingEntity, Bleed> BLEEDING = new WeakHashMap<>();
    private static final Map<LivingEntity, Flight> BALLISTIC = new WeakHashMap<>();

    private EnxadaSkills() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, path);
    }

    public static boolean allows(StyleMode mode, int skill) {
        return switch (mode) {
            case SIMPLE -> skill == 4;
            case COMMON -> skill >= 1 && skill <= 4;
            case AWAKENED -> skill >= 1 && skill <= 8;
            default -> false;
        };
    }

    static boolean busy(ServerPlayer player) {
        var combat = COMBAT.get(player);
        return combat != null && combat.action != null;
    }

    static boolean fogAttackOnly(ServerPlayer player) {
        var combat = COMBAT.get(player);
        return combat != null && combat.action != null && fogAttackOnly(combat.action.id);
    }

    public static boolean fogAttackOnly(int action) {
        return action == 7 || action == FOG_AIM;
    }

    static boolean restrained(LivingEntity entity) { return !entity.level().isClientSide && RESTRAINED.containsKey(entity); }

    private static Combat combat(ServerPlayer player) { return COMBAT.computeIfAbsent(player, Combat::new); }

    static boolean recoveryTick(ServerPlayer player, boolean awakened, long now) {
        Combat c = combat(player);
        if (c.action != null && (c.action.id == 1 || c.action.id == 4)) return false;
        if (SantoryuSkills.energy(player) >= SantoryuSkills.MAX_ENERGY || StyleDefense.guarding(player)) return false;
        if (now >= c.nextPlantCheck) {
            c.nextPlantCheck = now + 10;
            c.nearPlants = nearPlants(player);
        }
        // Units of 1/40 energy give 2, 3, 3 or 4.5 energy per second.
        c.regeneration += (awakened ? 6 : 4) * (c.nearPlants ? 3 : 2) / 2;
        if (c.regeneration < 40) return false;
        c.regeneration -= 40;
        return true;
    }

    private static boolean nearPlants(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -4, -4), center.offset(4, 4, 4))) {
            if (pos.distSqr(center) > 16 || !player.level().hasChunkAt(pos)) continue;
            var state = player.level().getBlockState(pos);
            if (state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS) || state.is(Blocks.NETHER_WART)
                    || state.is(Blocks.COCOA) || state.is(Blocks.PUMPKIN_STEM) || state.is(Blocks.MELON_STEM)
                    || state.is(Blocks.ATTACHED_PUMPKIN_STEM) || state.is(Blocks.ATTACHED_MELON_STEM)) return true;
        }
        return false;
    }

    static float weaponDamage(ServerPlayer player) {
        var original = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (original == null) return 6;
        var damage = new AttributeInstance(Attributes.ATTACK_DAMAGE, ignored -> {});
        damage.replaceFrom(original);
        player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ATTACK_DAMAGE)) damage.removeModifier(modifier.id());
        });
        StyleWeapons.of(player).getItem(0).forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ATTACK_DAMAGE)) damage.addOrUpdateTransientModifier(modifier);
        });
        return (float) damage.getValue() + 5;
    }

    static void normalAttack(ServerPlayer player, int combo) {
        combat(player).strike = new Strike(combo, player.level().getGameTime() + 2, weaponDamage(player), weapon(player), new HashSet<>());
    }

    private static List<ItemStack> weapon(ServerPlayer player) {
        return List.of(StyleWeapons.of(player).getItem(0).copy());
    }

    static void bloom(ServerPlayer player) {
        visual(player, BLOOM, player.position(), forward(player), -1, 36, 0);
    }

    static void parry(ServerPlayer player, Vec3 contact, Vec3 towardAttack) {
        visual(player, PARRY, contact, towardAttack, -1, 10, 0);
    }

    static void use(ServerPlayer player, int input) {
        Combat c = combat(player);
        Action current = c.action;
        StyleState style = StyleService.current(player);
        long now = player.level().getGameTime();
        if (input == SLIDE_JUMP) {
            if (current != null && current.id == 4 && player.onGround() && available(player, style)) {
                c.softLandingUntil = now + 60;
                launch(player, 5, 0, Vec3.ZERO);
                visual(player, SLIDE_FLIGHT, player.position(), Vec3.ZERO, player.getId(), 60, 0);
            }
            return;
        }
        if (input == -1 || input == -4) {
            if (current != null && current.id == -input) finish(player, c);
            return;
        }
        if (input == -6) {
            if (current != null && current.id == 6) confirmBurial(player, c, current);
            return;
        }
        if (input == -7) {
            if (current != null && current.id == FOG_AIM) confirmFog(player, c, current, now);
            return;
        }
        if (input == CANCEL_AIM) {
            if (current != null && (current.id == 6 || current.id == FOG_AIM)) finish(player, c);
            return;
        }
        if (!available(player, style) || !allows(style.mode(), input) || current != null
                || StyleDefense.guarding(player) || StyleDefense.disarmed(player)
                || StyleService.isAttackLocked(style.phase(), style.combo(), now - style.comboStart())) return;
        if (now < c.ready[input - 1]) return;
        if (!Mastery.mayUse(player, StyleId.ENXADA, input)) return;
        if (input == 8) {
            summonCrow(player, c, now);
            return;
        }
        boolean simple = style.mode() == StyleMode.SIMPLE;
        if ((input == 1 || input == 3 || input == 4) && (!player.onGround() || player.isInWater() || player.isInLava())) return;
        if (simple ? !SantoryuSkills.hasSimpleCharge(player, now) : SantoryuSkills.energy(player) < COST[input - 1]) return;
        var action = new Action(input, player, style.mode() == StyleMode.AWAKENED, simple, weaponDamage(player));
        Mastery.used(player, StyleId.ENXADA, input);
        if (input == 5) {
            List<LivingEntity> targets = targets(player, player.getBoundingBox().inflate(10)).stream()
                    .filter(target -> target.distanceToSqr(player) <= 100)
                    .sorted(Comparator.comparingDouble(player::distanceToSqr)).toList();
            if (targets.isEmpty()) return;
            for (LivingEntity target : targets) c.vines.add(new Vine(player.position(), target, now));
            animate(player, EnxadaNetwork.Animation.VINES, 103);
        }
        if (input == 7) {
            action.id = FOG_AIM;
            action.target = aimedTarget(player, FOG_RADIUS);
        }
        if (input != 1 && input != 4 && input != 6 && input != 7) {
            SantoryuSkills.spendEnergy(player, COST[input - 1]);
            c.ready[input - 1] = now + COOLDOWN[input - 1];
        }
        CombatBuffer.clear(player);
        if (input != 5) c.action = action;
        if (input == 1 || input == 4) {
            if (simple) SantoryuSkills.spendDefenseResource(player, StyleMode.SIMPLE);
            else SantoryuSkills.spendEnergy(player, 1);
            if (input == 4) visual(player, SLIDING, player.position(), Vec3.ZERO, player.getId(), 12, 0);
            animate(player, input == 4 ? EnxadaNetwork.Animation.SLIDE : EnxadaNetwork.Animation.CHARGE, 24);
        } else if (input == 3) {
            shortHop(player, false);
            animate(player, EnxadaNetwork.Animation.CHOP_PREPARE, 8);
        } else if (input == 6) {
            action.target = aimedTarget(player, 10);
        } else if (input == 2) {
            animate(player, EnxadaNetwork.Animation.HIT_ONE, 12);
        }
        setMovement(player, movementMultiplier(action.id, style.mode()));
        sync(player, c);
    }

    private static boolean available(ServerPlayer player, StyleState style) {
        return style != null && StyleService.canAct(player, StyleId.ENXADA)
                && !player.getAbilities().flying && !player.isFallFlying();
    }

    public static double movementMultiplier(int action, StyleMode mode) {
        return switch (action) {
            case 1 -> 2.5;
            case 4 -> mode == StyleMode.SIMPLE ? 1.5 : mode == StyleMode.AWAKENED ? 4 : 3;
            case 7 -> 1.5;
            default -> 1;
        };
    }

    private static void setMovement(Player player, double multiplier) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        var current = speed.getModifier(MOVEMENT);
        if (multiplier == 1) {
            if (current != null) speed.removeModifier(MOVEMENT);
            var step = player.getAttribute(Attributes.STEP_HEIGHT);
            if (step != null) step.removeModifier(STEP);
        } else if (current == null || current.amount() != multiplier - 1) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(MOVEMENT, multiplier - 1,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            var step = player.getAttribute(Attributes.STEP_HEIGHT);
            if (step != null && step.getValue() < 1.125)
                step.addOrUpdateTransientModifier(new AttributeModifier(STEP, 1.125 - step.getValue(), AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Combat c = COMBAT.get(player);
        if (c == null) return;
        long now = player.level().getGameTime();
        if (!available(player, StyleService.current(player))) {
            if (c.strike != null || c.action != null || !c.vines.isEmpty() || !c.waves.isEmpty() || !c.thorns.isEmpty() || c.hasCrows())
                cancel(player);
            return;
        }
        // A hit can synchronously kill the caster, and the death handler clears the live lists.
        for (Vine vine : List.copyOf(c.vines))
            if (player.isAlive() && tickVine(player, vine, now)) c.vines.remove(vine);
        for (Wave wave : List.copyOf(c.waves))
            if (player.isAlive() && tickWave(player, wave)) c.waves.remove(wave);
        for (Thorns thorns : List.copyOf(c.thorns))
            if (player.isAlive() && tickThorns(player, thorns, now)) c.thorns.remove(thorns);
        if (c.hasCrows()) followCrows(player, c, now);
        if (c.strike != null && now >= c.strike.impact()) {
            Strike hit = c.strike;
            boolean across = hit.combo() == 1, begins = now == hit.impact();
            if (!across || !begins) c.strike = null;
            if (player.isAlive() && !StyleDefense.disarmed(player) && !StyleDefense.guarding(player))
                strike(player, hit, across ? BasicArea.Blow.HOE_ACROSS : BasicArea.Blow.HOE_DOWN, begins ? .6 : 1, begins);
        }
        if (c.action != null) tickAction(player, c, c.action, now);
        if (now % 20 == 0) sync(player, c);
    }

    private static void tickAction(ServerPlayer player, Combat c, Action a, long now) {
        if (player.level() != a.level || StyleDefense.disarmed(player)) {
            finish(player, c);
            return;
        }
        int elapsed = (int) (now - a.start);
        switch (a.id) {
            case 1 -> tickCharge(player, c, a, elapsed);
            case 2 -> {
                if (elapsed == 3) slash(player, c, a);
                if (elapsed >= 12) finish(player, c);
            }
            case 3 -> tickChop(player, c, a, now);
            case 4 -> tickSlide(player, c, a, elapsed);
            case 6, FOG_AIM -> {
                LivingEntity selected = aimedTarget(player, a.id == 6 ? 10 : FOG_RADIUS);
                if (selected != a.target) {
                    a.target = selected;
                    sync(player, c);
                }
            }
            case 7 -> tickFog(player, c, a, now);
            case GRAB -> tickGrab(player, c, a, now);
            case BURIED_ACTION -> tickBuried(player, c, a, now);
            default -> finish(player, c);
        }
    }

    private static void tickCharge(ServerPlayer player, Combat c, Action action, int elapsed) {
        if (elapsed % 8 == 0) animateSustained(player, EnxadaNetwork.Animation.CHARGE, action.start);
        LivingEntity target = contact(player, action.last, 1.1, null);
        action.last = player.position();
        if (target != null && hurt(player, target, action.damage * 2.5f, true, null, action.weapons, 1)) {
            if (c.action != action) return;
            player.swing(InteractionHand.MAIN_HAND, true);
            sound(player, CombatSounds.HOE_CHOP);
            blood(player, target, false, 1, 14);
            BLEEDING.put(target, new Bleed(player, player.level().getGameTime(), 2, false));
            if (action.awakened && target.isAlive() && Bodies.unshaken(target)) {
                // It cannot be swung around, so the wound of the throw opens at once.
                var wound = new Bleed(player, player.level().getGameTime(), 3, false);
                BLEEDING.put(target, wound);
            }
            if (action.awakened && target.isAlive() && !restrained(target) && !Bodies.unshaken(target)) {
                action.id = GRAB;
                action.start = player.level().getGameTime();
                action.anchor = player.position();
                c.ready[0] = action.start + COOLDOWN[0];
                action.target = target;
                RESTRAINED.put(target, action);
                visual(player, GRABBED, target.position(), Vec3.ZERO, target.getId(), GRAB_THROW, 0);
                animate(player, EnxadaNetwork.Animation.GRAB, GRAB_DURATION);
                setMovement(player, 1);
                sync(player, c);
            } else {
                finish(player, c);
                animate(player, EnxadaNetwork.Animation.HIT_ONE, 12);
            }
            return;
        }
        if (player.isInWater() || player.isInLava()
                || elapsed > 0 && elapsed % 2 == 0 && !SantoryuSkills.spendEnergy(player, 1)) finish(player, c);
    }

    private static void tickGrab(ServerPlayer player, Combat c, Action a, long now) {
        LivingEntity target = a.target;
        freezeAt(player, a.anchor);
        if (a.step == 1) {
            if (now - a.start >= GRAB_DURATION) finish(player, c);
            return;
        }
        if (!validTarget(player, target) || !ownsTarget(a)) {
            finish(player, c);
            return;
        }
        if (now - a.start >= GRAB_THROW) {
            RESTRAINED.remove(target, a);
            launch(target, 8, 6, forward(player));
            BLEEDING.put(target, new Bleed(player, now, 3, true));
            sound(player, CombatSounds.HOE_THROW);
            a.step = 1;
            return;
        }
        Vec3 direction = forward(player).yRot((float)-Math.toRadians(spinDegrees((now - a.start) / 20.0)));
        Vec3 wanted = player.position().add(direction.scale(.95)).add(0, .18, 0);
        Vec3 allowed = Entity.collideBoundingBox(target, wanted.subtract(target.position()),
                Bodies.box(target), target.level(), List.of());
        freezeAt(target, target.position().add(allowed));
    }

    public static double spinDegrees(double seconds) {
        return 360 * Math.clamp((seconds * GRAB_SPEED - .75) / .67, 0, 1);
    }

    private static void slash(ServerPlayer player, Combat c, Action a) {
        float damage = a.damage * (a.awakened ? 3.5f : 2.5f);
        Vec3 direction = player.getLookAngle();
        Vec3 origin = player.getEyePosition().add(0, -.37, 0);
        Set<UUID> hit = new HashSet<>();
        for (LivingEntity target : targets(player, new AABB(origin, origin).inflate(3))) {
            var box = Bodies.box(target);
            Vec3 nearest = new Vec3(Math.clamp(origin.x, box.minX, box.maxX), Math.clamp(origin.y, box.minY, box.maxY),
                    Math.clamp(origin.z, box.minZ, box.maxZ));
            Vec3 offset = nearest.subtract(origin);
            if (offset.lengthSqr() > 9 || (!insideSector(direction, offset, CONE_COS)
                    && !insideSector(direction, box.getCenter().subtract(origin), CONE_COS))
                    || !Bodies.sees(player, target)) continue;
            if (hurt(player, target, damage, true, null, a.weapons, 2)) {
                hit.add(target.getUUID());
                blood(player, target, false, 2, 14);
            }
        }
        Bodies.smash(player, origin, origin.add(direction.scale(3)), 1, damage, hit);
        if (c.action != a) return;
        visual(player, SLASH, origin, direction, -1, 10, 0);
        if (a.awakened) {
            c.waves.add(new Wave(origin, direction, damage, hit, a.weapons));
            sound(player, CombatSounds.HARVEST_WAVE);
        }
    }

    public static Vec3 slashAcross(Vec3 forward) {
        double horizontal = forward.horizontalDistance();
        return horizontal > .0001 ? new Vec3(forward.z / horizontal, 0, -forward.x / horizontal) : new Vec3(1, 0, 0);
    }

    private static boolean tickWave(ServerPlayer player, Wave wave) {
        Vec3 start = wave.origin.add(wave.direction.scale(wave.distance));
        Vec3 next = start.add(wave.direction);
        if (!clear(player, start, next)) return true;
        double width = .75 + wave.distance * .16;
        Vec3 across = slashAcross(wave.direction);
        Vec3 up = wave.direction.cross(across);
        visual(player, WAVE, next, wave.direction, -1, 4, (int) Math.round(width * 100));
        for (LivingEntity target : targets(player, new AABB(start, next).inflate(width + 1.35))) {
            if (wave.hit.contains(target.getUUID())) continue;
            Vec3 point = Bodies.box(target).getCenter();
            Vec3 delta = point.subtract(start);
            double allowance = Math.max(Bodies.box(target).getXsize() * .5, .15);
            double along = delta.dot(wave.direction);
            if (along < -allowance || along > 1 + allowance || Math.abs(delta.dot(across)) > width + allowance) continue;
            if (Math.abs(delta.dot(up)) > Math.max(.72, Bodies.box(target).getYsize() * .58)) continue;
            Vec3 center = start.add(wave.direction.scale(Math.clamp(along, 0, 1)));
            if (clear(player, center, point) && hurt(player, target, wave.damage, true, null, wave.weapons, 2)) {
                wave.hit.add(target.getUUID());
                blood(player, target, false, 2, 12);
            }
        }
        Bodies.smash(player, start, next, width, wave.damage, wave.hit);
        return ++wave.distance >= 15;
    }

    static boolean canSeeCombatContact(ServerPlayer viewer, ServerPlayer actor, Vec3 point) {
        for (Combat combat : COMBAT.values()) {
            Action action = combat.action;
            if (action != null && action.id == 7 && action.level == actor.level() && action.target != null
                    && action.target.distanceToSqr(point) < FOG_RADIUS * FOG_RADIUS
                    && action.target.distanceToSqr(viewer) >= FOG_RADIUS * FOG_RADIUS) return false;
        }
        return true;
    }

    private static void tickChop(ServerPlayer player, Combat c, Action a, long now) {
        if (now < a.impact) return;
        if (a.step >= 4) {
            finish(player, c);
            return;
        }
        LivingEntity target = a.step == 0 ? frontalTarget(player, 3) : a.target;
        player.swing(InteractionHand.MAIN_HAND, true);
        float before = target == null ? 0 : StyleWeaponEffects.healthWithAbsorption(target);
        boolean hit = validTarget(player, target) && inSector(player, target, 3.25, CONE_COS)
                && hurt(player, target, a.damage * 2, true, a.step == 0 ? null : FOLLOW_UP, a.weapons, 3);
        if (c.action != a) return;
        if (hit) {
            if ((a.step == 0 || a.step == 3) && StyleWeaponEffects.healthWithAbsorption(target) < before)
                CombatFeedback.frame(player, a.step == 0 ? CombatFeedback.Kind.CHOP : CombatFeedback.Kind.CHOP_FINISH,
                        Bodies.box(target).getCenter(), forward(player));
            visual(player, CHOP, target.position(), forward(player), target.getId(), 34, a.step == 0 && !a.awakened ? 2 : a.step);
            boolean more = a.awakened && a.step < 3;
            animate(player, more ? EnxadaNetwork.Animation.CHOP_FAST_PREPARE
                    : a.step == 0 ? EnxadaNetwork.Animation.CHOP_HIT : EnxadaNetwork.Animation.CHOP_FAST_HIT, more ? 5 : 10);
            SantoryuSkills.stun(target, STUN_TICKS);
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, STUN_TICKS), player);
            blood(player, target, true, 3, STUN_TICKS);
        }
        if (a.step == 0 && (!hit || !a.awakened)) {
            a.step = 4;
        } else {
            if (a.step == 0) a.target = target;
            a.step++;
            if (a.step <= 3) shortHop(player, true);
            else if (validTarget(player, a.target)) {
                var thorns = new Thorns(a.target, now);
                c.thorns.add(thorns);
                tickThorns(player, thorns, now);
                visual(player, THORNS, target.position(), Vec3.ZERO, target.getId(), 300, 0);
            }
        }
        a.impact = now + 5;
    }

    private static void shortHop(ServerPlayer player, boolean fast) {
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x * .4, fast ? .19 : .30, motion.z * .4);
        sendMotion(player);
    }

    private static boolean tickThorns(ServerPlayer player, Thorns thorns, long now) {
        LivingEntity target = thorns.target;
        if (!validTarget(player, target)) return true;
        long elapsed = now - thorns.start;
        if (elapsed % 10 == 0 && elapsed < 300)
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 11, 0, false, false), player);
        if (elapsed > 0 && elapsed % 60 == 0) hurt(player, target, 3, false, PERIODIC_DAMAGE, List.of(), 3);
        return elapsed >= 300;
    }

    private static void tickSlide(ServerPlayer player, Combat c, Action a, int elapsed) {
        int interval = a.simple ? 200 : 4;
        if (elapsed > 0 && elapsed % interval == 0) {
            if (a.simple ? !SantoryuSkills.spendDefenseResource(player, StyleMode.SIMPLE)
                    : !SantoryuSkills.spendEnergy(player, 1)) {
                finish(player, c);
                return;
            }
        }
        if (player.isInWater() || player.isInLava()) {
            finish(player, c);
            return;
        }
        if (elapsed % 8 == 0) {
            visual(player, SLIDING, player.position(), Vec3.ZERO, player.getId(), 12, 0);
            animateSustained(player, EnxadaNetwork.Animation.SLIDE, a.start);
        }
        Vec3 delta = player.position().subtract(a.last);
        if (player.onGround() && delta.horizontalDistanceSqr() < 9) {
            int samples = Math.max(1, (int) Math.ceil(delta.horizontalDistance() * 3));
            for (int i = 1; i <= samples; i++) till(player, a, a.last.lerp(player.position(), i / (double) samples));
        }
        a.last = player.position();
    }

    private static void till(ServerPlayer player, Action a, Vec3 point) {
        var level = player.serverLevel();
        BlockPos pos = BlockPos.containing(point.add(0, -.12, 0));
        if (pos.equals(a.lastBlock) || !loaded(player, Vec3.atCenterOf(pos))) return;
        a.lastBlock = pos;
        var state = level.getBlockState(pos);
        var shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty()) return;
        if (level.mayInteract(player, pos) && level.getBlockState(pos.above()).isAir()) {
            var hit = new BlockHitResult(point, Direction.UP, pos, false);
            var context = new UseOnContext(level, player, InteractionHand.MAIN_HAND, StyleWeapons.of(player).getItem(0), hit) {};
            var modified = state.getToolModifiedState(context, ItemAbilities.HOE_TILL, false);
            if (modified != null && !modified.equals(state)) {
                level.setBlockAndUpdate(pos, modified);
                level.playSound(null, pos, SoundEvents.HOE_TILL, SoundSource.BLOCKS, .35f, .85f);
            }
        }
        double y = pos.getY() + level.getBlockState(pos).getCollisionShape(level, pos).max(Direction.Axis.Y);
        Vec3 center = new Vec3(point.x, y + .016, point.z);
        Vec3 previous = a.trailEnd == null || a.trailEnd.distanceToSqr(center) > 4
                ? center.subtract(forward(player).scale(.38)) : a.trailEnd;
        a.trailEnd = center;
        visual(player, FURROW, previous, center.subtract(previous), -1, 100,
                net.minecraft.world.level.block.Block.getId(state) * 2 + (a.awakened ? 1 : 0));
        Vec3 spray = point.add(forward(player).scale(.65)).add(0, .18, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), spray.x, spray.y, spray.z,
                a.awakened ? 12 : 4, .22, .15, .22, .13);
    }

    private static boolean tickVine(ServerPlayer player, Vine vine, long now) {
        LivingEntity target = vine.target;
        double age = now - vine.start;
        if (age > 160 || !validTarget(player, target)) return true;
        Vec3 delta = target.position().subtract(vine.position).multiply(1, 0, 1);
        if (delta.horizontalDistanceSqr() <= .36) {
            BlockPos ground = BlockPos.containing(target.position().add(0, -.1, 0));
            if (player.level().hasChunkAt(ground)) {
                var state = player.level().getBlockState(ground);
                if (!state.isAir() && !state.getCollisionShape(player.level(), ground).isEmpty())
                    EnxadaSoil.lift(player, ground, state);
            }
            launch(target, 10, 0, Vec3.ZERO);
            visual(player, ROOT, vine.trailEnd.add(0, .018, 0),
                    target.position().subtract(vine.trailEnd), -1, 32, 0);
            visual(player, ROOT, target.position(), Vec3.ZERO, target.getId(), 50, 2);
            return true;
        }
        Vec3 heading = delta.normalize();
        Vec3 across = new Vec3(-heading.z, 0, heading.x);
        double lateral = (.92 * Math.sin(age * .31 + vine.phase) + .38 * Math.sin(age * .71 - vine.phase))
                * Math.min(1, delta.horizontalDistance() / 2.4);
        // The lateral bend changes the route while every step still gains ground on the target.
        Vec3 next = vine.position.add(heading.add(across.scale(lateral)).normalize().scale(.36));
        Vec3 surface = findSurface(player, next, 1.25, 2.5, .065, .05);
        if (surface != null) next = surface;
        if ((now - vine.start) % 2 == 0) {
            visual(player, ROOT, vine.trailEnd.add(0, .018, 0), next.subtract(vine.trailEnd), -1, 32, 0);
            vine.trailEnd = next;
        }
        vine.position = next;
        return false;
    }

    private static void confirmBurial(ServerPlayer player, Combat c, Action a) {
        LivingEntity target = aimedTarget(player, 10);
        Vec3 floor = target == null ? null : findSurface(target, target.position(), .18, .4,
                target.getBbWidth(), target.getBbHeight() + .2);
        if (!available(player, StyleService.current(player)) || floor == null || restrained(target) || Bodies.unshaken(target)
                || Math.abs(target.getY() - floor.y) > .2 || !loaded(target, floor.add(0, -target.getBbHeight() - .24, 0))
                || !SantoryuSkills.spendEnergy(player, COST[5])) {
            finish(player, c);
            return;
        }
        a.id = BURIED_ACTION;
        a.start = player.level().getGameTime();
        c.ready[5] = a.start + COOLDOWN[5];
        a.target = target;
        a.last = floor;
        animate(player, EnxadaNetwork.Animation.BURY, 25);
        sync(player, c);
    }

    private static void tickBuried(ServerPlayer player, Combat c, Action a, long now) {
        if (!validTarget(player, a.target) || now - a.start >= 108 || a.step != 0 && !ownsTarget(a)) {
            finish(player, c);
            return;
        }
        if (a.step == 0) {
            if (now - a.start < 8) return;
            if (restrained(a.target)) { finish(player, c); return; }
            a.step = 1;
            RESTRAINED.put(a.target, a);
            visual(player, HOLE, a.last.add(0, .015, 0), Vec3.ZERO, -1, 100, 0);
            visual(player, BURIED, a.last, Vec3.ZERO, a.target.getId(), 100, 0);
            bury(a);
        }
        Vec3 safe = burialAim(player, a.target);
        if (safe != null) {
            a.travel += safe.subtract(a.last).horizontalDistance();
            a.last = safe;
            int blocks = (int)a.travel;
            if (blocks > 0) {
                a.travel -= blocks;
                hurt(player, a.target, blocks * .2f, false, PERIODIC_DAMAGE, List.of(), 6);
            }
        }
        if (a.target.isAlive()) bury(a);
    }

    private static Vec3 burialAim(ServerPlayer player, LivingEntity target) {
        Vec3 eyes = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 point = player.level().clip(new ClipContext(eyes, eyes.add(look.scale(10)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation().subtract(look.scale(.025));
        Vec3 offset = point.subtract(eyes).multiply(1, 0, 1);
        Vec3 back = offset.normalize().scale(-.36);
        int samples = (int)Math.ceil(offset.horizontalDistance() / .36);
        for (int i = 0; i <= samples; i++) {
            Vec3 safe = findSurface(player, point.add(back.scale(i)), 1.1, 18,
                    target.getBbWidth(), target.getBbHeight() + .2);
            if (safe != null && loaded(player, safe.add(0, -target.getBbHeight() - .24, 0))) return safe;
        }
        return null;
    }

    private static void bury(Action action) {
        freezeAt(action.target, action.last.add(0, -action.target.getBbHeight() - .24, 0));
    }

    private static void unbury(ServerPlayer player, Action a) {
        if (!ownsTarget(a) || a.target.level() != a.level) return;
        if (a.target.isAlive()) {
            freezeAt(a.target, a.last);
            launch(a.target, 1, 0, Vec3.ZERO);
        }
        if (player.level() == a.level) {
            visual(player, BURIED, a.last, Vec3.ZERO, a.target.getId(), 0, 0);
            visual(player, HOLE, a.last.add(0, .015, 0), Vec3.ZERO, -1, 100, 0);
        }
    }

    private static void tickFog(ServerPlayer player, Combat c, Action a, long now) {
        if (now - a.start >= 300 || !validTarget(player, a.target)) {
            finish(player, c);
            return;
        }
        if ((now - a.start) % 12 == 0) visual(player, FOG, a.target.position(), Vec3.ZERO, a.target.getId(),
                300, (int) (now - a.start));
        if (now >= a.impact && contact(player, a.last, 1.25, a.target) != null) {
            boolean hit = hurt(player, a.target, a.damage * 2.8f, false, FOG_DAMAGE, a.weapons, 7);
            if (c.action != a) return;
            player.swing(InteractionHand.MAIN_HAND, true);
            animate(player, a.step++ % 2 == 0 ? EnxadaNetwork.Animation.HIT_ONE : EnxadaNetwork.Animation.HIT_TWO, 10);
            if (hit) blood(player, a.target, false, 2, 14);
            fogTeleport(player, a.target);
            a.impact = now + 10;
        }
        a.last = player.position();
    }

    private static void confirmFog(ServerPlayer player, Combat c, Action a, long now) {
        LivingEntity selected = aimedTarget(player, FOG_RADIUS);
        if (!available(player, StyleService.current(player)) || selected == null
                || SantoryuSkills.energy(player) < COST[6] || !fogTeleport(player, selected)) {
            finish(player, c);
            return;
        }
        SantoryuSkills.spendEnergy(player, COST[6]);
        c.strike = null;
        c.ready[6] = now + COOLDOWN[6];
        a.id = 7;
        a.target = selected;
        a.start = now;
        a.last = player.position();
        a.impact = now + 8;
        setMovement(player, 1.5);
        visual(player, FOG, selected.position(), Vec3.ZERO, selected.getId(), 300, 0);
        CombatSounds.play(player, selected.position(), CombatSounds.FOG, 2, 1);
        sync(player, c);
    }

    @SubscribeEvent
    public static void fogCounter(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getEntity() instanceof ServerPlayer player)) return;
        Combat c = COMBAT.get(player);
        Action a = c == null ? null : c.action;
        if (a == null || a.id != 7 || event.getSource().getEntity() != a.target) return;
        fogTeleport(player, a.target);
        a.last = player.position();
        a.impact = player.level().getGameTime() + 10;
    }

    private static boolean fogTeleport(ServerPlayer player, LivingEntity target) {
        double initialAngle = player.getRandom().nextDouble() * Math.TAU;
        for (int i = 0; i < 12; i++) {
            double angle = initialAngle + i * Math.TAU / 12;
            double radius = 17.4 + player.getRandom().nextDouble() * 2.35;
            Vec3 point = target.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            Vec3 safe = findSurface(player, point, 2, 3, player.getBbWidth(), player.getBbHeight());
            if (safe == null || safe.distanceToSqr(player.position()) < 9) continue;
            visual(player, SMOKE, player.position().add(0, .7, 0), Vec3.ZERO, -1, 14, 1);
            Vec3 look = target.getEyePosition().subtract(safe.add(0, player.getEyeHeight(), 0));
            float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
            float pitch = (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
            player.connection.teleport(safe.x, safe.y, safe.z, yaw, pitch);
            player.setDeltaMovement(Vec3.ZERO);
            sendMotion(player);
            visual(player, SMOKE, safe.add(0, .7, 0), Vec3.ZERO, -1, 14, 1);
            return true;
        }
        return false;
    }

    private static void summonCrow(ServerPlayer player, Combat c, long now) {
        int souls = souls(player);
        if (souls == 0) return;
        int slot = -1;
        int upgrade = -1;
        boolean full = true;
        for (int i = 0; i < c.crows.length; i++) {
            Crow crow = c.crows[i];
            if (crow == null) {
                full = false;
                if (slot < 0 && c.crowReady[i] <= now) slot = i;
            } else if (upgrade < 0 || crow.level < c.crows[upgrade].level) {
                upgrade = i;
            }
        }
        if ((slot < 0 && !full) || !SantoryuSkills.spendEnergy(player, full ? CROW_UPGRADE_COST : COST[7])) return;
        Mastery.used(player, StyleId.ENXADA, 8);
        if (full) {
            Crow crow = c.crows[upgrade];
            crow.level++;
            crow.hits++;
            crow.lastUsed = now;
            slot = upgrade;
        } else {
            c.crows[slot] = new Crow(crowDestination(player, slot), now);
            c.crowReady[slot] = now + COOLDOWN[7];
        }
        player.getPersistentData().putInt(SOULS, souls - 1);
        visual(player, SMOKE, c.crows[slot].position.add(0, .6, 0), Vec3.ZERO, -1, 16, 0);
        CombatSounds.play(player, c.crows[slot].position, CombatSounds.SCARECROW, 1, full ? 1.15f : 1);
        showCrows(player, c, now);
        sync(player, c);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void defendWithCrow(LivingIncomingDamageEvent event) {
        var hold = RESTRAINED.get(event.getEntity());
        if (hold != null && hold.id == BURIED_ACTION && event.getSource().is(DamageTypes.IN_WALL)) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !StyleService.enxada(player)
                || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == player || event.getSource().is(PERIODIC_DAMAGE)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Combat c = COMBAT.get(player);
        if (c == null) return;
        long now = player.level().getGameTime();
        for (int i = 0; i < c.crows.length; i++) {
            Crow crow = c.crows[i];
            if (crow == null) continue;
            Vec3 before = crow.position;
            Vec3 offset = attacker.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            Vec3 after = player.position().add(offset.scale(Math.min(1, player.distanceTo(attacker) * .5)));
            if (crow.hits == 1) c.crows[i] = null;
            else {
                crow.hits--;
                crow.position = after;
                crow.interceptUntil = now + 14;
                crow.lastUsed = now;
            }
            visual(player, SMOKE, before.add(0, .65, 0), Vec3.ZERO, -1, 12, 0);
            visual(player, SMOKE, after.add(0, .65, 0), Vec3.ZERO, -1, 14, 0);
            visual(player, CROW, after, offset, i, c.crows[i] == null ? 7 : 14, c.crows[i] == null ? -1 : crow.hits);
            CombatSounds.play(player, after, CombatSounds.SCARECROW_GUARD, 1, 1);
            event.setCanceled(true);
            sync(player, c);
            return;
        }
    }

    private static void showCrows(ServerPlayer player, Combat c, long now) {
        for (int i = 0; i < c.crows.length; i++) {
            Crow crow = c.crows[i];
            if (crow != null && crow.interceptUntil <= now)
                visual(player, CROW, crow.position, forward(player), i, 12, crow.hits);
        }
    }

    private static void followCrows(ServerPlayer player, Combat c, long now) {
        for (int i = 0; i < c.crows.length; i++) {
            Crow crow = c.crows[i];
            if (crow == null) continue;
            if (now - crow.lastUsed >= 2400) {
                visual(player, SMOKE, crow.position.add(0, .7, 0), Vec3.ZERO, -1, 15, 0);
                visual(player, CROW, crow.position, forward(player), i, 7, -1);
                c.crows[i] = null;
                continue;
            }
            if (crow.interceptUntil > now) continue;
            Vec3 goal = crowDestination(player, i);
            Vec3 offset = goal.subtract(crow.position);
            double distance = offset.length();
            if (distance > .07) {
                Vec3 step = crow.position.add(offset.scale(Math.min(1, .36 / distance)));
                Vec3 ground = findSurface(player, step, .8, 2.4, .18, .85);
                crow.position = ground == null ? step : new Vec3(step.x, ground.y, step.z);
            }
        }
        if (now % 3 == 0) showCrows(player, c, now);
    }

    private static Vec3 crowDestination(ServerPlayer player, int slot) {
        double angle = Math.toRadians(player.getYRot() + 180 + (slot - 2) * 51);
        return player.position().add(-Math.sin(angle) * 1.8, 0, Math.cos(angle) * 1.8);
    }

    @SubscribeEvent
    public static void killed(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob && event.getSource().getEntity() instanceof ServerPlayer player) {
            var style = StyleService.current(player);
            if (style != null && style.style() == StyleId.ENXADA
                    && (style.phase().equals("ACTIVE") || style.phase().equals(StyleService.AWAKENING))) {
                int total = Math.min(Integer.MAX_VALUE - 1, souls(player)) + 1;
                player.getPersistentData().putInt(SOULS, total);
                sync(player);
            }
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            cancel(player);
            BLEEDING.values().removeIf(bleed -> bleed.owner == player);
        }
        BLEEDING.remove(event.getEntity());
    }

    private static int souls(ServerPlayer player) { return Math.max(0, player.getPersistentData().getInt(SOULS)); }

    static void clearSouls(ServerPlayer player) { player.getPersistentData().remove(SOULS); }

    static void releaseChannels(ServerPlayer player) {
        Combat c = COMBAT.get(player);
        if (c != null && c.action != null && (c.action.id == 1 || c.action.id == 4 || c.action.id == 6
                || c.action.id == FOG_AIM)) finish(player, c);
    }

    static void cancel(ServerPlayer player) {
        Combat c = COMBAT.get(player);
        if (c == null) return;
        c.strike = null;
        finish(player, c);
        c.vines.clear();
        c.waves.clear();
        for (Thorns thorn : c.thorns) visual(player, THORNS, thorn.target.position(), Vec3.ZERO, thorn.target.getId(), 0, 0);
        c.thorns.clear();
        if (c.hasCrows()) {
            Arrays.fill(c.crows, null);
            sync(player, c);
        }
    }

    private static void finish(ServerPlayer player, Combat c) {
        Action action = c.action;
        if (action == null) return;
        long now = player.level().getGameTime();
        if (action.id == 1 || action.id == 4) c.ready[action.id - 1] = now + COOLDOWN[action.id - 1];
        if (action.id == 4 && player.level() == action.level)
            visual(player, SLIDING, player.position(), Vec3.ZERO, player.getId(), 0, 0);
        if (action.id == 7 && player.level() == action.level && action.target != null)
            visual(player, FOG_END, action.target.position(), Vec3.ZERO, action.target.getId(), 24, 0);
        if ((action.id == 1 || action.id == 4) && player.level() == action.level)
            visual(player, ANIMATION, player.position(), Vec3.ZERO, player.getId(), 0, 0);
        if (action.id == BURIED_ACTION) unbury(player, action);
        if (action.id == GRAB && player.level() == action.level && action.target != null)
            visual(player, GRABBED, action.target.position(), Vec3.ZERO, action.target.getId(), 0, 0);
        if (action.target != null) RESTRAINED.remove(action.target, action);
        c.action = null;
        setMovement(player, 1);
        sync(player, c);
    }

    static void sync(ServerPlayer player) { sync(player, combat(player)); }

    static void debugReset(ServerPlayer player) {
        Combat state = combat(player);
        Arrays.fill(state.ready, 0);
        Arrays.fill(state.crowReady, 0);
        sync(player, state);
    }

    private static void sync(ServerPlayer player, Combat c) {
        Action action = c.action;
        player.getPersistentData().putLongArray(READY, c.ready);
        player.getPersistentData().putLongArray(CROW_READY, c.crowReady);
        EnxadaNetwork.status(player, new EnxadaNetwork.Status(action == null ? 0 : action.id, souls(player),
                action != null && (action.id == 6 || action.id == FOG_AIM) && action.target != null ? action.target.getId() : -1, c.ready, c.crowReady,
                c.crowMask()));
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        var previous = event.getOriginal().getPersistentData();
        var data = event.getEntity().getPersistentData();
        data.putLongArray(READY, previous.getLongArray(READY));
        data.putLongArray(CROW_READY, previous.getLongArray(CROW_READY));
        if (previous.contains(SOULS)) data.putInt(SOULS, previous.getInt(SOULS));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            releaseVictim(player);
            cancel(player);
            COMBAT.remove(player);
            BLEEDING.values().removeIf(bleed -> bleed.owner == player);
        }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        RESTRAINED.remove(player);
        cancel(player);
        Combat c = COMBAT.get(player);
        if (c != null) {
            c.nextPlantCheck = 0;
            c.softLandingUntil = 0;
        }
    }

    @SubscribeEvent
    public static void stop(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        COMBAT.clear();
        RESTRAINED.clear();
        BLEEDING.clear();
        BALLISTIC.clear();
    }

    private static void releaseVictim(LivingEntity target) {
        var action = RESTRAINED.remove(target);
        if (action != null && action.id == BURIED_ACTION && target.level() == action.level && target.isAlive()) {
            target.teleportTo(action.last.x, action.last.y, action.last.z);
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        Bleed bleed = BLEEDING.get(entity);
        if (bleed != null && bleed.waiting) beginLandingBleed(entity, bleed);
        if (entity instanceof ServerPlayer player) {
            Combat c = COMBAT.get(player);
            if (c != null && c.softLandingUntil > player.level().getGameTime()) {
                c.softLandingUntil = 0;
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void tickVictim(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity target) || target.level().isClientSide) return;
        Action action = RESTRAINED.get(target);
        if (action != null) {
            if (!target.isAlive() || action.level != target.level()) RESTRAINED.remove(target);
            else {
                if (target instanceof Mob mob) mob.getNavigation().stop();
                target.stopUsingItem();
                target.setDeltaMovement(Vec3.ZERO);
                target.fallDistance = 0;
                if (action.id == GRAB && target instanceof Mob) {
                    event.setCanceled(true);
                    return;
                }
            }
        }
        Flight flight = BALLISTIC.get(target);
        if (flight != null) tickNoAiLaunch(target, flight);
        Bleed bleed = BLEEDING.get(target);
        if (bleed == null) return;
        long now = target.level().getGameTime();
        if (!target.isAlive() || bleed.owner.level() != target.level() || now > bleed.end) {
            BLEEDING.remove(target);
        } else if (bleed.waiting) {
            if (!target.onGround()) bleed.leftGround = true;
            else if (bleed.leftGround) beginLandingBleed(target, bleed);
        } else if (now >= bleed.next) {
            bleed.next += 20;
            hurt(bleed.owner, target, bleed.damage, false, PERIODIC_DAMAGE, List.of(), 1);
            blood(bleed.owner, target, false, 0, 14);
            if (now == bleed.end) BLEEDING.remove(target);
        }
    }

    @SubscribeEvent
    public static void preventGrabbedExplosion(ExplosionEvent.Start event) {
        if (event.getExplosion().getDirectSourceEntity() instanceof LivingEntity source) {
            Action action = RESTRAINED.get(source);
            if (action != null && action.id == GRAB) event.setCanceled(true);
        }
    }

    private static void tickNoAiLaunch(LivingEntity target, Flight flight) {
        if (target.isControlledByLocalInstance() || !target.isAlive() || restrained(target)
                || target.level().getGameTime() >= flight.end || target.isInWater() || target.isInLava()) {
            BALLISTIC.remove(target);
            return;
        }
        // NoAI mobs skip LivingEntity.travel, so advance the same launch through vanilla collision here.
        target.setDeltaMovement(flight.motion);
        target.move(MoverType.SELF, flight.motion);
        Vec3 motion = target.getDeltaMovement();
        if (target.onGround()) {
            BALLISTIC.remove(target);
            target.setDeltaMovement(Vec3.ZERO);
        } else {
            double y = target.verticalCollision ? 0 : motion.y;
            Vec3 next = new Vec3(motion.x * .91, (y - target.getGravity()) * .98, motion.z * .91);
            BALLISTIC.put(target, new Flight(next, flight.end));
            target.setDeltaMovement(next);
        }
    }

    private static void beginLandingBleed(LivingEntity target, Bleed bleed) {
        long now = target.level().getGameTime();
        bleed.waiting = false;
        bleed.end = now + 200;
        bleed.next = now + 20;
    }

    private static boolean ownsTarget(Action action) {
        return action.target != null && RESTRAINED.get(action.target) == action;
    }

    private static boolean hurt(ServerPlayer player, LivingEntity target, float amount, boolean skill,
                                ResourceKey<DamageType> override, List<ItemStack> weapons, int deathSkill) {
        if (!player.isAlive() || !validTarget(player, target)) return false;
        DamageSource source = override == null ? player.damageSources().playerAttack(player)
                : new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(override), player);
        return SantoryuSkills.hitWithWeapon(player, target, StyleDeathMessage.source(source, "enxada_" + (deathSkill == 0 ? "basic" : deathSkill)), amount, skill, weapons);
    }

    /** The sideways cut runs from the right to the left over two ticks. The one from above lands at once. */
    private static void strike(ServerPlayer player, Strike strike, BasicArea.Blow blow, double progress, boolean begins) {
        if (begins) player.swing(InteractionHand.MAIN_HAND, true);
        boolean hit = false;
        for (LivingEntity target : BasicArea.reached(player, blow, progress, strike.hits())) {
            var action = RESTRAINED.get(target);
            if (action != null && action.id == BURIED_ACTION) continue;
            strike.hits().add(target.getUUID());
            BasicArea.ready(player, target);
            hit |= hurt(player, target, strike.damage(), false, null, strike.weapons(), 0);
        }
        hit |= BasicArea.smash(player, blow, progress, strike.damage(), strike.hits());
        if (begins || hit) sound(player, CombatSounds.SWING_HEAVY);
    }

    private static boolean inSector(ServerPlayer player, LivingEntity target, double range, double cos) {
        Vec3 origin = player.position();
        AABB box = Bodies.box(target);
        Vec3 edge = new Vec3(Math.clamp(origin.x, box.minX, box.maxX) - origin.x, 0,
                Math.clamp(origin.z, box.minZ, box.maxZ) - origin.z);
        Vec3 center = box.getCenter().subtract(origin).multiply(1, 0, 1);
        if (edge.lengthSqr() > range * range || box.minY > origin.y + 2.2 || box.maxY < origin.y - .65) return false;
        if (!insideSector(forward(player), edge, cos) && !insideSector(forward(player), center, cos)) return false;
        return Bodies.sees(player, target);
    }

    static boolean insideSector(Vec3 direction, Vec3 offset, double cos) {
        return offset.lengthSqr() < 1e-8 || direction.dot(offset.normalize()) >= cos;
    }

    private static LivingEntity frontalTarget(ServerPlayer player, double range) {
        return targets(player, player.getBoundingBox().inflate(range, 1.2, range)).stream()
                .filter(target -> inSector(player, target, range, CONE_COS))
                .min(Comparator.comparingDouble(target -> Bodies.distanceToSqr(player, target))).orElse(null);
    }

    private static LivingEntity contact(ServerPlayer player, Vec3 previous, double reach, LivingEntity only) {
        Vec3 position = player.position();
        if (previous.distanceToSqr(position) > 9) previous = position;
        Vec3 from = previous.add(0, .65, 0);
        Vec3 current = position.add(0, .65, 0);
        Vec3 to = current.add(forward(player).scale(reach));
        return targets(player, new AABB(from, current).minmax(new AABB(current, to)).inflate(.7, .75, .7)).stream()
                .filter(target -> only == null || target == only)
                .filter(target -> {
                    AABB box = Bodies.box(target).inflate(.4, .18, .4);
                    return (box.contains(from) || box.contains(current) || box.clip(from, current).isPresent()
                            || box.contains(to) || box.clip(current, to).isPresent()) && Bodies.sees(player, target);
                }).min(Comparator.comparingDouble(target -> Bodies.distanceToSqr(player, target))).orElse(null);
    }

    private static LivingEntity aimedTarget(ServerPlayer player, double range) {
        Vec3 eyes = player.getEyePosition();
        Vec3 end = eyes.add(player.getLookAngle().scale(range));
        var ray = player.level().clip(new ClipContext(eyes, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 stop = ray.getLocation();
        LivingEntity selected = null;
        double nearest = eyes.distanceToSqr(stop) + .01;
        for (LivingEntity target : targets(player, new AABB(eyes, stop).inflate(.5))) {
            if (!Bodies.sees(player, target)) continue;
            AABB bounds = Bodies.box(target).inflate(.22);
            var hit = bounds.contains(eyes) ? Optional.of(eyes) : bounds.clip(eyes, stop);
            if (hit.isEmpty()) continue;
            double distance = hit.get().distanceToSqr(eyes);
            if (distance < nearest) {
                nearest = distance;
                selected = target;
            }
        }
        return selected;
    }

    private static List<LivingEntity> targets(ServerPlayer player, AABB box) {
        return Bodies.near(player, box, target -> {
            var action = RESTRAINED.get(target);
            return validTarget(player, target) && (action == null || action.id != BURIED_ACTION);
        });
    }

    private static boolean validTarget(ServerPlayer player, LivingEntity target) {
        return target != null && target.level() == player.level() && CombatTargets.valid(player, target);
    }

    private static Vec3 forward(Entity entity) { return Vec3.directionFromRotation(0, entity.getYRot()); }

    private static boolean loaded(Entity entity, Vec3 point) {
        BlockPos pos = BlockPos.containing(point);
        return entity.level().hasChunkAt(pos) && entity.level().getWorldBorder().isWithinBounds(pos)
                && !entity.level().isOutsideBuildHeight(pos);
    }

    private static boolean clear(Entity entity, Vec3 from, Vec3 to) {
        return loaded(entity, from) && loaded(entity, to) && entity.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity)).getType() == HitResult.Type.MISS;
    }

    private static Vec3 findSurface(Entity context, Vec3 point, double up, double down, double width, double height) {
        if (!loaded(context, point)) return null;
        var level = context.level();
        var hit = level.clip(new ClipContext(point.add(0, up + .01, 0), point.add(0, -down, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP) return null;
        Vec3 safe = hit.getLocation().add(0, .015, 0);
        if (!level.getFluidState(BlockPos.containing(safe)).isEmpty()) return null;
        double half = width / 2;
        AABB box = new AABB(safe.x - half, safe.y, safe.z - half, safe.x + half, safe.y + height, safe.z + half);
        return level.noCollision(context, box) ? safe : null;
    }

    private static void freezeAt(LivingEntity target, Vec3 destination) {
        if (restrained(target)) target.stopUsingItem();
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0;
        if (target.position().distanceToSqr(destination) < .0004) return;
        if (target instanceof ServerPlayer player)
            player.connection.teleport(destination.x, destination.y, destination.z, player.getYRot(), player.getXRot());
        else target.teleportTo(destination.x, destination.y, destination.z);
    }

    private static void launch(LivingEntity target, double apex, double distance, Vec3 direction) {
        Vec3 start = target.position();
        Vec3 velocity = LeapTrajectory.solve(start, start.add(direction.scale(distance)), target.getGravity(), apex).velocity();
        target.setDeltaMovement(velocity);
        target.setOnGround(false);
        target.fallDistance = 0;
        if (target instanceof ServerPlayer player) sendMotion(player);
        else {
            target.hurtMarked = true;
            if (!target.isControlledByLocalInstance())
                BALLISTIC.put(target, new Flight(velocity, target.level().getGameTime() + 400));
        }
    }

    private static void sendMotion(ServerPlayer player) {
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private static void sound(ServerPlayer player, java.util.function.Supplier<SoundEvent> event) {
        CombatSounds.play(player, player.position(), event, 1, 1);
    }

    private static void blood(ServerPlayer player, LivingEntity target, boolean head, int density, int duration) {
        Vec3 point = head ? target.getEyePosition() : Bodies.box(target).getCenter();
        visual(player, BLOOD, point, forward(player), target.getId(), duration, density);
    }

    private static void visual(ServerPlayer player, EnxadaNetwork.Visual type, Vec3 point, Vec3 direction,
                               int subject, int duration, int data) {
        StyleVoices.enxada(player, type, point, duration, data);
        EnxadaNetwork.effect(player, new EnxadaNetwork.Effect(type, player.getId(), subject,
                player.level().getGameTime(), duration, point, direction, data));
    }

    private static void animate(ServerPlayer player, EnxadaNetwork.Animation animation, int ticks) {
        visual(player, ANIMATION, player.position(), Vec3.ZERO, player.getId(), ticks, animation.ordinal());
    }

    private static void animateSustained(ServerPlayer player, EnxadaNetwork.Animation animation, long start) {
        var position = player.position();
        EnxadaNetwork.effect(player, new EnxadaNetwork.Effect(ANIMATION, player.getId(), player.getId(),
                start, (int)(player.level().getGameTime() - start + 24), position, Vec3.ZERO, animation.ordinal()));
    }

    private static final class Combat {
        final long[] ready = new long[8];
        final long[] crowReady = new long[5];
        final Crow[] crows = new Crow[5];
        final List<Vine> vines = new ArrayList<>();
        final List<Wave> waves = new ArrayList<>();
        final List<Thorns> thorns = new ArrayList<>();
        Action action;
        Strike strike;
        int regeneration;
        boolean nearPlants;
        long nextPlantCheck, softLandingUntil;

        Combat(ServerPlayer player) {
            read(player.getPersistentData().getLongArray(READY), ready);
            read(player.getPersistentData().getLongArray(CROW_READY), crowReady);
        }

        private static void read(long[] source, long[] destination) {
            System.arraycopy(source, 0, destination, 0, Math.min(source.length, destination.length));
        }

        boolean hasCrows() {
            for (Crow crow : crows) if (crow != null) return true;
            return false;
        }

        int crowMask() {
            int mask = 0;
            for (int i = 0; i < crows.length; i++) if (crows[i] != null) mask |= 1 << i;
            return mask;
        }
    }

    private record Strike(int combo, long impact, float damage, List<ItemStack> weapons, Set<UUID> hits) {}

    private static final class Action {
        int id, step;
        long start, impact;
        final Level level;
        final boolean awakened, simple;
        final float damage;
        final List<ItemStack> weapons;
        double travel;
        Vec3 last;
        Vec3 anchor, trailEnd;
        BlockPos lastBlock;
        LivingEntity target;

        Action(int id, ServerPlayer player, boolean awakened, boolean simple, float damage) {
            this.id = id;
            this.awakened = awakened;
            this.simple = simple;
            this.damage = damage;
            this.weapons = weapon(player);
            level = player.level();
            start = player.level().getGameTime();
            impact = start + 8;
            last = player.position();
        }
    }

    private static final class Wave {
        final Vec3 origin, direction;
        final float damage;
        final Set<UUID> hit;
        final List<ItemStack> weapons;
        int distance;

        Wave(Vec3 origin, Vec3 direction, float damage, Set<UUID> hit, List<ItemStack> weapons) {
            this.origin = origin;
            this.direction = direction;
            this.damage = damage;
            this.hit = hit;
            this.weapons = weapons;
        }
    }

    private static final class Vine {
        Vec3 position, trailEnd;
        final LivingEntity target;
        final long start;
        final double phase;

        Vine(Vec3 position, LivingEntity target, long start) {
            this.position = position;
            this.trailEnd = position;
            this.target = target;
            this.start = start;
            this.phase = Math.floorMod(target.getUUID().hashCode() ^ Long.hashCode(start), 4096) * Math.TAU / 4096;
        }
    }

    private static final class Bleed {
        final ServerPlayer owner;
        final int damage;
        long end, next;
        boolean waiting, leftGround;

        Bleed(ServerPlayer owner, long now, int damage, boolean waiting) {
            this.owner = owner;
            this.damage = damage;
            this.waiting = waiting;
            end = now + (waiting ? 240 : 200);
            next = now + 20;
        }
    }

    private record Thorns(LivingEntity target, long start) {}
    private record Flight(Vec3 motion, long end) {}
    private static final class Crow {
        int level = 1;
        int hits = 1;
        Vec3 position;
        long lastUsed, interceptUntil;

        Crow(Vec3 position, long now) {
            this.position = position;
            lastUsed = now;
        }
    }
}
