package fightingarts;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Path;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Exercises the real skill and renderer paths in the integrated game. */
final class CombatFeedbackCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 FLOOR = new Vec3(220.5, 100, -292.5);
    private static final Set<Integer> ANGEL = Set.of(0x000000, 0xffffff);
    private static final Set<Integer> VENDAVAL = Set.of(0x091308, 0xadff77);
    private static volatile int stage;
    private static volatile CameraType perspective = CameraType.FIRST_PERSON;
    private static volatile String before;
    private static volatile String preparing;
    private static volatile String impact;
    private static volatile String after;
    private static long next;
    private static long started;
    private static long combo;
    private static long initialBladeReturn;
    private static long queuedBladeReturn;
    private static Vec3 origin;
    private static long impactAt;
    private static int captureTries;
    private static long heldImageHash;
    private static int frozenReplays;
    private static final boolean DASH_ONLY = "1".equals(System.getenv("FA_DASH_ONLY"));
    private static final boolean HIT_FLAME = "1".equals(System.getenv("FA_HIT_FLAME"));
    private static final boolean PVP_FEEDBACK = "1".equals(System.getenv("FA_PVP_FEEDBACK"));
    private static final boolean PVP_FRAME = "1".equals(System.getenv("FA_PVP_FRAME"));
    private static volatile boolean observerShot;
    private static volatile boolean unseenAngelChecked;
    private static volatile boolean observedAngel;
    private static CombatFeedback.Cue observerCue;
    private static volatile int victimFrames;
    private static net.neoforged.neoforge.common.util.FakePlayer opponent;
    private static volatile boolean pvpCaptured;
    private static CombatFeedback.Cue pvpCue;
    private static long pvpAt;
    private static CombatFeedback.Cue flameCue;
    private static int flameSample;
    private static int flamePeak;
    private static int lightPeak;
    private static int heavyLeft;
    private static NativeImage beforeBloom;
    private static boolean bloomVerified;
    private static int flameLeft;
    private static int flameSpan;
    private static float smallWidth;
    private static Mob flameTarget;
    private static volatile boolean flameFinished;
    private static int dashEnds;
    private static final java.util.List<Double> groundSteps = new java.util.ArrayList<>();
    private static double lastDashZ;
    private static long groundDashTick = Long.MIN_VALUE / 2;
    private static boolean dashShot;
    private static boolean wallDashPressed;
    private static volatile boolean benchmark;
    private static volatile boolean benchmarkDone;
    private static final long[] baseTimes = new long[48];
    private static final long[] activeTimes = new long[48];
    private static long renderStart;
    private static int timedFrames;
    private static net.minecraft.world.entity.monster.Zombie target;

    static void install() {
        var receiver = StyleNetwork.clientCombatFeedback;
        StyleNetwork.clientCombatFeedback = cue -> {
            receiver.accept(cue);
            if (PVP_FRAME && cue.kind().confirmedFrame()) {
                if (MC.player.getUUID().equals(cue.target())) {
                    require(stage == 65 || stage == 67, "confirmed victim frame arrives only on the designated hit");
                    impact = cue.kind() == CombatFeedback.Kind.ANGEL_HIT ? "anjo-pvp-vitima" : "vendaval-pvp-vitima";
                    impactAt = System.nanoTime();
                    captureTries = 0;
                    victimFrames++;
                } else {
                    require(stage == 68 || stage == 70 || stage == 72, "observer receives a designated cue");
                    if (stage == 72) {
                        require(cue.kind() == CombatFeedback.Kind.ANGEL_HIT && !cue.pvp(), "observer can see the Angel frame against a mob");
                        impact = "anjo-observador";
                        impactAt = System.nanoTime();
                        captureTries = 0;
                    } else observerCue = cue;
                }
                return;
            }
            if (PVP_FEEDBACK && cue.pvp()) {
                require(pvpCue == null, "one cue for each PvP response");
                if (cue.kind() == CombatFeedback.Kind.HEAVY) {
                    require(cue.volume() != null && cue.volume().rear().subtract(cue.point()).dot(cue.direction()) > .25,
                            "PvP carries the rear surface of the player hitbox");
                } else {
                    require(cue.kind() == CombatFeedback.Kind.PARRY && cue.volume() == null, "parry has its own world signal");
                }
                pvpCue = cue;
                pvpAt = System.nanoTime();
            }
            if (HIT_FLAME && (cue.kind() == CombatFeedback.Kind.CONTACT || cue.kind() == CombatFeedback.Kind.HEAVY)) {
                require(flameCue == null, "one damage cue per flame sample");
                require(cue.volume() != null && cue.volume().rear().subtract(cue.point()).dot(cue.direction()) > .1,
                        "real damage packet contains a separate back surface");
                if (flameSample == 1) smallWidth = cue.volume().width();
                if (flameSample == 2) require(cue.volume().width() > smallWidth * 2, "large target width reaches renderer");
                flameCue = cue;
                flamePeak = 0;
                flameSpan = 0;
                flameLeft = Integer.MAX_VALUE;
            }
            if (cue.kind() == CombatFeedback.Kind.DASH_END) dashEnds++;
            if (cue.kind() == CombatFeedback.Kind.DASH_START && groundDashTick == Long.MIN_VALUE / 2) {
                groundDashTick = cue.tick();
                MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                MC.options.hideGui = false;
            }
            if (!cue.kind().frame()) return;
            if (!benchmark && (cue.kind() == CombatFeedback.Kind.VENDAVAL || cue.kind() == CombatFeedback.Kind.ANGEL)) {
                require(preparing != null && impact == null, "unexpected or duplicate frame " + cue.kind());
                impact = preparing;
                impactAt = System.nanoTime();
                captureTries = 0;
            }
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (MC.player == null) return;
            MC.options.pauseOnLostFocus = false;
            MC.options.hideGui = PVP_FRAME && stage >= 64 && stage <= 72
                    || (!PVP_FEEDBACK || stage < 60) && (dashShot || groundDashTick == Long.MIN_VALUE / 2);
            if (MC.screen != null) MC.setScreen(null);
            if (before != null && MC.options.getCameraType() != perspective)
                MC.options.setCameraType(perspective);
            if (stage == 25 && !wallDashPressed) {
                var keysym = com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM;
                net.minecraft.client.KeyMapping.click(keysym.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_ALT));
                wallDashPressed = true;
            }
            if (stage == 20) {
                stage = 21;
                System.out.println(PVP_FRAME ? "FA-REVIEW PASS. Victim palettes, Vendaval world flash and visible Angel observer frame."
                        : PVP_FEEDBACK ? "FA-REVIEW PASS. PvP player bounds, directional hit and parry response."
                        : HIT_FLAME ? "FA-REVIEW PASS. Dash and directional hit flame at two strengths."
                        : DASH_ONLY ? "FA-REVIEW PASS. Dash curve, wall, air use, HUD and wind."
                        : "FA-REVIEW PASS. Impact palettes, repetition, dash and combo buffer.");
                MC.stop();
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) -> {
            if ((stage == 34 || stage == 35) && event.getEntity() == target)
                System.out.println("FA-COMBAT Akker tick " + (target.level().getGameTime() - combo)
                        + " damage=" + event.getNewDamage() + " thorn=" + event.getSource().is(EnxadaSkills.PERIODIC_DAMAGE));
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> benchmarkStart());
        NeoForge.EVENT_BUS.addListener(CombatFeedbackCheck::render);
        NeoForge.EVENT_BUS.addListener(CombatFeedbackCheck::server);
        if (HIT_FLAME) {
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderLevelStageEvent event) -> {
                if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && flameSample == 1
                        && flameCue != null && !bloomVerified && MC.level.getGameTime() - flameCue.tick() >= 1)
                    beforeBloom = Screenshot.takeScreenshot(MC.getMainRenderTarget());
            });
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, CombatFeedbackCheck::verifyBloom);
        }
    }

    private static void verifyBloom(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || beforeBloom == null) return;
        try (NativeImage before = beforeBloom; NativeImage after = Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
            beforeBloom = null;
            int illuminated = 0;
            for (int y = 0; y < after.getHeight(); y += 2) {
                for (int x = 0; x < after.getWidth(); x += 2) {
                    int a = rgb(before, x, y), b = rgb(after, x, y);
                    if ((b >> 16) - (a >> 16) > 12 && (b >> 8 & 255) - (a >> 8 & 255) > 8) illuminated++;
                }
            }
            require(illuminated > 120, "bloom brightens neighboring red and green pixels: " + illuminated);
            require(rgb(before, 3, 3) == rgb(after, 3, 3), "bloom leaves distant sky untouched");
            var screenshots = Path.of("screenshots");
            java.nio.file.Files.createDirectories(screenshots);
            before.writeToFile(screenshots.resolve("contato-pesado-sem-bloom.png"));
            after.writeToFile(screenshots.resolve("contato-pesado-com-bloom.png"));
            System.out.println("FA-COMBAT bloom brightened " + illuminated + " sampled pixels on the same frame");
            bloomVerified = true;
        } catch (java.io.IOException error) {
            throw new java.io.UncheckedIOException(error);
        }
    }

    private static void render(RenderFrameEvent.Post event) {
        if (MC.level == null || MC.player == null || MC.screen != null) return;
        if (PVP_FRAME && observerCue != null && MC.level.getGameTime() >= observerCue.tick() + 1) {
            require(!fightingarts.client.CombatFeedbackClient.isSceneFrozen(), "observer keeps a live view");
            if (observerCue.kind() == CombatFeedback.Kind.ANGEL_HIT) {
                unseenAngelChecked = true;
            } else {
                try (NativeImage image = Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
                    int green = 0;
                    for (int x = image.getWidth() / 3; x < image.getWidth() * 2 / 3; x += 2) {
                        for (int y = image.getHeight() / 3; y < image.getHeight() * 2 / 3; y += 2) {
                            int color = rgb(image, x, y);
                            if ((color >> 8 & 255) > 205 && color >> 16 > 125 && (color & 255) < 155) green++;
                        }
                    }
                    require(green > 8, "observer sees the colored world flash: " + green);
                }
                snapshot("pvp-observador", null);
                observerShot = true;
            }
            observerCue = null;
        }
        if (PVP_FEEDBACK && pvpCue != null) capturePvp();
        if (HIT_FLAME && flameCue != null) captureFlame();
        if (!dashShot && MC.level.getGameTime() >= groundDashTick + 1 && groundDashTick != Long.MIN_VALUE / 2
                && MC.gameRenderer.getMainCamera().isDetached()) {
            snapshot("dash-vento-hud-f5", null);
            dashShot = true;
            MC.options.hideGui = true;
        }
        if (benchmark && renderStart != 0) benchmarkFinish();
        if (before != null && MC.options.getCameraType() == perspective
                && MC.gameRenderer.getMainCamera().isDetached() != perspective.isFirstPerson()) {
            snapshot(before + "-antes", null);
            before = null;
        }
        if (impact != null) {
            Set<Integer> expected = impact.startsWith("anjo") ? ANGEL : VENDAVAL;
            if (snapshot(impact + "-impacto", expected)) {
                if (impact.equals("anjo-observador")) observedAngel = true;
                after = impact;
                impact = null;
            } else if (++captureTries >= 4) {
                throw new AssertionError("FA-COMBAT-FEEDBACK FAIL could not read bicolor frame " + impact);
            }
        } else if (after != null && fightingarts.client.CombatFeedbackClient.isSceneFrozen()) {
            try (NativeImage held = heldPicture()) {
                require(pixelHash(held) == heldImageHash, "the frozen scene pixels stay unchanged");
                frozenReplays++;
            }
        }
        if (after != null && System.nanoTime() - impactAt >= 300_000_000L) {
            snapshot(after + "-depois", null);
            after = null;
            preparing = null;
        }
    }

    private static void capturePvp() {
        String key = pvpCue.kind() == CombatFeedback.Kind.PARRY ? "pvp-golpe-aparado"
                : pvpCue.actor().equals(MC.player.getUUID()) ? "pvp-acerto-confirmado" : "pvp-golpe-recebido";
        boolean receiving = key.equals("pvp-golpe-recebido");
        if (receiving && MC.level.getGameTime() < pvpCue.tick() + 1) return;
        try (NativeImage image = Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
            double scale = MC.getWindow().getGuiScale();
            int middleX = image.getWidth() / 2, middleY = image.getHeight() / 2;
            int redPixels = 0;
            for (int x = middleX + (int)(20 * scale); x < middleX + (int)(32 * scale); x++) {
                for (int y = middleY - (int)(11 * scale); y < middleY + (int)(11 * scale); y++) {
                    int color = rgb(image, x, y), red = color >> 16;
                    if (red > 175 && red - (color >> 8 & 255) > 54 && red - (color & 255) > 63) redPixels++;
                }
            }
            if (receiving && redPixels < 5) {
                require(System.nanoTime() - pvpAt < 300_000_000L, "directional cue visible on the attacker's side");
                return;
            }
            if (receiving) {
                int gold = 0;
                for (int x = 6; x < middleX - 70; x += 2) {
                    for (int y = middleY / 2; y < middleY + 80; y += 2) {
                        int color = rgb(image, x, y), red = color >> 16, green = color >> 8 & 255;
                        if (red > 225 && green > 156 && green - (color & 255) > 83) gold++;
                    }
                }
                require(gold > 20, "golden flame visible behind the struck player: " + gold);
            }
            require(!fightingarts.client.CombatFeedbackClient.isSceneFrozen(), "PvP contact leaves victim's scene live");
            snapshot(key, null);
            pvpCue = null;
            pvpCaptured = true;
        }
    }

    private static void captureFlame() {
        long age = MC.level.getGameTime() - flameCue.tick();
        String name = switch (flameSample) {
            case 0 -> "contato-leve-lateral";
            case 1 -> "contato-pesado-lateral";
            case 2 -> "contato-ravager-lateral";
            default -> "contato-pesado-fp";
        };
        try (NativeImage image = Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
            int yellow = 0;
            int left = image.getWidth(), right = 0;
            for (int y = image.getHeight() / 6; y < image.getHeight() * 5 / 6; y += 2) {
                for (int x = 8; x < image.getWidth() - 8; x += 2) {
                    int color = rgb(image, x, y);
                    int red = color >> 16, green = color >> 8 & 255, blue = color & 255;
                    boolean bright = flameSample < 3 ? red > 225 && green > 145 && red >= green && green - blue > 68
                            : Math.abs(x - image.getWidth() / 2) < 70 && Math.abs(y - image.getHeight() / 2) < 55
                            && red > 239 && green > 224 && blue > 140;
                    if (bright) {
                        yellow++;
                        left = Math.min(left, x);
                        right = Math.max(right, x);
                    }
                }
            }
            if (age <= 4 && (flamePeak == 0 || yellow > flamePeak)) {
                java.nio.file.Files.createDirectories(Path.of("screenshots"));
                image.writeToFile(Path.of("screenshots", name + "-pico.png"));
                flamePeak = yellow;
                flameSpan = right - left;
                flameLeft = left;
            }
            if (age >= 12) {
                image.writeToFile(Path.of("screenshots", name + "-depois.png"));
                require(flamePeak > yellow + 6, name + " visibly dissipates: " + flamePeak + " / " + yellow);
                int gain = flamePeak - yellow;
                if (flameSample == 0) lightPeak = gain;
                if (flameSample == 1) heavyLeft = flameLeft;
                System.out.println("FA-COMBAT flame " + name + " peak=" + flamePeak + " after=" + yellow
                        + " span=" + flameSpan + " left=" + flameLeft);
                if (flameSample == 1) require(gain > lightPeak * 1.5, "heavier hit has a larger yellow footprint: "
                        + gain + " vs " + lightPeak);
                if (flameSample == 2) require(flameLeft < heavyLeft - 12, "wide mob sends flames farther across the side view");
                flameCue = null;
                flameFinished = true;
            }
        } catch (java.io.IOException error) {
            throw new java.io.UncheckedIOException(error);
        }
    }

    private static boolean snapshot(String name, Set<Integer> expected) {
        if (expected != null && !verifyPalette(name, expected)) return false;
        try (NativeImage image = Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
            if (expected != null) {
                int points = 0, matches = 0;
                for (int y = 2; y < image.getHeight() - 2; y += 8) {
                    for (int x = 2; x < image.getWidth() - 2; x += 8) {
                        points++;
                        if (expected.contains(rgb(image, x, y))) matches++;
                    }
                }
                require(matches > points * .95, "bicolor scene presented behind the HUD: " + matches + "/" + points);
            }
            var screenshots = Path.of("screenshots");
            java.nio.file.Files.createDirectories(screenshots);
            image.writeToFile(screenshots.resolve(name + ".png"));
            return true;
        } catch (java.io.IOException error) {
            throw new java.io.UncheckedIOException(error);
        }
    }

    private static boolean verifyPalette(String name, Set<Integer> expected) {
        if (!fightingarts.client.CombatFeedbackClient.isSceneFrozen()) return false;
        var colors = expected.iterator();
        int dark = colors.next(), light = colors.next();
        try (NativeImage snapshot = heldPicture()) {
            boolean sawDark = false, sawLight = false;
            for (int y = 0; y < snapshot.getHeight(); y++) {
                for (int x = 0; x < snapshot.getWidth(); x++) {
                    int rgb = rgb(snapshot, x, y);
                    if (rgb == dark) sawDark = true;
                    else if (rgb == light) sawLight = true;
                    else throw new AssertionError("FA-COMBAT-FEEDBACK FAIL " + name + " unexpected scene color #" + Integer.toHexString(rgb));
                }
            }
            require(sawDark && sawLight, name + " shows both palette colors");
            heldImageHash = pixelHash(snapshot);
            System.out.println("FA-BICOLOR " + name + " " + expected);
            return true;
        }
    }

    private static NativeImage heldPicture() {
        try {
            var renderer = Class.forName("fightingarts.client.CombatScreenPass");
            var buffer = renderer.getDeclaredField("frozen");
            buffer.setAccessible(true);
            return Screenshot.takeScreenshot((com.mojang.blaze3d.pipeline.RenderTarget)buffer.get(null));
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot read held framebuffer", error);
        }
    }

    private static long pixelHash(NativeImage image) {
        long hash = 1;
        for (int y = 0; y < image.getHeight(); y += 4) {
            for (int x = 0; x < image.getWidth(); x += 4) hash = hash * 31 + image.getPixelRGBA(x, y);
        }
        return hash;
    }

    private static int rgb(NativeImage image, int x, int y) {
        int abgr = image.getPixelRGBA(x, y);
        return ((abgr & 255) << 16) | (abgr & 0x00ff00) | ((abgr >> 16) & 255);
    }

    private static void take(String name, CameraType camera) {
        perspective = camera;
        preparing = name;
        before = name;
    }

    private static void server(ServerTickEvent.Post event) {
        if (event.getServer().getPlayerList().getPlayers().isEmpty() || stage == 20 || stage == 21) return;
        ServerPlayer player = event.getServer().getPlayerList().getPlayers().getFirst();
        long now = player.level().getGameTime();
        if (started == 0) started = now;
        require(now - started < 2300, "timed out at stage " + stage);
        if (now < next) return;
        var style = StyleService.current(player);
        switch (stage) {
            case 0 -> {
                StyleWeapons.of(player).clearContent();
                player.setGameMode(GameType.SURVIVAL);
                player.setHealth(player.getMaxHealth());
                player.removeAllEffects();
                player.clearFire();
                player.getInventory().selected = 8;
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                for (BlockPos pos : BlockPos.betweenClosed(215, 99, -298, 225, 99, -268))
                    player.level().setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
                for (BlockPos pos : BlockPos.betweenClosed(218, 100, -297, 223, 102, -272))
                    player.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                stage++;
                next = now + 14;
            }
            case 1 -> {
                if (style != null || !player.onGround()) return;
                for (int slot = 0; slot < 3; slot++) StyleWeapons.of(player).setItem(slot, new ItemStack(Items.IRON_SWORD));
                StyleService.toggle(player, StyleMode.COMMON);
                stage++;
                if (HIT_FLAME) next = now + 75;
            }
            case 2 -> {
                if (!active(style, StyleMode.COMMON) || !player.onGround()) return;
                origin = player.position();
                CombatDash.request(player, 1, 0);
                require(CombatDash.moving(player), "ground dash accepted");
                lastDashZ = origin.z;
                stage++;
            }
            case 3 -> {
                double step = player.getZ() - lastDashZ;
                if (step > .01) groundSteps.add(step);
                lastDashZ = player.getZ();
                if (CombatDash.moving(player)) return;
                require(groundSteps.size() == 4, "four ground dash steps: " + groundSteps);
                for (int i = 1; i < groundSteps.size(); i++)
                    require(groundSteps.get(i) < groundSteps.get(i - 1), "dash decelerates: " + groundSteps);
                System.out.println("FA-DASH ground steps " + groundSteps);
                require(Math.abs(player.getZ() - origin.z - 3) < .12 && Math.abs(player.getY() - origin.y) < .1,
                        "ground dash travels three blocks and preserves altitude: " + player.position().subtract(origin)
                                + " moving=" + CombatDash.moving(player) + " onGround=" + player.onGround());
                CombatDash.request(player, -1, 0);
                require(!CombatDash.moving(player), "dash cooldown blocks double press");
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                StyleService.attack(player, false);
                combo = now;
                stage++;
                next = now + 7;
            }
            case 4 -> {
                StyleService.requestBufferedBasic(player, -1);
                require(StyleService.current(player).comboStart() == combo, "buffer must wait for recovery");
                stage++;
                next = now + 3;
            }
            case 5 -> {
                require(style.combo() == 2 && style.comboStart() == combo + 10, "basic fires on first unlocked server tick");
                stage++;
                next = now + 20;
            }
            case 6 -> {
                player.level().setBlockAndUpdate(new BlockPos(220, 100, -291), Blocks.STONE.defaultBlockState());
                player.level().setBlockAndUpdate(new BlockPos(220, 101, -291), Blocks.STONE.defaultBlockState());
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                stage = 25;
                next = now + 4;
            }
            case 25 -> {
                if (player.getZ() <= FLOOR.z + .1) return;
                stage = 26;
                next = now + 5;
            }
            case 26 -> {
                require(player.getZ() > FLOOR.z + .1 && player.getZ() <= -291.28,
                        "wall limits dash by player collision box: " + player.getZ());
                player.level().setBlockAndUpdate(new BlockPos(220, 100, -291), Blocks.AIR.defaultBlockState());
                player.level().setBlockAndUpdate(new BlockPos(220, 101, -291), Blocks.AIR.defaultBlockState());
                stage = 27;
                next = now + 25;
            }
            case 27 -> {
                player.connection.teleport(FLOOR.x, FLOOR.y + 24, FLOOR.z, 0, 0);
                stage = 7;
                next = now + 4;
            }
            case 7 -> {
                require(!player.onGround(), "airborne setup");
                // Wait for a client movement packet after the teleport, before measuring the four steps.
                if (player.getY() >= FLOOR.y + 24) return;
                origin = player.position();
                CombatDash.request(player, 1, 0);
                require(CombatDash.moving(player), "air dash accepted");
                stage++;
                next = now + 5;
            }
            case 8 -> {
                require(player.getY() < origin.y && Math.abs(player.getZ() - origin.z - 2.4) < .15,
                        "air dash travels 2.4 blocks while falling: " + player.position().subtract(origin));
                player.connection.teleport(FLOOR.x, FLOOR.y + 45, FLOOR.z, 0, 0);
                stage++;
                next = now + 25;
            }
            case 9 -> {
                require(!player.onGround(), "stayed airborne through cooldown");
                CombatDash.request(player, 1, 0);
                require(!CombatDash.moving(player), "one dash per airtime");
                if (PVP_FEEDBACK) {
                    player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = 0;
                    player.setHealth(player.getMaxHealth());
                    opponent = new net.neoforged.neoforge.common.util.FakePlayer(player.serverLevel(),
                            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "CombatFeedbackQA")) {
                        @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) { return false; }
                        @Override public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other) { return true; }
                    };
                    event.getServer().setPvpAllowed(true);
                    clearSpawnInvulnerability(opponent);
                    opponent.moveTo(FLOOR.x - 2.5, FLOOR.y, FLOOR.z, -90, 0);
                    copyStyleForOpponent(player, false);
                    MC.execute(() -> MC.options.setCameraType(CameraType.THIRD_PERSON_BACK));
                    stage = 60;
                    next = now + 14;
                    return;
                }
                if (HIT_FLAME) {
                    player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = 0;
                    MC.execute(() -> {
                        MC.options.setCameraType(CameraType.FIRST_PERSON);
                        var camera = new ArmorStand(MC.level, FLOOR.x + 8, FLOOR.y + .8, FLOOR.z + 4.8);
                        camera.moveTo(camera.getX(), camera.getY(), camera.getZ(), 90, 9);
                        camera.setYHeadRot(90);
                        camera.yHeadRotO = 90;
                        MC.setCameraEntity(camera);
                    });
                    stage = 50;
                    next = now + 10;
                    return;
                }
                if (DASH_ONLY) {
                    require(dashShot && dashEnds == 3, "dash capture and all three completions");
                    stage = 20;
                    return;
                }
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0;
                player.setHealth(player.getMaxHealth());
                take("vendaval-fp", CameraType.FIRST_PERSON);
                stage++;
                next = now + 12;
            }
            case 60 -> {
                require(StyleWeaponEffects.hurt(player, opponent, player.damageSources().playerAttack(player), 9,
                        java.util.List.of()), "confirmed style hit against a server player");
                stage = 61;
                next = now + 14;
            }
            case 61 -> {
                if (!pvpCaptured) return;
                pvpCaptured = false;
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                player.setDeltaMovement(Vec3.ZERO);
                require(StyleWeaponEffects.hurt(opponent, player, opponent.damageSources().playerAttack(opponent), 9,
                        java.util.List.of()), "confirmed style hit received by the real client player");
                stage = 62;
                next = now + 14;
            }
            case 62 -> {
                if (!pvpCaptured) return;
                pvpCaptured = false;
                CombatFeedback.emit(opponent, player, CombatFeedback.Kind.PARRY, opponent.getEyePosition(),
                        new Vec3(1, 0, 0), 26);
                stage = 63;
            }
            case 63 -> {
                if (!pvpCaptured) return;
                if (PVP_FRAME) {
                    CombatFeedback.confirmedFrame(opponent, player, CombatFeedback.Kind.ANGEL_HIT,
                            opponent.getEyePosition(), new Vec3(1, 0, 0), StyleWeaponEffects.healthWithAbsorption(player));
                    stage = 64;
                    next = now + 15;
                    return;
                }
                copyStyleForOpponent(player, true);
                stage = 20;
            }
            case 64, 66 -> {
                player.setHealth(player.getMaxHealth());
                player.invulnerableTime = 0;
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                player.setDeltaMovement(Vec3.ZERO);
                opponent.moveTo(FLOOR.x - 2.5, FLOOR.y, FLOOR.z, -90, 0);
                var kind = stage == 64 ? CombatFeedback.Kind.ANGEL_HIT : CombatFeedback.Kind.VENDAVAL_HIT;
                float health = StyleWeaponEffects.healthWithAbsorption(player);
                require(player.hurt(opponent.damageSources().playerAttack(opponent), 9), "legitimate damage before victim frame");
                stage++;
                CombatFeedback.confirmedFrame(opponent, player, kind, opponent.getEyePosition(), new Vec3(1, 0, 0), health);
                next = now + 15;
            }
            case 65 -> {
                if (victimFrames != 1 || impact != null || after != null) return;
                stage = 66;
            }
            case 67 -> {
                if (victimFrames != 2 || impact != null || after != null) return;
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                player.setDeltaMovement(Vec3.ZERO);
                var distant = new net.neoforged.neoforge.common.util.FakePlayer(player.serverLevel(),
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "FlashTargetQA"));
                distant.setPos(FLOOR.add(0, 0, 3));
                float health = StyleWeaponEffects.healthWithAbsorption(distant);
                distant.setHealth(health - 1);
                stage = 68;
                CombatFeedback.confirmedFrame(opponent, distant, CombatFeedback.Kind.VENDAVAL_HIT,
                        opponent.getEyePosition(), distant.position().subtract(opponent.position()).normalize(), health);
            }
            case 68 -> {
                if (!observerShot) return;
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 180, 0);
                player.setDeltaMovement(Vec3.ZERO);
                target = dummy(player, FLOOR.add(0, 0, 3));
                stage = 69;
                next = now + 10;
            }
            case 69, 71 -> {
                float health = StyleWeaponEffects.healthWithAbsorption(target);
                target.setHealth(health - 1);
                stage++;
                CombatFeedback.confirmedFrame(opponent, target, CombatFeedback.Kind.ANGEL_HIT,
                        opponent.getEyePosition(), target.position().subtract(opponent.position()).normalize(), health);
            }
            case 70 -> {
                if (!unseenAngelChecked) return;
                // The bolt remains visible beyond the ordinary 32-block contact audience.
                player.level().setBlockAndUpdate(BlockPos.containing(FLOOR.add(0, -1, -35)), Blocks.SMOOTH_STONE.defaultBlockState());
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z - 35, 0, 0);
                player.setDeltaMovement(Vec3.ZERO);
                stage = 71;
                next = now + 10;
            }
            case 72 -> {
                if (!observedAngel || impact != null || after != null) return;
                copyStyleForOpponent(player, true);
                stage = 20;
            }
            case 50 -> {
                Vec3 position = FLOOR.add(0, 0, 2.8);
                if (flameSample == 2) {
                    flameTarget = EntityType.RAVAGER.create(player.level());
                    flameTarget.setNoAi(true);
                    flameTarget.setNoGravity(true);
                    flameTarget.setSilent(true);
                    flameTarget.moveTo(position.x, position.y, position.z, 180, 0);
                    player.serverLevel().addFreshEntity(flameTarget);
                } else {
                    flameTarget = dummy(player, position);
                    flameTarget.setYRot(180);
                }
                stage = 51;
                next = now + 8;
            }
            case 51 -> {
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                player.setDeltaMovement(Vec3.ZERO);
                // Keep the comparison's axis fixed even if collision has moved either participant.
                flameTarget.setPos(FLOOR.x, FLOOR.y, FLOOR.z + 2.8);
                float damage = flameSample == 0 ? 3 : 18;
                require(StyleWeaponEffects.hurt(player, flameTarget, player.damageSources().playerAttack(player), damage,
                        java.util.List.of()), "real damage for flame sample " + flameSample);
                stage = 52;
            }
            case 52 -> {
                if (!flameFinished) return;
                flameFinished = false;
                flameTarget.discard();
                if (++flameSample == 4) {
                    require(bloomVerified, "combat bloom verified inside the world pass");
                    stage = 20;
                    return;
                }
                if (flameSample == 3) MC.execute(() -> MC.setCameraEntity(MC.player));
                stage = 50;
                next = now + 10;
            }
            case 10 -> {
                if (before != null) return;
                command(player, "reset");
                vendaval(player);
                require(SantoryuSkills.busy(player), "real Vendaval accepted");
                stage++;
                next = now + 108;
            }
            case 11 -> {
                if (preparing != null) return;
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                target = dummy(player, FLOOR.add(0, 0, 2.8));
                take("vendaval-f5", CameraType.THIRD_PERSON_BACK);
                stage++;
            }
            case 12 -> {
                if (before != null) return;
                command(player, "reset");
                vendaval(player);
                require(SantoryuSkills.busy(player), "second Vendaval accepted");
                stage++;
                next = now + 108;
            }
            case 13 -> {
                if (preparing != null) return;
                require(target.getHealth() < target.getMaxHealth(), "second Vendaval hits its target");
                target.discard();
                StyleWeapons.of(player).clearContent();
                player.connection.teleport(FLOOR.x, FLOOR.y, FLOOR.z, 0, 0);
                stage = 31;
                next = now + 15;
            }
            case 31 -> {
                if (style != null || !player.onGround()) return;
                StyleWeapons.of(player).setItem(0, new ItemStack(Items.IRON_HOE));
                StyleService.toggle(player, StyleMode.COMMON);
                stage = 32;
            }
            case 32 -> {
                if (!active(style, StyleMode.COMMON) || !player.onGround()) return;
                command(player, "awakening");
                StyleService.toggle(player, StyleMode.AWAKENED);
                stage = 33;
            }
            case 33 -> {
                if (!active(style, StyleMode.AWAKENED) || !player.onGround()) return;
                command(player, "reset");
                target = dummy(player, FLOOR.add(0, 0, 2));
                target.getAttribute(Attributes.ARMOR).setBaseValue(0);
                EnxadaSkills.use(player, 3);
                require(EnxadaSkills.busy(player), "awakened chop accepted");
                combo = now;
                stage = 34;
            }
            case 34 -> {
                target.setPos(FLOOR.add(0, 0, 2));
                target.setDeltaMovement(Vec3.ZERO);
                if (now - combo < 28) return;
                require(target.getHealth() == 152, "Akker's four authored contacts keep their damage: " + target.getHealth());
                stage = 35;
                next = combo + 330;
            }
            case 35 -> {
                require(target.getHealth() == 137, "all five thorn pulses keep their damage: " + target.getHealth());
                System.out.println("FA-COMBAT Akker normal damage and five thorn pulses preserved");
                target.discard();
                StyleWeapons.of(player).clearContent();
                stage = 14;
                next = now + 15;
            }
            case 14 -> {
                if (style != null || !player.onGround()) return;
                for (int slot = 0; slot < 2; slot++) StyleWeapons.of(player).setItem(slot, new ItemStack(MatterItems.BLADE.get()));
                StyleService.toggle(player, StyleMode.COMMON);
                stage++;
            }
            case 15 -> {
                if (!active(style, StyleMode.COMMON) || !player.onGround()) return;
                player.level().setBlockAndUpdate(new BlockPos(220, 100, -290), Blocks.STONE.defaultBlockState());
                player.level().setBlockAndUpdate(new BlockPos(220, 101, -290), Blocks.STONE.defaultBlockState());
                MatterSkills.attack(player);
                combo = now;
                initialBladeReturn = MatterSkills.basicReadyAt(player, now);
                require(initialBladeReturn > now + 3 && initialBladeReturn < Long.MAX_VALUE, "first blade left the hand");
                stage = 28;
            }
            case 28 -> {
                long ready = MatterSkills.basicReadyAt(player, now);
                require(now < initialBladeReturn, "wall contact makes the blade return early");
                if (ready >= initialBladeReturn || ready - now > 3 || ready <= now) return;
                queuedBladeReturn = ready;
                MatterSkills.attack(player);
                require(StyleService.current(player).comboStart() == combo, "Matter queues while the blade returns");
                stage = 29;
                next = ready;
            }
            case 29 -> {
                require(style.combo() == 2 && style.comboStart() == queuedBladeReturn,
                        "Matter releases its buffered strike on the actual return tick");
                player.level().setBlockAndUpdate(new BlockPos(220, 100, -290), Blocks.AIR.defaultBlockState());
                player.level().setBlockAndUpdate(new BlockPos(220, 101, -290), Blocks.AIR.defaultBlockState());
                stage = 30;
            }
            case 30 -> {
                if (MatterSkills.bladesAway(player)) return;
                MatterSkills.input(player, MatterNetwork.VARIANT, 1);
                command(player, "awakening");
                StyleService.toggle(player, StyleMode.AWAKENED);
                require(StyleService.current(player).phase().equals("AWAKENING"), "Matter awakening began");
                stage = 16;
            }
            case 16 -> {
                if (!active(style, StyleMode.AWAKENED) || !MatterSkills.matter(player)) return;
                command(player, "reset");
                MatterSkills.input(player, 4, 0);
                require(MatterSkills.holdsAwakening(player), "Angel preparation began");
                stage++;
                next = now + 126;
            }
            case 17 -> {
                require(player.getAbilities().flying, "Angel is flying");
                MatterSkills.input(player, MatterNetwork.VARIANT, 0);
                target = dummy(player, player.position().add(0, 0, 4));
                take("anjo-fp", CameraType.FIRST_PERSON);
                stage++;
            }
            case 18 -> {
                if (before != null) return;
                MatterSkills.attack(player);
                require(target.getHealth() < target.getMaxHealth(), "manual eye bolt deals damage");
                stage++;
                next = now + 18;
            }
            case 19 -> {
                if (preparing != null) return;
                target.setPos(player.position().add(0, 0, 4));
                take("anjo-f5", CameraType.THIRD_PERSON_BACK);
                stage = 22;
                next = now + 2;
            }
            case 22 -> {
                if (before != null) return;
                float health = target.getHealth();
                MatterSkills.attack(player);
                require(target.getHealth() < health, "second manual eye bolt deals damage");
                stage = 23;
            }
            case 23 -> {
                if (preparing != null) return;
                require(dashShot, "third-person dash and HUD captured");
                require(dashEnds == 3, "client received each dash completion exactly once: " + dashEnds);
                benchmark = true;
                stage = 24;
            }
            case 24 -> {
                if (benchmarkDone) stage = 20;
            }
        }
    }

    private static void benchmarkStart() {
        if (!benchmark || MC.level == null || MC.player == null) return;
        if (timedFrames == 0) CombatPresentationConfig.IMPACT_FRAMES.set(false);
        // Adjacent frames share room, camera and load. Warm both variants before sampling.
        CombatPresentationConfig.POST_PROCESSING.set(timedFrames % 2 != 0);
        StyleNetwork.clientCombatFeedback.accept(new CombatFeedback.Cue(-1L - timedFrames, MC.level.dimension(),
                MC.level.getGameTime(), MC.player.getUUID(), null, StyleId.SANTORYU, CombatFeedback.Kind.VENDAVAL,
                MC.player.getEyePosition().add(0, 0, 4), new Vec3(0, 0, 1), 0, MC.level.getGameTime(), false, null));
        org.lwjgl.opengl.GL11.glFinish();
        renderStart = System.nanoTime();
    }

    private static void benchmarkFinish() {
        org.lwjgl.opengl.GL11.glFinish();
        long duration = System.nanoTime() - renderStart;
        if (timedFrames >= 24) {
            var times = timedFrames % 2 != 0 ? activeTimes : baseTimes;
            times[(timedFrames - 24) / 2] = duration;
        }
        renderStart = 0;
        if (++timedFrames < 120) return;
        java.util.Arrays.sort(baseTimes);
        java.util.Arrays.sort(activeTimes);
        System.out.printf(java.util.Locale.ROOT, "FA-COMBAT P95 %dx%d sem passe %.2f ms com passe %.2f ms%n",
                MC.getMainRenderTarget().width, MC.getMainRenderTarget().height, baseTimes[45] / 1e6, activeTimes[45] / 1e6);
        System.out.println("FA-COMBAT frozen framebuffer reads " + frozenReplays);
        CombatPresentationConfig.IMPACT_FRAMES.set(true);
        CombatPresentationConfig.POST_PROCESSING.set(true);
        benchmark = false;
        benchmarkDone = true;
    }

    private static net.minecraft.world.entity.monster.Zombie dummy(ServerPlayer player, Vec3 position) {
        var result = EntityType.HUSK.create(player.level());
        result.setNoAi(true);
        result.setSilent(true);
        result.setNoGravity(true);
        result.setPersistenceRequired();
        result.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        result.setHealth(200);
        result.setPos(position);
        player.serverLevel().addFreshEntity(result);
        return result;
    }

    private static boolean active(StyleState style, StyleMode mode) {
        return style != null && style.mode() == mode && style.phase().equals("ACTIVE");
    }

    private static void vendaval(ServerPlayer player) {
        try {
            var use = SantoryuSkills.class.getDeclaredMethod("use", ServerPlayer.class, int.class, float.class);
            use.setAccessible(true);
            use.invoke(null, player, 3, 0f);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot exercise Vendaval", error);
        }
    }

    private static void command(ServerPlayer player, String command) {
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2),
                "fightingarts debug " + command);
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new AssertionError("FA-COMBAT-FEEDBACK FAIL " + reason);
    }

    @SuppressWarnings("unchecked")
    private static void copyStyleForOpponent(ServerPlayer player, boolean remove) {
        try {
            var field = StyleService.class.getDeclaredField("STATES");
            field.setAccessible(true);
            var states = (java.util.Map<java.util.UUID, Object>) field.get(null);
            if (remove) states.remove(opponent.getUUID());
            else states.put(opponent.getUUID(), states.get(player.getUUID()));
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot set up the PvP fixture style", error);
        }
    }

    private static void clearSpawnInvulnerability(ServerPlayer player) {
        try {
            var field = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            field.setAccessible(true);
            field.setInt(player, 0);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot prepare the PvP fixture target", error);
        }
    }
}
