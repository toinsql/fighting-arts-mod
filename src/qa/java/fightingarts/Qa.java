package fightingarts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** Development only: opens a flat world, plays every style and takes pictures of the running game. */
@EventBusSubscriber(modid = FightingArts.MOD_ID, value = Dist.CLIENT)
final class Qa {
    private static final String WANTED = System.getProperty("fa.qa.scenes", "");
    private static final boolean ON = !WANTED.isEmpty() || !QaFixture.NAME.isEmpty();
    private static final Set<String> WANT = new TreeSet<>(Arrays.asList(WANTED.split("[,;]")));
    static final double Y = -60;
    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<Shot> SHOTS = new ArrayList<>();
    private static int at = -1, wait;
    private static long limitAt, trigger;
    private static boolean opened, spoken, failed;
    private static long began;
    private static ArmorStand eye;

    private Qa() {}

    private record Step(String name, Runnable start, BooleanSupplier done, int seconds) {}
    private record Shot(String name, double tick) {}

    static Minecraft mc() { return Minecraft.getInstance(); }

    static void log(String s) { System.out.println("[QA] " + s); }

    static void server(Consumer<ServerLevel> work) {
        MinecraftServer s = mc().getSingleplayerServer();
        s.execute(() -> {
            try {
                work.accept(s.overworld());
            } catch (RuntimeException | AssertionError x) {
                System.out.println("[QA] FAIL server step at " + (at >= 0 && at < STEPS.size() ? STEPS.get(at).name : "start"));
                x.printStackTrace(System.out);
            }
        });
    }

    static void me(Consumer<ServerPlayer> work) {
        server(w -> w.getServer().getPlayerList().getPlayers().stream().findFirst().ifPresent(work));
    }

    static void cmd(String c) {
        server(w -> w.getServer().getCommands().performPrefixedCommand(w.getServer().createCommandSourceStack()
                .withPosition(new Vec3(0, Y, 0)).withRotation(new Vec2(0, 0)).withSuppressedOutput(), c));
    }

    static void rate(int r) { cmd("tick rate " + r); }

    static void step(String name, Runnable start, BooleanSupplier done, int seconds) {
        STEPS.add(new Step(name, start, done, seconds));
    }

    static void run(String name, Runnable start) { step(name, start, () -> true, 5); }

    static void pause(int ticks) { step("wait", () -> wait = ticks, () -> --wait <= 0, 60); }

    static boolean want(String name) {
        if (WANT.contains("all")) return true;
        for (String w : WANT) if (!w.isEmpty() && (name.equals(w) || name.startsWith(w + "_") || w.startsWith(name + "_"))) return true;
        // film_sons_materia_b_ quer tudo que comeca assim: b0, b1, b2.
        for (String w : WANT) if (w.endsWith("_") && name.startsWith(w.substring(0, w.length() - 1))) return true;
        return false;
    }

    // ---- camera ----
    static void look(Vec3 from, Vec3 to) {
        eye = new ArmorStand(mc().level, from.x, from.y - 1.775, from.z);
        Vec3 d = to.subtract(from);
        eye.setYRot((float)Math.toDegrees(Math.atan2(-d.x, d.z)));
        eye.setXRot((float)-Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
        eye.yRotO = eye.getYRot();
        eye.xRotO = eye.getXRot();
        eye.xo = eye.xOld = eye.getX();
        eye.yo = eye.yOld = eye.getY();
        eye.zo = eye.zOld = eye.getZ();
        eye.yHeadRot = eye.yHeadRotO = eye.getYRot();
        mc().options.setCameraType(CameraType.FIRST_PERSON);
        mc().setCameraEntity(eye);
    }

    static void own(CameraType type) {
        mc().setCameraEntity(mc().player);
        mc().options.setCameraType(type);
    }

    static void view(String v) {
        switch (v) {
            case "fp" -> own(CameraType.FIRST_PERSON);
            case "f5" -> own(CameraType.THIRD_PERSON_BACK);
            case "front" -> own(CameraType.THIRD_PERSON_FRONT);
            case "side" -> look(new Vec3(-5.4, Y + 2.3, -.4), new Vec3(.6, Y + 1.0, 3.2));
            case "low" -> look(new Vec3(-4.2, Y + 1.1, -.6), new Vec3(.6, Y + .7, 2.6));
            case "wide" -> look(new Vec3(-8.6, Y + 4.0, -2.6), new Vec3(.9, Y + 1.2, 6));
            case "far" -> look(new Vec3(-20, Y + 11, -12), new Vec3(1, Y + 4, 9));
            case "back" -> look(new Vec3(1.1, Y + 3.3, -3.6), new Vec3(0, Y + .9, 1.6));
            case "near" -> look(new Vec3(.9, Y + 1.45, 2.7), new Vec3(.25, Y + 1.05, 0));
            case "nearleft" -> look(new Vec3(-1.9, Y + 1.75, 2.0), new Vec3(.1, Y + 1.0, .1));
            case "tall" -> look(new Vec3(-8.5, Y + 3.2, 10.5), new Vec3(1.2, Y + 4.3, 0));
            case "sky" -> look(new Vec3(-22, Y + 6, 14), new Vec3(0, Y + 4, 1));
            case "left" -> look(new Vec3(3.0, Y + 1.5, 1.9), new Vec3(.15, Y + .95, 0));
            case "close" -> look(new Vec3(-3.2, Y + 1.7, 3.4), new Vec3(.1, Y + 1.0, 1.4));
            default -> throw new IllegalArgumentException(v);
        }
        mc().options.hideGui = !v.equals("fp") && !v.equals("f5");
    }

    // ---- keys ----
    static KeyMapping key(String name) {
        return Arrays.stream(mc().options.keyMappings).filter(k -> k.getName().equals(name)).findFirst().orElseThrow();
    }

    static void tap(KeyMapping key) {
        key.setDown(true);
        KeyMapping.click(key.getKey());
    }

    static KeyMapping slot(int n) { return mc().options.keyHotbarSlots[n - 1]; }

    static void releaseAll() {
        for (var k : mc().options.keyMappings) k.setDown(false);
    }

    // ---- world ----
    static void stage() {
        server(w -> {
            BlockState[] floor = {Blocks.DEEPSLATE_TILES.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
                    Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState()};
            for (BlockPos p : BlockPos.betweenClosed(-13, -61, -13, 13, -61, 26)) {
                int n = Math.floorMod(p.getX() * 31 + p.getZ() * 17 + (p.getX() * p.getZ()) % 7, 9);
                w.setBlockAndUpdate(p, floor[n < 4 ? 0 : n < 7 ? 1 : n == 7 ? 2 : 3]);
            }
            for (BlockPos p : BlockPos.betweenClosed(-13, -60, 27, 13, -55, 28)) {
                boolean post = Math.floorMod(p.getX(), 6) == 1;
                if (p.getZ() == 28 && !post || p.getZ() == 27 && post)
                    w.setBlockAndUpdate(p, post ? Blocks.DARK_OAK_LOG.defaultBlockState()
                            : p.getY() == -55 ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
            }
            for (int x : new int[]{-11, 11}) for (int z : new int[]{-8, 4, 16}) {
                w.setBlockAndUpdate(new BlockPos(x, -60, z), Blocks.STONE_BRICK_WALL.defaultBlockState());
                w.setBlockAndUpdate(new BlockPos(x, -59, z), Blocks.LANTERN.defaultBlockState());
            }
        });
    }

    static void clearMobs() {
        server(w -> {
            for (Entity e : w.getAllEntities()) if (e != null && !(e instanceof ServerPlayer)) e.discard();
            for (BlockPos p : BlockPos.betweenClosed(-14, -60, -13, 14, -56, 26))
                if (w.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock
                        || w.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock)
                    w.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
        });
    }

    static void husk(Vec3 offset) { husk(offset, 1000); }

    static void husk(Vec3 offset, double life) {
        server(w -> {
            var mob = EntityType.HUSK.create(w);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(life);
            mob.setHealth((float) life);
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0);
            mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
            mob.setSilent(true);
            mob.moveTo(offset.x, Y + offset.y, offset.z, 180, 0);
            mob.setYHeadRot(180);
            mob.setYBodyRot(180);
            w.addFreshEntity(mob);
        });
    }

    static Monster victim() {
        for (Entity e : mc().level.entitiesForRendering()) if (e instanceof Monster m) return m;
        return null;
    }

    static void home(double pitch) {
        me(p -> {
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(17);
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
            p.clearFire();
            p.connection.teleport(0, Y, 0, 0, (float)pitch);
            SantoryuSkills.debugReset(p);
            EnxadaSkills.debugReset(p);
            MatterSkills.debugReset(p);
            KungFuSkills.reset(p);
            HighwoodSkills.reset(p);
            EsgrimaSkills.reset(p);
            NunchakuSkills.reset(p);
            BoxeSkills.reset(p);
            PistolasSkills.reset(p);
            BastaoSkills.reset(p);
            YoyoSkills.reset(p);
            DiableSkills.reset(p);
            FlowerySkills.reset(p);
            TeatroSkills.reset(p);
            SaqueSkills.reset(p);
            p.removeAllEffects();
        });
    }

    // ---- styles ----
    static void kit(StyleId style) {
        run(style.id() + " clear", () -> {
            rate(100);
            releaseAll();
            clearMobs();
            own(CameraType.FIRST_PERSON);
            me(p -> StyleWeapons.of(p).clearContent());
        });
        pause(20);
        run(style.id() + " kit", () -> me(p -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            p.getInventory().selected = 8;
            var kit = StyleWeapons.of(p);
            switch (style) {
                case SANTORYU -> {
                    for (int i = 0; i < 3; i++) kit.setItem(i, new ItemStack(i == 2 ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
                }
                case ENXADA -> kit.setItem(0, new ItemStack(Items.IRON_HOE));
                case MATERIA -> {
                    kit.setItem(0, new ItemStack(MatterItems.BLADE.get()));
                    kit.setItem(1, new ItemStack(MatterItems.BLADE.get()));
                }
                case ESGRIMA -> kit.setItem(0, new ItemStack(Esgrima.CANE_SWORD.get()));
                case NUNCHAKU -> kit.setItem(0, Nunchaku.sample());
                case BOXE -> kit.setItem(0, Boxe.sample());
                case PISTOLAS -> kit.setItem(0, Pistolas.sample());
                case BASTAO -> kit.setItem(0, Bastao.sample());
                case YOYO -> kit.setItem(0, Yoyo.sample());
                case DIABLE -> kit.setItem(0, Diable.sample());
                case FLOWERY -> kit.setItem(0, Flowery.sample());
                case TEATRO -> kit.setItem(0, Teatro.sample());
                case SAQUE -> kit.setItem(0, Saque.sample());
                case KUNGFU -> kit.setItem(0, new ItemStack(KungFu.SCROLL.get()));
                case HIGHWOOD -> {
                    kit.setItem(0, new ItemStack(Items.BOW));
                    var bag = new ItemStack(Highwood.QUIVER.get());
                    bag.set(net.minecraft.core.component.DataComponents.CONTAINER,
                            net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(
                                    new ItemStack(Items.ARROW, 64), new ItemStack(Items.ARROW, 64), new ItemStack(Items.ARROW, 64))));
                    kit.setItem(1, bag);
                }
            }
            home(0);
        }));
        pause(20);
    }

    static boolean active(StyleMode mode) {
        var s = fightingarts.client.StyleClient.local();
        return s != null && s.phase().equals("ACTIVE") && s.mode() == mode;
    }

    static void enter(StyleId style, StyleMode mode) {
        step(style.id() + " enter " + mode, () -> {
            rate(100);
            own(CameraType.FIRST_PERSON);
            me(p -> {
                if (mode == StyleMode.AWAKENED) SantoryuSkills.debugFillAwakening(p);
                StyleService.toggle(p, mode);
            });
        }, () -> active(mode), 40);
        pause(30);
    }

    /** Takes pictures while the mode's own entry scene plays. */
    static void ceremony(StyleId style, StyleMode mode, String name, int... ticks) {
        if (!want(name)) {
            enter(style, mode);
            return;
        }
        step(name, () -> {
            rate(14);
            own(CameraType.FIRST_PERSON);
            mc().options.hideGui = false;
            trigger = -1;
            me(p -> {
                if (mode == StyleMode.AWAKENED) SantoryuSkills.debugFillAwakening(p);
                StyleService.toggle(p, mode);
            });
        }, () -> {
            var s = fightingarts.client.StyleClient.local();
            if (trigger < 0 && s != null && s.mode() == mode && !s.phase().equals("ACTIVE")) {
                trigger = s.phaseStart();
                for (int t : ticks) SHOTS.add(new Shot(String.format("%s_%03d", name, t), trigger + t));
            }
            return trigger >= 0 && SHOTS.isEmpty() && active(mode);
        }, 90);
        pause(12);
    }

    /** One scene: put things in place, act, take pictures at the given ticks after the action, then put the keys back. */
    static void scene(String name, String view, double pitch, Runnable setup, Runnable act, int hold, int... ticks) {
        play(name, view, pitch, setup, act, hold, 9, 0, ticks);
    }

    /** A film: 30 drawings for every second of the game. CI joins film-NAME-00000.png and on into NAME.mp4. */
    static void film(String name, String view, double pitch, Runnable setup, Runnable act, int hold, int length) {
        play("film_" + name, view, pitch, setup, act, hold, 4, length);
    }

    static void filmClock() {
        fightingarts.client.CombatFeedbackClient.CLOCK = Qa::gameClock;
        fightingarts.client.CombatFeedbackClient.TICKS = () -> 20;
    }

    private static long gameClock() {
        return (long) ((mc().level.getGameTime() + (double) mc().getTimer().getGameTimeDeltaPartialTick(false)) * 50_000_000);
    }

    private static void play(String name, String view, double pitch, Runnable setup, Runnable act, int hold, int rate, int film, int... ticks) {
        String full = name + "_" + view;
        if (!want(full)) return;
        step(full + " setup", () -> {
            rate(20);
            releaseAll();
            clearMobs();
            home(pitch);
            wait = 0;
        }, () -> {
            if (++wait == 3) {
                setup.run();
                view(view);
            }
            return wait > 16;
        }, 10);
        run(full + " slow", () -> {
            // O llvmpipe pode pular todo o corte entre dois quadros a 9 TPS.
            rate(film == 0 && full.equals("santoryu_common_1_side") ? 2 : rate);
            platesOf = film == 0 && name.startsWith("impact") ? full : null;
            // In a film the drawings take the time of the game, which runs five times slower than the clock.
            fightingarts.client.CombatFeedbackClient.CLOCK = film == 0 ? System::nanoTime : Qa::gameClock;
            fightingarts.client.CombatFeedbackClient.TICKS = film == 0 ? () -> mc().level.tickRateManager().tickrate() : () -> 20;
        });
        pause(2);
        step(full, () -> {
            trigger = mc().level.getGameTime();
            for (int t : ticks) SHOTS.add(new Shot(String.format("%s_%03d", full, t), trigger + t));
            for (int i = 0; i * 2 < film * 3; i++) SHOTS.add(new Shot(String.format("%s-%05d", full.replaceFirst("film_", "film-"), i), trigger + i / 1.5));
            filming = film > 0 ? full.replaceFirst("film_", "") : null;
            filmed = trigger + film;
            act.run();
        }, () -> {
            long age = mc().level.getGameTime() - trigger;
            if (age >= hold) {
                releaseAll();
                drive = 0;
            }
            return SHOTS.isEmpty() && age >= hold;
        }, film > 0 ? 170 : 90);
        step(full + " end", () -> {
            rate(100);
            releaseAll();
            clearMobs();
            follow = null;
            wait = 0;
        }, () -> ++wait > 34, 20);
    }

    /** Another camera leaves the player without steering, so the run is pushed from here. */
    static double drive;
    /** Place of the camera seen from the player, for scenes where it goes along. */
    static Vec3 follow;
    private static final java.util.TreeMap<Long, Runnable> LATER = new java.util.TreeMap<>();

    static void later(int ticks, Runnable act) {
        LATER.merge(mc().level.getGameTime() + ticks, act, (a, b) -> () -> { a.run(); b.run(); });
    }

    static void running(String prefix, int slot, String view, double speed, int hold, int... ticks) {
        scene(prefix + "_" + slot, view, 3, () -> husk(new Vec3(0, 0, 11)), () -> {
            tap(slot(slot));
            drive = speed;
        }, hold, ticks);
    }

    static void skill(String prefix, int slot, String view, double pitch, double distance, int hold, int... ticks) {
        scene(prefix + "_" + slot, view, pitch, () -> {
            husk(new Vec3(0, 0, distance));
            husk(new Vec3(1.5, 0, distance + 1.4));
            husk(new Vec3(-1.9, 0, distance + 2.3));
        }, () -> tap(slot(slot)), hold, ticks);
    }

    /** One enemy, one act, and how much health it cost. */
    static void measure(String name, double far, int hold, int after, Runnable act) {
        step(name + " setup", () -> { rate(100); releaseAll(); clearMobs(); own(CameraType.FIRST_PERSON); home(3); wait = 0; },
                () -> { if (++wait == 6) husk(new Vec3(0, 0, far)); return wait > 24; }, 20);
        step(name, () -> { rate(40); trigger = mc().level.getGameTime(); act.run(); }, () -> {
            long age = mc().level.getGameTime() - trigger;
            if (age >= hold) releaseAll();
            return age >= hold + after;
        }, 60);
        run(name + " result", () -> me(p -> {
            double lost = 0;
            for (Entity e : p.serverLevel().getAllEntities()) if (e instanceof net.minecraft.world.entity.monster.Husk h) lost += 1000 - h.getHealth();
            log(String.format(java.util.Locale.ROOT, "BALANCE %s: %.1f damage, energy %d", name, lost, SantoryuSkills.energy(p)));
        }));
        pause(4);
    }

    static void hud(String prefix) {
        scene(prefix + "_hud", "fp", 4, () -> husk(new Vec3(.4, 0, 6)), () -> {}, 0, 2);
    }

    /** The same HUD on a wide interface, as on a big monitor. */
    static void small(String prefix) {
        if (!want(prefix + "_small_fp")) return;
        run(prefix + " small", () -> {
            mc().options.guiScale().set(2);
            mc().resizeDisplay();
        });
        scene(prefix + "_small", "fp", 4, () -> husk(new Vec3(.4, 0, 6)), () -> {}, 0, 2);
        run(prefix + " large", () -> {
            mc().options.guiScale().set(3);
            mc().resizeDisplay();
        });
    }

    static void basics(String prefix) {
        for (String v : new String[]{"fp", "close"}) {
            scene(prefix + "_basic", v, 4, () -> husk(new Vec3(0, 0, 1.9)), () -> tap(mc().options.keyAttack), 1, 2, 4, 6, 9);
        }
    }

    private static void script() {
        // These scenes show the styles and not the way to them.
        Mastery.open = true;
        run("rules", () -> {
            cmd("time set 12800");
            cmd("weather clear");
            stage();
        });
        pause(40);
        if (want("santoryu")) QaScenes.santoryu();
        if (want("enxada")) QaScenes.enxada();
        if (want("materia")) QaScenes.materia();
        if (want("kungfu")) QaScenes.kungfu();
        if (want("highwood")) QaScenes.highwood();
        if (want("esgrima")) QaScenes.esgrima();
        if (want("nunchaku")) QaScenes.nunchaku();
        if (want("boxe")) QaScenes.boxe();
        if (want("pistolas")) QaScenes.pistolas();
        if (want("film_pistolasmovie")) QaScenes.pistolasmovie();
        if (want("bastao")) QaScenes.bastao();
        if (want("film_bastaomovie")) QaScenes.bastaomovie();
        if (want("yoyo")) QaScenes.yoyo();
        if (want("film_yoyomovie")) QaScenes.yoyomovie();
        if (want("diable")) QaScenes.diable();
        if (want("film_nunchakumovie")) QaScenes.nunchakuFilm();
        if (want("film_diablemovie")) QaScenes.diablemovie();
        if (want("film_boxemovie")) QaScenes.boxemovie();
        if (want("film_juice")) QaScenes.juice();
        if (want("film_sons")) QaScenes.sons();
        if (want("film_sons_briga")) QaScenes.brawl();
        if (want("flowery")) QaScenes.flowery();
        if (want("film_flowerymovie")) QaScenes.flowerymovie();
        if (want("teatro")) QaScenes.teatro();
        if (want("film_teatromovie")) QaScenes.teatromovie();
        if (want("saque")) QaScenes.saque();
        if (want("impact")) QaScenes.impact();
        if (want("film") && (WANT.contains("all") || !want("film_teatromovie") && !want("film_diablemovie") && !want("film_nunchakumovie") && !want("film_boxemovie") && !want("film_pistolasmovie") && !want("film_bastaomovie") && !want("film_yoyomovie") && !want("film_juice") && !want("film_sons"))) QaScenes.film();
        if (want("sheaths")) QaScenes.sheaths();
        if (want("grip")) QaScenes.grip();
        if (want("balance")) QaScenes.balance();
        if (want("combat")) QaScenes.combat();
        if (want("area")) QaScenes.area();
    }

    // ---- engine ----
    private static String filming;
    private static long filmed;
    private static java.io.PrintWriter heard;

    /** For fixtures: films the next ticks of the running game as film-NAME-00000.png and on. */
    static void record(String name, int ticks) {
        filmClock();
        trigger = mc().level.getGameTime();
        for (int i = 0; i * 2 < ticks * 3; i++) SHOTS.add(new Shot(String.format("film-%s-%05d", name, i), trigger + i / 1.5));
        filming = name;
        filmed = trigger + ticks;
    }

    static boolean recorded() { return SHOTS.isEmpty(); }
    /** The film ends here, whatever was planned. */
    static void cut() { SHOTS.clear(); filmed = mc().level.getGameTime(); }
    static void photo(String name) { SHOTS.add(new Shot(name, mc().level.getGameTime())); }

    /** What the player would hear in a film. tools/testing/film_sound.py lays it under the pictures. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    static void sound(net.neoforged.neoforge.client.event.sound.PlaySoundEvent e) {
        var sound = e.getSound();
        if (!ON || filming == null || sound == null || mc().level == null) return;
        double at = mc().level.getGameTime() + (double) mc().getTimer().getGameTimeDeltaPartialTick(false);
        if (at > filmed || sound.getSource() == net.minecraft.sounds.SoundSource.MUSIC || sound.getSource() == net.minecraft.sounds.SoundSource.AMBIENT || sound.getLocation().getPath().startsWith("ui.")) return;
        try {
            if (sound.resolve(mc().getSoundManager()) == null || sound.getSound() == null) return;
            var path = sound.getSound().getPath();
            var folder = new java.io.File(mc().gameDirectory, "film-sounds");
            var file = new java.io.File(folder, path.getNamespace() + "_" + path.getPath().replace('/', '_'));
            if (!file.exists()) {
                folder.mkdirs();
                try (var in = mc().getResourceManager().open(path); var out = new java.io.FileOutputStream(file)) { in.transferTo(out); }
            }
            var camera = mc().gameRenderer.getMainCamera();
            Vec3 way = new Vec3(sound.getX(), sound.getY(), sound.getZ()).subtract(camera.getPosition());
            float volume = sound.getVolume();
            double gain = Math.min(1, volume), pan = 0;
            if (!sound.isRelative()) {
                if (sound.getAttenuation() == net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR) gain *= Math.max(0, 1 - way.length() / (16 * Math.max(1, volume)));
                pan = way.length() < .5 ? 0 : -way.normalize().dot(new Vec3(camera.getLeftVector()));
            }
            if (heard == null) heard = new java.io.PrintWriter(new java.io.FileWriter(new java.io.File(mc().gameDirectory, "film-sounds.tsv")), true);
            heard.printf(java.util.Locale.ROOT, "%s\t%.4f\t%s\t%.4f\t%.4f\t%.3f%n", filming, (at - trigger) / 20, file.getName(), gain, Math.clamp(sound.getPitch(), .5f, 2f), pan);
            // The music comes in softly and goes around, which the list of the film cannot say.
            if (sound.getLocation().getPath().startsWith("music_")) for (double t = (at - trigger) / 20; t < (filmed - trigger) / 20.; t += sound.getLocation().getPath().endsWith("full") ? 96 * 60 / 132. : sound.getLocation().getPath().endsWith("final") ? 128 * 60 / 152. : 40)
                heard.printf(java.util.Locale.ROOT, "%s\t%.4f\t%s\t%.4f\t%.4f\t%.3f%n", filming, t, file.getName(), .5, 1f, 0f);
            // One line for everything the mod asked for, with the name it has in the code.
            log("heard " + filming + " " + String.format(java.util.Locale.ROOT, "%.2f", (at - trigger) / 20) + " " + sound.getLocation() + " " + String.format(java.util.Locale.ROOT, "%.2f", gain));
        } catch (java.io.IOException | RuntimeException x) {
            log("sound " + x);
        }
    }

    @SubscribeEvent
    static void hand(net.neoforged.neoforge.client.event.RenderHandEvent e) {
        if (ON && mc().getCameraEntity() != mc().player) e.setCanceled(true);
    }

    private static float hushed = 1;

    /** How far the other sounds stepped back, for the mix of the film. */
    private static void hush() {
        if (!ON || filming == null || heard == null || mc().level == null) return;
        float now = fightingarts.client.CombatMix.level();
        if (Math.abs(now - hushed) < .01f) return;
        hushed = now;
        double at = mc().level.getGameTime() + (double) mc().getTimer().getGameTimeDeltaPartialTick(false);
        if (at <= filmed) heard.printf(java.util.Locale.ROOT, "%s\t%.4f\t%s\t%.4f\t%.4f\t%.3f%n", filming, (at - trigger) / 20, "@level", now, 1f, 0f);
    }

    /** Set while a scene wants a picture of every drawing of its impact frames. */
    static String platesOf;
    private static String plate = "";

    private static void plates() {
        if (platesOf == null) return;
        String now = fightingarts.client.CombatFeedbackClient.plate();
        if (!now.isEmpty() && !now.equals(plate))
            Screenshot.grab(mc().gameDirectory, platesOf + "_plate" + now + ".png", mc().getMainRenderTarget(), c -> {});
        plate = now;
    }

    @SubscribeEvent
    static void frame(RenderFrameEvent.Post e) {
        plates();
        hush();
        if (SHOTS.isEmpty() || mc().level == null) return;
        double now = mc().level.getGameTime() + (double)e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Shot due = null;
        for (Shot s : SHOTS) if (s.tick <= now && (due == null || s.tick > due.tick)) due = s;
        if (due == null) return;
        for (Shot s : SHOTS) if (s.tick < due.tick) log("LATE skipped " + s.name);
        double limit = due.tick;
        SHOTS.removeIf(s -> s.tick <= limit);
        Screenshot.grab(mc().gameDirectory, due.name + ".png", mc().getMainRenderTarget(), c -> {});
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        if (!ON || failed) return;
        Minecraft mc = mc();
        if (!opened) {
            open(mc);
            return;
        }
        if (!QaFixture.NAME.isEmpty()) return;
        while (mc.level != null && !LATER.isEmpty() && LATER.firstKey() <= mc.level.getGameTime()) LATER.pollFirstEntry().getValue().run();
        if (follow != null && mc.player != null && eye != null) {
            eye.xo = eye.xOld = eye.getX(); eye.yo = eye.yOld = eye.getY(); eye.zo = eye.zOld = eye.getZ();
            eye.setPosRaw(mc.player.getX() + follow.x, mc.player.getY() + follow.y, mc.player.getZ() + follow.z);
        }
        if (drive > .2 && follow != null && mc.player != null) mc.player.setSprinting(true);
        if (drive > 0 && mc.player != null) mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, drive);
        // The game only reports the position of the player that owns the camera.
        if (mc.player != null && mc.getCameraEntity() != mc.player)
            mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(mc.player.getX(), mc.player.getY(),
                    mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot(), mc.player.onGround()));
        if (System.currentTimeMillis() - began > 1000L * 60 * 26) {
            log("FAIL out of time at " + (at < 0 || at >= STEPS.size() ? "start" : STEPS.get(at).name));
            failed = true;
            mc.stop();
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        if (mc.screen != null && !fightingarts.client.SaqueClient.brushing()) mc.setScreen(null);
        if (at < 0) {
            if (++wait < 40) return;
            script();
            begin(0);
            return;
        }
        if (at >= STEPS.size()) return;
        Step now = STEPS.get(at);
        boolean over = System.currentTimeMillis() > limitAt;
        if (over) {
            log("FAIL step timed out: " + now.name + " state " + fightingarts.client.StyleClient.local());
            SHOTS.clear();
        }
        if (over || now.done.getAsBoolean()) begin(at + 1);
    }

    private static void begin(int next) {
        at = next;
        if (at >= STEPS.size()) {
            log("DONE " + STEPS.size() + " steps in " + (System.currentTimeMillis() - began) / 1000 + " s");
            mc().stop();
            return;
        }
        Step s = STEPS.get(at);
        limitAt = System.currentTimeMillis() + s.seconds * 1000L;
        if (!s.name.equals("wait")) log("step " + s.name);
        s.start.run();
    }

    private static void open(Minecraft mc) {
        if (mc.getOverlay() != null || mc.screen == null || mc.level != null) return;
        if (!spoken) {
            spoken = true;
            mc.getLanguageManager().setSelected("pt_br");
            mc.options.languageCode = "pt_br";
            mc.reloadResourcePacks();
            return;
        }
        opened = true;
        began = System.currentTimeMillis();
        var o = mc.options;
        o.onboardAccessibility = false;
        o.pauseOnLostFocus = false;
        o.renderDistance().set(6);
        o.simulationDistance().set(6);
        o.framerateLimit().set(260);
        o.enableVsync().set(false);
        o.cloudStatus().set(CloudStatus.OFF);
        o.guiScale().set(Integer.getInteger("fa.qa.scale", 0));
        mc.resizeDisplay();
        mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
        GameRules r = new GameRules();
        r.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        r.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        r.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        r.getRule(GameRules.RULE_SENDCOMMANDFEEDBACK).set(false, null);
        r.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
        r.getRule(GameRules.RULE_KEEPINVENTORY).set(true, null);
        mc.createWorldOpenFlows().createFreshLevel("qa" + System.currentTimeMillis(),
                new LevelSettings("qa", GameType.SURVIVAL, false, Difficulty.NORMAL, true, r, WorldDataConfiguration.DEFAULT),
                new WorldOptions(7, QaFixture.NAME.equals("MasterWorldCheck"), false), a -> a.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(QaFixture.NAME.equals("MasterWorldCheck") ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
    }
}
