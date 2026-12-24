package fightingarts.client;

import fightingarts.CombatPresentationConfig;
import fightingarts.CombatSlide;
import fightingarts.StyleId;
import fightingarts.StyleNetwork;
import fightingarts.StyleState;
import fightingarts.client.fx.CombatFx;
import fightingarts.client.fx.Ramp;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;

/** Bodies that brake over the ground: the motion of the own player, the lean, the scraped floor and the smoke. */
public final class SlideClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final double LEAN = 19;
    private static final Map<Integer, Track> TRACKS = new HashMap<>();
    private static ClientLevel level;
    private static boolean leaning;

    private SlideClient() {}

    static void install() {
        StyleNetwork.clientSlideReceiver = SlideClient::start;
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(SlideClient::tick);
        bus.addListener(EventPriority.LOWEST, SlideClient::input);
        bus.addListener(EventPriority.LOWEST, SlideClient::lean);
        bus.addListener(SlideClient::upright);
        bus.addListener(SlideClient::brace);
    }

    private static void follow() {
        if (MC.level == level) return;
        level = MC.level;
        TRACKS.clear();
    }

    private static void start(CombatSlide.Start start) {
        follow();
        if (level == null || !(level.getEntity(start.entity()) instanceof LivingEntity entity)) return;
        var track = new Track(start, entity);
        TRACKS.put(entity.getId(), track);
        if (entity == MC.player) {
            Vec3 motion = start.direction().scale(start.speed());
            entity.setDeltaMovement(motion.x, start.lift() > 0 ? start.lift() : entity.onGround() ? 0 : Math.min(entity.getDeltaMovement().y, 0), motion.z);
        }
        if (start.speed() >= .24)
            level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, .55f, .82f, false);
    }

    /** A sidestep is a way out of the slide. */
    static void dashed(Entity entity) {
        if (entity != null) TRACKS.remove(entity.getId());
    }

    private static void tick(ClientTickEvent.Post event) {
        follow();
        if (level == null || MC.isPaused() || TRACKS.isEmpty()) return;
        TRACKS.values().removeIf(track -> !track.advance());
    }

    private static void input(MovementInputUpdateEvent event) {
        if (event.getEntity() != MC.player) return;
        Track track = TRACKS.get(MC.player.getId());
        if (track == null) return;
        var player = MC.player;
        if (player.getAbilities().flying || player.isPassenger() || player.isInWater() || player.isFallFlying()) {
            TRACKS.remove(player.getId());
            return;
        }
        var input = event.getInput();
        if (!track.grounded) {
            input.forwardImpulse *= .2f;
            input.leftImpulse *= .2f;
            return;
        }
        if (track.age >= track.ticks) return;
        if (input.jumping && track.age >= 3) {
            TRACKS.remove(player.getId());
            return;
        }
        // The feet get their grip back little by little.
        float control = (float) Math.pow(track.age / (double) track.ticks, 1.5);
        input.forwardImpulse *= control;
        input.leftImpulse *= control;
        input.jumping = false;
        Vec3 motion = track.start.direction().scale(track.speed * CombatSlide.grip(track.age, track.ticks));
        player.setDeltaMovement(motion.x, player.getDeltaMovement().y, motion.z);
    }

    /** Closes the last step of a blow, so that a combo does not fall short by half a block. */
    static void stepIn(StyleState before, StyleState now) {
        if (MC.player == null || now.combo() == 0 || before != null && before.comboStart() == now.comboStart()
                || !now.phase().equals("ACTIVE") || now.style() == StyleId.HIGHWOOD || now.style() == StyleId.MATERIA
                || !MC.player.onGround() || MC.player.isPassenger() || TRACKS.containsKey(MC.player.getId())
                || MC.options.keyDown.isDown()) return;
        Vec3 look = Vec3.directionFromRotation(0, MC.player.getYRot()), at = MC.player.position();
        double nearest = 4.4;
        for (var target : MC.level.getEntitiesOfClass(LivingEntity.class, MC.player.getBoundingBox().inflate(4.4, 1.5, 4.4),
                entity -> entity != MC.player && entity.isAlive() && !entity.isInvisible())) {
            Vec3 way = target.position().subtract(at).multiply(1, 0, 1);
            double far = way.length() - target.getBbWidth() / 2;
            if (far < nearest && way.normalize().dot(look) > .86) nearest = far;
        }
        if (nearest >= 4.4 || nearest <= 1.7) return;
        Vec3 step = look.scale(Math.min(.42, (nearest - 1.5) * .22));
        MC.player.setDeltaMovement(MC.player.getDeltaMovement().add(step.x, 0, step.z));
    }

    /** The head follows the body for a moment, so that the brake is felt in first person too. */
    private static void brace(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        Track track = TRACKS.isEmpty() || MC.player == null || MC.getCameraEntity() != MC.player ? null : TRACKS.get(MC.player.getId());
        if (track == null) return;
        double k = weight(track, event.getPartialTick()) * MC.options.damageTiltStrength().get()
                * (CombatPresentationConfig.PROFILE.get() == CombatPresentationConfig.Profile.OFF ? 0 : CombatPresentationConfig.CAMERA.get());
        Vec3 way = track.start.direction(), look = Vec3.directionFromRotation(0, event.getYaw());
        event.setPitch((float) (event.getPitch() - way.dot(look) * 2.6 * k));
        event.setRoll((float) (event.getRoll() + way.dot(new Vec3(look.z, 0, -look.x)) * 3.2 * k));
    }

    // ---------------------------------------------------------------- the body

    private static double weight(Track track, double partial) {
        if (!track.grounded) return .55 * Math.min(1, track.life + partial);
        double age = track.age + partial;
        return Math.min(1, age / 1.4) * Math.pow(Math.clamp(1 - (age - 1) / (track.ticks + 1), 0, 1), .8) * Math.min(1, track.speed / .3);
    }

    /** The feet slip away and the chest stays over the clash. */
    private static void lean(RenderLivingEvent.Pre<?, ?> event) {
        leaning = false;
        Track track = TRACKS.isEmpty() ? null : TRACKS.get(event.getEntity().getId());
        if (track == null) return;
        double k = weight(track, event.getPartialTick());
        if (k <= .01) return;
        leaning = true;
        // In the air the body is thrown onto its back, on the ground it braces.
        double angle = Math.toRadians(track.grounded ? -LEAN * k : LEAN * 1.2 * k);
        var pose = event.getPoseStack();
        pose.pushPose();
        Vec3 way = track.start.direction();
        pose.mulPose(new Quaternionf().rotateAxis((float) angle, (float) way.z, 0, (float) -way.x));
    }

    private static void upright(RenderLivingEvent.Post<?, ?> event) {
        if (!leaning) return;
        leaning = false;
        event.getPoseStack().popPose();
    }

    /** One foot in front brakes, the other one drags behind. */
    public static void pose(PlayerModel<?> model, AbstractClientPlayer player, float partial) {
        Track track = TRACKS.isEmpty() ? null : TRACKS.get(player.getId());
        if (track == null || !track.grounded) return;
        float k = (float) weight(track, partial);
        if (k <= .01f) return;
        Vec3 facing = Vec3.directionFromRotation(0, Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot));
        float back = (float) -track.start.direction().dot(facing);
        float across = (float) track.start.direction().dot(new Vec3(facing.z, 0, -facing.x));
        boolean left = (track.seed & 1) == 0;
        var front = left ? model.leftLeg : model.rightLeg;
        var rear = left ? model.rightLeg : model.leftLeg;
        front.xRot = Mth.lerp(k, front.xRot, -.78f * back);
        rear.xRot = Mth.lerp(k, rear.xRot, .62f * back);
        model.leftLeg.zRot = Mth.lerp(k, model.leftLeg.zRot, -.20f + .30f * across);
        model.rightLeg.zRot = Mth.lerp(k, model.rightLeg.zRot, .20f + .30f * across);
        front.yRot = Mth.lerp(k, front.yRot, left ? -.25f : .25f);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }

    private static final class Track {
        final CombatSlide.Start start;
        final LivingEntity entity;
        final long seed;
        double speed;
        boolean grounded;
        int ticks, age, life;
        Vec3 last;

        Track(CombatSlide.Start start, LivingEntity entity) {
            this.start = start;
            this.entity = entity;
            this.seed = start.tick() * 31 + start.entity();
            this.speed = start.speed();
            this.grounded = start.lift() <= 0;
            this.ticks = CombatSlide.ticks(speed);
            this.last = entity.position();
        }

        boolean advance() {
            if (entity.isRemoved() || !entity.isAlive() || entity.level() != level || ++life > 60) return false;
            Vec3 now = entity.position();
            if (!grounded) {
                last = now;
                if (life < 3 || !entity.onGround()) return true;
                grounded = true;
                Vec3 floor = now;
                double hard = Math.clamp((speed - .3) * 1.6, .15, .6), light = FxStage.light(floor);
                speed *= CombatSlide.LANDING;
                ticks = CombatSlide.ticks(speed);
                FxStage.play(floor, CombatFx.LANDING, (p, t) -> CombatFx.landing(p, floor, hard, Ramp.AIR, light, t, seed));
                return true;
            }
            double moved = now.subtract(last).horizontalDistance();
            if (moved > .025 && moved < 1.5 && entity.onGround()) scrape(last, now, age);
            last = now;
            // Creatures and other players arrive a little after the news of the push.
            return ++age <= ticks + (entity == MC.player ? 1 : 4);
        }

        private void scrape(Vec3 from, Vec3 to, int step) {
            double heat = Math.clamp(speed * 2.1 * CombatSlide.grip(Math.min(step, ticks - 1), ticks), .1, 1), light = FxStage.light(to);
            long own = seed * 17 + step;
            FxStage.play(to, CombatFx.SKID, (p, t) -> CombatFx.skid(p, from, to, heat, Ramp.AIR, light, t, own));
            if (step % 2 != 0 || speed < .24) return;
            var floor = level.getBlockState(net.minecraft.core.BlockPos.containing(to.x, to.y - .2, to.z));
            if (floor.isAir()) return;
            var sound = floor.getSoundType();
            level.playLocalSound(to.x, to.y, to.z, sound.getBreakSound(), SoundSource.PLAYERS, (float) (.12 + .38 * heat), .55f + .05f * step, false);
        }
    }
}
