package fightingarts;

import static fightingarts.Qa.*;

import net.minecraft.world.phys.Vec3;

/** The pictures taken for each style. Offsets are ticks after the key press. */
final class QaScenes {
    private QaScenes() {}

    static void review(StyleId id) {
        String name = "take" + id.id();
        kit(id);
        if (id == StyleId.SONDA) {
            scene(name+"_slots","fp",0,()->{},()->{
                var mc = net.minecraft.client.Minecraft.getInstance();
                mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            },0,6);
            run("close inventory",()->net.minecraft.client.Minecraft.getInstance().setScreen(null));
        }
        var score = new SchoolScore(id.id());
        enter(id,StyleMode.COMMON);
        hud(name);
        basics(name);
        for (boolean awake : new boolean[]{false,true}) {
            if (awake) {
                ceremony(id,StyleMode.AWAKENED,name+"_reveal",30,56,63,70,80);
                hud(name+"_awake");
            }
            for (int key=1;key<=(awake ? 7 : 4);key++) {
                String phase = name + (awake ? "_awake" : "_base");
                for (String view : new String[]{"fp",key == 7 ? "wide" : "side"}) {
                    if (key==7 && id==StyleId.NEVE) {
                        scene(phase+"_7",view,0,()->{
                            server(w->{
                                for(int x=-7;x<=7;x++) for(int y=-60;y<-54;y++)
                                    w.setBlockAndUpdate(new net.minecraft.core.BlockPos(x,y,10),
                                            net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                            });
                            husk(new Vec3(0,0,5));
                        },()->{
                            tap(slot(7));
                            for(int i=1;i<=20;i++) {
                                int angle=i<=10?i*3:30-(i-10)*6;
                                later(i*2,()->{
                                    mc().player.setYRot(angle);
                                    mc().player.setXRot(-5+angle*.21f);
                                });
                            }
                        },2,10,21,40,47,52,56,59,61,65,71);
                    } else if (key == 4) {
                        scene(phase+"_4",view,-4,()->husk(new Vec3(0,0,5)),()->{
                            tap(slot(4));
                            later(8,()->tap(mc().options.keyAttack));
                        },10,4,8,12,16,21);
                    }
                    else {
                        var beats = score.beats(key,0,awake);
                        var first = beats.getFirst();
                        var last = beats.getLast();
                        var ticks = new java.util.TreeSet<Integer>();
                        ticks.add(first.tick()-2);
                        if (key==7) { ticks.add(10); ticks.add(21); ticks.add(last.tick()-7); ticks.add(last.tick()+7); }
                        for (var note : beats) ticks.add(note.tick()+2);
                        ticks.add(last.length()-3);
                        skill(phase,key,view,2,2.4,2,ticks.stream().mapToInt(t->t).toArray());
                    }
                }
            }
        }
    }

    static void escolas() {
        for (var id : new StyleId[]{StyleId.SONDA, StyleId.QUILHA, StyleId.FAROL, StyleId.SEDA, StyleId.NEVE, StyleId.VIELA}) {
            kit(id);
            String prefix = "escolas_" + id.id();
            enter(id, StyleMode.COMMON);
            hud(prefix);
            skill(prefix, 1, "side", 3, 2.4, 2, 2, 6, 10);
            skill(prefix, 2, "fp", 3, 2.4, 2, 11);
            ceremony(id, StyleMode.AWAKENED, prefix + "_awake", 64, 72);
            skill(prefix, 7, "wide", 3, 3, 2, 20, 28);
        }
    }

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

    /** Fotos do estilo. [shots:sonda] tira todas, [shots:sonda_common] so as que comecam assim. */
    static void sonda() {
        kit(StyleId.SONDA);
        enter(StyleId.SONDA, StyleMode.SIMPLE);
        hud("sonda_simple");
        ceremony(StyleId.SONDA, StyleMode.COMMON, "sonda_entry", 12, 24, 30, 36, 42, 50);
        hud("sonda_common");
        for (String v : new String[]{"fp", "side"})
            scene("sonda_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 2, 3, 5, 11, 12, 13, 15, 23, 25, 26, 28, 34);
        for (String v : new String[]{"fp", "side"}) {
            skill("sonda_common", 1, v, 3, 6, 2, 4, 6, 8, 11, 16);
            skill("sonda_common", 2, v, 3, 4, 2, 5, 10, 12, 14, 18);
            skill("sonda_common", 3, v, 3, 2.6, 2, 5, 9, 11, 13, 18);
        }
        scene("sonda_common_4", "far", -6, () -> husk(new Vec3(0, 0, 8)), () -> {
            me(p -> SondaSkills.input(p, Sonda.LEAP));
            Qa.later(18, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 2, 6, 12, 17, 21, 24, 27, 30);
        ceremony(StyleId.SONDA, StyleMode.AWAKENED, "sonda_awaken", 14, 34, 42, 54, 60, 63, 72, 86);
        hud("sonda_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("sonda_awakened", 1, v, 3, 6, 2, 6, 10, 14, 18);
            skill("sonda_awakened", 2, v, 3, 4, 2, 8, 12, 15, 20);
            skill("sonda_awakened", 3, v, 3, 2.6, 2, 9, 12, 18, 24);
            skill("sonda_awakened", 5, v, 3, 2.6, 2, 7, 10, 15, 21, 27, 30, 36);
            skill("sonda_awakened", 6, v, 3, 4, 2, 9, 14, 24, 34, 40);
            skill("sonda_awakened", 7, v, 3, 3, 2, 10, 20, 26, 28, 32, 40);
        }
    }

    /** Fotos do estilo. [shots:quilha] tira todas, [shots:quilha_common] so as que comecam assim. */
    static void quilha() {
        kit(StyleId.QUILHA);
        enter(StyleId.QUILHA, StyleMode.SIMPLE);
        hud("quilha_simple");
        ceremony(StyleId.QUILHA, StyleMode.COMMON, "quilha_entry", 12, 24, 30, 36, 42, 50);
        hud("quilha_common");
        for (String v : new String[]{"fp", "side"})
            scene("quilha_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 2, 3, 5, 11, 12, 13, 15, 23, 25, 26, 28, 34);
        for (String v : new String[]{"fp", "side"}) {
            skill("quilha_common", 1, v, 3, 6, 2, 4, 6, 8, 11, 16);
            skill("quilha_common", 2, v, 3, 4, 2, 5, 10, 12, 14, 18);
            skill("quilha_common", 3, v, 3, 2.6, 2, 5, 9, 11, 13, 18);
        }
        scene("quilha_common_4", "far", -6, () -> husk(new Vec3(0, 0, 8)), () -> {
            me(p -> QuilhaSkills.input(p, Quilha.LEAP));
            Qa.later(18, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 2, 6, 12, 17, 21, 24, 27, 30);
        ceremony(StyleId.QUILHA, StyleMode.AWAKENED, "quilha_awaken", 14, 34, 42, 54, 60, 63, 72, 86);
        hud("quilha_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("quilha_awakened", 1, v, 3, 6, 2, 6, 10, 14, 18);
            skill("quilha_awakened", 2, v, 3, 4, 2, 8, 12, 15, 20);
            skill("quilha_awakened", 3, v, 3, 2.6, 2, 9, 12, 18, 24);
            skill("quilha_awakened", 5, v, 3, 2.6, 2, 7, 10, 15, 21, 27, 30, 36);
            skill("quilha_awakened", 6, v, 3, 4, 2, 9, 14, 24, 34, 40);
            skill("quilha_awakened", 7, v, 3, 3, 2, 10, 20, 26, 28, 32, 40);
        }
    }

    /** Fotos do estilo. [shots:farol] tira todas, [shots:farol_common] so as que comecam assim. */
    static void farol() {
        kit(StyleId.FAROL);
        enter(StyleId.FAROL, StyleMode.SIMPLE);
        hud("farol_simple");
        ceremony(StyleId.FAROL, StyleMode.COMMON, "farol_entry", 12, 24, 30, 36, 42, 50);
        hud("farol_common");
        for (String v : new String[]{"fp", "side"})
            scene("farol_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 2, 3, 5, 11, 12, 13, 15, 23, 25, 26, 28, 34);
        for (String v : new String[]{"fp", "side"}) {
            skill("farol_common", 1, v, 3, 6, 2, 4, 6, 8, 11, 16);
            skill("farol_common", 2, v, 3, 4, 2, 5, 10, 12, 14, 18);
            skill("farol_common", 3, v, 3, 2.6, 2, 5, 9, 11, 13, 18);
        }
        scene("farol_common_4", "far", -6, () -> husk(new Vec3(0, 0, 8)), () -> {
            me(p -> FarolSkills.input(p, Farol.LEAP));
            Qa.later(18, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 2, 6, 12, 17, 21, 24, 27, 30);
        ceremony(StyleId.FAROL, StyleMode.AWAKENED, "farol_awaken", 14, 34, 42, 54, 60, 63, 72, 86);
        hud("farol_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("farol_awakened", 1, v, 3, 6, 2, 6, 10, 14, 18);
            skill("farol_awakened", 2, v, 3, 4, 2, 8, 12, 15, 20);
            skill("farol_awakened", 3, v, 3, 2.6, 2, 9, 12, 18, 24);
            skill("farol_awakened", 5, v, 3, 2.6, 2, 7, 10, 15, 21, 27, 30, 36);
            skill("farol_awakened", 6, v, 3, 4, 2, 9, 14, 24, 34, 40);
            skill("farol_awakened", 7, v, 3, 3, 2, 10, 20, 26, 28, 32, 40);
        }
    }

    /** Fotos do estilo. [shots:seda] tira todas, [shots:seda_common] so as que comecam assim. */
    static void seda() {
        kit(StyleId.SEDA);
        enter(StyleId.SEDA, StyleMode.SIMPLE);
        hud("seda_simple");
        ceremony(StyleId.SEDA, StyleMode.COMMON, "seda_entry", 12, 24, 30, 36, 42, 50);
        hud("seda_common");
        for (String v : new String[]{"fp", "side"})
            scene("seda_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 2, 3, 5, 11, 12, 13, 15, 23, 25, 26, 28, 34);
        for (String v : new String[]{"fp", "side"}) {
            skill("seda_common", 1, v, 3, 6, 2, 4, 6, 8, 11, 16);
            skill("seda_common", 2, v, 3, 4, 2, 5, 10, 12, 14, 18);
            skill("seda_common", 3, v, 3, 2.6, 2, 5, 9, 11, 13, 18);
        }
        scene("seda_common_4", "far", -6, () -> husk(new Vec3(0, 0, 8)), () -> {
            me(p -> SedaSkills.input(p, Seda.LEAP));
            Qa.later(18, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 2, 6, 12, 17, 21, 24, 27, 30);
        ceremony(StyleId.SEDA, StyleMode.AWAKENED, "seda_awaken", 14, 34, 42, 54, 60, 63, 72, 86);
        hud("seda_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("seda_awakened", 1, v, 3, 6, 2, 6, 10, 14, 18);
            skill("seda_awakened", 2, v, 3, 4, 2, 8, 12, 15, 20);
            skill("seda_awakened", 3, v, 3, 2.6, 2, 9, 12, 18, 24);
            skill("seda_awakened", 5, v, 3, 2.6, 2, 7, 10, 15, 21, 27, 30, 36);
            skill("seda_awakened", 6, v, 3, 4, 2, 9, 14, 24, 34, 40);
            skill("seda_awakened", 7, v, 3, 3, 2, 10, 20, 26, 28, 32, 40);
        }
    }

    /** Fotos do estilo. [shots:neve] tira todas, [shots:neve_common] so as que comecam assim. */
    static void neve() {
        kit(StyleId.NEVE);
        enter(StyleId.NEVE, StyleMode.SIMPLE);
        hud("neve_simple");
        ceremony(StyleId.NEVE, StyleMode.COMMON, "neve_entry", 12, 24, 30, 36, 42, 50);
        hud("neve_common");
        for (String v : new String[]{"fp", "side"})
            scene("neve_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 2, 3, 5, 11, 12, 13, 15, 23, 25, 26, 28, 34);
        for (String v : new String[]{"fp", "side"}) {
            skill("neve_common", 1, v, 3, 6, 2, 4, 6, 8, 11, 16);
            skill("neve_common", 2, v, 3, 4, 2, 5, 10, 12, 14, 18);
            skill("neve_common", 3, v, 3, 2.6, 2, 5, 9, 11, 13, 18);
        }
        scene("neve_common_4", "far", -6, () -> husk(new Vec3(0, 0, 8)), () -> {
            me(p -> NeveSkills.input(p, Neve.LEAP));
            Qa.later(18, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 2, 6, 12, 17, 21, 24, 27, 30);
        ceremony(StyleId.NEVE, StyleMode.AWAKENED, "neve_awaken", 14, 34, 42, 54, 60, 63, 72, 86);
        hud("neve_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("neve_awakened", 1, v, 3, 6, 2, 6, 10, 14, 18);
            skill("neve_awakened", 2, v, 3, 4, 2, 8, 12, 15, 20);
            skill("neve_awakened", 3, v, 3, 2.6, 2, 9, 12, 18, 24);
            skill("neve_awakened", 5, v, 3, 2.6, 2, 7, 10, 15, 21, 27, 30, 36);
            skill("neve_awakened", 6, v, 3, 4, 2, 9, 14, 24, 34, 40);
            skill("neve_awakened", 7, v, 3, 3, 2, 10, 20, 26, 28, 32, 40);
        }
    }

    /** Fotos do estilo. [shots:viela] tira todas, [shots:viela_common] so as que comecam assim. */
    static void viela() {
        kit(StyleId.VIELA);
        enter(StyleId.VIELA, StyleMode.SIMPLE);
        hud("viela_simple");
        ceremony(StyleId.VIELA, StyleMode.COMMON, "viela_entry", 12, 24, 30, 36, 42, 50);
        hud("viela_common");
        for (String v : new String[]{"fp", "side"})
            scene("viela_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 2, 3, 5, 11, 12, 13, 15, 23, 25, 26, 28, 34);
        for (String v : new String[]{"fp", "side"}) {
            skill("viela_common", 1, v, 3, 6, 2, 4, 6, 8, 11, 16);
            skill("viela_common", 2, v, 3, 4, 2, 5, 10, 12, 14, 18);
            skill("viela_common", 3, v, 3, 2.6, 2, 5, 9, 11, 13, 18);
        }
        scene("viela_common_4", "far", -6, () -> husk(new Vec3(0, 0, 8)), () -> {
            me(p -> VielaSkills.input(p, Viela.LEAP));
            Qa.later(18, () -> me(p -> StyleService.attack(p, false)));
        }, 2, 2, 6, 12, 17, 21, 24, 27, 30);
        ceremony(StyleId.VIELA, StyleMode.AWAKENED, "viela_awaken", 14, 34, 42, 54, 60, 63, 72, 86);
        hud("viela_awakened");
        for (String v : new String[]{"fp", "wide"}) {
            skill("viela_awakened", 1, v, 3, 6, 2, 6, 10, 14, 18);
            skill("viela_awakened", 2, v, 3, 4, 2, 8, 12, 15, 20);
            skill("viela_awakened", 3, v, 3, 2.6, 2, 9, 12, 18, 24);
            skill("viela_awakened", 5, v, 3, 2.6, 2, 7, 10, 15, 21, 27, 30, 36);
            skill("viela_awakened", 6, v, 3, 4, 2, 9, 14, 24, 34, 40);
            skill("viela_awakened", 7, v, 3, 3, 2, 10, 20, 26, 28, 32, 40);
        }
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
        for (StyleId style : new StyleId[]{StyleId.SANTORYU, StyleId.ENXADA, StyleId.MATERIA, StyleId.KUNGFU, StyleId.SONDA, StyleId.QUILHA, StyleId.FAROL, StyleId.SEDA, StyleId.NEVE, StyleId.VIELA, StyleId.ESGRIMA}) {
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
                    double far = style == StyleId.SANTORYU && key == 7 || style == StyleId.ENXADA && key == 7 ? 8 : 2.4;
                    Qa.measure(name + " " + key, far, style == StyleId.SANTORYU || style == StyleId.ESGRIMA ? 2 : 60, style == StyleId.ESGRIMA && key == 7 ? 100 : 160, () -> {
                        tap(slot(k));
                        if (style == StyleId.ESGRIMA && k == 7) {
                            for (int t = 20; t < 160; t += 4) Qa.later(t, () -> me(p -> StyleService.attack(p, false)));
                        }
                    });
                }
            }
        }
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
