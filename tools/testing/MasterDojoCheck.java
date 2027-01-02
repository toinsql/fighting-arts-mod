package fightingarts;

import net.minecraft.client.CameraType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import static fightingarts.MasterStage.*;

/** Pictures of the place, a film of the first talk with the real mouse and keys, and of a lesson. */
final class MasterDojoCheck {
    static void install() { MasterStage.install("MasterDojoCheck", MasterDojoCheck::script); }

    private static void photo(String name, Vec3 from, Vec3 to) {
        step(name, () -> { MC.options.hideGui = true; Qa.look(from.add(0, -60, 0), to.add(0, -60, 0)); }, new java.util.function.BooleanSupplier() {
            int age;
            public boolean getAsBoolean() { if (++age == 12) Qa.photo(name); return age > 14 && Qa.recorded(); }
        }, 400);
    }

    private static void script() {
        rate(20);
        build(11300);
        photo("dojo_1_entrada", new Vec3(9, 6, 50), new Vec3(0, 6, 0));
        photo("dojo_2_alto", new Vec3(44, 34, 46), new Vec3(0, 2, -6));
        photo("dojo_3_arena", new Vec3(-13, 4, 13), new Vec3(6, 3, -14));
        photo("dojo_4_bonecos", new Vec3(20, 3, -8), new Vec3(31, 1.4, 2));
        photo("dojo_5_mestre", new Vec3(3.6, 2.4, -14), new Vec3(-.6, 1.8, -22));
        photo("dojo_6_fundo", new Vec3(-38, 18, -44), new Vec3(0, 4, -16));
        run("dusk", () -> me(p -> p.serverLevel().setDayTime(13600)));
        photo("dojo_7_noite", new Vec3(-11, 5, 24), new Vec3(3, 5, -18));
        run("come", () -> {
            me(p -> {
                p.serverLevel().setDayTime(11300);
                kit(p);
                StyleMaster who = master(p);
                p.teleportTo(p.serverLevel(), who.getX() + .4, who.getY(), who.getZ() + 2.8, 180, 5);
            });
            Qa.own(CameraType.FIRST_PERSON);
            MC.options.hideGui = false;
        });
        pause(30);
        step("talk", () -> {
            rate(3);
            Qa.record((STYLE == StyleId.SANTORYU ? "mestre" : STYLE.id()) + "-conversa", 760);
            for (var e : MC.level.entitiesForRendering()) if (e instanceof StyleMaster m) MC.gameMode.interact(MC.player, m, InteractionHand.MAIN_HAND);
        }, () -> {
            answer();
            return Qa.recorded() || ask(p -> Mastery.done(p, STYLE, Masters.missions(STYLE).get(0).id()) && !MasterTalk.talking(p));
        }, 800);
        pause(40);
        run("cut", Qa::cut);
        step("learnt", () -> rate(60), () -> ask(p -> Mastery.done(p, STYLE, Masters.missions(STYLE).get(0).id())), 300);
        run("train", () -> {
            me(p -> {
                MasterTalk.close(p);
                Mastery.skipTo(p, STYLE, Masters.missions(STYLE).get(1).id());
                Mastery.accept(p, Mastery.next(p, STYLE));
                p.teleportTo(p.serverLevel(), 27.6, -60, .5, -90, 0);
                StyleService.toggle(p, StyleMode.SIMPLE);
            });
        });
        step("ready", () -> {}, () -> ask(p -> StyleService.current(p) != null && StyleService.current(p).phase().equals("ACTIVE")), 300);
        step("dummy", () -> {
            rate(3);
            MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            Qa.record((STYLE == StyleId.SANTORYU ? "mestre" : STYLE.id()) + "-boneco", 150);
        }, () -> {
            TrainingDummy near = null;
            for (var e : MC.level.entitiesForRendering()) if (e instanceof TrainingDummy d && (near == null || d.distanceTo(MC.player) < near.distanceTo(MC.player))) near = d;
            if (near != null) {
                face(near.position().add(0, 1.2, 0));
                MC.options.keyUp.setDown(near.distanceTo(MC.player) > 2.2);
                if (MC.level.getGameTime() % 3 == 0) tap(MC.options.keyAttack);
            }
            return Qa.recorded();
        }, 200);
        run("counted", () -> {
            MC.options.keyUp.setDown(false);
            check(ask(p -> Mastery.count(p, STYLE, 0)) >= 1, "the row of blows on a dummy counts");
        });
    }

    private static int still;

    /** Reads, then presses the first answer that leads on. */
    private static void answer() {
        if (MC.screen == null || !MC.screen.getClass().getSimpleName().equals("MasterTalkScreen")) { still = 0; return; }
        String ids = ask(p -> MasterTalk.offers(p, "learn") ? "learn" : MasterTalk.offers(p, "yes") ? "yes" : "on");
        if (++still % 12 != 0) return;
        MC.screen.keyPressed(GLFW.GLFW_KEY_DOWN, 0, 0);
        if (still % 24 == 0) MC.screen.keyPressed(GLFW.GLFW_KEY_1, 0, 0);
        if (still == 24 * 3) System.out.println("FA-MASTER slow page " + ids);
    }
}
