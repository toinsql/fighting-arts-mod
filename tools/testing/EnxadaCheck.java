package fightingarts;

import com.mojang.blaze3d.platform.InputConstants;
import fightingarts.client.StyleClient;
import fightingarts.client.AwakeningAtmosphere;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.lwjgl.glfw.GLFW;

/** Runs the Enxada against real collision, inputs, payloads and damage in a copied save. */
final class EnxadaCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final double X = 220.5, Y = 100, Z = -290.5;
    private static final String SOULS = "fightingarts_enxada_souls";
    private static volatile int stage;
    private static volatile String capture;
    private static volatile boolean attacked;
    private static boolean bloomCaptured;
    private static int crowFrames;
    private static int offFrames;
    private static int commonFrames;
    private static boolean offShot;
    private static boolean skullFrame, beamFrame, lateBeamFrame, blockLifted;
    private static volatile boolean waitingZoomChecked;
    private static volatile boolean midZoomChecked;
    private static volatile boolean endZoomChecked;
    private static volatile boolean heldZoomChecked;
    private static boolean groundingFrame;
    private static double awakeningExpected, awakeningObserved;
    private static int awakeningHits;
    private static Vec3 awakeningAnchor;
    private static net.minecraft.world.level.block.state.BlockState originalSoil;
    private static int timeout;
    private static long at, comboAt;
    private static long entryAt = Long.MIN_VALUE;
    private static Mob target, side, far, blocked;
    private static double crest, startZ;
    private static Vec3 lastClientPosition;
    private static double slideGroundSpeed;
    private static double slideFlightSpeed;
    private static int slideFlightTicks;
    private static int slideWallZ;
    private static double raisedCrest;
    private static double[] otherCrests;
    private static final List<Mob> otherVineTargets = new ArrayList<>();
    private static boolean grabBlockedAttack;
    private static boolean grabbedExplosionRan;
    private static boolean sawBleedWithoutKnockback;
    private static volatile float burialYaw = -35;
    private static Vec3 burialPrevious;
    private static double burialDistance;
    private static float burialDamage;
    private static int baseEnergy;
    private static volatile boolean fogInterior, fogSkyChecked;
    private static boolean jumping;
    private static int legSamples;
    private static int shortLandingTicks;
    private static int jumpSettle, jumpStart;
    private static double jumpFloor;
    private static float previousLead;
    private static int walkingExitMask;
    private static boolean simpleDrawChecked, simpleExitChecked, tossChecked, upgradeTossChecked;
    private static volatile boolean footfallsChecked;
    private static int footfallWalk, footfallIdle;
    private static boolean footfallRight, footfallLeft, footfallSlab, footfallAir;
    private static final java.util.Set<String> FOOTFALL_GAITS = new java.util.HashSet<>();

    static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> client());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) -> {
            boolean sheathed = stage == 1 && offFrames >= 35 && !offShot;
            boolean held = stage == 16 && commonFrames >= 24 && commonFrames <= 30;
            boolean trail = stage == 63 && footfallWalk >= 22 && footfallWalk <= 40;
            if ((!sheathed && !held && !trail) || MC.player == null) return;
            try {
                var move = net.minecraft.client.Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
                move.setAccessible(true);
                Vec3 eye = MC.player.position().add(trail ? new Vec3(4.65, 2.10, -3.10)
                        : held ? new Vec3(-1.15, 1.44, 2.55) : new Vec3(0, 1.54, -3.6));
                Vec3 focus = MC.player.position().add(0, trail ? .45 : .98, trail ? -2.65 : 0);
                move.invoke(event.getCamera(), eye.x, eye.y, eye.z);
                Vec3 direction = focus.subtract(eye);
                event.setYaw((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
                event.setPitch((float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) server(player);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) -> {
            if (stage == 19 && event.getEntity() == target && event.getSource().is(EnxadaSkills.PERIODIC_DAMAGE))
                sawBleedWithoutKnockback = event.getSource().is(net.minecraft.tags.DamageTypeTags.NO_KNOCKBACK);
            if (stage == 22 && event.getEntity() == target && event.getSource().getEntity() instanceof ServerPlayer) {
                awakeningExpected = StyleService.awakeningDamage(target.position().distanceTo(awakeningAnchor));
                awakeningObserved = event.getNewDamage();
                awakeningHits++;
            }
            if ((stage == 29 || stage == 30) && event.getEntity() == target && event.getSource().is(EnxadaSkills.PERIODIC_DAMAGE))
                burialDamage += event.getNewDamage();
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ExplosionEvent.Detonate event) -> {
            if (stage == 40 && event.getExplosion().getDirectSourceEntity() == target) grabbedExplosionRan = true;
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (stage == 1 && offFrames >= 35 && !offShot) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post event) -> {
            if (capture == null) return;
            String filename = capture;
            capture = null;
            if (filename.equals("akker-fumaca-fora")) {
                require(!fightingarts.client.EnxadaEffects.fogObscuresSky(MC.gameRenderer.getMainCamera().getPosition(), 0),
                        "sky remains visible outside the fog at sunset");
            }
            if (filename.equals("akker-fumaca-por-dentro")) {
                require(fightingarts.client.EnxadaEffects.fogObscuresSky(MC.gameRenderer.getMainCamera().getPosition(), 0),
                        "the camera inside the fog masks the sky pass");
                require(!fightingarts.client.EnxadaClient.canAttack(), "the client suppresses normal attacks in the fog");
                fogSkyChecked = true;
            }
            if (filename.equals("enxada-embainhada")) {
                if (!MC.gameRenderer.getMainCamera().isDetached()) return;
                offShot = true;
            }
            event.getGuiGraphics().flush();
            Screenshot.grab(new File("."), filename + ".png", MC.getMainRenderTarget(),
                    message -> System.out.println(message.getString()));
        });
    }

    private static void client() {
        if (MC.player == null || MC.getSingleplayerServer() == null) return;
        Vec3 position = MC.player.position();
        Vec3 previousPosition = lastClientPosition;
        double horizontal = previousPosition == null ? 0 : position.subtract(previousPosition).horizontalDistance();
        lastClientPosition = position;
        if (stage >= 4 && stage <= 5 && MC.player.onGround() && horizontal > .04 && horizontal < 2)
            slideGroundSpeed = horizontal;
        if (stage == 6 && position.y > Y + 2.15 && !MC.player.onGround() && horizontal < 2) {
            slideFlightSpeed += horizontal;
            slideFlightTicks++;
        }
        MC.options.pauseOnLostFocus = false;
        if (MC.screen != null) MC.setScreen(null);
        require(++timeout < 2600, "timeout at stage " + stage);
        StyleState state = StyleClient.local();
        boolean walkingExit = (stage == 53 || stage == 54 || stage == 57)
                && state != null && state.phase().equals("SHEATHING");
        MC.options.keyUp.setDown(walkingExit);
        if (walkingExit && horizontal > .04 && horizontal < .5) checkWalkingExit(state);
        switch (stage) {
            case 1 -> {
                if (state == null || !state.phase().equals("OFF") || state.style() != StyleId.ENXADA) return;
                if (Math.abs(MC.player.getY() - Y) > 1 || Math.abs(MC.player.getX() - X) > 2) return;
                MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                MC.player.setXRot(16);
                if (++offFrames == 1) {
                    MC.options.renderDistance().set(7);
                    MC.options.simulationDistance().set(5);
                    MC.options.chatOpacity().set(0.0);
                }
                // The world still loads. The slide below runs on the client and needs steady frames.
                if (offFrames < 35 || MC.getFps() < 25 && offFrames < 400) return;
                if (!offShot) {
                    capture = "enxada-embainhada";
                    return;
                }
                MC.options.setCameraType(CameraType.FIRST_PERSON);
                MC.player.setXRot(0);
                press(GLFW.GLFW_KEY_F);
                stage = 2;
            }
            case 2 -> {
                if (state == null || !state.phase().equals(StyleService.SIMPLE_DRAWING) || simpleDrawChecked) return;
                long age = MC.level.getGameTime() - state.phaseStart();
                if (age >= 3 && age <= 8) {
                    require(handDrop(state, .21) > .99 && handDrop(state, .70) == 0,
                            "first-person simple entry lowers the arm for the draw and lifts it with the hoe");
                    capture = "akker-braco-entrada-simples";
                    simpleDrawChecked = true;
                }
            }
            case 3 -> {
                if (!active(state, StyleMode.SIMPLE)) return;
                MC.options.keyHotbarSlots[3].setDown(true);
                press(GLFW.GLFW_KEY_4);
                stage = 4;
            }
            case 5 -> {
                if (!MC.player.onGround() || !MC.player.horizontalCollision) return;
                MC.options.keyJump.setDown(true);
                stage = 6;
            }
            case 6 -> {
                if (position.y > Y + 2.15) {
                    MC.player.setYRot(21);
                    MC.options.keyDown.setDown(true);
                    boolean left = (MC.player.tickCount & 2) == 0;
                    MC.options.keyLeft.setDown(left);
                    MC.options.keyRight.setDown(!left);
                }
            }
            case 7 -> {
                MC.options.keyJump.setDown(false);
                MC.options.keyDown.setDown(false);
                MC.options.keyLeft.setDown(false);
                MC.options.keyRight.setDown(false);
                MC.options.keyHotbarSlots[3].setDown(false);
                stage = 8;
            }
            case 9 -> {
                press(GLFW.GLFW_KEY_X);
                stage = 10;
            }
            case 11 -> {
                if (!active(state, StyleMode.COMMON)) return;
                MC.options.setCameraType(CameraType.FIRST_PERSON);
                capture = "enxada-common-first-person";
                attack();
                attacked = true;
                stage = 12;
            }
            case 16 -> {
                if (!active(state, StyleMode.COMMON)) return;
                if (++commonFrames == 24) MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                if (commonFrames == 27) capture = "enxada-cabo-terceira-pessoa";
                if (commonFrames == 31) MC.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 47 -> MC.options.setCameraType(CameraType.FIRST_PERSON);
            case 48 -> MC.player.setXRot(-55);
            case 24 -> MC.player.setXRot(21);
            case 10 -> {
                if (state != null && state.phase().equals("UPGRADING")) {
                    long age = MC.level.getGameTime() - state.phaseStart();
                    if (!upgradeTossChecked && age >= 41 && age <= 44) {
                        checkToss();
                        require(StyleClient.isCinematic() && awakeningCameraDistance() > 5.5,
                                "the upgrade camera frames the airborne hoe");
                        upgradeTossChecked = true;
                        capture = "akker-upgrade-enxada-no-ar";
                    }
                    int impact = EnxadaAnimationTiming.ticks("enter_mode_common2");
                    if (!bloomCaptured && age >= impact + 12) {
                        require(StyleClient.isCinematic() && !MC.options.getCameraType().isFirstPerson(),
                                "common upgrade keeps the camera for the appearance of the flowers");
                        bloomCaptured = true;
                        capture = "enxada-bloom";
                    }
                }
            }
            case 26 -> {
                MC.options.keyHotbarSlots[5].setDown(true);
                press(GLFW.GLFW_KEY_6);
                stage = 27;
            }
            case 28 -> {
                MC.options.keyHotbarSlots[5].setDown(false);
                stage = 29;
            }
            case 30 -> {
                MC.player.setYRot(burialYaw);
                MC.player.setXRot(27);
            }
            case 31 -> MC.options.setCameraType(fogInterior ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
            case 34 -> {
                MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                if (++crowFrames == 26) capture = "enxada-scarecrows";
            }
            case 45 -> {
                if (state == null || !state.phase().equals("DRAWING") || tossChecked) return;
                long age = MC.level.getGameTime() - state.phaseStart();
                if (age >= 49 && age <= 52) {
                    checkToss();
                    require(awakeningCameraDistance() > 5.5, "common camera has room for the hoe above the player");
                    capture = "akker-enxada-no-ar";
                    tossChecked = true;
                }
            }
            case 54 -> {
                if (!walkingExit || simpleExitChecked) return;
                long age = MC.level.getGameTime() - state.phaseStart();
                if (age >= 11 && age < 16) {
                    require(handDrop(state, .1) == 0 && handDrop(state, .58) > .99 && handDrop(state, .78) > .99,
                            "first-person simple exit lowers the arm and keeps it down through the handoff");
                    capture = "akker-braco-saida-simples";
                    simpleExitChecked = true;
                }
            }
            case 22 -> {
                if (state == null || !state.phase().equals(StyleService.AWAKENING)) return;
                long age = MC.level.getGameTime() - state.phaseStart();
                if (age >= 52 && age < 61 && !groundingFrame) {
                    var color = AwakeningAtmosphere.skyAt(new Vec3(.5, .65, .8), MC.player.position(), 0);
                    require(color.x < .2 && color.z > color.x, "sky darkens before the brown begins");
                    groundingFrame = true;
                    capture = "enxada-despertar-inicio";
                }
                if (age >= 101 && !skullFrame) {
                    var color = AwakeningAtmosphere.skyAt(new Vec3(.5, .65, .8), MC.player.position(), 0);
                    require(color.x < .068 && color.x > color.y && color.y > color.z, "the levitation sky is almost black-brown");
                    require(AwakeningAtmosphere.lightDarkness(0) > .9
                            && AwakeningAtmosphere.lightDarknessAt(MC.player.position().add(0, 0, 64), 0) == 0,
                            "awakening lighting is dark inside the area and normal beyond it");
                    skullFrame = true;
                    capture = "enxada-despertar-caveira";
                }
                if (age >= 111 && !beamFrame) {
                    beamFrame = true;
                    capture = "enxada-despertar-raio";
                }
                if (age >= 119 && age <= 127 && !waitingZoomChecked) {
                    double distance = awakeningCameraDistance();
                    if (distance > 0) {
                        require(Math.abs(distance - 15.95) < .85, "camera stays wide before the last half-second");
                        waitingZoomChecked = true;
                        capture = "enxada-raio-aberto";
                    }
                }
                if (age >= 133 && age <= 136 && !midZoomChecked) {
                    double distance = awakeningCameraDistance();
                    if (distance > 0) {
                        require(distance > 8 && distance < 15, "camera closes in between 6.5 and 7 seconds");
                        midZoomChecked = true;
                        capture = "enxada-raio-zoom";
                    }
                }
                if (age >= 137 && age < 140 && !lateBeamFrame) {
                    lateBeamFrame = true;
                    capture = "enxada-raio-fim";
                }
                if (age >= 140 && age <= 145 && !endZoomChecked) {
                    double distance = awakeningCameraDistance();
                    if (distance > 0) {
                        require(Math.abs(distance - 5.10) < .22, "zoom reaches the original close-up at seven seconds");
                        endZoomChecked = true;
                    }
                }
                if (age >= 150 && age <= 159 && !heldZoomChecked) {
                    double distance = awakeningCameraDistance();
                    if (distance > 0) {
                        require(Math.abs(distance - 5.10) < .22, "camera holds the close-up during the descent");
                        heldZoomChecked = true;
                    }
                }
            }
            case 63 -> checkFootfalls(state, previousPosition);
            case 37 -> {
                if (state == null || !state.phase().equals("OFF")) return;
                require(!StyleClient.attackMode(), "client leaves combat after removing the hoe");
                require(walkingExitMask == 7, "all three exit animations keep their walking legs");
                require(simpleDrawChecked && simpleExitChecked && tossChecked && upgradeTossChecked,
                        "captured the two first-person handoffs and both common tosses");
                System.out.println("FA-REVIEW PASS Enxada equipment, inputs, resources, combo, skills, collisions and cancellation");
                stage = 38;
                MC.stop();
            }
            case 51 -> {
                MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (++jumpSettle <= 7) return;
                if (!jumping && MC.player.onGround()) {
                    jumping = true;
                    jumpStart = MC.player.tickCount;
                    jumpFloor = MC.player.getY();
                    MC.player.jumpFromGround();
                } else if (jumping && MC.player.tickCount - jumpStart >= 8) {
                    require(!MC.player.onGround() && MC.player.getY() > jumpFloor + .5, "fixture samples the jump in the air");
                    float lead = legLead();
                    capture = "akker-salto-" + (legSamples + 1);
                    require(Math.abs(lead) > .16f, "jump shows a clear leading leg");
                    if (++legSamples == 2) {
                        require(previousLead * lead < 0, "successive jumps alternate the leading leg");
                        stage = 52;
                    }
                    previousLead = lead;
                    jumping = false;
                }
            }
            case 52 -> {
                if (MC.player.onGround()) {
                    require(landingSource(state, false).indexOf("fall_ground") < 0,
                            "a regular jump does not trigger the landing clip");
                    if (++shortLandingTicks >= 4) stage = 60;
                }
            }
            case 61 -> {
                if (!MC.player.onGround() || !landingSource(state, false).contains("fall_ground")) return;
                require(!landingSource(state, true).contains("fall_ground"),
                        "first person omits the landing animation even after a tall drop");
                stage = 62;
            }
        }
    }

    private static void press(int key) {
        KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(key));
    }

    private static void checkFootfalls(StyleState state, Vec3 previousPosition) {
        if (!active(state, StyleMode.AWAKENED) || footfallsChecked) return;
        try {
            long now = MC.level.getGameTime();
            var field = Class.forName("fightingarts.client.EnxadaFootfalls").getDeclaredField("SPROUTS");
            field.setAccessible(true);
            var sprouts = (List<?>)field.get(null);
            if (footfallWalk < 158) {
                footfallWalk++;
                if (footfallWalk == 1) checkFootfallSeam();
                MC.player.setYRot(0);
                MC.player.setXRot(26);
                MC.options.keyUp.setDown(footfallWalk <= 60 || footfallWalk > 126);
                MC.options.keySprint.setDown(footfallWalk > 40 && footfallWalk <= 60);
                MC.options.keyRight.setDown(footfallWalk > 60 && footfallWalk <= 82);
                MC.options.keyLeft.setDown(footfallWalk > 82 && footfallWalk <= 104);
                MC.options.keyDown.setDown(footfallWalk > 104 && footfallWalk <= 126);
                MC.options.keyShift.setDown(footfallWalk > 126);
                MC.options.setCameraType(footfallWalk <= 20 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
                if (footfallWalk == 20) {
                    require(!sprouts.isEmpty(), "walking generates sprouts in first person");
                }
                if (footfallWalk == 34) capture = "akker-passadas";
            } else {
                MC.options.keyShift.setDown(false);
                if (++footfallIdle == 6) MC.player.jumpFromGround();
                if (!MC.player.onGround()) footfallAir = true;
            }
            for (var sprout : sprouts) {
                var started = sprout.getClass().getDeclaredMethod("started");
                started.setAccessible(true);
                double age = now - (double)started.invoke(sprout);
                require(age < 100, "sprouts expire at exactly 100 ticks");
                if (age > 1) continue;
                require(MC.player.onGround(), "no footfall during the jump");
                var position = sprout.getClass().getDeclaredMethod("point");
                position.setAccessible(true);
                Vec3 point = (Vec3)position.invoke(sprout);
                double offset = point.subtract(MC.player.position()).horizontalDistance();
                if (previousPosition != null) offset = Math.min(offset, point.subtract(previousPosition).horizontalDistance());
                require(offset < 1.15, "root remains within one stride of the animated feet: " + offset);
                footfallRight |= footfallWalk < 40 && point.x > X + .045;
                footfallLeft |= footfallWalk < 40 && point.x < X - .045;
                footfallSlab |= Math.abs(point.y - Y - .5) < .005;
                if (age < 1) recordFootfallGait(state);
            }
            if (footfallIdle >= 125) {
                require(footfallRight && footfallLeft && footfallSlab && footfallAir,
                        "trail covers both feet, follows slab height and has an airborne interval"
                                + " [" + footfallRight + ", " + footfallLeft + ", " + footfallSlab + ", "
                                + footfallAir + "]");
                require(FOOTFALL_GAITS.containsAll(java.util.Set.of(
                        "walk", "run", "walk_left", "walk_right", "walk_back", "walk_crouch")),
                        "all six locomotion clips plant roots: " + FOOTFALL_GAITS);
                require(sprouts.isEmpty(), "standing after landing lets the entire trail expire");
                footfallsChecked = true;
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void checkFootfallSeam() throws ReflectiveOperationException {
        var effect = Class.forName("fightingarts.client.EnxadaFootfalls");
        var crossed = effect.getDeclaredMethod("crossed", double.class, double.class, double.class);
        crossed.setAccessible(true);
        require(Math.abs((double)crossed.invoke(null, .98, .04, 0d) - .5) < 1e-6
                        && (double)crossed.invoke(null, 0d, .04, 0d) < 0,
                "the end and beginning of a cycle plant a single root");
        var foot = effect.getDeclaredMethod("contactFoot", String.class, int.class);
        foot.setAccessible(true);
        for (String gait : java.util.List.of("walk", "run", "walk_right", "walk_left", "walk_back", "walk_crouch")) {
            int leading = gait.equals("walk_right") ? 0 : 1;
            require((int)foot.invoke(null, gait, 0) == leading && (int)foot.invoke(null, gait, 1) == 1 - leading,
                    "the leading foot at each marker plants independently in " + gait);
        }
    }

    private static void recordFootfallGait(StyleState state) throws ReflectiveOperationException {
        var sample = Class.forName("fightingarts.client.EnxadaAnimation").getDeclaredMethod(
                "footfallPose", net.minecraft.client.player.AbstractClientPlayer.class, StyleState.class);
        sample.setAccessible(true);
        var motion = sample.invoke(null, MC.player, state);
        var gait = motion.getClass().getDeclaredMethod("gait");
        gait.setAccessible(true);
        var name = (String)gait.invoke(motion);
        if (name == null || !FOOTFALL_GAITS.add(name)) return;
        var marker = motion.getClass().getDeclaredMethod("markerTime");
        marker.setAccessible(true);
        double expected = switch (name) {
            case "run" -> .29167;
            case "walk_crouch" -> .5;
            default -> .41667;
        };
        require(Math.abs((double)marker.invoke(motion) - expected) < 1e-6,
                "footfall uses the authored midpoint for " + name);
    }

    private static String landingSource(StyleState state, boolean firstPerson) {
        try {
            var animation = Class.forName("fightingarts.client.EnxadaAnimation");
            var frame = animation.getDeclaredMethod("frame", net.minecraft.client.player.AbstractClientPlayer.class,
                    StyleState.class, float.class, boolean.class);
            frame.setAccessible(true);
            frame.invoke(null, MC.player, state, 0, firstPerson);
            var playbackField = animation.getDeclaredField(firstPerson ? "HAND_PLAYBACK" : "BODY_PLAYBACK");
            playbackField.setAccessible(true);
            var playback = ((java.util.Map<?, ?>)playbackField.get(null)).get(MC.player);
            var source = playback.getClass().getDeclaredMethod("source");
            source.setAccessible(true);
            return (String)source.invoke(playback);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static float legLead() {
        var renderer = (net.minecraft.client.renderer.entity.player.PlayerRenderer)
                MC.getEntityRenderDispatcher().getRenderer(MC.player);
        var model = renderer.getModel();
        fightingarts.client.AnimationRenderer.apply(model, MC.player, 0);
        return model.rightLeg.xRot - model.leftLeg.xRot;
    }

    private static double handDrop(StyleState state, double seconds) {
        try {
            var renderer = Class.forName("fightingarts.client.EnxadaAnimation");
            var sample = renderer.getDeclaredMethod("simpleHandDrop", StyleState.class, double.class);
            sample.setAccessible(true);
            return (double)sample.invoke(null, state, seconds);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void checkToss() {
        try {
            var renderer = Class.forName("fightingarts.client.EnxadaAnimation");
            var offset = renderer.getDeclaredMethod("commonTossOffset", double.class, boolean.class);
            offset.setAccessible(true);
            require(((Vec3)offset.invoke(null, 2.12, false)).equals(Vec3.ZERO)
                            && ((Vec3)offset.invoke(null, 2.13, false)).length() > .3
                            && ((Vec3)offset.invoke(null, 2.50, false)).y > 2
                            && ((Vec3)offset.invoke(null, 2.834, false)).equals(Vec3.ZERO),
                    "the common draw releases, lifts and catches the hoe on the authored clock");
            require(((Vec3)offset.invoke(null, 1.70, true)).equals(Vec3.ZERO)
                            && ((Vec3)offset.invoke(null, 2.08, true)).y > 2
                            && ((Vec3)offset.invoke(null, 2.42, true)).equals(Vec3.ZERO),
                    "the simple-to-common upgrade releases and catches the hoe on its own clip");
            var clip = Class.forName("fightingarts.client.AnimationRenderer$Clip");
            var fallback = renderer.getDeclaredMethod("commonTossOffset", double.class, clip, boolean.class);
            fallback.setAccessible(true);
            require(((Vec3)fallback.invoke(null, 2.50, null, false)).y > 2,
                    "the toss still lifts the hoe if the item track is missing");
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void checkWalkingExit(StyleState state) {
        int bit = switch (state.mode()) {
            case SIMPLE -> 1;
            case COMMON -> 2;
            case AWAKENED -> 4;
            default -> 0;
        };
        if ((walkingExitMask & bit) == 0 && Math.abs(legLead()) > .2f) {
            walkingExitMask |= bit;
            capture = "akker-saida-" + state.mode().name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static double awakeningCameraDistance() {
        double[] view = StyleClient.camera(0);
        return view == null ? 0 : new Vec3(view[0], view[1], view[2]).subtract(MC.player.getPosition(0)).horizontalDistance();
    }

    private static void attack() {
        try {
            var method = Minecraft.class.getDeclaredMethod("startAttack");
            method.setAccessible(true);
            method.invoke(MC);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void server(ServerPlayer p) {
        long now = p.level().getGameTime();
        StyleState state = StyleService.current(p);
        switch (stage) {
            case 0 -> {
                prepare(p);
                mob(p, 3, 0).hurt(p.damageSources().playerAttack(p), 250);
                require(p.getPersistentData().getInt(SOULS) == 0, "kills outside combat give no souls");
                stage = 1;
            }
            case 2 -> {
                if (state != null && state.phase().equals(StyleService.SIMPLE_DRAWING)) entryAt = state.phaseStart();
                if (!active(state, StyleMode.SIMPLE) || !p.onGround()) return;
                require(state.phaseStart() - entryAt == EnxadaAnimationTiming.ticks("enter_mode_simple"),
                        "simple mode waits for the Blockbench clip");
                require(state.style() == StyleId.ENXADA && state.swords().size() == 1, "F equips the single-hoe kit");
                require(EnxadaSkills.weaponDamage(p) == 6, "vanilla base + 5");
                reset(p);
                startZ = p.getZ();
                at = now;
                stage = 3;
            }
            case 4 -> {
                // A slow frame moves the slide by more than the three blocks per tick that the furrow accepts. It goes on after.
                boolean tilled = false;
                for (double z = startZ + 1; z < p.getZ(); z++)
                    tilled |= p.level().getBlockState(BlockPos.containing(X, Y - 1, z)).is(Blocks.FARMLAND);
                if (p.getZ() - startZ < 2 || !tilled && now - at < 55) {
                    require(now - at < 55, "4 moves the local player from the real keyboard input");
                    return;
                }
                require(p.getInventory().countItem(Items.STICK) == 3, "simple slide has no stick cost");
                require(!SantoryuSkills.hasSimpleCharge(p, now) || p.getPersistentData()
                        .getLongArray("fightingarts_guard_charges")[0] > now, "simple slide spends a shared dot");
                require(p.getAttributeValue(Attributes.STEP_HEIGHT) >= 1.04, "slide steps up full blocks");
                require(tilled, "slide tills the dirt under its path");
                crest = Y;
                // Far enough for a client that runs some ticks ahead. A wall inside its way would throw it back.
                slideWallZ = (int)Math.ceil(p.getZ() + 3.35);
                for (int x = (int)X - 2; x <= (int)X + 2; x++) {
                    p.level().setBlockAndUpdate(new BlockPos(x, (int)Y, slideWallZ), Blocks.STONE.defaultBlockState());
                    p.level().setBlockAndUpdate(new BlockPos(x, (int)Y + 1, slideWallZ), Blocks.STONE.defaultBlockState());
                }
                at = now;
                stage = 5;
            }
            case 6 -> {
                crest = Math.max(crest, p.getY());
                if (now - at < 36 && (crest < Y + 4.35 || p.getZ() <= slideWallZ + 1.1 || slideFlightTicks < 4)) return;
                require(crest >= Y + 4.35, "slide jump reaches an apex near five blocks, max y " + crest);
                require(p.getZ() > slideWallZ + 1.1 && p.getX() < X - .32,
                        "slide jump clears the wall and follows the new camera heading with S, A and D held");
                double flightSpeed = slideFlightSpeed / Math.max(1, slideFlightTicks);
                require(slideFlightTicks >= 4 && flightSpeed >= slideGroundSpeed * .70 && flightSpeed <= slideGroundSpeed * 1.42,
                        "slide keeps takeoff speed in the air (ground " + slideGroundSpeed + ", air " + flightSpeed + ")");
                for (int x = (int)X - 2; x <= (int)X + 2; x++) {
                    p.level().setBlockAndUpdate(new BlockPos(x, (int)Y, slideWallZ), Blocks.AIR.defaultBlockState());
                    p.level().setBlockAndUpdate(new BlockPos(x, (int)Y + 1, slideWallZ), Blocks.AIR.defaultBlockState());
                }
                stage = 7;
            }
            case 8 -> {
                if (EnxadaSkills.busy(p) || !p.onGround()) return;
                require(ready(p, 4) > now && ready(p, 4) <= now + 100, "slide starts five-second cooldown after release");
                place(p, 0);
                StyleService.toggle(p, StyleMode.SIMPLE);
                stage = 54;
            }
            case 54 -> {
                if (state != null) return;
                place(p, 0);
                StyleService.toggle(p, StyleMode.SIMPLE);
                stage = 55;
            }
            case 55 -> {
                if (active(state, StyleMode.SIMPLE)) stage = 9;
            }
            case 10 -> {
                if (state != null && state.phase().equals("UPGRADING")) entryAt = state.phaseStart();
                if (!active(state, StyleMode.COMMON)) return;
                require(state.phaseStart() - entryAt == EnxadaAnimationTiming.cinematicTicks("enter_mode_common2"),
                        "upgrade waits for the Blockbench clip and camera hold");
                var ordinaryKill = mob(p, 3, 0);
                ordinaryKill.hurt(p.damageSources().playerAttack(p), 250);
                require(p.getPersistentData().getInt(SOULS) == 1, "common kills grant a soul before awakening");
                setEnergy(p, 50);
                p.setSwimming(true);
                p.setPose(net.minecraft.world.entity.Pose.SWIMMING);
                require(!p.isSwimming() && p.getPose() != net.minecraft.world.entity.Pose.SWIMMING,
                        "combat excludes both the swimming flag and the swimming pose");
                p.setPose(net.minecraft.world.entity.Pose.STANDING);
                at = now;
                stage = 16;
            }
            case 16 -> {
                if (now - at == 18) capture = "enxada-hud-comum";
                if (now - at < 40) return;
                require(SantoryuSkills.energy(p) == 54, "normal passive rate is two per second");
                p.level().setBlockAndUpdate(BlockPos.containing(p.getX() + 2, Math.ceil(p.getY()), p.getZ()),
                        Blocks.POPPY.defaultBlockState());
                at = now;
                stage = 17;
            }
            case 17 -> {
                if (now - at == 20) baseEnergy = SantoryuSkills.energy(p);
                if (now - at < 100) return;
                int regenerated = SantoryuSkills.energy(p) - baseEnergy;
                require(regenerated >= 11 && regenerated <= 13,
                        "flower recovery is one and a half times faster (gained " + regenerated + ", was " + baseEnergy
                                + ", position " + p.position() + ")");
                Vec3 feet = p.position();
                target = mob(p, 0, 2);
                target.setPos(feet.x, feet.y, feet.z + 1.7);
                side = mob(p, .6, 2.45);
                side.setPos(feet.x + .8, feet.y, feet.z + 2.2);
                stage = 11;
            }
            case 12 -> {
                if (!attacked || state.combo() != 1 || now - state.comboStart() < 4) return;
                requireHealth(target, 194, "first normal hit");
                requireHealth(side, 194, "the sideways cut also reaches who stands beside the target");
                side.discard();
                comboAt = state.comboStart();
                StyleService.attack(p, false);
                require(StyleService.current(p).comboStart() == comboAt, "normal hit is locked for ten ticks");
                stage = 13;
            }
            case 13 -> {
                long queueAt = comboAt + StyleService.COMBO12_LOCK_TICKS - CombatBuffer.WINDOW;
                if (now < queueAt) return;
                require(now == queueAt, "observe the first server tick of the basic buffer");
                // The first attack used the mouse path. Queue the follow-up on
                // the server clock so render stalls cannot move this boundary.
                StyleService.attack(p, false);
                require(StyleService.current(p).comboStart() == comboAt, "queued strike waits for recovery");
                stage = 15;
            }
            case 15 -> {
                require(now - comboAt <= EnxadaSkills.COMBO_WINDOW + 4, "queued second strike never entered the combo window");
                if (state.combo() != 2 || now - state.comboStart() < 4) return;
                requireHealth(target, 188, "second normal hit");
                require(state.comboStart() - comboAt == StyleService.COMBO12_LOCK_TICKS, "second hit starts on the first recovered tick");
                target.discard();
                target = mob(p, 0, 1);
                reset(p);
                at = now;
                stage = 18;
            }
            case 18 -> {
                if (now - at < 8 || !p.onGround()) return;
                Vec3 point = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(.95));
                target.setPos(point.x, point.y, point.z);
                EnxadaSkills.use(p, 1);
                require(EnxadaSkills.busy(p), "common charge starts from the ground");
                at = now;
                stage = 19;
            }
            case 19 -> {
                if (now - at < 205) return;
                requireHealth(target, 165f, "charge plus ten bleeding ticks");
                require(sawBleedWithoutKnockback, "bleed damage uses the no-knockback tag");
                require(ready(p, 1) > now && ready(p, 1) <= at + 303, "15-second charge cooldown");
                target.discard();
                place(p, 0);
                at = now;
                stage = 46;
            }
            case 46 -> {
                if (now - at < 8 || !p.onGround() || p.position().distanceToSqr(new Vec3(X, Y, Z)) > .08) return;
                target = mob(p, 0, 2);
                side = mob(p, 2, 1);
                blocked = mob(p, -1.18, 2.95);
                for (int y = 100; y < 103; y++)
                    p.level().setBlockAndUpdate(BlockPos.containing(X - .8, y, Z + 2), Blocks.STONE.defaultBlockState());
                require(!p.hasLineOfSight(blocked), "wall actually blocks the test ray");
                reset(p);
                EnxadaSkills.use(p, 2);
                require(SantoryuSkills.energy(p) == 170 && ready(p, 2) == now + 200, "slash cost and cooldown");
                EnxadaSkills.use(p, 2);
                require(SantoryuSkills.energy(p) == 170, "duplicate request does not spend");
                at = now;
                stage = 20;
            }
            case 20 -> {
                if (now - at < 15 || !p.onGround()) return;
                requireHealth(target, 185f, "common slash damage");
                requireHealth(side, 200, "outside 65-degree sector");
                requireHealth(blocked, 200, "behind wall");
                target.discard();
                side.discard();
                blocked.discard();
                for (int y = 100; y < 103; y++)
                    p.level().setBlockAndUpdate(BlockPos.containing(X - .8, y, Z + 2), Blocks.AIR.defaultBlockState());
                Vec3 point = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(1.5));
                target = mob(p, 0, 2);
                target.setPos(point.x, point.y, point.z);
                reset(p);
                EnxadaSkills.use(p, 3);
                require(SantoryuSkills.energy(p) == 150, "chop spends fifty");
                at = now;
                stage = 21;
            }
            case 21 -> {
                if (now - at == 12) {
                    requireHealth(target, 188f, "chop lands once");
                    require(SantoryuSkills.stunned(target) && target.hasEffect(MobEffects.CONFUSION), "chop stuns and nauseates");
                }
                if (now - at < 70) return;
                require(!SantoryuSkills.stunned(target) && !target.hasEffect(MobEffects.CONFUSION), "chop releases after three seconds");
                target.discard();
                target = mob(p, 0, 10);
                crest = Y;
                at = now;
                awakeningAnchor = p.position();
                awakeningObserved = 0;
                command(p, "awakening");
                StyleService.toggle(p, StyleMode.AWAKENED);
                stage = 22;
            }
            case 22 -> {
                crest = Math.max(crest, p.getY());
                if (!active(state, StyleMode.AWAKENED)) {
                    if (now - at == EnxadaAwakening.IMPACT_TICK - 1) requireHealth(target, 200, "awakening damage waits for the beam");
                    if (now - at == (int)(EnxadaAwakening.DESCENT_START * 20) - 1)
                        require(p.getY() - awakeningAnchor.y >= 7.85, "awakening stays aloft until seven seconds");
                    if (now - at == (int)Math.ceil(EnxadaAwakening.LANDING * 20) + 1)
                        require(Math.abs(p.getY() - awakeningAnchor.y) < .12, "awakening lands at the choreography mark");
                    return;
                }
                require(crest >= Y + 7.87, "awakening levitates to eight blocks");
                require(waitingZoomChecked && midZoomChecked && endZoomChecked && heldZoomChecked,
                        "the client verified the wide beam, late zoom and hold");
                require(state.phaseStart() - at == EnxadaAwakening.CONTROL_TICKS, "control returns after the authored cooldown");
                require(awakeningHits == 1 && awakeningObserved > 0 && Math.abs(awakeningObserved - awakeningExpected) < .05,
                        "same radial damage as Santoryu (expected " + awakeningExpected + ", was " + awakeningObserved + ")");
                require(p.getPersistentData().getInt(SOULS) == 1, "awakening keeps the earned soul balance");
                target.discard();
                place(p, 0);
                footfallSlabs(p, Blocks.STONE_SLAB);
                stage = 63;
            }
            case 63 -> {
                if (!footfallsChecked) return;
                footfallSlabs(p, Blocks.AIR);
                place(p, 0);
                target = mob(p, 0, 2);
                far = mob(p, .7, 10);
                blocked = mob(p, 0, 15);
                waveWall(p, Blocks.STONE);
                reset(p);
                EnxadaSkills.use(p, 2);
                capture = "enxada-awakened";
                at = now;
                stage = 23;
            }
            case 23 -> {
                if (now - at < 22) return;
                requireHealth(target, 179f, "awakened slash deduplicates initial hit and wave");
                requireHealth(far, 179f, "awakened wave reaches distant target");
                requireHealth(blocked, 200, "awakened wave stops at wall");
                target.discard();
                far.discard();
                blocked.discard();
                waveWall(p, Blocks.AIR);
                target = mob(p, 0, 5);
                BlockPos raised = BlockPos.containing(X + 2, Y, Z + 5);
                p.level().setBlockAndUpdate(raised, Blocks.STONE.defaultBlockState());
                side = mob(p, 2, 5);
                side.setPos(side.getX(), Y + 1, side.getZ());
                raisedCrest = Y + 1;
                for (int i = 0; i < 9; i++) otherVineTargets.add(mob(p, -4 + i, 7));
                otherCrests = new double[otherVineTargets.size()];
                originalSoil = p.level().getBlockState(BlockPos.containing(X, Y - 1, Z + 5));
                blockLifted = false;
                reset(p);
                EnxadaSkills.use(p, 5);
                require(SantoryuSkills.energy(p) == 125, "vine path spends seventy-five");
                crest = Y;
                at = now;
                stage = 24;
            }
            case 24 -> {
                if (now - at == 15) capture = "enxada-raizes-skill5";
                crest = Math.max(crest, target.getY());
                raisedCrest = Math.max(raisedCrest, side.getY());
                for (int i = 0; i < otherCrests.length; i++)
                    otherCrests[i] = Math.max(otherCrests[i], otherVineTargets.get(i).getY());
                var soil = p.level().getBlockState(BlockPos.containing(X, Y - 1, Z + 5));
                blockLifted |= soil.isAir();
                if (now - at < 75) return;
                require(crest > Y + 9.6, "vine path lifts the target ten blocks, max y " + crest);
                require(raisedCrest > Y + 10.6, "vine climbs to an elevated target, max y " + raisedCrest);
                for (double otherCrest : otherCrests) require(otherCrest > Y + 9.6, "vines reach all eleven targets");
                require(blockLifted && soil.equals(originalSoil), "vine removes the original block and restores its exact state");
                target.discard();
                side.discard();
                otherVineTargets.forEach(Mob::discard);
                target = mob(p, 0, 4);
                burialPrevious = target.position();
                burialDistance = 0;
                burialDamage = 0;
                place(p, 6);
                reset(p);
                at = now;
                stage = 25;
            }
            case 25 -> {
                if (now - at > 10) stage = 26;
            }
            case 27 -> {
                if (!EnxadaSkills.busy(p)) return;
                at = now;
                stage = 28;
            }
            case 29 -> {
                if (!EnxadaSkills.restrained(target)) return;
                trackBurial();
                require(target.getY() < Y - 1.5, "release buries the selected target");
                require(SantoryuSkills.energy(p) >= 150 && SantoryuSkills.energy(p) <= 153, "burial spends fifty before the preparation");
                p.setYRot(-35);
                at = now;
                stage = 30;
            }
            case 30 -> {
                if (EnxadaSkills.restrained(target)) trackBurial();
                if (now - at < 103) {
                    burialYaw = now - at < 75 ? -35 : 35;
                    if (now - at == 75) p.connection.teleport(p.getX(), p.getY(), p.getZ(), burialYaw, 27);
                    p.setYRot(burialYaw);
                    p.setXRot(27);
                    if (now - at == 98) require(target.getX() < X - .6,
                            "buried victim still follows a late turn of the aim, x " + target.getX() + ", yaw " + p.getYRot());
                    return;
                }
                require(!EnxadaSkills.restrained(target) && target.getY() >= Y, "burial returns target to safe surface");
                require(burialDistance >= 2 && Math.abs(burialDamage - Math.floor(burialDistance) * .2) <= .21,
                        "0.2 damage per block buried (distance " + burialDistance + ", damage " + burialDamage + ")");
                target.discard();
                place(p, 0);
                target = mob(p, 0, 4);
                reset(p);
                EnxadaSkills.use(p, 7);
                require(SantoryuSkills.energy(p) == 200, "fog aim alone does not spend energy");
                comboAt = StyleService.current(p).comboStart();
                StyleService.attack(p, false);
                require(StyleService.current(p).comboStart() == comboAt, "fog aim suppresses normal attacks");
                EnxadaSkills.use(p, -7);
                require(SantoryuSkills.energy(p) == 75 && EnxadaSkills.busy(p), "fog moves caster and spends 125");
                require(p.distanceTo(target) >= 17.3 && p.distanceTo(target) <= 20.2, "fog begins at the perimeter");
                require(p.getAttributeValue(Attributes.STEP_HEIGHT) >= 1.04, "fog sprint steps up full blocks");
                p.serverLevel().setDayTime(12600);
                at = now;
                stage = 31;
            }
            case 31 -> {
                if (now - at == 34) capture = "enxada-fog";
                if (now - at == 37) {
                    p.setNoGravity(true);
                    p.connection.teleport(X, Y + 18, Z - 47, 0, 18);
                    p.setDeltaMovement(Vec3.ZERO);
                }
                if (now - at == 48) capture = "akker-fumaca-fora";
                if (now - at == 53) {
                    fogInterior = true;
                    p.connection.teleport(X + 5, Y + .1, Z + 4, 90, -4);
                    StyleService.attack(p, false);
                    require(StyleService.current(p).comboStart() == comboAt, "fog run suppresses normal attacks");
                }
                if (now - at == 62) capture = "akker-fumaca-por-dentro";
                if (now - at < 68) return;
                require(fogSkyChecked, "rendered the inside of the fog at sunset");
                fogInterior = false;
                p.setNoGravity(false);
                baseEnergy = SantoryuSkills.energy(p);
                // Enter contact in the fog without relying on keyboard latency during the fixture.
                p.connection.teleport(target.getX(), target.getY(), target.getZ() - 1, 0, 0);
                at = now;
                stage = 32;
            }
            case 32 -> {
                if (now - at < 10) return;
                requireHealth(target, 183.2f, "fog contact applies 2.8 times weapon damage");
                require(p.distanceTo(target) > 17.3, "fog hit repositions the caster to the perimeter");
                require(SantoryuSkills.energy(p) <= baseEnergy + 3, "fog hit gives no hit energy");
                target.discard();
                require(EnxadaSkills.busy(p), "fog remains active until the target is lost");
                stage = 33;
            }
            case 33 -> {
                if (EnxadaSkills.busy(p)) return;
                target = mob(p, 0, 2);
                for (int i = 0; i < 5; i++) mob(p, 2, 0).hurt(p.damageSources().playerAttack(p), 250);
                require(p.getPersistentData().getInt(SOULS) == 6, "awakened kills add souls to the saved common balance");
                reset(p);
                for (int i = 0; i < 5; i++) EnxadaSkills.use(p, 8);
                require(SantoryuSkills.energy(p) == 125, "five individual summons cost fifteen each");
                require(p.getPersistentData().getInt("fightingarts_enxada_souls") == 1, "first five scarecrows each cost one soul");
                EnxadaSkills.use(p, 8);
                require(SantoryuSkills.energy(p) == 120, "upgrading an existing scarecrow costs five energy");
                require(p.getPersistentData().getInt("fightingarts_enxada_souls") == 0, "the extra resistance costs one soul");
                long[] cooldowns = p.getPersistentData().getLongArray("fightingarts_enxada_crow_ready");
                for (long ready : cooldowns) require(ready == now + 300, "scarecrows have individual cooldowns");
                at = now;
                stage = 34;
            }
            case 34 -> {
                if (now - at < 34) return;
                float hp = p.getHealth();
                for (int i = 0; i < 6; i++)
                    require(!p.hurt(p.damageSources().mobAttack(target), 1) && p.getHealth() == hp, "scarecrow resistance " + i);
                require(p.hurt(p.damageSources().mobAttack(target), 1), "seventh hit reaches the owner");
                target.discard();
                place(p, 0);
                target = mob(p, EntityType.CREEPER, 0, 1);
                reset(p);
                at = now;
                stage = 39;
            }
            case 39 -> {
                if (now - at < 10 || !p.onGround()) return;
                Vec3 point = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(.95));
                target.setPos(point.x, point.y, point.z);
                EnxadaSkills.use(p, 1);
                require(EnxadaSkills.busy(p), "awakened charge starts from the ground");
                at = now;
                crest = Y;
                stage = 40;
            }
            case 40 -> {
                crest = Math.max(crest, target.getY());
                if (!grabBlockedAttack && EnxadaSkills.restrained(target)) {
                    float before = p.getHealth();
                    require(!p.hurt(p.damageSources().mobAttack(target), 1), "grabbed mob cannot attack");
                    p.level().explode(target, target.getX(), target.getY(), target.getZ(), 2, Level.ExplosionInteraction.NONE);
                    require(p.getHealth() == before && !grabbedExplosionRan, "grabbed creeper cannot explode");
                    grabBlockedAttack = true;
                }
                if (now - at < 83) return;
                require(grabBlockedAttack, "grabbed creeper was tested during restraint");
                require(crest > Y + 7.7, "awakened grab launches eight blocks up, max y " + crest);
                require(target.getZ() > Z + 5.7, "awakened grab launches around six blocks forward");
                baseEnergy = (int) target.getHealth();
                at = now;
                stage = 41;
            }
            case 41 -> {
                if (now - at < 210) return;
                require(baseEnergy - target.getHealth() >= 24 && baseEnergy - target.getHealth() <= 31,
                        "grab renews bleeding at three damage per second after landing");
                target.discard();
                target = mob(p, 0, 2);
                reset(p);
                require(p.onGround(), "caster is grounded for awakened chop");
                EnxadaSkills.use(p, 3);
                at = now;
                stage = 42;
            }
            case 42 -> {
                // Keep the dummy in range so this checks the chained impacts, not knockback or terrain drift.
                target.setPos(X, Y, Z + 2);
                target.setDeltaMovement(Vec3.ZERO);
                if (now - at < 28) return;
                requireHealth(target, 152, "awakened chop hits four times");
                require(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "thorns slow the struck target");
                stage = 43;
            }
            case 43 -> {
                if (now - at < 328) return;
                requireHealth(target, 137, "five progressive hits from thorns");
                require(!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "thorn slowdown expires");
                target.discard();
                reset(p);
                saveAndRestore(p);
                EnxadaSkills.use(p, 4);
                require(EnxadaSkills.busy(p) && SantoryuSkills.energy(p) == 199, "awakened slide begins with energy");
                StyleService.attack(p, false);
                require(StyleService.current(p).combo() == 1 && EnxadaSkills.busy(p),
                        "normal attack runs over an active skill");
                at = now;
                stage = 44;
            }
            case 44 -> {
                if (now - at == 10) {
                    StyleService.attack(p, false);
                    require(StyleService.current(p).combo() == 2 && EnxadaSkills.busy(p),
                            "combo two also runs over the ongoing slide");
                }
                if (now - at < 19) return;
                require(SantoryuSkills.energy(p) == 195, "awakened slide spends five energy in its first second");
                p.getPersistentData().putInt("fightingarts_enxada_souls", 1);
                StyleService.toggle(p, StyleMode.COMMON);
                require(StyleService.current(p).phase().equals("SHEATHING"), "awakened mode starts its exit animation");
                stage = 57;
            }
            case 57 -> {
                if (state != null) return;
                StyleWeapons.of(p).setItem(0, ItemStack.EMPTY);
                stage = 35;
            }
            case 35 -> {
                if (state != null) return;
                require(p.getPersistentData().getInt("fightingarts_enxada_souls") == 0, "souls disappear when awakening ends");
                require(!EnxadaSkills.busy(p), "removing the kit cancels active actions");
                p.serverLevel().setDayTime(6000);
                StyleWeapons.of(p).setItem(0, new ItemStack(Items.IRON_HOE));
                StyleService.toggle(p, StyleMode.COMMON);
                require(StyleService.current(p) != null && StyleService.current(p).phase().equals("DRAWING"),
                        "common mode can enter directly after leaving combat");
                entryAt = now;
                stage = 45;
            }
            case 45 -> {
                if (!active(state, StyleMode.COMMON)) return;
                require(state.phaseStart() - entryAt == EnxadaAnimationTiming.cinematicTicks("enter_mode_common"),
                        "common mode waits for the Blockbench clip and camera hold");
                p.getInventory().setItem(0, new ItemStack(Items.APPLE));
                p.getFoodData().setFoodLevel(10);
                CombatConsumables.setHeld(p, true);
                at = now;
                stage = 47;
            }
            case 47 -> {
                if (now - at == 10) capture = "enxada-consumivel";
                if (now - at < 30) return;
                require(p.getInventory().getItem(0).isEmpty() && p.getFoodData().getFoodLevel() >= 14
                        && p.getOffhandItem().isEmpty(), "Enxada consumes from its hotbar slot using the shared offhand use");
                CombatConsumables.setHeld(p, false);
                reset(p);
                at = now;
                stage = 48;
            }
            case 48 -> {
                if (now - at < 8 || p.getXRot() > -50) return;
                Vec3 hit = p.getEyePosition().add(0, -.37, 0).add(p.getLookAngle().scale(2.3));
                target = mob(p, 0, 2);
                target.setNoGravity(true);
                target.setPos(hit.x, hit.y - target.getBbHeight() * .5, hit.z);
                Vec3 floor = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(2.4));
                side = mob(p, 0, 2);
                side.setPos(floor.x, floor.y, floor.z);
                EnxadaSkills.use(p, 2);
                at = now;
                stage = 49;
            }
            case 49 -> {
                if (now - at < 13) return;
                requireHealth(target, 185, "slash hits in the vertical aim direction");
                requireHealth(side, 200, "the slash no longer sweeps flat while aimed upward");
                target.discard();
                side.discard();
                place(p, 0);
                stage = 51;
            }
            case 60 -> {
                if (!p.onGround()) return;
                p.connection.teleport(p.getX(), p.getY() + 3.5, p.getZ(), p.getYRot(), p.getXRot());
                at = now;
                stage = 61;
            }
            case 61 -> require(now - at < 65, "a drop of 3.5 blocks triggers the third-person landing clip");
            case 62 -> {
                if (!p.onGround()) return;
                mob(p, 3, 0).hurt(p.damageSources().playerAttack(p), 250);
                StyleService.toggle(p, StyleMode.COMMON);
                require(StyleService.current(p).phase().equals("SHEATHING"), "common mode starts the exit animation");
                stage = 53;
            }
            case 53 -> {
                if (state != null) return;
                require(p.getPersistentData().getInt(SOULS) == 1, "souls survive leaving common combat");
                EnxadaSkills.logout(new PlayerEvent.PlayerLoggedOutEvent(p));
                StyleService.logout(new PlayerEvent.PlayerLoggedOutEvent(p));
                StyleService.login(new PlayerEvent.PlayerLoggedInEvent(p));
                require(p.getPersistentData().getInt(SOULS) == 1, "souls are kept on logout outside combat");
                place(p, 0);
                StyleService.toggle(p, StyleMode.SIMPLE);
                at = now;
                stage = 59;
            }
            case 59 -> {
                if (!active(state, StyleMode.SIMPLE)) return;
                require(p.getPersistentData().getInt(SOULS) == 1, "souls survive entering combat again");
                if (now - at < 33) return;
                if (now - at == 33) capture = "akker-almas-simples";
                if (now - at < 39) return;
                StyleWeapons.of(p).setItem(0, ItemStack.EMPTY);
                stage = 36;
            }
            case 36 -> {
                if (state != null) return;
                stage = 37;
            }
        }
    }

    private static void trackBurial() {
        Vec3 next = target.position();
        burialDistance += next.subtract(burialPrevious).horizontalDistance();
        burialPrevious = next;
    }

    private static void prepare(ServerPlayer p) {
        StyleService.logout(new PlayerEvent.PlayerLoggedOutEvent(p));
        p.getPersistentData().remove(SOULS);
        p.serverLevel().setDayTime(6000);
        p.level().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
        p.setGameMode(GameType.SURVIVAL);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        StyleWeapons.of(p).clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(8, new ItemStack(Items.STICK, 3));
        for (int x = 211; x <= 230; x++) for (int z = -296; z <= -260; z++) {
            p.level().setBlock(new BlockPos(x, 99, z), Blocks.DIRT.defaultBlockState(), 3);
            p.level().setBlock(new BlockPos(x, 98, z), Blocks.DIRT.defaultBlockState(), 3);
            for (int y = 100; y < 113; y++) p.level().setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
        }
        place(p, 0);
        var slot = p.inventoryMenu.slots.stream().filter(candidate -> candidate instanceof StyleWeaponSlot w
                && w.position() == 0).findFirst().orElseThrow();
        for (var hoe : new net.minecraft.world.item.Item[]{Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE,
                Items.GOLDEN_HOE, Items.DIAMOND_HOE, Items.NETHERITE_HOE}) {
            require(slot.mayPlace(new ItemStack(hoe)), "weapon slot accepts " + hoe);
        }
        slot.setByPlayer(new ItemStack(Items.IRON_HOE));
        require(StyleWeapons.of(p).hasHoe() && StyleWeapons.of(p).visibleSlots() == 1, "hoe profile has one slot");
        require(!p.inventoryMenu.slots.stream().filter(candidate -> candidate instanceof StyleWeaponSlot w
                && w.position() == 1).findFirst().orElseThrow().mayPlace(new ItemStack(Items.IRON_SWORD)), "no mixed kit");
    }

    private static void place(ServerPlayer player, float pitch) {
        player.connection.teleport(X, Y + .04, Z, 0, pitch);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static void waveWall(ServerPlayer player, net.minecraft.world.level.block.Block block) {
        BlockPos center = BlockPos.containing(X, Y, Z + 12);
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y < 2; y++) {
                player.level().setBlockAndUpdate(center.offset(x, y, 0), block.defaultBlockState());
            }
        }
    }

    private static void footfallSlabs(ServerPlayer player, net.minecraft.world.level.block.Block block) {
        BlockPos corner = BlockPos.containing(X, Y, Z + 4);
        for (int x = -1; x <= 1; x++) for (int z = 0; z < 6; z++)
            player.level().setBlockAndUpdate(corner.offset(x, 0, z), block.defaultBlockState());
    }

    private static Mob mob(ServerPlayer player, double x, double z) {
        return mob(player, EntityType.HUSK, x, z);
    }

    private static Mob mob(ServerPlayer player, EntityType<? extends Mob> type, double x, double z) {
        Mob target = type.create(player.level());
        target.setNoAi(true);
        target.setPersistenceRequired();
        var armor = target.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.setBaseValue(0);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        target.setHealth(200);
        target.moveTo(X + x, Y, Z + z, 0, 0);
        player.serverLevel().addFreshEntity(target);
        return target;
    }

    private static void reset(ServerPlayer player) { command(player, "reset"); }

    private static void command(ServerPlayer player, String command) {
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2),
                "fightingarts debug " + command);
    }

    private static void setEnergy(ServerPlayer player, int energy) {
        SantoryuSkills.logout(new PlayerEvent.PlayerLoggedOutEvent(player));
        player.getPersistentData().putInt("fightingarts_energy", energy);
        SantoryuSkills.login(new PlayerEvent.PlayerLoggedInEvent(player));
    }

    private static long ready(ServerPlayer player, int skill) {
        return player.getPersistentData().getLongArray("fightingarts_enxada_ready")[skill - 1];
    }

    private static void saveAndRestore(ServerPlayer player) {
        StyleService.logout(new PlayerEvent.PlayerLoggedOutEvent(player));
        require(player.getPersistentData().getString("fightingarts_active_style").equals("enxada"), "saves explicit style ID");
        StyleService.login(new PlayerEvent.PlayerLoggedInEvent(player));
        require(active(StyleService.current(player), StyleMode.AWAKENED) && StyleService.enxada(player),
                "restores Enxada instead of Santoryu");
    }

    private static boolean active(StyleState state, StyleMode mode) {
        return state != null && state.mode() == mode && state.phase().equals("ACTIVE");
    }

    private static void requireHealth(Mob entity, float expected, String message) {
        require(Math.abs(entity.getHealth() - expected) < .05, message + " (expected " + expected + ", was " + entity.getHealth() + ")");
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError("FA-ENXADA FAIL " + message);
    }
}
