package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.MatterAnimationTiming;
import fightingarts.MatterNetwork;
import fightingarts.StyleId;
import fightingarts.client.fx.MatterFx;
import fightingarts.client.fx.Pen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

final class MatterVisuals {
    private static final Minecraft MC = Minecraft.getInstance();
    static final double CUFF_LINK_WIDTH = .037;
    private static final double CHAIN_WIDTH = .064;
    private static final double LINK_LENGTH = .234;
    private static final ResourceLocation CHAIN = ResourceLocation.withDefaultNamespace("textures/block/chain.png");
    private static final List<MatterNetwork.Effect> EFFECTS = new ArrayList<>();
    private static final List<EyeEmitter> EYES = new ArrayList<>();
    private static Vec3 privateMark;
    private static final AwakeningAtmosphere.Profile LIGHT = new AwakeningAtmosphere.Profile(new Vec3(1, .99, 1), 30, 12);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int WHITE = 0xffffff;

    private MatterVisuals() {}

    static void clear() { EFFECTS.clear(); THROWN.clear(); clearEyes(); privateMark = null; MatterDissolve.clear(); MatterChainPhysics.clear(); }

    private static void clearEyes() {
        EYES.clear();
        MatterEyesMaterial.clearEmitters();
    }

    static void clearMark() { privateMark = null; }

    static void receive(MatterNetwork.Effect effect) {
        if (MC.level == null) return;
        switch (effect.visual()) {
            case MARK -> { privateMark = effect.point(); return; }
            case CLEAR_MARK -> { privateMark = null; return; }
            case CUT_CEREMONY, MATTER_CEREMONY -> { MatterCinematic.receive(effect); return; }
            default -> {}
        }
        if (effect.visual() == MatterNetwork.Visual.REBUILD || effect.visual() == MatterNetwork.Visual.REBUILD_CANCEL) {
            MatterRebuildEffects.flow(effect);
            return;
        }
        if (EFFECTS.size() >= 320) EFFECTS.removeFirst();
        EFFECTS.add(effect);
        start(effect);
    }

    private static long fullBolt = -100;

    /** Drawings that run on their own once they started. */
    private static void start(MatterNetwork.Effect effect) {
        Vec3 at = effect.point(), end = effect.end();
        double size = effect.size(), life = effect.duration(), light = FxStage.light(at);
        long seed = effect.start() * 31 + effect.owner() * 7L + (long) (at.x * 13 + at.z * 29);
        Vec3 ahead = end.subtract(at).lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : end.subtract(at);
        switch (effect.visual()) {
            case SLASH, STRAIGHT_SLASH -> {
                boolean straight = effect.visual() == MatterNetwork.Visual.STRAIGHT_SLASH;
                Vec3 side = Pen.side(ahead), high = ahead.normalize().cross(side);
                Vec3 across = straight ? side : side.scale(.79).add(high.scale(.61)).normalize();
                boolean own = MC.player != null && effect.owner() == MC.player.getId();
                FxStage.play(at, life, (p, t) -> {
                    Vec3 now = at.lerp(end, Math.min(1, t));
                    // The cut leaves the hand of the fighter who looks through his own eyes.
                    double near = own && SkillEffects.firstPerson() ? 1 - AttackHotbar.ease((now.distanceTo(p.eye) - .5) / 1.6) : 0;
                    MatterFx.blade(p, now, ahead, across, size * .5, straight ? .22 : .55, Math.max(near, .25 * t + .20 * Math.max(0, t - 1)), seed);
                });
            }
            case CROSS -> FxStage.play(at, 25, (p, t) -> MatterFx.cross(p, at, ahead, size, t, life, seed));
            case BOLT -> {
                FxStage.play(at, 10, (p, t) -> MatterFx.lightning(p, at, end, size, 1, t, 10, seed));
                FxStage.play(at, 10, (p, t) -> MatterFx.spark(p, at, 1.4, t, 10, seed));
            }
            case LIGHTNING -> {
                double wide = size > 0 ? size : .72;
                StyleBolts.expect(at);
                // Rows of lightning strike every tick. A full bolt opens each beat, thin ones keep the row going.
                boolean near = SkillEffects.firstPerson() && MC.player != null && at.distanceToSqr(MC.player.position()) < 9;
                if (near || Math.abs(effect.start() - fullBolt) < 4) {
                    Vec3 top = at.add(Pen.polar(seed, 1.2, 9 + Math.floorMod(seed, 5)));
                    FxStage.play(at, 8, (p, t) -> MatterFx.lightning(p, top, at, wide * (near ? .20 : .55), 1, t, 8, seed));
                    FxStage.play(at, 14, (p, t) -> MatterFx.impact(p, at, .55, light, t, seed));
                    return;
                }
                fullBolt = effect.start();
                FxStage.play(at, 12, (p, t) -> {
                    double slim = wide * (SkillEffects.firstPerson() ? Math.clamp(at.distanceTo(p.eye) / 9, .3, 1) : 1);
                    MatterFx.lightning(p, end, at, slim * 1.25, 2, t, 12, seed);
                    for (int i = 0; i < 2; i++) {
                        Vec3 stray = at.add(Pen.polar(seed + i * 2.6, 2.4 + i, 0));
                        MatterFx.lightning(p, at.lerp(end, .55 - .2 * i), stray, slim * .6, 1, t * 1.5, 12, seed + 7 + i);
                    }
                });
                FxStage.play(at, 18, (p, t) -> MatterFx.impact(p, at, 1.3, light, t, seed));
            }
            case SPARK -> FxStage.play(at, Math.max(8, life), (p, t) -> MatterFx.spark(p, at, size, t, life, seed));
            case HAND -> FxStage.play(at, 27, (p, t) -> MatterFx.hand(p, at, size, light, t, seed));
            case FIRE -> FxStage.play(at, life, (p, t) -> MatterFx.fire(p, at, size, t, life, seed));
            case ANGEL, AWAKEN, MATTER_AWAKEN -> FxStage.play(at, life, (p, t) -> MatterFx.ascend(p, at, size,
                    effect.visual() == MatterNetwork.Visual.ANGEL, light, t, life, seed));
            case GROUND_CUT -> FxStage.play(at, 18, (p, t) -> MatterFx.groundCut(p, at, ahead, size, light, t, life, seed));
            default -> {}
        }
    }

    /** What follows a fighter: spinning chains, thrown blades, motes, marks and the mist of the domain. */
    static void paint(Pen p, float partial) {
        for (var effect : EFFECTS) {
            if (effect.visual() != MatterNetwork.Visual.ANGEL_CHARGE) continue;
            var caster = MC.level.getEntity(effect.owner());
            if (caster == null || caster.isInvisible() || !MatterClient.visibleInDomain(effect.owner())
                    || caster == MC.player && SkillEffects.firstPerson()) continue;
            double age = p.now - effect.start();
            MatterFx.gather(p, caster.getPosition(partial).add(0, .95, 0), MatterCinematic.chargePower(age), age);
        }
        for (var player : MC.level.players()) {
            if (player.distanceToSqr(p.eye) > 48 * 48 || player.isInvisible() || !MatterClient.visibleInDomain(player.getId())) continue;
            var style = AnimationRenderer.STATES.get(player.getUUID());
            var state = MatterClient.status(player.getUUID());
            if (style == null || style.style() != StyleId.MATERIA || state == null) continue;
            Vec3 feet = player.getPosition(partial);
            double tail = MatterClient.spinTail(player.getUUID(), p.now);
            if (state.action() == 3 || tail > .003) {
                double age = MatterClient.spinAge(player.getUUID(), p.now), strength = state.action() == 3 ? 1 : tail;
                MatterFx.spin(p, feet.add(0, .78, 0), fightingarts.MatterSpin.angle(age),
                        fightingarts.MatterSpin.extend(age) * (.32 + .68 * strength), AttackHotbar.ease(age / 6) * strength,
                        FxStage.light(feet), age);
            }
            if (state.has(MatterNetwork.MATTER) && style.phase().equals("ACTIVE") && !(player == MC.player && SkillEffects.firstPerson()))
                MatterFx.motes(p, feet.add(0, .75, 0), p.now, player.getId());
        }
        for (var blade : THROWN) MatterFx.thrown(p, blade.at, blade.travel, p.now, blade.hand);
        THROWN.clear();
        Vec3 aimMark = MatterClient.markAim();
        if (aimMark != null) MatterFx.mark(p, aimMark, .6, p.now);
        if (privateMark != null && privateMark.distanceToSqr(p.eye) < 55 * 55) MatterFx.mark(p, privateMark, 1, p.now);
        var view = MatterClient.domain();
        if (view != null && MatterClient.blackSky() && MC.level.getEntity(view.target()) instanceof net.minecraft.world.entity.Entity target)
            MatterFx.mist(p, target.getPosition(partial).multiply(1, 0, 1).add(0, 1.02, 0), p.now);
    }

    private record Thrown(Vec3 at, Vec3 travel, int hand) {}

    private static final List<Thrown> THROWN = new ArrayList<>();

    static AwakeningAtmosphere.Sample atmosphere(Vec3 viewer, float partial) {
        if (MC.level == null) return AwakeningAtmosphere.Sample.brighten(0);
        double now = MC.level.getGameTime() + partial;
        double amount = 0;
        for (var effect : EFFECTS) {
            if (switch (effect.visual()) {
                case AWAKEN, MATTER_AWAKEN, ANGEL, ANGEL_CHARGE -> false;
                default -> true;
            }) continue;
            double age = now - effect.start();
            if (age < 0 || age >= effect.duration()) continue;
            double phase = Math.min(1, Math.min(age / 3, (effect.duration() - age) / 20));
            amount = Math.max(amount, LIGHT.influence(viewer.distanceTo(effect.point())) * phase
                    * (effect.visual() == MatterNetwork.Visual.ANGEL_CHARGE ? 1
                    : effect.visual() == MatterNetwork.Visual.ANGEL ? .68 : .48));
        }
        return AwakeningAtmosphere.Sample.brighten(amount);
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            MatterEyesMaterial.beginEmitters();
            return;
        }
        ShaderFrame.draw(event, MatterVisuals::drawWorld);
    }

    private static void drawWorld(RenderLevelStageEvent event) {
        if (MC.level == null || MC.player == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = MC.level.getGameTime() + partial;
        var camera = event.getCamera();
        MatterWeaponRig.worldProjection(event.getProjectionMatrix(), event.getModelViewMatrix());
        Vec3 eye = camera.getPosition();
        Vec3 right = new Vec3(camera.rotation().transform(new Vector3f(1, 0, 0)));
        Vec3 up = new Vec3(camera.rotation().transform(new Vector3f(0, 1, 0)));
        PoseStack pose = event.getPoseStack();
        var buffers = MC.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        EFFECTS.removeIf(effect -> now - effect.start() > effect.duration());
        MatterChainPhysics.discardStale(now);
        for (var effect : EFFECTS) {
            double age = now - effect.start();
            if (age >= 0 && effect.point().distanceToSqr(eye) < 100 * 100)
                draw(pose, buffers, effect, age, eye, partial);
        }
        for (var player : MC.level.players()) {
            if (player.distanceToSqr(eye) > 48 * 48 || player.isInvisible()
                    || !MatterClient.visibleInDomain(player.getId())) continue;
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.MATERIA || style.swords().size() < 2
                    || style.swords().get(0).isEmpty() || style.swords().get(1).isEmpty()) continue;
            equipment(pose, buffers, player, style, partial, now, eye);
            var state = MatterClient.status(player.getUUID());
            if (state != null && state.has(MatterNetwork.ANGEL)) {
                double age = now - (state.flightEnd() - MatterAnimationTiming.ANGEL_FORM_TICKS);
                MatterBirds.luminous(pose, buffers, player.getPosition(partial).add(0, .45, 0),
                        eye, player.getId(), age, MatterAnimationTiming.ANGEL_FORM_TICKS);
            }
        }
        MobPresentation.each((mob,frame) -> {
            if (mob.isInvisible() || mob.distanceToSqr(eye)>64*64 || !MatterClient.visibleInDomain(mob.getId())) return;
            Vec3 ahead=Vec3.directionFromRotation(0,mob.yBodyRot);
            Vec3 across=ahead.cross(new Vec3(0,1,0));
            for(int i=0;i<2;i++) {
                Vec3 at=i==0 ? frame.right() : frame.left();
                if (at==null) continue;
                Vec3 old=MobPresentation.prior(mob,frame,i);
                Vec3 velocity=old==null ? ahead : at.subtract(old);
                if (velocity.lengthSqr()<1e-6) velocity=ahead;
                if (old!=null) at=old.lerp(at,partial);
                if (frame.style()==StyleId.ESGRIMA) {
                    EsgrimaModel.away(pose,buffers,MobWeapons.fencing(mob),at,velocity.normalize(),0,(now-frame.start())*.34);
                } else if (frame.style()==StyleId.MATERIA) {
                    Vec3 end=flyingBlade(pose,buffers,mob,at,velocity,i,now,eye,false,frame.action().equals("giro"),partial);
                    Vec3 wrist=mob.getPosition(partial).add(0,mob.getBbHeight()*.56,0).add(across.scale(i==0?.34:-.34));
                    heldChain(pose,buffers,wrist,end,ahead,.13);
                }
            }
        });
        MatterCinematic.render(pose, buffers, eye, right, up, partial);
        MatterDissolve.render(pose, buffers, now, eye);
        MatterRebuildEffects.render(pose, buffers, eye, event.getFrustum(), (ShaderFrame.active() ? null : event.getLevelRenderer().getParticlesTarget()), now);
        domain(event, pose, buffers, now, partial, eye, right, up);
        buffers.endBatch();
        try {
            lightMask(event, pose, buffers, eye, right, up);
        } finally {
            EYES.clear();
        }
        pose.popPose();
    }

    private static void lightMask(RenderLevelStageEvent event, PoseStack pose, MultiBufferSource.BufferSource buffers,
                                  Vec3 eye, Vec3 right, Vec3 up) {
        if (EYES.isEmpty()) return;
        var main = MC.getMainRenderTarget();
        var particles = (ShaderFrame.active() ? null : event.getLevelRenderer().getParticlesTarget());
        var output = particles == null ? main : particles;
        try {
            if (!MatterBloom.bindMask(main)) return;
            var eyeLight = EnxadaMesh.layer(buffers, MatterClient.texture("white"));
            for (EyeEmitter emitter : EYES) {
                Vec3 center = emitter.center.add(eye);
                Vec3 view = eye.subtract(center).normalize();
                float alpha = emitter.power * (float)AttackHotbar.ease(emitter.forward.dot(view) * 1.8) * .75f;
                if (alpha > .005f)
                    eyeHalo(pose, eyeLight, center.add(view.scale(.029)), right, up, .172, .103, alpha);
            }
            buffers.endBatch();
        } finally {
            output.bindWrite(false);
        }
    }

    static void emitEye(PoseStack pose, Vec3 local, float power) {
        if (ShaderFrame.shadow() || EYES.size() >= 48) return;
        var matrix = pose.last().pose();
        Vec3 center = new Vec3(matrix.transformPosition(local.toVector3f()));
        if (center.lengthSqr() > 28 * 28) return;
        Vec3 front = new Vec3(matrix.transformDirection(new Vector3f(0, 0, -1))).normalize();
        EYES.add(new EyeEmitter(center, front, power));
    }

    private static void eyeHalo(PoseStack pose, VertexConsumer out, Vec3 center, Vec3 right, Vec3 up,
                                double width, double height, float alpha) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.TAU / 16, b = (i + 1) * Math.TAU / 16;
            Vec3 first = right.scale(width * Math.cos(a)).add(up.scale(height * Math.sin(a)));
            Vec3 next = right.scale(width * Math.cos(b)).add(up.scale(height * Math.sin(b)));
            EnxadaMesh.vertex(pose, out, center, .5f, .5f, alpha, WHITE);
            EnxadaMesh.vertex(pose, out, center.add(first), .5f, .5f, 0, WHITE);
            EnxadaMesh.vertex(pose, out, center.add(next), .5f, .5f, 0, WHITE);
            EnxadaMesh.vertex(pose, out, center, .5f, .5f, alpha, WHITE);
        }
    }

    private record EyeEmitter(Vec3 center, Vec3 forward, float power) {}

    private static void draw(PoseStack pose, MultiBufferSource buffers, MatterNetwork.Effect effect,
                             double age, Vec3 eye, float partial) {
        Vec3 point = effect.point(), end = effect.end();
        double size = effect.size();
        double life = Math.clamp(age / effect.duration(), 0, 1);
        float fade = (float)(1 - life);
        switch (effect.visual()) {
            case HAND -> {
                double rise = AttackHotbar.ease(age / 6);
                var caster = MC.level.getEntity(effect.owner());
                Vec3 facing = caster == null ? end.subtract(point) : caster.position().subtract(point);
                Vec3 root = point.lerp(end, Math.clamp((age - 6) / 12, 0, 1) * .26)
                        .add(0, (rise - 1) * size * .9, 0);
                double curl = .65 * Math.sin(Math.PI * Math.clamp(age / 12, 0, 1));
                sculptedHand(pose, buffers, root, facing, size * .85, curl, 1, (float)Math.min(1, fade * 2));
            }
            case MATTER_AWAKEN -> {
                var owner = MC.level.getEntity(effect.owner());
                MatterBirds.luminous(pose, buffers, owner == null ? point : owner.getPosition(partial), eye, effect.owner(), age, effect.duration());
            }
            case IRON_ENTRY -> MatterBirds.entry(pose, buffers, effect, age, eye);
            default -> {}
        }
    }

    static void lightningShake(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        if (MC.player == null || MC.level == null || MatterClient.domainLocked()) return;
        double tick = MC.level.getGameTime() + event.getPartialTick();
        double amount = 0;
        for (var cue : EFFECTS) {
            if (cue.visual() != MatterNetwork.Visual.LIGHTNING) continue;
            double age = tick - cue.start();
            if (age < 0 || age > 5) continue;
            double distance = cue.point().distanceTo(MC.player.getEyePosition());
            amount = Math.max(amount, (1 - age / 5) * Math.clamp(1 - distance / 24, 0, 1));
        }
        float shake = (float)(amount * MC.options.damageTiltStrength().get());
        event.setPitch(event.getPitch() + (float)Math.sin(tick * 2.58) * shake * 1.7f);
        event.setRoll(event.getRoll() + (float)Math.sin(tick * 3.46) * shake * 1.1f);
    }

    static void lightning(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, Vec3 eye,
                          long seed, float alpha, double width) {
        Vec3 axis = to.subtract(from);
        if (axis.lengthSqr() < .01 || alpha <= .015f) return;
        Vec3 side = SkillMesh.facingSide(axis, eye.subtract(from));
        Vec3 cross = axis.normalize().cross(side);
        int count = Math.clamp((int)(axis.length() * 2), 3, 15);
        var out = EnxadaMesh.layer(buffers, MatterClient.texture("white"));
        Vec3 previous = from;
        double previousWidth = boltWidth(from, eye, width, 0);
        for (int i = 1; i <= count; i++) {
            float t = i / (float)count;
            double bend = Math.sin(t * Math.PI) * Math.min(1.15, axis.length() * .095);
            Vec3 p = from.lerp(to, t).add(side.scale(Math.sin(seed * 1.71 + i * 2.77) * bend))
                    .add(cross.scale(Math.cos(seed + i * 3.03) * bend));
            double nextWidth = boltWidth(p, eye, width, t);
            boltSegment(pose, out, previous, p, side, previousWidth * 2.7, nextWidth * 2.7, alpha * .18f, 0x91baff);
            boltSegment(pose, out, previous, p, side, previousWidth * 1.62, nextWidth * 1.62, alpha * .46f, 0xc3dcff);
            boltSegment(pose, out, previous, p, side, previousWidth, nextWidth, alpha, WHITE);
            previous = p;
            previousWidth = nextWidth;
        }
    }

    private static double boltWidth(Vec3 point, Vec3 eye, double width, double t) {
        double proximity = .23 + .77 * AttackHotbar.ease((point.distanceTo(eye) - .85) / 3.1);
        return width * proximity * (.085 + .13 * Math.sin(t * Math.PI));
    }

    private static void boltSegment(PoseStack pose, VertexConsumer out, Vec3 start, Vec3 end, Vec3 side,
                                    double firstWidth, double lastWidth, float alpha, int color) {
        Vec3 a = side.scale(firstWidth), b = side.scale(lastWidth);
        EnxadaMesh.quad(pose, out, start.subtract(a), start.add(a), end.add(b), end.subtract(b), alpha, color);
    }

    private static void sprite(PoseStack pose, MultiBufferSource buffers, String texture, Vec3 center,
                               Vec3 horizontal, Vec3 vertical, double width, double height, float alpha, int tint) {
        if (alpha <= .005f) return;
        SkillMesh.sprite(pose, buffers, MatterClient.texture(texture), center,
                horizontal.scale(width * .5), vertical.scale(height * .5), alpha, tint);
    }

    static void wings(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                      PlayerModel<AbstractClientPlayer> model, MatterNetwork.Status status, double now, double spread) {
        boolean angel = status.has(MatterNetwork.ANGEL);
        var style = AnimationRenderer.STATES.get(player.getUUID());
        double sceneAge = (now - style.phaseStart()) / 20;
        double flight = style.phase().equals(fightingarts.StyleService.AWAKENING)
                ? AttackHotbar.ease((sceneAge - 4.60) / .72) * (1 - AttackHotbar.ease((sceneAge - 12.73) / 1.45))
                : MatterPunchy.usesFlight(player) ? 1 : 0;
        boolean detail = player.distanceToSqr(MC.gameRenderer.getMainCamera().getPosition()) < 20 * 20;
        MatterCloudPass.begin(player);
        MatterLightMesh.beginModel();
        try {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            int pairs = angel ? 3 : 1;
            for (int i = 0; i < pairs; i++) {
                for (int sign : new int[]{-1, 1}) {
                    pose.pushPose();
                    pose.translate(sign * .13, .17 + i * .13, .16 + i * .055);
                    double flap = (1 - flight) * 6 * Math.sin(now * .115 + i * .92)
                            + flight * 37 * Math.sin(now * .48 + i * .92);
                    pose.mulPose(Axis.YP.rotationDegrees((float)(sign * (-11 + flap))));
                    pose.mulPose(Axis.ZP.rotationDegrees(sign * (-8 + i * 35)));
                    pose.scale((float)spread, (float)(.4 + .6 * spread), (float)spread);
                    double reach = (angel ? 1.94 : 1.69) - i * .22;
                    MatterAngelModel.wing(pose, buffers, sign, reach, angel, detail, now);
                    pose.popPose();
                }
            }
            pose.popPose();
            if (angel) {
                MatterAngelModel.guardian(pose, buffers, model, now, detail);
                return;
            }
        } finally {
            MatterLightMesh.endModel();
            MatterCloudPass.end();
        }
    }

    static int chainArm(int blade, int action, boolean ownHands) {
        return ownHands || action == 1 || action == 2 || action == 3 || action == 4 || action == 7 ? blade : 1 - blade;
    }

    static void heldChain(PoseStack pose, MultiBufferSource buffers, Vec3 wrist, Vec3 pommel, Vec3 ahead, double sag) {
        var nodes = new Vec3[15];
        for (int i = 0; i < nodes.length; i++) {
            double t = i / (double)(nodes.length - 1);
            double slack = 4 * t * (1 - t);
            nodes[i] = wrist.lerp(pommel, t).add(0, -sag * slack, 0).add(ahead.scale(.34 * slack));
        }
        chain(pose, buffers, nodes, CHAIN_WIDTH);
    }

    private static void equipment(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                                  fightingarts.StyleState style, float partial, double now, Vec3 eye) {
        Vec3 base = player.getPosition(partial);
        Vec3 ahead = Vec3.directionFromRotation(0, player.yBodyRotO + (player.yBodyRot - player.yBodyRotO) * partial);
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
        boolean firstPerson = player == MC.player && MC.options.getCameraType().isFirstPerson();
        var anchors = MatterWeaponRig.anchors(player.getUUID(), now);
        var status = MatterClient.status(player.getUUID());
        int action = status == null ? 0 : status.action();
        double age = MatterAnimation.age(player, style, partial);
        boolean drawn = fightingarts.MatterAnimationTiming.drawn(style, age);
        boolean matter = MatterAnimation.matter(player);
        Vec3[] extensions = {MatterClient.blade(player.getUUID(), 0, partial), MatterClient.blade(player.getUUID(), 1, partial)};
        boolean[] cinematics = {
                fightingarts.MatterAnimationTiming.cinematicBlade(style.phase(), matter, false, age),
                fightingarts.MatterAnimationTiming.cinematicBlade(style.phase(), matter, true, age)
        };
        boolean ownHands = extensions[0] != null || extensions[1] != null || cinematics[0] || cinematics[1];
        for (int blade = 0; blade < 2; blade++) {
            Vec3 extension = extensions[blade];
            boolean detached = extension != null || cinematics[blade];
            int arm = chainArm(blade, action, ownHands);
            int sideSign = arm == 0 ? 1 : -1;
            Vec3 pommel = anchors == null ? null : anchors.pommels()[blade];
            if (extension != null) {
                boolean pinned = status != null && status.pinned(blade);
                pommel = flyingBlade(pose, buffers, player, extension, ahead, blade, now, eye, pinned, action == 3, partial);
            }
            if (firstPerson && extension == null || pommel == null) continue;
            Vec3 wrist;
            if (firstPerson) {
                var camera = MC.gameRenderer.getMainCamera();
                wrist = MatterWeaponRig.firstPersonWrist(arm, camera);
                if (wrist == null) wrist = eye.add(new Vec3(camera.getLeftVector()).scale(-sideSign * .51))
                        .add(new Vec3(camera.getLookVector()).scale(.63)).subtract(new Vec3(camera.getUpVector()).scale(.47));
            } else if (anchors != null) {
                Vec3[] wrap = anchors.cuffs()[arm];
                chain(pose, buffers, wrap, CUFF_LINK_WIDTH);
                wrist = wrap[wrap.length - 1];
            } else wrist = base.add(0, .96, 0).add(side.scale(sideSign * .39));
            if (!detached) {
                Vec3[] links = MatterChainPhysics.held(player.getUUID(), blade, wrist, pommel, base, ahead,
                        player.getBbHeight(), now, !drawn);
                chain(pose, buffers, links, CHAIN_WIDTH);
                continue;
            }
            double length = wrist.distanceTo(pommel);
            var hook = status == null ? null : status.hook(blade);
            double open = hook == null ? .9 : Math.max(0, hook.length() - length);
            double sag = Math.clamp(.12 * length + .20 * open, .09, .64);
            if (hook != null) sag = fightingarts.MatterGrapple.sag(length, hook.length());
            if (action == 3) sag = .08;
            Vec3[] segments = new Vec3[Math.clamp((int)(length * 5), 7, 128) + 1];
            for (int j = 0; j < segments.length; j++) {
                double t = j / (double)(segments.length - 1);
                double arc = 4 * t * (1 - t);
                double trailing = hook == null ? .048 * Math.sin(now * .31 - t * 11) * Math.min(1, open) : 0;
                segments[j] = fightingarts.MatterGrapple.point(wrist, pommel, sag, t)
                        .add(ahead.scale(arc * trailing));
                if (!firstPerson && j > 0 && j < segments.length - 1)
                    segments[j] = MatterChainPhysics.clearBody(segments[j], base, ahead, player.getBbHeight(), false);
            }
            if (firstPerson) {
                // The short link next to the wrist is drawn with the actual hand transform and projection.
                int join = Math.min(3, segments.length - 2);
                MatterWeaponRig.firstPersonChainJoin(arm, segments[join]);
                chain(pose, buffers, java.util.Arrays.copyOfRange(segments, join, segments.length), CHAIN_WIDTH);
            } else {
                chain(pose, buffers, segments, CHAIN_WIDTH);
            }
        }
    }

    static void chain(PoseStack pose, MultiBufferSource buffers, Vec3[] nodes, double width) {
        double texturePhase = 0;
        for (int i = 1; i < nodes.length; i++) {
            double distance = nodes[i - 1].distanceTo(nodes[i]);
            chainLink(pose, buffers, nodes[i - 1], nodes[i], texturePhase, texturePhase + distance / LINK_LENGTH, width);
            texturePhase += distance / LINK_LENGTH;
        }
    }

    private static void chainLink(PoseStack pose, MultiBufferSource buffers, Vec3 a, Vec3 b, double from, double to, double width) {
        Vec3 tangent = b.subtract(a).normalize();
        if (tangent.lengthSqr() < .0001) return;
        Vec3 across = tangent.cross(Math.abs(tangent.y) > .95 ? new Vec3(1, 0, 0) : UP).normalize().scale(width);
        Vec3 depth = tangent.cross(across);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(CHAIN));
        for (Vec3 side : new Vec3[]{across, depth}) {
            chainVertex(pose, out, a.subtract(side), 0, (float)from);
            chainVertex(pose, out, a.add(side), 1, (float)from);
            chainVertex(pose, out, b.add(side), 1, (float)to);
            chainVertex(pose, out, b.subtract(side), 0, (float)to);
        }
    }

    private static void chainVertex(PoseStack pose, VertexConsumer out, Vec3 p, float u, float v) {
        out.addVertex(pose.last(), (float)p.x, (float)p.y, (float)p.z).setColor(226, 231, 243, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0x00d000b0).setNormal(pose.last(), 0, 1, 0);
    }

    private static Vec3 flyingBlade(PoseStack pose, MultiBufferSource buffers, net.minecraft.world.entity.LivingEntity player, Vec3 position,
                                    Vec3 fallback, int index, double now, Vec3 camera, boolean pinned, boolean spinning, float partial) {
        boolean mob = player instanceof net.minecraft.world.entity.Mob;
        Vec3 travel = (mob ? fallback : MatterClient.bladeHeading(player.getUUID(), index, fallback)).normalize();
        Vec3 n = travel;
        double returning = 0;
        if (!pinned && !spinning) {
            Vec3 hand = player.getPosition(partial).add(0, player.getBbHeight() * .56, 0);
            Vec3 outward = position.subtract(hand).normalize();
            if (outward.lengthSqr() > .01) {
                double direction = travel.dot(outward);
                returning = AttackHotbar.ease((-direction + .07) / .72);
                double spinTail = MatterClient.spinTail(player.getUUID(), now);
                if (spinTail > .003) returning = Math.max(returning, 1 - spinTail);
                Vec3 tipDirection = direction < 0 ? travel.scale(-1) : travel;
                n = outward.lerp(tipDirection, direction * direction * .74).normalize();
            }
        }
        double pivot = .47 + (SwordModel.GRIP_COORDINATE - .47) * returning;
        double modelScale = .75;
        var normal = new Vector3f((float)n.x, (float)n.y, (float)n.z);
        pose.pushPose();
        pose.translate(position.x, position.y, position.z);
        pose.mulPose(Axis.of(normal).rotationDegrees(pinned ? 6 : (float)(now * (index == 0 ? 18 : -18) % 360)));
        pose.mulPose(new org.joml.Quaternionf().rotationTo(new Vector3f(1, 1, 0).normalize(), normal));
        pose.scale((float)modelScale, (float)modelScale, (float)modelScale);
        pose.translate(-pivot, -pivot, 0);
        var item = mob ? MobWeapons.MATTER : AnimationRenderer.STATES.get(player.getUUID()).swords().get(index);
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(player.level(),
                net.minecraft.core.BlockPos.containing(position));
        if (player instanceof AbstractClientPlayer owner)
            MatterWeaponRig.draw(pose, buffers, light, owner, item, ItemDisplayContext.NONE, false, partial);
        else MC.gameRenderer.itemInHandRenderer.renderItem(player,item,ItemDisplayContext.NONE,false,pose,buffers,light);
        pose.popPose();
        if (!pinned) {
            THROWN.add(new Thrown(position, travel, index));
        }
        return pinned ? fightingarts.MatterGrapple.pinnedPommel(position, n)
                : position.subtract(n.scale((pivot - MatterWeaponRig.POMMEL) * Math.sqrt(2) * modelScale));
    }

    private static void sculptedHand(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 facing,
                                     double size, double curl, int side, float opacity) {
        pose.pushPose();
        pose.translate(base.x, base.y, base.z);
        pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(facing.x, facing.z))));
        pose.scale((float)size, (float)size, (float)size);
        MatterModels.hand(pose, buffers, curl, side, opacity);
        pose.popPose();
    }

    private static void domain(RenderLevelStageEvent event, PoseStack pose, MultiBufferSource buffers, double now,
                               float partial, Vec3 eye, Vec3 right, Vec3 up) {
        var view = MatterClient.domain();
        if (view == null || !MatterClient.blackSky() || MC.level == null) return;
        var target = MC.level.getEntity(view.target());
        if (target == null) return;
        Vec3 center = target.getPosition(partial);
        var floor = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        double x = eye.x, z = eye.z;
        MatterLightMesh.quad(pose, floor, new Vec3(x-72,1.012,z-72), new Vec3(x-72,1.012,z+72),
                new Vec3(x+72,1.012,z+72), new Vec3(x+72,1.012,z-72), 1, 0x000000);
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5 + .38;
            Vec3 at = center.add(Math.cos(a) * .91, .10 + .17 * (i % 3), Math.sin(a) * .91);
            if (view.role() != 2) sculptedHand(pose, buffers, at, center.subtract(at), .92,
                    .63 + .1 * Math.sin(now * .19 + i), i % 2 == 0 ? 1 : -1, .97f);
        }
        var sceneToClip = view.role() == 1 && !MC.options.hideGui
                ? new org.joml.Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix()) : null;
        for (int i = 0; i < 24; i++) {
            double angle = i * 2.399963;
            double radius = 6 + (i * 7) % 17;
            Vec3 p = center.add(Math.cos(angle) * radius, 2.35 + (i * 17) % 13, Math.sin(angle) * radius);
            if (p.distanceToSqr(eye) <= 55 * 55) {
                double w = 1.7 + i % 5 * .5;
                float clear = sceneToClip == null ? 1
                        : eyeClearance(sceneToClip, p.subtract(eye), right.scale(w / 2), up.scale(w * .375));
                sprite(pose, buffers, "eye", p, right, up, w, w * .75,
                        clear * (float)(.6 + .35 * Math.sin(now * .065 + i)), WHITE);
            }
        }
        if (view.role() == 2 && view.stage() == 2) {
            var caster = MC.level.getEntity(view.caster());
            if (caster != null) {
                Vec3 forward = caster.position().subtract(center).multiply(1, 0, 1).normalize();
                Vec3 lateral = new Vec3(-forward.z, 0, forward.x);
                double age = Math.max(0, now - view.start());
                int count = Math.min(30, 2 + (int)(age / 20));
                for (int i = 0; i < count; i++) {
                    int cell = (i * 13 + 18) % 35;
                    int column = cell % 7 - 3, row = cell / 7;
                    double depth = 7.2 + (i * 3 % 5) * .31;
                    Vec3 point = center.add(forward.scale(depth)).add(lateral.scale(column * 1.45))
                            .add(0, .85 + row * 1.18, 0);
                    if (column == 0 && row < 2) continue;
                    double width = .54 + .13 * (i * 2 % 5);
                    float alpha = (float)AttackHotbar.ease((age - Math.max(0, i - 1) * 20) / 9);
                    sprite(pose, buffers, "eye", point, right, up, width, width * .66, alpha * .91f, WHITE);
                }
            }
        }
        MatterDomainPanel.render(pose, buffers, target, partial);
    }

    private static float eyeClearance(org.joml.Matrix4f projection, Vec3 center, Vec3 right, Vec3 up) {
        var middle = projected(projection, center);
        if (middle.w <= .01f) return 1;
        var side = projected(projection, center.add(right));
        var top = projected(projection, center.add(up));
        if (side.w <= .01f || top.w <= .01f) return 1;
        double x = middle.x / middle.w, y = middle.y / middle.w;
        int width = MC.getWindow().getGuiScaledWidth(), height = MC.getWindow().getGuiScaledHeight();
        return CombatHud.clearance(width, height, (x + 1) * width / 2, (1 - y) * height / 2,
                Math.abs(side.x / side.w - x) * width / 2, Math.abs(top.y / top.w - y) * height / 2);
    }

    private static org.joml.Vector4f projected(org.joml.Matrix4f projection, Vec3 point) {
        return projection.transform(new org.joml.Vector4f((float)point.x, (float)point.y, (float)point.z, 1));
    }
}
