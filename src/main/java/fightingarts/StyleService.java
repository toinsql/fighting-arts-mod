package fightingarts;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.*;

/** Authoritative style selection, mode and combat timing. */
public final class StyleService {
    public static final int DRAW_TICKS = 65;
    public static final int ENTRY_TICKS = DRAW_TICKS + 30;
    public static final String AWAKENING = "AWAKENING";
    public static final int AWAKEN_ANIMATION_TICKS = 90; // Authored enter_mode_full: 4.5 s.
    public static final int AWAKEN_ENTRY_TICKS = AWAKEN_ANIMATION_TICKS + 40;
    public static final int AWAKENED_TICKS = 5 * 60 * 20;
    public static final int AWAKEN_IMPACT_TICKS = 60;
    public static final double AWAKEN_RADIUS = 20;
    public static final double AWAKEN_VIEW_RADIUS = 30;
    public static float awakeningDamage(double distance) {
        return (float)(16 - 14 * Math.clamp(distance / AWAKEN_RADIUS, 0, 1));
    }
    public static double upgradeAnimationSeconds(double elapsedTicks) {
        return elapsedTicks * 53 / (20.0 * DRAW_TICKS);
    }
    public static final int SIMPLE_ENTRY_TICKS = 20;
    public static final String SIMPLE_DRAWING = "SIMPLE_DRAWING";
    public static final int SHEATH_TICKS = 50;
    // exit_mode_simple lasts 1.41667 seconds at 20 ticks per second.
    public static final int SIMPLE_SHEATH_TICKS = 29;
    public static final int COMBO1_WINDOW_TICKS = 40;
    public static final int COMBO_WINDOW_TICKS = 30;
    public static final int COMBO12_LOCK_TICKS = 10;
    public static final int COMBO3_LOCK_TICKS = 20;
    public static final int SHEATH_SLOW_TICKS = 50;
    private static final int FALLING_LANDING_GRACE_TICKS = 2;
    private static final double FALLING_MIN_DROP = 3.0;
    private static final double FALLING_HEIGHT_EPSILON = 1e-6;
    private static final float FALLING_LOOK_DOWN_PITCH = 5;
    private static final double FALLING_DASH_SPEED = 0.32;
    private static final double FALLING_DASH_EXTRA_DISTANCE = 3.0;
    private static final double FALLING_DASH_HIT_MARGIN = 0.35;
    private static final float FALLING_DASH_DAMAGE_RATIO = 0.25f;
    private static final double FALLING_DASH_MIN_TRAIL_SPEED = 0.10;
    private static final double FALLING_DASH_DRAG = 0.91;
    private static final Map<UUID, MutableState> STATES = new HashMap<>();
    private static final String SAVED_MODE = "fightingarts_active_mode";
    private static final String SAVED_STYLE = "fightingarts_active_style";
    private static final String SAVED_AWAKENING_TIME = "fightingarts_awakened_ticks";
    private static final Map<UUID, List<ItemStack>> OFF_SWORDS = new HashMap<>();
    public static final ResourceLocation SHEATH_SLOW = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "sheathing_slow");
    private StyleService() {}

    public static StyleState current(ServerPlayer player) {
        MutableState state = STATES.get(player.getUUID());
        return state == null ? null : snapshot(player.getUUID(), state);
    }

    static boolean inAttackMode(ServerPlayer player) { return STATES.containsKey(player.getUUID()); }

    static boolean enxada(ServerPlayer player) {
        var state = STATES.get(player.getUUID());
        return state != null && state.style == StyleId.ENXADA;
    }

    static boolean canRaiseGuard(ServerPlayer player) {
        MutableState state = STATES.get(player.getUUID());
        return state != null && canAct(player, state.style) && (state.style == StyleId.MATERIA
                        ? MatterSkills.canGuard(player) : !locked(state, player.level().getGameTime()) && !MatterSkills.busy(player))
                && !SantoryuSkills.busy(player) && !EnxadaSkills.busy(player) && !KungFuSkills.busy(player) && !HighwoodSkills.busy(player) && !SaqueSkills.busy(player) && !TeatroSkills.busy(player) && !FlowerySkills.busy(player) && !DiableSkills.busy(player) && !NunchakuSkills.busy(player) && !BoxeSkills.busy(player) && !PistolasSkills.busy(player) && !BastaoSkills.busy(player) && !YoyoSkills.busy(player) && !EsgrimaSkills.busy(player);
    }

    static boolean canAct(ServerPlayer player, StyleId style) {
        return !CombatDash.moving(player) && canActIgnoringDash(player, style);
    }

    static boolean canActIgnoringDash(ServerPlayer player, StyleId style) {
        MutableState state = STATES.get(player.getUUID());
        return state != null && state.style == style && state.phase.equals("ACTIVE")
                && player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && player.getOffhandItem().isEmpty() && validKit(player, style)
                && !CombatRestrictions.blocksCombatActions(player);
    }

    /**
     * The second half of a great fight is fought awake. It costs nothing, skips the long entry and asks again until the hands are free.
     * @return whether the player is awake now
     */
    static boolean empower(ServerPlayer player) {
        MutableState state = STATES.get(player.getUUID());
        if (state != null && state.mode == StyleMode.AWAKENED && state.phase.equals("ACTIVE")) return true;
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || CombatDash.moving(player)
                || state != null && !state.phase.equals("ACTIVE") && !state.phase.equals("OFF")) return false;
        boolean off = state == null || state.phase.equals("OFF");
        StyleId style = off ? equippedStyle(player) : state.style;
        if (!validKit(player, style) || !freeOffhand(player) || SantoryuSkills.busy(player) || MatterSkills.busy(player)
                || EnxadaSkills.busy(player) || KungFuSkills.busy(player) || HighwoodSkills.busy(player) || SaqueSkills.busy(player)
                || TeatroSkills.busy(player) || FlowerySkills.busy(player) || DiableSkills.busy(player) || EsgrimaSkills.busy(player)) return false;
        long now = player.level().getGameTime();
        if (style == StyleId.MATERIA && off) MatterSkills.enterCommon(player);
        state = createState(style, StyleMode.AWAKENED, "ACTIVE", now, player, false);
        state.lastY = state.fallTopY = player.getY();
        state.awakeningEndsAt = now + awakeningDuration(player, state);
        STATES.put(player.getUUID(), state);
        player.stopUsingItem();
        SantoryuSkills.fillEnergy(player);
        sync(player, state);
        return true;
    }

    /** What was lent for a fight goes back after it. */
    static void calm(ServerPlayer player) {
        MutableState state = STATES.get(player.getUUID());
        if (state != null && state.mode == StyleMode.AWAKENED && state.phase.equals("ACTIVE")) expireAwakening(player, state);
    }

    static boolean specialMovement(ServerPlayer player) {
        MutableState state = STATES.get(player.getUUID());
        return state != null && (state.dashSweep != null || state.fallingHitStart == player.level().getGameTime());
    }

    public static void toggle(ServerPlayer player, StyleMode mode) {
        if (CombatDash.moving(player)) return;
        if (mode == StyleMode.NONE || player.isPassenger() || CombatRestrictions.blocksCombatActions(player)
                || SantoryuSkills.busy(player) || MatterSkills.blocksToggle(player)) return;
        boolean simple = mode == StyleMode.SIMPLE;
        MutableState state = STATES.get(player.getUUID());
        StyleId learning = state == null || state.phase.equals("OFF") ? equippedStyle(player) : state.style;
        if (validKit(player, learning) && !Mastery.mayEnter(player, learning, mode)) return;
        long now = player.serverLevel().getGameTime();
        if (state != null && state.style == StyleId.ENXADA) EnxadaSkills.releaseChannels(player);
        if (EnxadaSkills.busy(player) || KungFuSkills.busy(player) || HighwoodSkills.busy(player) || SaqueSkills.busy(player) || TeatroSkills.busy(player) || FlowerySkills.busy(player) || DiableSkills.busy(player) || NunchakuSkills.busy(player) || BoxeSkills.busy(player) || PistolasSkills.busy(player) || BastaoSkills.busy(player) || YoyoSkills.busy(player) || EsgrimaSkills.busy(player) || EsgrimaSkills.walksOnly(player)) return;
        if (mode == StyleMode.AWAKENED && state != null && state.style == StyleId.FLOWERY && state.mode == StyleMode.AWAKENED) {
            FlowerySkills.plunge(player);
            return;
        }
        if (mode == StyleMode.AWAKENED) {
            if (state == null || state.mode != StyleMode.COMMON || !state.phase.equals("ACTIVE")
                    || !player.isAlive() || player.isSpectator() || !player.onGround() || player.isPassenger()
                    || !player.getOffhandItem().isEmpty() || !validKit(player, state.style)
                    || locked(state, now) || state.style == StyleId.MATERIA && MatterSkills.busy(player)
                    || !SantoryuSkills.consumeAwakening(player)) return;
            int energyBeforeAwakening = SantoryuSkills.energy(player);
            if (state.style == StyleId.MATERIA) MatterSkills.beginAwakening(player);
            if (state.style == StyleId.HIGHWOOD) HighwoodSkills.cancel(player);
            state = createState(state.style, mode, AWAKENING, now, player, false);
            state.energyBeforeAwakening = energyBeforeAwakening;
            STATES.put(player.getUUID(), state);
            player.stopUsingItem();
            sync(player, state);
            if (state.style == StyleId.MATERIA) {
                boolean matter = MatterSkills.matter(player);
                MatterNetwork.effect(player, matter ? MatterNetwork.Visual.MATTER_CEREMONY : MatterNetwork.Visual.CUT_CEREMONY,
                        state.anchor, Vec3.directionFromRotation(0, player.getYRot()), matter ? 330 : 173, 15);
            }
            if (state.style == StyleId.ENXADA) {
                Vec3 direction = Vec3.directionFromRotation(0, player.getYRot());
                EnxadaNetwork.effect(player, new EnxadaNetwork.Effect(EnxadaNetwork.Visual.AWAKENING,
                        player.getId(), player.getId(), now, (int)Math.ceil(EnxadaAwakening.EFFECT_END * 20),
                        state.anchor, direction, 0));
            }
            return;
        }
        if (state == null || state.phase.equals("OFF")) {
            if (!player.isAlive() || player.isSpectator()) return;
            StyleId style = equippedStyle(player);
            if (!validKit(player, style)) return;
            if (!player.getOffhandItem().isEmpty()) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.fightingarts.free_offhand"), true);
                return;
            }
            if (simple && !player.getMainHandItem().isEmpty()) return;
            state = createState(style, mode, simple ? SIMPLE_DRAWING : "DRAWING", now, player,
                    !simple && !player.onGround() && !player.getAbilities().flying
                            && player.level().noCollision(player, player.getBoundingBox().move(0, -.05, 0)));
            STATES.put(player.getUUID(), state);
            player.stopUsingItem();
        } else if (state.mode == StyleMode.SIMPLE && mode == StyleMode.COMMON && state.phase.equals("ACTIVE")
                && player.getOffhandItem().isEmpty() && validKit(player, state.style)) {
            if (state.style == StyleId.HIGHWOOD) HighwoodSkills.cancel(player);
            state = createState(state.style, mode, "UPGRADING", now, player, false);
            STATES.put(player.getUUID(), state);
        } else if ((state.mode == mode || state.mode == StyleMode.AWAKENED) && (state.phase.equals("ACTIVE") || state.phase.equals(SIMPLE_DRAWING))) {
            if (state.style == StyleId.ENXADA && state.mode == StyleMode.AWAKENED) EnxadaSkills.clearSouls(player);
            if (state.style == StyleId.MATERIA) MatterSkills.leave(player);
            HighwoodSkills.leave(player);
            if (state.style == StyleId.KUNGFU) KungFuSkills.leave(player);
            if (state.style == StyleId.ESGRIMA) EsgrimaSkills.leave(player);
            if (state.style == StyleId.NUNCHAKU) NunchakuSkills.leave(player);
            if (state.style == StyleId.BOXE) BoxeSkills.leave(player);
            if (state.style == StyleId.PISTOLAS) PistolasSkills.leave(player);
            if (state.style == StyleId.BASTAO) BastaoSkills.leave(player);
            if (state.style == StyleId.YOYO) YoyoSkills.leave(player);
            if (state.style == StyleId.DIABLE) DiableSkills.leave(player);
            if (state.style == StyleId.FLOWERY) FlowerySkills.leave(player);
            if (state.style == StyleId.TEATRO) TeatroSkills.leave(player);
            if (state.style == StyleId.SAQUE) SaqueSkills.leave(player);
            state.phase = "SHEATHING";
            state.fallingAttackStart = -1;
            state.fallingHitStart = -1;
            state.fallingHitTarget = null;
            state.dashSweep = null;
            state.phaseStart = now;
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.addTransientModifier(new AttributeModifier(SHEATH_SLOW, -0.30, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else return;
        sync(player, state);
    }

    static long basicReadyAt(ServerPlayer player, StyleId id, long now) {
        MutableState state = STATES.get(player.getUUID());
        if (state == null || state.style != id) return Long.MAX_VALUE;
        if (id == StyleId.MATERIA) return MatterSkills.basicReadyAt(player, now);
        if (id == StyleId.ENXADA && EnxadaSkills.fogAttackOnly(player)
                || id == StyleId.SANTORYU && (SantoryuSkills.busy(player) || SantoryuSkills.visionActive(player)))
            return Long.MAX_VALUE;
        if (state.combo == 0) return now;
        if(id==StyleId.KUNGFU) return state.comboStart+KungFu.RECOVERY;
        if (id == StyleId.ESGRIMA) return state.comboStart + Esgrima.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.NUNCHAKU) return state.comboStart + Nunchaku.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.BOXE) return state.comboStart + Boxe.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.PISTOLAS) return state.comboStart + Pistolas.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.BASTAO) return state.comboStart + Bastao.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.YOYO) return state.comboStart + Yoyo.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.DIABLE) return state.comboStart + Diable.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.FLOWERY) return state.comboStart + Flowery.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.TEATRO) return state.comboStart + Teatro.RECOVERY[Math.min(3, state.combo)];
        if (id == StyleId.SAQUE) return state.comboStart + Saque.RECOVERY[Math.min(3, state.combo)];
        return state.comboStart + (state.combo == 3 ? COMBO3_LOCK_TICKS : COMBO12_LOCK_TICKS);
    }

    static void requestBufferedBasic(ServerPlayer player, int targetId) {
        if (!canAct(player, StyleId.SANTORYU) || StyleDefense.guarding(player) || StyleDefense.disarmed(player)) return;
        Entity target = targetId < 0 ? null : player.serverLevel().getEntityOrPart(targetId);
        if (targetId >= 0 && !CombatTargets.direct(player, target)) return;
        CombatBuffer.offer(player, StyleId.SANTORYU, target, basicReadyAt(player, StyleId.SANTORYU, player.level().getGameTime()));
    }

    public static void attack(ServerPlayer player, boolean fallingOnly) {
        attack(player, null, fallingOnly);
    }

    static void matterCombo(ServerPlayer player, int combo, long now) {
        MutableState state = STATES.get(player.getUUID());
        if (state == null || state.style != StyleId.MATERIA || !state.phase.equals("ACTIVE")) return;
        state.combo = combo;
        state.comboStart = now;
        sync(player, state);
    }

    private static void attack(ServerPlayer player, Entity target, boolean fallingOnly) {
        MutableState s = STATES.get(player.getUUID());
        if (s == null || !canAct(player, s.style) || StyleDefense.guarding(player)
                || StyleDefense.disarmed(player)) return;
        FloweryFountain.punch(player);
        long now = player.serverLevel().getGameTime();
        if (s.style == StyleId.HIGHWOOD) return;
        if (s.style == StyleId.KUNGFU && !KungFuSkills.canBasic(player)) return;
        if (s.style == StyleId.ESGRIMA && (!EsgrimaSkills.canBasic(player) || SlowField.slowed(player) && now - s.comboStart < 40)) return;
        if (s.style == StyleId.NUNCHAKU && !NunchakuSkills.canBasic(player)) return;
        if (s.style == StyleId.BOXE && !BoxeSkills.canBasic(player)) return;
        if (s.style == StyleId.PISTOLAS && !PistolasSkills.canBasic(player)) return;
        if (s.style == StyleId.BASTAO && !BastaoSkills.canBasic(player)) return;
        if (s.style == StyleId.YOYO && !YoyoSkills.canBasic(player)) return;
        if (s.style == StyleId.DIABLE && !DiableSkills.canBasic(player)) return;
        if (s.style == StyleId.FLOWERY && !FlowerySkills.canBasic(player)) return;
        if (s.style == StyleId.TEATRO && !TeatroSkills.canBasic(player)) return;
        if (s.style == StyleId.SAQUE && !SaqueSkills.canBasic(player)) return;
        if (!fallingOnly && s.style != StyleId.MATERIA && locked(s, now)) {
            CombatBuffer.offer(player, s.style, target, basicReadyAt(player, s.style, now));
            return;
        }
        if (s.style == StyleId.KUNGFU) {
            if (!fallingOnly) {
                s.combo = s.combo == 1 && now - s.comboStart <= COMBO_WINDOW_TICKS ? 2 : 1;
                s.comboStart = now;
                KungFuSkills.basic(player, snapshot(player.getUUID(),s));
                sync(player,s);
            }
            return;
        }
        if (s.style == StyleId.ESGRIMA) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                EsgrimaSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.SAQUE) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                SaqueSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.TEATRO) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                TeatroSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.FLOWERY) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                FlowerySkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.DIABLE) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                DiableSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.NUNCHAKU) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                NunchakuSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.BOXE) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                BoxeSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.PISTOLAS) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                PistolasSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.BASTAO) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                BastaoSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.YOYO) {
            if (!fallingOnly) {
                s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
                s.comboStart = now;
                YoyoSkills.basic(player, snapshot(player.getUUID(), s));
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.ENXADA) {
            if (!fallingOnly && !EnxadaSkills.fogAttackOnly(player) && !locked(s, now)) {
                CombatBuffer.clear(player);
                s.combo = s.combo == 1 && now - s.comboStart <= EnxadaSkills.COMBO_WINDOW ? 2 : 1;
                s.comboStart = now;
                EnxadaSkills.normalAttack(player, s.combo);
                sync(player, s);
            }
            return;
        }
        if (s.style == StyleId.MATERIA) {
            if (!fallingOnly) MatterSkills.attack(player);
            return;
        }
        boolean leapHit = SantoryuSkills.leapStrike(player, target);
        if (locked(s, now) || SantoryuSkills.visionActive(player) || (SantoryuSkills.busy(player) && !leapHit)) return;
        CombatBuffer.clear(player);
        if (leapHit) {
            SantoryuSkills.interruptLeap(player);
            s.leapHitTarget = target;
            s.leapHitTick = now;
        }
        if (!leapHit && canUseFallingAttack(player, s, now)) {
            s.fallingAttackStart = -1;
            s.fallingLandingExpiry = -1;
            s.fallingAttackUsed = true;
            s.fallingHitStart = now;
            s.fallingHitTarget = target;
            sync(player, s);
            return;
        }

        if (fallingOnly) return;
        s.fallingHitStart = -1;
        s.fallingHitTarget = null;

        int comboWindow = s.combo == 1 ? COMBO1_WINDOW_TICKS : COMBO_WINDOW_TICKS;
        s.combo = (s.combo == 1 || s.combo == 2) && now - s.comboStart < comboWindow ? s.combo % 3 + 1 : 1;
        s.comboStart = now;
        if (target instanceof net.minecraft.world.entity.LivingEntity living) BasicArea.ready(player, living);
        SantoryuSkills.normalSweep(player, s.combo, target);
        if (target == null) swingSound(player);
        sync(player, s);
    }

    /** The weapon of a style passes through the air. */
    public static void swingSound(ServerPlayer player) {
        var s = STATES.get(player.getUUID());
        if (s == null) return;
        player.level().playSound(null, player.blockPosition(), CombatSounds.swing(s.style), net.minecraft.sounds.SoundSource.PLAYERS,
                1, s.combo == 3 ? .88f : .96f + .05f * s.combo);
    }

    static void rushSwing(ServerPlayer player,int combo){
        var state=STATES.get(player.getUUID());
        if(state==null)return;
        state.combo=combo;state.comboStart=player.level().getGameTime();
        sync(player,state);
    }

    private static boolean canUseFallingAttack(ServerPlayer player, MutableState state, long now) {
        if (SantoryuSkills.suppressFalling(player) || state.fallingAttackStart < 0) return false;
        if (player.onGround()) {
            return state.fallingLandingExpiry >= 0 ? now < state.fallingLandingExpiry
                    : state.fallTopY - player.getY() >= FALLING_MIN_DROP - FALLING_HEIGHT_EPSILON;
        }
        return state.fallingLandingExpiry < 0 && hasFallingAttackHeight(player, state.fallTopY);
    }

    public static List<ItemStack> attackWeapons(ServerPlayer player, Entity target) {
        MutableState state = STATES.get(player.getUUID());
        if (state == null || state.style != StyleId.SANTORYU || !state.phase.equals("ACTIVE")) return List.of();
        long now = player.serverLevel().getGameTime();
        if (isFallingStrike(state, target, now) || state.leapHitTarget == target && target != null && state.leapHitTick == now) {
            return state.swords.subList(0, state.mode == StyleMode.SIMPLE ? 2 : 3);
        }
        if (state.combo != 0 && state.comboStart == now) {
            return switch (state.combo) {
                case 1 -> state.swords.subList(0, 1);
                case 2 -> state.swords.subList(1, 2);
                default -> state.swords.subList(0, 2);
            };
        }
        return List.of();
    }

    public static double styleAttackDamage(ServerPlayer player, Entity target, double vanillaDamage) {
        MutableState state = STATES.get(player.getUUID());
        if (state != null && state.phase.equals("ACTIVE") && state.style == StyleId.ENXADA)
            return EnxadaSkills.weaponDamage(player);
        List<ItemStack> weapons = attackWeapons(player, target);
        if (weapons.isEmpty()) return vanillaDamage;

        AttributeInstance original = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (original == null) return vanillaDamage;
        AttributeInstance damage = new AttributeInstance(Attributes.ATTACK_DAMAGE, ignored -> {});
        damage.replaceFrom(original);
        player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ATTACK_DAMAGE)) damage.removeModifier(modifier.id());
        });

        for (int i = 0; i < weapons.size(); i++) addSwordDamage(damage, weapons.get(i), i);
        // Each sword's displayed damage includes the vanilla player's one damage point.
        damage.setBaseValue(damage.getBaseValue() + weapons.size() - 1);
        return damage.getValue();
    }

    private static void addSwordDamage(AttributeInstance damage, ItemStack sword, int weaponIndex) {
        sword.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (!attribute.equals(Attributes.ATTACK_DAMAGE)) return;
            ResourceLocation id = modifier.id();
            if (weaponIndex > 0) {
                id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID,
                        "style_weapon/" + weaponIndex + "/" + id.getNamespace() + "/" + id.getPath());
                modifier = new AttributeModifier(id, modifier.amount(), modifier.operation());
            }
            damage.removeModifier(id);
            damage.addTransientModifier(modifier);
        });
    }

    /** Called when the primary target accepts damage from the vanilla attack. */
    public static boolean confirmHit(ServerPlayer player, Entity target) {
        MutableState state = STATES.get(player.getUUID());
        long now = player.serverLevel().getGameTime();
        if (state != null && state.leapHitTarget == target && state.leapHitTick == now) {
            SantoryuSkills.stopNormalSweep(player);
            state.leapHitTarget = null;
            state.fallingAttackStart = -1;
            state.fallingLandingExpiry = -1;
            state.fallingAttackUsed = true;
            state.fallingHitStart = now;
            state.fallingHitTarget = target;
            state.combo = 0;
            sync(player, state);
        }
        if (!isFallingStrike(state, target, now)) return false;

        state.fallingHitTarget = null;
        return true;
    }

    private static boolean isFallingStrike(MutableState state, Entity target, long now) {
        return state != null && state.fallingHitStart == now && state.fallingHitTarget == target;
    }

    public static void finishFallingDash(ServerPlayer player, Entity primaryTarget, float hitDamage) {
        MutableState state = STATES.get(player.getUUID());
        if (state == null || !state.phase.equals("ACTIVE")) return;

        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 extra = forward.scale(FALLING_DASH_EXTRA_DISTANCE);
        var box = player.getBoundingBox();
        var level = player.serverLevel();
        Vec3 collisionLimited = Entity.collideBoundingBox(player, extra, box, level,
                level.getEntityCollisions(player, box.expandTowards(extra)));
        // Keep the dash on its heading when one axis runs into an obstacle.
        double fractionX = Math.abs(extra.x) > 1e-6 ? collisionLimited.x / extra.x : 1;
        double fractionZ = Math.abs(extra.z) > 1e-6 ? collisionLimited.z / extra.z : 1;
        Vec3 allowed = extra.scale(Math.clamp(Math.min(fractionX, fractionZ), 0, 1));
        if (allowed.horizontalDistanceSqr() < 1e-8 || !level.noCollision(player, box.move(allowed))) return;

        player.connection.teleport(player.getX() + allowed.x, player.getY(), player.getZ() + allowed.z,
                player.getYRot(), player.getXRot(), Set.of(RelativeMovement.Y, RelativeMovement.Y_ROT, RelativeMovement.X_ROT));

        DashSweep dash = new DashSweep(level, forward, player.position(), hitDamage * FALLING_DASH_DAMAGE_RATIO,
                FALLING_DASH_SPEED);
        // The primary target took the full sword hit and is excluded from every dash segment.
        dash.hit.add(Bodies.living(primaryTarget) == null ? primaryTarget : Bodies.living(primaryTarget));
        state.dashSweep = dash;
        applyDashImpulse(player, dash);
        damageDashPath(player, state, dash, box, allowed);
    }

    private static void applyDashImpulse(ServerPlayer player, DashSweep dash) {
        Vec3 impulse = dash.forward.scale(dash.speed);
        player.setDeltaMovement(impulse.x, player.getDeltaMovement().y, impulse.z);
        StyleNetwork.sendDashImpulse(player, impulse.x, impulse.z);
    }

    private static void updateDashSweep(ServerPlayer player, MutableState state) {
        DashSweep dash = state.dashSweep;
        if (dash == null) return;
        if (dash.level != player.serverLevel() || dash.speed < FALLING_DASH_MIN_TRAIL_SPEED) {
            state.dashSweep = null;
            return;
        }

        Vec3 movement = player.position().subtract(dash.lastPosition);
        double advance = movement.dot(dash.forward);
        if (movement.horizontalDistanceSqr() < 0.0001 && dash.stationaryTicks++ < 2) {
            // Allow a short gap for movement packets or contact with the ground.
            dash.lastPosition = player.position();
            applyDashImpulse(player, dash);
            return;
        }
        if (advance <= 0.01 || movement.horizontalDistanceSqr() > 4 || Math.abs(movement.y) > 8
                || advance * advance < movement.horizontalDistanceSqr() * 0.5) {
            state.dashSweep = null;
            return;
        }

        AABB start = player.getBoundingBox().move(movement.scale(-1));
        // Cover only the forward impulse when the player also adds their own movement.
        Vec3 traveled = movement.scale(Math.min(1, dash.speed / advance));
        damageDashPath(player, state, dash, start, traveled);
        dash.lastPosition = player.position();
        dash.stationaryTicks = 0;

        // Give the impulse its own decay so ground friction cannot cut it short.
        dash.speed *= FALLING_DASH_DRAG;
        if (dash.speed >= FALLING_DASH_MIN_TRAIL_SPEED) applyDashImpulse(player, dash);
    }

    private static void damageDashPath(ServerPlayer player, MutableState state, DashSweep dash, AABB box, Vec3 movement) {
        if (dash.damage <= 0) return;
        var sweepBox = box.inflate(FALLING_DASH_HIT_MARGIN, 0.25, FALLING_DASH_HIT_MARGIN);
        Vec3 start = sweepBox.getCenter();
        Vec3 end = start.add(movement);

        var source = player.damageSources().playerAttack(player);
        for (var mob : Bodies.near(player, sweepBox.expandTowards(movement),
                target -> target instanceof Mob && !dash.hit.contains(target) && target.isAlive() && target.isAttackable())) {
            // Expand each target by the dash hitbox so the ray tests the swept volume, even diagonally.
            var targetBox = Bodies.box(mob).inflate(
                    sweepBox.getXsize() / 2, sweepBox.getYsize() / 2, sweepBox.getZsize() / 2);
            if (!targetBox.contains(start) && !targetBox.contains(end) && targetBox.clip(start, end).isEmpty()) continue;

            Vec3 center = Bodies.box(mob).getCenter();
            double alongDash = Math.clamp(center.subtract(start).dot(movement) / movement.lengthSqr(), 0, 1);
            Vec3 nearest = start.add(movement.scale(alongDash));
            if (dash.level.clip(new ClipContext(nearest, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                    .getType() == HitResult.Type.MISS) {
                dash.hit.add(mob);
                StyleWeaponEffects.hurt(player, mob, source, dash.damage, List.of());
            }
        }
    }

    private static void updateFallingAttack(ServerPlayer player, MutableState state, long now) {
        long previousStart = state.fallingAttackStart;
        // Server players receive position updates, so sample descent from their tick-to-tick displacement.
        double verticalMovement = player.getY() - state.lastY;
        state.lastY = player.getY();
        state.fallingHitTarget = null;
        if (SantoryuSkills.suppressFalling(player) || player.getAbilities().flying || player.isFallFlying() || player.isInWater()
                || player.isInLava() || player.isPassenger() || player.onClimbable()) {
            state.fallTopY = player.getY();
            state.fallingAttackStart = -1;
            state.fallingLandingExpiry = -1;
            state.fallingAttackUsed = false;
        } else if (player.onGround()) {
            state.fallingAttackUsed = false;
            if (state.fallingAttackStart >= 0 && state.fallingLandingExpiry < 0) {
                if (state.fallTopY - player.getY() >= FALLING_MIN_DROP - FALLING_HEIGHT_EPSILON) {
                    state.fallingLandingExpiry = now + FALLING_LANDING_GRACE_TICKS;
                } else {
                    state.fallingAttackStart = -1;
                }
            }
            state.fallTopY = player.getY();
            if (state.fallingLandingExpiry >= 0 && now >= state.fallingLandingExpiry) {
                state.fallingAttackStart = -1;
                state.fallingLandingExpiry = -1;
            }
        } else {
            boolean leftGroundAgain = state.fallingLandingExpiry >= 0;
            state.fallingLandingExpiry = -1;
            state.fallTopY = Math.max(state.fallTopY, player.getY());
            boolean enoughDrop = !state.fallingAttackUsed && hasFallingAttackHeight(player, state.fallTopY);
            if (leftGroundAgain || verticalMovement > 0 || !enoughDrop) {
                state.fallingAttackStart = -1;
            }
            if (enoughDrop && state.fallingAttackStart < 0
                    && verticalMovement < 0 && player.getXRot() >= FALLING_LOOK_DOWN_PITCH) {
                state.fallingAttackStart = now;
                state.fallingHitStart = -1;
                state.combo = 0;
            }
        }
        if (state.fallingAttackStart != previousStart) sync(player, state);
    }

    private static boolean hasFallingAttackHeight(ServerPlayer player, double fallTopY) {
        // Measure the remaining drop under the player's footprint, including slab and stair collision shapes.
        double required = FALLING_MIN_DROP - (fallTopY - player.getY());
        if (required <= FALLING_HEIGHT_EPSILON) return true;
        Vec3 downward = new Vec3(0, -required, 0);
        Vec3 allowed = Entity.collideBoundingBox(player, downward, player.getBoundingBox(), player.level(), List.of());
        return allowed.y <= -required + FALLING_HEIGHT_EPSILON;
    }

    private static boolean locked(MutableState s, long now) {
        if (s.style == StyleId.ESGRIMA && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Esgrima.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.NUNCHAKU && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Nunchaku.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.BOXE && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Boxe.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.PISTOLAS && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Pistolas.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.BASTAO && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Bastao.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.YOYO && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Yoyo.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.DIABLE && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Diable.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.FLOWERY && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Flowery.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.TEATRO && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Teatro.RECOVERY[Math.min(3, s.combo)];
        if (s.style == StyleId.SAQUE && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Saque.RECOVERY[Math.min(3, s.combo)];
        if(s.style==StyleId.KUNGFU && s.phase.equals("ACTIVE")) return s.combo!=0 && now-s.comboStart<KungFu.RECOVERY;
        return isAttackLocked(s.phase, s.combo, now - s.comboStart);
    }

    /** A sidestep may leave the recovery of a blow as soon as the blade went through. */
    static boolean isDashLocked(String phase, int combo, long ticksSinceCombo) {
        return isAttackLocked(phase, combo, ticksSinceCombo)
                && (!phase.equals("ACTIVE") || ticksSinceCombo < (combo == 3 ? 9 : 6));
    }

    public static boolean isAttackLocked(String phase, int combo, long ticksSinceCombo) {
        if (phase.equals(AWAKENING) || phase.equals("UPGRADING") || phase.equals("DRAWING") || phase.equals(SIMPLE_DRAWING) || phase.equals("SHEATHING")) return true;
        if (!phase.equals("ACTIVE")) return false;
        return switch (combo) {
            case 1, 2 -> ticksSinceCombo < COMBO12_LOCK_TICKS;
            case 3 -> ticksSinceCombo < COMBO3_LOCK_TICKS;
            default -> false;
        };
    }

    public static float strikeAimWeight(double seconds, double duration) {
        return smoothUnit(seconds / .075) * smoothUnit((duration - seconds) / .14);
    }

    private static float smoothUnit(double progress) {
        float t = (float)Math.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static List<ItemStack> findSwords(Player p) {
        return StyleWeapons.of(p).swords();
    }

    public static boolean hasKit(Player player) {
        return validKit(player, equippedStyle(player));
    }

    static StyleId equippedStyle(Player player) {
        StyleWeapons equipment = StyleWeapons.of(player);
        if (equipment.saque()) return StyleId.SAQUE;
        if (equipment.teatro()) return StyleId.TEATRO;
        if (equipment.flowery()) return StyleId.FLOWERY;
        if (equipment.diable()) return StyleId.DIABLE;
        if (equipment.nunchaku()) return StyleId.NUNCHAKU;
        if (equipment.boxe()) return StyleId.BOXE;
        if (equipment.pistolas()) return StyleId.PISTOLAS;
        if (equipment.bastao()) return StyleId.BASTAO;
        if (equipment.yoyo()) return StyleId.YOYO;
        if (equipment.archery()) return StyleId.HIGHWOOD;
        if (equipment.kungFu()) return StyleId.KUNGFU;
        if (equipment.fencing()) return StyleId.ESGRIMA;
        if (equipment.hasMatterBlade()) return StyleId.MATERIA;
        return equipment.hasHoe() ? StyleId.ENXADA : StyleId.SANTORYU;
    }

    static boolean validKit(Player player, StyleId style) {
        return switch (style) {
            case HIGHWOOD -> StyleWeapons.of(player).highwood();
            case KUNGFU -> StyleWeapons.of(player).kungFu();
            case ESGRIMA -> StyleWeapons.of(player).fencing();
            case NUNCHAKU -> StyleWeapons.of(player).nunchaku();
            case BOXE -> StyleWeapons.of(player).boxe();
            case PISTOLAS -> StyleWeapons.of(player).pistolas();
            case BASTAO -> StyleWeapons.of(player).bastao();
            case YOYO -> StyleWeapons.of(player).yoyo();
            case DIABLE -> StyleWeapons.of(player).diable();
            case FLOWERY -> StyleWeapons.of(player).flowery();
            case TEATRO -> StyleWeapons.of(player).teatro();
            case SAQUE -> StyleWeapons.of(player).saque();
            case ENXADA -> StyleWeapons.of(player).hasHoe();
            case MATERIA -> StyleWeapons.of(player).hasMatterPair();
            case SANTORYU -> !StyleWeapons.of(player).hasMatterBlade()
                    && findSwords(player).size() == StyleWeapons.SANTORYU_SLOTS;
        };
    }

    private static List<ItemStack> weapons(Player player, StyleId style) {
        return switch (style) {
            case HIGHWOOD -> StyleWeapons.of(player).highwood() ? List.of(StyleWeapons.of(player).getItem(0).copy(), StyleWeapons.of(player).getItem(1).copy()) : List.of();
            case KUNGFU -> List.of();
            case ESGRIMA -> StyleWeapons.of(player).fencing() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case NUNCHAKU -> StyleWeapons.of(player).nunchaku() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case BOXE -> StyleWeapons.of(player).boxe() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case PISTOLAS -> StyleWeapons.of(player).pistolas() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case BASTAO -> StyleWeapons.of(player).bastao() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case YOYO -> StyleWeapons.of(player).yoyo() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case DIABLE -> StyleWeapons.of(player).diable() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case FLOWERY -> StyleWeapons.of(player).flowery() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case TEATRO -> StyleWeapons.of(player).teatro() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case SAQUE -> StyleWeapons.of(player).saque() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();
            case ENXADA -> List.of(StyleWeapons.of(player).getItem(0).copy());
            case MATERIA -> StyleWeapons.of(player).matterBlades();
            case SANTORYU -> findSwords(player);
        };
    }

    private static MutableState createState(StyleId style, StyleMode mode, String phase, long now,
                                            ServerPlayer player, boolean airborne) {
        var state = new MutableState(mode, phase, now, weapons(player, style), player.position(), airborne);
        state.style = style;
        return state;
    }

    private static void sync(ServerPlayer p, MutableState s) {
        saveMode(p, s);
        StyleNetwork.broadcast(p, snapshot(p.getUUID(), s));
        if (s.style == StyleId.HIGHWOOD) HighwoodSkills.sync(p);
        if (s.style == StyleId.KUNGFU) KungFuSkills.sync(p);
        if (s.style == StyleId.ESGRIMA) EsgrimaSkills.sync(p);
        if (s.style == StyleId.NUNCHAKU) NunchakuSkills.sync(p);
        if (s.style == StyleId.BOXE) BoxeSkills.sync(p);
        if (s.style == StyleId.PISTOLAS) PistolasSkills.sync(p);
        if (s.style == StyleId.BASTAO) BastaoSkills.sync(p);
        if (s.style == StyleId.YOYO) YoyoSkills.sync(p);
        if (s.style == StyleId.DIABLE) DiableSkills.sync(p);
        if (s.style == StyleId.FLOWERY) FlowerySkills.sync(p);
        if (s.style == StyleId.TEATRO) TeatroSkills.sync(p);
        if (s.style == StyleId.SAQUE) SaqueSkills.sync(p);
        if (s.style == StyleId.ENXADA) EnxadaSkills.sync(p);
        if (s.style == StyleId.MATERIA) MatterSkills.sync(p);
    }
    private static StyleState snapshot(UUID id, MutableState s) {
        boolean entryAirborne = s.phase.equals("DRAWING") && s.airborneEntry && !s.entryLanded;
        return new StyleState(id, s.phase, s.phaseStart, s.combo, s.comboStart, s.swords, s.fallingAttackStart,
                s.fallingHitStart, entryAirborne, s.mode, s.awakeningEndsAt, s.style);
    }

    private static void saveMode(ServerPlayer player, MutableState state) {
        var data = player.getPersistentData();
        if (state == null || state.phase.equals("SHEATHING")) {
            data.remove(SAVED_MODE);
            data.remove(SAVED_STYLE);
            data.remove(SAVED_AWAKENING_TIME);
            return;
        }
        data.putString(SAVED_MODE, state.mode.name());
        data.putString(SAVED_STYLE, state.style.id());
        if (state.mode == StyleMode.AWAKENED) data.putInt(SAVED_AWAKENING_TIME, remainingAwakening(player, state));
        else data.remove(SAVED_AWAKENING_TIME);
    }

    private static int remainingAwakening(ServerPlayer player, MutableState state) {
        return state.awakeningEndsAt < 0 ? awakeningDuration(player, state)
                : (int)Math.clamp(state.awakeningEndsAt - player.level().getGameTime(), 0, AWAKENED_TICKS);
    }

    private static void restoreMode(ServerPlayer player) {
        var data = player.getPersistentData();
        StyleMode mode = switch (data.getString(SAVED_MODE)) {
            case "SIMPLE" -> StyleMode.SIMPLE;
            case "COMMON" -> StyleMode.COMMON;
            case "AWAKENED" -> StyleMode.AWAKENED;
            default -> StyleMode.NONE;
        };
        if (mode == StyleMode.NONE) return;
        StyleId style = StyleId.saved(data.getString(SAVED_STYLE));
        if (!validKit(player, style) || !player.getOffhandItem().isEmpty()
                || !player.isAlive() || player.isSpectator() || player.isPassenger()) {
            if (style == StyleId.ENXADA && mode == StyleMode.AWAKENED) EnxadaSkills.clearSouls(player);
            saveMode(player, null);
            return;
        }
        int remaining = Math.clamp(data.getInt(SAVED_AWAKENING_TIME), 0, AWAKENED_TICKS);
        if (style == StyleId.MATERIA && mode == StyleMode.AWAKENED && remaining == 0) MatterSkills.enterCommon(player);
        if (mode == StyleMode.AWAKENED && remaining == 0) {
            if (style == StyleId.ENXADA) EnxadaSkills.clearSouls(player);
            mode = StyleMode.COMMON;
        }
        long now = player.level().getGameTime();
        var state = createState(style, mode, "ACTIVE", now, player, false);
        state.lastY = state.fallTopY = player.getY();
        if (mode == StyleMode.AWAKENED) state.awakeningEndsAt = now + remaining;
        STATES.put(player.getUUID(), state);
        sync(player, state);
    }

    private static int awakeningDuration(ServerPlayer player, MutableState state) {
        return state.style == StyleId.MATERIA && MatterSkills.matter(player) ? MatterNetwork.MATTER_AWAKENED_TICKS : AWAKENED_TICKS;
    }

    static void consumeMatterAwakeningTime(ServerPlayer player) {
        MutableState state = STATES.get(player.getUUID());
        if (state == null || state.style != StyleId.MATERIA || state.mode != StyleMode.AWAKENED) return;
        state.awakeningEndsAt = player.level().getGameTime();
        sync(player, state);
    }

    static void finishMatterAwakening(ServerPlayer player) {
        MutableState state = STATES.get(player.getUUID());
        if (state != null && state.style == StyleId.MATERIA && state.mode == StyleMode.AWAKENED)
            expireAwakening(player, state);
    }

    /** A Fonte Escura acabou: ele volta ao Comum. */
    static void finishFlowery(ServerPlayer player) {
        MutableState state = STATES.get(player.getUUID());
        if (state != null && state.style == StyleId.FLOWERY && state.mode == StyleMode.AWAKENED) expireAwakening(player, state);
    }

    private static void expireAwakening(ServerPlayer player, MutableState state) {
        state.mode = StyleMode.COMMON;
        state.awakeningEndsAt = -1;
        SantoryuSkills.endAwakening(player);
        if (state.style == StyleId.ENXADA) {
            EnxadaSkills.clearSouls(player);
            EnxadaSkills.cancel(player);
        }
        HighwoodSkills.leave(player);
        if (state.style == StyleId.KUNGFU) KungFuSkills.leave(player);
            if (state.style == StyleId.ESGRIMA) EsgrimaSkills.leave(player);
            if (state.style == StyleId.NUNCHAKU) NunchakuSkills.leave(player);
            if (state.style == StyleId.BOXE) BoxeSkills.leave(player);
            if (state.style == StyleId.PISTOLAS) PistolasSkills.leave(player);
            if (state.style == StyleId.BASTAO) BastaoSkills.leave(player);
            if (state.style == StyleId.YOYO) YoyoSkills.leave(player);
            if (state.style == StyleId.DIABLE) DiableSkills.leave(player);
            if (state.style == StyleId.FLOWERY) FlowerySkills.leave(player);
            if (state.style == StyleId.TEATRO) TeatroSkills.leave(player);
            if (state.style == StyleId.SAQUE) SaqueSkills.leave(player);
        if (state.style == StyleId.MATERIA) MatterSkills.enterCommon(player);
        sync(player, state);
        ServerLevel level = player.serverLevel();
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,
                player.getX(), player.getY() + .7, player.getZ(), 22, .48, .48, .48, .04);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                player.getX(), player.getY() + .3, player.getZ(), 16, .55, .24, .55, .06);
    }

    @SubscribeEvent public static void jump(net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent event){
        if(!(event.getEntity() instanceof ServerPlayer player))return;
        var state=STATES.get(player.getUUID());
        if (state == null || !(state.phase.equals("ACTIVE") || state.phase.equals("SHEATHING")
                || state.phase.equals(SIMPLE_DRAWING))) return;
        state.rightLeading=!state.rightLeading;
        StyleNetwork.broadcastJump(player,state.rightLeading);
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        MutableState s = STATES.get(p.getUUID());
        if (s == null) {
            StyleState off = offSnapshot(p);
            List<ItemStack> nowSwords = off.swords();
            List<ItemStack> previous = OFF_SWORDS.put(p.getUUID(), nowSwords);
            if (!sameLists(previous, nowSwords)) StyleNetwork.broadcast(p, off);
            return;
        }
        long now = p.serverLevel().getGameTime();
        if (s.style != StyleId.MATERIA) CombatBuffer.tick(p);
        if (p.isSwimming()) p.setSwimming(false);
        List<ItemStack> currentSwords = weapons(p, s.style);
        int sheathTicks = s.mode == StyleMode.SIMPLE ? SIMPLE_SHEATH_TICKS : SHEATH_TICKS;
        if (s.style == StyleId.HIGHWOOD && s.phase.equals("SHEATHING")) sheathTicks = Highwood.duration(s.phase,s.mode);
        if (s.style == StyleId.KUNGFU && s.phase.equals("SHEATHING")) sheathTicks = KungFu.duration(s.phase,s.mode);
        if (s.style == StyleId.ESGRIMA && s.phase.equals("SHEATHING")) sheathTicks = Esgrima.duration(s.phase, s.mode);
        if (s.style == StyleId.NUNCHAKU && s.phase.equals("SHEATHING")) sheathTicks = Nunchaku.duration(s.phase, s.mode);
        if (s.style == StyleId.BOXE && s.phase.equals("SHEATHING")) sheathTicks = Boxe.duration(s.phase, s.mode);
        if (s.style == StyleId.PISTOLAS && s.phase.equals("SHEATHING")) sheathTicks = Pistolas.duration(s.phase, s.mode);
        if (s.style == StyleId.BASTAO && s.phase.equals("SHEATHING")) sheathTicks = Bastao.duration(s.phase, s.mode);
        if (s.style == StyleId.YOYO && s.phase.equals("SHEATHING")) sheathTicks = Yoyo.duration(s.phase, s.mode);
        if (s.style == StyleId.DIABLE && s.phase.equals("SHEATHING")) sheathTicks = Diable.duration(s.phase, s.mode);
        if (s.style == StyleId.FLOWERY && s.phase.equals("SHEATHING")) sheathTicks = Flowery.duration(s.phase, s.mode);
        if (s.style == StyleId.TEATRO && s.phase.equals("SHEATHING")) sheathTicks = Teatro.duration(s.phase, s.mode);
        if (s.style == StyleId.SAQUE && s.phase.equals("SHEATHING")) sheathTicks = Saque.duration(s.phase, s.mode);
        if (s.style == StyleId.ENXADA && s.phase.equals("SHEATHING"))
            sheathTicks = EnxadaAnimationTiming.ticks(EnxadaAnimationTiming.transition(s.phase, s.mode));
        if (s.style == StyleId.MATERIA && s.phase.equals("SHEATHING"))
            sheathTicks = MatterAnimationTiming.phaseTicks(s.phase, s.mode, false);
        if (p.isPassenger() || !validKit(p, s.style) || !freeOffhand(p)
                || !p.isAlive() || p.isSpectator() || (s.phase.equals("SHEATHING") && now - s.phaseStart >= sheathTicks)) {
            if (p.isAlive() && !p.isSpectator() && s.phase.equals(AWAKENING)) cancelAwakening(p, s);
            disable(p);
            return;
        }
        if (s.phase.equals("ACTIVE")) {
            if (s.mode == StyleMode.AWAKENED && now >= s.awakeningEndsAt
                    && !(s.style == StyleId.MATERIA && (MatterSkills.holdsAwakening(p) || MatterDomain.close(p)))
                    && !(s.style == StyleId.FLOWERY && FlowerySkills.holdsAwakening(p))) expireAwakening(p, s);
            if (!sameLists(s.swords, currentSwords)) {
                s.swords = currentSwords;
                sync(p, s);
            }
            if (s.style == StyleId.SANTORYU) {
                updateFallingAttack(p, s, now);
                updateDashSweep(p, s);
            }
        }
        long age = now - s.phaseStart;
        StyleVoices.scene(p, s.style, s.phase, s.mode, age);
        boolean commonEntry = s.phase.equals("DRAWING") || s.phase.equals("UPGRADING");
        if (commonEntry) {
            p.setDeltaMovement(0, p.getDeltaMovement().y, 0);
            if (s.airborneEntry && !s.entryLanded && p.onGround()) {
                s.entryLanded = true;
                sync(p, s);
            }
        }
        if (s.style == StyleId.HIGHWOOD) {
            if (s.phase.equals("ACTIVE")) HighwoodSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    p.setDeltaMovement(Vec3.ZERO);
                    p.fallDistance = 0;
                    if (age >= 112 && age <= 128) awakeningWave(p,s,age-112);
                }
                HighwoodSkills.scene(p,s.phase,age);
                if (age >= Highwood.duration(s.phase,s.mode)) activate(p,s,currentSwords,now);
            }
            return;
        }
        if (s.style == StyleId.KUNGFU) {
            if (s.phase.equals("ACTIVE")) KungFuSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor.add(0, KungFu.height(age / 20.), 0));
                    if (age == KungFu.IMPACT) {
                        KungFuSkills.fx(p, KungFu.Effect.WAVE, null, 17, s.anchor, Vec3.ZERO);
                    }
                    if (age >= KungFu.IMPACT && age <= KungFu.IMPACT + 16) awakeningWave(p,s,age-KungFu.IMPACT);
                } else if (commonEntry) {
                    boolean kick = s.phase.equals("DRAWING") && (age==4 || age==8 || age==12);
                    if (kick || age == KungFu.duration(s.phase,s.mode)-30) {
                        CombatSounds.play(p,p.position(),kick?CombatSounds.SWING_KICK:CombatSounds.KATA,1,1);
                        KungFuSkills.fx(p,kick?KungFu.Effect.WIND:KungFu.Effect.SPLASH,null,10,
                                p.position().add(0,1,0),p.getLookAngle().scale(2));
                    }
                }
                if (age >= KungFu.duration(s.phase,s.mode)) activate(p,s,currentSwords,now);
            }
            return;
        }
        if (s.style == StyleId.ESGRIMA) {
            if (s.phase.equals("ACTIVE")) EsgrimaSkills.tick(p, now);
            else if (s.phase.equals("SHEATHING")) EsgrimaSkills.goodbye(p, s.mode, age);
            else {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Esgrima.IMPACT && age <= Esgrima.IMPACT + 16) awakeningWave(p, s, age - Esgrima.IMPACT);
                }
                EsgrimaSkills.scene(p, s.phase, s.mode, age);
                if (age >= Esgrima.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.SAQUE) {
            if (s.phase.equals("ACTIVE")) SaqueSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Saque.IMPACT && age <= Saque.IMPACT + 16) awakeningWave(p, s, age - Saque.IMPACT);
                }
                SaqueSkills.scene(p, s.phase, s.mode, age);
                if (age >= Saque.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.TEATRO) {
            if (s.phase.equals("ACTIVE")) TeatroSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Teatro.IMPACT && age <= Teatro.IMPACT + 16) awakeningWave(p, s, age - Teatro.IMPACT);
                }
                TeatroSkills.scene(p, s.phase, s.mode, age);
                if (age >= Teatro.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.FLOWERY) {
            if (s.phase.equals("ACTIVE")) FlowerySkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Flowery.IMPACT && age <= Flowery.IMPACT + 16) awakeningWave(p, s, age - Flowery.IMPACT);
                }
                FlowerySkills.scene(p, s.phase, s.mode, age);
                if (age >= Flowery.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.DIABLE) {
            if (s.phase.equals("ACTIVE")) DiableSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Diable.IMPACT && age <= Diable.IMPACT + 16) awakeningWave(p, s, age - Diable.IMPACT);
                }
                DiableSkills.scene(p, s.phase, s.mode, age);
                if (age >= Diable.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.NUNCHAKU) {
            if (s.phase.equals("ACTIVE")) NunchakuSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Nunchaku.IMPACT && age <= Nunchaku.IMPACT + 16) awakeningWave(p, s, age - Nunchaku.IMPACT);
                }
                NunchakuSkills.scene(p, s.phase, s.mode, age);
                if (age >= Nunchaku.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.BOXE) {
            if (s.phase.equals("ACTIVE")) BoxeSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Boxe.IMPACT && age <= Boxe.IMPACT + 16) awakeningWave(p, s, age - Boxe.IMPACT);
                }
                BoxeSkills.scene(p, s.phase, s.mode, age);
                if (age >= Boxe.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.PISTOLAS) {
            if (s.phase.equals("ACTIVE")) PistolasSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Pistolas.IMPACT && age <= Pistolas.IMPACT + 16) awakeningWave(p, s, age - Pistolas.IMPACT);
                }
                PistolasSkills.scene(p, s.phase, s.mode, age);
                if (age >= Pistolas.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.BASTAO) {
            if (s.phase.equals("ACTIVE")) BastaoSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Bastao.IMPACT && age <= Bastao.IMPACT + 16) awakeningWave(p, s, age - Bastao.IMPACT);
                }
                BastaoSkills.scene(p, s.phase, s.mode, age);
                if (age >= Bastao.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.YOYO) {
            if (s.phase.equals("ACTIVE")) YoyoSkills.tick(p, now);
            else if (!s.phase.equals("SHEATHING")) {
                if (s.phase.equals(AWAKENING)) {
                    KungFuSkills.place(p, s.anchor);
                    if (age >= Yoyo.IMPACT && age <= Yoyo.IMPACT + 16) awakeningWave(p, s, age - Yoyo.IMPACT);
                }
                YoyoSkills.scene(p, s.phase, s.mode, age);
                if (age >= Yoyo.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.ENXADA) {
            boolean awakening = s.phase.equals(AWAKENING);
            if (awakening) tickEnxadaAwakening(p, s, age);
            String transition = EnxadaAnimationTiming.transition(s.phase, s.mode);
            if (transition != null && !s.phase.equals("SHEATHING")) {
                int entry = commonEntry || awakening ? EnxadaAnimationTiming.cinematicTicks(transition)
                        : EnxadaAnimationTiming.ticks(transition);
                if (commonEntry && !s.entryBloomPlayed && age >= EnxadaAnimationTiming.ticks(transition)) {
                    s.entryBloomPlayed = true;
                    EnxadaSkills.bloom(p);
                }
                if (age >= entry) activate(p, s, currentSwords, now);
            }
            return;
        }
        if (s.style == StyleId.MATERIA) {
            boolean matter = MatterSkills.matter(p);
            int duration = MatterAnimationTiming.phaseTicks(s.phase, s.mode, matter);
            if (s.phase.equals(AWAKENING)) {
                Vec3 lift = new Vec3(0, matter ? MatterAnimationTiming.lift(age / 20.0) : 0, 0);
                Vec3 allowed = Entity.collideBoundingBox(p, lift, p.getBoundingBox().move(s.anchor.subtract(p.position())), p.level(), List.of());
                Vec3 position = s.anchor.add(allowed);
                if (p.position().distanceToSqr(position) > .0004)
                    p.connection.teleport(position.x, position.y, position.z, p.getYRot(), p.getXRot());
                p.setDeltaMovement(Vec3.ZERO);
                p.fallDistance = 0;
                int impact = MatterAnimationTiming.ticks(MatterAnimationTiming.seconds(MatterAnimationTiming.clip(s.phase, s.mode, matter)));
                MatterSkills.transition(p, s.phase, age == impact);
                int waveAge = (int)age - MatterAnimationTiming.awakeningWaveTick(matter);
                if (waveAge >= 0 && waveAge <= 16) awakeningWave(p, s, waveAge);
            } else if (commonEntry) {
                int impact = MatterAnimationTiming.ticks(MatterAnimationTiming.cinematicCatch(s.phase, matter));
                if (age == impact) MatterSkills.entryImpact(p);
            }
            if (!s.phase.equals("ACTIVE") && !s.phase.equals("SHEATHING") && age >= duration)
                activate(p, s, currentSwords, now);
            return;
        }
        if (s.phase.equals(AWAKENING)) {
            p.teleportTo(s.anchor.x, s.anchor.y, s.anchor.z);
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
            if (age >= AWAKEN_IMPACT_TICKS && age <= AWAKEN_IMPACT_TICKS + 16) awakeningWave(p, s, age - AWAKEN_IMPACT_TICKS);
        }
        if (((s.phase.equals("DRAWING") || s.phase.equals("UPGRADING")) && age >= ENTRY_TICKS)
                || (s.phase.equals(AWAKENING) && age >= AWAKEN_ENTRY_TICKS)
                || (s.phase.equals(SIMPLE_DRAWING) && age >= SIMPLE_ENTRY_TICKS)) {
            activate(p, s, currentSwords, now);
        }
    }

    private static void activate(ServerPlayer player, MutableState state, List<ItemStack> equipment, long now) {
        state.swords = equipment;
        state.phase = "ACTIVE";
        state.phaseStart = now;
        if (state.mode == StyleMode.AWAKENED) state.awakeningEndsAt = now + awakeningDuration(player, state);
        if (state.style == StyleId.MATERIA && state.mode == StyleMode.COMMON) MatterSkills.enterCommon(player);
        if (state.style == StyleId.MATERIA && state.mode == StyleMode.AWAKENED && MatterSkills.matter(player))
            SantoryuSkills.spendEnergy(player, SantoryuSkills.energy(player));
        state.lastY = state.fallTopY = player.getY();
        sync(player, state);
    }

    private static void tickEnxadaAwakening(ServerPlayer player, MutableState state, long age) {
        double lift = EnxadaAwakening.height(EnxadaAwakening.seconds(age));
        Vec3 floor = state.anchor;
        var box = player.getBoundingBox().move(floor.subtract(player.position()));
        Vec3 allowed = Entity.collideBoundingBox(player, new Vec3(0, lift, 0), box, player.level(), List.of());
        Vec3 position = floor.add(0, allowed.y, 0);
        if (player.position().distanceToSqr(position) > .0004)
            player.connection.teleport(position.x, position.y, position.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        if (age >= EnxadaAwakening.IMPACT_TICK && age <= EnxadaAwakening.IMPACT_TICK + 16)
            awakeningWave(player, state, age - EnxadaAwakening.IMPACT_TICK);
    }

    private static void awakeningWave(ServerPlayer player, MutableState state, long age) {
        double radius = AWAKEN_RADIUS * Math.clamp(age / 16.0, 0, 1);
        AABB area = new AABB(state.anchor, state.anchor).inflate(radius, 4, radius);
        for (var target : Bodies.near(player, area,
                e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e))) {
            double distance = Bodies.feet(target).distanceTo(state.anchor);
            if (state.style == StyleId.HIGHWOOD && !Highwood.valid(player, target)) continue;
            if (distance > radius || state.awakeningHit.contains(target.getUUID())
                    || target instanceof Player other && !player.canHarmPlayer(other)) continue;
            state.awakeningHit.add(target.getUUID());
            if (StyleWeaponEffects.hurt(player, target, StyleDeathMessage.source(player.damageSources().playerAttack(player), state.style.id() + "_awakening"), awakeningDamage(distance), List.of()) && !Bodies.unshaken(target)) {
                Vec3 push = target.position().subtract(state.anchor).multiply(1, 0, 1).normalize();
                target.push(push.x * .35, .12, push.z * .35);
            }
        }
    }

    /** Commands, dispensers and other mods still reach the second hand. The item goes back to the bag, when there is room. */
    private static boolean freeOffhand(ServerPlayer player) {
        ItemStack item = player.getOffhandItem();
        if (item.isEmpty()) return true;
        int free = player.getInventory().getFreeSlot();
        if (free < 0) return false;
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        player.getInventory().setItem(free, item);
        return true;
    }

    @SubscribeEvent
    public static void keepOffhandEmpty(net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent.Hands event) {
        if (event.getEntity() instanceof ServerPlayer player && STATES.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void attackEvent(AttackEntityEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        MutableState s=STATES.get(p.getUUID());
        if (s == null) return;
        if (!canAct(p, s.style)) {
            e.setCanceled(true);
            return;
        }
        if (s.style == StyleId.HIGHWOOD || s.style == StyleId.KUNGFU || s.style == StyleId.SAQUE || s.style == StyleId.TEATRO || s.style == StyleId.FLOWERY || s.style == StyleId.DIABLE || s.style == StyleId.NUNCHAKU || s.style == StyleId.BOXE || s.style == StyleId.PISTOLAS || s.style == StyleId.BASTAO || s.style == StyleId.YOYO || s.style == StyleId.ESGRIMA || s.style == StyleId.MATERIA || s.style == StyleId.ENXADA) {
            e.setCanceled(true);
            attack(p, e.getTarget(), false);
            return;
        }
        if ((SantoryuSkills.busy(p) && !SantoryuSkills.leapStrike(p,e.getTarget())) || locked(s,p.serverLevel().getGameTime())) {
            if (locked(s, p.serverLevel().getGameTime())) requestBufferedBasic(p, e.getTarget().getId());
            e.setCanceled(true);
            return;
        }
        if (s.phase.equals("ACTIVE")) attack(p, e.getTarget(), false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void replaceFallingSweep(SweepAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && !attackWeapons(player, event.getTarget()).isEmpty()) {
            event.setSweeping(false);
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            restoreMode(p);
            syncExisting(p);
        }
    }
    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer watcher && e.getTarget() instanceof ServerPlayer tracked) {
            MutableState s=STATES.get(tracked.getUUID());
            StyleNetwork.send(watcher,s!=null?snapshot(tracked.getUUID(),s):offSnapshot(tracked));
            if (s!=null && s.style==StyleId.HIGHWOOD) HighwoodSkills.track(tracked,watcher);
            if (s!=null && s.style==StyleId.KUNGFU) KungFuSkills.track(tracked,watcher);
            if (s != null && s.style == StyleId.ESGRIMA) EsgrimaSkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.NUNCHAKU) NunchakuSkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.BOXE) BoxeSkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.PISTOLAS) PistolasSkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.BASTAO) BastaoSkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.YOYO) YoyoSkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.DIABLE) DiableSkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.FLOWERY) FlowerySkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.TEATRO) TeatroSkills.track(tracked, watcher);
            if (s != null && s.style == StyleId.SAQUE) SaqueSkills.track(tracked, watcher);
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            CombatBuffer.clear(p);
            HighwoodSkills.leave(p);
            KungFuSkills.leave(p);
            EsgrimaSkills.leave(p);
            NunchakuSkills.leave(p);
            BoxeSkills.leave(p);
            PistolasSkills.leave(p);
            BastaoSkills.leave(p);
            YoyoSkills.leave(p);
            DiableSkills.leave(p);
            FlowerySkills.leave(p);
            TeatroSkills.leave(p);
            SaqueSkills.leave(p);
            MutableState state = STATES.remove(p.getUUID());
            if (state != null && state.phase.equals(AWAKENING)) {
                cancelAwakening(p, state);
                if (state.style == StyleId.MATERIA) MatterSkills.leave(p);
                state.mode = StyleMode.COMMON;
                state.phase = "ACTIVE";
            }
            saveMode(p, state);
            OFF_SWORDS.remove(p.getUUID());
            removeSlow(p);
        }
    }
    private static void cancelAwakening(ServerPlayer player, MutableState state) {
        Vec3 destination = state.anchor;
        Vec3 toAnchor = destination.subtract(player.position());
        if (!player.level().noCollision(player, player.getBoundingBox().move(toAnchor))) {
            Vec3 allowed = Entity.collideBoundingBox(player, toAnchor, player.getBoundingBox(), player.level(), List.of());
            destination = player.position().add(allowed);
        }
        player.teleportTo(destination.x, destination.y, destination.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        SantoryuSkills.refundAwakening(player, state.energyBeforeAwakening);
    }

    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CombatBuffer.clear(player);
        HighwoodSkills.leave(player);
        KungFuSkills.leave(player);
        EsgrimaSkills.leave(player);
        NunchakuSkills.leave(player);
        BoxeSkills.leave(player);
        PistolasSkills.leave(player);
        BastaoSkills.leave(player);
        YoyoSkills.leave(player);
        DiableSkills.leave(player);
        FlowerySkills.leave(player);
        TeatroSkills.leave(player);
        SaqueSkills.leave(player);
        MutableState previous = STATES.get(player.getUUID());
        if (previous == null) return;
        if (!previous.phase.equals("ACTIVE") || !validKit(player, previous.style)
                || !player.getOffhandItem().isEmpty()) {
            disable(player);
            return;
        }
        long now = player.serverLevel().getGameTime();
        var state = createState(previous.style, previous.mode, "ACTIVE", now, player, false);
        state.lastY = state.fallTopY = player.getY();
        state.awakeningEndsAt = previous.awakeningEndsAt;
        STATES.put(player.getUUID(), state);
        sync(player, state);
    }

    private static StyleState offSnapshot(ServerPlayer player) {
        StyleId id = equippedStyle(player);
        return new StyleState(player.getUUID(), "OFF", player.level().getGameTime(), 0, 0,
                weapons(player, id), -1, -1, false, StyleMode.NONE, -1, id);
    }

    private static void disable(ServerPlayer player) {
        CombatBuffer.clear(player);
        HighwoodSkills.leave(player);
        KungFuSkills.leave(player);
        EsgrimaSkills.leave(player);
        NunchakuSkills.leave(player);
        BoxeSkills.leave(player);
        PistolasSkills.leave(player);
        BastaoSkills.leave(player);
        YoyoSkills.leave(player);
        DiableSkills.leave(player);
        FlowerySkills.leave(player);
        TeatroSkills.leave(player);
        SaqueSkills.leave(player);
        MutableState state = STATES.remove(player.getUUID());
        if (state != null && state.style == StyleId.ENXADA && state.mode == StyleMode.AWAKENED)
            EnxadaSkills.clearSouls(player);
        EnxadaSkills.cancel(player);
        if (state != null && state.style == StyleId.MATERIA) MatterSkills.leave(player);
        saveMode(player, null);
        removeSlow(player);
        StyleState off = offSnapshot(player);
        OFF_SWORDS.put(player.getUUID(), off.swords());
        StyleNetwork.broadcast(player, off);
    }
    @SubscribeEvent public static void death(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            CombatBuffer.clear(p);
            HighwoodSkills.leave(p);
            KungFuSkills.leave(p);
            EsgrimaSkills.leave(p);
            NunchakuSkills.leave(p);
            BoxeSkills.leave(p);
            PistolasSkills.leave(p);
            BastaoSkills.leave(p);
            YoyoSkills.leave(p);
            DiableSkills.leave(p);
            FlowerySkills.leave(p);
            TeatroSkills.leave(p);
            SaqueSkills.leave(p);
            MutableState state = STATES.remove(p.getUUID());
            if (state != null && state.style == StyleId.ENXADA && state.mode == StyleMode.AWAKENED)
                EnxadaSkills.clearSouls(p);
            saveMode(p, null);
            OFF_SWORDS.remove(p.getUUID());
            removeSlow(p);
            StyleNetwork.broadcast(p, new StyleState(p.getUUID(), "OFF", p.serverLevel().getGameTime(), 0, 0, List.of()));
        }
    }
    private static boolean sameLists(List<ItemStack> a,List<ItemStack> b){ if(a==null||a.size()!=b.size())return false; for(int i=0;i<a.size();i++) if(!ItemStack.matches(a.get(i),b.get(i))) return false; return true; }
    private static void removeSlow(ServerPlayer p){ var speed=p.getAttribute(Attributes.MOVEMENT_SPEED); if(speed!=null)speed.removeModifier(SHEATH_SLOW); }
    private static void syncExisting(ServerPlayer recipient) {
        for (ServerPlayer p : recipient.getServer().getPlayerList().getPlayers()) { MutableState s=STATES.get(p.getUUID()); if(s!=null) StyleNetwork.send(recipient,snapshot(p.getUUID(),s)); }
    }

    private static final class DashSweep {
        final ServerLevel level;
        final Vec3 forward;
        final float damage;
        final Set<Entity> hit = new HashSet<>();
        Vec3 lastPosition;
        double speed;
        int stationaryTicks;

        DashSweep(ServerLevel level, Vec3 forward, Vec3 lastPosition, float damage, double speed) {
            this.level = level;
            this.forward = forward;
            this.lastPosition = lastPosition;
            this.damage = damage;
            this.speed = speed;
        }
    }

    private static final class MutableState {
        StyleId style = StyleId.SANTORYU;
        StyleMode mode;
        String phase; long phaseStart, comboStart; int combo; List<ItemStack> swords; final Vec3 anchor; final boolean airborneEntry;
        long fallingAttackStart = -1, fallingHitStart = -1, fallingLandingExpiry = -1;
        long awakeningEndsAt = -1;
        double lastY, fallTopY;
        boolean fallingAttackUsed;
        Entity fallingHitTarget, leapHitTarget;
        long leapHitTick = -1;
        DashSweep dashSweep;
        boolean entryLanded, rightLeading, entryBloomPlayed;
        int energyBeforeAwakening;
        final Set<UUID> awakeningHit = new HashSet<>();
        MutableState(StyleMode mode, String phase, long start, List<ItemStack> swords, Vec3 anchor, boolean airborneEntry) {
            this.mode = mode;
            this.phase = phase;
            this.phaseStart = start;
            this.swords = swords;
            this.anchor = anchor;
            this.airborneEntry = airborneEntry;
        }
    }
}
