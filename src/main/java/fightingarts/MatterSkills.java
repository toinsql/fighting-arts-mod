package fightingarts;

import static fightingarts.MatterNetwork.Visual.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

final class MatterSkills {
    private static final String FORM = "fightingarts_matter_form";
    private static final String READY = "fightingarts_matter_ready";
    private static final String COMMON = "fightingarts_matter_common";
    private static final int FLIGHT_COOLDOWN = 100;
    private static final String FLIGHT_OVERRIDE = "fightingarts_matter_previous_flight";
    private static final String GRAVITY_OVERRIDE = "fightingarts_matter_previous_gravity";
    private static final ResourceLocation ANGEL_SPEED = id("matter_angel_speed");
    private static final ResourceKey<DamageType> PULSE = ResourceKey.create(Registries.DAMAGE_TYPE, id("matter_pulse"));
    private static final ResourceKey<DamageType> OVERLOAD = ResourceKey.create(Registries.DAMAGE_TYPE, id("matter_overload"));
    private static final Map<UUID, State> STATES = new HashMap<>();

    private MatterSkills() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, path);
    }

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), ignored -> new State(player));
    }

    static boolean matter(ServerPlayer player) {
        return player.getPersistentData().getBoolean(FORM);
    }

    static void beginAwakening(ServerPlayer player) {
        State s = state(player);
        player.getPersistentData().putBoolean(FORM, s.selected);
        if (s.selected) SantoryuSkills.spendEnergy(player, SantoryuSkills.energy(player));
        s.selected = false;
        s.commonEnd = player.level().getGameTime();
        saveCommon(player, s);
    }

    static void enterCommon(ServerPlayer player) {
        leave(player);
        State s = state(player);
        s.commonStart = player.level().getGameTime();
        s.commonEnd = s.commonStart;
        saveCommon(player, s);
    }

    private static void saveCommon(ServerPlayer player, State s) {
        player.getPersistentData().putLongArray(COMMON, new long[]{s.commonStart, s.commonEnd});
    }

    static boolean busy(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s != null && (s.action != null || s.angelEnd > 0 || s.angelStart >= 0 || s.recall != null)
                || MatterDomain.restricted(player);
    }

    static boolean canGuard(ServerPlayer player) {
        return availableHands(STATES.get(player.getUUID())) != 0;
    }

    static long chainStart(ServerPlayer owner, int arm) {
        var state = STATES.get(owner.getUUID());
        var hook = state == null || state.action == null ? null : state.action.hook(arm);
        return hook != null && hook.pinned && state.action.level == owner.serverLevel() ? hook.start : -1;
    }

    static MatterGrapple.Chain chain(ServerPlayer owner, int arm, long start) {
        if (!owner.isAlive() || owner.isRemoved() || start < 0 || chainStart(owner, arm) != start) return null;
        var hook = STATES.get(owner.getUUID()).action.hook(arm);
        if (!owner.level().hasChunkAt(hook.block)
                || owner.level().getBlockState(hook.block).getCollisionShape(owner.level(), hook.block).isEmpty()) return null;
        return new MatterGrapple.Chain(MatterGrapple.chainHand(owner, arm),
                MatterGrapple.pinnedPommel(hook.anchor, hook.aim), hook.length);
    }

    private static int availableHands(State state) {
        return availableHands(state, true);
    }

    private static int availableHands(State state, boolean includeStrike) {
        if (state == null) return 3;
        if (state.angelEnd > 0 || state.angelStart >= 0 || state.recall != null) return 0;
        int occupied = !includeStrike || state.strike == null ? 0 : state.strike.combo & ~state.strike.caught;
        var action = state.action;
        if (action != null) occupied |= switch (action.id) {
            case 2 -> 1;
            case 4 -> (action.hook(0) != null ? 1 : 0) | (action.hook(1) != null ? 2 : 0);
            case 5 -> action.matter ? 0 : 2;
            default -> 3;
        };
        return 3 & ~occupied;
    }

    static boolean blocksToggle(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s != null && (s.angelEnd > 0 || s.angelStart >= 0 || s.recall != null
                || s.strike != null && s.strike.caught != s.strike.combo);
    }

    static boolean holdsAwakening(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s != null && (s.angelEnd > 0 || s.angelStart >= 0);
    }

    static boolean energyLocked(ServerPlayer player) {
        return holdsAwakening(player) || MatterDomain.restricted(player);
    }

    static boolean awakenedMatter(ServerPlayer player, StyleState style) {
        return style != null && style.style() == StyleId.MATERIA && style.mode() == StyleMode.AWAKENED
                && style.phase().equals("ACTIVE") && matter(player);
    }

    static int passiveRecovery(ServerPlayer player, int inherited, long now) {
        State s = STATES.get(player.getUUID());
        if (energyLocked(player) || s != null && s.action != null && s.action.id == 3) return 0;
        StyleState style = StyleService.current(player);
        return awakenedMatter(player, style) ? inherited * 4 : inherited;
    }

    static void sync(ServerPlayer player) {
        State s = state(player);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, snapshot(player, s));
    }

    static void debugReset(ServerPlayer player) {
        State s = state(player);
        Arrays.fill(s.ready, 0);
        s.flightReady = 0;
        s.attackReady = 0;
        s.selectReady = 0;
        s.nextHookArm = 1;
        player.getPersistentData().remove(READY);
        sync(player);
    }

    private static MatterNetwork.Status snapshot(ServerPlayer player, State s) {
        Action action = s.action;
        int flags = (s.selected ? MatterNetwork.SELECTED : 0) | (matter(player) ? MatterNetwork.MATTER : 0)
                | (s.angelEnd > 0 ? MatterNetwork.ANGEL : 0)
                | (s.angelStart >= 0 ? MatterNetwork.ANGEL_PREPARING : 0)
                | (s.angelEnd > 0 && !s.angelLightning ? MatterNetwork.ANGEL_SILENT : 0)
                | (s.flight != null ? MatterNetwork.FLYING : 0) | (MatterDomain.restricted(player) ? MatterNetwork.DOMAIN : 0)
                | (s.mark != null ? MatterNetwork.MARK : 0) | (s.recall != null ? MatterNetwork.RECALL : 0) | (action != null && action.id != 4 ? MatterNetwork.LOCKED : 0);
        Vec3 right = action == null ? null : action.right;
        Vec3 left = action == null ? null : action.left;
        if (s.strike != null) {
            if (right == null) right = s.strike.blades[0].position;
            if (left == null) left = s.strike.blades[1].position;
        }
        Hook rightHook = action == null ? null : action.hook(0);
        Hook leftHook = action == null ? null : action.hook(1);
        int mask = (right == null ? 0 : 1) | (left == null ? 0 : 2)
                | (rightHook != null && rightHook.pinned ? 8 : 0) | (leftHook != null && leftHook.pinned ? 4 : 0);
        return new MatterNetwork.Status(player.getUUID(), flags, action == null ? 0 : action.id,
                action == null ? 0 : action.start, Arrays.stream(s.ready).boxed().toList(), mask,
                right == null ? Vec3.ZERO : right, left == null ? Vec3.ZERO : left,
                s.flight == null ? s.flightReady : s.flight.until, s.angelStart,
                s.strike == null ? null : s.strike.view(),
                rightHook == null ? null : rightHook.view(), leftHook == null ? null : leftHook.view(), availableHands(s),
                action != null ? action.pullJumpAt : -1, action == null ? null : action.slingshot);
    }

    @SubscribeEvent
    static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer player
                && StyleWeapons.of(player).hasMatterPair()) {
            PacketDistributor.sendToPlayer(watcher, snapshot(player, state(player)));
        }
    }

    private static boolean active(ServerPlayer player, StyleState style) {
        return style != null && style.style() == StyleId.MATERIA && style.phase().equals("ACTIVE")
                && player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && StyleService.validKit(player, StyleId.MATERIA) && player.getOffhandItem().isEmpty();
    }

    static void input(ServerPlayer player, int key, int value) {
        StyleState style = StyleService.current(player);
        if (!active(player, style) || MatterChainRide.riding(player)) return;
        State s = state(player);
        long now = player.level().getGameTime();
        if (key == MatterNetwork.CHOOSE) {
            MatterDomain.choose(player, value);
            return;
        }
        if (key == 7 && MatterDomain.close(player)) return;
        if (!StyleService.canAct(player, StyleId.MATERIA) || StyleDefense.disarmed(player)) return;
        if (key == MatterNetwork.REBUILD_PREVIEW) {
            if (style.mode() == StyleMode.AWAKENED && matter(player) && s.angelEnd <= 0 && s.angelStart < 0
                    && s.action == null && !StyleDefense.guarding(player) && now >= s.ready[4] && now >= s.previewAt) {
                s.previewAt = now + 6;
                Vec3 center = MatterReconstruction.center(player);
                var plan = MatterTerrain.plan(player, center, s.commonStart, s.commonEnd);
                MatterNetwork.preview(player, center, MatterTerrain.preview(player, plan));
            }
            return;
        }
        if (key == MatterNetwork.STRIKE) {
            attack(player);
            return;
        }
        if (key == MatterNetwork.VARIANT) {
            if (s.angelEnd > 0 && now >= s.selectReady) {
                s.angelLightning = !s.angelLightning;
                s.selectReady = now + 4;
                sync(player);
            } else if (style.mode() == StyleMode.COMMON && now >= s.selectReady) {
                if (!Mastery.may(player, StyleId.MATERIA, "orb")) return;
                s.selected = !s.selected;
                s.selectReady = now + 4;
                sync(player);
            }
            return;
        }
        if (key == MatterNetwork.FLIGHT) {
            if (matter(player) && style.mode() == StyleMode.AWAKENED && s.angelEnd <= 0 && s.angelStart < 0)
                toggleFlight(player, s, now);
            return;
        }
        if (key == MatterNetwork.REEL_PRESS) {
            if (s.action != null && s.action.id == 4) reelPressed(player, s.action, now);
            return;
        }
        if (key == 0) {
            if (s.action != null && (s.action.id == 3 || s.action.id == 4)) {
                s.controls = value & 15;
                s.controlsAt = now;
                if (s.action.id == 4 && (value & MatterNetwork.RELEASE) != 0)
                    jumpFromGrapple(player, s, (value & MatterNetwork.RELEASE_PREDICTED) != 0);
            }
            return;
        }
        if (key < 1 || key > 7 || s.angelEnd > 0 || s.angelStart >= 0 || s.recall != null) return;
        StyleMode mode = style.mode();
        boolean transformed = mode == StyleMode.AWAKENED && matter(player);
        if (!mode.allowsSkill(key)) return;
        if (!Mastery.mayUse(player, StyleId.MATERIA, key)) return;
        if (key == 4 && !transformed) {
            startGrapple(player, s, mode, now);
            return;
        }
        if (s.action != null || StyleDefense.guarding(player) && !(key == 2 || key == 5 && !transformed)) return;
        if (key == 5 && transformed && !player.onGround()) return;
        int index = key - 1;
        if (!(key == 4 && transformed) && s.ready[index] > now) return;

        List<ItemStack> weapons = StyleWeapons.of(player).matterBlades();
        Vec3 origin = player.getEyePosition().add(0, -.25, 0);
        Vec3 aim = player.getLookAngle().normalize();
        boolean domainTarget = key == 7 && transformed;
        boolean requiresTarget = key == 2 || domainTarget;
        LivingEntity subject = requiresTarget ? firstTarget(player, player.getEyePosition(), aim,
                domainTarget ? MatterTargeting.DOMAIN_RANGE : MatterTargeting.THROW_RANGE,
                MatterTargeting.TARGET_MARGIN) : null;
        if (requiresTarget && (subject == null || value < 0 || value > 0 && subject.getId() != value)) return;
        if (domainTarget && !MatterDomain.canOpen(player, subject)) return;
        Vec3 mark = key == 6 ? MatterRecall.aim(player) : null;
        if (key == 6 && mark == null) return;

        var spec = MatterSkillSpec.get(key, transformed);
        int cost = spec.sustained() ? drainForTick(spec.cost(), 0) : spec.cost();
        if (mode == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(player, now) : !SantoryuSkills.spendEnergy(player, cost)) return;
        CombatBuffer.clear(player);
        Mastery.used(player, StyleId.MATERIA, key);
        if (!(key == 4 && transformed)) cooldown(player, s, key, now, spec.cooldownSeconds());
        if (s.strike != null) {
            s.strike = null;
            StyleService.matterCombo(player, 0, now);
        }
        if (key == 4 && transformed) {
            prepareAngel(player, s, now);
        } else if (key == 6) {
            s.mark = new Mark(player.serverLevel(), mark);
            MatterNetwork.privateEffect(player, MARK, mark);
            say(player, player.position(), CombatSounds.MARK, 1);
        } else if (key == 7 && transformed) {
            endFlight(player, s);
            MatterDomain.open(player, subject);
        } else {
            var action = new Action(key, now, player.serverLevel(), mode, transformed, origin, aim, weapons,
                    (float)SantoryuSkills.swordDamage(player, weapons.get(0)), (float)SantoryuSkills.swordDamage(player, weapons.get(1)));
            if (key == 1 || key == 2 || key == 3 || key == 7) action.right = bladeHand(player, aim, false);
            if (key == 1 || key == 3 || key == 7) action.left = bladeHand(player, aim, true);
            if (key == 2) action.lockedTarget = subject.getUUID();
            if (transformed && key == 5) {
                Vec3 center = MatterReconstruction.center(player);
                action.rebuild = MatterTerrain.route(player, MatterTerrain.plan(player, center, s.commonStart, s.commonEnd));
                effect(player, REBUILD, player.position().add(0, player.getBbHeight() * .56, 0), center,
                        MatterReconstruction.RECOVERY + 15, MatterReconstruction.RADIUS);
                MatterNetwork.rebuildFlow(player, now, action.rebuild.branches());
            }
            s.action = action;
            s.controls = key == 3 ? MatterNetwork.SPIN_HELD : 0;
            s.controlsAt = now;
            if (key == 1 || key == 2 || key == 5 && !transformed || key == 7) swing(player, InteractionHand.MAIN_HAND, 0);
        }
        sync(player);
    }

    static int drainForTick(int rate, long age) {
        return (int)(((age + 1) * rate + 19) / 20 - (age * rate + 19) / 20);
    }

    private static void cooldown(ServerPlayer player, State s, int key, long now, int seconds) {
        s.ready[key - 1] = now + seconds * 20L;
        player.getPersistentData().putLongArray(READY, s.ready);
    }

    static void transition(ServerPlayer player, String phase, boolean impact) {
        if (!phase.equals(StyleService.AWAKENING) || !impact) return;
        Vec3 point = player.position();
        if (matter(player)) effect(player, MATTER_AWAKEN, point, point, 55, 7);
        else effect(player, AWAKEN, point, point, 30, 4);
        bolt(player, point, 9);
    }

    static void entryImpact(ServerPlayer player) {
        Vec3 at = player.getEyePosition().add(0, -.43, 0);
        effect(player, SPARK, at, at, 14, .76f);
        effect(player, MatterNetwork.Visual.IRON_ENTRY, player.position(),
                Vec3.directionFromRotation(0, player.getYRot()), 112, 1);
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s != null && s.grappleReleaseAt >= 0 && (!player.isAlive() || player.isPassenger()
                || player.getAbilities().flying || player.isFallFlying() || player.isInWater() || player.isInLava()
                || player.onClimbable() || (player.onGround() && player.level().getGameTime() - s.grappleReleaseAt > 3)))
            s.grappleReleaseAt = -1;
        StyleState style = StyleService.current(player);
        if (!active(player, style)) {
            if (s != null && s.recall != null) {
                s.recall = null;
                sync(player);
            }
            if (s != null && (style == null || style.style() != StyleId.MATERIA)) {
                if (matter(player) || s.selected || s.action != null || s.angelEnd > 0 || s.angelStart >= 0
                        || s.flight != null || s.strike != null)
                    leave(player);
                s.fires.clear();
            }
            return;
        }
        if (s == null) s = state(player);
        long now = player.level().getGameTime();
        if (s.recall != null) tickRecall(player, s, now);
        if (s.action != null) {
            if (s.action.level != player.serverLevel() || CombatRestrictions.blocksCombatActions(player)
                    || StyleDefense.disarmed(player)) endAction(player, s);
            else tickAction(player, s, now);
        }
        if (s.strike != null) tickStrike(player, s, now);
        CombatBuffer.tick(player);
        if (s.angelStart >= 0) tickAngelPreparation(player, s, now);
        if (s.angelEnd > 0) tickAngel(player, s, now);
        if (style.mode() == StyleMode.AWAKENED && matter(player)) {
            if (s.flight != null && s.angelEnd <= 0 && (now >= s.flight.until || !player.getAbilities().flying
                    || SantoryuSkills.stunned(player) || MatterDomain.restricted(player))) {
                endFlight(player, s);
                sync(player);
            }
            if (!energyLocked(player) && SantoryuSkills.energy(player) == 200) {
                if (now >= s.overloadAt) {
                    player.hurt(source(player, OVERLOAD, null), 5);
                    s.overloadAt = now + 20;
                }
            } else s.overloadAt = now + 20;
        }
        if (!s.fires.isEmpty()) tickFire(player, s, now);
        s.departing.removeIf(action -> {
            action.waves.removeIf(wave -> !advanceWave(player, wave));
            for (Line line : action.lines) if (line.steps < 20) lineStep(player, action, line);
            action.lines.removeIf(line -> line.steps >= 20);
            return action.waves.isEmpty() && action.lines.isEmpty();
        });
    }

    private static void tickAction(ServerPlayer player, State s, long now) {
        Action a = s.action;
        int age = (int)(now - a.start);
        switch (a.id) {
            case 1 -> clash(player, s, a, age);
            case 2 -> throwRight(player, s, a, age);
            case 3 -> spin(player, s, a, age, now);
            case 4 -> grapple(player, s, a, now);
            case 5 -> {
                if (a.matter) {
                    MatterTerrain.rebuild(player, a.rebuild, age);
                    if (age >= MatterReconstruction.RECOVERY) endAction(player, s);
                } else {
                    if (age == MatterAnimationTiming.HIT_RELEASE_TICK) {
                        a.wave = new Wave(a.origin.add(0, .52, 0), a.aim, 20, 6.5f, a.leftDamage * 2,
                            a.weapons.subList(1, 2), 10);
                        say(player, a.origin, CombatSounds.DEEP_CUT, 2);
                    }
                    if (a.wave != null && !advanceWave(player, a.wave)) a.wave = null;
                    if (a.wave == null && age >= MatterAnimationTiming.ticks(MatterAnimationTiming.seconds("skillslash")))
                        endAction(player, s);
                }
            }
            case 7 -> {
                crossedBlades(player, s, a, age);
            }
        }
    }

    private static void clash(ServerPlayer player, State s, Action a, int age) {
        if (age <= 2) return;
        if (age == 3) say(player, a.origin, CombatSounds.CHAIN_THROW, 1);
        if (age <= 10) {
            Vec3 oldRight = a.right, oldLeft = a.left;
            double t = (age - 2) / 8.0;
            Vec3 side = horizontalSide(player, a.aim);
            Vec3 center = a.origin.add(a.aim.scale(5 * t));
            double spacing = .16 * (1 - t) + Math.sin(Math.PI * t) * 1.1;
            Vec3 right = bladeHand(player, a.aim, false).lerp(center, Math.min(1, t * 3)).add(side.scale(spacing));
            Vec3 left = bladeHand(player, a.aim, true).lerp(center, Math.min(1, t * 3)).add(side.scale(-spacing));
            a.right = clip(player, oldRight, right).getLocation();
            a.left = clip(player, oldLeft, left).getLocation();
            collectBlade(player, a, oldRight, a.right, a.rightDamage, a.weapons.subList(0, 1));
            collectBlade(player, a, oldLeft, a.left, a.leftDamage, a.weapons.subList(1, 2));
            if (age == 10 && a.right.distanceToSqr(a.left) < .64) {
                Vec3 point = a.right.lerp(a.left, .5);
                effect(player, SPARK, point, point, 16, 1.3f);
                say(player, point, CombatSounds.BLADE_CLASH, 2);
                for (LivingEntity target : nearby(player, point, 1.2, 1.25)) {
                    if (!visible(player, point, target)) continue;
                    if (hit(player, target, a.total() * (a.matter ? 3 : 2), a.weapons, true, 1)) {
                        target.igniteForSeconds(4);
                        a.follow.add(target.getUUID());
                    }
                }
            }
            sync(player);
            return;
        }
        if (age <= 17) {
            double absorb = 1.0 / (18 - age);
            a.right = a.right.lerp(bladeHand(player, a.aim, false), absorb);
            a.left = a.left.lerp(bladeHand(player, a.aim, true), absorb);
            sync(player);
        } else if (age == 18) {
            if (a.mode == StyleMode.AWAKENED && !a.matter && !a.follow.isEmpty()) {
                a.right = bladeHand(player, a.aim, false);
                a.left = null;
            } else a.right = a.left = null;
            sync(player);
        }
        if (a.mode == StyleMode.AWAKENED && !a.matter && !a.follow.isEmpty() && age >= 19 && age <= 31)
            sling(player, a, age);
        if (a.mode == StyleMode.AWAKENED && (a.matter ? age == 16 || age == 24 : age == 26)) {
            for (UUID uuid : a.follow) {
                if (!(a.level.getEntity(uuid) instanceof LivingEntity target) || !CombatTargets.valid(player, target)) continue;
                if (a.matter) {
                    bolt(player, target.position(), 8);
                    hit(player, target, a.total() * 1.5f, a.weapons, true, 1);
                } else if (hit(player, target, a.total(), a.weapons, true, 1)) {
                    Vec3 direction = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
                    push(target, direction.scale(1.35).add(0, 1.05, 0));
                    effect(player, SPARK, Bodies.box(target).getCenter(), target.position(), 9, .86f);
                    a.thrown.add(uuid);
                }
            }
        }
        if (!a.thrown.isEmpty() && age > 29) {
            a.thrown.removeIf(uuid -> {
                if (!(a.level.getEntity(uuid) instanceof LivingEntity living) || !living.isAlive()) return true;
                Vec3 pos = living.position(), motion = living.getDeltaMovement();
                if (age < 65 && (motion.y >= 0 || a.level.noCollision(living,
                        Bodies.box(living).move(motion.x, motion.y * 2 - .35, motion.z)))) return false;
                bolt(player, pos, 12);
                hit(player, living, a.total(), a.weapons, true, 1);
                return true;
            });
        }
        if (age >= (a.mode == StyleMode.AWAKENED && !a.matter ? 32 : 26) && a.thrown.isEmpty() || age >= 66)
            endAction(player, s);
    }

    private static void sling(ServerPlayer player, Action a, int age) {
        if (age == 21) say(player, player.position(), CombatSounds.CHAIN_WHIRL, 1);
        Vec3 hand = bladeHand(player, a.aim, false);
        Vec3 side = horizontalSide(player, a.aim);
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 back = hand.subtract(forward.scale(2.05)).add(side.scale(.75)).add(0, .30, 0);
        LivingEntity target = a.follow.stream().map(a.level::getEntity).filter(LivingEntity.class::isInstance)
                .map(LivingEntity.class::cast).filter(t -> CombatTargets.valid(player, t)).findFirst().orElse(null);
        Vec3 contact = target == null ? hand.add(forward.scale(4)) : Bodies.box(target).getCenter();
        Vec3 there;
        if (age <= 22) there = hand.lerp(back, (age - 18) / 4.0);
        else if (age <= 26) {
            double progress = (age - 22) / 4.0;
            there = back.lerp(contact, progress).add(side.scale(Math.sin(progress * Math.PI) * 1.25));
        } else there = hand.lerp(contact, (31 - age) / 5.0);
        a.right = clip(player, hand, there).getLocation();
        sync(player);
    }

    private static void collectBlade(ServerPlayer player, Action a, Vec3 from, Vec3 to, float damage, List<ItemStack> weapon) {
        for (LivingEntity target : segment(player, from, to, .58)) {
            if (!a.bladeHits.add(target.getUUID())) continue;
            if (hit(player, target, damage * (a.matter ? 1.5f : 1), weapon, false, 1)) a.follow.add(target.getUUID());
        }
        Bodies.smash(player, from, to, .58, damage, a.bladeHits);
    }

    private static void throwRight(ServerPlayer player, State s, Action a, int age) {
        boolean allCuts = a.mode == StyleMode.AWAKENED && !a.matter;
        if (age == 1) say(player, a.origin, CombatSounds.CHAIN_THROW, 1);
        if (age <= 10 && !a.contact) {
            Vec3 origin = allCuts ? a.origin.add(0, .25, 0) : a.origin;
            Vec3 previous = a.right == null || (allCuts && age <= 1) ? origin : a.right;
            LivingEntity locked = a.level.getEntity(a.lockedTarget) instanceof LivingEntity living
                    && CombatTargets.valid(player, living) ? living : null;
            Vec3 aim = locked == null ? a.aim : Bodies.box(locked).getCenter().subtract(origin).normalize();
            Vec3 end = origin.add(aim.scale(.8 * age));
            var block = clip(player, previous, end);
            a.right = block.getLocation();
            if (locked != null && segment(player, previous, a.right, .45).contains(locked)) {
                LivingEntity target = locked;
                a.right = Bodies.box(target).getCenter();
                a.contact = true;
                if (hit(player, target, a.rightDamage, a.weapons.subList(0, 1), false, 2)) {
                    a.target = target.getUUID();
                    effect(player, SPARK, a.right, a.right, 10, .7f);
                    say(player, a.right, CombatSounds.CHAIN_PIN, 1);
                    if (a.matter) {
                        Vec3 feet = ground(player, target.position(), 8);
                        effect(player, HAND, feet, target.position().add(0, 2.8, 0), 18, 1.9f);
                    }
                }
            } else if (block.getType() != HitResult.Type.MISS || age == 10) a.contact = true;
        } else if (a.target != null && a.level.getEntity(a.target) instanceof LivingEntity target
                && CombatTargets.valid(player, target)) {
            if (a.matter) {
                if (++a.contactAge == 7) {
                    Vec3 inward = player.position().subtract(target.position()).multiply(1, 0, 1).normalize();
                    push(target, inward.scale(1.25).add(0, .46, 0));
                }
                if (a.right != null) {
                    Vec3 hand = bladeHand(player, a.aim, false);
                    a.right = a.right.lerp(hand, .38);
                    if (a.right.distanceTo(hand) < .26) a.right = null;
                }
            } else {
                a.contactAge++;
                Vec3 inward = player.position().subtract(target.position());
                boolean close = inward.lengthSqr() <= 4 && (!allCuts || a.contactAge > 1);
                if (close || a.contactAge >= 12 || (!allCuts
                        && !a.level.noCollision(target, Bodies.box(target).move(inward.normalize().scale(.65))))) {
                    if (allCuts) SantoryuSkills.stunWithMomentum(target, 30);
                    a.target = null;
                } else {
                    Vec3 motion = inward.normalize().scale(.68).add(0, .08, 0);
                    if (allCuts && target.onGround() && inward.y < 0) {
                        // Keep pulling along the ledge while the floor blocks the downward motion.
                        Vec3 alongFloor = inward.multiply(1, 0, 1);
                        motion = alongFloor.normalize().scale(Math.min(.68, alongFloor.length())).add(0, motion.y, 0);
                    }
                    push(target, motion);
                    a.right = Bodies.box(target).getCenter();
                }
            }
        } else if (a.right != null) a.right = a.right.lerp(bladeHand(player, a.aim, false), .38);
        if (age >= 26 || a.contact && a.target == null
                && (a.right == null || a.right.distanceTo(bladeHand(player, a.aim, false)) < .26))
            endAction(player, s);
        else sync(player);
    }

    private static void spin(ServerPlayer player, State s, Action a, int age, long now) {
        a.waves.removeIf(wave -> !advanceWave(player, wave));
        for (var line : a.lines) if (line.steps < 20) lineStep(player, a, line);
        a.lines.removeIf(line -> line.steps >= 20);
        if (age >= 100 || now - s.controlsAt > 8 || (s.controls & MatterNetwork.SPIN_HELD) == 0
                || age > 0 && !SantoryuSkills.spendEnergy(player, drainForTick(MatterSkillSpec.get(3, a.matter).cost(), age))) {
            if (!a.waves.isEmpty() || !a.lines.isEmpty()) s.departing.add(a);
            endAction(player, s);
            return;
        }
        a.right = MatterSpin.blade(player.position(), age, 0, MatterSpin.extend(age));
        a.left = MatterSpin.blade(player.position(), age, 1, MatterSpin.extend(age));
        if (age % 10 == 0) {
            say(player, player.position(), CombatSounds.CHAIN_WHIRL, 1);
            for (LivingEntity target : nearby(player, player.position().add(0, .9, 0), 5, 1.65))
                if (visible(player, player.getEyePosition(), target)) hit(player, target,
                        a.rightDamage * 1.5f, a.weapons.subList(0, 1), true, 3);
        }
        if (age % 20 == 0 && a.mode == StyleMode.AWAKENED) {
            Vec3 start = player.position().add(0, 1, 0);
            if (a.matter) {
                for (int i = 0; i < 2; i++) a.lines.add(new Line(start, randomDirection(player)));
            } else {
                Vec3 forward = randomDirection(player);
                a.waves.add(new Wave(start, forward, 20, 4, a.total(), a.weapons, 1));
                say(player, start, CombatSounds.CRYSTAL_CUT, 1);
                a.waves.add(new Wave(start, forward.scale(-1), 20, 4, a.total(), a.weapons, 1));
            }
        }
    }

    private static void lineStep(ServerPlayer player, Action a, Line line) {
        Vec3 point = ground(player, line.origin.add(line.direction.scale(++line.steps)), 5);
        if (!player.serverLevel().hasChunkAt(BlockPos.containing(point))) return;
        bolt(player, point, 6);
        for (LivingEntity target : nearby(player, point.add(0, .8, 0), .85, 2.4))
            if (line.hits.add(target.getUUID())) hit(player, target, a.total(), a.weapons, true, 3);
    }

    private static void startGrapple(ServerPlayer player, State s, StyleMode mode, long now) {
        Action action = s.action;
        if (action != null && (action.id != 4 || StyleDefense.guarding(player))) return;
        int arm = s.nextHookArm;
        if (occupiedForHook(s, arm)) arm ^= 1;
        if (occupiedForHook(s, arm)) return;
        Vec3 eye = player.getEyePosition(), aim = player.getLookAngle().normalize();
        BlockHitResult target = clip(player, eye, eye.add(aim.scale(MatterGrapple.RANGE)));
        if (target.getType() == HitResult.Type.MISS || !player.level().hasChunkAt(target.getBlockPos())) return;
        var spec = MatterSkillSpec.get(4, false);
        if (mode == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(player, now)
                : !SantoryuSkills.spendEnergy(player, spec.cost())) return;
        if (action == null) {
            action = new Action(4, now, player.serverLevel(), mode, false, eye, aim, List.of(), 0, 0);
            action.lastTetherPosition = player.position();
            s.action = action;
            s.controls = 0;
            s.controlsAt = now;
        }
        Mastery.used(player, StyleId.MATERIA, 4);
        var hook = new Hook(now, target, aim, bladeHand(player, aim, arm == 1));
        action.hooks[arm] = hook;
        action.blade(arm, hook.launch);
        s.nextHookArm = arm ^ 1;
        say(player, hook.launch, CombatSounds.CHAIN_THROW, 1);
        swing(player, arm == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, arm);
        sync(player);
    }

    private static boolean occupiedForHook(State state, int arm) {
        return state.action != null && state.action.hook(arm) != null
                || state.strike != null && (state.strike.combo & ~state.strike.caught & 1 << arm) != 0;
    }

    private static void reelPressed(ServerPlayer player, Action action, long now) {
        if (!action.tethered() || action.slingshot != null) return;
        long previous = action.lastReelPress;
        action.lastReelPress = now;
        if (previous < 0 || now - previous > MatterGrapple.REEL_DOUBLE_TAP_TICKS
                || !player.onGround() && (action.lastGrounded < 0 || now - action.lastGrounded > 12)) return;
        Hook right = action.hook(0), left = action.hook(1);
        action.slingshot = MatterGrapple.prepareSlingshot(now, MatterGrapple.harness(player),
                right == null || right.length <= 0 ? null : right.anchor,
                left == null || left.length <= 0 ? null : left.anchor);
        if (action.slingshot != null) {
            action.lastReelPress = -1;
            say(player, player.position(), CombatSounds.CHAIN_CATCH, 1);
            sync(player);
        }
    }

    private static void grapple(ServerPlayer player, State s, Action a, long now) {
        Vec3 position = player.position();
        Vec3 displacement = position.subtract(a.lastTetherPosition);
        if (displacement.lengthSqr() > .001) {
            a.tetherMotion = displacement.lengthSqr() <= (a.slingshot == null ? 25 : 100) ? displacement : Vec3.ZERO;
            a.motionTick = now;
        } else if (now - a.motionTick > 2) a.tetherMotion = Vec3.ZERO;
        a.lastTetherPosition = position;
        int keys = now - s.controlsAt <= 8 ? s.controls : 0;
        Vec3 harness = MatterGrapple.harness(player), velocity = player.getDeltaMovement();
        boolean changed = false;
        if (player.onGround()) a.lastGrounded = now;
        if (a.slingshot != null && (a.slingshot.expired(now) || (keys & MatterNetwork.DESCEND) != 0)) {
            a.slingshot = null;
            changed = true;
        }
        int hopCandidates = 0;
        for (int arm = 0; arm < a.hooks.length; arm++) {
            Hook hook = a.hooks[arm];
            if (hook == null) continue;
            if (!a.level.hasChunkAt(hook.block) || a.level.getBlockState(hook.block).getCollisionShape(a.level, hook.block).isEmpty()
                    || harness.distanceTo(hook.anchor) > MatterGrapple.RANGE + 2.5) {
                a.hooks[arm] = null;
                a.blade(arm, null);
                changed = true;
                continue;
            }
            int age = (int)(now - hook.start);
            if (!hook.pinned) {
                double t = Math.clamp(age / (double)hook.flightTicks, 0, 1);
                a.blade(arm, hook.launch.lerp(hook.anchor, t).add(0, Math.sin(t * Math.PI) * .30, 0));
                if (age >= hook.flightTicks) {
                    hook.pinned = true;
                    a.blade(arm, hook.anchor);
                    effect(player, SPARK, hook.anchor, hook.anchor, 14, .8f);
                    a.level.sendParticles(ParticleTypes.CRIT, hook.anchor.x, hook.anchor.y, hook.anchor.z, 8, .14, .14, .14, .12);
                    say(player, hook.anchor, CombatSounds.CHAIN_PIN, 1.5f);
                }
                changed = true;
                continue;
            }
            if (age < hook.flightTicks + 4) continue;
            if (hook.length == 0) {
                hook.length = Math.clamp(harness.distanceTo(hook.anchor), MatterGrapple.REST_LENGTH, MatterGrapple.RANGE);
                hook.reeling = true;
                changed = true;
            }
            if ((keys & MatterNetwork.DESCEND) != 0 || age >= hook.flightTicks + 4 + MatterGrapple.AUTO_REEL_TICKS)
                hook.reeling = false;
            double previousLength = hook.length;
            hook.length = MatterGrapple.length(previousLength, a.mode, hook.reeling, keys);
            if (a.slingshot != null) hook.length = a.slingshot.reel(now, harness, arm, hook.length, previousLength);
            if (hook.length <= MatterGrapple.REST_LENGTH) hook.reeling = false;
            if (!hook.hopUsed && hook.length < previousLength
                    && hook.anchor.subtract(harness).horizontalDistanceSqr() > 4)
                hopCandidates |= 1 << arm;
        }
        if (a.hooks[0] == null && a.hooks[1] == null) {
            endAction(player, s);
        } else {
            Hook right = a.hooks[0], left = a.hooks[1];
            int tethered = (right != null && right.length > 0 ? 1 : 0) | (left != null && left.length > 0 ? 2 : 0);
            if (a.slingshot != null && (a.slingshot.arms() & tethered) != a.slingshot.arms()) {
                a.slingshot = null;
                changed = true;
            }
            double extra = right != null && left != null && right.length > 0 && left.length > 0
                    ? MatterGrapple.sharedSlack(right.anchor, right.length, left.anchor, left.length) : 0;
            boolean hopping = a.pullJumpAt >= 0 && now - a.pullJumpAt < MatterGrapple.PULL_JUMP_TICKS;
            for (Hook hook : a.hooks) if (hook != null && hook.length > 0) hook.length += extra;
            Vec3 pulled = grappleVelocity(a, harness, velocity, hopping);
            if (!hopping && hopCandidates != 0 && MatterGrapple.wouldDragOnGround(player, velocity, pulled)) {
                a.pullJumpAt = now;
                for (int arm = 0; arm < a.hooks.length; arm++)
                    if ((hopCandidates & 1 << arm) != 0) a.hooks[arm].hopUsed = true;
                pulled = grappleVelocity(a, harness, MatterGrapple.pullJump(velocity), true);
                player.resetFallDistance();
                changed = true;
            }
            if (a.slingshot != null) pulled = a.slingshot.accelerate(now, harness, pulled);
            player.setDeltaMovement(pulled);
            if (changed || now % 4 == 0) sync(player);
        }
    }

    private static Vec3 grappleVelocity(Action action, Vec3 harness, Vec3 velocity, boolean hopping) {
        for (Hook hook : action.hooks)
            if (hook != null && hook.length > 0)
                velocity = MatterGrapple.tensionDuringPull(harness, velocity, hook.anchor, hook.length, hopping);
        return velocity;
    }

    private static void jumpFromGrapple(ServerPlayer player, State state, boolean predicted) {
        Action action = state.action;
        if (action.tethered()) {
            long now = player.level().getGameTime();
            Vec3 moving = player.getDeltaMovement();
            Vec3 reported = player.position().subtract(action.lastTetherPosition);
            double distanceSqr = reported.lengthSqr();
            double maxDistanceSqr = action.slingshot == null ? 25 : 100;
            if (distanceSqr > .001 && distanceSqr <= maxDistanceSqr) moving = reported;
            else if (now - action.motionTick <= 2) moving = action.tetherMotion;
            // Rope tension can report a high velocity even when a wall stopped the player.
            Vec3 measured = distanceSqr > maxDistanceSqr ? Vec3.ZERO : distanceSqr > .001 ? reported
                    : now - action.motionTick <= 1 ? action.tetherMotion : Vec3.ZERO;
            double jump = player.getAttributeValue(Attributes.JUMP_STRENGTH);
            var slingshot = action.slingshot;
            Vec3 motion = slingshot == null ? MatterGrapple.jump(moving, jump) : slingshot.release(now, moving, jump);
            boolean boosted = slingshot != null && slingshot.releaseReady(now, moving);
            if (boosted)
                say(player, player.position(), CombatSounds.CHAIN_REEL, 1);
            player.setDeltaMovement(motion);
            // A controlling client already used its exact velocity before releasing.
            // An entity-motion packet here would replace it with the older server sample.
            if (!predicted) player.hurtMarked = true;
            state.grappleSafeFall = MatterGrapple.safeReleaseFall(measured, motion, boosted);
            state.grappleReleaseAt = state.grappleSafeFall > 0 ? now : -1;
            if (state.grappleSafeFall > 0) player.resetFallDistance();
        }
        endAction(player, state);
    }

    @SubscribeEvent(receiveCanceled = true)
    static void grappleFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s == null || s.grappleReleaseAt < 0) return;
        s.grappleReleaseAt = -1;
        double extra = Math.max(0, s.grappleSafeFall - player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE));
        event.setDistance((float)Math.max(0, event.getDistance() - extra));
    }

    private static boolean advanceWave(ServerPlayer player, Wave wave) {
        Vec3 from = wave.position;
        boolean cutting = wave.cutLayers > 0;
        double step = cutting ? 1 : Math.min(1.7, wave.remaining);
        Vec3 to = from.add(wave.aim.scale(step));
        if (!player.serverLevel().hasChunkAt(BlockPos.containing(to))) return false;
        Vec3 side = horizontalSide(player, wave.aim);
        Vec3 diagonal = wave.depth == 1 ? side
                : side.scale(.79).add(wave.aim.cross(side).normalize().scale(.61)).normalize();
        int halfSamples = (int)Math.ceil(wave.width / .84);

        if (cutting) {
            var blocks = new LinkedHashSet<BlockPos>();
            int slices = (int)Math.ceil(wave.width);
            for (int slice = -slices; slice <= slices; slice++) {
                Vec3 middle = from.lerp(to, .5).add(diagonal.scale(slice * .5));
                blocks.add(BlockPos.containing(middle));
            }
            MatterTerrain.cut(player, List.copyOf(blocks), 12);
            sweepWave(player, wave, from, to, diagonal, halfSamples);
            effect(player, SLASH, from, to, 4, wave.width);
            wave.position = to;
            return --wave.cutLayers > 0;
        }

        BlockHitResult wall = clip(player, from, to);
        double wallDistance = from.distanceTo(wall.getLocation());
        if (wave.depth > 1) {
            for (int slice = -halfSamples; slice <= halfSamples; slice++) {
                Vec3 offset = diagonal.scale(slice * wave.width / (2 * halfSamples));
                Vec3 start = from.add(offset);
                BlockHitResult edge = clip(player, start, to.add(offset));
                double distance = start.distanceTo(edge.getLocation());
                if (edge.getType() == HitResult.Type.BLOCK && !edge.isInside()
                        && edge.getDirection().getAxis().isHorizontal() && distance < wallDistance) {
                    wall = edge;
                    wallDistance = distance;
                }
            }
        }
        Vec3 end = from.add(wave.aim.scale(wallDistance));
        sweepWave(player, wave, from, end, diagonal, halfSamples);
        effect(player, wave.depth == 1 ? STRAIGHT_SLASH : SLASH, from, end, 4, wave.width);
        wave.position = end;
        if (wall.getType() == HitResult.Type.BLOCK) {
            impactWall(player, wall, wave.depth == 1);
            wave.cutLayers = wave.depth > 1 ? wave.depth : 0;
            return wave.cutLayers > 0;
        }
        wave.remaining -= step;
        return wave.remaining > .01;
    }

    private static void sweepWave(ServerPlayer player, Wave wave, Vec3 from, Vec3 end, Vec3 diagonal, int halfSamples) {
        for (int slice = -halfSamples; slice <= halfSamples; slice++) {
            Vec3 offset = diagonal.scale(slice * wave.width / (2 * halfSamples));
            Vec3 start = from.add(offset);
            Vec3 finish = clip(player, start, end.add(offset)).getLocation();
            for (LivingEntity target : segment(player, start, finish, wave.depth > 1 ? .52 : .35))
                if (wave.hit.add(target.getUUID())) hit(player, target, wave.damage, wave.weapons, false, wave.depth > 1 ? 6 : 3);
            Bodies.smash(player, start, finish, wave.depth > 1 ? .52 : .35, wave.damage, wave.hit);
        }
    }

    private static void impactWall(ServerPlayer player, BlockHitResult wall, boolean straight) {
        Vec3 hit = wall.getLocation();
        if (straight) {
            var blocks = new ArrayList<BlockPos>();
            BlockPos center = wall.getBlockPos();
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1)))
                if (pos.distSqr(center) <= 2) blocks.add(pos.immutable());
            MatterTerrain.cut(player, blocks, 2);
        }
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, hit.x, hit.y + .12, hit.z, 13, .30, .18, .30, .019);
        say(player, hit, CombatSounds.WALL, 1.5f);
        effect(player, SPARK, hit, hit, 16, 2.2f);
    }

    private static void crossedBlades(ServerPlayer player, State s, Action a, int age) {
        Vec3 forward = a.aim.multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < 1e-6) forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 side = horizontalSide(player, forward);
        if (age == 1) say(player, a.origin, CombatSounds.CHAIN_WHIRL, 1);
        if (age <= 9) {
            double progress = age / 9.0;
            Vec3 desired = a.origin.add(forward.scale(5 * progress));
            var wall = clip(player, a.origin, desired);
            a.anchor = wall.getLocation();
            double cross = .58 * Math.cos(Math.PI * progress);
            Vec3 center = a.anchor.add(0, .43 * Math.sin(Math.PI * progress), 0);
            Vec3 right = clip(player, a.right, center.add(side.scale(cross))).getLocation();
            Vec3 left = clip(player, a.left, center.subtract(side.scale(cross))).getLocation();
            collectBlade(player, a, a.right, right, a.rightDamage * 1.5f, a.weapons.subList(0, 1));
            collectBlade(player, a, a.left, left, a.leftDamage * 1.5f, a.weapons.subList(1, 2));
            a.right = right;
            a.left = left;
            a.contact |= wall.getType() == HitResult.Type.BLOCK;
            sync(player);
        } else if (age <= 16) {
            double step = 1.0 / (17 - age);
            a.right = a.right.lerp(bladeHand(player, forward, false), step);
            a.left = a.left.lerp(bladeHand(player, forward, true), step);
            if (age == 16) a.right = a.left = null;
            sync(player);
        }
        if (age >= 10 && age < 20 && (!a.contact || age == 10))
            groundCut(player, a, forward, age - 10);
        if (age >= 24) endAction(player, s);
    }

    private static void groundCut(ServerPlayer player, Action a, Vec3 forward, int step) {
        Vec3 point = ground(player, a.anchor.add(forward.scale(step)), 6);
        if (!player.serverLevel().hasChunkAt(BlockPos.containing(point))) return;
        if (step == 0) {
            effect(player, CROSS, point.add(0, .5, 0), point.add(forward), 14, 2.8f);
            CombatFeedback.frame(player, CombatFeedback.Kind.CROSS, point, forward);
        }
        double height = (step + 1) * 1.5;
        bolt(player, point, Math.max(5, height));
        effect(player, GROUND_CUT, point, point.add(forward), 12, (float) height);
        for (var target : segment(player, point, point.add(0, height, 0), .7))
            if (a.bladeHits.add(target.getUUID())) hit(player, target, a.total() * 1.5f, a.weapons, true, 7);
    }

    static boolean bladesAway(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        return state != null && state.strike != null && state.strike.caught != state.strike.combo;
    }

    static long basicReadyAt(ServerPlayer player, long now) {
        State state = STATES.get(player.getUUID());
        if (state == null || state.angelStart >= 0 || MatterChainRide.riding(player)
                || state.action != null && (state.action.id != 2 && state.action.id != 4 || availableHands(state, false) == 0))
            return Long.MAX_VALUE;
        if (state.angelEnd > 0) return state.attackReady;
        if (!bladesAway(player)) return now;
        Strike strike = state.strike;
        int arrival = 0;
        for (int hand = 0; hand < 2; hand++) {
            if ((strike.combo & (1 << hand)) != 0) arrival = Math.max(arrival, strike.blades[hand].arrival);
        }
        return strike.start + arrival;
    }

    static void attack(ServerPlayer player) {
        StyleState style = StyleService.current(player);
        State s = STATES.get(player.getUUID());
        long now = player.level().getGameTime();
        if (s == null || !StyleService.canAct(player, StyleId.MATERIA) || s.angelStart >= 0
                || MatterChainRide.riding(player)
                || StyleDefense.guarding(player) || StyleDefense.disarmed(player)) return;
        if (s.action != null && s.action.id != 2 && s.action.id != 4) return;
        if (s.angelEnd <= 0) {
            if (bladesAway(player)) {
                // Input can reach the server just before the return is processed in this tick.
                CombatBuffer.offer(player, StyleId.MATERIA, null, Math.max(now + 1, basicReadyAt(player, now)));
                return;
            }
            int hand = s.action == null ? 0 : availableHands(s);
            if (s.action != null && hand == 0) return;
            CombatBuffer.clear(player);
            int combo = s.action != null ? (hand & 1) != 0 ? 1 : 2
                    : now - style.comboStart() > 55 ? 1 : style.combo() % 3 + 1;
            s.strike = new Strike(combo, now, player.getLookAngle(), StyleWeapons.of(player).matterBlades());
            StyleService.matterCombo(player, combo, now);
            return;
        }
        if (now < s.attackReady) {
            CombatBuffer.offer(player, StyleId.MATERIA, null, s.attackReady);
            return;
        }
        CombatBuffer.clear(player);
        int hand = s.nextAngelHand++ % 2;
        s.attackReady = now + 16;
        List<ItemStack> blades = StyleWeapons.of(player).matterBlades();
        Vec3 start = player.getEyePosition();
        Vec3 aim = player.getLookAngle();
        swing(player, hand == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, hand);
        float damage = (float)(3 * (SantoryuSkills.swordDamage(player, blades.get(0))
                + SantoryuSkills.swordDamage(player, blades.get(1))));
        var target = firstTarget(player, start, aim, 16, .67);
        if (target == null) return;
        Vec3 end = Bodies.box(target).getCenter();
        if (!visible(player, start, target)) return;
        if (player.isShiftKeyDown()) {
            s.fires.removeIf(fire -> fire.target.equals(target.getUUID()));
            s.fires.add(new WhiteFire(target.getUUID(), now));
            effect(player, FIRE, target.position(), end, 20, 1);
        } else {
            effect(player, BOLT, end, start, 9, .55f);
            float healthBefore = StyleWeaponEffects.healthWithAbsorption(target);
            if (hit(player, target, damage, blades, true, 6))
                CombatFeedback.confirmedFrame(player, target, CombatFeedback.Kind.ANGEL_HIT, start,
                        end.subtract(start).normalize(), healthBefore);
            CombatFeedback.frame(player, CombatFeedback.Kind.ANGEL, end, end.subtract(start).normalize());
        }
    }

    private static void tickStrike(ServerPlayer player, State state, long now) {
        Strike strike = state.strike;
        int age = (int)(now - strike.start);
        if (CombatRestrictions.blocksCombatActions(player) || StyleDefense.disarmed(player)) {
            state.strike = null;
            StyleService.matterCombo(player, 0, now);
            return;
        }
        if (age < MatterAnimationTiming.HIT_RELEASE_TICK) return;
        if (age == MatterAnimationTiming.HIT_RELEASE_TICK)
            CombatSounds.play(player, player.position(), CombatSounds.CHAIN_THROW, 1, strike.combo == 3 ? .88f : 1.06f);
        if (strike.caught == strike.combo) {
            var view = strike.view();
            int last = Math.max(view.rightArrival(), view.leftArrival());
            String recovery = MatterAnimationTiming.hitClip(strike.combo, false) + "_final";
            if (age >= last + MatterAnimationTiming.ticks(MatterAnimationTiming.seconds(recovery))) {
                state.strike = null;
                sync(player);
            }
            return;
        }
        double time = (age - MatterAnimationTiming.HIT_RELEASE_TICK) / (double)MatterAnimationTiming.HIT_FLIGHT_TICKS;
        float yaw = (float)Math.toDegrees(Math.atan2(-strike.aim.x, strike.aim.z));
        float pitch = (float)-Math.toDegrees(Math.atan2(strike.aim.y, strike.aim.horizontalDistance()));
        float turn = net.minecraft.util.Mth.wrapDegrees(player.getYRot() - yaw);
        strike.aim = Vec3.directionFromRotation(pitch + Math.clamp((player.getXRot() - pitch) * .22f, -9, 9),
                yaw + Math.clamp(turn * .22f, -11, 11));
        var blades = strike.weapons;
        float damage = 0;
        for (int blade = 0; blade < 2; blade++) if ((strike.combo & 1 << blade) != 0)
            damage += (float)SantoryuSkills.swordDamage(player, blades.get(blade));
        var mode = StyleService.current(player).mode();
        boolean singleTarget = matter(player) && mode == StyleMode.AWAKENED;
        boolean wallRecall = singleTarget || mode == StyleMode.SIMPLE || mode == StyleMode.COMMON;
        if (singleTarget) damage *= 2;
        var weapons = strike.combo == 3 ? blades : blades.subList(strike.combo - 1, strike.combo);
        for (int blade = 0; blade < 2; blade++) {
            int bit = 1 << blade;
            if ((strike.combo & bit) == 0 || (strike.caught & bit) != 0) continue;
            var flight = strike.blades[blade];
            if (age >= flight.arrival) {
                flight.position = null;
                strike.caught |= bit;
                say(player, player.position(), CombatSounds.CHAIN_CATCH, 1);
                continue;
            }
            Vec3 hand = bladeHand(player, strike.aim, blade == 1);
            if (flight.launch == null) flight.launch = hand;
            Vec3 previous = flight.position == null ? flight.launch : flight.position;
            if (flight.impact != null) {
                double returning = (age - flight.impactAge) / (double)(flight.arrival - flight.impactAge);
                flight.position = flight.impact.lerp(hand, MatterAnimationTiming.ease(returning));
                continue;
            }
            Vec3 side = horizontalSide(player, strike.aim);
            Vec3 forward = strike.aim.scale(5 * MatterAnimationTiming.ease(time / .29));
            double sideways = strike.combo == 3 ? 0 : (blade == 0 ? -1 : 1) * .9 * MatterAnimationTiming.ease((time - .25) / .24);
            Vec3 tip = flight.launch.add(forward).add(side.scale(sideways));
            tip = tip.lerp(hand, MatterAnimationTiming.ease((time - .46) / .54));
            BlockHitResult contact = clip(player, previous, tip);
            tip = contact.getLocation();
            if (time <= .66) {
                for (var target : segment(player, previous, tip, .52)) {
                    if (singleTarget) {
                        if (strike.hits.isEmpty()) {
                            strike.hits.add(target.getUUID());
                            if (basicHit(player, target, damage, weapons)) {
                                Vec3 backward = player.position().subtract(target.position());
                                if (backward.horizontalDistanceSqr() < 1e-6) backward = strike.aim.scale(-1);
                                target.knockback(1.75, backward.x, backward.z);
                                target.hurtMarked = true;
                                target.forceAddEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20), player);
                            }
                        }
                        Vec3 at = Bodies.box(target).inflate(.25).clip(previous, tip).orElse(tip);
                        strikeImpact(player, flight, at, age, false);
                        break;
                    }
                    if (strike.hits.add(target.getUUID())) basicHit(player, target, damage, weapons);
                }
            }
            if (time <= .66) Bodies.smash(player, previous, tip, .52, damage, strike.hits);
            if (flight.impact == null && wallRecall && contact.getType() == HitResult.Type.BLOCK)
                strikeImpact(player, flight, tip, age, true);
            flight.position = flight.impact == null ? tip : flight.impact;
        }
        sync(player);
    }

    private static void strikeImpact(ServerPlayer player, StrikeBlade blade, Vec3 contact, int age, boolean block) {
        blade.impact = contact;
        blade.impactAge = age;
        blade.arrival = Math.min(blade.arrival, age + MatterAnimationTiming.HIT_IMPACT_RETURN_TICKS);
        if (block) say(player, contact, CombatSounds.CHAIN_PIN, 1);
        effect(player, SPARK, contact, contact, 6, .42f);
    }

    private static void swing(ServerPlayer player, InteractionHand hand, int bladeIndex) {
        player.swing(player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? hand
                : bladeIndex == 0 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
    }

    private static void tickFire(ServerPlayer player, State s, long now) {
        s.fires.removeIf(fire -> {
            long age = now - fire.start;
            if (age > 100 || !(player.serverLevel().getEntity(fire.target) instanceof LivingEntity target)
                    || !CombatTargets.valid(player, target)) return true;
            if (age > 0 && age % 20 == 0) {
                hit(player, target, 5, List.of(), true, 6);
                effect(player, FIRE, target.position(), Bodies.box(target).getCenter(), 20, 1);
            }
            return age == 100;
        });
    }

    private static void prepareAngel(ServerPlayer player, State s, long now) {
        s.angelStart = now;
        s.angelAnchor = player.position();
        s.angelNoGravity = player.isNoGravity();
        player.getPersistentData().putBoolean(GRAVITY_OVERRIDE, s.angelNoGravity);
        player.setNoGravity(true);
        endFlight(player, s);
        StyleService.consumeMatterAwakeningTime(player);
        player.stopUsingItem();
        effect(player, MatterNetwork.Visual.ANGEL_CHARGE, s.angelAnchor, s.angelAnchor, 120, 8);
    }

    private static void tickAngelPreparation(ServerPlayer player, State s, long now) {
        long age = now - s.angelStart;
        Vec3 upward = new Vec3(0, 10 * MatterAnimationTiming.ease((age - 16) / 68.0), 0);
        Vec3 lift = net.minecraft.world.entity.Entity.collideBoundingBox(player, upward,
                player.getBoundingBox().move(s.angelAnchor.subtract(player.position())), player.level(), List.of());
        Vec3 position = s.angelAnchor.add(lift);
        if (position.distanceToSqr(player.position()) > .0004)
            player.connection.teleport(position.x, position.y, position.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        if (age >= MatterAnimationTiming.ticks(MatterAnimationTiming.ANGEL_PREPARE)) {
            startAngel(player, s, now);
            clearAngelPreparation(player, s);
            sync(player);
            return;
        }
        if (age >= 88 && age <= 112 && (age - 88) % 4 == 0) bolt(player, player.getEyePosition(), 14);
    }

    private static void clearAngelPreparation(ServerPlayer player, State s) {
        if (s.angelStart < 0) return;
        s.angelStart = -1;
        s.angelAnchor = null;
        player.setNoGravity(s.angelNoGravity);
        player.getPersistentData().remove(GRAVITY_OVERRIDE);
    }

    private static void startAngel(ServerPlayer player, State s, long now) {
        s.angelEnd = now + MatterAnimationTiming.ANGEL_FORM_TICKS;
        s.angelLightning = true;
        grantFlight(player, s, s.angelEnd);
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addOrUpdateTransientModifier(
                new AttributeModifier(ANGEL_SPEED, .5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        effect(player, ANGEL, player.position(), player.position(), 42, 8);
    }

    private static void tickAngel(ServerPlayer player, State s, long now) {
        if (now >= s.angelEnd) {
            StyleService.finishMatterAwakening(player);
            return;
        }
        if (!s.angelLightning || (s.angelEnd - now) % 20 != 0) return;
        for (var target : nearby(player, player.position(), 10, 8)) {
            bolt(player, target.position(), 9);
            hit(player, target, 8, List.of(), true, 6);
        }
        say(player, player.position(), CombatSounds.ANGEL_HUM, 1);
    }

    private static void toggleFlight(ServerPlayer player, State s, long now) {
        if (s.flight != null) endFlight(player, s);
        else if (now >= s.flightReady && !player.getAbilities().mayfly && !player.isFallFlying()) grantFlight(player, s, now + 200);
        sync(player);
    }

    private static void grantFlight(ServerPlayer player, State s, long until) {
        if (s.flight == null) {
            s.flight = new Flight(player.getAbilities().mayfly, player.getAbilities().flying, until);
            player.getPersistentData().putInt(FLIGHT_OVERRIDE, (s.flight.allowed ? 1 : 0) | (s.flight.wasFlying ? 2 : 0));
        } else s.flight = new Flight(s.flight.allowed, s.flight.wasFlying, until);
        player.getAbilities().mayfly = true;
        if (!player.isCreative()) player.getAbilities().flying = true;
        player.fallDistance = 0;
        player.onUpdateAbilities();
    }

    private static void endFlight(ServerPlayer player, State s) {
        if (s.flight == null) return;
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = s.flight.allowed;
            player.getAbilities().flying = s.flight.wasFlying;
            player.onUpdateAbilities();
        }
        player.fallDistance = 0;
        player.getPersistentData().remove(FLIGHT_OVERRIDE);
        s.flight = null;
        s.flightReady = player.level().getGameTime() + FLIGHT_COOLDOWN;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void incoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(OVERLOAD)) return;
        StyleState style = StyleService.current(player);
        if (!active(player, style)) return;
        State s = STATES.get(player.getUUID());
        if (s == null) return;
        if (s.action != null && s.action.id == 4 && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            event.setAmount(event.getAmount() * .65f);
        if (style.mode() != StyleMode.AWAKENED) return;
        if (s.recall != null) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().getEntity() != null && event.getSource().getEntity() != player
                && event.getAmount() > 0 && !event.isCanceled() && recall(player, s)) event.setCanceled(true);
        if (!event.isCanceled() && matter(player)) event.setAmount(event.getAmount() / 1.5f);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void projectileImpact(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit)
                || !(hit.getEntity() instanceof ServerPlayer player) || event.getProjectile().getOwner() == player) return;
        StyleState style = StyleService.current(player);
        if (!active(player, style) || style.mode() != StyleMode.AWAKENED) return;
        State state = STATES.get(player.getUUID());
        if (state == null) return;
        if (state.recall != null || recall(player, state)) event.setCanceled(true);
    }

    private static boolean recall(ServerPlayer player, State state) {
        Mark mark = state.mark;
        if (mark == null || MatterDomain.restricted(player) || state.angelEnd > 0) return false;
        state.mark = null;
        MatterNetwork.privateEffect(player, CLEAR_MARK, mark.position);
        Vec3 departure = player.position();
        if (mark.level != player.serverLevel() || !MatterRecall.withinRange(departure, mark.position)) {
            sync(player);
            return false;
        }
        BlockPos target = BlockPos.containing(mark.position);
        if (!mark.level.hasChunkAt(target)) {
            ChunkPos chunk = new ChunkPos(target);
            mark.level.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, chunk, 1, player.getId());
            mark.level.getChunk(chunk.x, chunk.z);
        }
        if (!MatterRecall.safe(player, mark.position)) {
            sync(player);
            return false;
        }
        endAction(player, state);
        long now = player.level().getGameTime();
        state.recall = new Recall(mark, now, departure, player.yBodyRot);
        say(player, player.position(), CombatSounds.WARP_OUT, 1);
        syncRecall(player, state.recall);
        player.connection.teleport(mark.position.x, mark.position.y, mark.position.z, 0, 0,
                Set.of(RelativeMovement.Y_ROT, RelativeMovement.X_ROT));
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        sync(player);
        return true;
    }

    private static void tickRecall(ServerPlayer player, State s, long now) {
        var recall = s.recall;
        long age = now - recall.start;
        if (recall.mark.level != player.serverLevel() || StyleService.current(player).mode() != StyleMode.AWAKENED || MatterDomain.restricted(player)
                || age >= MatterRecall.ARRIVAL) {
            s.recall = null;
            sync(player);
            return;
        }
        if (age == MatterRecall.DEPARTURE) say(player, recall.mark.position, CombatSounds.WARP_IN, 1);
        if (age > 0 && age % 2 == 0) syncRecall(player, recall);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }

    private static void syncRecall(ServerPlayer player, Recall recall) {
        MatterNetwork.recall(player, new MatterNetwork.RecallView(player.getUUID(), player.getId(), recall.start,
                recall.from, recall.mark.position, recall.yaw, player.getYRot(), player.getXRot()));
    }

    static void leave(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s == null) {
            player.getPersistentData().remove(FORM);
            return;
        }
        MatterDomain.abort(player);
        endFlight(player, s);
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(ANGEL_SPEED);
        endAction(player, s);
        s.departing.clear();
        s.mark = null;
        s.recall = null;
        s.angelEnd = 0;
        clearAngelPreparation(player, s);
        s.strike = null;
        s.selected = false;
        s.overloadAt = player.level().getGameTime() + 20;
        player.getPersistentData().remove(FORM);
        sync(player);
    }

    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var saved = player.getPersistentData();
        if (saved.contains(FLIGHT_OVERRIDE) && !player.isCreative() && !player.isSpectator()) {
            int flags = saved.getInt(FLIGHT_OVERRIDE);
            player.getAbilities().mayfly = (flags & 1) != 0;
            player.getAbilities().flying = (flags & 2) != 0;
            player.onUpdateAbilities();
        }
        saved.remove(FLIGHT_OVERRIDE);
        if (saved.contains(GRAVITY_OVERRIDE)) {
            player.setNoGravity(saved.getBoolean(GRAVITY_OVERRIDE));
            saved.remove(GRAVITY_OVERRIDE);
        }
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State s = STATES.remove(player.getUUID());
        if (s == null) return;
        boolean angel = s.angelEnd > 0 || s.angelStart >= 0;
        clearAngelPreparation(player, s);
        endAction(player, s);
        endFlight(player, s);
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(ANGEL_SPEED);
        if (angel) StyleService.finishMatterAwakening(player);
    }

    @SubscribeEvent
    static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s == null) return;
        s.grappleReleaseAt = -1;
        s.mark = null;
        s.recall = null;
        s.fires.clear();
        s.departing.clear();
        if (s.action != null) endAction(player, s);
        endFlight(player, s);
        s.strike = null;
        if (s.angelEnd > 0 || s.angelStart >= 0) StyleService.finishMatterAwakening(player);
    }

    @SubscribeEvent
    static void clonePlayer(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s != null) s.grappleReleaseAt = -1;
    }

    private static void endAction(ServerPlayer player, State s) {
        if (s.action == null) return;
        if (s.action.rebuild != null && s.action.level == player.serverLevel()
                && player.level().getGameTime() - s.action.start < MatterReconstruction.RECOVERY) {
            Vec3 center = s.action.rebuild.center();
            effect(player, MatterNetwork.Visual.REBUILD_CANCEL, center, center, 1, 0);
        }
        s.action = null;
        s.controls = 0;
        sync(player);
    }

    private static boolean basicHit(ServerPlayer player, LivingEntity target, float damage, List<ItemStack> weapons) {
        return CombatTargets.valid(player, target)
                && SantoryuSkills.hitWithWeapon(player, target, StyleDeathMessage.source(player.damageSources().playerAttack(player), "materia_basic"), damage, false, weapons);
    }

    private static boolean hit(ServerPlayer player, LivingEntity target, float damage, List<ItemStack> weapons, boolean pulse, int deathSkill) {
        if (!CombatTargets.valid(player, target)) return false;
        DamageSource source = pulse ? source(player, PULSE, player) : player.damageSources().playerAttack(player);
        return SantoryuSkills.hitWithWeapon(player, target, StyleDeathMessage.source(source, "materia_" + deathSkill), damage, true, weapons);
    }

    static boolean ambientPulse(DamageSource source, List<ItemStack> weapons) {
        return weapons.isEmpty() && source.is(PULSE);
    }

    private static DamageSource source(ServerPlayer player, ResourceKey<DamageType> key, ServerPlayer attacker) {
        return new DamageSource(player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), attacker);
    }

    private static List<LivingEntity> nearby(ServerPlayer player, Vec3 point, double radius, double height) {
        return Bodies.near(player, new AABB(point, point).inflate(radius, height, radius),
                target -> CombatTargets.valid(player, target)
                        && Bodies.feet(target).subtract(point).horizontalDistanceSqr() <= radius * radius);
    }

    private static List<LivingEntity> segment(ServerPlayer player, Vec3 from, Vec3 to, double radius) {
        var result = Bodies.near(player, new AABB(from, to).inflate(radius),
                target -> {
                    AABB box = Bodies.box(target).inflate(radius);
                    return CombatTargets.valid(player, target) && (box.contains(from) || box.clip(from, to).isPresent())
                            && visible(player, from, target);
                });
        result.sort(java.util.Comparator.comparingDouble(target -> target.distanceToSqr(from)));
        return result;
    }

    static LivingEntity firstTarget(ServerPlayer player, Vec3 start, Vec3 aim, double range, double margin) {
        return MatterTargeting.target(player, start, aim, range, margin);
    }

    private static boolean visible(ServerPlayer player, Vec3 start, LivingEntity target) {
        return clip(player, start, Bodies.box(target).getCenter()).getType() == HitResult.Type.MISS;
    }

    private static BlockHitResult clip(ServerPlayer player, Vec3 start, Vec3 end) {
        return player.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    private static Vec3 ground(ServerPlayer player, Vec3 point, double depth) {
        var floor = clip(player, point.add(0, .6, 0), point.add(0, -depth, 0));
        return floor.getType() == HitResult.Type.MISS ? point : floor.getLocation().add(0, .03, 0);
    }

    private static Vec3 bladeHand(ServerPlayer player, Vec3 aim, boolean left) {
        Vec3 side = horizontalSide(player, aim);
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        return player.position().add(0, player.getBbHeight() * .56, 0)
                .add(side.scale(left ? -.44 : .44)).add(forward.scale(.18));
    }

    private static Vec3 horizontalSide(ServerPlayer player, Vec3 aim) {
        Vec3 side = new Vec3(-aim.z, 0, aim.x).normalize();
        return side.lengthSqr() > .01 ? side : Vec3.directionFromRotation(0, player.getYRot() + 90);
    }

    private static Vec3 randomDirection(ServerPlayer player) {
        return Vec3.directionFromRotation(0, player.getRandom().nextFloat() * 360);
    }

    private static void push(LivingEntity target, Vec3 movement) {
        if (Bodies.unshaken(target)) return;
        target.setDeltaMovement(movement);
        target.hurtMarked = true;
    }

    private static void bolt(ServerPlayer player, Vec3 point, double height) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        State state = state(player);
        boolean nativeStrike = false;
        // During a barrage the thunder and the sky flash mark the accented beats.
        if (now >= state.thunderAt) {
            state.thunderAt = now + 9;
            var lightning = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
            if (lightning != null) {
                lightning.moveTo(point.x, point.y, point.z, 0, 0);
                lightning.setVisualOnly(true);
                // Silent: the client leaves the thunder of the game out and the bolt keeps the voice of the style.
                lightning.setSilent(true);
                nativeStrike = level.addFreshEntity(lightning);
            }
        }
        effect(player, LIGHTNING, point, point.add(0, Math.max(30, height * 2.4), 0), 12, nativeStrike ? 0 : .72f);
        if (point.distanceToSqr(player.position()) >= 2.25)
            MatterTerrain.ignite(player, BlockPos.containing(point.x, point.y + .04, point.z));
    }

    private static void say(ServerPlayer player, Vec3 at, java.util.function.Supplier<net.minecraft.sounds.SoundEvent> sound, float reach) {
        CombatSounds.play(player, at, sound, reach, 1);
    }

    private static void effect(ServerPlayer player, MatterNetwork.Visual visual, Vec3 start, Vec3 end, int duration, float size) {
        // Size zero is an accented bolt. The ones between two accents are only drawn.
        if (visual != LIGHTNING || size == 0) StyleVoices.matter(player, visual, start);
        MatterNetwork.effect(player, visual, start, end, duration, size);
    }

    private static final class State {
        long grappleReleaseAt = -1;
        int grappleSafeFall;
        final long[] ready = new long[7];
        final List<WhiteFire> fires = new ArrayList<>();
        final List<Action> departing = new ArrayList<>();
        Action action;
        Strike strike;
        Mark mark;
        Recall recall;
        Flight flight;
        boolean selected, angelLightning, angelNoGravity;
        Vec3 angelAnchor;
        long angelStart = -1;
        int controls, nextAngelHand, nextHookArm = 1;
        long controlsAt, selectReady, angelEnd, flightReady, attackReady, overloadAt, commonStart, commonEnd, thunderAt, previewAt;

        State(ServerPlayer player) {
            long[] saved = player.getPersistentData().getLongArray(READY);
            if (saved.length == ready.length) System.arraycopy(saved, 0, ready, 0, ready.length);
            ready[3] = 0;
            long[] common = player.getPersistentData().getLongArray(COMMON);
            if (common.length == 2) {
                commonStart = common[0];
                commonEnd = common[1];
            }
            overloadAt = player.level().getGameTime() + 20;
        }
    }

    private static final class Strike {
        final int combo;
        final long start;
        Vec3 aim;
        final List<ItemStack> weapons;
        final StrikeBlade[] blades = {new StrikeBlade(), new StrikeBlade()};
        final Set<UUID> hits = new HashSet<>();
        int caught;

        Strike(int combo, long start, Vec3 aim, List<ItemStack> blades) {
            this.combo = combo;
            this.start = start;
            this.aim = aim;
            this.weapons = blades;
        }

        MatterNetwork.StrikeView view() {
            return new MatterNetwork.StrikeView(combo, start,
                    (combo & 1) == 0 ? 0 : blades[0].arrival,
                    (combo & 2) == 0 ? 0 : blades[1].arrival, caught);
        }
    }

    private static final class StrikeBlade {
        Vec3 launch, position, impact;
        int impactAge;
        int arrival = MatterAnimationTiming.HIT_RELEASE_TICK + MatterAnimationTiming.HIT_FLIGHT_TICKS;
    }

    private static final class Action {
        final int id;
        final long start;
        final ServerLevel level;
        final StyleMode mode;
        final boolean matter;
        final Vec3 origin, aim;
        final List<ItemStack> weapons;
        final float rightDamage, leftDamage;
        final Set<UUID> bladeHits = new HashSet<>(), follow = new HashSet<>(), thrown = new HashSet<>();
        final List<Wave> waves = new ArrayList<>();
        final List<Line> lines = new ArrayList<>();
        Vec3 right, left, anchor;
        UUID target, lockedTarget;
        final Hook[] hooks;
        Wave wave;
        MatterTerrain.Rebuild rebuild;
        int contactAge;
        long motionTick, pullJumpAt = -1, lastReelPress = -1, lastGrounded = -1;
        MatterGrapple.Slingshot slingshot;
        Vec3 lastTetherPosition, tetherMotion = Vec3.ZERO;
        boolean contact;

        Action(int id, long start, ServerLevel level, StyleMode mode, boolean matter,
               Vec3 origin, Vec3 aim, List<ItemStack> weapons, float rightDamage, float leftDamage) {
            this.id = id;
            this.start = start;
            this.level = level;
            this.mode = mode;
            this.matter = matter;
            this.origin = origin;
            this.aim = aim;
            this.weapons = weapons;
            this.rightDamage = rightDamage;
            this.leftDamage = leftDamage;
            this.hooks = id == 4 ? new Hook[2] : null;
        }

        Hook hook(int arm) { return hooks == null ? null : hooks[arm]; }

        void blade(int arm, Vec3 position) {
            if (arm == 0) right = position;
            else left = position;
        }

        boolean tethered() {
            return hooks != null && Arrays.stream(hooks).anyMatch(hook -> hook != null && hook.length > 0);
        }

        float total() { return rightDamage + leftDamage; }
    }

    private static final class Hook {
        final long start;
        final BlockPos block;
        final Vec3 anchor, aim, launch;
        final int flightTicks;
        double length;
        boolean pinned, reeling, hopUsed;

        Hook(long start, BlockHitResult hit, Vec3 aim, Vec3 launch) {
            this.start = start;
            this.block = hit.getBlockPos();
            this.anchor = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.045));
            this.aim = aim;
            this.launch = launch;
            this.flightTicks = Math.max(2, (int)Math.ceil(launch.distanceTo(anchor) / MatterGrapple.LAUNCH_SPEED));
        }

        MatterNetwork.HookView view() { return new MatterNetwork.HookView(start, aim, length, reeling); }
    }

    private static final class Wave {
        final Vec3 aim;
        final float width, damage;
        final List<ItemStack> weapons;
        final int depth;
        final Set<UUID> hit = new HashSet<>();
        Vec3 position;
        double remaining;
        int cutLayers;

        Wave(Vec3 position, Vec3 aim, double remaining, float width, float damage, List<ItemStack> weapons, int depth) {
            this.position = position;
            this.aim = aim;
            this.remaining = remaining;
            this.width = width;
            this.damage = damage;
            this.weapons = weapons;
            this.depth = depth;
        }
    }

    private static final class Line {
        final Vec3 origin, direction;
        final Set<UUID> hits = new HashSet<>();
        int steps;

        Line(Vec3 origin, Vec3 direction) {
            this.origin = origin;
            this.direction = direction;
        }
    }

    private record Flight(boolean allowed, boolean wasFlying, long until) {}
    private record Mark(ServerLevel level, Vec3 position) {}
    private record Recall(Mark mark, long start, Vec3 from, float yaw) {}
    private record WhiteFire(UUID target, long start) {}
}
