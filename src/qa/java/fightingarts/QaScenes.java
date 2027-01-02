package fightingarts;

import static fightingarts.Qa.*;

import net.minecraft.world.phys.Vec3;

/** The pictures taken for each style. Offsets are ticks after the key press. */
final class QaScenes {
    private QaScenes() {}

    static void santoryu() {
        kit(StyleId.SANTORYU);
        enter(StyleId.SANTORYU, StyleMode.SIMPLE);
        hud("santoryu_simple");
        ceremony(StyleId.SANTORYU, StyleMode.COMMON, "santoryu_entry", 40, 68, 80);
        hud("santoryu_common");
        basics("santoryu_common");
        for (String v : new String[]{"fp", "side"}) {
            skill("santoryu_common", 1, v, 3, 4, 2, 8, 16, 18, 20, 22, 24, 26, 28);
            skill("santoryu_common", 2, v, 3, 2.6, 2, 3, 5, 9, 16);
            skill("santoryu_common", 3, v, 3, 5, 2, 20, 34, 42, 45, 50, 60);
        }
        skill("santoryu_common", 4, "fp", -8, 9, 14, 8, 13, 18);
        ceremony(StyleId.SANTORYU, StyleMode.AWAKENED, "santoryu_awaken", 24, 44, 62, 72, 100);
        hud("santoryu_awakened");
        Qa.small("santoryu_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("santoryu_awakened", 1, v, 2, 5, 2, 10, 16, 20, 25);
            skill("santoryu_awakened", 2, v, 3, 2.6, 2, 4, 8, 22, 26);
            skill("santoryu_awakened", 3, v, 3, 5, 2, 26, 42, 45, 52, 66);
            if (v.equals("fp")) skill("santoryu_awakened", 5, v, 3, 5, 26, 6, 14, 22);
            else running("santoryu_awakened", 5, v, .42, 26, 6, 14, 22);
            skill("santoryu_awakened", 7, v, 0, 11, 2, 30, 44, 50, 56, 62);
        }
        skill("santoryu_awakened", 6, "fp", 3, 6, 2, 12, 26, 40);
    }

    static void enxada() {
        kit(StyleId.ENXADA);
        enter(StyleId.ENXADA, StyleMode.SIMPLE);
        hud("enxada_simple");
        ceremony(StyleId.ENXADA, StyleMode.COMMON, "enxada_entry", 40, 68, 80);
        hud("enxada_common");
        Qa.small("enxada_common");
        basics("enxada_common");
        for (String v : new String[]{"fp", "side"}) {
            if (v.equals("fp")) skill("enxada_common", 1, v, 3, 6, 24, 8, 14, 20);
            else running("enxada_common", 1, v, .34, 24, 8, 14, 20);
            skill("enxada_common", 2, v, 3, 2.6, 2, 4, 7, 10, 14);
            skill("enxada_common", 3, v, 3, 2.4, 2, 6, 9, 12, 18);
            if (v.equals("fp")) skill("enxada_common", 4, v, 3, 14, 26, 8, 16, 24);
            else running("enxada_common", 4, v, .36, 26, 8, 16, 24);
        }
        ceremony(StyleId.ENXADA, StyleMode.AWAKENED, "enxada_awaken", 40, 84, 98, 112, 140, 164);
        hud("enxada_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            if (v.equals("fp")) skill("enxada_awakened", 1, v, 3, 6, 24, 12, 22, 34, 46);
            else running("enxada_awakened", 1, v, .36, 26, 8, 14, 22);
            skill("enxada_awakened", 2, v, 3, 5, 2, 5, 9, 13, 18);
            skill("enxada_awakened", 3, v, 3, 2.4, 2, 9, 16, 26, 40);
            if (v.equals("fp")) skill("enxada_awakened", 4, v, 3, 14, 26, 10, 20);
            else running("enxada_awakened", 4, v, .38, 26, 10, 20);
            skill("enxada_awakened", 5, v, 8, 5, 2, 8, 16, 26, 40);
            skill("enxada_awakened", 6, v, 6, 6, 10, 8, 20, 40, 70);
            skill("enxada_awakened", 7, v, 6, 9, 12, 10, 30, 60, 90);
        }
        run("souls", () -> me(p -> p.getPersistentData().putInt("fightingarts_enxada_souls", 9)));
        for (String v : new String[]{"fp", "side"}) skill("enxada_awakened", 8, v, 3, 6, 2, 10, 24, 40);
    }

    static void materia() {
        kit(StyleId.MATERIA);
        enter(StyleId.MATERIA, StyleMode.SIMPLE);
        hud("materia_simple");
        ceremony(StyleId.MATERIA, StyleMode.COMMON, "materia_entry", 30, 50, 68);
        hud("materia_common");
        Qa.small("materia_common");
        basics("materia_common");
        for (String v : new String[]{"fp", "side"}) {
            skill("materia_common", 1, v, 3, 4, 2, 5, 9, 13, 18);
            skill("materia_common", 2, v, 3, 5, 5, 4, 9, 13, 18);
            skill("materia_common", 3, v, 3, 3.4, 40, 6, 16, 30);
        }
        ceremony(StyleId.MATERIA, StyleMode.AWAKENED, "materia_awaken", 40, 80, 110, 130, 150);
        hud("materia_cut");
        for (String v : new String[]{"fp", "wide"}) {
            skill("materia_cut", 1, v, 3, 4, 2, 6, 10, 14, 19, 25);
            skill("materia_cut", 2, v, 3, 6, 5, 8, 13, 18);
            skill("materia_cut", 3, v, 3, 5, 40, 12, 22, 30, 42);
            // The mark saves the fighter from the next blow of somebody else.
            scene("materia_cut_5", v, 16, () -> husk(new Vec3(1.6, 0, 1.6)), () -> {
                tap(slot(5));
                Qa.later(16, () -> me(p -> {
                    p.invulnerableTime = 0;
                    p.hurt(p.damageSources().mobAttack(victimOf(p)), 6);
                }));
            }, 8, 5, 12, 18, 21, 25, 30, 36);
            skill("materia_cut", 6, v, 3, 5, 2, 8, 12, 15, 18, 22);
            skill("materia_cut", 7, v, 3, 5, 2, 6, 11, 16, 22, 30);
        }
        kit(StyleId.MATERIA);
        run("safe", () -> me(p -> p.getAbilities().invulnerable = true));
        enter(StyleId.MATERIA, StyleMode.COMMON);
        run("materia pearl", () -> tap(key("key.fightingarts.matter.form")));
        pause(20);
        hud("materia_orb");
        ceremony(StyleId.MATERIA, StyleMode.AWAKENED, "materia_pearl", 60, 120, 180, 230, 280);
        pause(200);
        hud("materia_matter");
        for (String v : new String[]{"wide", "fp"}) {
            skill("materia_matter", 1, v, 3, 4, 2, 6, 10, 14, 19, 25);
            skill("materia_matter", 2, v, 3, 6, 5, 8, 13, 18, 24);
            skill("materia_matter", 3, v, 3, 5, 40, 12, 22, 30, 42);
        }
        // The angel empties the bar and ends the awakened state.
        skill("materia_matter", 6, "f5", -4, 8, 2, 40, 90, 122, 150, 170);
        run("unsafe", () -> me(p -> p.getAbilities().invulnerable = false));
    }

    static void kungfu() {
        kit(StyleId.KUNGFU);
        enter(StyleId.KUNGFU, StyleMode.SIMPLE);
        hud("kungfu_simple");
        ceremony(StyleId.KUNGFU, StyleMode.COMMON, "kungfu_entry", 8, 30, 58);
        hud("kungfu_common");
        basics("kungfu_common");
        for (String v : new String[]{"fp", "side"}) {
            skill("kungfu_common", 1, v, 3, 2, 26, 6, 12, 20);
            skill("kungfu_common", 2, v, 3, 2.4, 2, 6, 14, 22, 28);
        }
        skill("kungfu_common", 4, "side", 3, 4, 2, 4, 10, 16, 24);
        ceremony(StyleId.KUNGFU, StyleMode.AWAKENED, "kungfu_awaken", 14, 34, 48, 56, 78);
        hud("kungfu_awakened");
        Qa.small("kungfu_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("kungfu_awakened", 1, v, 3, 2, 26, 6, 12, 20);
            skill("kungfu_awakened", 2, v, 3, 2.4, 2, 8, 16, 24, 40, 62);
            skill("kungfu_awakened", 3, v, 3, 2.2, 2, 3, 6, 10, 16);
            skill("kungfu_awakened", 5, v, 3, 2.4, 2, 4, 14, 30);
            skill("kungfu_awakened", 6, v, 3, 5.5, 4, 8, 16, 24, 32, 44, 56);
        }
        run("kungfu fists", () -> me(p -> KungFuSkills.input(p, KungFu.SWITCH)));
        pause(20);
        hud("kungfu_fists");
        for (String v : new String[]{"fp", "wide"}) {
            skill("kungfu_fists", 1, v, 3, 2, 26, 6, 12, 20);
            skill("kungfu_fists", 2, v, 3, 2.4, 2, 6, 10, 14, 20);
            skill("kungfu_fists", 3, v, 3, 3, 2, 4, 9, 14);
            skill("kungfu_fists", 5, v, 28, 4, 2, 10, 24, 34, 60);
            skill("kungfu_fists", 6, v, 3, 6, 24, 6, 14, 22);
        }
    }

    static void highwood() {
        kit(StyleId.HIGHWOOD);
        enter(StyleId.HIGHWOOD, StyleMode.SIMPLE);
        hud("highwood_simple");
        ceremony(StyleId.HIGHWOOD, StyleMode.COMMON, "highwood_entry", 20, 40, 60);
        hud("highwood_common");
        for (String v : new String[]{"fp", "side"}) {
            shot("highwood_common_shot", v, 0, () -> {}, 5);
            shot("highwood_common_fan", v, 0, () -> tap(slot(1)), 5);
            shot("highwood_common_bounce", v, 0, () -> tap(slot(3)), 5);
        }
        for (int element = 0; element < 6; element++) {
            int e = element;
            for (String v : new String[]{"fp", "wide"})
                shot("highwood_common_element" + e, v, 0, () -> me(p -> HighwoodSkills.input(p, Highwood.ELEMENT + e)), 6);
        }
        ceremony(StyleId.HIGHWOOD, StyleMode.AWAKENED, "highwood_awaken", 40, 90, 112, 124, 160);
        hud("highwood_awakened");
        Qa.small("highwood_awakened");
        for (String v : new String[]{"fp", "far"}) {
            skill("highwood_awakened", 6, v, 0, 9, 2, 10, 40, 70);
            skill("highwood_awakened", 7, v, 0, 9, 2, 20, 50, 66, 76, 90);
        }
        shot("highwood_awakened_fire", "far", 0, () -> me(p -> HighwoodSkills.input(p, Highwood.ELEMENT)), 10);
    }

    /** Fotos do estilo. [shots:saque] tira todas, [shots:saque_common] so as que comecam assim. */
    static void saque() {
        kit(StyleId.SAQUE);
        for (String v : new String[]{"left", "close"}) scene("saque_worn", v, 3, () -> {}, () -> {}, 0, 4);
        enter(StyleId.SAQUE, StyleMode.SIMPLE);
        hud("saque_simple");
        for (String v : new String[]{"fp", "near", "left"}) scene("saque_idle", v, 3, () -> {}, () -> {}, 0, 0, 20);
        ceremony(StyleId.SAQUE, StyleMode.COMMON, "saque_entry", 8, 14, 20, 24, 28, 34, 42);
        hud("saque_common");
        for (double speed : new double[]{.11, .26}) scene("saque_" + (speed > .2 ? "run" : "walk"), "side", 3, () -> {}, () -> {
            Qa.drive = speed;
            if (speed > .2) mc().player.setSprinting(true);
            Vec3 from = new Vec3(-3, 1.6, .4);
            Qa.look(mc().player.position().add(from), mc().player.position().add(0, 1, 0));
            Qa.follow = from.subtract(0, 1.775, 0);
        }, 30, 14, 17, 20, 23);
        for (String v : new String[]{"fp", "near", "close"})
            scene("saque_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 9, 18), 24, 1, 2, 3, 4, 5, 7, 10, 11, 12, 14, 19, 21, 22, 24, 25, 26, 28, 32);
        for (String v : new String[]{"fp", "near"}) scene("saque_guard", v, 3, () -> {}, () -> mc().options.keyUse.setDown(true), 16, 4, 12);
        for (String v : new String[]{"fp", "wide"}) {
            skill("saque_common", 1, v, 3, 6, 2, 1, 3, 5, 6, 8, 11, 13, 15);
            skill("saque_common", 2, v, 3, 2.6, 2, 1, 3, 4, 5, 7, 9, 11, 15, 18);
            skill("saque_common", 3, v, 14, 4, 2, 2, 5, 9, 12, 13, 15, 18, 24);
        }
        for (String v : new String[]{"fp", "side", "far"}) scene("saque_common_4", v, -3, () -> husk(new Vec3(0, 0, 8)), () -> {
            mc().options.keyHotbarSlots[3].setDown(true);
            me(p -> SaqueSkills.input(p, Saque.VOYAGE));
            if (!v.equals("side")) Qa.later(22, () -> me(p -> StyleService.attack(p, false)));
        }, 26, 2, 5, 8, 10, 13, 16, 19, 23, 26, 29);
        ceremony(StyleId.SAQUE, StyleMode.AWAKENED, "saque_awaken", 10, 22, 34, 46, 56, 60, 62, 65, 70, 80);
        hud("saque_awakened");
        for (String v : new String[]{"near", "left"}) scene("saque_awakened_idle", v, 3, () -> {}, () -> {}, 0, 0);
        for (String v : new String[]{"fp", "wide"}) {
            skill("saque_awakened", 1, v, 3, 6, 2, 3, 5, 7, 11, 13, 15, 18, 24);
            skill("saque_awakened", 2, v, 3, 2.6, 2, 3, 5, 8, 10, 13, 16, 18, 20, 24);
            skill("saque_awakened", 3, v, 14, 4, 2, 5, 12, 14, 18, 21, 23, 27, 31, 33, 36, 42);
            skill("saque_awakened", 5, v, 3, 5, 2, 4, 7, 9, 11, 13, 16, 20, 23, 25, 27, 31);
            skill("saque_awakened", 6, v, 12, 6, 2, 3, 6, 9, 13, 16, 17, 19, 22, 28, 36);
        }
        run("saque refill", () -> me(SantoryuSkills::debugFillAwakening));
        for (String v : new String[]{"fp", "near", "wide", "tall"}) scene("saque_awakened_7", v, 0, () -> ruins(true), () -> cut(-.7, -.42, .7, .42), 2, 4, 12, 20, 27, 33, 34, 35, 37, 41, 48, 56, 62, 64, 68, 74, 82, 92, 104, 125);
        scene("saque_level_7", "fp", 0, () -> ruins(true), () -> cut(-.8, .06, .8, .02), 2, 27, 34, 36, 41, 52, 62, 66, 74, 86, 110);
        run("day", () -> Qa.cmd("time set 3000"));
        for (String v : new String[]{"fp", "wide", "far"}) scene("saque_day_7", v, 0, () -> ruins(true), () -> cut(-.7, -.42, .7, .42), 2, 27, 33, 35, 38, 44, 54, 62, 66, 72, 80, 90, 104, 125);
        scene("saque_steep_7", "wide", 0, () -> ruins(true), () -> cut(-.35, -.8, .35, .8), 2, 35, 44, 62, 70, 80, 95, 120);
        run("saque clean", () -> {
            ruins(false);
            me(p -> {
                var s = StyleService.current(p);
                if (s != null && s.mode() == StyleMode.AWAKENED) return;
                SantoryuSkills.debugFillAwakening(p);
                StyleService.toggle(p, StyleMode.AWAKENED);
            });
        });
        pause(140);
        for (int n : new int[]{1, 2, 3, 5, 6}) skill("saque_day", n, "wide", n == 3 || n == 6 ? 12 : 3, 5, 2, 3, 5, 8, 11, 13, 16, 18, 22, 25, 28);
        scene("saque_day_basic", "close", 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 9, 18), 24, 1, 2, 3, 5, 10, 11, 12, 20, 22, 24, 25, 26);
        run("dusk", () -> Qa.cmd("time set 12800"));
    }

    /** Every drawing of the impact frames, one picture each: [shots:impact_saque], [shots:impact_esgrima] and so on. */
    static void impact() {
        if (Qa.want("impact_saque")) {
            kit(StyleId.SAQUE);
            run("day", () -> Qa.cmd("time set 3000"));
            enter(StyleId.SAQUE, StyleMode.COMMON);
            for (String v : new String[]{"fp", "f5"}) for (int n : new int[]{1, 3}) skill("impact_saque_common", n, v, n == 3 ? 14 : 3, 5, 2, 20, 28);
            enter(StyleId.SAQUE, StyleMode.AWAKENED);
            for (String v : new String[]{"fp", "f5"}) for (int n : new int[]{2, 5, 6}) skill("impact_saque_awakened", n, v, n == 6 ? 12 : 3, n == 2 ? 2.6 : 5, 2, 30, 40);
            for (String v : new String[]{"fp", "f5"}) scene("impact_saque_7", v, 0, () -> {
                ruins(true);
                for (int i = 0; i < 3; i++) husk(new Vec3(i * 2.4 - 2.4, 0, 9 + i % 2));
            }, () -> cut(-.7, -.42, .7, .42), 2, 60, 80);
        }
        if (Qa.want("impact_calm")) {
            kit(StyleId.SAQUE);
            run("calm", () -> { Qa.cmd("time set 3000"); CombatPresentationConfig.CALM_FRAMES.set(true); });
            enter(StyleId.SAQUE, StyleMode.COMMON);
            for (String v : new String[]{"fp", "f5"}) for (int n : new int[]{1, 3}) skill("impact_calm", n, v, n == 3 ? 14 : 3, 5, 2, 20, 28);
            run("not calm", () -> CombatPresentationConfig.CALM_FRAMES.set(false));
        }
        for (StyleId style : new StyleId[]{StyleId.SANTORYU, StyleId.ENXADA, StyleId.MATERIA, StyleId.KUNGFU, StyleId.HIGHWOOD, StyleId.ESGRIMA}) {
            if (!Qa.want("impact_" + style.id())) continue;
            kit(style);
            run("day", () -> Qa.cmd("time set 3000"));
            enter(style, StyleMode.COMMON);
            enter(style, StyleMode.AWAKENED);
            for (int n = 1; n <= 7; n++) skill("impact_" + style.id(), n, n % 2 == 0 ? "f5" : "fp", 3, 3.2, 3, 60, 80);
            if (style == StyleId.ESGRIMA) for (String v : new String[]{"fp", "f5"}) scene("impact_esgrima_silence", v, 3, () -> {
                for (int i = 0; i < 3; i++) husk(new Vec3(i * 1.8 - 1.8, 0, 3 + i % 2));
            }, () -> {
                tap(slot(7));
                Qa.later(5, Qa::releaseAll);
                blowsAt(30, 42);
                Qa.later(60, () -> tap(slot(7)));
            }, 64, 160, 175);
        }
    }

    /** Videos: [shots:film]. A viagem com a mira dando voltas, vista pelo jogador e de fora, e o corte da 7. */
    static void film() {
        kit(StyleId.SAQUE);
        run("day", () -> Qa.cmd("time set 3000"));
        enter(StyleId.SAQUE, StyleMode.COMMON);
        // The software renderer needs a second for the first drawing in each view. That second stays out of the films.
        for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
            run("warm " + camera, () -> {
                Qa.rate(20);
                Qa.own(camera);
                me(SaqueSkills::reset);
                tap(slot(1));
            });
            Qa.pause(60);
        }
        voyage("voyage", "f5");
        for (String v : new String[]{"fp", "f5"}) for (int n : new int[]{1, 3}) Qa.film("impact_" + n, v, n == 3 ? 14 : 3, () -> {
            husk(new Vec3(0, 0, 5));
            husk(new Vec3(1.5, 0, 6.4));
            husk(new Vec3(-1.9, 0, 7.3));
        }, () -> Qa.later(6, () -> tap(slot(n))), 9, 44);
        enter(StyleId.SAQUE, StyleMode.AWAKENED);
        voyage("voyage_awakened", "f5");
        voyage("voyage_awakened", "side");
        for (String v : new String[]{"fp", "f5"}) combo(v);
        for (String v : new String[]{"fp", "wide"}) Qa.film("cut", v, 0, () -> ruins(true), () -> cut(-.7, -.42, .7, .42), 2, 150);
    }

    /** Um combo desperto: 1, tres golpes, 6, 3, 2 e 5, na mesma turma de inimigos. */
    private static void combo(String view) {
        run("refill", () -> me(SantoryuSkills::debugFillAwakening));
        Qa.film("combo", view, 18, () -> {
            for (int i = 0; i < 5; i++) husk(new Vec3((i % 3 - 1) * 1.7, 0, 7 + i / 3 * 1.8));
        }, () -> {
            int[] at = {4, 58, 84, 124, 152}, key = {1, 6, 3, 2, 5};
            for (int i = 0; i < at.length; i++) {
                int n = key[i];
                Qa.later(at[i], () -> tap(slot(n)));
            }
            blowsAt(22, 31, 40);
        }, 4, 200);
    }

    /** O jogador segura a 4 e vai mirando de um lado para o outro, passa pelos inimigos e solta no meio do ultimo grupo. */
    private static void voyage(String name, String view) {
        var path = new java.util.ArrayList<Vec3>();
        boolean awake = name.endsWith("awakened");
        Vec3 at = Vec3.ZERO;
        for (int t = 0; t <= 110; t++) {
            path.add(at);
            at = at.add(Vec3.directionFromRotation(tilt(t), turn(t)).scale(awake ? .82 : .68));
        }
        Qa.film(name, view, 2, () -> {
            Qa.server(w -> {
                for (var p : net.minecraft.core.BlockPos.betweenClosed(-22, -60, 5, 22, -36, 110)) if (!w.getBlockState(p).isAir()) w.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                var stone = net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState();
                for (int i = 12; i < 108; i += 9) {
                    Vec3 c = path.get(i);
                    for (int side : new int[]{-1, 1}) for (int y = 0; y < 4 + i % 4; y++)
                        w.setBlock(net.minecraft.core.BlockPos.containing(c.x + side * 6.5, -60 + y, c.z), stone, 2);
                }
            });
            for (int i : new int[]{16, 34, 52, 70, 88}) {
                husk(path.get(i).multiply(1, 0, 1));
                husk(path.get(i).multiply(1, 0, 1).add(1.7, 0, 1.2));
            }
            for (int i = 0; i < 4; i++) husk(path.get(108).multiply(1, 0, 1).add(i % 2 * 1.6 - .8, 0, i / 2 * 1.6 + .6));
        }, () -> {
            if (view.equals("side")) {
                Vec3 from = new Vec3(-7.5, 3.2, -3.5);
                Qa.look(mc().player.position().add(from), mc().player.position().add(0, 1, 2.5));
                Qa.follow = from.subtract(0, 1.775, 0);
            }
            Qa.later(8, () -> {
                mc().options.keyHotbarSlots[3].setDown(true);
                me(p -> SaqueSkills.input(p, Saque.VOYAGE));
            });
            for (int t = 0; t <= 110; t++) {
                int k = t;
                Qa.later(t + 9, () -> {
                    mc().player.setYRot(turn(k));
                    mc().player.setXRot(tilt(k));
                });
            }
            // O corte de saida no ultimo grupo.
            Qa.later(112, () -> me(p -> StyleService.attack(p, false)));
        }, 116, 150);
    }

    private static float turn(int t) { return (float) (34 * Math.sin(t / 17.0)); }

    private static float tilt(int t) { return (float) (t < 20 ? -7 : t < 60 ? 4 * Math.sin(t / 9.0) : t < 92 ? 1.5 : 6); }

    /** A 7: aperta, espera o circulo, risca devagar e solta no tick 32. */
    private static void cut(double ax, double ay, double bx, double by) {
        me(p -> SaqueSkills.input(p, Saque.CUT));
        for (int t = 14; t < 32; t++) {
            double k = Math.min(1, (t - 14) / 12.0);
            Qa.later(t, () -> fightingarts.client.SaqueClient.pose(ax, ay, ax + (bx - ax) * k, ay + (by - ay) * k));
        }
        Qa.later(32, fightingarts.client.SaqueClient::drop);
    }

    /** Uma torre, uma casa e duas arvores no caminho do corte. */
    private static void ruins(boolean build) {
        Qa.server(w -> {
            var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            for (var p : net.minecraft.core.BlockPos.betweenClosed(-22, -60, 5, 22, -36, 46)) if (!w.getBlockState(p).isAir()) w.setBlock(p, air, 2 | 16 | 32);
            if (!build) return;
            var brick = net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState();
            var plank = net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS.defaultBlockState();
            var log = net.minecraft.world.level.block.Blocks.DARK_OAK_LOG.defaultBlockState();
            var leaf = net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
            for (int y = 0; y < 13; y++) for (int x = -9; x <= -4; x++) for (int z = 10; z <= 15; z++) {
                boolean edge = x == -9 || x == -4 || z == 10 || z == 15;
                if (y == 12 ? edge && (x + z) % 2 == 0 : edge && !(y % 4 == 2 && x == -6) || y == 6) w.setBlock(new net.minecraft.core.BlockPos(x, -60 + y, z), brick, 2);
            }
            for (int y = 0; y < 9; y++) for (int x = 2; x <= 10; x++) for (int z = 13; z <= 20; z++) {
                int roof = y - 5;
                boolean edge = x == 2 || x == 10 || z == 13 || z == 20, corner = (x == 2 || x == 10) && (z == 13 || z == 20);
                if (y < 5 && edge && !(y > 0 && y < 3 && (x == 5 || x == 6) && z == 13)) w.setBlock(new net.minecraft.core.BlockPos(x, -60 + y, z), corner ? log : y == 2 && x % 3 == 1 ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState() : plank, 2);
                if (y >= 5 && Math.min(x - 2, 10 - x) >= roof && (Math.min(x - 2, 10 - x) == roof || y == 8)) w.setBlock(new net.minecraft.core.BlockPos(x, -60 + y, z), net.minecraft.world.level.block.Blocks.BRICKS.defaultBlockState(), 2);
            }
            for (int[] t : new int[][]{{-1, 24}, {-13, 22}}) {
                for (int x = -3; x <= 3; x++) for (int y = 5; y <= 10; y++) for (int z = -3; z <= 3; z++)
                    if (x * x + (y - 8) * (y - 8) * 1.6 + z * z < 10) w.setBlock(new net.minecraft.core.BlockPos(t[0] + x, -60 + y, t[1] + z), leaf, 2);
                for (int y = 0; y < 9; y++) w.setBlock(new net.minecraft.core.BlockPos(t[0], -60 + y, t[1]), log, 2);
            }
        });
    }

    private static void flower(int key) { me(p -> TeatroSkills.input(p, key)); }

    private static void crowd(double z) {
        husk(new Vec3(0, 0, z));
        husk(new Vec3(1.6, 0, z + 1.3));
        husk(new Vec3(-1.7, 0, z + 1.8));
    }

    /** Camera ao lado do lutador, mais perto que side. */
    private static void beside(double x, double y, double z, double ahead) {
        Vec3 from = new Vec3(x, y, z);
        Qa.look(mc().player.position().add(from), mc().player.position().add(0, 1.1, ahead));
        mc().options.hideGui = true;
    }

    private static void raze() { me(p -> BastaoWorks.dismiss(p.serverLevel())); }

    /** O mesmo que beside, olhando para uma altura escolhida. */
    private static void beside(double x, double y, double z, double ahead, double high) {
        beside(x, y, z, ahead);
        Vec3 me = mc().player.position();
        Qa.look(me.add(x, y, z), me.add(0, high, ahead));
    }

    /** O mesmo que beside, mas a camera anda junto com o lutador. */
    private static void along(double x, double y, double z, double ahead) {
        beside(x, y, z, ahead);
        Qa.follow = new Vec3(x, y - 1.775, z);
    }

    private static void walker(double speed) {
        me(p -> {
            var mob = victimOf(p);
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(speed);
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(32);
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(1);
            mob.setNoAi(false);
            mob.setTarget(p);
        });
    }

    /** As cenas do video tour. Uma por skill, em terceira pessoa de perto e em primeira pessoa. */
    private static void tour(StyleMode mode) {
        boolean awake = mode == StyleMode.AWAKENED;
        String name = "teatromovie_tour_" + (awake ? "b" : "a");
        for (String v : new String[]{"side", "fp"}) {
            boolean own = v.equals("fp");
            if (!awake) {
                Qa.film(name + "0", v, 4, () -> crowd(2.4), () -> {
                    if (!own) beside(-3.1, 1.75, .3, 2.1);
                    blowsAt(5, 15, 25);
                }, 4, 50);
                Qa.film(name + "1", v, 4, () -> crowd(6.5), () -> {
                    if (!own) beside(-4.3, 2.0, 1.2, 4.2);
                    me(p -> PaperProps.plant(p, victimOf(p), 3));
                    Qa.later(5, () -> flower(Teatro.KICK));
                }, 4, 44);
                Qa.film(name + "2", v, 4, () -> husk(new Vec3(0, 0, 5)), () -> {
                    if (!own) beside(-3.4, 1.9, 2.6, 1.0);
                    walker(.28);
                    Qa.later(7, () -> flower(Teatro.DOUBLE));
                }, 4, 52);
                Qa.film(name + "3", v, 4, () -> crowd(4.5), () -> {
                    if (!own) beside(-5.0, 2.5, -1.2, 3.4);
                    Qa.later(5, () -> flower(Teatro.WALL));
                    Qa.later(24, () -> flower(Teatro.WALL));
                }, 4, 60);
                Qa.film(name + "31", v, 4, () -> crowd(4.8), () -> {
                    if (!own) beside(-5.0, 2.5, -1.2, 3.4);
                    Qa.later(5, () -> flower(Teatro.WALL));
                    Qa.later(20, () -> flower(Teatro.KICK));
                }, 4, 62);
            } else {
                Qa.film(name + "1", v, 4, () -> crowd(6), () -> {
                    if (!own) beside(-4.9, 2.3, 1.0, 4.4);
                    Qa.later(5, () -> flower(Teatro.KICK));
                }, 4, 50);
                Qa.film(name + "2", v, 4, () -> crowd(5), () -> {
                    if (!own) beside(-4.4, 2.3, .4, 3.0);
                    Qa.later(5, () -> flower(Teatro.DOUBLE));
                    Qa.later(50, () -> flower(Teatro.DOUBLE));
                }, 4, 74);
                Qa.film(name + "3", v, 4, () -> {
                    crowd(4.6);
                    crowd(7.4);
                }, () -> {
                    if (!own) beside(-6.0, 3.0, -1.6, 5.0);
                    Qa.later(5, () -> flower(Teatro.WALL));
                    Qa.later(24, () -> flower(Teatro.WALL));
                }, 4, 70);
                Qa.film(name + "5", v, 4, () -> crowd(4.6), () -> {
                    if (!own) beside(-4.2, 2.1, .6, 4.0);
                    Qa.later(5, () -> flower(Teatro.CAST));
                }, 4, 80);
            }
        }
        if (awake) {
            Qa.film(name + "6", "side", 4, () -> {
                husk(new Vec3(1.9, 0, 1.4));
                husk(new Vec3(1.7, 0, -1.3));
            }, () -> {
                beside(-2.9, 2.0, 2.8, .3);
                Qa.later(5, () -> flower(Teatro.SIGN));
                for (int i = 0; i < 5; i++) Qa.later(24 + i * 11, () -> me(p -> { p.invulnerableTime = 0; p.hurt(p.damageSources().mobAttack(victimOf(p)), 4); }));
            }, 4, 92);
            Qa.film(name + "7", "f5", 9, () -> crowd(4), () -> {
                mc().options.hideGui = true;
                Qa.later(5, () -> flower(Teatro.STAGE));
            }, 4, 122);
            return;
        }
        Qa.film(name + "4", "side", -4, () -> crowd(15), () -> {
            along(-4.6, 2.0, 2.4, 1.0);
            Qa.later(5, () -> flower(Teatro.LEAP));
            Qa.later(16, () -> flower(Teatro.LEAP));
            blowsAt(35);
        }, 4, 64);
        if (!Qa.want("film_" + name + "9_f5")) return;
        run("leave", () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
        Qa.pause(60);
        Qa.film(name + "9", "f5", 4, () -> {}, () -> {
            mc().options.hideGui = true;
            Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
        }, 4, 72);
    }

    /** Videos do Teatro: [shots:teatromovie_combo] e os outros nomes. */
    static void teatromovie() {
        kit(StyleId.TEATRO);
        run("day", () -> Qa.cmd("time set 5000"));
        enter(StyleId.TEATRO, StyleMode.COMMON);
        for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
            run("warm " + camera, () -> {
                Qa.rate(20);
                Qa.own(camera);
                me(TeatroSkills::reset);
                flower(Teatro.KICK);
            });
            Qa.pause(60);
        }
        tour(StyleMode.COMMON);
        for (String v : new String[]{"fp", "side"}) Qa.film("teatromovie_combo", v, 4, () -> crowd(2.4), () -> {
            if (v.equals("side")) beside(-4.2, 1.9, .2, 3);
            blowsAt(6, 16, 26, 50, 60);
            Qa.later(66, () -> flower(Teatro.KICK));
        }, 4, 104);
        for (String v : new String[]{"fp", "side"}) Qa.film("teatromovie_parede", v, 4, () -> crowd(4.6), () -> {
            if (v.equals("side")) beside(-5.2, 2.5, -1.4, 3.4);
            Qa.later(6, () -> flower(Teatro.WALL));
            Qa.later(24, () -> flower(Teatro.KICK));
        }, 4, 76);
        for (String v : new String[]{"fp", "side"}) Qa.film("teatromovie_duble", v, 4, () -> {
            husk(new Vec3(0, 0, 5));
        }, () -> {
            if (v.equals("side")) beside(-4.0, 2.1, 4.8, .8);
            me(p -> {
                var mob = victimOf(p);
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(.28);
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(32);
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(1);
                mob.setNoAi(false);
                mob.setTarget(p);
            });
            Qa.later(8, () -> flower(Teatro.DOUBLE));
            Qa.later(78, () -> flower(Teatro.KICK));
        }, 4, 116);
        for (String v : new String[]{"f5", "far"}) Qa.film("teatromovie_nuvem", v, 2, () -> crowd(15), () -> {
            if (v.equals("far")) beside(-9, 3, -5, 8);
            Qa.later(6, () -> flower(Teatro.LEAP));
            Qa.later(17, () -> flower(Teatro.LEAP));
            blowsAt(36);
        }, 4, 74);
        // Uma criatura com o estilo contra um golem.
        Qa.film("teatromovie_mob", "side", 4, () -> {
            Qa.server(w -> {
                var bandit = net.minecraft.world.entity.EntityType.PILLAGER.create(w);
                bandit.setNoAi(true);
                bandit.setPos(w.players().getFirst().position().add(-1.2, 0, 3.4));
                bandit.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CROSSBOW));
                w.addFreshEntity(bandit);
                var golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(w);
                golem.setNoAi(true);
                golem.setPos(w.players().getFirst().position().add(-1.0, 0, 7.6));
                golem.setYRot(180);
                w.addFreshEntity(golem);
            });
        }, () -> {
            beside(-5.6, 2.6, 3.2, 5.4);
            me(p -> {
                var mob = victimOf(p);
                var golem = p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, p.getBoundingBox().inflate(24)).getFirst();
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(.3);
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(32);
                MobStyles.assign(mob, StyleId.TEATRO);
                MobStyles.opponent(mob).awakeUntil = p.level().getGameTime() + 400;
                mob.setNoAi(false);
                mob.setTarget(golem);
            });
            for (int t = 5; t < 190; t += 5) Qa.later(t, () -> me(p -> {
                for (var mob : p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Pillager.class, p.getBoundingBox().inflate(24)))
                    for (var golem : p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, p.getBoundingBox().inflate(24))) mob.setTarget(golem);
            }));
        }, 4, 190);
        Qa.film("teatromovie_despertar", "f5", 4, () -> {}, () -> {
            me(SantoryuSkills::debugFillAwakening);
            Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
        }, 4, 112);
        enter(StyleId.TEATRO, StyleMode.AWAKENED);
        tour(StyleMode.AWAKENED);
        for (String v : new String[]{"fp", "side"}) Qa.film("teatromovie_clones", v, 4, () -> crowd(6), () -> {
            if (v.equals("side")) beside(-5.5, 2.4, 1, 4);
            Qa.later(6, () -> flower(Teatro.KICK));
        }, 4, 54);
        for (String v : new String[]{"fp", "side"}) Qa.film("teatromovie_elenco", v, 4, () -> crowd(5.6), () -> {
            if (v.equals("side")) beside(-5.2, 2.4, -.6, 4);
            Qa.later(6, () -> flower(Teatro.CAST));
        }, 4, 94);
        for (String v : new String[]{"f5", "side"}) Qa.film("teatromovie_vida", v, 6, () -> {
            for (int i = 0; i < 4; i++) husk(new Vec3((i % 2 * 2 - 1) * 1.1, 0, 1.6 + i / 2 * 1.5));
        }, () -> {
            if (v.equals("side")) beside(-3.6, 2.3, 2.6, 0);
            Qa.later(4, () -> flower(Teatro.SIGN));
            for (int i = 0; i < 5; i++) Qa.later(22 + i * 14, () -> me(p -> { p.invulnerableTime = 0; p.hurt(p.damageSources().mobAttack(victimOf(p)), 4); }));
        }, 4, 104);
        for (String v : new String[]{"f5", "far"}) Qa.film("teatromovie_palco", v, 10, () -> crowd(4), () -> {
            if (v.equals("far")) beside(-9, 5.5, -9, 4);
            Qa.later(5, () -> flower(Teatro.STAGE));
        }, 4, 126);
    }

    /** Fotos do Teatro. [shots:teatro] tira todas, [shots:teatro_common] so as que comecam assim. */
    static void teatro() {
        kit(StyleId.TEATRO);
        run("day", () -> Qa.cmd("time set 5000"));
        enter(StyleId.TEATRO, StyleMode.SIMPLE);
        hud("teatro_simple");
        for (String v : new String[]{"fp", "near", "left"}) scene("teatro_idle", v, 3, () -> {}, () -> {}, 0, 0, 20);
        ceremony(StyleId.TEATRO, StyleMode.COMMON, "teatro_entry", 7, 14, 20, 24, 27, 32, 40, 46);
        hud("teatro_common");
        for (double speed : new double[]{.11, .26}) scene("teatro_" + (speed > .2 ? "run" : "walk"), "side", 3, () -> {}, () -> {
            Qa.drive = speed;
            if (speed > .2) mc().player.setSprinting(true);
            Vec3 from = new Vec3(-3, 1.6, .4);
            Qa.look(mc().player.position().add(from), mc().player.position().add(0, 1, 0));
            Qa.follow = from.subtract(0, 1.775, 0);
        }, 30, 14, 17, 20, 23);
        for (String v : new String[]{"fp", "side"}) {
            scene("teatro_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 2, 3, 4, 6, 11, 12, 13, 14, 16, 23, 25, 26, 28, 34);
            skill("teatro_common", 1, v, 3, 6, 2, 3, 6, 8, 10, 12, 15, 20);
            skill("teatro_common", 2, v, 3, 3, 2, 2, 4, 8, 16, 24);
        }
        for (String v : new String[]{"fp", "side", "wide"}) scene("teatro_common_3", v, 3, () -> husk(new Vec3(0, 0, 4.2)), () -> {
            me(p -> TeatroSkills.input(p, Teatro.WALL));
            Qa.later(18, () -> me(p -> TeatroSkills.input(p, Teatro.WALL)));
        }, 2, 4, 7, 9, 14, 23, 26, 28, 31, 36);
        for (String v : new String[]{"fp", "side"}) scene("teatro_common_31", v, 3, () -> husk(new Vec3(0, 0, 5)), () -> {
            me(p -> TeatroSkills.input(p, Teatro.WALL));
            Qa.later(12, () -> me(p -> TeatroSkills.input(p, Teatro.KICK)));
        }, 2, 16, 19, 21, 24, 28, 34);
        scene("teatro_common_4", "far", -6, () -> husk(new Vec3(0, 0, 14)), () -> {
            me(p -> TeatroSkills.input(p, Teatro.LEAP));
            Qa.later(10, () -> me(p -> TeatroSkills.input(p, Teatro.LEAP)));
            Qa.later(24, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 2, 6, 11, 13, 16, 20, 25, 28, 31, 36);
        scene("teatro_common_cloud", "f5", 8, () -> {}, () -> {
            me(p -> TeatroSkills.input(p, Teatro.LEAP));
            Qa.later(10, () -> me(p -> TeatroSkills.input(p, Teatro.LEAP)));
        }, 2, 11, 12, 14, 17, 21);
        ceremony(StyleId.TEATRO, StyleMode.AWAKENED, "teatro_awaken", 8, 16, 24, 32, 40, 46, 50, 52, 56, 64, 72);
        hud("teatro_awakened");
        for (String v : new String[]{"fp", "side"}) {
            skill("teatro_awakened", 1, v, 3, 6, 2, 3, 6, 9, 12, 15, 18, 24);
            skill("teatro_awakened", 2, v, 3, 5, 2, 3, 10, 20, 30, 40);
            skill("teatro_awakened", 5, v, 3, 6, 2, 8, 12, 15, 17, 20, 25, 30, 35, 40, 45, 50, 54, 58);
            skill("teatro_awakened", 6, v, 3, 4, 2, 4, 7, 10, 14, 20);
        }
        skill("teatro_awakened", 5, "wide", 3, 6, 2, 13, 18, 23, 28, 33, 38, 43, 49, 53);
        scene("teatro_awakened_3", "wide", 3, () -> husk(new Vec3(0, 0, 7.4)), () -> {
            me(p -> TeatroSkills.input(p, Teatro.WALL));
            Qa.later(16, () -> me(p -> TeatroSkills.input(p, Teatro.WALL)));
        }, 2, 8, 14, 22, 26, 29, 33, 37, 41, 46);
        skill("teatro_awakened", 7, "f5", 8, 5, 2, 4, 10, 16, 24, 34, 42, 45, 48, 53, 56, 61, 64, 70, 72, 75, 80, 88, 96);
        skill("teatro_awakened", 7, "far", 8, 5, 2, 24, 46, 54, 62, 72, 82, 90);
    }

    /** Fotos do Flowery. [shots:flowery] tira todas, [shots:flowery_common] so as que comecam assim. */
    static void flowery() {
        kit(StyleId.FLOWERY);
        run("day", () -> Qa.cmd("time set 5000"));
        enter(StyleId.FLOWERY, StyleMode.SIMPLE);
        hud("flowery_simple");
        ceremony(StyleId.FLOWERY, StyleMode.COMMON, "flowery_entry", 8, 16, 20, 22, 26, 32, 40, 48);
        hud("flowery_common");
        ceremony(StyleId.FLOWERY, StyleMode.AWAKENED, "flowery_awaken", 8, 16, 24, 30, 36, 44, 51, 54, 58, 66, 76);
        hud("flowery_awakened");
        // A segunda barra pela metade e cheia, e a faixa dos turnos.
        scene("flowery_fonte_meia", "fp", 4, () -> husk(new Vec3(.4, 0, 6)), () -> me(p -> FlowerySkills.debugDark(p, Flowery.DARK_FULL / 2)), 0, 8);
        scene("flowery_fonte_cheia", "fp", 4, () -> husk(new Vec3(.4, 0, 6)), () -> me(FlowerySkills::debugFillDark), 0, 8);
        scene("flowery_fonte_caixa", "fp", 6, () -> horde(5, 400), () -> { plunge(); tricks(24 + Flowery.PLUNGE_TICKS, 20, 2, 32, 4); }, 0, 60, 90, 104, 120, 135);
    }

    private static void bloom(int key) { me(p -> FlowerySkills.input(p, key)); }

    /** Aperta a tecla em todo branco, de tick em tick, por um tempo. */
    private static void rhythm(int from, int ticks, int key) {
        for (int t = from; t < from + ticks; t++) Qa.later(t, () -> me(p -> {
            var s = FlowerySkills.peek(p);
            int[] white = s.white();
            long age = p.level().getGameTime() - s.start();
            if (white != null && !s.has(Flowery.PRESSED) && age >= white[0] + 2 && age <= white[1]) FlowerySkills.input(p, key);
        }));
    }

    /** As cenas do video tour do Flowery. Uma por skill, em terceira pessoa de perto e em primeira pessoa. */
    private static void floweryTour(StyleMode mode) {
        boolean awake = mode == StyleMode.AWAKENED;
        String name = "flowerymovie_tour_" + (awake ? "b" : "a");
        for (String v : new String[]{"side", "fp"}) {
            boolean own = v.equals("fp");
            if (!awake) {
                Qa.film(name + "0", v, 4, () -> crowd(2.4), () -> {
                    if (!own) beside(-3.1, 1.75, .3, 2.1);
                    blowsAt(5, 14, 24);
                }, 4, 50);
                Qa.film(name + "1", v, 4, () -> crowd(7), () -> {
                    if (!own) beside(-5.2, 2.2, 2.6, 4.2);
                    Qa.later(5, () -> bloom(Flowery.JARONA));
                    rhythm(6, 70, Flowery.JARONA);
                }, 4, 84);
                Qa.film(name + "11", v, 4, () -> crowd(7), () -> {
                    if (!own) beside(-4.9, 2.1, 1.4, 3.6);
                    Qa.later(5, () -> bloom(Flowery.JARONA));
                    Qa.later(8, () -> bloom(Flowery.JARONA));
                }, 4, 52);
                Qa.film(name + "2", v, 4, () -> crowd(5), () -> {
                    if (!own) beside(-5.6, 2.9, -.8, 4.4);
                    Qa.later(5, () -> bloom(Flowery.BAMBOO));
                    Qa.later(34, () -> bloom(Flowery.JARONA));
                }, 4, 80);
                Qa.film(name + "3", v, 4, () -> crowd(6.4), () -> {
                    if (!own) beside(-5.6, 2.8, .2, 4.4);
                    me(p -> { for (var e : p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, p.getBoundingBox().inflate(16))) { e.setNoAi(false); e.removeAllGoals(g -> true); } });
                    Qa.later(5, () -> bloom(Flowery.THORNS));
                    blowsAt(28, 37, 47);
                }, 4, 70);
            } else {
                Qa.film(name + "1", v, 4, () -> crowd(7), () -> {
                    if (!own) beside(-5.6, 2.5, 2.4, 4.2);
                    Qa.later(5, () -> bloom(Flowery.JARONA));
                    rhythm(6, 130, Flowery.JARONA);
                }, 4, 140);
                Qa.film(name + "2", v, 4, () -> crowd(5.4), () -> {
                    if (!own) beside(-6.4, 3.2, 1.4, 5.0);
                    Qa.later(5, () -> bloom(Flowery.BAMBOO));
                    Qa.later(36, () -> bloom(Flowery.JARONA));
                }, 4, 84);
                Qa.film(name + "3", v, 4, () -> crowd(5), () -> {
                    if (!own) beside(-6.2, 2.8, .2, 4.4);
                    me(p -> { for (var e : p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, p.getBoundingBox().inflate(16))) { e.setNoAi(false); e.removeAllGoals(g -> true); } });
                    Qa.later(5, () -> bloom(Flowery.THORNS));
                }, 4, 64);
                Qa.film(name + "5", v, 4, () -> crowd(5), () -> {
                    if (!own) beside(-4.8, 2.5, .2, 3.8);
                    Qa.later(5, () -> bloom(Flowery.FRIENDS));
                }, 4, 104);
                Qa.film(name + "6", v, 4, () -> crowd(6), () -> {
                    if (!own) beside(-5.4, 2.7, -.2, 3.8);
                    Qa.later(5, () -> bloom(Flowery.COPIES));
                }, 4, 84);
            }
        }
        if (awake) {
            Qa.film(name + "7", "f5", 9, () -> crowd(4), () -> {
                mc().options.hideGui = true;
                Qa.later(5, () -> bloom(Flowery.LAST));
                rhythm(6, 120, Flowery.LAST);
            }, 4, 158);
            return;
        }
        Qa.film(name + "4", "side", -4, () -> crowd(15.5), () -> {
            along(-5.0, 1.2, 2.4, 1.0);
            Qa.later(5, () -> bloom(Flowery.LEAP));
            for (int t : new int[]{15, 26}) Qa.later(t, () -> bloom(Flowery.LEAP));
            blowsAt(42);
        }, 4, 88);
        if (!Qa.want("film_" + name + "9_f5")) return;
        run("leave", () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
        Qa.pause(60);
        Qa.film(name + "9", "f5", 4, () -> {}, () -> {
            mc().options.hideGui = true;
            Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
        }, 4, 72);
    }

    /** Inimigos de verdade em volta: bravos e com vida de sobra, ou fracos para virarem recrutas. */
    private static void horde(int count, double life) {
        Qa.server(w -> {
            var me = w.players().getFirst();
            for (int i = 0; i < count; i++) {
                var type = java.util.List.of(net.minecraft.world.entity.EntityType.HUSK, net.minecraft.world.entity.EntityType.BOGGED, net.minecraft.world.entity.EntityType.HUSK, net.minecraft.world.entity.EntityType.PILLAGER).get(i % 4);
                var mob = (net.minecraft.world.entity.Mob) type.create(w);
                double a = Math.toRadians(-60 + 120.0 * i / Math.max(1, count - 1));
                mob.setPos(me.position().add(Math.sin(a) * 9, 0, Math.cos(a) * 9));
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(life);
                mob.setHealth((float) life);
                // Parados ate a fonte abrir, para ninguem acertar ele no meio da cena.
                mob.setNoAi(true);
                mob.setYRot(180);
                mob.setYHeadRot(180);
                mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_BUTTON));
                mob.setPersistenceRequired();
                w.addFreshEntity(mob);
            }
        });
    }

    private static void plunge() {
        me(p -> {
            p.setHealth(p.getMaxHealth());
            FlowerySkills.debugFillDark(p);
            StyleService.toggle(p, StyleMode.AWAKENED);
        });
        Qa.later(Flowery.PLUNGE_TICKS, () -> me(p -> {
            for (var mob : p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(24), m -> m instanceof net.minecraft.world.entity.monster.Enemy)) {
                mob.setNoAi(false);
                mob.setTarget(p);
            }
        }));
    }

    /** As teclas da vez dele. keys: tick, tecla, tick, tecla... contados do comeco da caixa. */
    private static void tricks(int from, int... keys) {
        for (int i = 0; i < keys.length; i += 2) {
            int key = keys[i + 1];
            Qa.later(from + keys[i], () -> me(p -> { SantoryuSkills.debugReset(p); FlowerySkills.input(p, key); }));
        }
    }

    /** O segundo despertar: [shots:flowerymovie_fonte_...]. */
    private static void fountain() {
        // A caixa abre 24 + 45 ticks depois do V.
        int box = 24 + Flowery.PLUNGE_TICKS + 2;
        Runnable again = () -> {
            run("closed", () -> me(p -> { FlowerySkills.reset(p); FloweryFountain.forget(p); }));
            Qa.pause(20);
            enter(StyleId.FLOWERY, StyleMode.AWAKENED);
        };
        for (String v : new String[]{"f5", "side"}) {
            boolean f5 = v.equals("f5");
            Qa.film("flowerymovie_fonte_abre", v, 10, () -> horde(5, 400), () -> {
                if (!f5) beside(5.2, 2.3, 5.6, .8);
                Qa.later(4, () -> plunge());
            }, 4, 120);
            if (Qa.want("film_flowerymovie_fonte_abre_" + v)) again.run();
        }
        String[] names = {"", "jaronas", "bambu", "espinhos", "facas", "amigos", "luvas", "final"};
        for (int key = 1; key <= 7; key++) {
            int k = key;
            Qa.film("flowerymovie_fonte_" + names[key], "side", 20, () -> horde(5, 400), () -> {
                beside(10.5, 6.4, 2.5, 8.5);
                Qa.later(4, () -> plunge());
                tricks(box, 24, k);
            }, 4, box + 30 + FloweryTricks.LENGTH[key]);
            if (Qa.want("film_flowerymovie_fonte_" + names[key] + "_side")) again.run();
        }
        for (String v : new String[]{"f5", "fp", "side"}) {
            Qa.film("flowerymovie_fonte_luta", v, 14, () -> horde(7, 90), () -> {
                if (v.equals("side")) beside(11.5, 7, 1.5, 7.5);
                Qa.later(4, () -> plunge());
                tricks(box, 16, 1, 34, 4, 62, 2, 90, 5, 130, 7);
                // Na vez deles ele luta junto com os recrutas.
                Qa.later(box + 262, () -> me(p -> FlowerySkills.input(p, Flowery.JARONA)));
                rhythm(box + 264, 60, Flowery.JARONA);
            }, 4, box + 350);
            if (Qa.want("film_flowerymovie_fonte_luta_" + v)) again.run();
        }
        // Alguem fecha a fonte na vez deles, e antes disso ele cai e volta.
        Qa.film("flowerymovie_fonte_volta", "f5", 10, () -> horde(3, 400), () -> {
            Qa.later(4, () -> plunge());
            Qa.later(box + 20, () -> me(p -> p.hurt(p.damageSources().magic(), 900)));
        }, 4, box + 80);
        if (Qa.want("film_flowerymovie_fonte_volta_f5")) again.run();
        Qa.film("flowerymovie_fonte_fecha", "f5", 10, () -> horde(3, 400), () -> {
            Qa.later(4, () -> plunge());
            for (int i = 0; i < FloweryFountain.SEAL; i++) Qa.later(box + 30 + i * 4, () -> me(FloweryFountain::debugCrack));
        }, 4, box + 110);
        if (Qa.want("film_flowerymovie_fonte_fecha_f5")) again.run();
    }

    /** Os tres chutes do clique em terceira pessoa, parado e andando: [shots:film_flowerymovie_chute]. */
    private static void kicks(String mode) {
        if (!Qa.want("film_flowerymovie_chute")) return;
        // Chao claro: a bota do boneco some no escuro.
        run("light floor", () -> Qa.cmd("fill -13 -61 -13 13 -61 26 minecraft:smooth_sandstone"));
        for (String v : new String[]{"side", "f5"}) {
            Qa.film("flowerymovie_chute_" + mode + "parado", v, 8, () -> crowd(2.3), () -> {
                mc().options.hideGui = true;
                if (v.equals("side")) beside(-2.9, 1.5, .5, 1.3);
                blowsAt(5, 15, 25);
            }, 4, 46);
            Qa.film("flowerymovie_chute_" + mode + "andando", v, 8, () -> {}, () -> {
                mc().options.hideGui = true;
                if (v.equals("side")) { along(-3.0, 1.5, .5, 1.0); Qa.drive = .11; }
                else mc().options.keyUp.setDown(true);
                blowsAt(6, 16, 26, 44, 54);
            }, 62, 64);
        }
        run("dark floor", Qa::stage);
    }

    /** Videos do Flowery: [shots:flowerymovie_tour_a1] e os outros nomes. */
    static void flowerymovie() {
        kit(StyleId.FLOWERY);
        run("day", () -> Qa.cmd("time set 5000"));
        if (Qa.want("film_flowerymovie_skate_side") || Qa.want("film_flowerymovie_skate_f5")) {
            enter(StyleId.FLOWERY, StyleMode.SIMPLE);
            for (String v : new String[]{"side", "f5"}) Qa.film("flowerymovie_skate", v, 6, () -> {}, () -> {
                mc().options.hideGui = true;
                if (v.equals("side")) { along(-3.6, 1.5, 1.8, .6); Qa.drive = .26; }
                mc().options.keyUp.setDown(true);
                mc().options.keySprint.setDown(true);
                Qa.later(28, () -> mc().options.keyJump.setDown(true));
                Qa.later(31, () -> mc().options.keyJump.setDown(false));
                Qa.later(58, () -> mc().options.keyUp.setDown(false));
                Qa.later(58, () -> mc().options.keySprint.setDown(false));
            }, 58, 66);
        }
        enter(StyleId.FLOWERY, StyleMode.COMMON);
        kicks("");
        for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
            run("warm " + camera, () -> {
                Qa.rate(20);
                Qa.own(camera);
                me(FlowerySkills::reset);
                bloom(Flowery.JARONA);
            });
            Qa.pause(60);
        }
        floweryTour(StyleMode.COMMON);
        // Ele e defendido no branco e cai.
        Qa.film("flowerymovie_tombo", "side", 4, () -> husk(new Vec3(0, 0, 7)), () -> {
            beside(-4.6, 2.0, 1.6, 3.8);
            me(p -> {
                victimOf(p).setNoAi(false);
                victimOf(p).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
                victimOf(p).setTarget(p);
                victimOf(p).setYRot(180);
                victimOf(p).setYHeadRot(180);
            });
            Qa.later(5, () -> bloom(Flowery.JARONA));
            Qa.later(12, () -> me(p -> MobStyles.assign(victimOf(p), StyleId.KUNGFU)));
            for (int t = 13; t < 24; t++) Qa.later(t, () -> me(p -> {
                var foe = victimOf(p);
                foe.setTarget(p);
                foe.setYRot(180);
                foe.setYHeadRot(180);
                foe.setYBodyRot(180);
                var goal = MobStyles.opponent(foe);
                if (goal == null) return;
                long now = p.level().getGameTime();
                if (goal.guardUntil <= now) goal.guardStart = now;
                goal.guardUntil = now + 6;
                goal.parryUntil = 0;
            }));
        }, 4, 64);
        // Uma criatura com o estilo contra um golem.
        Qa.film("flowerymovie_mob", "side", 4, () -> {
            Qa.server(w -> {
                var bogged = net.minecraft.world.entity.EntityType.BOGGED.create(w);
                bogged.setNoAi(true);
                bogged.setPos(w.players().getFirst().position().add(-1.2, 0, 3.4));
                bogged.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW));
                bogged.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
                w.addFreshEntity(bogged);
                var golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(w);
                golem.setNoAi(true);
                golem.setPos(w.players().getFirst().position().add(-1.0, 0, 7.6));
                golem.setYRot(180);
                w.addFreshEntity(golem);
            });
        }, () -> {
            beside(-5.6, 2.6, 3.2, 5.4);
            me(p -> {
                var mob = victimOf(p);
                var golem = p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, p.getBoundingBox().inflate(24)).getFirst();
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(.3);
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(32);
                MobStyles.assign(mob, StyleId.FLOWERY);
                MobStyles.opponent(mob).awakeUntil = p.level().getGameTime() + 400;
                mob.setNoAi(false);
                mob.setTarget(golem);
            });
            for (int t = 5; t < 190; t += 5) Qa.later(t, () -> me(p -> {
                for (var mob : p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Bogged.class, p.getBoundingBox().inflate(24)))
                    for (var golem : p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, p.getBoundingBox().inflate(24))) mob.setTarget(golem);
            }));
        }, 4, 190);
        // O mesmo despertar virado para outro lado e olhando para baixo: o branco cobre a tela inteira de qualquer angulo.
        if (Qa.want("film_flowerymovie_lado_f5")) {
            Qa.film("flowerymovie_lado", "f5", 4, () -> me(p -> p.connection.teleport(p.getX(), p.getY(), p.getZ(), 115, 32)), () -> {
                me(SantoryuSkills::debugFillAwakening);
                Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
            }, 4, 90);
            run("leave", () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
            Qa.pause(60);
            enter(StyleId.FLOWERY, StyleMode.COMMON);
        }
        Qa.film("flowerymovie_despertar", "f5", 4, () -> {}, () -> {
            me(SantoryuSkills::debugFillAwakening);
            Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
        }, 4, 112);
        enter(StyleId.FLOWERY, StyleMode.AWAKENED);
        kicks("desperto_");
        floweryTour(StyleMode.AWAKENED);
        fountain();
    }

    /** Fotos do estilo. [shots:diable] tira todas, [shots:diable_common] so as que comecam assim. */
    static void diable() {
        kit(StyleId.DIABLE);
        enter(StyleId.DIABLE, StyleMode.SIMPLE);
        hud("diable_simple");
        ceremony(StyleId.DIABLE, StyleMode.COMMON, "diable_entry", 12, 24, 30, 36, 42, 50);
        hud("diable_common");
        for (String v : new String[]{"fp", "side"})
            scene("diable_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 2, 3, 5, 12, 13, 15, 23, 25, 26, 28, 32);
        for (String v : new String[]{"fp", "side"}) {
            skill("diable_common", 1, v, 3, 5, 2, 3, 5, 7, 9, 13, 17, 19, 22);
            skill("diable_common", 2, v, 3, 4, 2, 4, 8, 12, 15, 17, 19, 22, 28);
            skill("diable_common", 3, v, 3, 2.6, 2, 5, 7, 10, 14, 18, 23, 25);
        }
        scene("diable_common_4", "far", -6, () -> husk(new Vec3(0, 0, 14)), () -> sky(8, 15, 22, 29), 2, 4, 9, 11, 16, 18, 23, 30, 34, 38, 42, 46);
        scene("diable_common_4", "fp", -6, () -> husk(new Vec3(0, 0, 14)), () -> sky(8, 15, 22), 2, 4, 9, 16, 23, 30, 34);
        run("volta", () -> Qa.home(4));
        ceremony(StyleId.DIABLE, StyleMode.AWAKENED, "diable_awaken", 14, 26, 34, 42, 48, 53, 56, 62, 72, 86);
        hud("diable_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            scene("diable_awakened_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 3, 5, 13, 15, 25, 26, 28);
            skill("diable_awakened", 1, v, 3, 6, 2, 4, 8, 13, 17, 19, 22, 26);
            skill("diable_awakened", 2, v, 3, 4, 2, 8, 14, 18, 20, 22, 26, 36, 48);
            skill("diable_awakened", 3, v, 3, 4, 2, 6, 10, 16, 22, 27, 30);
            skill("diable_awakened", 5, v, 3, 2.6, 2, 9, 16, 24, 32, 40, 44, 48, 54);
            skill("diable_awakened", 6, v, 3, 5, 2, 7, 10, 14, 18, 24, 26, 30, 38);
            skill("diable_awakened", 7, v, 3, 5, 2, 8, 14, 20, 27, 31, 37, 43, 50, 52, 56, 62, 70, 80);
        }
    }

    /** Salta e chuta o ar nestes ticks; depois do ultimo, mergulha. */
    private static void sky(int... ticks) {
        me(p -> DiableSkills.input(p, Diable.LEAP));
        for (int t : ticks) Qa.later(t, () -> me(p -> DiableSkills.input(p, Diable.LEAP)));
        Qa.later(ticks[ticks.length - 1] + 6, () -> me(p -> StyleService.attack(p, false)));
    }

    private static void kick(int key) { me(p -> DiableSkills.input(p, key)); }

    /** Um video por golpe: [shots:film_diablemovie]. a = comum, b = desperto. */
    /** Hell Memories: a vida cai, ele pega fogo, e o Concasse vira a bola de fogo. */
    private static void hell(String name) {
        for (String v : new String[]{"side", "fp", "f5"}) {
            Runnable low = () -> Qa.later(5, () -> me(p -> p.setHealth(5)));
            Qa.film(name, v, 4, () -> { me(p -> p.setHealth(p.getMaxHealth())); crowd(4.2); }, () -> {
                if (v.equals("side")) beside(-5.2, 2.0, 0, 2.6);
                if (v.equals("f5")) { beside(1.5, 1.5, 3.4, 0); }
                low.run();
                if (!v.equals("f5")) Qa.later(36, () -> kick(Diable.CONCASSE));
            }, 4, v.equals("f5") ? 44 : 100);
        }
        run("heal " + name, () -> me(p -> p.setHealth(p.getMaxHealth())));
    }

    // ---------------------------------------------------------------- juice: o mesmo golpe, antes e depois
    private static void click(int... ticks) {
        for (int t : ticks) {
            Qa.later(t, () -> tap(mc().options.keyAttack));
            Qa.later(t + 1, () -> mc().options.keyAttack.setDown(false));
        }
    }

    private static void press(int at, int key, int hold) {
        Qa.later(at, () -> tap(slot(key)));
        Qa.later(at + hold, () -> slot(key).setDown(false));
    }

    /** Uma parede atras dos inimigos, com a face em z. */
    private static void rampart(int z) {
        Qa.server(w -> {
            for (var p : net.minecraft.core.BlockPos.betweenClosed(-5, -60, z, 5, -56, z + 1))
                w.setBlockAndUpdate(p, (p.getX() + p.getY()) % 3 == 0 ? net.minecraft.world.level.block.Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
        });
    }

    /** {tecla, por quantos ticks segurar, distancia da turma, duracao do filme} */
    private static int[][] juiceSkills(StyleId style, boolean awake) {
        return switch (style) {
            case SANTORYU -> awake ? new int[][]{{2, 2, 3, 56}, {7, 2, 11, 84}} : new int[][]{{1, 2, 5, 52}, {2, 2, 3, 34}, {3, 2, 5, 78}};
            case ENXADA -> awake ? new int[][]{{2, 2, 4, 44}, {5, 2, 5, 60}} : new int[][]{{2, 2, 3, 40}, {3, 2, 2, 46}};
            case MATERIA -> awake ? new int[][]{{1, 2, 4, 56}, {6, 2, 6, 48}} : new int[][]{{1, 2, 4, 48}, {2, 5, 6, 44}, {3, 40, 3, 64}};
            case KUNGFU -> awake ? new int[][]{{3, 2, 2, 40}, {6, 4, 6, 84}} : new int[][]{{1, 26, 2, 46}, {2, 2, 2, 58}};
            case HIGHWOOD -> awake ? new int[][]{{7, 2, 9, 96}} : new int[][]{{1, 2, 7, 60}};
            case ESGRIMA -> awake ? new int[][]{{5, 2, 4, 66}} : new int[][]{{2, 2, 4, 40}, {3, 2, 5, 40}};
            case SAQUE -> awake ? new int[][]{{3, 2, 4, 60}, {5, 2, 5, 52}} : new int[][]{{1, 2, 6, 44}, {2, 2, 2, 44}, {3, 2, 4, 44}};
            case TEATRO -> awake ? new int[][]{{3, 2, 3, 60}, {5, 2, 5, 84}} : new int[][]{{1, 2, 6, 46}, {3, 2, 3, 48}};
            case FLOWERY -> awake ? new int[][]{{6, 2, 5, 80}, {7, 2, 6, 140}} : new int[][]{{1, 2, 6, 50}, {2, 2, 4, 46}, {3, 2, 5, 50}};
            case DIABLE -> awake ? new int[][]{{3, 2, 3, 52}, {5, 2, 3, 74}, {6, 2, 4, 60}} : new int[][]{{1, 2, 5, 44}, {2, 2, 4, 50}, {3, 2, 2, 46}};
            default -> awake ? new int[][]{{5, 2, 4, 70}, {7, 2, 5, 90}} : new int[][]{{1, 2, 5, 50}, {2, 2, 4, 50}, {3, 2, 3, 50}};
        };
    }

    private static void juiceReset(net.minecraft.server.level.ServerPlayer p) {
        SantoryuSkills.debugReset(p);
        EnxadaSkills.debugReset(p);
        MatterSkills.debugReset(p);
        KungFuSkills.reset(p);
        HighwoodSkills.reset(p);
        EsgrimaSkills.reset(p);
        DiableSkills.reset(p);
        FlowerySkills.reset(p);
        TeatroSkills.reset(p);
        SaqueSkills.reset(p);
    }

    /** [shots:film_juice_saque] filma os golpes do estilo em primeira e terceira pessoa. film_juice_final e film_juice_wall sao as duas cenas novas. */
    static void juice() {
        var final_ = java.util.Map.of("santoryu", StyleId.SANTORYU, "saque", StyleId.SAQUE, "diable", StyleId.DIABLE, "esgrima", StyleId.ESGRIMA);
        for (StyleId style : StyleId.values()) {
            String id = "juice_" + style.id();
            boolean last = final_.containsKey(style.id()) && Qa.want("film_juice_final_" + style.id()), wall = Qa.want("film_juice_wall_" + style.id());
            if (!Qa.want("film_" + id) && !last && !wall) continue;
            kit(style);
            run("day", () -> {
                Qa.cmd("time set 3000");
                // The same clock from the first blow on. A series that begins on the other clock would never end here.
                Qa.filmClock();
            });
            enter(style, StyleMode.COMMON);
            // O primeiro desenho de cada efeito demora no servidor. Ele fica fora dos filmes.
            for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
                run("warm " + camera, () -> {
                    Qa.rate(20);
                    Qa.own(camera);
                    husk(new Vec3(0, 0, 2.2));
                    me(QaScenes::juiceReset);
                    click(4, 14, 24);
                    press(40, 1, 2);
                });
                Qa.pause(90);
            }
            for (String v : new String[]{"fp", "f5"}) {
                double tilt = v.equals("fp") ? 4 : 9;
                if (last) Qa.film("juice_final_" + style.id(), v, tilt, () -> {
                    husk(new Vec3(-.9, 0, 2.3), 9);
                    husk(new Vec3(.9, 0, 2.3), 9);
                    husk(new Vec3(0, 0, 2.5), 16);
                }, () -> {
                    click(5, 15, 25);
                    // Whoever still stands falls to the blow that closes the combo, in every style.
                    Qa.later(22, () -> Qa.server(w -> w.getEntities(net.minecraft.world.entity.EntityType.HUSK, h -> h.isAlive()).forEach(h -> h.setHealth(1))));
                }, 4, 74);
                if (wall) Qa.film("juice_wall_" + style.id(), v, tilt, () -> {
                    rampart(4);
                    husk(new Vec3(0, 0, 2.4));
                }, () -> click(5, 15, 25), 4, 62);
                if (wall) run("open", () -> Qa.server(w -> {
                    for (var p : net.minecraft.core.BlockPos.betweenClosed(-5, -60, 4, 5, -56, 6)) w.setBlockAndUpdate(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }));
            }
            if (!Qa.want("film_" + id)) continue;
            for (boolean awake : new boolean[]{false, true}) {
                String name = id + (awake ? "_b" : "_a");
                if (awake) enter(style, StyleMode.AWAKENED);
                for (String v : new String[]{"fp", "f5"}) {
                    double tilt = v.equals("fp") ? 4 : 9;
                    if (!awake || style == StyleId.DIABLE) Qa.film(name + "0", v, tilt, () -> {
                        double z = style == StyleId.HIGHWOOD ? 8 : 2.3;
                        husk(new Vec3(0, 0, z));
                        husk(new Vec3(1.5, 0, z + .8));
                        husk(new Vec3(-1.5, 0, z + .9));
                    }, () -> {
                        if (style != StyleId.HIGHWOOD) click(5, 15, 25, 46, 56, 66);
                        else for (int t : new int[]{4, 42}) {
                            Qa.later(t, () -> tap(mc().options.keyAttack));
                            Qa.later(t + 24, () -> mc().options.keyAttack.setDown(false));
                        }
                    }, style == StyleId.HIGHWOOD ? 80 : 4, 88);
                    int n = 1;
                    for (int[] s : juiceSkills(style, awake)) {
                        Qa.film(name + n++, v, tilt, () -> {
                            husk(new Vec3(0, 0, s[2]));
                            husk(new Vec3(1.5, 0, s[2] + 1.2));
                            husk(new Vec3(-1.7, 0, s[2] + 1.6));
                        }, () -> {
                            press(5, s[0], s[1]);
                            // The first skill of the bow only changes the next arrow.
                            if (style == StyleId.HIGHWOOD && s[0] == 1) {
                                Qa.later(9, () -> tap(mc().options.keyAttack));
                                Qa.later(33, () -> mc().options.keyAttack.setDown(false));
                            }
                        }, style == StyleId.HIGHWOOD && s[0] == 1 ? 40 : s[1] + 6, s[3]);
                    }
                }
            }
        }
    }

    /** Tecla, ticks que ela fica apertada, distancia do inimigo e duracao, de cada skill. O grupo c e a outra forma do estilo. */
    private static double[][] every(StyleId style, char group) {
        return switch (style) {
            case SANTORYU -> group == 'a' ? new double[][]{{1, 2, 5, 62}, {2, 2, 2.8, 42}, {3, 2, 5, 84}, {4, 2, 9, 46}}
                    : new double[][]{{1, 2, 5, 62}, {2, 2, 2.8, 62}, {3, 2, 5, 92}, {5, 26, 8, 62}, {7, 2, 11, 100}, {6, 2, 6, 120}};
            case ENXADA -> group == 'a' ? new double[][]{{1, 24, 6, 56}, {2, 2, 2.6, 46}, {3, 2, 2.4, 52}, {4, 26, 10, 60}}
                    : new double[][]{{1, 24, 6, 72}, {2, 2, 5, 52}, {3, 2, 2.4, 74}, {4, 26, 10, 64}, {5, 2, 5, 70}, {6, 10, 6, 90}, {7, 12, 7, 110}, {8, 2, 6, 64}};
            case MATERIA -> group == 'a' ? new double[][]{{1, 2, 4, 50}, {2, 5, 5, 46}, {3, 40, 3.2, 66}, {4, 2, 8, 46}}
                    : group == 'b' ? new double[][]{{1, 2, 4, 58}, {2, 5, 6, 48}, {3, 40, 4, 70}, {5, 8, 5, 56}, {6, 8, 2, 62}, {7, 2, 5, 70}}
                    : new double[][]{{1, 2, 4, 58}, {2, 5, 6, 52}, {3, 40, 4, 70}, {4, 2, 8, 110}, {5, 8, 5, 76}, {7, 2, 5, 420}, {6, 2, 9, 270}};
            case KUNGFU -> group == 'a' ? new double[][]{{1, 26, 2, 50}, {2, 2, 2.4, 62}, {4, 2, 6, 62}}
                    : group == 'b' ? new double[][]{{1, 26, 2, 50}, {2, 2, 2.4, 74}, {3, 2, 2.2, 46}, {5, 2, 2.4, 70}, {6, 4, 5.5, 88}}
                    : new double[][]{{1, 26, 2, 50}, {2, 2, 2.4, 50}, {3, 2, 3, 44}, {5, 2, 4, 90}, {6, 30, 6, 60}};
            case HIGHWOOD -> group == 'a' ? new double[][]{{1, 2, 7, 64}, {2, 2, 7, 64}, {3, 2, 7, 64}, {4, 2, 8, 50}} : new double[][]{{5, 2, 8, 70}, {6, 2, 9, 100}, {7, 2, 9, 116}};
            case ESGRIMA -> group == 'a' ? new double[][]{{1, 2, 6, 50}, {2, 2, 4, 46}, {3, 2, 6, 48}, {4, 12, 8, 50}}
                    : new double[][]{{1, 2, 6, 54}, {2, 2, 4, 48}, {3, 2, 6, 50}, {5, 2, 5, 76}, {6, 2, 4, 190}, {7, 2, 3, 136}};
            case SAQUE -> group == 'a' ? new double[][]{{1, 2, 6, 44}, {2, 2, 2.6, 46}, {3, 2, 4, 48}, {4, 24, 8, 56}}
                    : new double[][]{{1, 2, 6, 50}, {2, 2, 2.6, 56}, {3, 2, 4, 66}, {5, 2, 5, 60}, {6, 2, 6, 64}, {7, 2, 6, 150}};
            case TEATRO -> group == 'a' ? new double[][]{{1, 2, 6, 50}, {2, 2, 3, 54}, {3, 2, 3.4, 56}, {4, 2, 9, 56}}
                    : new double[][]{{1, 2, 6, 54}, {2, 2, 5, 70}, {3, 2, 5, 66}, {5, 2, 6, 92}, {6, 2, 4, 56}, {7, 2, 5, 120}};
            case FLOWERY -> group == 'a' ? new double[][]{{1, 2, 6, 84}, {2, 2, 5, 80}, {3, 2, 5, 64}, {4, 2, 9, 60}}
                    : new double[][]{{1, 2, 6, 130}, {2, 2, 5, 84}, {3, 2, 5, 64}, {5, 2, 5, 104}, {6, 2, 5, 84}, {7, 2, 4, 158}};
            case DIABLE -> group == 'a' ? new double[][]{{1, 2, 5, 48}, {2, 2, 4, 54}, {3, 2, 2.6, 50}, {4, 2, 9, 60}}
                    : new double[][]{{1, 2, 5, 58}, {2, 2, 4, 82}, {3, 2, 3.2, 56}, {5, 2, 3, 84}, {6, 2, 4, 64}, {7, 2, 5, 106}};
            // Estilo novo: um ensaio generico. Acerte tecla, distancia e duracao quando o estilo tiver as skills dele.
            default -> group == 'a' ? new double[][]{{1, 2, 4, 60}, {2, 2, 4, 60}, {3, 2, 4, 60}, {4, 2, 6, 60}}
                    : new double[][]{{1, 2, 4, 70}, {2, 2, 4, 70}, {3, 2, 4, 70}, {5, 2, 4, 80}, {6, 2, 4, 90}, {7, 2, 4, 120}};
        };
    }

    /** O despertar com asas, desde a perola. */
    private static void winged(StyleId style, String name) {
        kit(style);
        run("safe", () -> me(p -> p.getAbilities().invulnerable = true));
        enter(style, StyleMode.COMMON);
        run("pearl", () -> me(p -> { if (!MatterSkills.matter(p)) mc().execute(() -> tap(key("key.fightingarts.matter.form"))); }));
        Qa.pause(20);
        run("refill", () -> me(SantoryuSkills::debugFillAwakening));
        Qa.film(name + "w", "f5", 6, () -> {}, () -> Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED))), 4, 350);
        Qa.step(name + " awake", () -> {
            Qa.rate(100);
            if (!Qa.active(StyleMode.AWAKENED)) me(p -> {
                SantoryuSkills.debugFillAwakening(p);
                if (StyleService.current(p).mode() != StyleMode.AWAKENED) StyleService.toggle(p, StyleMode.AWAKENED);
            });
        }, () -> Qa.active(StyleMode.AWAKENED), 60);
        Qa.pause(200);
    }

    /**
     * [shots:film_sons_santoryu] filma o estilo inteiro para ouvir os sons: a0 os golpes, a1 a a4 as skills, w o despertar, b0 a b8 as despertas.
     * [shots:film_sons_santoryu_b7] so a skill 7.
     */
    static void sons() {
        for (StyleId style : StyleId.values()) {
            String id = "sons_" + style.id();
            if (!Qa.want("film_" + id)) continue;
            kit(style);
            run("day", () -> {
                Qa.cmd("time set 3000");
                Qa.filmClock();
            });
            enter(style, StyleMode.COMMON);
            run("warm", () -> {
                Qa.rate(20);
                Qa.own(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                husk(new Vec3(0, 0, 2.2));
                click(4, 14, 24);
                press(40, 1, 2);
            });
            Qa.pause(90);
            for (char group : new char[]{'a', 'b', 'c'}) {
                if (group == 'c' && style != StyleId.MATERIA && style != StyleId.KUNGFU) continue;
                String name = id + "_" + group;
                if (group == 'b') {
                    if (style == StyleId.MATERIA && !Qa.want("film_" + name) && (Qa.want("film_" + id + "_c") || Qa.want("film_" + id + "_c6_f5"))) continue;
                    if (style == StyleId.MATERIA) {
                        // A ultima skill deixa o corpo preso na parede.
                        kit(style);
                        enter(style, StyleMode.COMMON);
                        Qa.pause(20);
                    }
                    run("refill", () -> me(SantoryuSkills::debugFillAwakening));
                    Qa.film(id + "_w", "f5", 6, () -> {}, () -> Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED))), 4, style == StyleId.ENXADA ? 190 : style == StyleId.MATERIA || style == StyleId.HIGHWOOD ? 170 : 112);
                    Qa.step(name + " awake", () -> {
                        Qa.rate(100);
                        if (!Qa.active(StyleMode.AWAKENED)) me(p -> {
                            SantoryuSkills.debugFillAwakening(p);
                            if (StyleService.current(p).mode() != StyleMode.AWAKENED) StyleService.toggle(p, StyleMode.AWAKENED);
                        });
                    }, () -> Qa.active(StyleMode.AWAKENED), 60);
                    Qa.pause(30);
                } else if (group == 'c' && style == StyleId.KUNGFU) {
                    run("fists", () -> me(p -> KungFuSkills.input(p, KungFu.SWITCH)));
                    Qa.pause(20);
                } else if (group == 'c') {
                    if (!Qa.want("film_" + name) && !Qa.want("film_" + name + "6_f5")) continue;
                    winged(style, name);
                }
                Qa.film(name + "0", "f5", 9, () -> line(style == StyleId.HIGHWOOD ? 8 : 2.3), () -> {
                    if (style != StyleId.HIGHWOOD) click(5, 15, 25, 46, 56, 66);
                    else arrow(4, 42);
                }, style == StyleId.HIGHWOOD ? 80 : 4, 88);
                for (double[] s : every(style, group)) {
                    int key = (int) s[0], length = (int) s[3];
                    // O dominio gasta o despertar, entao o anjo comeca de novo. Ele sobe seis segundos e depois atira de cima.
                    if (style == StyleId.MATERIA && group == 'c' && key == 6) {
                        if (!Qa.want("film_" + name + "6_f5")) continue;
                        if (Qa.want("film_" + name + "7_f5")) winged(style, name + "6");
                        Qa.film(name + "6", "f5", 40, () -> line(s[2]), () -> {
                            press(5, 6, 2);
                            for (int t : new int[]{150, 176, 202}) Qa.later(t, () -> me(p -> {
                                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, victimOf(p).getBoundingBox().getCenter());
                                StyleService.attack(p, false);
                            }));
                        }, 8, length);
                        continue;
                    }
                    Qa.film(name + key, "f5", style == StyleId.HIGHWOOD ? 2 : 7, () -> {
                        line(s[2]);
                        if (style == StyleId.ENXADA && key == 8) me(p -> p.getPersistentData().putInt("fightingarts_enxada_souls", 9));
                    }, () -> {
                        if (style == StyleId.SAQUE && key == 7) Qa.later(5, () -> cut(-.7, -.42, .7, .42));
                        else if (style == StyleId.SAQUE && key == 4) Qa.later(5, () -> {
                            slot(4).setDown(true);
                            me(p -> SaqueSkills.input(p, Saque.VOYAGE));
                        });
                        // A tecla 2 do arco e a roda dos elementos: fogo, gelo, raio e explosao na mesma flecha.
                        else if (style == StyleId.HIGHWOOD && key == 2) Qa.later(5, () -> me(p -> { for (int e : new int[]{0, 3, 4}) HighwoodSkills.input(p, Highwood.ELEMENT + e); }));
                        else press(5, key, (int) s[1]);
                        if (key == 4 && style != StyleId.ENXADA && style != StyleId.HIGHWOOD && style != StyleId.KUNGFU) Qa.later(27, () -> me(p -> StyleService.attack(p, false)));
                        if (style == StyleId.HIGHWOOD && key <= 3) arrow(12);
                        if (style == StyleId.SANTORYU && key == 6) press(92, 6, 2);
                        if (style == StyleId.FLOWERY && key == 1) rhythm(6, 120, Flowery.JARONA);
                        if (style == StyleId.FLOWERY && key == 7) rhythm(6, 120, Flowery.LAST);
                        if (style == StyleId.ESGRIMA && key == 7) {
                            blowsAt(28, 38, 50);
                            Qa.later(74, () -> me(p -> EsgrimaSkills.input(p, Esgrima.HUSH)));
                        }
                        if (style == StyleId.MATERIA && key == 6 && group == 'b') Qa.later(20, () -> me(p -> {
                            p.invulnerableTime = 0;
                            p.hurt(p.damageSources().mobAttack(victimOf(p)), 6);
                        }));
                    }, style == StyleId.HIGHWOOD && key <= 3 ? 44 : (int) s[1] + 6, length);
                }
            }
        }
    }

    /** [shots:film_sons_briga] dois inimigos com estilo batendo ao mesmo tempo que o jogador, para ouvir a mistura cheia. */
    static void brawl() {
        kit(StyleId.SANTORYU);
        run("day", () -> {
            Qa.cmd("time set 3000");
            Qa.filmClock();
        });
        enter(StyleId.SANTORYU, StyleMode.COMMON);
        for (String v : new String[]{"f5", "fp"}) Qa.film("sons_briga", v, 6, () -> {
            rival(new Vec3(-1.6, 0, 4), StyleId.KUNGFU);
            rival(new Vec3(1.8, 0, 4.5), StyleId.DIABLE);
        }, () -> {
            for (int t = 6; t < 230; t += 9) if (t % 54 > 12) blowsAt(t);
            for (int i = 0; i < 5; i++) press(4 + i * 54, i % 2 + 1, 2);
            for (int t = 0; t < 230; t += 10) Qa.later(t, () -> me(p -> p.setHealth(p.getMaxHealth())));
        }, 220, 230);
    }

    private static void rival(Vec3 at, StyleId style) {
        Qa.server(w -> {
            var mob = net.minecraft.world.entity.EntityType.HUSK.create(w);
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(600);
            mob.setHealth(600);
            mob.setSilent(true);
            mob.moveTo(at.x, Qa.Y, at.z, 180, 0);
            MobStyles.assign(mob, style);
            w.addFreshEntity(mob);
            mob.setTarget(w.getServer().getPlayerList().getPlayers().getFirst());
        });
    }

    private static void line(double z) {
        husk(new Vec3(0, 0, z));
        husk(new Vec3(1.5, 0, z + 1.2));
        husk(new Vec3(-1.7, 0, z + 1.6));
    }

    private static void arrow(int... ticks) {
        for (int t : ticks) {
            Qa.later(t, () -> tap(mc().options.keyAttack));
            Qa.later(t + 24, () -> mc().options.keyAttack.setDown(false));
        }
    }

    static void diablemovie() {
        kit(StyleId.DIABLE);
        run("day", () -> Qa.cmd("time set 12800"));
        enter(StyleId.DIABLE, StyleMode.COMMON);
        for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
            run("warm " + camera, () -> {
                Qa.rate(20);
                Qa.own(camera);
                me(DiableSkills::reset);
                kick(Diable.MOUTON);
            });
            Qa.pause(60);
        }
        String a = "diablemovie_a", b = "diablemovie_b";
        for (String v : new String[]{"side", "fp"}) {
            boolean own = v.equals("fp");
            Qa.film(a + "0", v, 4, () -> crowd(2.3), () -> { if (!own) beside(-3.3, 1.7, .2, 1.6); blowsAt(5, 14, 24); }, 4, 48);
            Qa.film(a + "1", v, 4, () -> crowd(5.5), () -> { if (!own) beside(-4.4, 1.9, 1.4, 4.2); Qa.later(5, () -> kick(Diable.MOUTON)); }, 4, 46);
            Qa.film(a + "2", v, 4, () -> crowd(4.5), () -> { if (!own) beside(-5.4, 2.1, 0, 3.2); Qa.later(5, () -> kick(Diable.CONCASSE)); }, 4, 52);
            Qa.film(a + "3", v, 4, () -> crowd(2.4), () -> { if (!own) beside(-3.6, 1.8, .2, 1.8); Qa.later(5, () -> kick(Diable.HACHIS)); }, 4, 48);
        }
        Qa.film(a + "4", "side", -14, () -> crowd(20), () -> { along(-6.0, 1.6, 2.6, 1.4); Qa.later(5, () -> sky(8, 15, 22, 29)); }, 4, 64);
        hell("diablemovie_c0");
        boolean fire = Qa.want("film_diablemovie_v_f5");
        for (String v : new String[]{"side", "fp", "f5"}) fire |= Qa.want("film_diablemovie_c1_" + v);
        for (int i = 0; i < 8; i++) for (String v : new String[]{"side", "fp", "f5"}) fire |= Qa.want("film_" + b + i + "_" + v);
        if (fire) {
            Qa.film("diablemovie_v", "f5", 4, () -> {}, () -> {
                mc().options.hideGui = true;
                me(SantoryuSkills::debugFillAwakening);
                Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
            }, 4, 104);
            enter(StyleId.DIABLE, StyleMode.AWAKENED);
        }
        for (String v : new String[]{"side", "fp"}) {
            boolean own = v.equals("fp");
            Qa.film(b + "0", v, 4, () -> crowd(2.3), () -> { if (!own) beside(-3.3, 1.7, .2, 1.6); blowsAt(5, 14, 24); }, 4, 50);
            Qa.film(b + "1", v, 4, () -> { crowd(5.5); crowd(10); }, () -> { if (!own) beside(-6.0, 2.8, -.6, 6.0); Qa.later(5, () -> kick(Diable.MOUTON)); }, 4, 58);
            Qa.film(b + "2", v, 4, () -> crowd(4.5), () -> { if (!own) beside(-6.6, 3.2, -1.0, 3.6); Qa.later(5, () -> kick(Diable.CONCASSE)); }, 4, 82);
            Qa.film(b + "3", v, 4, () -> crowd(3.4), () -> { if (!own) beside(-4.6, 2.0, .6, 2.6); Qa.later(5, () -> kick(Diable.HACHIS)); }, 4, 54);
            Qa.film(b + "5", v, 4, () -> crowd(3.0), () -> { if (!own) beside(-8.2, 4.0, -4.0, 1.6); Qa.later(5, () -> kick(Diable.PARTY)); }, 4, 84);
            Qa.film(b + "6", v, 4, () -> crowd(4), () -> { if (!own) beside(-6.4, 2.2, 3.0, 6.4); Qa.later(5, () -> kick(Diable.WHEEL)); }, 4, 62);
        }
        hell("diablemovie_c1");
        Qa.film(b + "7", "side", 6, () -> crowd(5), () -> { beside(-11, 4.4, -2.0, 6.4); Qa.later(5, () -> kick(Diable.IFRIT)); }, 4, 104);
        Qa.film(b + "7", "f5", 6, () -> crowd(5), () -> { mc().options.hideGui = true; Qa.later(5, () -> kick(Diable.IFRIT)); }, 4, 104);
    }

    /** Fotos do estilo. [shots:nunchaku] tira todas, [shots:nunchaku_common] so as que comecam assim. */
    static void nunchaku() {
        kit(StyleId.NUNCHAKU);
        run("day", () -> Qa.cmd("time set 3000"));
        ceremony(StyleId.NUNCHAKU, StyleMode.COMMON, "nunchaku_entry", 10, 19, 22, 27, 33, 39, 43, 46, 49, 52, 56);
        kit(StyleId.NUNCHAKU);
        enter(StyleId.NUNCHAKU, StyleMode.SIMPLE);
        hud("nunchaku_simple");
        ceremony(StyleId.NUNCHAKU, StyleMode.COMMON, "nunchaku_upgrade", 4, 10, 15, 19, 22, 25, 29);
        hud("nunchaku_common");
        for (String v : new String[]{"fp", "close", "side"})
            scene("nunchaku_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.0)), () -> blows(0, 7, 14), 24, 1, 2, 3, 5, 8, 9, 10, 12, 16, 17, 18, 20, 24);
        for (String v : new String[]{"fp", "front", "side"}) {
            skill("nunchaku_common", 1, v, 3, 2.2, 26, 1, 3, 6, 10, 14, 18, 27, 31);
            skill("nunchaku_common", 2, v, 3, 2.2, 2, 3, 6, 10, 15, 21, 27, 31, 34, 38);
            skill("nunchaku_common", 3, v, 3, 2.6, 2, 4, 7, 9, 12, 14, 16, 18, 22, 28);
        }
        for (String v : new String[]{"fp", "far"}) scene("nunchaku_common_4", v, v.equals("fp") ? 30 : -6, () -> husk(new Vec3(0, 0, 2.4)), () -> copter(44), 2, 2, 5, 9, 20, 36, 45, 48, 50, 53, 58);
        ceremony(StyleId.NUNCHAKU, StyleMode.AWAKENED, "nunchaku_awaken", 8, 18, 28, 40, 50, 57, 60, 62, 66, 74, 84);
        hud("nunchaku_awakened");
        for (String v : new String[]{"fp", "side", "wide"}) {
            skill("nunchaku_awakened", 1, v, 3, 5, 26, 2, 6, 10, 14, 18, 24, 30);
            skill("nunchaku_awakened", 2, v, 3, 3.6, 2, 4, 7, 8, 11, 16, 18, 21, 28, 33, 39, 43);
            skill("nunchaku_awakened", 3, v, 3, 3.6, 2, 8, 14, 17, 20, 25, 30, 34, 37, 39, 42, 48, 58);
            skill("nunchaku_awakened", 5, v, 3, 5, 2, 7, 10, 12, 16, 22, 28, 35, 40, 44, 47, 54);
            skill("nunchaku_awakened", 6, v, 3, 5, 2, 7, 9, 12, 18, 30, 50, 70);
            skill("nunchaku_awakened", 7, v, 3, 4, 2, 7, 12, 16, 20, 24, 28, 33, 38, 44, 48, 54, 58, 61, 63, 67, 73, 78, 84, 90);
        }
    }

    /** O helicoptero e, depois de tantos ticks, o mergulho. */
    private static void copter(int dive) {
        me(p -> NunchakuSkills.input(p, Nunchaku.LEAP));
        Qa.later(dive, () -> me(p -> StyleService.attack(p, false)));
    }

    private static void chuck(int at, int key) { Qa.later(at, () -> me(p -> NunchakuSkills.input(p, key))); }

    /** Um video por golpe: [shots:film_nunchakumovie]. a = comum, b = desperto. */
    static void nunchakuFilm() {
        kit(StyleId.NUNCHAKU);
        run("day", () -> Qa.cmd("time set 3000"));
        enter(StyleId.NUNCHAKU, StyleMode.COMMON);
        for (String v : new String[]{"fp", "side"}) {
            Qa.film("nunchakumovie_a0_cliques", v, 4, () -> husk(new Vec3(0, 0, 2.0)), () -> { if (!v.equals("fp")) beside(-2.3, 1.5, 0.2, 1.1); blowsAt(4, 11, 18, 32, 39, 46); }, 2, 70);
            Qa.film("nunchakumovie_a1_moinho", v, 4, () -> crowd(2.4), () -> { if (!v.equals("fp")) beside(-2.5, 1.6, 0.2, 1.1); chuck(4, 1); chuck(40, -1); }, 2, 62);
            Qa.film("nunchakumovie_a2_ciclone", v, 4, () -> crowd(2.4), () -> { if (!v.equals("fp")) beside(-3.5, 2.3, -1.2, 0.6); chuck(4, 2); }, 2, 62);
            Qa.film("nunchakumovie_a3_pisao", v, 4, () -> crowd(2.6), () -> { if (!v.equals("fp")) beside(-3.7, 2.0, -1.0, 1.3); chuck(4, 3); }, 2, 50);
            Qa.film("nunchakumovie_a4_helicoptero", v, v.equals("fp") ? 24 : 0, () -> crowd(2.4), () -> { if (!v.equals("fp")) beside(-5.2, 2.4, -0.4, .8); Qa.look(mc().player.position().add(-5.2, 2.4, -.4), mc().player.position().add(0, 2.5, .6)); Qa.later(4, () -> copter(56)); }, 2, 92);
            Qa.film("nunchakumovie_a5_ecos", v, 4, () -> husk(new Vec3(0, 0, 2.0)), () -> { if (!v.equals("fp")) beside(-2.8, 1.7, 0.1, 1.2); blowsAt(4, 11, 18); chuck(32, 3); }, 2, 76);
        }
        // O voo inteiro, com a barra de energia descendo, ate ele apertar 4 de novo.
        for (String v : new String[]{"fp", "f5"}) Qa.film("nunchakumovie_a6_voo", v, v.equals("fp") ? 14 : 8, () -> crowd(5), () -> {
            chuck(4, Nunchaku.LEAP);
            for (int t = 24; t < 176; t++) Qa.later(t, () -> mc().player.setYRot(mc().player.getYRot() + 2.4f));
            Qa.later(24, () -> Qa.key("key.forward").setDown(true));
            Qa.later(176, () -> Qa.key("key.forward").setDown(false));
            chuck(196, Nunchaku.LEAP);
        }, 198, 222);
        Qa.film("nunchakumovie_b0_despertar", "f5", 4, () -> {}, () -> {
            me(SantoryuSkills::debugFillAwakening);
            Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
        }, 4, 112);
        enter(StyleId.NUNCHAKU, StyleMode.AWAKENED);
        for (String v : new String[]{"fp", "side"}) {
            Qa.film("nunchakumovie_b1_moinho", v, 4, () -> crowd(4.6), () -> { if (!v.equals("fp")) beside(-4.2, 2.1, -1.0, 2.6); chuck(4, 1); chuck(40, -1); }, 2, 66);
            Qa.film("nunchakumovie_b2_ciclone", v, 4, () -> crowd(3.8), () -> { if (!v.equals("fp")) beside(-4.9, 3.1, -1.7, 0.8); chuck(4, 2); }, 2, 76);
            Qa.film("nunchakumovie_b3_pisoes", v, 4, () -> crowd(3.8), () -> { if (!v.equals("fp")) beside(-5.4, 3.0, -1.4, 2.4); chuck(4, 3); }, 2, 84);
            Qa.film("nunchakumovie_b5_minhoca", v, 4, () -> crowd(5), () -> { if (!v.equals("fp")) beside(-5.0, 2.8, -0.4, 5.5); chuck(4, 5); }, 2, 90);
            Qa.film("nunchakumovie_b6_clones", v, 4, () -> crowd(5), () -> { if (!v.equals("fp")) beside(-4.8, 2.5, -1.8, 2.4); chuck(4, 6); blowsAt(50, 57, 64); }, 2, 110);
            Qa.film("nunchakumovie_b7_ultimo_elo", v, 4, () -> crowd(4.5), () -> { if (!v.equals("fp")) beside(-8.0, 4.6, -4.0, 3.0); chuck(4, 7); }, 2, 116);
        }
    }


    /** Fotos do estilo. [shots:boxe] tira todas, [shots:boxe_common] so as que comecam assim. */
    static void boxe() {
        kit(StyleId.BOXE);
        enter(StyleId.BOXE, StyleMode.SIMPLE);
        hud("boxe_simple");
        ceremony(StyleId.BOXE, StyleMode.COMMON, "boxe_entry", 8, 20, 24, 28, 33, 40, 46);
        hud("boxe_common");
        for (String v : new String[]{"fp", "side"}) {
            scene("boxe_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 2, 3, 5, 12, 13, 15, 24, 26, 28, 32);
            skill("boxe_common", 1, v, 0, 1.9, 2, 3, 5, 7, 9, 12, 16, 24, 30);
            skill("boxe_common", 2, v, 3, 2.4, 2, 4, 6, 9, 15, 24, 29, 31, 34);
            skill("boxe_common", 3, v, 3, 2.2, 2, 4, 6, 9, 11, 13, 15, 17, 20);
            skill("boxe_common", 4, v, 3, 9, 2, 2, 5, 9, 12, 14, 17);
            scene("boxe_common_hook", v, 3, () -> husk(new Vec3(0, 0, 7)), () -> { box(Boxe.DASH); Qa.later(7, () -> me(p -> StyleService.attack(p, false))); }, 2, 8, 11, 13, 16, 20);
        }
        scene("boxe_common_ember", "side", 3, () -> husk(new Vec3(0, 0, 2.2)), () -> { me(p -> BoxeSkills.debugEmbers(p, Boxe.EMBERS)); Qa.later(20, () -> box(Boxe.GATLING)); }, 2, 10, 30, 51, 54);
        ceremony(StyleId.BOXE, StyleMode.AWAKENED, "boxe_awaken", 14, 25, 35, 46, 55, 59, 61, 64, 70, 78);
        hud("boxe_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("boxe_awakened", 1, v, 0, 1.9, 2, 5, 8, 11, 14, 20, 28);
            skill("boxe_awakened", 2, v, 3, 7, 2, 6, 10, 18, 27, 31, 33, 36);
            skill("boxe_awakened", 3, v, 3, 2.2, 2, 8, 11, 16, 20, 25, 27, 30, 36);
            skill("boxe_awakened", 4, v, 3, 11, 2, 4, 8, 13, 16, 22);
            skill("boxe_awakened", 5, v, 3, 9, 2, 6, 12, 15, 17, 21, 28, 38, 43, 45, 49, 56);
            skill("boxe_awakened", 6, v, 3, 3, 2, 6, 11, 14, 17, 20, 22, 25, 30, 40, 60);
            skill("boxe_awakened", 7, v, 3, 7, 2, 10, 18, 22, 26, 30, 33, 38, 44, 48, 52, 55, 57, 60, 66, 76);
        }
        scene("boxe_awakened_rebirth", "wide", 3, () -> husk(new Vec3(0, 0, 3)), BOXE_DIE, 2, 60, 83, 88, 94, 102);
    }

    private static final Runnable BOXE_DIE = () -> {
        box(Boxe.PHOENIX);
        Qa.later(80, () -> me(p -> { p.invulnerableTime = 0; p.hurt(p.damageSources().magic(), 1000); }));
    };

    private static void box(int key) { me(p -> BoxeSkills.input(p, key)); }

    /** Um video por golpe: [shots:film_boxemovie]. a = comum, b = desperto. */
    static void boxemovie() {
        kit(StyleId.BOXE);
        run("day", () -> Qa.cmd("time set 12800"));
        boolean entry = Qa.want("film_boxemovie_x_f5");
        enter(StyleId.BOXE, StyleMode.COMMON);
        for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
            run("warm " + camera, () -> {
                // No relogio do filme: um fotograma aberto no relogio do PC nunca acabaria no outro, e congelava os filmes em primeira pessoa.
                Qa.filmClock();
                Qa.rate(20);
                Qa.own(camera);
                me(BoxeSkills::reset);
                box(Boxe.GATLING);
            });
            Qa.pause(60);
        }
        String a = "boxemovie_a", b = "boxemovie_b";
        for (String v : new String[]{"side", "fp"}) {
            boolean own = v.equals("fp");
            Qa.film(a + "0", v, 4, () -> crowd(2.2), () -> { if (!own) beside(-3.3, 1.7, .2, 1.6); blowsAt(5, 14, 24); }, 4, 46);
            Qa.film(a + "1", v, own ? -6 : -12, () -> crowd(1.9), () -> { if (!own) beside(-5.6, 1.5, .6, 1.2); Qa.later(5, () -> box(Boxe.RISE)); }, 4, 54);
            Qa.film(a + "2", v, 4, () -> crowd(2.4), () -> { if (!own) beside(-3.6, 1.8, .2, 1.8); Qa.later(5, () -> box(Boxe.GATLING)); }, 4, 54);
            Qa.film(a + "3", v, 4, () -> crowd(2.2), () -> { if (!own) beside(-3.3, 1.7, .2, 1.5); Qa.later(5, () -> box(Boxe.KNEE)); }, 4, 44);
            Qa.film(a + "4", v, 4, () -> crowd(9), () -> { if (!own) beside(-7.0, 2.4, 2.6, 5.4); Qa.later(5, () -> box(Boxe.DASH)); }, 4, 44);
            Qa.film(a + "5", v, 4, () -> crowd(7), () -> { if (!own) beside(-6.0, 2.2, 2.2, 5.0); Qa.later(5, () -> box(Boxe.DASH)); Qa.later(12, () -> me(p -> StyleService.attack(p, false))); }, 4, 44);
        }
        boolean fire = Qa.want("film_boxemovie_v_f5");
        for (int i = 0; i < 9; i++) for (String v : new String[]{"side", "fp", "f5"}) fire |= Qa.want("film_" + b + i + "_" + v);
        if (fire) {
            Qa.film("boxemovie_v", "f5", 4, () -> {}, () -> {
                mc().options.hideGui = true;
                me(SantoryuSkills::debugFillAwakening);
                Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
            }, 4, 106);
            enter(StyleId.BOXE, StyleMode.AWAKENED);
        }
        for (String v : new String[]{"side", "fp"}) {
            boolean own = v.equals("fp");
            Qa.film(b + "0", v, 4, () -> crowd(2.2), () -> { if (!own) beside(-3.3, 1.7, .2, 1.6); blowsAt(5, 14, 24); }, 4, 48);
            Qa.film(b + "1", v, own ? -6 : -12, () -> crowd(1.9), () -> { if (!own) beside(-7.2, 2.4, .6, 1.2); Qa.later(5, () -> box(Boxe.RISE)); }, 4, 62);
            Qa.film(b + "2", v, 4, () -> crowd(7), () -> { if (!own) beside(-7.0, 2.6, .6, 4.6); Qa.later(5, () -> box(Boxe.GATLING)); }, 4, 58);
            Qa.film(b + "3", v, 4, () -> crowd(2.2), () -> { if (!own) beside(-5.2, 2.0, .8, 3.0); Qa.later(5, () -> box(Boxe.KNEE)); }, 4, 64);
            Qa.film(b + "4", v, 4, () -> crowd(11), () -> { if (!own) beside(-8.4, 2.8, 2.6, 6.4); Qa.later(5, () -> box(Boxe.DASH)); }, 4, 70);
            Qa.film(b + "5", v, 4, () -> crowd(9), () -> { if (!own) beside(-11.5, 4.0, 3.0, 9.0); Qa.later(5, () -> box(Boxe.HADOUKEN)); }, 4, 84);
            Qa.film(b + "6", v, 4, () -> { crowd(3); crowd(11); }, () -> { if (!own) beside(-9.0, 3.4, 0, 6.0); Qa.later(5, () -> box(Boxe.QUAKE)); }, 4, 100);
        }
        Qa.film(b + "7", "side", 0, () -> crowd(7), () -> { beside(-12.5, 3.6, 4.5, 9.0); Qa.later(5, () -> box(Boxe.PHOENIX)); }, 4, 112);
        for (String v : new String[]{"f5", "fp"}) Qa.film(b + "7", v, -4, () -> crowd(7), () -> { mc().options.hideGui = true; Qa.later(5, () -> box(Boxe.PHOENIX)); }, 4, 112);
        Qa.film(b + "8", "f5", 4, () -> husk(new Vec3(0, 0, 3)), () -> { mc().options.hideGui = true; BOXE_DIE.run(); }, 76, 134);
        if (entry) {
            run("guardar", () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
            Qa.pause(70);
            Qa.film("boxemovie_x", "f5", 4, () -> {}, () -> { mc().options.hideGui = true; Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.COMMON))); }, 4, 64);
        }
    }

    /** Fotos do estilo. [shots:pistolas] tira todas, [shots:pistolas_common] so as que comecam assim. */
    static void pistolas() {
        kit(StyleId.PISTOLAS);
        enter(StyleId.PISTOLAS, StyleMode.SIMPLE);
        hud("pistolas_simple");
        ceremony(StyleId.PISTOLAS, StyleMode.COMMON, "pistolas_entry", 6, 14, 22, 26, 28, 31, 40, 46, 52, 60);
        hud("pistolas_common");
        for (String v : new String[]{"fp", "side", "front"})
            scene("pistolas_common_basic", v, 2, () -> husk(new Vec3(0, 0, 6)), () -> blows(0, 7, 14), 24, 1, 2, 3, 4, 8, 9, 10, 11, 16, 17, 18, 20, 24, 30);
        for (String v : new String[]{"fp", "side"}) {
            skill("pistolas_common", 1, v, 2, 7, 2, 4, 7, 9, 10, 12, 16, 22);
            scene("pistolas_common_2", v, 2, () -> gang(), () -> {
                me(p -> PistolasSkills.input(p, Pistolas.RICOCHET));
                Qa.later(22, () -> me(p -> PistolasSkills.input(p, Pistolas.RICOCHET)));
            }, 2, 3, 5, 7, 9, 11, 13, 18, 25, 26, 27, 29, 31, 34, 40);
            scene("pistolas_common_3", v, 2, () -> husk(new Vec3(0, 0, 6)), () -> {
                me(p -> PistolasSkills.input(p, Pistolas.UZI));
                Qa.later(36, () -> me(p -> PistolasSkills.input(p, Pistolas.RELEASE)));
            }, 2, 2, 4, 6, 8, 11, 18, 27, 35, 39, 43, 50);
            scene("pistolas_common_reload", v, 2, () -> husk(new Vec3(0, 0, 6)), () -> {
                blows(0);
                Qa.later(12, () -> me(p -> PistolasSkills.input(p, Pistolas.RELOAD)));
                Qa.later(24, () -> me(p -> StyleService.attack(p, false)));
                Qa.later(31, () -> me(p -> StyleService.attack(p, false)));
            }, 2, 14, 17, 20, 23, 25, 27, 30, 33, 34, 36, 40);
        }
        scene("pistolas_common_4", "far", 8, () -> husk(new Vec3(0, 0, 4)), () -> {
            me(p -> PistolasSkills.input(p, Pistolas.RECOIL));
            Qa.later(12, () -> me(p -> StyleService.attack(p, false)));
            Qa.later(19, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 1, 2, 3, 5, 7, 9, 11, 14, 16, 21, 26, 32);
        ceremony(StyleId.PISTOLAS, StyleMode.AWAKENED, "pistolas_awaken", 14, 24, 34, 46, 56, 60, 62, 66, 72, 78, 88);
        hud("pistolas_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("pistolas_awakened", 1, v, 2, 9, 2, 6, 12, 15, 20, 26, 31, 33, 36, 42);
            scene("pistolas_awakened_2", v, 2, () -> gang(), () -> {
                me(p -> PistolasSkills.input(p, Pistolas.RICOCHET));
                Qa.later(26, () -> me(p -> PistolasSkills.input(p, Pistolas.RICOCHET)));
            }, 2, 3, 6, 10, 13, 16, 20, 25, 29, 31, 33, 35, 37, 39, 42, 48);
            scene("pistolas_awakened_3", v, 2, () -> gang(), () -> {
                me(p -> PistolasSkills.input(p, Pistolas.UZI));
                Qa.later(34, () -> me(p -> PistolasSkills.input(p, Pistolas.RELEASE)));
            }, 2, 3, 6, 9, 16, 26, 33, 38, 40, 43, 47, 54);
            scene("pistolas_awakened_5", v, 2, () -> gang(), () -> me(p -> PistolasSkills.input(p, Pistolas.VIPERS)), 2, 5, 9, 12, 15, 18, 21, 24, 30, 36, 41, 43, 45, 48, 53, 60);
            scene("pistolas_awakened_6", v, 2, () -> gang(), () -> me(p -> PistolasSkills.input(p, Pistolas.BROOD)), 2, 5, 9, 13, 15, 17, 20, 23, 28, 34, 38, 40, 43, 50);
            scene("pistolas_awakened_7", v, 2, () -> gang(), () -> me(p -> PistolasSkills.input(p, Pistolas.BOIUNA)), 2, 5, 10, 14, 19, 24, 30, 38, 44, 47, 50, 54, 58, 64, 70, 73, 75, 77, 80, 86, 95);
        }
    }

    /** Um video por golpe: [shots:film_pistolasmovie]. a = comum, b = desperto, e = entrada, v = despertar. */
    static void pistolasmovie() {
        kit(StyleId.PISTOLAS);
        // Sem o relogio do filme desde o comeco, o impact frame do aquecimento fica parado na tela.
        run("day", () -> {
            Qa.cmd("time set 11600");
            Qa.filmClock();
        });
        Qa.film("pistolasmovie_e", "front", 4, () -> {}, () -> {
            mc().options.hideGui = true;
            Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
        }, 4, 78);
        enter(StyleId.PISTOLAS, StyleMode.COMMON);
        for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
            run("warm " + camera, () -> {
                Qa.rate(20);
                Qa.own(camera);
                me(PistolasSkills::reset);
                gun(Pistolas.SHOT);
            });
            Qa.pause(60);
        }
        String a = "pistolasmovie_a", b = "pistolasmovie_b";
        for (String v : new String[]{"side", "fp", "f5"}) {
            boolean own = !v.equals("side");
            // Combo inteiro, recarga no ritmo e as Presas.
            Qa.film(a + "0", v, 4, () -> crowd(6), () -> {
                if (!own) beside(-3.6, 1.8, -.8, 3.4);
                blowsAt(5, 11, 17, 28, 34, 40);
                Qa.later(52, () -> gun(Pistolas.RELOAD));
                blowsAt(64, 72, 78, 84);
            }, 4, 106);
            Qa.film(a + "1", v, 4, () -> crowd(7), () -> { if (!own) beside(-4.0, 1.8, -1.0, 4.6); Qa.later(5, () -> gun(Pistolas.SHOT)); }, 4, 42);
            Qa.film(a + "2", v, 4, () -> gang(), () -> { if (!own) beside(-4.6, 2.5, -1.6, 4.6); Qa.later(5, () -> gun(Pistolas.RICOCHET)); Qa.later(29, () -> gun(Pistolas.RICOCHET)); }, 4, 66);
            Qa.film(a + "3", v, 4, () -> crowd(6), () -> { if (!own) beside(-3.4, 1.7, -.6, 3.0); Qa.later(5, () -> gun(Pistolas.UZI)); Qa.later(46, () -> gun(Pistolas.RELEASE)); }, 4, 72);
        }
        // Olhando para baixo ele sobe, atira de cima e repete o coice no ar.
        for (String v : new String[]{"side", "fp"}) Qa.film(a + "4", v, 46, () -> crowd(2.6), () -> {
            if (v.equals("side")) along(-7.6, 2.0, 1.2, .4);
            Qa.later(5, () -> gun(Pistolas.RECOIL));
            blowsAt(13);
            Qa.later(19, () -> gun(Pistolas.RECOIL));
            blowsAt(28, 34);
        }, 4, 70);
        if (wantsFang()) {
            // Um despertar por vez: o segundo nao sai com a barra ja gasta.
            for (String v : new String[]{"f5", "front"}) if (Qa.want("film_pistolasmovie_v_" + v)) {
                Qa.film("pistolasmovie_v", v, 4, () -> {}, () -> {
                    mc().options.hideGui = true;
                    me(SantoryuSkills::debugFillAwakening);
                    Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
                }, 4, 110);
                break;
            }
            enter(StyleId.PISTOLAS, StyleMode.AWAKENED);
        }
        for (String v : new String[]{"side", "fp", "f5"}) {
            boolean own = !v.equals("side");
            Qa.film(b + "0", v, 4, () -> crowd(6), () -> { if (!own) beside(-3.6, 1.8, -.8, 3.4); blowsAt(5, 11, 17, 28, 34, 40); }, 4, 56);
            Qa.film(b + "1", v, 4, () -> { crowd(7); crowd(12); }, () -> { if (!own) beside(-6.4, 2.9, -2.4, 6.5); Qa.later(5, () -> gun(Pistolas.SHOT)); }, 4, 62);
            Qa.film(b + "2", v, 0, () -> gang(), () -> { if (!own) beside(-6.4, 2.2, -2.6, 4.6); Qa.later(5, () -> gun(Pistolas.RICOCHET)); Qa.later(33, () -> gun(Pistolas.RICOCHET)); }, 4, 78);
            Qa.film(b + "3", v, 4, () -> gang(), () -> { if (!own) beside(-4.4, 2.1, -1.4, 4.2); Qa.later(5, () -> gun(Pistolas.UZI)); Qa.later(46, () -> gun(Pistolas.RELEASE)); }, 4, 76);
            Qa.film(b + "5", v, 4, () -> gang(), () -> { if (!own) beside(-6.0, 2.8, -2.2, 4.8); Qa.later(5, () -> gun(Pistolas.VIPERS)); }, 4, 78);
            Qa.film(b + "6", v, 4, () -> gang(), () -> { if (!own) beside(-5.4, 2.8, -1.2, 5.4); Qa.later(5, () -> gun(Pistolas.BROOD)); }, 4, 70);
            Qa.film(b + "7", v, 4, () -> { gang(); husk(new Vec3(.6, 0, 14)); }, () -> { if (!own) beside(-10.5, 4.6, -4.0, 6.5); Qa.later(5, () -> gun(Pistolas.BOIUNA)); }, 4, 118);
        }
    }

    private static boolean wantsFang() {
        boolean any = Qa.want("film_pistolasmovie_v_front");
        for (String v : new String[]{"side", "fp", "f5"}) {
            any |= Qa.want("film_pistolasmovie_v_" + v);
            for (int i = 0; i < 8; i++) any |= Qa.want("film_pistolasmovie_b" + i + "_" + v);
        }
        return any;
    }

    private static void gun(int input) {
        me(p -> PistolasSkills.input(p, input));
    }

    /** Cinco na frente, em leque. */
    private static void gang() {
        husk(new Vec3(0, 0, 6));
        husk(new Vec3(2.2, 0, 6.6));
        husk(new Vec3(-2.4, 0, 7));
        husk(new Vec3(4.2, 0, 8.4));
        husk(new Vec3(-.8, 0, 9.4));
    }

    /** Fotos do estilo. [shots:bastao] tira todas, [shots:bastao_common] so as que comecam assim. */
    static void bastao() {
        kit(StyleId.BASTAO);
        enter(StyleId.BASTAO, StyleMode.SIMPLE);
        hud("bastao_simple");
        ceremony(StyleId.BASTAO, StyleMode.COMMON, "bastao_entry", 4, 9, 14, 20, 27, 30, 34, 40, 45, 52, 60);
        hud("bastao_common");
        for (String v : new String[]{"fp", "side", "front"})
            scene("bastao_common_basic", v, 3, () -> husk(new Vec3(0, 0, 2.6)), () -> blows(0, 10, 21), 24, 1, 2, 3, 4, 6, 9, 12, 13, 14, 17, 23, 25, 26, 27, 28, 30, 33, 37);
        for (String v : new String[]{"fp", "side"}) {
            scene("bastao_common_1", v, 3, () -> ring(), () -> staff(Bastao.POLE), 2, 3, 5, 6, 8, 9, 10, 12, 14, 16, 19, 22, 23, 25, 29);
            scene("bastao_common_2", v, 3, () -> staffGang(), () -> staff(Bastao.SKIP), 2, 2, 4, 6, 7, 8, 9, 10, 11, 12, 13, 15, 17, 19, 22);
            scene("bastao_common_3", v, 3, () -> ring(), () -> staff(Bastao.PILE), 2, 2, 4, 6, 9, 12, 14, 15, 16, 17, 18, 20, 23, 28, 34);
            scene("bastao_common_heavy", v, 3, () -> ring(), () -> {
                me(BastaoSkills::fill);
                Qa.later(16, () -> staff(Bastao.POLE));
            }, 2, 4, 8, 11, 15, 17, 19, 22, 26, 39, 41);
        }
        for (String v : new String[]{"far", "fp"}) scene("bastao_common_4", v, -6, () -> husk(new Vec3(0, 0, 14)), () -> {
            staff(Bastao.LEAP);
            Qa.later(36, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 1, 3, 6, 9, 12, 16, 20, 25, 30, 35, 38, 41, 44, 46, 48, 52);
        ceremony(StyleId.BASTAO, StyleMode.AWAKENED, "bastao_awaken", 6, 14, 22, 30, 40, 50, 56, 59, 60, 61, 63, 67, 74, 82, 90);
        hud("bastao_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            scene("bastao_awakened_1", v, 3, () -> ring(), () -> staff(Bastao.POLE), 2, 5, 7, 9, 11, 14, 16, 19, 21, 24, 27, 29, 32, 38);
            scene("bastao_awakened_2", v, 3, () -> staffGang(), () -> staff(Bastao.SKIP), 2, 4, 7, 10, 13, 16, 19, 22, 26, 30, 34, 38, 42, 46, 50, 56);
            scene("bastao_awakened_3", v, 3, () -> ring(), () -> staff(Bastao.PILE), 2, 6, 12, 15, 16, 17, 20, 24, 28, 29, 30, 32, 35, 40, 48);
            scene("bastao_awakened_5", v, 3, () -> staffGang(), () -> staff(Bastao.QUARRY), 2, 4, 6, 8, 10, 11, 13, 15, 16, 18, 22, 28, 34, 38, 42, 45, 46, 48, 50, 53, 58);
            scene("bastao_awakened_6", v, 3, () -> staffGang(), () -> staff(Bastao.BUILD), 2, 3, 6, 8, 9, 10, 12, 14, 16, 20, 30, 60);
            scene("bastao_awakened_6torre", v.equals("wide") ? "far" : v, 78, () -> staffGang(), () -> staff(Bastao.BUILD), 2, 3, 6, 8, 11, 15, 19, 22, 25, 30, 50);
            scene("bastao_awakened_6escudo", v, 3, () -> staffGang(), () -> {
                me(p -> p.setShiftKeyDown(true));
                staff(Bastao.BUILD);
                Qa.later(3, () -> me(p -> p.setShiftKeyDown(false)));
                Qa.later(50, () -> {
                    me(p -> p.setShiftKeyDown(true));
                    staff(Bastao.BUILD);
                    me(p -> p.setShiftKeyDown(false));
                });
            }, 2, 3, 7, 10, 12, 14, 17, 22, 30, 45, 51, 53, 55, 58);
            scene("bastao_awakened_7", v.equals("wide") ? "far" : v, 3, () -> { staffGang(); husk(new Vec3(.6, 0, 14)); }, () -> staff(Bastao.COLUMN), 2, 4, 9, 13, 14, 15, 17, 20, 25, 32, 40, 46, 50, 53, 55, 56, 57, 59, 62, 66, 70, 80, 95);
        }
    }

    private static void staff(int key) { me(p -> BastaoSkills.input(p, key)); }

    /** Cinco em volta, bem perto. */
    private static void ring() {
        husk(new Vec3(0, 0, 2.6));
        husk(new Vec3(2.4, 0, .9));
        husk(new Vec3(-2.3, 0, 1.2));
        husk(new Vec3(1.5, 0, -2.2));
        husk(new Vec3(-1.6, 0, -2.0));
    }

    /** Cinco na frente, em leque. */
    private static void staffGang() {
        husk(new Vec3(0, 0, 6));
        husk(new Vec3(2.2, 0, 6.6));
        husk(new Vec3(-2.4, 0, 7));
        husk(new Vec3(4.2, 0, 8.4));
        husk(new Vec3(-.8, 0, 9.4));
    }

    /** Um video por golpe: [shots:film_bastaomovie]. a = comum, b = desperto, e = entrada, v = despertar. */
    static void bastaomovie() {
        kit(StyleId.BASTAO);
        run("day", () -> {
            Qa.cmd("time set 11600");
            Qa.filmClock();
        });
        Qa.film("bastaomovie_e", "front", 4, () -> {}, () -> {
            mc().options.hideGui = true;
            Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
        }, 4, 78);
        enter(StyleId.BASTAO, StyleMode.COMMON);
        for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
            run("warm " + camera, () -> {
                Qa.rate(20);
                Qa.own(camera);
                me(BastaoSkills::reset);
                staff(Bastao.POLE);
            });
            Qa.pause(60);
        }
        String a = "bastaomovie_a", b = "bastaomovie_b";
        for (String v : new String[]{"side", "fp", "f5"}) {
            boolean own = !v.equals("side");
            Qa.film(a + "0", v, 4, () -> crowd(2.6), () -> { if (!own) beside(-4.2, 1.7, .2, 1.8); blowsAt(5, 15, 26, 46, 56, 67); }, 4, 92);
            Qa.film(a + "1", v, 4, () -> ring(), () -> { if (!own) beside(-4.4, 4.0, -2.8, .6); Qa.later(5, () -> staff(Bastao.POLE)); }, 4, 46);
            Qa.film(a + "2", v, 4, () -> staffGang(), () -> { if (!own) beside(-5.6, 2.2, -1.6, 4.0); Qa.later(5, () -> staff(Bastao.SKIP)); }, 4, 42);
            Qa.film(a + "3", v, 4, () -> crowd(4.5), () -> { if (!own) beside(-6.4, 2.4, -.2, 3.4, 2.3); Qa.later(5, () -> staff(Bastao.PILE)); }, 4, 52);
            Qa.film(a + "4", v, -14, () -> crowd(19), () -> {
                if (!own) along(-6.2, 2.9, 2.6, .8);
                Qa.later(5, () -> staff(Bastao.LEAP));
                blowsAt(58);
            }, 4, 84);
        }
        boolean awake = Qa.want("film_bastaomovie_v_front") || Qa.want("film_bastaomovie_v_f5");
        for (String v : new String[]{"side", "fp", "f5"}) for (String i : new String[]{"0", "1", "2", "3", "5", "6", "6t", "6e", "7"}) awake |= Qa.want("film_bastaomovie_b" + i + "_" + v);
        if (!awake) return;
        for (String v : new String[]{"f5", "front"}) if (Qa.want("film_bastaomovie_v_" + v)) {
            Qa.film("bastaomovie_v", v, 4, () -> {}, () -> {
                mc().options.hideGui = true;
                me(SantoryuSkills::debugFillAwakening);
                Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
            }, 4, 122);
            break;
        }
        enter(StyleId.BASTAO, StyleMode.AWAKENED);
        for (String v : new String[]{"side", "fp", "f5"}) {
            boolean own = !v.equals("side");
            Qa.film(b + "0", v, 4, () -> crowd(2.6), () -> { if (!own) beside(-4.2, 1.7, .2, 1.8); blowsAt(5, 15, 26); }, 4, 56);
            Qa.film(b + "1", v, 4, () -> ring(), () -> { if (!own) beside(-6.6, 6.6, -3.2, .8); Qa.later(5, () -> staff(Bastao.POLE)); }, 4, 58);
            Qa.film(b + "2", v, 4, () -> staffGang(), () -> { if (!own) beside(-5.9, 2.7, -1.8, 4.2); Qa.later(5, () -> staff(Bastao.SKIP)); }, 4, 76);
            Qa.film(b + "3", v, 4, () -> crowd(4.5), () -> { if (!own) beside(-7.0, 2.6, -.8, 3.8, 2.5); Qa.later(5, () -> staff(Bastao.PILE)); }, 4, 72);
            Qa.film(b + "5", v, 4, () -> staffGang(), () -> { if (!own) beside(-5.6, 2.5, -1.9, 3.9); Qa.later(5, () -> staff(Bastao.QUARRY)); }, 4, 80);
            Qa.film(b + "6", v, 4, () -> { raze(); crowd(4); }, () -> {
                if (!own) beside(6.6, 4.4, -4.4, 2.6, 2.4);
                Qa.later(5, () -> staff(Bastao.BUILD));
                // Sobe a escada e para em cima do paredao.
                Qa.later(34, () -> me(p -> p.connection.teleport(5.2, p.getY(), 2.5, 90, 0)));
                // A camera de fora tira o passo do jogador, entao ela o empurra.
                for (int i = 37; i < 68; i++) {
                    int at = i;
                    Qa.later(i, () -> {
                        var me = mc().player;
                        if (at == 62) me.setYRot(0);
                        if (own) mc().options.keyUp.setDown(true);
                        else me.setDeltaMovement(at < 62 ? -.21 : 0, me.getDeltaMovement().y, at < 62 ? 0 : .2);
                    });
                }
            }, 68, 88);
            Qa.film(b + "6t", v, 76, () -> { raze(); crowd(3.4); }, () -> { if (!own) beside(-15, 7.5, -7, 1, 7.5); Qa.later(5, () -> staff(Bastao.BUILD)); }, 4, 64);
            Qa.film(b + "6e", v, 4, () -> { raze(); crowd(6); }, () -> {
                if (!own) beside(-5.6, 2.4, -1.8, 2.4);
                Qa.later(5, () -> { me(p -> p.setShiftKeyDown(true)); staff(Bastao.BUILD); });
                Qa.later(8, () -> me(p -> p.setShiftKeyDown(false)));
                Qa.later(50, () -> { me(p -> p.setShiftKeyDown(true)); staff(Bastao.BUILD); me(p -> p.setShiftKeyDown(false)); });
            }, 4, 76);
            Qa.film(b + "7", v, 4, () -> { staffGang(); husk(new Vec3(.6, 0, 14)); }, () -> { if (!own) beside(-16.5, 5.0, -1.5, 5.5, 6.2); Qa.later(5, () -> staff(Bastao.COLUMN)); }, 4, 118);
        }
    }

    /** Fotos do estilo. [shots:yoyo] tira todas, [shots:yoyo_common] so as que comecam assim. */
    static void yoyo() {
        kit(StyleId.YOYO);
        enter(StyleId.YOYO, StyleMode.SIMPLE);
        hud("yoyo_simple");
        ceremony(StyleId.YOYO, StyleMode.COMMON, "yoyo_entry", 6, 14, 20, 26, 32, 38, 42, 46, 50, 60);
        hud("yoyo_common");
        for (String v : new String[]{"fp", "side"}) {
            scene("yoyo_common_basic", v, 3, () -> husk(new Vec3(0, 0, 4.6)), () -> blows(0, 10, 20), 24, 1, 2, 3, 4, 5, 8, 11, 12, 13, 14, 15, 18, 22, 24, 25, 26, 28, 30, 33, 37);
            scene("yoyo_common_hold", v, 3, () -> husk(new Vec3(0, 0, 4.8)), () -> {
                blows(0);
                toy(1, Yoyo.HOLD_CLICK);
                toy(36, Yoyo.LET_CLICK);
            }, 2, 3, 6, 10, 18, 30, 38, 40, 42, 45);
            skill("yoyo_common", 1, v, 3, 3.2, 34, 2, 5, 8, 12, 18, 26, 34, 37, 40, 44);
            skill("yoyo_common", 2, v, 3, 7, 2, 2, 4, 6, 10, 15, 20, 24, 26, 28, 31, 36);
            skill("yoyo_common", 3, v, 3, 8, 2, 3, 5, 7, 9, 11, 14, 20, 30, 40, 42, 44, 47, 52);
            scene("yoyo_common_bar", v, -51, () -> { arches(); husk(new Vec3(1.5, 0, 6)); }, () -> {
                toy(0, Yoyo.FORM);
                blowsAt(12, 24);
            }, 2, 3, 6, 9, 12, 14, 15, 16, 18, 20, 25, 27, 30, 36);
            run("no arches " + v, QaScenes::flat);
        }
        scene("yoyo_common_4", "far", -52, () -> { arches(); husk(new Vec3(0, 0, 8)); }, () -> pilot(2, 90), 90, 4, 7, 10, 14, 18, 24, 30, 36, 42, 50, 58, 66, 74, 82);
        scene("yoyo_common_4", "fp", -52, () -> arches(), () -> pilot(2, 90), 90, 4, 7, 10, 18, 26, 34, 42, 50, 58, 66);
        run("no arches", QaScenes::flat);
        ceremony(StyleId.YOYO, StyleMode.AWAKENED, "yoyo_awaken", 10, 20, 30, 42, 52, 60, 64, 67, 70, 74, 80, 88, 98);
        hud("yoyo_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("yoyo_awakened", 1, v, 3, 5.5, 30, 2, 5, 8, 14, 20, 28, 32, 35, 38, 44, 52, 62);
            skill("yoyo_awakened", 2, v, 3, 7, 2, 3, 5, 8, 12, 17, 22, 25, 27, 29, 33, 40);
            skill("yoyo_awakened", 3, v, 3, 9, 2, 2, 5, 7, 9, 12, 15, 22, 32, 40, 43, 46, 52);
            skill("yoyo_awakened", 5, v, 8, 7, 2, 3, 7, 12, 18, 21, 24, 26, 28, 32, 38, 44, 47, 50, 55, 62);
            skill("yoyo_awakened", 6, v, 3, 4.5, 2, 4, 9, 12, 18, 24, 30, 36, 42, 46, 48, 51, 56, 64);
            scene("yoyo_awakened_7", v.equals("fp") ? "fp" : "far", 3, () -> crowd(9), () -> flight(0), 2, 4, 9, 14, 19, 23, 26, 30, 36, 44, 52, 62, 72, 80, 84, 87, 89, 91, 94, 99, 108);
        }
    }

    private static void toy(int after, int input) { Qa.later(after, () -> me(p -> YoyoSkills.input(p, input))); }

    /** Tres arcos altos em fila, para balancar de um no outro. */
    private static void arches() {
        Qa.server(w -> {
            var brick = net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState();
            // Cada um mais alto que o outro: quem solta na subida chega por baixo do seguinte.
            for (int i = 0; i < 3; i++) for (int x = -6; x <= 6; x++) for (int y = 0; y <= 13 + 3 * i; y++)
                if (y >= 12 + 3 * i || Math.abs(x) == 6) w.setBlock(new net.minecraft.core.BlockPos(x, -60 + y, 9 + 16 * i), brick, 2);
        });
    }

    private static void flat() {
        Qa.server(w -> {
            for (int i = 0; i < 3; i++) for (int x = -6; x <= 6; x++) for (int y = 0; y <= 13 + 3 * i; y++)
                w.setBlock(new net.minecraft.core.BlockPos(x, -60 + y, 9 + 16 * i), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        });
    }

    private static int arch;
    private static long flew;

    /** Joga sozinho: agarra, balanca, solta na subida, mira o arco seguinte e agarra de novo. Depois do ultimo, mergulha. */
    private static void pilot(int from, int until) {
        arch = 0;
        flew = 0;
        // Do chao, a linha so sai com os bastoes na mao ou com uma barra na mira.
        toy(from, Yoyo.FORM);
        for (int t = from; t < until; t++) Qa.later(t, () -> {
            var p = mc().player;
            var k = fightingarts.client.YoyoClient.state(p);
            if (k == null) return;
            long now = mc().level.getGameTime();
            Qa.slot(4).setDown(false);
            mc().options.keyAttack.setDown(false);
            if (k.action() == Yoyo.HOOKED) {
                long age = now - k.start();
                turn(p, Math.clamp(-20 - p.getDeltaMovement().y * 30, -50, 10), .2);
                mc().options.keyUp.setDown(age > 4);
                mc().options.keyJump.setDown(age > 16 && p.getDeltaMovement().y > .28 && p.getDeltaMovement().z > .25);
                flew = now;
                return;
            }
            mc().options.keyJump.setDown(false);
            mc().options.keyUp.setDown(false);
            while (arch < 3 && p.getZ() > 5 + 16 * arch) arch++;
            if (arch == 3) {
                turn(p, 24, .3);
                if (now == flew + 12) Qa.tap(mc().options.keyAttack);
                return;
            }
            Vec3 to = new Vec3(0, Qa.Y + 12.5 + 3 * arch, 9 + 16 * arch).subtract(p.getEyePosition());
            double pitch = -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
            turn(p, pitch, .6);
            if (now > flew + 4 && k.action() != Yoyo.SWAP && Math.abs(p.getXRot() - pitch) < 4 && now % 3 == 0) Qa.tap(Qa.slot(4));
        });
    }

    private static void turn(net.minecraft.client.player.LocalPlayer p, double pitch, double quick) { p.setXRot((float) (p.getXRot() + (pitch - p.getXRot()) * quick)); }

    /** O voo inteiro: monta, sobe, faz a curva, olha para baixo e mergulha em cima de quem esta na frente. */
    private static void flight(int from) {
        toy(from, Yoyo.GRIFFIN);
        int up = from + Yoyo.MOUNT_AT;
        for (int t = up; t < up + 58; t++) {
            int age = t - up;
            Qa.later(t, () -> {
                var p = mc().player;
                if (age < 22) turn(p, -34, .12);
                else if (age < 44) { turn(p, 8, .1); p.setYRot(p.getYRot() + 180f / 22); }
                else {
                    // Mira no grupo antes de mergulhar.
                    Vec3 to = new Vec3(0, Qa.Y + .6, 9.8).subtract(p.getEyePosition());
                    turn(p, Math.toDegrees(-Math.atan2(to.y, Math.hypot(to.x, to.z))), .25);
                    p.setYRot(p.getYRot() + .25f * net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - p.getYRot()));
                }
            });
        }
        Qa.later(up + 59, () -> me(p -> StyleService.attack(p, false)));
    }

    /** Um video por golpe: [shots:film_yoyomovie]. a = comum, b = desperto, e = entrada, v = despertar. */
    static void yoyomovie() {
        kit(StyleId.YOYO);
        run("day", () -> {
            Qa.cmd("time set 11200");
            Qa.filmClock();
        });
        Qa.film("yoyomovie_e", "front", 4, () -> {}, () -> {
            mc().options.hideGui = true;
            Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.COMMON)));
        }, 4, 78);
        enter(StyleId.YOYO, StyleMode.COMMON);
        for (var camera : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
            run("warm " + camera, () -> {
                Qa.rate(20);
                Qa.own(camera);
                me(p -> { YoyoSkills.reset(p); YoyoSkills.input(p, Yoyo.WALK); });
            });
            Qa.pause(60);
        }
        String a = "yoyomovie_a", b = "yoyomovie_b";
        for (String v : new String[]{"side", "fp", "f5"}) {
            boolean own = !v.equals("side");
            // Combo inteiro, e depois o clique segurado.
            Qa.film(a + "0", v, 3, () -> crowd(4.4), () -> {
                if (!own) beside(-4.4, 1.9, .2, 2.6);
                blowsAt(5, 15, 25, 47);
                toy(48, Yoyo.HOLD_CLICK);
                toy(84, Yoyo.LET_CLICK);
            }, 4, 102);
            Qa.film(a + "1", v, 3, () -> crowd(3.2), () -> { if (!own) beside(-4.0, 1.8, .4, 2.0); toy(5, Yoyo.SHIELD); toy(48, Yoyo.LET_SHIELD); }, 4, 66);
            Qa.film(a + "2", v, 3, () -> crowd(6), () -> { if (!own) beside(-9.6, 3.2, 3.4, 6.4); toy(5, Yoyo.WALK); }, 4, 58);
            Qa.film(a + "3", v, 3, () -> crowd(8), () -> {
                if (!own) beside(-6.8, 2.6, 2.2, 5.4);
                toy(5, Yoyo.LASSO);
                Qa.later(72, () -> me(p -> p.getPersistentData().remove("fightingarts_yoyo_3")));
                toy(74, Yoyo.LASSO);
                toy(94, Yoyo.LASSO);
            }, 4, 124);
            Qa.film(a + "4", v, -52, QaScenes::arches, () -> { if (!own) along(-10.5, 2.4, 2.0, 2.6); pilot(4, 130); }, 130, 134);
        }
        // As barras vistas de perto: R, duas cravadas, R.
        for (String v : new String[]{"side", "fp"}) Qa.film(a + "5", v, -16, QaScenes::arches, () -> {
            if (v.equals("side")) beside(-3.6, 1.7, 1.6, 1.4);
            toy(5, Yoyo.FORM);
            blowsAt(20, 32);
            toy(48, Yoyo.FORM);
        }, 4, 64);
        run("no arches", QaScenes::flat);
        if (wantsGriffin()) {
            for (String v : new String[]{"f5", "front"}) if (Qa.want("film_yoyomovie_v_" + v)) {
                Qa.film("yoyomovie_v", v, 4, () -> {}, () -> {
                    mc().options.hideGui = true;
                    me(SantoryuSkills::debugFillAwakening);
                    Qa.later(3, () -> me(p -> StyleService.toggle(p, StyleMode.AWAKENED)));
                }, 4, 116);
                break;
            }
            enter(StyleId.YOYO, StyleMode.AWAKENED);
        }
        for (String v : new String[]{"side", "fp", "f5"}) {
            boolean own = !v.equals("side");
            Qa.film(b + "0", v, 3, () -> crowd(5), () -> { if (!own) beside(-4.8, 2.0, .2, 3.0); me(p -> YoyoSkills.spin(p, 90)); blowsAt(5, 15, 25); }, 4, 50);
            Qa.film(b + "1", v, 3, () -> gangOf(5), () -> { if (!own) beside(-8.4, 3.2, .6, 5.6); toy(5, Yoyo.SHIELD); toy(40, Yoyo.LET_SHIELD); }, 4, 90);
            Qa.film(b + "2", v, 3, () -> gangOf(6), () -> { if (!own) beside(-10.4, 3.4, 3.6, 6.8); toy(5, Yoyo.WALK); }, 4, 62);
            Qa.film(b + "3", v, 3, () -> gangOf(9), () -> { if (!own) beside(-8.0, 3.2, 2.0, 4.6); toy(5, Yoyo.LASSO); }, 4, 84);
            Qa.film(b + "5", v, 8, () -> gangOf(6), () -> { if (!own) beside(-10.5, 4.4, -1.0, 6.4); toy(5, Yoyo.MOON); }, 4, 84);
            Qa.film(b + "6", v, 3, () -> around(), () -> { if (!own) beside(-8.8, 4.2, -5.0, .8); toy(5, Yoyo.STORM); }, 4, 80);
            Qa.film(b + "7", v, 3, () -> { crowd(6); crowd(-9); }, () -> { if (!own) along(-11, 3.6, -3.0, 2.0); flight(5); }, 4, 142);
        }
    }

    private static boolean wantsGriffin() {
        boolean any = Qa.want("film_yoyomovie_v_front");
        for (String v : new String[]{"side", "fp", "f5"}) {
            any |= Qa.want("film_yoyomovie_v_" + v);
            for (int i = 0; i < 8; i++) any |= Qa.want("film_yoyomovie_b" + i + "_" + v);
        }
        return any;
    }

    private static void gangOf(double z) {
        husk(new Vec3(0, 0, z));
        husk(new Vec3(2.0, 0, z + .8));
        husk(new Vec3(-2.1, 0, z + 1.2));
        husk(new Vec3(3.1, 0, z + 2.6));
        husk(new Vec3(-1.0, 0, z + 3.0));
    }

    private static void around() {
        for (int i = 0; i < 6; i++) husk(new Vec3(4.4 * Math.sin(i * 1.05 + .3), 0, 4.4 * Math.cos(i * 1.05 + .3)));
    }

    static void esgrima() {
        kit(StyleId.ESGRIMA);
        enter(StyleId.ESGRIMA, StyleMode.SIMPLE);
        hud("esgrima_simple");
        ceremony(StyleId.ESGRIMA, StyleMode.COMMON, "esgrima_entry", 12, 26, 42, 56);
        hud("esgrima_common");
        for (String v : new String[]{"fp", "close"})
            scene("esgrima_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 3, 6, 12, 14, 17, 23, 26, 29, 34, 36, 40);
        for (String v : new String[]{"fp", "side"}) {
            skill("esgrima_common", 1, v, 3, 6, 2, 4, 7, 10, 24);
            skill("esgrima_common", 2, v, 3, 4, 2, 5, 9, 12, 14, 18);
            skill("esgrima_common", 3, v, 3, 7, 2, 5, 8, 11, 16);
        }
        scene("esgrima_common_4", "fp", -6, () -> husk(new Vec3(0, 0, 8)), () -> tap(slot(4)), 12, 8, 11, 14, 22);
        scene("esgrima_common_4", "far", -6, () -> husk(new Vec3(0, 0, 8)), () -> {
            me(p -> EsgrimaSkills.input(p, Esgrima.LEAP));
            Qa.later(18, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 2, 6, 12, 17, 21, 24, 27, 30);
        ceremony(StyleId.ESGRIMA, StyleMode.AWAKENED, "esgrima_awaken", 10, 28, 42, 56, 60, 66, 80);
        hud("esgrima_awakened");
        Qa.small("esgrima_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("esgrima_awakened", 1, v, 3, 6, 2, 5, 8, 14, 26);
            skill("esgrima_awakened", 2, v, 3, 4, 2, 6, 10, 12, 15, 20);
            skill("esgrima_awakened", 3, v, 3, 7, 2, 7, 11, 14, 19);
            skill("esgrima_awakened", 5, v, 3, 5, 2, 6, 11, 14, 17, 21, 24, 28, 32, 34, 37, 42);
            skill("esgrima_awakened", 6, v, 3, 4, 2, 10, 22, 33, 40);
            scene("esgrima_awakened_7", v, 3, () -> {
                husk(new Vec3(0, 0, 2.6));
                husk(new Vec3(1.7, 0, 3.2));
                husk(new Vec3(-2.2, 0, 6));
            }, () -> {
                tap(slot(7));
                blowsAt(24, 34, 46);
                Qa.later(70, () -> me(p -> EsgrimaSkills.input(p, Esgrima.HUSH)));
            }, 2, 6, 12, 18, 30, 44, 62, 84, 98, 104, 105, 106, 108, 112, 118);
        }
        run("day", () -> Qa.cmd("time set 3000"));
        for (int n : new int[]{1, 2, 3, 6}) skill("esgrima_day", n, "front", 3, 5, 2, 3, 6, 9, 12, 16, 22, 27);
        for (String v : new String[]{"tall", "wide", "fp"}) skill("esgrima_day", 5, v, 3, 5, 2, 8, 12, 14, 17, 22, 24, 32, 35, 39);
        // The ball of the seventh skill from outside, from far and from within
        for (String v : new String[]{"far", "sky", "fp"}) scene("esgrima_dome", v, 3, () -> { husk(new Vec3(0, 0, 2.6)); husk(new Vec3(-2, 0, 5)); husk(new Vec3(3, 0, 15)); }, () -> {
            me(p -> EsgrimaSkills.input(p, Esgrima.HUSH));
            blowsAt(24, 34, 46);
            Qa.later(70, () -> me(p -> EsgrimaSkills.input(p, Esgrima.HUSH)));
        }, 2, 11, 14, 18, 30, 60, 104, 106, 108, 112, 118);
        // The way home of the blade, drawing by drawing, near and before the eyes, with the cane and with a plain sword
        for (boolean plain : new boolean[]{false, true}) {
            String name = plain ? "esgrima_home_iron" : "esgrima_home";
            if (!Qa.want(name)) continue;
            if (plain) kit(StyleId.ESGRIMA);
            run(name, () -> me(p -> StyleWeapons.of(p).setItem(0, new net.minecraft.world.item.ItemStack(plain ? net.minecraft.world.item.Items.IRON_SWORD : Esgrima.CANE_SWORD.get()))));
            pause(20);
            if (plain) enter(StyleId.ESGRIMA, StyleMode.COMMON);
            for (String v : new String[]{"near", "fp"}) {
                scene(name + "_combo", v, 4, () -> {}, () -> blows(0, 10, 21), 24, java.util.stream.IntStream.range(0, 48).toArray());
                if (!plain) scene(name + "_slow", v, 4, () -> {}, () -> {
                    me(p -> EsgrimaSkills.input(p, Esgrima.HUSH));
                    Qa.later(30, () -> me(p -> EsgrimaSkills.input(p, Esgrima.HUSH)));
                }, 2, java.util.stream.IntStream.range(17, 41).map(t -> t * 2).toArray());
            }
        }
        scene("esgrima_day_7", "front", 3, () -> husk(new Vec3(1.5, 0, 2.0)), () -> {
            me(p -> EsgrimaSkills.input(p, Esgrima.HUSH));
            blowsAt(24, 34, 46);
            Qa.later(70, () -> me(p -> EsgrimaSkills.input(p, Esgrima.HUSH)));
        }, 2, 5, 9, 14, 26, 36, 47, 52, 78, 90, 100, 104, 107, 112);
        run("dusk", () -> Qa.cmd("time set 12800"));
        // The other side of the seventh skill: somebody else stops the time.
        scene("esgrima_slowed", "fp", 3, () -> {
            husk(new Vec3(0, 0, 4));
            husk(new Vec3(2, 0, 6));
        }, () -> me(p -> {
            var other = java.util.UUID.randomUUID();
            long now = p.level().getGameTime();
            var center = new Vec3(0, Qa.Y + 1, 3);
            SlowField.open(new SlowField.Field(other, p.level().dimension(), center, Esgrima.HUSH_RADIUS, now + 60));
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new Esgrima.Area(other, center, now, now + 60));
            Qa.later(50, () -> me(q -> {
                SlowField.close(other);
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(q, new Esgrima.Area(other, center, now, -1));
                q.addEffect(new net.minecraft.world.effect.MobEffectInstance(Esgrima.BLURRED, 110));
                q.addEffect(new net.minecraft.world.effect.MobEffectInstance(Esgrima.BLEEDING, 110));
            }));
        }), 2, 4, 20, 40, 56, 70, 100);
    }

    /** The weapon in the fist: before the eyes, and turning with the arm of a fighter who walks, runs, strikes and aims. */
    static void grip() {
        run("day", () -> Qa.cmd("time set 3000"));
        for (StyleId style : new StyleId[]{StyleId.ESGRIMA, StyleId.HIGHWOOD}) {
            String name = style == StyleId.ESGRIMA ? "grip_cane" : "grip_bow";
            if (!Qa.want(name)) continue;
            kit(style);
            enter(style, StyleMode.COMMON);
            for (String v : new String[]{"fp", "near", "left"}) scene(name + "_idle", v, 3, () -> {}, () -> {}, 0, 0, 20);
            for (double speed : new double[]{.11, .26}) for (String v : new String[]{"near", "side"}) {
                boolean run = speed > .2;
                scene(name + (run ? "_run" : "_walk"), v, 3, () -> {}, () -> {
                    Qa.drive = speed;
                    if (run) mc().player.setSprinting(true);
                    Vec3 from = v.equals("near") ? new Vec3(.9, 1.6, 2.7) : new Vec3(-3, 1.6, .4);
                    Qa.look(mc().player.position().add(from), mc().player.position().add(0, 1, 0));
                    Qa.follow = from.subtract(0, 1.775, 0);
                }, 34, 14, 16, 18, 20, 22, 24, 26, 28);
            }
            scene(name + "_walk", "fp", 3, () -> {}, () -> mc().options.keyUp.setDown(true), 30, 14, 18, 22, 26);
            if (style == StyleId.ESGRIMA) {
                for (String v : new String[]{"fp", "near", "side"})
                    scene(name + "_combo", v, 4, () -> {}, () -> blows(0, 10, 21), 24, 1, 2, 3, 5, 8, 11, 12, 13, 14, 16, 22, 24, 26, 28, 30, 31, 34, 40);
                for (String v : new String[]{"fp", "near"}) scene(name + "_guard", v, 3, () -> {}, () -> mc().options.keyUse.setDown(true), 16, 4, 12);
            } else {
                for (double pitch : new double[]{0, -40, 35})
                    for (String v : new String[]{"fp", "near", "side"})
                        scene(name + "_aim" + (pitch < 0 ? "up" : pitch > 0 ? "down" : ""), v, pitch, () -> {}, () -> tap(mc().options.keyAttack), 24, 2, 5, 8, 14, 24, 27, 34, 44, 54, 62);
                if (Qa.want(name + "_sky")) enter(style, StyleMode.AWAKENED);
                for (String v : new String[]{"fp", "near", "side"}) scene(name + "_sky", v, 0, () -> {}, () -> me(p -> HighwoodSkills.input(p, 5)), 2, 4, 10, 16, 24, 32);
                scene(name + "_jump", "side", 0, () -> {}, () -> mc().options.keyJump.setDown(true), 3, 2, 6, 10, 14);
            }
        }
    }

    /** Every kind of sword at the hip, worn and drawn. */
    static void sheaths() {
        run("day", () -> Qa.cmd("time set 3000"));
        var swords = new net.minecraft.world.item.Item[]{Esgrima.CANE_SWORD.get(), net.minecraft.world.item.Items.IRON_SWORD, net.minecraft.world.item.Items.GOLDEN_SWORD,
                net.minecraft.world.item.Items.NETHERITE_SWORD, net.minecraft.world.item.Items.STONE_SWORD};
        for (var item : swords) {
            String name = "sheaths_" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
            if (!Qa.want(name)) continue;
            kit(StyleId.ESGRIMA);
            run(name, () -> me(p -> StyleWeapons.of(p).setItem(0, new net.minecraft.world.item.ItemStack(item))));
            pause(20);
            for (String v : new String[]{"left", "close"}) scene(name + "_worn", v, 3, () -> {}, () -> {}, 0, 4);
            enter(StyleId.ESGRIMA, StyleMode.SIMPLE);
            for (String v : new String[]{"left", "fp"}) scene(name + "_drawn", v, 3, () -> {}, () -> {}, 0, 4);
        }
        kit(StyleId.SANTORYU);
        for (String v : new String[]{"left", "close"}) scene("sheaths_santoryu_worn", v, 3, () -> {}, () -> {}, 0, 4);
        enter(StyleId.SANTORYU, StyleMode.COMMON);
        for (String v : new String[]{"left", "close"}) scene("sheaths_santoryu_drawn", v, 3, () -> {}, () -> {}, 0, 4);
    }

    /** Damage of every skill of every style on one enemy, counted in the game. */
    static void balance() {
        for (StyleId style : new StyleId[]{StyleId.SANTORYU, StyleId.ENXADA, StyleId.MATERIA, StyleId.KUNGFU, StyleId.SAQUE, StyleId.TEATRO, StyleId.FLOWERY, StyleId.DIABLE, StyleId.NUNCHAKU, StyleId.BOXE, StyleId.PISTOLAS, StyleId.BASTAO, StyleId.YOYO, StyleId.ESGRIMA}) {
            if (!Qa.want("balance_" + style.id())) continue;
            kit(style);
            for (StyleMode mode : new StyleMode[]{StyleMode.COMMON, StyleMode.AWAKENED}) {
                pause(200);
                run("free", () -> me(p -> { EsgrimaSkills.reset(p); SantoryuSkills.debugReset(p); }));
                enter(style, mode);
                String name = "balance " + style.id() + " " + mode;
                Qa.measure(name + " blows 3s", 2.0, 60, 8, () -> { for (int t = 0; t < 60; t += 2) Qa.later(t, () -> me(p -> hitNearest(p, style))); });
                for (int key = 1; key <= 7; key++) {
                    if (key == 4 || style == StyleId.SANTORYU && key == 6) continue;
                    int k = key;
                    double far = style == StyleId.SANTORYU && key == 7 || (style == StyleId.ENXADA || style == StyleId.SAQUE) && key == 7 ? 8 : 2.4;
                    Qa.measure(name + " " + key, far, style == StyleId.SANTORYU || style == StyleId.ESGRIMA ? 2 : 60, style == StyleId.ESGRIMA && key == 7 ? 100 : 160, () -> {
                        tap(slot(k));
                        if (style == StyleId.SAQUE && k == 7) Qa.later(20, () -> me(p -> { float at = heightOf(p, victimOf(p)); SaqueSkills.release(p, -.75f, at, .75f, at); }));
                        if (style == StyleId.ESGRIMA && k == 7) {
                            for (int t = 20; t < 160; t += 4) Qa.later(t, () -> me(p -> StyleService.attack(p, false)));
                        }
                    });
                }
            }
        }
    }

    /** Onde riscar no circulo da skill 7 do Saque para o corte passar no meio do alvo. */
    private static float heightOf(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.entity.Entity target) {
        var to = target.getBoundingBox().getCenter().subtract(p.getEyePosition().add(0, -.2, 0));
        return (float) (to.dot(p.getUpVector(1)) / to.dot(p.getLookAngle()) / Math.tan(Saque.CIRCLE));
    }

    private static void hitNearest(net.minecraft.server.level.ServerPlayer p, StyleId style) {
        if (style == StyleId.SANTORYU) p.attack(victimOf(p));
        else StyleService.attack(p, false);
    }

    private static void blowsAt(int... ticks) {
        for (int t : ticks) Qa.later(t, () -> me(p -> StyleService.attack(p, false)));
    }

    private static void shot(String name, String view, double pitch, Runnable prepare, double distance) {
        scene(name, view, pitch, () -> {
            husk(new Vec3(0, 0, distance));
            husk(new Vec3(2.2, 0, distance + 2));
            husk(new Vec3(-2.4, 0, distance + 3));
            prepare.run();
        }, () -> tap(mc().options.keyAttack), 24, 14, 25, 27, 30, 36, 46);
    }

    static void combat() {
        kit(StyleId.SANTORYU);
        enter(StyleId.SANTORYU, StyleMode.COMMON);
        for (String v : new String[]{"fp", "side"}) {
            scene("combat_combo", v, 4, () -> husk(new Vec3(0, 0, 2)), () -> combo(0, 11, 22), 24, 2, 4, 7, 13, 15, 18, 24, 26, 28, 31, 34, 38, 42, 47);
        }
        for (String v : new String[]{"fp", "f5", "side", "low"}) {
            scene("combat_dash", v, 4, () -> husk(new Vec3(0, 0, 7)), () -> {
                mc().options.keyUp.setDown(true);
                tap(key("key.fightingarts.dash"));
            }, 6, 1, 2, 3, 5, 8, 12);
            scene("combat_guard", v, 4, () -> {
                husk(new Vec3(0, 0, 2));
                mc().options.keyUse.setDown(true);
            }, () -> me(p -> {
                var mob = victimOf(p);
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().mobAttack(mob), 6);
            }), 30, 1, 2, 4, 6, 9, 12, 16, 22);
            scene("combat_parry", v, 4, () -> husk(new Vec3(0, 0, 2)), () -> me(p -> {
                StyleDefense.setHeld(p, true);
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().mobAttack(victimOf(p)), 6);
                StyleDefense.setHeld(p, false);
            }), 30, 1, 2, 4, 6, 9, 14, 20);
            scene("combat_hurt", v, 4, () -> husk(new Vec3(0, 0, 2)), () -> me(p -> {
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().mobAttack(victimOf(p)), 6);
            }), 20, 1, 2, 4, 8, 12);
        }
    }

    /** The side that every blow comes from, and who it reaches. */
    static void area() {
        for (StyleId style : new StyleId[]{StyleId.SANTORYU, StyleId.ENXADA, StyleId.KUNGFU}) {
            String name = "area_" + style.id();
            if (!Qa.want(name)) continue;
            kit(style);
            enter(style, StyleMode.COMMON);
            int[] ticks = {1, 2, 3, 4, 5, 6, 8, 12, 13, 14, 15, 16, 17, 19, 23, 24, 25, 26, 27, 28, 30};
            for (String v : new String[]{"fp", "back", "f5"}) {
                scene(name, v, 4, () -> {
                    for (int side = -1; side <= 1; side++) husk(new Vec3(side * 2.0, 0, side == 0 ? 2.3 : 1.2));
                }, () -> blows(0, 11, 22), 24, ticks);
                scene(name + "_grass", v, 8, () -> {
                    husk(new Vec3(0, 0, 2.3));
                    Qa.server(w -> {
                        for (int x = -2; x <= 2; x++) for (int z = 1; z <= 3; z++) for (int y = 0; y < 2; y++)
                            w.setBlock(net.minecraft.core.BlockPos.containing(x, Qa.Y + y, z), net.minecraft.world.level.block.Blocks.TALL_GRASS
                                    .defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, y == 0
                                            ? net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                                            : net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2 | 16);
                    });
                }, () -> blows(0, 11, 22), 24, ticks);
            }
        }
    }

    private static void blows(int... ticks) {
        for (int t : ticks) Qa.later(t, () -> me(p -> StyleService.attack(p, false)));
    }

    /** Blows of a combo at these ticks after now. The camera may stand beside the player, so the server strikes. */
    private static void combo(int... ticks) {
        for (int t : ticks) Qa.later(t, () -> me(p -> {
            var mob = victimOf(p);
            p.attack(mob);
        }));
    }

    static net.minecraft.world.entity.Mob victimOf(net.minecraft.server.level.ServerPlayer p) {
        return p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(24)).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElseThrow();
    }
}
