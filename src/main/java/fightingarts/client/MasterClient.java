package fightingarts.client;

import fightingarts.*;
import fightingarts.MasterNetwork.Scene;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** The staged side of the masters: where the camera stands in a talk, in a hand-over and when a fight begins, and how bodies act in it. */
public final class MasterClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final float IN = 18, OUT = 13;
    private static final Set<ResourceLocation> STAY = Set.of(VanillaGuiLayers.SUBTITLE_OVERLAY, VanillaGuiLayers.DEBUG_OVERLAY,
            VanillaGuiLayers.SAVING_INDICATOR, VanillaGuiLayers.TAB_LIST);

    /** Scenes that run now, by master and by player. */
    private static final Map<Integer, Scene> SCENES = new HashMap<>();
    private static ClientLevel world;
    private static LivingEntity npc;
    private static boolean open;
    private static float blend, before, letter, letterBefore;
    private static Vec3 spot = Vec3.ZERO;
    private static float yaw, pitch, swayX, swayY;
    private static Scene mine;
    private static net.minecraft.client.CameraType view;
    /** The last shot of a scene, so that the next one or the eyes of the player can take over softly. */
    private static double[] last;
    private static double lastAt = -99;

    private MasterClient() {}

    static void install(IEventBus bus) {
        bus.addListener(MasterRenderers::renderers);
        bus.addListener(MasterRenderers::layers);
        MasterNetwork.clientSay = MasterClient::say;
        MasterNetwork.clientScene = MasterClient::scene;
        MasterNetwork.clientBanner = MasterHud::banner;
        MasterNetwork.clientFx = MasterFx::play;
        MasterFx.install();
        var game = NeoForge.EVENT_BUS;
        game.addListener(MasterClient::tick);
        game.addListener(MasterClient::zoom);
        game.addListener(EventPriority.HIGHEST, MasterClient::clean);
        game.addListener(EventPriority.LOWEST, MasterClient::still);
        game.addListener(MasterClient::stopKeys);
        game.addListener(MasterHud::render);
        game.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> reset());
    }

    private static void reset() {
        SCENES.clear();
        npc = null;
        open = false;
        blend = before = letter = letterBefore = 0;
        mine = null;
        last = null;
        if (view != null) { MC.options.setCameraType(view); view = null; }
        MasterHud.clear();
    }

    // ------------------------------------------------------------------ the talk

    static LivingEntity npc() { return npc; }
    static boolean talking() { return open || blend > .02f; }
    /** The view belongs to a scene, so hands and gauges stay away. */
    public static boolean staged() { return MC.level != null && (talking() || mine != null); }

    private static void say(MasterNetwork.Say say) {
        if (say.npc() < 0) { close(false); return; }
        if (MC.level == null || !(MC.level.getEntity(say.npc()) instanceof LivingEntity who)) { MasterNetwork.pick("fim"); return; }
        if (npc != who || !open) {
            npc = who;
            open = true;
            frame();
        }
        if (MC.screen instanceof MasterTalkScreen screen) screen.say(say);
        else MC.setScreen(new MasterTalkScreen(say));
    }

    static void close(boolean tell) {
        if (tell && open) MasterNetwork.pick("fim");
        open = false;
        if (MC.screen instanceof MasterTalkScreen) MC.setScreen(null);
    }

    /** Looks for the free side. The person stands left in the picture, the answers right. */
    private static void frame() {
        Vec3 eye = npc.getEyePosition(), to = MC.player.getEyePosition().subtract(eye).multiply(1, 0, 1);
        if (to.lengthSqr() < .01) to = Vec3.directionFromRotation(0, npc.yHeadRot);
        to = to.normalize();
        double best = -1;
        Vec3 right = null, goal = null;
        for (int turn : new int[]{0, 25, -25, 50, -50, 80, -80, 115, -115, 150, -150, 180}) {
            Vec3 way = to.yRot((float) Math.toRadians(turn)), side = new Vec3(way.z, 0, -way.x);
            Vec3 at = eye.add(way.scale(2.4)).add(side.scale(.42)).add(0, -.02, 0);
            var hit = MC.level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, npc));
            if (hit.getType() != HitResult.Type.MISS) at = eye.lerp(hit.getLocation(), Math.max(.35, 1 - .25 / Math.max(.3, hit.getLocation().distanceTo(eye))));
            double room = at.distanceTo(eye);
            if (room > best + .15) { best = room; goal = at; right = side; }
            if (hit.getType() == HitResult.Type.MISS) break;
        }
        spot = goal;
        Vec3 look = eye.add(right.scale(.8)).add(0, -.22, 0).subtract(goal);
        yaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90;
        pitch = (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
    }

    static void sway(float x, float y) {
        swayX += (x - swayX) * .06f;
        swayY += (y - swayY) * .06f;
    }

    private static float soft(float t) { t = Math.clamp(t, 0, 1); return t * t * t * (t * (t * 6 - 15) + 10); }

    // ------------------------------------------------------------------ the scenes

    private static void scene(Scene s) {
        if (MC.level == null) return;
        SCENES.put(s.master(), s);
        SCENES.put(s.player(), s);
        if (MC.player == null || s.player() != MC.player.getId()) return;
        mine = s;
        if (view == null) view = MC.options.getCameraType();
        MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        if (s.kind() == Scene.Kind.ARRIVE) MasterHud.introduce(s);
    }

    static Scene sceneOf(Entity e) {
        Scene s = SCENES.get(e.getId());
        return s == null || e.level().getGameTime() > s.start() + s.ticks() + 6 ? null : s;
    }

    static boolean gave(Entity e, float partial) { Scene s = sceneOf(e); return s != null && s.kind() == Scene.Kind.GIVE && age(s, partial) > s.ticks() * .52; }
    static double age(Scene s, float partial) { return MC.level.getGameTime() - s.start() + (double) partial; }

    private static double[] look(Vec3 at, Vec3 to) {
        Vec3 d = to.subtract(at);
        return new double[]{at.x, at.y, at.z, Math.toDegrees(Math.atan2(d.z, d.x)) - 90, -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))};
    }

    private static double[] mix(double[] a, double[] b, double t) {
        return new double[]{Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2]),
                Mth.rotLerp((float) t, (float) a[3], (float) b[3]), Mth.lerp(t, a[4], b[4])};
    }

    /** Nothing of the walls between the camera and what it shows. */
    private static double[] free(Vec3 from, double[] shot) {
        var hit = MC.level.clip(new ClipContext(from, new Vec3(shot[0], shot[1], shot[2]), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, MC.player));
        if (hit.getType() == HitResult.Type.MISS) return shot;
        Vec3 at = hit.getLocation().add(from.subtract(hit.getLocation()).normalize().scale(.25));
        shot[0] = at.x; shot[1] = at.y; shot[2] = at.z;
        return shot;
    }

    private static double[] shot(Scene s, float partial) {
        Entity m = MC.level.getEntity(s.master());
        if (!(m instanceof LivingEntity master)) return null;
        double t = Math.clamp(age(s, partial) / s.ticks(), 0, 1);
        Vec3 a = master.getPosition(partial), b = MC.player.getPosition(partial), d = b.subtract(a).multiply(1, 0, 1);
        d = d.lengthSqr() < .01 ? Vec3.directionFromRotation(0, master.yBodyRot) : d.normalize();
        Vec3 side = new Vec3(d.z, 0, -d.x), middle = a.lerp(b, .5);
        double tall = master.getBbHeight();
        return switch (s.kind()) {
            // Both from the side, with the camera rolling slowly past them.
            case BOW -> free(middle.add(0, 1.3, 0), look(middle.add(side.scale(3.1)).add(d.scale(.9 - 1.4 * t)).add(0, 1.35, 0), middle.add(0, 1.02, 0)));
            case GIVE -> free(middle.add(0, 1.3, 0), look(middle.add(side.scale(3.1 - .5 * soft((float) t))).add(d.scale(.5 - .7 * t)).add(0, 1.55, 0), middle.add(0, 1.12, 0)));
            case DEMO -> {
                Vec3 way = d.yRot((float) Math.toRadians(-62 + 34 * t));
                yield free(a.add(0, 1.3, 0), look(a.add(way.scale(4.4)).add(0, .9 + .7 * t, 0), a.add(0, 1.2, 0)));
            }
            case ARRIVE -> {
                // Low from behind the player, then around the master, close, and back.
                float cut = (float) t;
                if (cut < .36f) {
                    float k = soft(cut / .36f);
                    Vec3 at = b.add(d.scale(2.6 - 1.0 * k)).add(side.scale(1.5 - .4 * k)).add(0, .55 + .45 * k, 0);
                    yield free(b.add(0, 1, 0), look(at, a.add(0, tall * .62, 0)));
                }
                float k = (cut - .36f) / .64f;
                Vec3 way = d.yRot((float) Math.toRadians(-48 + 40 * k));
                yield free(a.add(0, tall * .7, 0), look(a.add(way.scale(tall * (1.75 - .5 * k))).add(0, tall * (.35 + .18 * k), 0), a.add(0, tall * (.58 + .16 * k), 0)));
            }
            case VICTORY -> {
                Vec3 way = d.yRot((float) Math.toRadians(72 - 36 * t));
                yield free(a.add(0, 1.2, 0), look(middle.add(way.scale(3.6 + tall * .9)).add(0, .7 + 1.5 * t, 0), middle.add(0, .9 + tall * .12, 0)));
            }
            case AWAKEN -> {
                // First the master stands up again, seen from the floor. Then the player wakes.
                double now = age(s, partial);
                if (now < StyleBoss.TURN_PLAYER - 9) {
                    double k = now / (StyleBoss.TURN_PLAYER - 9.), back = soft((float) ((now - StyleBoss.TURN_BURST + 3) / 9));
                    Vec3 way = d.yRot((float) Math.toRadians(-52 + 24 * k));
                    yield free(a.add(0, tall * .6, 0), look(a.add(way.scale(tall * (1.45 + .45 * back))).add(0, .5 + .25 * k, 0), a.add(0, tall * (.5 + .04 * back), 0)));
                }
                double k = (now - StyleBoss.TURN_PLAYER + 9) / (s.ticks() - StyleBoss.TURN_PLAYER + 9.);
                Vec3 way = d.scale(-1).yRot((float) Math.toRadians(30 - 22 * k));
                yield free(b.add(0, 1.2, 0), look(b.add(way.scale(2.3 + .9 * soft((float) (k * 1.6)))).add(0, .55 + .3 * k, 0), b.add(0, 1.15, 0)));
            }
        };
    }

    /** x, y, z, yaw, pitch, or null while the camera belongs to the player. */
    public static double[] camera(Vec3 eyes, float fromYaw, float fromPitch, float partial) {
        if (MC.level == null || MC.player == null || MC.getCameraEntity() != MC.player) return null;
        double now = MC.level.getGameTime() + (double) partial;
        double[] own = {eyes.x, eyes.y, eyes.z, fromYaw, fromPitch};
        if (view != null && view.isFirstPerson()) {
            Vec3 head = MC.player.getEyePosition(partial);
            own = new double[]{head.x, head.y, head.z, MC.player.getViewYRot(partial), MC.player.getViewXRot(partial)};
        }
        Scene s = mine;
        if (s != null && age(s, partial) <= s.ticks()) {
            double[] shot = shot(s, partial);
            if (shot != null) {
                boolean fight = s.kind() == Scene.Kind.ARRIVE || s.kind() == Scene.Kind.VICTORY || s.kind() == Scene.Kind.AWAKEN;
                double in = fight ? 1 : soft((float) age(s, partial) / 8), out = fight && s.kind() == Scene.Kind.ARRIVE ? soft((float) (s.ticks() - age(s, partial)) / 10) : 1;
                double[] base = last != null && lastAt > now - 1000 ? last : own;
                if (in < 1) shot = mix(base, shot, in);
                // After the awakening the fight goes on with a cut, or the camera would fly through the player.
                else if (s.kind() == Scene.Kind.AWAKEN) last = null;
                else { last = shot.clone(); lastAt = now; }
                return out < 1 ? mix(own, shot, out) : shot;
            }
        }
        float k = soft(Mth.lerp(partial, before, blend));
        if (k < .001f || npc == null) {
            if (last == null) return null;
            // After a scene without a talk the eyes come home.
            float home = soft((float) (now - lastAt) / 10);
            if (home >= 1) { last = null; return null; }
            return mix(last, own, home);
        }
        double time = now * .03;
        double[] shot = {spot.x, spot.y + .012 * Math.sin(time * 1.7), spot.z, yaw + swayX * 2.2 + .25 * Math.sin(time), pitch + swayY * 1.4};
        if (last != null) {
            float in = soft((float) (now - lastAt) / 14);
            if (in >= 1) last = null;
            else shot = mix(last, shot, in);
            if (open) return shot;
        }
        return mix(own, shot, k);
    }

    private static float duel, duelBefore, tall;

    /** From behind, the camera steps aside and back in a duel, so that the own body does not hide the master. Null changes nothing. */
    public static Vec3 duel(Vec3 at, float yaw, float pitch, float partial) {
        float k = soft(Mth.lerp(partial, duelBefore, duel));
        if (k <= 0 || MC.player == null || MC.options.getCameraType() != net.minecraft.client.CameraType.THIRD_PERSON_BACK) return null;
        Vec3 look = Vec3.directionFromRotation(pitch, yaw), flat = Vec3.directionFromRotation(0, yaw);
        Vec3 want = at.add(new Vec3(-flat.z, 0, flat.x).scale(1.15 * k)).add(0, (.25 + .25 * tall) * k, 0).subtract(look.scale((.5 + 1.1 * tall) * k));
        Vec3 eyes = MC.player.getEyePosition(partial);
        var hit = MC.level.clip(new ClipContext(eyes, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, MC.player));
        return hit.getType() == HitResult.Type.MISS ? want : hit.getLocation().add(eyes.subtract(hit.getLocation()).normalize().scale(.25));
    }

    private static void tick(ClientTickEvent.Post event) {
        if (MC.level != world) { reset(); world = MC.level; }
        before = blend;
        letterBefore = letter;
        if (MC.level == null) return;
        blend = Math.clamp(blend + (open ? 1 / IN : -1 / OUT), 0, 1);
        if (mine != null && age(mine, 0) > mine.ticks()) mine = null;
        boolean bars = open || mine != null;
        letter = Math.clamp(letter + (bars ? .12f : -.1f), 0, 1);
        if (mine == null && !open && view != null && blend < .2f) { MC.options.setCameraType(view); view = null; }
        if (MC.level.getGameTime() % 40 == 0) SCENES.values().removeIf(s -> MC.level.getGameTime() > s.start() + s.ticks() + 20);
        if (!open) { if (blend == 0) npc = null; }
        else if (npc == null || npc.isRemoved() || !npc.isAlive()) close(true);
        else {
            if (MC.screen == null && blend > .5f) close(true);
            npc.yBodyRot = Mth.rotLerp(.25f, npc.yBodyRot, yaw + 166);
            npc.yHeadRot = Mth.rotLerp(.35f, npc.yHeadRot, yaw + 180);
        }
        // The two of a scene face each other.
        if (mine != null && mine.kind() != Scene.Kind.DEMO && mine.kind() != Scene.Kind.ARRIVE && MC.level.getEntity(mine.master()) instanceof LivingEntity master) {
            Vec3 d = master.position().subtract(MC.player.position());
            float to = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
            MC.player.setYRot(Mth.rotLerp(.35f, MC.player.getYRot(), to));
            MC.player.setYHeadRot(MC.player.getYRot());
            MC.player.yBodyRot = Mth.rotLerp(.4f, MC.player.yBodyRot, to);
            MC.player.setXRot(MC.player.getXRot() * .7f);
        }
        MasterHud.tick();
        StyleBoss foe = MasterHud.boss();
        duelBefore = duel;
        duel = Math.clamp(duel + (foe != null ? .05f : -.05f), 0, 1);
        if (foe != null) tall += (Math.max(0, foe.getBbHeight() - 2) - tall) * .08f;
    }

    static float bars(float partial) { return soft(Mth.lerp(partial, letterBefore, letter)); }

    private static void zoom(ViewportEvent.ComputeFov event) {
        float k = Math.max(soft(Mth.lerp((float) event.getPartialTick(), before, blend)), mine != null ? Math.min(1, (float) age(mine, (float) event.getPartialTick()) / 8) : 0);
        if (k > .001f) event.setFOV(Mth.lerp(k, event.getFOV(), Math.min(event.getFOV(), 58)));
    }

    private static void clean(RenderGuiLayerEvent.Pre event) { if (staged() && !STAY.contains(event.getName())) event.setCanceled(true); }

    private static void still(MovementInputUpdateEvent event) {
        if (event.getEntity() != MC.player || mine == null && !open) return;
        var in = event.getInput();
        in.forwardImpulse = in.leftImpulse = 0;
        in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
    }

    private static void stopKeys(InputEvent.InteractionKeyMappingTriggered event) {
        if (mine != null) { event.setSwingHand(false); event.setCanceled(true); }
    }

    // ------------------------------------------------------------------ bodies

    private static float wave(double t, double in, double hold, double out) {
        if (t < 0) return 0;
        if (t < in) return soft((float) (t / in));
        if (t < in + hold) return 1;
        return 1 - soft((float) ((t - in - hold) / out));
    }

    private static void arm(ModelPart p, float k, double x, double y, double z) {
        p.xRot = Mth.lerp(k, p.xRot, (float) Math.toRadians(x));
        p.yRot = Mth.lerp(k, p.yRot, (float) Math.toRadians(y));
        p.zRot = Mth.lerp(k, p.zRot, (float) Math.toRadians(z));
    }

    /** Bends the whole upper body around the hips. */
    static void bend(PlayerModel<?> m, float degrees) {
        float a = (float) Math.toRadians(degrees), s = Mth.sin(a), c = Mth.cos(a);
        m.body.xRot += a;
        float up = 12;
        m.body.y += up * (1 - c);
        m.body.z -= up * s;
        for (ModelPart p : new ModelPart[]{m.head, m.rightArm, m.leftArm}) {
            p.y += up * (1 - c);
            p.z -= up * s;
        }
        m.head.xRot += a * .8f;
    }

    /** One knee on the floor. k is how far down. */
    static void kneel(PlayerModel<?> m, float k, float breath) {
        float drop = 5.6f * k;
        for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) p.y += drop;
        m.rightLeg.xRot = Mth.lerp(k, m.rightLeg.xRot, (float) Math.toRadians(62));
        m.rightLeg.z += 1.5f * k;
        m.leftLeg.xRot = Mth.lerp(k, m.leftLeg.xRot, (float) Math.toRadians(-66));
        m.leftLeg.z -= 1f * k;
        bend(m, (24 + 4 * breath) * k);
        m.head.xRot += .25f * k;
        arm(m.rightArm, k, -38, -6, 10);
        arm(m.leftArm, k, -52, 18, -6);
    }

    /** All the strength is drawn in over bent knees and then thrown out with open arms. */
    static void burst(PlayerModel<?> m, float gather, float open, float shiver) {
        float drop = 2.2f * gather, k = Math.max(gather, open);
        for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm}) p.y += drop;
        m.rightLeg.xRot = Mth.lerp(k, m.rightLeg.xRot, (float) Math.toRadians(-26 * gather - 14 * open));
        m.leftLeg.xRot = Mth.lerp(k, m.leftLeg.xRot, (float) Math.toRadians(24 * gather + 20 * open));
        m.rightLeg.zRot += .2f * k;
        m.leftLeg.zRot -= .2f * k;
        bend(m, 34 * gather - 16 * open + 1.6f * shiver * gather);
        m.head.xRot += .3f * gather - .45f * open;
        if (gather > 0) {
            arm(m.rightArm, gather, -62, -38, 6);
            arm(m.leftArm, gather, -62, 38, -6);
        }
        if (open > 0) {
            arm(m.rightArm, open, 24, 14, 82);
            arm(m.leftArm, open, 24, -14, -82);
        }
    }

    static void copy(PlayerModel<?> m) {
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }

    /** Gestures of the player and of the master alike. Comes after every other pose. */
    public static void act(LivingEntity e, PlayerModel<?> m, float partial) {
        Scene s = SCENES.isEmpty() ? null : sceneOf(e);
        if (s == null) return;
        double t = age(s, partial);
        boolean teacher = e.getId() == s.master();
        switch (s.kind()) {
            case BOW -> {
                float k = wave(t - (teacher ? 9 : 4), 7, 7, 8);
                if (k <= 0) return;
                arm(m.rightArm, k, 6, 0, 4);
                arm(m.leftArm, k, 6, 0, -4);
                bend(m, (teacher ? 24 : 40) * k);
            }
            case GIVE -> {
                float k = teacher ? wave(t - 3, 9, 14, 9) : wave(t - 11, 9, 14, 8);
                if (k <= 0) return;
                arm(m.rightArm, k, -74, -18, 0);
                arm(m.leftArm, k, -74, 18, 0);
                bend(m, 9 * k);
            }
            case VICTORY -> {
                if (teacher) return;
                float k = wave(t - 34, 9, 18, 12);
                if (k <= 0) return;
                arm(m.rightArm, k, 6, 0, 4);
                arm(m.leftArm, k, 6, 0, -4);
                bend(m, 36 * k);
            }
            case AWAKEN -> {
                if (teacher) return;
                double hit = StyleBoss.TURN_PLAYER;
                float in = (float) Math.clamp((t - hit + 11) / 6, 0, 1), up = (float) Math.clamp((t - hit) / 2.5, 0, 1), out = (float) Math.clamp((s.ticks() - t) / 6, 0, 1);
                if (in <= 0) return;
                burst(m, in * in * (3 - 2 * in) * (1 - up), up * out, (float) Math.sin(t * 2.6));
            }
            default -> { return; }
        }
        copy(m);
    }

    /** Hands move while somebody speaks, and the chest breathes while they listen. */
    static void speak(LivingEntity e, PlayerModel<?> m, float age) {
        float k = open && e == npc && MC.screen instanceof MasterTalkScreen s ? s.speaking() : 0;
        float breath = Mth.sin(age * .07f);
        m.body.xRot += .012f * breath;
        m.head.xRot += .02f * breath;
        if (k > 0) {
            m.rightArm.xRot -= k * (.55f + .22f * Mth.sin(age * .21f));
            m.rightArm.yRot -= k * .25f;
            m.head.xRot += k * .05f * Mth.sin(age * .5f);
            m.head.zRot += k * .04f * Mth.sin(age * .17f);
        }
    }
}
