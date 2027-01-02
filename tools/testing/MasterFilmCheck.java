package fightingarts;

import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import static fightingarts.MasterStage.*;

/**
 * Films, one for each job: MasterFilmCheck_dojo walks a camera through the place, MasterFilmCheck_&lt;mission&gt; plays a
 * mission from the first word of the master to the lesson. The player has more life, gets it back, and does not wait for
 * energy and cooldowns; the goals themselves are only reached by what the keys do.
 */
final class MasterFilmCheck {
    private static final String WHAT = REST.isEmpty() ? "dojo" : REST;
    /** FA_QUICK=1 plays at full speed with a picture every second. */
    private static final boolean QUICK = System.getenv("FA_QUICK") != null;
    private static final boolean SIMPLE = List.of("aco_contra_aco", "asa_da_garca").contains(WHAT), AWAKE = List.of("passo_da_tempestade", "olhos_fechados", "mestre_das_tres").contains(WHAT);

    static void install() { MasterStage.install("MasterFilmCheck", WHAT.equals("dojo") ? MasterFilmCheck::tour : MasterFilmCheck::mission); }

    private static void roll(String name, int ticks) {
        rate(QUICK ? 20 : 3);
        if (!QUICK) Qa.record(name, ticks);
    }

    // ------------------------------------------------------------------ the place

    private static void tour() {
        rate(40);
        build(11300);
        run("hide", () -> { me(p -> { p.setInvisible(true); p.teleportTo(p.serverLevel(), .5, -60, 14, 180, 0); }); MC.options.hideGui = true; });
        // The chunks around the first picture are drawn before the film begins.
        run("look", () -> Qa.look(v(5, 5, 46), v(0, 7, 0)));
        pause(120);
        run("roll", () -> roll((STYLE == StyleId.SANTORYU ? "" : STYLE.id() + "-") + "passeio-dojo", 900));
        fly("entrada", 130, v(5, 5, 46), v(0, 7, 0), v(1, 3.4, 27), v(0, 4, -18));
        fly("arena", 120, v(-16, 3, 15), v(4, 2.5, -8), v(12, 5, 14), v(-2, 3, -14));
        fly("bonecos", 110, v(20, 2.6, -9), v(31, 1.4, 0), v(21, 2.2, 8), v(31, 1.3, 1));
        fly("casa", 110, v(6, 3, -9), v(0, 3.5, -22), v(2.6, 2.1, -16), v(-.4, 1.9, -22));
        fly("fundo", 120, v(-38, 15, -42), v(0, 5, -14), v(-44, 24, 8), v(0, 3, -6));
        run("dusk", () -> me(p -> p.serverLevel().setDayTime(13500)));
        fly("noite", 150, v(-9, 5, 22), v(3, 5, -18), v(24, 32, 40), v(0, 3, -6));
        run("cut", () -> { Qa.cut(); rate(20); });
    }

    private static Vec3 v(double x, double y, double z) { return new Vec3(x, y - 60, z); }

    private static void fly(String name, int ticks, Vec3 from, Vec3 look, Vec3 to, Vec3 end) {
        int[] t = {0};
        step("fly " + name, () -> Qa.look(from, look), () -> {
            double k = Math.min(1, ++t[0] / (double) ticks);
            k = k * k * (3 - 2 * k) * .6 + k * .4;
            Entity eye = MC.getCameraEntity();
            Vec3 at = from.lerp(to, k), d = look.lerp(end, k).subtract(at);
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
            yaw = eye.getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - eye.getYRot());
            eye.xo = eye.xOld = eye.getX(); eye.yo = eye.yOld = eye.getY(); eye.zo = eye.zOld = eye.getZ();
            eye.yRotO = eye.getYRot(); eye.xRotO = eye.getXRot();
            eye.setPos(at.x, at.y - 1.775, at.z);
            eye.setYRot(yaw); eye.setXRot(pitch);
            if (eye instanceof LivingEntity l) { l.yHeadRotO = l.yHeadRot; l.yHeadRot = yaw; }
            if (QUICK && t[0] % 40 == 5) Qa.photo("passeio_" + name + "_" + t[0]);
            return t[0] >= ticks;
        }, ticks + 20);
    }

    // ------------------------------------------------------------------ a mission

    private static int still, over, begun, packs, idle, last = -1;
    private static boolean fighting;

    private static Masters.Mission it(ServerPlayer p) { return Masters.mission(STYLE, WHAT); }

    private static void mission() {
        rate(40);
        build(WHAT.equals("distancia") || WHAT.equals("mestre_das_tres") ? 13500 : 11300);
        run("dress", () -> {
            me(p -> {
                check(it(p) != null, "there is a mission " + WHAT);
                kit(p);
                p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
                p.setHealth(40);
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                Mastery.skipTo(p, STYLE, WHAT);
                toMaster(p);
            });
            Qa.own(CameraType.FIRST_PERSON);
            MC.options.hideGui = false;
        });
        pause(40);
        step("talk", () -> { roll("missao-" + WHAT.replace('_', '-'), 4200); greet(); }, () -> {
            snap();
            answer();
            return ask(p -> Mastery.active(p, STYLE) == it(p));
        }, 900);
        step("close", () -> {}, () -> {
            snap();
            if (++over < 30) return false;
            me(MasterTalk::close);
            return true;
        }, 60);
        step("go", () -> {
            over = 0;
            me(p -> {
                place(p);
                StyleService.toggle(p, SIMPLE ? StyleMode.SIMPLE : StyleMode.COMMON);
                if (WHAT.equals("mestre_das_tres")) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 99999, 9, false, false, false));
            });
            MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }, () -> { snap(); return ask(p -> active(p, null)); }, 300);
        if (AWAKE) step("awake", () -> me(SantoryuSkills::debugFillAwakening), () -> {
            snap();
            if (++idle % 30 == 10) me(p -> { if (StyleService.current(p).mode() == StyleMode.COMMON && active(p, null)) StyleService.toggle(p, StyleMode.AWAKENED); });
            return ask(p -> active(p, StyleMode.AWAKENED));
        }, 500);
        step("work", () -> { fighting = true; idle = 0; }, () -> {
            snap();
            return work();
        }, 3400);
        step("learn", () -> { still = 0; last = -1; }, () -> {
            snap();
            boolean done = ask(p -> Mastery.done(p, STYLE, WHAT));
            if (!done) answer();
            // The trial calls the master by itself; after other goals one walks back.
            if (!done && !ask(MasterTalk::talking)) {
                if (++idle == 50) { me(MasterFilmCheck::toMaster); MC.options.setCameraType(CameraType.FIRST_PERSON); }
                if (idle > 50 && idle % 20 == 0) greet();
            } else idle = Math.max(0, idle - 1);
            return done && ++over > 70;
        }, 1200);
        run("cut", () -> { me(MasterTalk::close); if (!QUICK) Qa.cut(); rate(40); });
        run("verdict", () -> check(ask(p -> Mastery.done(p, STYLE, WHAT) && it(p).unlock().stream().allMatch(t -> Mastery.knows(p, STYLE, t))), "the lesson is learnt"));
    }

    private static boolean active(ServerPlayer p, StyleMode mode) {
        StyleState s = StyleService.current(p);
        return s != null && s.phase().equals("ACTIVE") && (mode == null || s.mode() == mode);
    }

    private static void toMaster(ServerPlayer p) {
        StyleMaster who = master(p);
        p.teleportTo(p.serverLevel(), who.getX() + .4, who.getY(), who.getZ() + 2.8, 180, 5);
    }

    /** The slow cut and the leap begin at the dummies, the rest on the sand. */
    private static void place(ServerPlayer p) {
        if (lesson(p) == 2 || WHAT.equals("asa_da_garca")) p.teleportTo(p.serverLevel(), 27.6, -60, .5, -90, 0);
        else p.teleportTo(p.serverLevel(), .5, -60, 4, 180, 0);
    }

    /** The skill that still has to be practised, or 0. */
    private static int lesson(ServerPlayer p) {
        List<Masters.Objective> all = it(p).objectives();
        for (int i = 0; i < all.size(); i++) if (all.get(i).type().equals("hit") && all.get(i).data().has("skill") && Mastery.count(p, STYLE, i) < all.get(i).count() && all.get(i).number("skill", 0) < 7)
            return all.get(i).number("skill", 0);
        return 0;
    }

    private static void greet() {
        for (var e : MC.level.entitiesForRendering()) if (e instanceof StyleMaster m) { MC.gameMode.interact(MC.player, m, InteractionHand.MAIN_HAND); return; }
    }

    /** Reads, then presses the first answer. */
    private static void answer() {
        if (MC.screen == null || !MC.screen.getClass().getSimpleName().equals("MasterTalkScreen")) { still = 0; return; }
        if (++still % 11 != 0) return;
        MC.screen.keyPressed(GLFW.GLFW_KEY_DOWN, 0, 0);
        if (still % 22 == 0) MC.screen.keyPressed(GLFW.GLFW_KEY_1, 0, 0);
    }

    private static void snap() {
        long t = MC.level.getGameTime();
        if (QUICK && t % 20 == 0) Qa.photo("missao_" + t);
    }

    private static void free() {
        var o = MC.options;
        for (var k : new KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyUse, o.keyJump}) k.setDown(false);
        o.keyHotbarSlots[4].setDown(false);
    }

    private static boolean work() {
        int skill = ask(MasterFilmCheck::lesson);
        boolean[] s = ask(p -> {
            Masters.Mission m = it(p);
            boolean ready = Mastery.ready(p, m);
            if (p.getHealth() < 18) p.setHealth(34);
            p.getFoodData().setFoodLevel(18);
            if (p.level().getGameTime() % 20 == 0) SantoryuSkills.fillEnergy(p);
            return new boolean[]{ready, MasterTrial.of(p) != null};
        });
        if (s[0]) { free(); me(MasterFilmCheck::sweep); over = idle = 0; return true; }
        boolean hasTrial = ask(p -> it(p).trial() != null);
        if (skill == 0 && hasTrial && begun == 0) {
            begun = 1;
            free();
            me(p -> {
                sweep(p);
                p.teleportTo(p.serverLevel(), .5, -60, 4, 180, 0);
                if (WHAT.equals("passo_da_tempestade") || WHAT.equals("olhos_fechados")) check(active(p, StyleMode.AWAKENED) || StyleService.empower(p), "awake for the trial");
                check(MasterTrial.begin(p, master(p), it(p), false), "the trial begins");
            });
            return false;
        }
        // A talk after the trial waits until the last goal is met.
        if (!s[1]) me(p -> { if (MasterTalk.talking(p)) MasterTalk.close(p); });
        if (skill > 0) { practise(skill); return false; }
        if (WHAT.equals("asa_da_garca")) { leap(); return false; }
        LivingEntity foe = foe();
        if (foe == null) {
            free();
            if (!s[1] && ++idle > 25) { idle = 0; me(MasterFilmCheck::pack); }
            return false;
        }
        if (WHAT.equals("aco_contra_aco")) guard(foe); else brawl(foe);
        return false;
    }

    /** Foes that a player would meet in the wild, brought to the sand for the film. */
    private static void sweep(ServerPlayer p) { for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60), m -> m instanceof Enemy)) m.discard(); }

    private static void pack(ServerPlayer p) {
        packs++;
        boolean far = WHAT.equals("distancia");
        for (int i = 0; i < (far ? 3 : 5); i++) {
            Mob mob = (far ? EntityType.SKELETON : EntityType.ZOMBIE).create(p.serverLevel());
            double a = Math.TAU * i / (far ? 3 : 5) + packs, r = far ? 10 : WHAT.equals("mestre_das_tres") ? 13 : 6;
            mob.moveTo(Math.cos(a) * r + .5, -60, Math.sin(a) * r + .5, 0, 0);
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            if (far) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            p.serverLevel().addFreshEntity(mob);
            if (far) ((net.minecraft.world.entity.monster.Skeleton) mob).reassessWeaponGoal();
            MasterNetwork.puff(p.serverLevel(), mob.position(), 10, .3);
            mob.setTarget(p);
        }
    }

    private static LivingEntity foe() {
        LivingEntity best = null;
        for (var e : MC.level.entitiesForRendering())
            if (e instanceof LivingEntity l && l.isAlive() && (e instanceof Enemy || e instanceof StyleDisciple) && l.distanceTo(MC.player) < 34
                    && (best == null || l.distanceTo(MC.player) + (l.getId() == last ? -2 : 0) < best.distanceTo(MC.player) + (best.getId() == last ? -2 : 0))) best = l;
        last = best == null ? -1 : best.getId();
        return best;
    }

    private static TrainingDummy dummy() {
        TrainingDummy near = null;
        for (var e : MC.level.entitiesForRendering()) if (e instanceof TrainingDummy d && (near == null || d.distanceTo(MC.player) < near.distanceTo(MC.player))) near = d;
        check(near != null, "a dummy is near");
        return near;
    }

    /** Turns as fast as a hand does, not at once. */
    private static void turn(LivingEntity to) {
        Vec3 d = to.position().add(0, to.getBbHeight() * .6, 0).subtract(MC.player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90, pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        float by = net.minecraft.util.Mth.wrapDegrees(yaw - MC.player.getYRot());
        MC.player.setYRot(MC.player.getYRot() + Math.clamp(by * .6f, -38, 38));
        MC.player.setXRot(MC.player.getXRot() + Math.clamp((pitch * .6f + 6 - MC.player.getXRot()) * .4f, -12, 12));
    }

    private static int used, steer;

    private static void practise(int skill) {
        var o = MC.options;
        if (skill == 2) {
            TrainingDummy d = dummy();
            double far = d.distanceTo(MC.player);
            turn(d);
            o.keyUp.setDown(far > 2.6);
            if (far < 4 && ++used % 34 == 6) cast(2);
            return;
        }
        // A charge and a run need room: on the sand, against a pack.
        LivingEntity foe = foe();
        if (foe == null) { o.keyUp.setDown(false); if (++idle > 15) { idle = 0; me(MasterFilmCheck::pack); } return; }
        boolean busy = ask(SantoryuSkills::busy);
        used = busy ? 0 : used + 1;
        double far = foe.distanceTo(MC.player);
        if (skill == 1) {
            turn(foe);
            o.keyUp.setDown(far > 7);
            o.keyDown.setDown(!busy && far < 3);
            if (used > 24 && used % 12 == 0 && far < 8) cast(1);
            return;
        }
        // Runs through somebody, goes on for a moment, turns and comes back.
        KeyMapping run = o.keyHotbarSlots[4];
        if (used > 10 && used % 20 == 11) cast(5);
        run.setDown(busy || used % 20 >= 11 && used % 20 < 16);
        if (far < 1.8) steer = 9;
        if (steer-- <= 0) turn(foe);
        o.keyUp.setDown(true);
    }

    private static void cast(int skill) {
        me(p -> { SantoryuSkills.debugReset(p); SantoryuSkills.fillEnergy(p); });
        tap(MC.options.keyHotbarSlots[skill - 1]);
    }

    private static void leap() {
        var o = MC.options;
        TrainingDummy d = dummy();
        turn(d);
        double far = d.distanceTo(MC.player);
        o.keyUp.setDown(far > 2.2);
        o.keyJump.setDown(far < 3 && MC.level.getGameTime() % 22 < 2);
        if (!MC.player.onGround() && MC.player.getDeltaMovement().y < .1 && far < 3.4) tap(o.keyAttack);
    }

    /** Blocks early and parries late, in turns. */
    private static void guard(LivingEntity foe) {
        var o = MC.options;
        turn(foe);
        double far = foe.distanceTo(MC.player);
        int[] goal = ask(p -> {
            int left = 99;
            if (p.level().getEntity(foe.getId()) instanceof Mob m) for (var g : m.goalSelector.getAvailableGoals())
                if (g.getGoal() instanceof FighterGoal f && f.cast != null) left = (int) (f.hitAt - p.level().getGameTime());
            return new int[]{left, Mastery.count(p, STYLE, 0), Mastery.count(p, STYLE, 1)};
        });
        if (MC.level.getGameTime() % 40 == 0) me(SantoryuSkills::debugReset);
        boolean parry = goal[1] >= 6 || goal[2] < 3 && goal[1] > goal[2] * 2;
        o.keyUse.setDown(goal[0] >= 0 && goal[0] <= (parry ? 2 : 9));
        o.keyUp.setDown(far > 3);
        // Strikes back once in a while, or the disciple would never come to its own blow.
        if (goal[0] > 20 && far < 3 && MC.level.getGameTime() % 120 == 0) tap(o.keyAttack);
    }

    private static long dragon;

    private static void brawl(LivingEntity foe) {
        var o = MC.options;
        if (WHAT.equals("mestre_das_tres") && ask(p -> Mastery.count(p, STYLE, 0) < 3)) {
            // The dragon wants a far prey: aims at it, and holds still until it is gone.
            long now = MC.level.getGameTime();
            boolean busy = ask(SantoryuSkills::busy);
            if (!busy && foe.distanceTo(MC.player) > 6 && now - dragon > 60) { dragon = now; cast(7); }
            if (now - dragon < 8 || busy) {
                LivingEntity prey = foe;
                for (var e : MC.level.entitiesForRendering()) if (e instanceof LivingEntity l && l.isAlive() && e instanceof Enemy && l.distanceTo(MC.player) > prey.distanceTo(MC.player)) prey = l;
                free();
                turn(prey);
                return;
            }
        }
        turn(foe);
        long time = MC.level.getGameTime();
        double far = foe.distanceTo(MC.player) - foe.getBbWidth() / 2;
        int most = ask(p -> { int n = 0; for (int i = 1; i <= 7; i++) if (Mastery.knows(p, STYLE, "skill" + i) && (i < 5 || active(p, StyleMode.AWAKENED))) n |= 1 << i; return n; });
        o.keyUp.setDown(far > 2.1);
        o.keyLeft.setDown(time / 30 % 3 == 0 && far < 4);
        o.keyJump.setDown(false);
        if (far < 2.8 && time % 4 == 0) tap(o.keyAttack);
        if (far > 9 || ++used % 46 != 20) return;
        // Every skill that is known has its turn, the great one first.
        if ((most & 1 << 7) != 0 && used / 46 % 4 == 0) { me(p -> { SantoryuSkills.debugReset(p); SantoryuSkills.fillEnergy(p); }); tap(o.keyHotbarSlots[6]); return; }
        for (int i = 0; i < 3; i++) {
            int skill = 1 + (used / 46 + i) % 3;
            if ((most & 1 << skill) != 0) { tap(o.keyHotbarSlots[skill - 1]); return; }
        }
    }
}
