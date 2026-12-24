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
            skill("santoryu_common", 1, v, 3, 4, 2, 8, 16, 18, 22, 28);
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
