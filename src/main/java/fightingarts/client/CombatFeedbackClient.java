package fightingarts.client;

import com.mojang.math.Axis;
import fightingarts.CombatFeedback;
import fightingarts.CombatFeedback.Kind;
import fightingarts.CombatPresentationConfig;
import fightingarts.CombatSounds;
import fightingarts.StyleNetwork;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class CombatFeedbackClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Set<Long> SEEN = new LinkedHashSet<>();
    private static ClientLevel world;
    /** The time of the pictures. The films of the tests run it at the speed of the slowed game. */
    public static java.util.function.LongSupplier CLOCK = System::nanoTime;
    /** Ticks in one second of that clock. */
    public static java.util.function.DoubleSupplier TICKS = () -> MC.level.tickRateManager().tickrate();
    private static Pulse frame;
    private static ImpactFrames.Series series;
    private static long frameEndedAt;
    private static long framePaintedAt;
    private static boolean frameOffered;
    private static long lastIncomingFrame;
    private static CombatFeedback.Cue replay;
    private static boolean sceneFrozen;
    private static Pulse motion;
    private static Pulse optics;
    private static Pulse marker;
    private static Pulse incoming;
    private static Pulse opening;
    private static Pulse lastContactSound;

    private CombatFeedbackClient() {}

    static void install() {
        StyleNetwork.clientCombatFeedback = CombatFeedbackClient::receive;
        var events = NeoForge.EVENT_BUS;
        events.addListener(CombatFeedbackClient::tick);
        events.addListener(CombatFeedbackClient::hud);
        events.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, CombatFeedbackClient::hideHud);
        events.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent event) -> {
            if (framePaintedAt == 0 && frameVisible() && enabled()) ImpactFrames.bodies(event, frame.cue);
        });
        events.addListener(ComboHud::behind);
        events.addListener(ComboHud::render);
        events.addListener(CombatCamera::angles);
        events.addListener(CombatCamera::fov);
        events.addListener(CombatMix::crowd);
        BodyJuice.install();
    }

    private static void tick(ClientTickEvent.Post event) {
        updateWorld();
        var style = StyleClient.local();
        if (MC.player == null) frame = null;
        if (MC.player == null || !MC.player.isAlive()) incoming = marker = null;
        if (MC.player == null || !MC.player.isAlive() || style == null || !style.phase().equals("ACTIVE")) {
            if (frame != null && frame.own) frame = null;
            opening = optics = null;
            if (marker != null && marker.own) marker = null;
            if (motion != null && motion.own) motion = null;
        }
        if (incoming != null && incoming.age() >= .30) incoming = null;
        FinalBlow.tick();
        BodyJuice.tick();
    }

    private static void updateWorld() {
        if (MC.level == world) return;
        frame = motion = marker = incoming = opening = optics = lastContactSound = null;
        replay = null;
        sceneFrozen = false;
        lastIncomingFrame = 0;
        SEEN.clear();
        HOLDS.clear();
        ComboHud.clear();
        CombatMix.clear();
        CombatContactWorld.clear();
        CombatCamera.clear();
        FinalBlow.clear();
        BodyJuice.clear();
        world = MC.level;
        CombatScreenPass.release();
        ImpactFrames.release();
    }

    private static void receive(CombatFeedback.Cue cue) {
        updateWorld();
        if (world == null || MC.player == null || !world.dimension().equals(cue.dimension())
                || world.getGameTime() - cue.tick() > 12 || !SEEN.add(cue.sequence())) return;
        if (SEEN.size() > 128) SEEN.remove(SEEN.iterator().next());
        boolean own = cue.actor().equals(MC.player.getUUID());
        boolean victim = MC.player.getUUID().equals(cue.target());
        var pulse = new Pulse(cue, CLOCK.getAsLong(), own);
        Kind kind = cue.kind();
        if (kind.confirmedFrame()) {
            boolean observer = !own && !victim;
            var camera = MC.gameRenderer.getMainCamera();
            boolean seesAngel = observer && kind == Kind.ANGEL_HIT
                    && CombatContactWorld.lookingAtImpact(camera, cue.point())
                    && world.clip(new ClipContext(camera.getPosition(), cue.point(), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, MC.player)).getType() == HitResult.Type.MISS;
            if ((victim || seesAngel) && !frameVisible() && enabled()
                    && (lastIncomingFrame == 0 || pulse.start - lastIncomingFrame >= 350_000_000L)) {
                startFrame(pulse);
                lastIncomingFrame = pulse.start;
            } else if (observer) {
                CombatContactWorld.receive(cue);
            }
            return;
        }
        if (kind == Kind.WALL) {
            BodyJuice.wall(cue);
            if (own || victim) CombatCamera.wall(cue, victim);
            return;
        }
        if (kind == Kind.FINISH) {
            if (own) FinalBlow.begin(cue);
            return;
        }
        CombatContactWorld.receive(cue);
        BodyJuice.dent(cue);
        if (own && (kind == Kind.DASH_START || kind == Kind.DASH_END)) CombatDashClient.cue(cue);
        if (own && kind == Kind.DASH_START) SlideClient.dashed(MC.player);
        if (own && CombatContactWorld.isHit(kind)) ComboHud.hit(cue);
        double stop = stop(kind);
        if (stop > 0) {
            if (HOLDS.size() > 32) HOLDS.clear();
            HOLDS.put(cue.actor(), new Hold(world.getGameTime() + MC.getTimer().getGameTimeDeltaPartialTick(false), stop));
        }
        if (kind.frame()) {
            // The end of a silence belongs to everybody who was in it.
            if ((own || kind == Kind.SILENCE) && (frame == null || !frameVisible() || priority(kind) > priority(frame.cue.kind())))
                startFrame(pulse);
            if (own) {
                CombatCamera.frame(cue);
                // The picture bends when the scene goes on.
                var after = frame != null && frame.cue == cue && enabled()
                        ? new Pulse(cue, pulse.start + (long)(series.length() * 1e9), true) : pulse;
                optics = after;
                if (kind != Kind.VENDAVAL) motion = after;
            }
            return;
        }
        if (kind == Kind.DASH_END) return;
        contactWorld(cue, own || victim);
        if (own && kind == Kind.DASH_START) CombatCamera.dash(cue);
        if ((own || victim) && (kind == Kind.BLOCK || kind == Kind.PARRY)) CombatCamera.guard(cue, own);
        if (kind == Kind.PERIODIC) return;
        if (own && kind == Kind.PARRY) opening = pulse;
        if (own && kind == Kind.COUNTER) opening = null;
        boolean deflectedAttack = victim && cue.pvp() && (kind == Kind.BLOCK || kind == Kind.PARRY);
        if ((own && kind != Kind.DASH_START) || deflectedAttack) marker = pulse;
        boolean vendavalAlreadyShakes = own && kind == Kind.HEAVY && SkillHud.local() != null && SkillHud.local().skill() == 3;
        if (victim && cue.pvp() && CombatContactWorld.isHit(kind)) {
            // A real incoming hit gets its own response even during local attack or dash feedback.
            if (incoming == null || incoming.age() > .10 || priority(kind) >= priority(incoming.cue.kind())) {
                incoming = pulse;
                motion = pulse;
                CombatCamera.struck(cue, CombatContactWorld.strength(cue));
                ComboHud.hurt(CombatContactWorld.strength(cue));
            }
            return;
        }
        // The storm of the Santoryu has a camera of its own.
        if (own && !vendavalAlreadyShakes && CombatContactWorld.isHit(kind)) CombatCamera.contact(cue);
        boolean recoveringFromHit = incoming != null && motion == incoming && incoming.age() < .095;
        if (!recoveringFromHit && !vendavalAlreadyShakes && (own || victim) && (motion == null || !sameContact(motion.cue, cue)
                && (motion.age() > .095 || priority(kind) > priority(motion.cue.kind()))))
            motion = pulse;
    }

    private static void startFrame(Pulse pulse) {
        var size = ImpactFrames.size(pulse.cue, pulse.own, (pulse.start - frameEndedAt) * 1e-9);
        series = ImpactFrames.choose(pulse.cue, size);
        frame = pulse;
        framePaintedAt = 0;
        frameOffered = false;
        frameEndedAt = pulse.start + (long)(series.length() * 1e9);
        // Whoever sees the scene stop also hears it: the striker, the struck one and everybody in a silence.
        var heard = ImpactFrames.drawn(pulse.cue, size);
        CombatMix.frame(pulse.cue, heard, size, heard.length(), enabled());
        if (!enabled()) return;
        double now = world.getGameTime() + MC.getTimer().getGameTimeDeltaPartialTick(false);
        double ticks = series.length() * TICKS.getAsDouble();
        ImpactFrames.stop(now, ticks);
        if (series.size() != ImpactFrames.Size.LIGHT) ImpactFrames.pin(pulse.cue, now, ticks);
    }

    private static boolean sameContact(CombatFeedback.Cue a, CombatFeedback.Cue b) {
        return a.actor().equals(b.actor()) && a.beat() == b.beat() && a.kind() == b.kind();
    }

    private static int priority(Kind kind) {
        return switch (kind) {
            case SILENCE -> 5;
            case ANGEL, VENDAVAL, CHOP_FINISH -> 4;
            case CHOP, CHARGE, DRAGON, CROSS, COUNTER, HEAVY, PARRY -> 3;
            case DASH_START -> 2;
            default -> 1;
        };
    }

    private static void contactWorld(CombatFeedback.Cue cue, boolean participant) {
        var point = cue.point();
        boolean dash = cue.kind() == Kind.DASH_START;
        // Every other contact has its own drawing. Vanilla sprites would only cover it, above all near the eyes.
        if (cue.kind() == Kind.PERIODIC) {
            var particle = switch (cue.style()) {
                case SANTORYU, HIGHWOOD, ESGRIMA -> ParticleTypes.CRIT;
                case NUNCHAKU -> ParticleTypes.CRIT;
                case BOXE -> ParticleTypes.CRIT;
                case PISTOLAS -> ParticleTypes.CRIT;
                case BASTAO -> ParticleTypes.CRIT;
                case YOYO -> ParticleTypes.CRIT;
                case DIABLE -> ParticleTypes.CRIT;
                case FLOWERY -> ParticleTypes.CRIT;
                case TEATRO -> ParticleTypes.CRIT;
                case SAQUE -> ParticleTypes.CRIT;
                case ENXADA -> ParticleTypes.COMPOSTER;
                case KUNGFU -> ParticleTypes.SPLASH;
                case MATERIA -> ParticleTypes.END_ROD;
            };
            Vec3 velocity = cue.direction().scale(-.09);
            world.addParticle(particle, point.x, point.y, point.z, velocity.x, velocity.y + .12, velocity.z);
        }
        if (dash) {
            world.playLocalSound(point.x, point.y, point.z, CombatSounds.DASH.get(),
                    SoundSource.PLAYERS, 1, cue.value() > 0 ? 1.12f : 1, false);
            return;
        }
        if (cue.kind() == Kind.PERIODIC) return;
        if (cue.kind() == Kind.BLOCK || cue.kind() == Kind.PARRY) {
            boolean parry = cue.kind() == Kind.PARRY;
            world.playLocalSound(point.x, point.y, point.z, parry ? CombatSounds.PARRY.get() : CombatSounds.GUARD.get(), SoundSource.PLAYERS,
                    1, .97f + (cue.sequence() % 4) * .02f, false);
            return;
        }
        if (lastContactSound != null && lastContactSound.age() < .3 && sameContact(lastContactSound.cue, cue)) return;
        lastContactSound = new Pulse(cue, CLOCK.getAsLong(), false);
        float strength = CombatContactWorld.strength(cue);
        boolean own = MC.player != null && cue.actor().equals(MC.player.getUUID());
        var fighter = AnimationRenderer.STATES.get(cue.actor());
        // The blows of a combo climb a little, so that it builds up. A heavy one is deeper and gets its weight below it.
        float climb = own ? Math.min(12, ComboHud.blows()) * .012f : 0, chance = (cue.sequence() % 5 - 2) * .022f;
        world.playLocalSound(point.x, point.y, point.z, CombatSounds.hit(cue.style(), fighter != null && fighter.mode() == fightingarts.StyleMode.AWAKENED),
                SoundSource.PLAYERS, (participant ? 1.15f : .8f) + .45f * strength, 1.03f - .10f * strength + climb + chance, false);
        if (cue.kind() == Kind.HEAVY || cue.kind() == Kind.COUNTER || strength >= .55f)
            world.playLocalSound(point.x, point.y, point.z, CombatSounds.HIT_HEAVY.get(), SoundSource.PLAYERS,
                    (participant ? .95f : .6f) + .55f * strength, 1.05f - .12f * strength + chance, false);
    }

    public static void renderScreen() {
        updateWorld();
        if (replay == null) SlowView.renderScreen();
        if (replay != null) {
            ImpactFrames.render(replay, series, (CLOCK.getAsLong() - framePaintedAt) * 1e-9);
            replay = null;
            sceneFrozen = true;
            return;
        }
        if (!allowed()) {
            frameOffered = true;
            return;
        }
        var profile = CombatPresentationConfig.PROFILE.get();
        if (frameVisible() && enabled()) {
            ImpactFrames.render(frame.cue, series, 0);
            sceneFrozen = ImpactFrames.holding(frame.cue.sequence());
            if (framePaintedAt == 0) framePaintedAt = CLOCK.getAsLong();
            return;
        }
        frameOffered = true;
        Pulse post = optics != null && optics.age() < .24 ? optics : motion;
        if (post != null && post.age() >= 0 && post.age() < .24 && priority(post.cue.kind()) >= 2
                && CombatPresentationConfig.POST_PROCESSING.get() && profile == CombatPresentationConfig.Profile.STANDARD)
            CombatScreenPass.render(post.cue, (float)(1 - post.age() / .24));
    }

    public static boolean beginWorldRender() {
        CombatMix.update();
        sceneFrozen = false;
        replay = frameVisible() && enabled() && ImpactFrames.holding(frame.cue.sequence()) ? frame.cue : null;
        boolean waits = frameVisible() && enabled();
        if (replay != null) CombatCamera.rest();
        else {
            FinalBlow.update(waits);
            CombatCamera.update(waits);
        }
        return replay != null;
    }

    public static boolean isSceneFrozen() {
        return sceneFrozen;
    }

    /** The drawing on the screen, for the tests. */
    public static String plate() {
        return sceneFrozen ? ImpactFrames.plate(series) : "";
    }

    public static com.mojang.blaze3d.pipeline.RenderTarget picture() { return ImpactFrames.picture(); }

    private static void hideHud(RenderGuiEvent.Pre event) {
        if (sceneFrozen && ImpactFrames.covers(series)) event.setCanceled(true);
    }

    /** How far from its place a struck body is drawn. */
    public static Vec3 held(net.minecraft.world.entity.Entity body) {
        float partial = MC.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 falling = FinalBlow.shift(body, partial);
        return falling != null ? falling : ImpactFrames.shift(body, partial);
    }

    private static boolean enabled() {
        return allowed() && CombatPresentationConfig.IMPACT_FRAMES.get()
                && CombatPresentationConfig.PROFILE.get() == CombatPresentationConfig.Profile.STANDARD;
    }

    private static boolean frameVisible() {
        // A slow computer may need longer than that for one picture. The first picture after the blow always counts.
        return frame != null && (framePaintedAt == 0 ? frame.age() < (!frameOffered ? 1.5 : frame.cue.kind() == Kind.SILENCE ? .30 : .18)
                : CLOCK.getAsLong() - framePaintedAt < series.length() * 1e9);
    }

    private static boolean allowed() {
        return MC.player != null && MC.level != null && MC.getCameraEntity() == MC.player && !MC.isPaused()
                && !StyleClient.isCinematic() && !SkillHud.sightActive() && MatterClient.domain() == null
                && CombatPresentationConfig.PROFILE.get() != CombatPresentationConfig.Profile.OFF;
    }

    static double cameraScale() {
        if (!allowed()) return 0;
        double gain = CombatPresentationConfig.PROFILE.get() == CombatPresentationConfig.Profile.REDUCED ? .35 : 1;
        return gain * CombatPresentationConfig.CAMERA.get();
    }

    /** Ticks for which the arm that struck stays in the body it hit. */
    private static double stop(Kind kind) {
        return switch (kind) {
            case CONTACT -> .8;
            case HEAVY, PARRY -> 1.7;
            case COUNTER -> 2.2;
            case BLOCK -> 1.1;
            default -> 0;
        };
    }

    private record Hold(double start, double length) {}
    private static final java.util.Map<java.util.UUID, Hold> HOLDS = new java.util.HashMap<>();

    /**
     * Holds a pose at the moment of a hit and lets it catch up afterwards.
     *
     * @param start when the blow began, so that a slow motion never holds one that came after it
     */
    static double poseTick(java.util.UUID actor, double now, double start) {
        double framed = framedTick(actor, now);
        if (MC.player != null && actor.equals(MC.player.getUUID()) && start < now && FinalBlow.holds(start)) {
            double slow = FinalBlow.shown(now);
            if (slow < framed) return Math.max(slow, start);
        }
        Hold hold = HOLDS.get(actor);
        if (framed != now || hold == null || !allowed()) return framed;
        double elapsed = now - hold.start;
        if (elapsed < 0 || elapsed >= hold.length * 2.54) return now;
        return hold.start + Math.max(0, (elapsed - hold.length) * 1.65);
    }

    private static double framedTick(java.util.UUID actor, double now) {
        return frame != null && frame.own && actor.equals(frame.cue.actor()) && enabled() ? ImpactFrames.shown(now) : now;
    }

    private static double envelope() {
        if (!allowed() || motion == null) return 0;
        double duration = motion == incoming ? .18 + .05 * CombatContactWorld.strength(motion.cue)
                : priority(motion.cue.kind()) >= 2 ? .25 : .14;
        double age = motion.age();
        if (age < 0 || age >= duration) return 0;
        return Math.pow(1 - age / duration, 2) * cameraScale() * (motion.own || motion == incoming ? 1 : .65);
    }

    public static double handRecoil() {
        return envelope() * .045;
    }

    private static void hud(RenderGuiEvent.Post event) {
        if (MC.options.hideGui || MC.player == null || StyleClient.isCinematic()
                || SkillHud.sightActive() || MatterClient.domain() != null) return;
        boolean reactive = allowed();
        boolean marking = marker != null && marker.age() < .22 && (marker.own || reactive);
        boolean open = opening != null && world != null && world.getGameTime() - opening.cue.tick() < opening.cue.value();
        if (!marking && !open && incoming == null) return;
        var gui = event.getGuiGraphics();
        int x = gui.guiWidth() / 2;
        int y = gui.guiHeight() / 2;
        if (reactive && incoming != null && incoming.age() < .30) drawIncoming(gui, x, y);
        if (open) {
            double timeLeft = (opening.cue.value() - (world.getGameTime() - opening.cue.tick())) / opening.cue.value();
            int width = (int)Math.ceil(14 * Math.clamp(timeLeft, 0, 1));
            gui.fill(x - 7, y + 12, x + 7, y + 13, 0x902a2112);
            gui.fill(x - 7, y + 12, x - 7 + width, y + 13, 0xffe2bf6f);
        }
        if (!marking) return;
        int alpha = (int)(255 * Math.min(1, (1 - marker.age() / .22) * 2));
        int rgb = switch (marker.cue.kind()) {
            case BLOCK -> 0x9ce5ff;
            case PARRY -> marker.own ? 0xffdf83 : 0xff875d;
            case COUNTER -> 0xffdf83;
            default -> 0xfff3d5;
        };
        int size = marker.cue.kind() == Kind.COUNTER || marker.cue.kind() == Kind.PARRY
                || marker.cue.pvp() && marker.cue.kind() == Kind.HEAVY ? 5 : 3;
        int color = alpha << 24 | rgb;
        for (int i = 0; i < size; i++) {
            int n = 6 + i;
            gui.fill(x - n, y - n, x - n + 1, y - n + 1, color);
            gui.fill(x + n, y + n, x + n + 1, y + n + 1, color);
            if (marker.cue.kind() != Kind.BLOCK) {
                gui.fill(x - n, y + n, x - n + 1, y + n + 1, color);
                gui.fill(x + n, y - n, x + n + 1, y - n + 1, color);
            }
        }
    }

    private static void drawIncoming(net.minecraft.client.gui.GuiGraphics gui, int x, int y) {
        Vec3 toward = incoming.cue.direction().scale(-1).multiply(1, 0, 1);
        float yaw = MC.gameRenderer.getMainCamera().getYRot();
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        float angle = (float)Math.atan2(toward.dot(right), toward.dot(forward));
        float strength = CombatContactWorld.strength(incoming.cue);
        double time = incoming.age() / .30;
        int alpha = (int)((160 + 80 * strength) * Math.pow(1 - time, 1.45));
        int radius = 23 + (int)(time * 4);
        int width = 4 + Math.round(strength * 3);
        int tint = alpha << 24 | 0xff754b;
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(Axis.ZP.rotation(angle));
        gui.fill(-width, -radius, width + 1, -radius + 2, tint);
        gui.fill(-width - 2, -radius + 2, -width, -radius + 4, tint);
        gui.fill(width + 1, -radius + 2, width + 3, -radius + 4, tint);
        pose.popPose();
    }

    private record Pulse(CombatFeedback.Cue cue, long start, boolean own) {
        double age() { return (CLOCK.getAsLong() - start) * 1e-9; }
    }
}
