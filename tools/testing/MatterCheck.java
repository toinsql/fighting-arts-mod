package fightingarts;

import java.io.File;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class MatterCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final boolean SHEATH_ONLY = "1".equals(System.getenv("FA_TEST_MATTER_SHEATH"));
    private static final Vec3 START = new Vec3(220.5, 100, -292.5);
    private static final BlockPos WALL = new BlockPos(220, 101, -285);
    private static final BlockPos STONE = new BlockPos(219, 100, -288);
    private static final BlockPos CLUSTER = STONE.west();
    private static final BlockPos FAR_STONE = new BlockPos(219, 100, -296);
    private static final BlockPos GRASS = new BlockPos(221, 100, -287);
    private static final BlockPos LONG_HOOK = new BlockPos(220, 101, -258);
    private static final BlockPos SECOND_HOOK = new BlockPos(224, 106, -259);
    private static final BlockPos HIGH_HOOK = new BlockPos(224, 109, -285);
    private static final BlockPos STRIKE_WALL = new BlockPos(220, 101, -289);
    private static final BlockPos ORE = new BlockPos(221, 100, -288);
    private static int ticks, next;
    private static boolean checkedDirectEntry, checkedDirectExit;
    private static boolean checkedEntryCue, checkedUpgradeCue, checkedMatterFinalCue;
    private static long ordinaryComboStart;
    private static boolean resetAfterCommonHook;
    private static LivingEntity matterComboSecond;
    private static LivingEntity awakeningVictim;
    private static boolean testedMatterCombo;
    private static volatile boolean sawWhiteBladesFp;
    private static boolean whiteBladesQueued;
    private static boolean testedAngelPreparation;
    private static final java.util.Set<String> CINEMATIC_FRAMES = new java.util.HashSet<>();
    private static final EyeView[] EYE_VIEWS = {
            new EyeView("frente", 0, 0), new EyeView("esquerda-25", -25, 0), new EyeView("direita-25", 25, 0),
            new EyeView("esquerda-50", -50, 0), new EyeView("direita-50", 50, 0),
            new EyeView("esquerda-72", -72, 0), new EyeView("direita-72", 72, 0),
            new EyeView("para-cima", 15, -23), new EyeView("para-baixo", -15, 23), new EyeView("frente-retorno", 0, 0)
    };
    private static final java.util.Set<Integer> THROWS = new java.util.HashSet<>();
    private static final java.lang.reflect.Method CHAIN_ARM = fixtureMethod("MatterVisuals", "chainArm", int.class, int.class, boolean.class);
    private static final java.lang.reflect.Method HAND_LIGHT = fixtureMethod("MatterCinematic", "handLight",
            net.minecraft.client.player.AbstractClientPlayer.class, StyleState.class, double.class);
    private static boolean checkedRebuildHands;
    private static final java.util.Set<Integer> RELEASED_COMBOS = new java.util.HashSet<>(), CAUGHT_COMBOS = new java.util.HashSet<>();
    private static volatile boolean wallReturned, matterMobReturned;
    private static volatile long testedThrowStart = -1;
    private static boolean wallStrikeStarted, checkedDualHook, startedDualHook;
    private static boolean checkedPullJump;
    private static double pullJumpPeak;
    private static volatile double pullFloor, localPeak;
    private static volatile boolean measuringPull;
    private static boolean highHookStarted, checkedHighHook;
    private static int slingshotTaps;
    private static volatile boolean commonTethered;
    private static volatile MatterGrapple.Slingshot liveSlingshot;
    private static volatile long highHookStart = -1;
    private static volatile boolean highHookTethered, highHookJumped;
    private static int basicThrow = 1;
    private static boolean pullChecked;
    private static volatile double lastDiagonalSlashEnd = Double.NEGATIVE_INFINITY;
    private static BlockPos elevatedPullLedge;
    private static Vec3 elevatedPullStart;
    private static long eyeViewAt;
    private static float eyeBodyYaw;
    private static HeadPose restoreHead;
    private static float renderedEyeYaw, renderedEyePitch;
    private static float frontEyeYaw, frontEyePitch;
    private static float eyePitchCorrection;
    private static String sampledEyeFrame;
    private static final java.util.List<String> eyePoseMisses = new java.util.ArrayList<>();
    private static int crossTick, angelTick;
    private static long awakeningStarted;
    private static volatile long straightAt = Long.MAX_VALUE, crossAt = Long.MAX_VALUE, crossImpactAt = Long.MAX_VALUE, spinAt;
    private static boolean markPlaced, angelStarted, simpleHookPressed;
    private static boolean cutRecallStarted, slingStarted, sawSlingThrow;
    private static volatile boolean sawSlingBack, sawSlingFrame;
    private static volatile Vec3 slingStart;
    private static int slingTick;
    private static double slingPeak, slingVelocity, slingAdvance;
    private static Vec3 stunStart;
    private static Vec3 cutRecallOrigin;
    private static LivingEntity stunDummy;
    private static volatile boolean sawBlink, sawHudFull, sawEyeShut, sawAngelCharge;
    private static boolean commonHudQueued, secondDomain, paintedQueued, orbQueued;
    private static volatile boolean sawOrb;
    private static volatile boolean awakenedMatterView;
    private static volatile boolean sawPainted, blinkCapturedWrong;
    private static volatile boolean sawPaintFade, sawPaintClear, sawRecallCamera, sawRecallLook;
    private static volatile long paintAt = -1;
    private static volatile long hudAt;
    private static long secondDomainAt;
    private static volatile Vec3 firstStraightDirection;
    private static volatile boolean sawStraightPair;
    private static volatile boolean sawMarkedFrame, sawStraightFrame, sawCrossFlight, sawCrossImpact, sawCloudAngel;
    private static MatterNetwork.DomainItems actualDomainItems;
    private static boolean spinInProgress;
    private static boolean spinRequested;
    private static boolean straightStarted, crossStarted, idleQueued, recallPrepared, angelReturned;
    private static Vec3 angelOrigin;
    private static volatile float cloudHeight = 192;
    private static volatile long hookAt;
    private static volatile boolean sawHookFrame, hookPinned;
    private static Vec3 recallPoint, crossOrigin;
    private static volatile Vec3 firstGroundCut;
    private static volatile boolean sawStraight, sawEmbainhada, sawPrivateMark, sawDissolve, sawReform;
    private static volatile long dissolveAt, reformAt;
    private static volatile MatterNetwork.RecallView recallView;
    private static volatile int stage;
    private static volatile String capture;
    private static LivingEntity target;
    private static java.util.UUID domainTarget;
    private static net.minecraft.server.level.ServerLevel origin;
    private static net.minecraft.world.entity.projectile.Arrow recallArrow;
    private static float recallHp;
    private static volatile boolean sawF5, sawDark, sawAngel, sawSpin, sawAim, sawCorta, sawFaceEyes, sawCutEyes, sawAngelEyes;
    private static boolean cutEyesQueued;
    private static volatile boolean sawPreview, sawPreviewFrame, sawFlow, sawSlash;
    private static long flowCue = Long.MAX_VALUE, slashCue = Long.MAX_VALUE;
    private static boolean preparingRebuild, releasedRebuild, sawRebuildWave, slashPrepared;
    private static int previewDeadline;
    private static volatile String previewReceived = "none";
    private static volatile int aimedEntity, holdSkill;
    private static volatile String aimState = "client has not seen the test target";
    private static int aimAt;
    private static volatile boolean clickPanel;
    private static boolean spinStarted, aimStarted, commonHookStarted;
    private static int spinTargetAt, spinReadyBy;
    private static boolean sawThirdPersonPlayer;
    private static double grappleStart;
    private static Vec3 releasePosition;
    private static int releaseRequestedAt;
    private static volatile int jumpKeyTicks;
    private static volatile boolean jumpWhenCharged;
    private static volatile double slingSpeedBeforeRelease;
    private static volatile Vec3 clientReleaseVelocity = Vec3.ZERO;
    private static float health;
    private static Vec3 returnPosition;

    static void install() {
        for (int slot = 1; slot <= 7; slot++) {
            require(MatterSkillSpec.skillForSlot(slot, StyleMode.COMMON, false) == slot
                            && MatterSkillSpec.slotForSkill(slot, StyleMode.COMMON, false) == slot,
                    "the original skill order applies in common mode");
        }
        require(MatterSkillSpec.skillForSlot(4, StyleMode.AWAKENED, true) == 5
                        && MatterSkillSpec.slotForSkill(6, StyleMode.AWAKENED, true) == 5
                        && MatterSkillSpec.skillForSlot(6, StyleMode.AWAKENED, true) == 4,
                "Matter awakening binds reconstruction, recall and Angel to slots 4, 5 and 6");
        require(MatterSkillSpec.skillForSlot(5, StyleMode.AWAKENED, false) == 6
                        && MatterSkillSpec.skillForSlot(6, StyleMode.AWAKENED, false) == 5
                        && MatterSkillSpec.get(6, false).equals(MatterSkillSpec.get(6, true)),
                "Corta-Tudo has the same mark on slot 5 and moves the slash to slot 6");
        var statusReceiver = MatterNetwork.clientStatus;
        MatterNetwork.clientStatus = status -> {
            statusReceiver.accept(status);
            if (MC.player != null && status.owner().equals(MC.player.getUUID())) {
                int bladeMask = status.bladeMask() & 3;
                var strike = status.strike();
                if (strike != null) {
                    if (bladeMask != 0 && status.action() == 0) RELEASED_COMBOS.add(strike.combo());
                    if (strike.caught() == strike.combo()) CAUGHT_COMBOS.add(strike.combo());
                    int natural = MatterAnimationTiming.HIT_RELEASE_TICK + MatterAnimationTiming.HIT_FLIGHT_TICKS;
                    if (strike.rightArrival() > 0 && strike.rightArrival() < natural && strike.caught(0)) {
                        if (status.has(MatterNetwork.MATTER) && strike.start() == testedThrowStart) {
                            System.out.println("FA-MATTER early return at " + strike.rightArrival() + " before " + natural);
                            matterMobReturned = true;
                        }
                        else if (stage == 1) wallReturned = true;
                    }
                }
                if (bladeMask != 0) {
                    THROWS.add(status.action() * 4 + bladeMask);
                    for (int blade = 0; blade < 2; blade++)
                        require((int)fixtureCall(CHAIN_ARM, blade, status.action(), true) == blade,
                                "a detached blade always uses its physical arm");
                }
                awakenedMatterView = status.has(MatterNetwork.MATTER);
                hookPinned = status.action() == 4 && (status.bladeMask() & 4) != 0;
                if (commonHookStarted && status.action() == 4 && status.start() == hookAt) {
                    commonTethered |= status.leftHook() != null && status.leftHook().tethered();
                    if (status.slingshot() != null) liveSlingshot = status.slingshot();
                }
                if (highHookStart >= 0 && status.action() == 4 && status.start() == highHookStart) {
                    highHookTethered |= status.leftHook() != null && status.leftHook().tethered();
                    highHookJumped |= status.pullJumpAt() >= 0;
                }
                if (slingStart != null && status.action() == 1 && (status.bladeMask() & 1) != 0
                        && status.right().z < slingStart.z - 1.15) {
                    sawSlingBack = true;
                    if (!sawSlingFrame) capture = "materia-arremesso";
                }
                spinInProgress = status.action() == 3;
                if (spinInProgress) spinAt = status.start();
            }
        };
        var domainReceiver = MatterNetwork.clientDomain;
        MatterNetwork.clientDomain = view -> {
            domainReceiver.accept(view);
            if (view.stage() == 3 && !sawBlink) capture = "materia-dominio-blink";
        };
        var itemReceiver = MatterNetwork.clientItems;
        MatterNetwork.clientItems = items -> {
            actualDomainItems = items;
            itemReceiver.accept(items);
        };
        var feedback = MatterNetwork.clientEffect;
        MatterNetwork.clientEffect = cue -> {
            feedback.accept(cue);
            var style = fightingarts.client.StyleClient.local();
            if (MC.player != null && style != null && cue.owner() == MC.player.getId()) {
                if (cue.visual() == MatterNetwork.Visual.IRON_ENTRY) {
                    boolean upgrade = style.phase().equals("UPGRADING");
                    require(upgrade || style.phase().equals("DRAWING"), "common cue stays within the entry");
                    double catchAt = MatterAnimationTiming.cinematicCatch(style.phase(), false);
                    require(cue.start() - style.phaseStart() == MatterAnimationTiming.ticks(catchAt),
                            "common effects and flock start at the final catch");
                    if (upgrade) checkedUpgradeCue = true;
                    else checkedEntryCue = true;
                }
                if (cue.visual() == MatterNetwork.Visual.MATTER_AWAKEN) {
                    require(style.phase().equals(StyleService.AWAKENING)
                                    && cue.start() - style.phaseStart() == MatterAnimationTiming.ticks(15.5),
                            "Matter flock starts with the finishing effects at the authored clip end");
                    checkedMatterFinalCue = true;
                }
            }
            if (cue.visual() == MatterNetwork.Visual.REBUILD) {
                flowCue = cue.start();
                capture = "materia-fluxo";
            }
            if (cue.visual() == MatterNetwork.Visual.SLASH) {
                slashCue = cue.start();
                lastDiagonalSlashEnd = Math.max(lastDiagonalSlashEnd, cue.end().z);
            }
            if (cue.visual() == MatterNetwork.Visual.STRAIGHT_SLASH) {
                sawStraight = true;
                straightAt = cue.start();
                Vec3 direction = cue.end().subtract(cue.point()).normalize();
                if (direction.lengthSqr() > .5) {
                    if (firstStraightDirection == null) firstStraightDirection = direction;
                    else if (direction.dot(firstStraightDirection) < -.98) sawStraightPair = true;
                }
                if (!sawStraightFrame && stage == 12 && capture == null) capture = "materia-corte-reto";
            }
            if (cue.visual() == MatterNetwork.Visual.GROUND_CUT && firstGroundCut == null) {
                firstGroundCut = cue.point();
                crossImpactAt = cue.start();
            }
            if (cue.visual() == MatterNetwork.Visual.MARK) sawPrivateMark = true;
        };
        var rebuilt = MatterNetwork.clientRebuilt;
        MatterNetwork.clientRebuilt = cue -> {
            rebuilt.accept(cue);
            if (cue.positions().contains(STONE)) paintAt = cue.start();
        };
        var recallReceiver = MatterNetwork.clientRecall;
        MatterNetwork.clientRecall = view -> {
            recallReceiver.accept(view);
            if (MC.player == null || !view.owner().equals(MC.player.getUUID())) return;
            if (recallView == null) {
                recallView = view;
                dissolveAt = reformAt = view.start();
                capture = "materia-camera-recall";
                MC.player.turn(29 / .15, 16 / .15);
            } else if (recallView.start() == view.start()
                    && Math.abs(net.minecraft.util.Mth.wrapDegrees(view.headYaw() - recallView.headYaw())) > 20
                    && Math.abs(view.pitch() - recallView.pitch()) > 10) {
                sawRecallLook = true;
            }
        };
        var preview = MatterNetwork.clientRebuildPreview;
        MatterNetwork.clientRebuildPreview = area -> {
            preview.accept(area);
            previewReceived = "center=" + area.center() + " blocks=" + area.blocks();
            if (area.blocks().stream().anyMatch(block -> block.position().equals(STONE))
                    && area.blocks().stream().anyMatch(block -> block.position().equals(FAR_STONE))
                    && area.blocks().stream().anyMatch(block -> block.position().equals(GRASS) && block.state().is(Blocks.SHORT_GRASS))
                    && area.blocks().stream().noneMatch(block -> block.position().equals(ORE)))
                sawPreview = true;
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            if (holdSkill > 0) MC.options.keyHotbarSlots[holdSkill - 1].setDown(true);
            if (clickPanel && MC.player != null) {
                clickPanel = false;
                KeyMapping.click(MC.options.keyAttack.getDefaultKey());
            }
            if (jumpWhenCharged && liveSlingshot != null && MC.player != null) {
                Vec3 velocity = MC.player.getDeltaMovement();
                if (liveSlingshot.releaseReady(MC.level.getGameTime(), velocity)) {
                    slingSpeedBeforeRelease = velocity.dot(liveSlingshot.direction());
                    jumpWhenCharged = false;
                    jumpKeyTicks = 2;
                }
            }
            if (jumpKeyTicks > 0) {
                MC.options.keyJump.setDown(jumpKeyTicks == 2);
                jumpKeyTicks--;
            }
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (PlayerTickEvent.Pre event) -> {
            if (event.getEntity() == MC.player && jumpKeyTicks == 1 && MC.options.keyJump.isDown())
                clientReleaseVelocity = MC.player.getDeltaMovement();
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (measuringPull && MC.player != null)
                localPeak = Math.max(localPeak, MC.player.getY()-pullFloor);
            MC.options.pauseOnLostFocus = false;
            if (MC.level != null && !fightingarts.client.MatterClient.blackSky()) cloudHeight = MC.level.effects().getCloudHeight();
            if (MC.player != null && MC.screen != null) MC.setScreen(null);
            if (!fightingarts.client.StyleClient.isCinematic() && thirdPerson(capture))
                MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            if (MC.level != null && aimedEntity != 0 && MC.level.getEntity(aimedEntity) instanceof LivingEntity mob && !sawAim) {
                var style = fightingarts.client.StyleClient.local();
                if (holdSkill == 0 && style != null && style.mode() == StyleMode.AWAKENED && style.phase().equals("ACTIVE")) {
                    lookAt(mob.getBoundingBox().getCenter());
                    hold(7);
                }
                boolean hit = MatterTargeting.target(MC.player, MC.player.getEyePosition(), MC.player.getLookAngle(), 40, .24) == mob;
                boolean outlined = fightingarts.client.MatterClient.outlinedTarget(mob);
                aimState = "client style=" + (style == null ? "none" : style.mode() + " " + style.phase())
                        + " view=" + MC.options.getCameraType() + " ray=" + hit + " held=" + holdSkill
                        + " outlined=" + outlined + " target=" + mob.position() + " player=" + MC.player.position();
                if (outlined && MC.shouldEntityAppearGlowing(mob) && mob.getTeamColor() == 0xffffff) sawAim = true;
            }
            if (!fightingarts.client.StyleClient.isCinematic() && capture != null && !thirdPerson(capture)
                    && !capture.equals("materia-camera-recall"))
                MC.options.setCameraType(CameraType.FIRST_PERSON);
            if (stage == 16 && MC.player != null && !fightingarts.client.StyleClient.attackMode()) {
                require(SHEATH_ONLY || sawHookFrame && sawStraight && sawStraightFrame && sawEmbainhada && sawPrivateMark && sawMarkedFrame
                        && sawCrossFlight && sawCrossImpact && sawCloudAngel && sawAngelCharge && sawDissolve && sawReform && sawPreviewFrame && sawPainted && sawHudFull && sawOrb && sawEyeShut && sawSlingFrame && sawBlink && sawStraightPair && sawF5 && sawDark && sawAngel && sawSpin && sawAim && sawCorta && sawSlash && sawFlow,
                        "render captures for FP, F5, spin, angel, domain, held aim, Corta-Tudo hotbar, slash and surface flow");
                require(!fightingarts.client.StyleClient.attackMode(), "client returns to vanilla HUD");
                require(MC.options.getCameraType() == CameraType.FIRST_PERSON, "camera remains the selected perspective");
                if (!SHEATH_ONLY) {
                    require(sawPaintFade && sawPaintClear && sawRecallCamera && sawRecallLook,
                            "restored coating fades out and recall preserves the view while syncing aim");
                    require(sawWhiteBladesFp, "awakened Matter blades captured in first person");
                    require(checkedRebuildHands, "both hands stay white during reconstruction");
                    require(THROWS.containsAll(java.util.Set.of(1, 2, 3, 7, 9, 15, 18, 31)), "all throwing routes sampled: " + THROWS);
                    require(RELEASED_COMBOS.containsAll(java.util.Set.of(1, 2, 3))
                            && CAUGHT_COMBOS.containsAll(java.util.Set.of(1, 2, 3)),
                            "each hit confirmed release and catch for the animation segments");
                    require(wallReturned && matterMobReturned && checkedDualHook,
                            "early impacts in simple and Matter, and two pinned hooks with a rider");
                    require(checkedEntryCue && checkedUpgradeCue && checkedMatterFinalCue,
                            "common, upgrade and Matter finishing flock cues");
                    require(CINEMATIC_FRAMES.containsAll(java.util.List.of("comum-voo", "comum-passaros",
                            "upgrade-voo", "upgrade-passaros", "materia-raio", "materia-asas", "materia-voo",
                            "materia-descarga", "materia-titulo", "materia-passaros", "corta-raizes",
                            "corta-descarga", "corta-titulo")),
                            "cinematic milestones rendered: " + CINEMATIC_FRAMES);
                }
                require(eyePoseMisses.isEmpty(), "head changed from the rendered front pose for every requested direction: " + eyePoseMisses);
                System.out.println(SHEATH_ONLY ? "FA-REVIEW PASS Matter sheath in four views"
                        : "FA-REVIEW PASS Matter kit, mode routing, damage, hook, awakening, restore, domain and HUD");
                stage = 17;
                MC.stop();
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) -> {
            if (!thirdPerson(capture) || MC.player == null || !event.getCamera().isDetached()) return;
            double ahead = capture != null && (capture.startsWith("materia-cruzado") || capture.equals("materia-slash")
                    || capture.equals("materia-fluxo")) ? 3.4 : 0;
            Vec3 focus = "materia-desintegrar".equals(capture) ? START : MC.player.position();
            double height = eyeView(capture) != null ? 1.60
                    : "materia-anjo-olhos".equals(capture) ? 2.13
                    : capture != null && capture.startsWith("materia-embainhada") ? 1 : 1.1;
            Vec3 direction = focus.add(0, height, ahead).subtract(wingCameraPosition());
            event.setYaw((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)) - 180);
            event.setPitch((float)Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent event) -> {
            if (!thirdPerson(capture) || MC.player == null || !event.isCameraFlipped()) return;
            try {
                var position = net.minecraft.client.Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
                position.setAccessible(true);
                Vec3 eye = wingCameraPosition();
                position.invoke(event.getCamera(), eye.x, eye.y, eye.z);
                event.setDistance(0);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Pre event) -> {
            EyeView view = eyeView(capture);
            if (MC.player == null || view == null) return;
            var player = MC.player;
            restoreHead = new HeadPose(player.yBodyRot, player.yBodyRotO, player.getYRot(), player.yRotO,
                    player.getYHeadRot(), player.yHeadRotO, player.getXRot(), player.xRotO);
            player.yBodyRot = player.yBodyRotO = eyeBodyYaw;
            float yaw = eyeBodyYaw + view.yaw;
            player.setYRot(yaw);
            player.yRotO = yaw;
            player.yHeadRot = player.yHeadRotO = yaw;
            player.setXRot(view.pitch + eyePitchCorrection);
            player.xRotO = player.getXRot();
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLivingEvent.Post<?, ?> event) -> {
            if (event.getEntity() != MC.player) return;
            if (thirdPerson(capture)) sawThirdPersonPlayer = true;
            if (restoreHead != null) {
                var model = (net.minecraft.client.model.PlayerModel<?>) event.getRenderer().getModel();
                renderedEyeYaw = (float) Math.toDegrees(model.head.yRot);
                renderedEyePitch = (float) Math.toDegrees(model.head.xRot);
                var view = eyeView(capture);
                if (view != null)
                    eyePitchCorrection = Math.clamp(eyePitchCorrection + (view.pitch - renderedEyePitch) * .36f, -52, 52);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) -> {
            if (restoreHead != null && MC.player != null) {
                MC.player.yBodyRot = restoreHead.body;
                MC.player.yBodyRotO = restoreHead.oldBody;
                MC.player.setYRot(restoreHead.yaw);
                MC.player.yRotO = restoreHead.oldYaw;
                MC.player.yHeadRot = restoreHead.head;
                MC.player.yHeadRotO = restoreHead.oldHead;
                MC.player.setXRot(restoreHead.pitch);
                MC.player.xRotO = restoreHead.oldPitch;
                restoreHead = null;
            }
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (RenderGuiEvent.Post event) -> {
            if (MC.player == null) return;
            var style = fightingarts.client.StyleClient.local();
            if (style == null || style.style() != StyleId.MATERIA) return;
            cinematicFrames(event, style);
            if (capture == null) return;
            String file = capture;
            boolean idle = file.startsWith("materia-embainhada");
            if (!style.phase().equals(idle ? "OFF" : "ACTIVE")) return;
            long now = MC.level.getGameTime();
            if (file.equals("materia-camera-recall")) {
                if (MC.player.position().distanceToSqr(recallView.to()) > .09) return;
                float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
                var camera = MC.gameRenderer.getMainCamera();
                require(!camera.isDetached()
                                && camera.getPosition().distanceToSqr(MC.player.getEyePosition(partial)) < .3
                                && Math.abs(net.minecraft.util.Mth.wrapDegrees(camera.getYRot() - MC.player.getViewYRot(partial))) < 1,
                        "recall uses the normal first-person camera at the destination");
                sawRecallCamera = true;
                capture = "materia-desintegrar";
                return;
            }
            if (file.equals("materia-reconstrucao-fade") && (paintAt < 0 || now - paintAt < 83)) return;
            if (file.equals("materia-reconstrucao-final") && (paintAt < 0 || now - paintAt < 105)) return;
            EyeView eye = eyeView(file);
            boolean night = file.contains("-olhos-noite-");
            if (eye != null && (now - eyeViewAt < 16
                    || night != (Math.floorMod(MC.level.getDayTime(), 24000) >= 13000))) return;
            if (file.startsWith("materia-dominio") && !fightingarts.client.MatterClient.blackSky()) return;
            if (file.equals("materia-dominio-blink") && !blackFrame(event)) {
                if (!blinkCapturedWrong) {
                    blinkCapturedWrong = true;
                    Screenshot.grab(new File("."), "materia-dominio-blink-amostra.png", MC.getMainRenderTarget(), s -> {});
                }
                return;
            }
            if ((file.equals("materia-hud-cheio") || file.equals("materia-orbe-ligada")) && now - hudAt < 13) return;
            if (file.equals("materia-olho-fechado")) {
                double age = (now - style.phaseStart()) % 79;
                if (age < 67 || age > 69) return;
            }
            if (file.equals("materia-corta-tudo") && (style.mode() != StyleMode.AWAKENED
                    || now - style.phaseStart() < 20)) return;
            if (file.equals("materia-anjo-preparo") && (MC.player.getY() < angelOrigin.y + 1.5
                    || MC.player.getY() > angelOrigin.y + 9.5)) return;
            if (file.startsWith("materia-anjo") && !file.equals("materia-anjo-preparo") && (style.mode() != StyleMode.AWAKENED
                    || now - style.awakeningEndsAt() < 49)) return;
            if (file.equals("materia-anjo-nuvens") && Math.abs(MC.player.getY() + 1.55 - cloudHeight) > .9) return;
            if (file.equals("materia-previa") && !sawPreview) return;
            if (file.startsWith("materia-gancho") && (!hookPinned || now - hookAt < 4)) return;
            if (file.equals("materia-corte-reto") && now - straightAt >= 4) return;
            if (file.equals("materia-cruzado-voo") && now - crossAt < 6) return;
            if (file.equals("materia-cruzado-impacto") && now - crossImpactAt < 2) return;
            boolean recall = file.equals("materia-desintegrar") || file.equals("materia-reaparecer");
            if (recall && now - (file.equals("materia-desintegrar") ? dissolveAt : reformAt) < 5) return;
            if (file.equals("materia-fluxo") && (now - flowCue < 20 || now - flowCue > 36)) return;
            if (file.equals("materia-fluxo"))
                checkedRebuildHands = (double)fixtureCall(HAND_LIGHT, MC.player, style, (now - style.phaseStart()) / 20.0) == 1;
            if (file.equals("materia-slash") && (now - slashCue < 0 || now - slashCue >= 4)) return;
            if (thirdPerson(file) != MC.gameRenderer.getMainCamera().isDetached()) return;
            if (file.startsWith("materia-giro") && (!spinInProgress || now - spinAt < 9)) return;
            boolean face = file.endsWith("-olhos") || eyeView(file) != null;
            if (thirdPerson(file) && !recall && (!sawThirdPersonPlayer
                    || MC.gameRenderer.getMainCamera().getPosition().distanceToSqr(MC.player.position()) < (face ? 3 : idle ? 8 : 16))) return;
            if (eye != null) {
                if (!file.equals(sampledEyeFrame)) {
                    event.getGuiGraphics().flush();
                    Screenshot.grab(new File("."), file + "-amostra.png", MC.getMainRenderTarget(), s -> {});
                    sampledEyeFrame = file;
                    return;
                }
                if (now - eyeViewAt < 22) return;
                if (eye == EYE_VIEWS[0]) {
                    frontEyeYaw = renderedEyeYaw;
                    frontEyePitch = renderedEyePitch;
                }
                float yaw = renderedEyeYaw - frontEyeYaw, pitch = renderedEyePitch - frontEyePitch;
                if (!posedAlong(eye.yaw, yaw) || !posedAlong(eye.pitch, pitch))
                    eyePoseMisses.add(file + " (" + yaw + "/" + pitch + ")");
                System.out.println("FA-MATTER " + file + " head yaw/pitch " + renderedEyeYaw + "/" + renderedEyePitch);
            }
            if (file.equals("materia-gancho")) verifyLeftHookOrigin();
            if (file.startsWith("materia-giro"))
                require(fightingarts.client.MatterClient.spin(MC.player,
                        event.getPartialTick().getGameTimeDeltaPartialTick(false)) <= 0, "body spins in the corrected direction");
            event.getGuiGraphics().flush();
            Screenshot.grab(new File("."), file + ".png", MC.getMainRenderTarget(), m -> System.out.println(m.getString()));
            if (file.equals("materia-f5")) sawF5 = true;
            if (night && eye == EYE_VIEWS[EYE_VIEWS.length - 1]) {
                if (file.startsWith("materia")) sawFaceEyes = true;
                else sawCutEyes = true;
            }
            if (file.equals("materia-laminas-fp")) sawWhiteBladesFp = true;
            if (file.equals("materia-anjo-olhos")) sawAngelEyes = true;
            if (file.equals("materia-embainhada-cima")) sawEmbainhada = true;
            if (file.equals("materia-gancho-f5")) sawHookFrame = true;
            if (file.equals("materia-marca")) sawMarkedFrame = true;
            if (file.equals("materia-corte-reto")) sawStraightFrame = true;
            if (file.equals("materia-cruzado-voo")) sawCrossFlight = true;
            if (file.equals("materia-cruzado-impacto")) sawCrossImpact = true;
            if (file.equals("materia-anjo-nuvens")) sawCloudAngel = true;
            if (file.equals("materia-desintegrar")) sawDissolve = true;
            if (file.equals("materia-reaparecer")) sawReform = true;
            if (file.equals("materia-hud-cheio")) sawHudFull = true;
            if (file.equals("materia-orbe-ligada")) sawOrb = true;
            if (file.equals("materia-reconstrucao-branca")) sawPainted = true;
            if (file.equals("materia-reconstrucao-fade")) sawPaintFade = true;
            if (file.equals("materia-reconstrucao-final")) sawPaintClear = true;
            if (file.equals("materia-olho-fechado")) sawEyeShut = true;
            if (file.equals("materia-anjo-preparo")) sawAngelCharge = true;
            if (file.equals("materia-arremesso")) sawSlingFrame = true;
            if (file.equals("materia-dominio-blink")) sawBlink = true;
            if (file.equals("materia-dominio")) { sawDark = true; clickPanel = true; }
            if (file.equals("materia-anjo")) sawAngel = true;
            if (file.equals("materia-giro-cima")) sawSpin = true;
            if (file.equals("materia-corta-tudo")) sawCorta = true;
            if (file.equals("materia-previa")) sawPreviewFrame = true;
            if (file.equals("materia-fluxo")) sawFlow = true;
            if (file.equals("materia-slash")) sawSlash = true;
            sawThirdPersonPlayer = false;
            capture = eyeView(file) != null ? nextEyeView(file, now) : switch (file) {
                case "materia-slash" -> "materia-corta-tudo";
                case "materia-f5" -> firstEyeView("materia", now);
                case "materia-anjo" -> "materia-anjo-olhos";
                case "materia-gancho" -> "materia-gancho-f5";
                case "materia-giro" -> "materia-giro-cima";
                case "materia-desintegrar" -> "materia-reaparecer";
                case "materia-reconstrucao-branca" -> "materia-reconstrucao-fade";
                case "materia-reconstrucao-fade" -> "materia-reconstrucao-final";
                case "materia-embainhada" -> "materia-embainhada-lado";
                case "materia-embainhada-lado" -> "materia-embainhada-frente";
                case "materia-embainhada-frente" -> "materia-embainhada-cima";
                case "materia-cruzado-voo" -> "materia-cruzado-impacto";
                case "materia-dominio-inventario" -> {
                    MatterNetwork.clientItems.accept(actualDomainItems);
                    yield "materia-dominio";
                }
                default -> null;
            };
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) check(player);
        });
    }

    private static void cinematicFrames(RenderGuiEvent.Post event, StyleState style) {
        if (!fightingarts.client.StyleClient.isCinematic()
                || !MC.gameRenderer.getMainCamera().isDetached()) return;
        double age = (MC.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)
                - style.phaseStart()) / 20.0;
        if (style.phase().equals("DRAWING")) {
            recordCinematic(event, "comum-voo", age, 2.25, 3.12);
            recordCinematic(event, "comum-passaros", age, 3.53, 4.26);
        }
        if (style.phase().equals("UPGRADING")) {
            recordCinematic(event, "upgrade-voo", age, .66, 1.53);
            recordCinematic(event, "upgrade-passaros", age, 1.94, 2.63);
        }
        if (!style.phase().equals(StyleService.AWAKENING)) return;
        if (awakenedMatterView) {
            recordCinematic(event, "materia-raio", age, 1.7, 2.15);
            recordCinematic(event, "materia-asas", age, 4.0, 4.72);
            recordCinematic(event, "materia-voo", age, 6.70, 7.35);
            recordCinematic(event, "materia-descarga", age, 7.65, 8.12);
            recordCinematic(event, "materia-titulo", age, 15.51, 16.15);
            recordCinematic(event, "materia-passaros", age, 15.97, 16.28);
        } else {
            recordCinematic(event, "corta-raizes", age, 2.74, 3.22);
            recordCinematic(event, "corta-descarga", age, 3.38, 3.54);
            recordCinematic(event, "corta-titulo", age, 4.76, 5.15);
        }
    }

    private static void recordCinematic(RenderGuiEvent.Post event, String name, double age, double from, double to) {
        if (age < from || age > to || !CINEMATIC_FRAMES.add(name)) return;
        event.getGuiGraphics().flush();
        Screenshot.grab(new File("."), "cinematica-" + name + ".png", MC.getMainRenderTarget(), m -> System.out.println(m.getString()));
    }

    private static boolean blackFrame(RenderGuiEvent.Post event) {
        event.getGuiGraphics().flush();
        try (var frame = Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
            for (int x = 0; x < frame.getWidth(); x += Math.max(1, frame.getWidth() / 12))
                for (int y = 0; y < frame.getHeight(); y += Math.max(1, frame.getHeight() / 12))
                    if ((frame.getPixelRGBA(x, y) & 0x00ffffff) != 0) return false;
        }
        return true;
    }

    private static boolean thirdPerson(String scene) {
        return scene != null && (eyeView(scene) != null || scene.startsWith("materia-embainhada") || scene.startsWith("materia-cruzado")
                || switch (scene) {
                    case "materia-f5", "materia-anjo", "materia-giro", "materia-slash", "materia-fluxo",
                         "materia-desintegrar", "materia-reaparecer", "materia-gancho-f5",
                         "materia-giro-cima", "materia-arremesso", "materia-corte-reto", "materia-anjo-nuvens",
                         "materia-anjo-preparo", "materia-olhos", "corta-olhos", "materia-anjo-olhos" -> true;
                    default -> false;
                });
    }

    private static void hold(int slot) {
        MC.execute(() -> {
            if (holdSkill > 0) MC.options.keyHotbarSlots[holdSkill - 1].setDown(false);
            holdSkill = slot;
            if (slot > 0) {
                var button = MC.options.keyHotbarSlots[slot - 1];
                button.setDown(true);
                KeyMapping.click(button.getDefaultKey());
            }
        });
    }

    private static void itemReceiverForReview(java.util.List<ItemStack> items) {
        var real = actualDomainItems;
        MatterNetwork.clientItems.accept(new MatterNetwork.DomainItems(items, false));
        actualDomainItems = real;
    }

    private static void lookAt(Vec3 at) {
        Vec3 direction = at.subtract(MC.player.getEyePosition());
        float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
        MC.player.setYRot(yaw);
        MC.player.setXRot(pitch);
        MC.player.yRotO = yaw;
        MC.player.xRotO = pitch;
    }

    private static Vec3 wingCameraPosition() {
        EyeView view = eyeView(capture);
        if (view != null)
            return MC.player.position().add(0, 1.60, 0).add(Vec3.directionFromRotation(0, eyeBodyYaw).scale(2.38));
        if (capture != null && capture.endsWith("-olhos")) {
            boolean angel = "materia-anjo-olhos".equals(capture);
            return MC.player.position().add(Vec3.directionFromRotation(0, MC.player.getYRot()).scale(angel ? 3.1 : 2.45))
                    .add(0, angel ? 2.15 : 1.64, 0);
        }
        if (capture != null && capture.startsWith("materia-anjo")) return MC.player.position().add(1.8, .62, 4.15);
        if ("materia-desintegrar".equals(capture)) return new Vec3(START.x + 7, START.y + 3, START.z - 2);
        if (capture != null && capture.startsWith("materia-embainhada")) {
            Vec3 offset = switch (capture) {
                case "materia-embainhada-lado" -> new Vec3(2.95, 1, 0);
                case "materia-embainhada-frente" -> new Vec3(0, 1, 2.95);
                case "materia-embainhada-cima" -> new Vec3(0, 3.45, -.006);
                default -> new Vec3(1.9, 2.05, -2.1);
            };
            return MC.player.position().add(offset.yRot(-MC.player.yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD));
        }
        if ("materia-giro-cima".equals(capture)) return MC.player.position().add(2.5, 9.1, -2.7);
        if (capture != null && capture.startsWith("materia-cruzado")) return MC.player.position().add(7, 3.7, 2.0);
        if ("materia-slash".equals(capture) || "materia-fluxo".equals(capture)) return MC.player.position().add(5.2, 3.2, 1.5);
        return MC.player.position().add(3.5, 2.5, -4.8);
    }

    private static void check(ServerPlayer player) {
        // Sample even in the ten-tick input wait. A batch of movement packets
        // can skip the apex on the integrated server, so sample the owner too.
        if (measuringPull) pullJumpPeak = Math.max(pullJumpPeak, player.getY()-pullFloor);
        if (++ticks < 65 || ticks < next || stage >= 16) return;
        require(ticks < 4100, "timeout on stage " + stage);
        StyleState style = StyleService.current(player);
        switch (stage) {
            case 0 -> {
                if (checkedDirectEntry) {
                    if (!checkedDirectExit) {
                        require(active(style, StyleMode.COMMON), "direct common entry completes its cinematic");
                        StyleService.toggle(player, StyleMode.COMMON);
                        checkedDirectExit = true;
                        next = ticks + 47;
                        return;
                    }
                    require(style == null, "common sheath returns to off");
                    StyleService.toggle(player, StyleMode.SIMPLE);
                    next = ticks + 41;
                    break;
                }
                origin = player.serverLevel();
                require(origin.getServer().getWorldData().worldGenSettingsLifecycle() == com.mojang.serialization.Lifecycle.stable(),
                        "the arena alone keeps the world out of experimental mode");
                require(!(MC.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen), "no experimental confirmation");
                StyleService.logout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
                origin.setDayTime(6000);
                player.setGameMode(GameType.SURVIVAL);
                player.removeAllEffects();
                player.setHealth(player.getMaxHealth());
                player.getFoodData().setFoodLevel(20);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.REGENERATION, -1, 7, false, false, false));
                player.setInvisible(false);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                for (int x = 216; x <= 225; x++) for (int z = -297; z <= -251; z++) {
                    origin.setBlockAndUpdate(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState());
                    for (int y = 100; y <= 104; y++) origin.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
                BlockPos ownFlame = new BlockPos(216, 100, -293);
                BlockPos outsideFlame = ownFlame.offset(1, 0, 0);
                origin.setBlockAndUpdate(ownFlame.below(), Blocks.NETHERRACK.defaultBlockState());
                origin.setBlockAndUpdate(outsideFlame.below(), Blocks.NETHERRACK.defaultBlockState());
                MatterTerrain.ignite(player, ownFlame);
                origin.setBlockAndUpdate(outsideFlame, Blocks.FIRE.defaultBlockState());
                require(origin.getBlockState(ownFlame).is(Blocks.FIRE), "owned fire is placed");
                float beforeFire = player.getHealth();
                player.setRemainingFireTicks(-1);
                player.invulnerableTime = 0;
                origin.getBlockState(ownFlame).entityInside(origin, ownFlame, player);
                require(player.getHealth() == beforeFire && player.getRemainingFireTicks() == -1, "owned fire neither damages nor ignites owner");
                origin.getBlockState(outsideFlame).entityInside(origin, outsideFlame, player);
                require(player.getRemainingFireTicks() > 0, "ordinary fire still ignites: " + player.getRemainingFireTicks());
                player.clearFire();
                player.invulnerableTime = 0;
                player.setHealth(beforeFire);
                origin.removeBlock(ownFlame, false);
                origin.removeBlock(outsideFlame, false);
                require(MatterTerrain.withinHistory(18000, true) && !MatterTerrain.withinHistory(18001, true)
                        && MatterTerrain.withinHistory(2000, false) && !MatterTerrain.withinHistory(2001, false),
                        "reconstruction history: 15 minutes own and 100 seconds world");
                origin.setBlockAndUpdate(WALL, Blocks.STONE.defaultBlockState());
                origin.setBlockAndUpdate(STONE, Blocks.STONE.defaultBlockState());
                origin.setBlockAndUpdate(CLUSTER, Blocks.STONE.defaultBlockState());
                origin.setBlockAndUpdate(FAR_STONE, Blocks.STONE.defaultBlockState());
                origin.setBlockAndUpdate(ORE, Blocks.DIAMOND_ORE.defaultBlockState());
                origin.setBlockAndUpdate(GRASS.below(), Blocks.DIRT.defaultBlockState());
                origin.setBlockAndUpdate(GRASS, Blocks.SHORT_GRASS.defaultBlockState());
                player.connection.teleport(START.x, START.y, START.z, 0, 0);
                require(player.gameMode.destroyBlock(STONE) && player.gameMode.destroyBlock(CLUSTER) && player.gameMode.destroyBlock(FAR_STONE)
                        && player.gameMode.destroyBlock(ORE) && player.gameMode.destroyBlock(GRASS), "break fixtures through the normal path");
                var kit = StyleWeapons.of(player);
                kit.clearContent();
                var first = new ItemStack(MatterItems.BLADE.get());
                var slots = player.inventoryMenu.slots.stream().filter(StyleWeaponSlot.class::isInstance)
                        .map(StyleWeaponSlot.class::cast).toList();
                player.inventoryMenu.setCarried(first);
                player.inventoryMenu.clicked(slots.get(0).index, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
                require(!StyleService.hasKit(player) && kit.visibleSlots() == 2, "single blade only reveals two slots");
                player.inventoryMenu.setCarried(new ItemStack(MatterItems.BLADE.get()));
                player.inventoryMenu.clicked(slots.get(1).index, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
                require(StyleService.hasKit(player) && kit.hasMatterPair(), "normal equip path enables the pair");
                var blade = kit.getItem(0);
                require(blade.getMaxDamage() == 1000 && Math.abs(SantoryuSkills.swordDamage(player, blade) - 8) < .01,
                        "blade attributes: durability " + blade.getMaxDamage() + ", damage " + SantoryuSkills.swordDamage(player, blade));
                if (SHEATH_ONLY) {
                    StyleService.toggle(player, StyleMode.SIMPLE);
                    next = ticks + 41;
                } else {
                    StyleService.toggle(player, StyleMode.COMMON);
                    checkedDirectEntry = true;
                    next = ticks + 120;
                    return;
                }
            }
            case 1 -> {
                require(active(style, StyleMode.SIMPLE), "simple path");
                require(!SantoryuSkills.stunned(player), "ready on simple");
                if (SHEATH_ONLY) {
                    StyleService.toggle(player, StyleMode.SIMPLE);
                    stage = 15;
                    next = ticks + 40;
                    return;
                }
                if (!simpleHookPressed) {
                    if (!wallStrikeStarted) {
                        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++)
                            origin.setBlockAndUpdate(STRIKE_WALL.offset(x, y, 0), Blocks.STONE.defaultBlockState());
                        aimAt(player, Vec3.atCenterOf(STRIKE_WALL));
                        MatterSkills.attack(player);
                        wallStrikeStarted = true;
                        next = ticks + 18;
                        return;
                    }
                    if (!wallReturned && ticks < next + 15) return;
                    require(wallReturned, "a hit against the stone immediately starts the shorter return");
                    for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++)
                        origin.removeBlock(STRIKE_WALL.offset(x, y, 0), false);
                    player.setYRot(0);
                    player.setXRot(0);
                    grappleStart = player.getZ();
                    pullFloor = player.getY();
                    measuringPull = true;
                    Vec3 acrossFloor = new Vec3(.40, 0, 0);
                    require(MatterGrapple.wouldDragOnGround(player, Vec3.ZERO, acrossFloor)
                                    && !MatterGrapple.wouldDragOnGround(player, Vec3.ZERO, acrossFloor.scale(.2)),
                            "only a substantial pull across supported ground warrants the hop");
                    BlockPos lip = BlockPos.containing(player.position().add(1.2, -.1, 0));
                    var previousFloor = origin.getBlockState(lip);
                    origin.removeBlock(lip, false);
                    require(!MatterGrapple.wouldDragOnGround(player, Vec3.ZERO, acrossFloor),
                            "a pull across a ledge does not add a hop over free space");
                    origin.setBlockAndUpdate(lip, previousFloor);
                    command(player, "reset");
                    origin.removeBlock(WALL, false);
                    origin.setBlockAndUpdate(LONG_HOOK, Blocks.STONE.defaultBlockState());
                    hold(4);
                    simpleHookPressed = true;
                    next = ticks + 5;
                    return;
                }
                if (!MatterSkills.busy(player) && ticks < next + 25) return;
                require(MatterSkills.busy(player) && holdSkill == 4, "hook beyond thirty blocks launches on key 4");
                StyleDefense.setHeld(player, true);
                require(StyleDefense.guarding(player), "the free right hand can raise guard while the left throws the hook");
                StyleDefense.setHeld(player, false);
                require(MatterSkillSpec.get(4, false).cooldownSeconds() == 0,
                        "hook has no cooldown while charges and energy still apply");
                hold(0);
                next = ticks + 10;
            }
            case 2 -> {
                if (!checkedPullJump) {
                    double height = player.getY() - pullFloor;
                    pullJumpPeak = Math.max(pullJumpPeak, height);
                    if ((pullJumpPeak < 2 || height >= pullJumpPeak - .025) && ticks < next + 45) return;
                    measuringPull = false;
                    System.out.println("FA-MATTER hook client peak " + localPeak + " server peak " + pullJumpPeak);
                    require(localPeak >= 2.75 && localPeak < 3.25, "client hook apex " + localPeak);
                    require(pullJumpPeak >= 2.75 && pullJumpPeak < 3.25,
                            "a grounded pull starts a three-block jump: " + pullJumpPeak);
                    System.out.println("FA-MATTER grounded hook lift " + pullJumpPeak);
                    checkedPullJump = true;
                }
                if (!startedDualHook) {
                    if (!verifyRelease(player, StyleMode.SIMPLE)) return;
                    origin.setBlockAndUpdate(SECOND_HOOK, Blocks.STONE.defaultBlockState());
                    aimAt(player, Vec3.atCenterOf(LONG_HOOK));
                    MatterSkills.input(player, 4, 0);
                    require(MatterSkills.busy(player), "Space allows a linked cast with the opposite arm");
                    aimAt(player, Vec3.atCenterOf(SECOND_HOOK));
                    MatterSkills.input(player, 4, 0);
                    require(!MatterSkills.canGuard(player), "two independent hook casts occupy both arms");
                    startedDualHook = true;
                    next = ticks + 10;
                    return;
                }
                long right = MatterSkills.chainStart(player, 0);
                long left = MatterSkills.chainStart(player, 1);
                if ((right < 0 || left < 0) && ticks < next + 20) return;
                require(right >= 0 && left >= 0, "both arms pinned at the same time");
                var rightLine = MatterSkills.chain(player, 0, right);
                var leftLine = MatterSkills.chain(player, 1, left);
                require(rightLine != null && leftLine != null && rightLine.end().distanceTo(leftLine.end()) > 2,
                        "each hook owns a different anchor");
                verifyChainRider(player, leftLine);
                checkedDualHook = true;
                MatterSkills.input(player, 0, MatterNetwork.RELEASE);
                releasePosition = null;
                origin.removeBlock(LONG_HOOK, false);
                origin.removeBlock(SECOND_HOOK, false);
                origin.setBlockAndUpdate(WALL, Blocks.STONE.defaultBlockState());
                var ready = player.getPersistentData().getLongArray("fightingarts_matter_ready");
                require(ready.length == 0 || ready[3] == 0, "the hook never records a cooldown");
                command(player, "reset");
                require(player.getPersistentData().getLongArray("fightingarts_matter_ready").length == 0,
                        "shared reset cleared persisted Matter cooldowns");
                player.connection.teleport(START.x, START.y, START.z, 0, 0);
                StyleService.toggle(player, StyleMode.COMMON);
                next = ticks + 89;
            }
            case 3 -> {
                require(active(style, StyleMode.COMMON), "simple to common upgrade");
                if (!commonHudQueued) {
                    command(player, "reset");
                    command(player, "awakening");
                    commonHudQueued = true;
                    hudAt = player.level().getGameTime();
                    capture = "materia-hud-cheio";
                    next = ticks + 21;
                    return;
                }
                if (!commonHookStarted) {
                    if (!sawHudFull && ticks < next + 32) return;
                    require(sawHudFull, "stores the stable panel with both meters full");
                    if (!checkedHighHook) {
                        if (!highHookStarted) {
                            command(player, "reset");
                            player.connection.teleport(START.x, START.y, START.z, 0, 0);
                            player.setDeltaMovement(Vec3.ZERO);
                            origin.setBlockAndUpdate(HIGH_HOOK, Blocks.STONE.defaultBlockState());
                            aimAt(player, Vec3.atCenterOf(HIGH_HOOK));
                            highHookStart = player.level().getGameTime();
                            MatterSkills.input(player, 4, 0);
                            require(MatterSkills.busy(player), "the elevated hook launches");
                            highHookStarted = true;
                            next = ticks + 12;
                            return;
                        }
                        if ((!highHookTethered || player.getY() < START.y + .65) && ticks < next + 24) return;
                        require(highHookTethered && !highHookJumped && player.getY() >= START.y + .65,
                                "the high hook lifts with tension and does not add a separate hop");
                        System.out.println("FA-MATTER high anchor lifts with tension only " + (player.getY() - START.y));
                        origin.removeBlock(HIGH_HOOK, false);
                        checkedHighHook = true;
                        next = ticks + 2;
                        return;
                    }
                    command(player, "reset");
                    player.connection.teleport(START.x, START.y, START.z, 0, 0);
                    player.setDeltaMovement(Vec3.ZERO);
                    grappleStart = player.getZ();
                    origin.removeBlock(WALL, false);
                    origin.setBlockAndUpdate(LONG_HOOK, Blocks.STONE.defaultBlockState());
                    aimAt(player, Vec3.atCenterOf(LONG_HOOK));
                    MatterSkills.input(player, 4, 0);
                    require(MatterSkills.busy(player) && SantoryuSkills.energy(player) == 185,
                            "common activates hook for 15 (energy=" + SantoryuSkills.energy(player)
                                    + ", position=" + player.position() + ", aim=" + player.getLookAngle() + ")");
                    var impact = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(player,
                            new net.neoforged.neoforge.common.damagesource.DamageContainer(player.damageSources().generic(), 10));
                    NeoForge.EVENT_BUS.post(impact);
                    require(Math.abs(impact.getAmount() - 6.5f) < .001, "the open grapple reduces incoming damage by 35 percent");
                    commonHookStarted = true;
                    hookAt = player.level().getGameTime();
                    capture = "materia-gancho";
                    next = ticks + 7;
                    return;
                }
                if (ordinaryComboStart == 0 && !resetAfterCommonHook) {
                    if (!sawHookFrame && ticks < next + 40) return;
                    require(sawHookFrame, "captures the pinned left hook from both perspectives");
                    if (!commonTethered && ticks < next + 30) return;
                    require(commonTethered, "normal rope engages before the slingshot");
                    if (slingshotTaps < 3) {
                        require(liveSlingshot == null, "a single reel press cannot start a slingshot");
                        int action = slingshotTaps == 1 ? org.lwjgl.glfw.GLFW.GLFW_RELEASE : org.lwjgl.glfw.GLFW.GLFW_PRESS;
                        MC.execute(() -> {
                            int sprint = MC.options.keySprint.getDefaultKey().getValue();
                            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.InputEvent.Key(sprint, 0, action, 0));
                        });
                        slingshotTaps++;
                        next = ticks + 1;
                        return;
                    }
                    if (liveSlingshot == null && ticks < next + 10) return;
                    require(liveSlingshot != null && liveSlingshot.arms() == 2, "double reel press starts a live slingshot");
                    if (player.level().getGameTime() - liveSlingshot.start() < 5) return;
                    if (!verifyRelease(player, StyleMode.COMMON)) return;
                    require(slingSpeedBeforeRelease >= .78
                                    && clientReleaseVelocity.dot(liveSlingshot.direction()) > slingSpeedBeforeRelease + .15,
                            "the timed slingshot release keeps strong forward momentum: " + clientReleaseVelocity);
                    origin.removeBlock(LONG_HOOK, false);
                    origin.setBlockAndUpdate(WALL, Blocks.STONE.defaultBlockState());
                    player.connection.teleport(START.x, START.y, START.z, 0, 0);
                    player.setDeltaMovement(Vec3.ZERO);
                    MC.execute(() -> {
                        if (MC.player != null) MC.player.setDeltaMovement(Vec3.ZERO);
                    });
                    resetAfterCommonHook = true;
                    next = ticks + 6;
                    return;
                }
                if (ordinaryComboStart == 0) {
                    target = target(player, 4.5);
                    health = target.getHealth();
                    ordinaryComboStart = player.level().getGameTime();
                    player.attack(target);
                    require(StyleService.current(player).combo() == 1 && target.getHealth() == health,
                            "normal hit enters windup before the blade launches");
                    MatterSkills.attack(player);
                    require(StyleService.current(player).combo() == 1, "a duplicate attack cannot interrupt a flight");
                    next = ticks + MatterAnimationTiming.HIT_RELEASE_TICK + MatterAnimationTiming.HIT_FLIGHT_TICKS;
                    return;
                }
                if (basicThrow < 3) {
                    if (basicThrow == 1) require(target.getHealth() <= health - 8
                                    && StyleService.current(player).comboStart() == ordinaryComboStart,
                            "the thrown first blade damages the target once");
                    target.discard();
                    target = target(player, 4.5);
                    player.attack(target);
                    require(StyleService.current(player).combo() == ++basicThrow, "ordinary combo plays the next hand");
                    next = ticks + MatterAnimationTiming.HIT_RELEASE_TICK + MatterAnimationTiming.HIT_FLIGHT_TICKS;
                    return;
                }
                if (!pullChecked) {
                    if (MatterSkills.busy(player)) return;
                    target.discard();
                    target = target(player, 4.5);
                    command(player, "reset");
                    MatterSkills.input(player, 2, 0);
                    require(MatterSkills.busy(player), "skill 2 starts the right-hand throw");
                    pullChecked = true;
                    next = ticks + 30;
                    return;
                }
                target.discard();
                target = target(player, 4.5);
                health = target.getHealth();
                command(player, "reset");
                MatterSkills.input(player, 1, 0);
                require(SantoryuSkills.energy(player) == 155, "skill 1 charges 45 exactly once");
                MatterSkills.input(player, 1, 0);
                require(SantoryuSkills.energy(player) == 155, "duplicate skill rejected");
                next = ticks + 34;
            }
            case 4 -> {
                if (!spinStarted) {
                    require(target.getHealth() <= health - 30 && target.getRemainingFireTicks() > 0, "clash burns and hits");
                    target.discard();
                    command(player, "reset");
                    hold(3);
                    capture = "materia-giro";
                    spinStarted = true;
                    next = ticks + 28;
                    spinReadyBy = ticks + 68;
                    return;
                }
                if (spinTargetAt == 0) {
                    if (SantoryuSkills.energy(player) >= 170 && ticks < spinReadyBy) return;
                    require(MatterSkills.busy(player) && SantoryuSkills.energy(player) < 170,
                            "holding 3 spends a second charge before hitting any target, energy=" + SantoryuSkills.energy(player));
                    target = target(player, 3.5);
                    spinTargetAt = ticks;
                    next = ticks + 18;
                    return;
                }
                require(orbQueued || sawSpin && target.getHealth() <= 188,
                        "held skill 3 renders and deals at least 12 damage, health=" + target.getHealth());
                hold(0);
                if (MatterSkills.busy(player)) return;
                if (!orbQueued) {
                    target.discard();
                    command(player, "awakening");
                    MatterSkills.input(player, MatterNetwork.VARIANT, 0);
                    orbQueued = true;
                    hudAt = player.level().getGameTime();
                    capture = "materia-orbe-ligada";
                    next = ticks + 22;
                    return;
                }
                if (!sawOrb && ticks < next + 25) return;
                require(sawOrb, "stores the active white orb while remaining in common mode");
                awakeningVictim = target(player, -6);
                require(SantoryuSkills.energy(player) > 0, "Matter test starts with stored energy");
                StyleService.toggle(player, StyleMode.AWAKENED);
                require(SantoryuSkills.energy(player) == 0, "Matter empties energy at awakening start");
                awakeningStarted = player.level().getGameTime();
                next = ticks + 335;
            }
            case 5 -> {
                if (!whiteBladesQueued) {
                    whiteBladesQueued = true;
                    capture = "materia-laminas-fp";
                    next = ticks + 9;
                    return;
                }
                if (!sawWhiteBladesFp && ticks < next + 20) return;
                require(sawWhiteBladesFp, "the Matter cutting edges are visible in first person");
                if (!testedMatterCombo) {
                    if (matterComboSecond == null) {
                        require(active(style, StyleMode.AWAKENED) && MatterSkills.matter(player), "Matter awakening selected");
                        require(awakeningVictim.getHealth() < 200, "Matter wing opening sends a damaging wave");
                        awakeningVictim.discard();
                        player.connection.teleport(START.x, START.y, START.z, 0, 0);
                        command(player, "reset");
                        SantoryuSkills.spendEnergy(player, 120);
                        int before = SantoryuSkills.energy(player);
                        var mob = EntityType.ZOMBIE.create(origin);
                        require(mob != null, "energy fixture spawns a monster");
                        mob.setNoAi(true);
                        mob.setPos(player.position().add(2, 0, 0));
                        origin.addFreshEntity(mob);
                        mob.hurt(player.damageSources().playerAttack(player), 3);
                        require(mob.getHealth() < mob.getMaxHealth() && SantoryuSkills.energy(player) == before,
                                "a Matter hit grants no energy");
                        mob.invulnerableTime = 0;
                        mob.hurt(player.damageSources().playerAttack(player), 100);
                        require(!mob.isAlive() && SantoryuSkills.energy(player) == before,
                                "a Matter kill grants no energy");
                        System.out.println("FA-MATTER hit and kill leave Matter energy at " + before);
                        mob.discard();
                        target = target(player, 2.65);
                        ((net.minecraft.world.entity.Mob)target).setNoAi(false);
                        target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                        matterComboSecond = target(player, 4.5);
                        testedThrowStart = player.level().getGameTime();
                        player.attack(target);
                        next = ticks + 11;
                        return;
                    }
                    if (ticks == next) {
                        require(target.getHealth() == 184 && matterComboSecond.getHealth() == 200,
                                "a Matter throw deals double damage to a single target");
                        var slow = target.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
                        require(slow != null && slow.getAmplifier() == 0 && slow.getDuration() <= 20
                                        && target.getZ() > START.z + 3,
                                "a Matter hit applies a single second of Slowness and strong knockback");
                    }
                    // The client confirms this specific throw with the server's original
                    // arrival tick. Allow packet transit as in the wall test.
                    if (!matterMobReturned && ticks < next + 15) return;
                    require(matterMobReturned, "the Matter sword recalls immediately on the mob it hits");
                    target.discard();
                    matterComboSecond.discard();
                    testedMatterCombo = true;
                }
                if (!preparingRebuild) {
                    require(active(style, StyleMode.AWAKENED) && MatterSkills.matter(player), "Matter awakening selected");
                    require(style.phaseStart() - awakeningStarted == 330, "Matter cinematic lasts 15.5s plus exactly 1s");
                    require(style.awakeningEndsAt() - style.phaseStart() == 3000, "Matter lasts 150s");
                    MatterSkills.input(player, MatterNetwork.FLIGHT, 0);
                    require(player.getAbilities().flying, "temporary flight granted");
                    MatterSkills.input(player, MatterNetwork.FLIGHT, 0);
                    require(!player.getAbilities().mayfly && !player.getAbilities().flying, "flight restores survival permissions");
                    MatterSkills.input(player, MatterNetwork.FLIGHT, 0);
                    require(!player.getAbilities().mayfly, "flight cooldown prevents an immediate restart");
                    command(player, "reset");
                    player.setOnGround(false);
                    MatterSkills.input(player, 5, 0);
                    require(SantoryuSkills.energy(player) == 200 && !MatterSkills.busy(player), "rebuild rejects an airborne cast");
                    player.setOnGround(true);
                    hold(4);
                    capture = "materia-previa";
                    preparingRebuild = true;
                    previewDeadline = ticks + 62;
                    return;
                }
                if (!releasedRebuild) {
                    if (!sawPreviewFrame && ticks < previewDeadline) return;
                    require(sawPreview && sawPreviewFrame && origin.getBlockState(STONE).isAir()
                            && origin.getBlockState(FAR_STONE).isAir(), "held 4 previews just the recoverable blocks without restoring terrain: " + previewReceived
                            + ", floor=" + origin.getBlockState(GRASS.below()));
                    if (!sawEyeShut) {
                        capture = "materia-olho-fechado";
                        return;
                    }
                    hold(0);
                    releasedRebuild = true;
                    return;
                }
                if (!MatterSkills.busy(player)) return;
                next = ticks + 1;
            }
            case 6 -> {
                boolean near = origin.getBlockState(STONE).is(Blocks.STONE);
                boolean far = origin.getBlockState(FAR_STONE).is(Blocks.STONE);
                if (near != far) sawRebuildWave = true;
                require(near == origin.getBlockState(CLUSTER).is(Blocks.STONE), "adjacent blocks restore in the same tick");
                if (MatterSkills.busy(player)) return;
                require(sawRebuildWave && origin.getBlockState(STONE).is(Blocks.STONE)
                        && origin.getBlockState(FAR_STONE).is(Blocks.STONE) && origin.getBlockState(GRASS).is(Blocks.SHORT_GRASS),
                        "reconstruction restores separate branches at their respective arrivals");
                require(origin.getBlockState(ORE).isAir(), "diamond ore excluded");
                if (!paintedQueued) {
                    paintedQueued = true;
                    capture = "materia-reconstrucao-branca";
                    next = ticks + 8;
                    return;
                }
                if (!sawPaintClear && ticks < next + 120) return;
                require(sawPainted && sawPaintFade && sawPaintClear, "captures the coating before, during and after the fade");
                if (!recallPrepared) {
                    SantoryuSkills.spendEnergy(player, Math.max(0, SantoryuSkills.energy(player) - 50));
                    capture = "materia-f5";
                    recallPrepared = true;
                    next = ticks + 8;
                    return;
                }
                if ((!sawF5 || !sawFaceEyes) && ticks < next + 520) return;
                require(sawF5 && sawFaceEyes, "awakened wings and eyes captured in third person");
                if (!markPlaced) {
                    command(player, "reset");
                    origin.setBlockAndUpdate(WALL, Blocks.STONE.defaultBlockState());
                    player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(WALL));
                    recallPoint = MatterRecall.aim(player);
                    require(recallPoint != null && recallPoint.distanceTo(player.position()) > 5, "mark can select a remote supported block");
                    MatterSkills.input(player, 6, 0);
                    require(SantoryuSkills.energy(player) == 125, "mark costs 75");
                    markPlaced = true;
                    capture = "materia-marca";
                    next = ticks + 9;
                    return;
                }
                if (!sawMarkedFrame && ticks < next + 15) return;
                require(sawMarkedFrame && sawPrivateMark, "private marker captured before the triggering hit");
                var attacker = target(player, 2.5);
                player.invulnerableTime = 0;
                float hp = player.getHealth();
                var arrow = new net.minecraft.world.entity.projectile.Arrow(origin, attacker,
                        new ItemStack(net.minecraft.world.item.Items.ARROW), null);
                arrow.setPos(player.getX(), player.getEyeY() - .23, player.getZ() + 1.6);
                arrow.setDeltaMovement(0, 0, -1.25);
                origin.addFreshEntity(arrow);
                recallArrow = arrow;
                recallHp = hp;
                attacker.discard();
                next = ticks + MatterRecall.DEPARTURE + MatterRecall.ARRIVAL + 4;
            }
            case 7 -> {
                if (!aimStarted) {
                    require(player.position().distanceToSqr(recallPoint) < .08 && player.getHealth() >= recallHp,
                            "recall ignores the incoming arrow and moves to the selected remote mark");
                    require(recallArrow.isAlive() && recallArrow.getZ() < START.z - .4, "the arrow keeps flying through the departure");
                    recallArrow.discard();
                    require(dissolveAt == reformAt, "departure and arrival start on the same tick");
                    player.connection.teleport(START.x, START.y, START.z, 0, 0);
                    command(player, "reset");
                    target = EntityType.CREEPER.create(player.level());
                    ((net.minecraft.world.entity.Mob)target).setNoAi(true);
                    target.moveTo(player.getX(), player.getY(), player.getZ() + 4.5, 0, 0);
                    player.serverLevel().addFreshEntity(target);
                    domainTarget = target.getUUID();
                    aimedEntity = target.getId();
                    returnPosition = player.position();
                    aimStarted = true;
                    aimAt = ticks;
                    next = ticks + 10;
                    return;
                }
                if (!sawAim && ticks - aimAt < 55) return;
                require(sawAim, "holding 7 marks the live target before casting, " + aimState);
                hold(0);
                if (!MatterDomain.restricted(player)) return;
                next = ticks + 42;
            }
            case 8 -> {
                require(MatterDomain.isArena(player.level()) && player.getAbilities().flying,
                        "existing save loads a distinct arena with flight");
                if (player.serverLevel().getEntity(domainTarget) == null && ticks < next + 100) return;
                require(player.serverLevel().getEntity(domainTarget) != null, "selected living mob enters domain");
                require(SantoryuSkills.energy(player) == 0, "domain locks energy");
                var effects = MatterDomainEffects.harmful();
                require(effects.size() >= 12 && effects.contains(net.minecraft.world.effect.MobEffects.DARKNESS),
                        "world panel offers the vanilla negative effects");
                var subject = (net.minecraft.world.entity.monster.Creeper)player.serverLevel().getEntity(domainTarget);
                require(MatterDomain.heldTarget(subject), "domain targets are unable to act");
                subject.ignite();
                require(!subject.isIgnited(), "a domain target creeper cannot ignite");
                var arrow = new net.minecraft.world.entity.projectile.Arrow(player.serverLevel(), subject,
                        new ItemStack(net.minecraft.world.item.Items.ARROW), null);
                require(!player.serverLevel().addFreshEntity(arrow), "the arena prevents held mobs from firing");
                var jump = new net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderEntity(subject, 10, 6, 10);
                require(NeoForge.EVENT_BUS.post(jump).isCanceled(), "the arena prevents Enderman or Shulker teleport events");
                Vec3 panel = subject.position().add(0, subject.getBbHeight() + .88, 0);
                MC.execute(() -> {
                    lookAt(panel);
                    // A mob has no inventory. Feed visible fixture items only to review the inventory layout.
                    var demo = new java.util.ArrayList<ItemStack>(java.util.Collections.nCopies(MatterDomainEffects.INVENTORY_SLOTS, ItemStack.EMPTY));
                    demo.set(0, new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
                    demo.set(1, new ItemStack(net.minecraft.world.item.Items.TORCH, 24));
                    demo.set(8, new ItemStack(net.minecraft.world.item.Items.AMETHYST_SHARD, 8));
                    demo.set(36, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
                    demo.set(39, new ItemStack(net.minecraft.world.item.Items.IRON_BOOTS));
                    itemReceiverForReview(demo);
                    capture = "materia-dominio-inventario";
                });
                next = ticks + 30;
            }
            case 9 -> {
                if ((!sawDark || actualDomainItems == null || !actualDomainItems.used()) && ticks < next + 40) return;
                require(sawDark, "the world panel rendered above the target");
                require(actualDomainItems != null && actualDomainItems.used(),
                        "clicking the chosen effect closes the domain without a second press");
                next = ticks + 48;
            }
            case 10 -> {
                if (angelStarted) {
                    if (!testedAngelPreparation) {
                        require(player.getAbilities().flying && player.getY() >= angelOrigin.y + 9.7,
                                "angel starts after the charge lifts the caster: y=" + player.getY()
                                + " initialY=" + angelOrigin.y + " flying=" + player.getAbilities().flying);
                        MatterSkills.input(player, MatterNetwork.VARIANT, 0);
                        target.setPos(player.getX(), player.getY(), player.getZ() + 4);
                        capture = "materia-anjo";
                        testedAngelPreparation = true;
                        next = ticks + 45;
                        return;
                    }
                    if ((!sawAngel || !sawAngelEyes) && ticks < angelTick + 212) return;
                    require(sawAngel && sawAngelEyes, "wide and close views of the glowing angel");
                    require(target.getHealth() == 200, "R silences periodic nearby lightning in angel form");
                    target.discard();
                    if (Float.isFinite(cloudHeight)) {
                        player.connection.teleport(angelOrigin.x, cloudHeight - 1.55, angelOrigin.z, 0, 0);
                        capture = "materia-anjo-nuvens";
                    }
                    next = angelTick + 325;
                } else {
                require(player.serverLevel() == origin && player.position().distanceToSqr(returnPosition) < .2,
                        "domain restores player and original position");
                require(!player.getAbilities().mayfly && !MatterDomain.restricted(player), "domain restores movement permissions");
                if (!secondDomain) {
                    require(origin.getEntity(domainTarget) instanceof LivingEntity victim
                            && victim.hasEffect(MatterDomainEffects.harmful().getFirst()), "camera click applies the panel effect on return; returned target=" + origin.getEntity(domainTarget));
                    var victim = (LivingEntity)origin.getEntity(domainTarget);
                    require(victim.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION),
                            "the returned target receives nausea in addition to the selected effect");
                    origin.getEntity(domainTarget).discard();
                    command(player, "reset");
                    target = target(player, 4.5);
                    MatterDomain.open(player, target);
                    secondDomain = true;
                    secondDomainAt = player.level().getGameTime();
                    next = ticks + 645;
                    return;
                }
                require(origin.getGameTime() - secondDomainAt >= 600, "open domain expires and returns the player after 30 seconds");
                if (origin.getEntity(target.getUUID()) != null) origin.getEntity(target.getUUID()).discard();
                command(player, "reset");
                MatterSkills.input(player, 4, 0);
                require(MatterSkills.holdsAwakening(player) && SantoryuSkills.energy(player) == 0, "angel consumes entire meter");
                require(!player.getAbilities().flying, "angel charge precedes the form and its flight");
                target = target(player, 4);
                StyleService.toggle(player, StyleMode.COMMON);
                require(active(StyleService.current(player), StyleMode.AWAKENED), "angel locks mode exit");
                angelOrigin = player.position();
                capture = "materia-anjo-preparo";
                angelTick = ticks;
                angelStarted = true;
                next = ticks + 127;
                return;
                }
            }
            case 11 -> {
                require(active(style, StyleMode.COMMON) && !MatterSkills.matter(player), "angel ends in common automatically");
                require(!player.getAbilities().mayfly, "angel flight revoked");
                if (!angelReturned) {
                    player.connection.teleport(angelOrigin.x, angelOrigin.y, angelOrigin.z, 0, 0);
                    player.resetFallDistance();
                    angelReturned = true;
                    next = ticks + 7;
                    return;
                }
                command(player, "awakening");
                if (!player.onGround()) return;
                awakeningVictim = target(player, -6);
                StyleService.toggle(player, StyleMode.AWAKENED);
                awakeningStarted = player.level().getGameTime();
                next = ticks + 130;
            }
            case 12 -> {
                require(active(style, StyleMode.AWAKENED) && !MatterSkills.matter(player), "R resets to ordinary awakening");
                require(style.phaseStart() - awakeningStarted == 124, "Corta-Tudo cinematic lasts 4.75s plus 1.45s");
                require(style.awakeningEndsAt() - style.phaseStart() == 6000, "ordinary awakening lasts five minutes");
                if (!straightStarted) {
                    if (!cutEyesQueued) {
                        cutEyesQueued = true;
                        capture = firstEyeView("corta", MC.level.getGameTime());
                        next = ticks + 8;
                        return;
                    }
                    if (!sawCutEyes && ticks < next + 520) return;
                    require(sawCutEyes, "Corta-Tudo eyes captured during active play");
                    // Exercise the same real key path as the first spin. Starting on
                    // the server as well races the held-key packet on slower frames.
                    if (!spinRequested) {
                        require(awakeningVictim.getHealth() < 200, "Corta-Tudo catches the blades and sends a damaging wave");
                        awakeningVictim.discard();
                        command(player, "reset");
                        hold(3);
                        spinRequested = true;
                        next = ticks + 1;
                        return;
                    }
                    if (!MatterSkills.busy(player) && ticks < next + 25) return;
                    require(MatterSkills.busy(player), "Corta-Tudo starts the spin");
                    straightStarted = true;
                    next = ticks + 35;
                    return;
                }
                if ((!sawStraight || !sawStraightFrame || !sawStraightPair) && MatterSkills.busy(player)) return;
                require(sawStraight && sawStraightFrame && sawStraightPair, "one pulse emits two straight slashes in opposite directions");
                hold(0);
                if (MatterSkills.busy(player)) return;
                if (!slashPrepared) {
                    command(player, "reset");
                    player.connection.teleport(START.x, START.y, START.z, 0, 0);
                    origin.setBlockAndUpdate(WALL, Blocks.STONE.defaultBlockState());
                    MatterSkills.input(player, 4, 0);
                    require(MatterSkills.busy(player) && SantoryuSkills.energy(player) == 185, "Corta-Tudo activates hook for 15");
                    MatterSkills.input(player, 0, MatterNetwork.RELEASE);
                    slashPrepared = true;
                    next = ticks + 10;
                    return;
                }
                if (!slingStarted) {
                    command(player, "reset");
                    target = target(player, 4.4);
                    ((net.minecraft.world.entity.Mob)target).setNoAi(false);
                    target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                    slingStart = player.position();
                    MatterSkills.input(player, 1, 0);
                    slingStarted = true;
                    slingTick = ticks;
                    next = ticks + 25;
                    return;
                }
                slingPeak = Math.max(slingPeak, target.getY() - slingStart.y);
                slingVelocity = Math.max(slingVelocity, target.getDeltaMovement().y);
                slingAdvance = Math.max(slingAdvance, target.getZ() - slingStart.z);
                sawSlingThrow = slingPeak > .55 && slingAdvance > 4.65 || slingVelocity > .65;
                if (MatterSkills.busy(player) && ticks < slingTick + 70) return;
                require(sawSlingBack && sawSlingThrow, "awakened blade recoil and launch; back=" + sawSlingBack
                        + ", height=" + slingPeak + ", forward=" + slingAdvance + ", speedY=" + slingVelocity
                        + ", health=" + target.getHealth());
                target.discard();
                command(player, "reset");
                target = target(player, 4.5);
                player.setYRot(0);
                player.setXRot(0);
                lastDiagonalSlashEnd = Double.NEGATIVE_INFINITY;
                for (BlockPos pos : BlockPos.betweenClosed(WALL.offset(-4, -1, -6), WALL.offset(4, 3, 0)))
                    if (!origin.getBlockState(pos).isAir()) origin.removeBlock(pos, false);
                for (int depth = 0; depth <= 10; depth++)
                    origin.setBlockAndUpdate(WALL.offset(0, 0, depth), Blocks.STONE.defaultBlockState());
                capture = "materia-slash";
                MatterSkills.input(player, 5, 0);
                require(SantoryuSkills.energy(player) == 165, "diagonal costs 35");
                next = ticks + 25;
            }
            case 13 -> {
                if (!cutRecallStarted) {
                    if (elevatedPullStart == null) {
                        if (MatterSkills.busy(player) || lastDiagonalSlashEnd < WALL.getZ() + 9.9 && ticks < next + 20) return;
                        require(target.getHealth() <= 184 && origin.getBlockState(WALL).isAir(),
                                "the diagonal damages a target and cuts into the wall: " + target.getHealth());
                        for (int depth = 0; depth < 10; depth++)
                            require(origin.getBlockState(WALL.offset(0, 0, depth)).isAir(), "the slash cuts wall layer " + depth);
                        require(origin.getBlockState(WALL.offset(0, 0, 10)).is(Blocks.STONE)
                                        && Math.abs(lastDiagonalSlashEnd - (WALL.getZ() + 10)) < .11,
                                "the slash remains visible through ten blocks and stops at the eleventh: " + lastDiagonalSlashEnd);
                        System.out.println("FA-MATTER diagonal slash reached the end of ten layers at " + lastDiagonalSlashEnd);
                        origin.removeBlock(WALL.offset(0, 0, 10), false);
                        target.discard();
                        target = target(player, 5);
                        ((net.minecraft.world.entity.Mob)target).setNoAi(false);
                        target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                        elevatedPullStart = target.position().add(0, 2, 0);
                        elevatedPullLedge = BlockPos.containing(elevatedPullStart.add(0, -.1, 0));
                        origin.setBlockAndUpdate(elevatedPullLedge, Blocks.STONE.defaultBlockState());
                        target.setPos(elevatedPullStart);
                        aimAt(player, target.getBoundingBox().getCenter());
                        command(player, "reset");
                        MatterSkills.input(player, 2, target.getId());
                        require(MatterSkills.busy(player), "Corta-Tudo locks onto a mob on a higher ledge");
                        next = ticks + 27;
                        return;
                    }
                    require(target.getHealth() < 200 && target.getZ() < elevatedPullStart.z - 1
                                    && target.getY() < elevatedPullStart.y - .25,
                            "the Corta-Tudo pull draws the elevated target off the ledge: " + target.position()
                                    + " health=" + target.getHealth());
                    System.out.println("FA-MATTER elevated Corta-Tudo pull " + target.position().subtract(elevatedPullStart));
                    origin.removeBlock(elevatedPullLedge, false);
                    player.setXRot(0);
                    target.discard();
                    target = target(player, 3);
                    stunDummy = target(player, -3);
                    ((net.minecraft.world.entity.Mob)stunDummy).setNoAi(false);
                    stunDummy.setPos(stunDummy.position().add(0, 3, 0));
                    stunStart = stunDummy.position();
                    SantoryuSkills.stunWithMomentum(stunDummy, 30);
                    stunDummy.setDeltaMovement(.16, 0, 0);
                    command(player, "reset");
                    origin.setBlockAndUpdate(WALL, Blocks.STONE.defaultBlockState());
                    cutRecallOrigin = player.position();
                    aimAt(player, Vec3.atCenterOf(WALL));
                    Vec3 mark = MatterRecall.aim(player);
                    require(mark != null, "Corta-Tudo acquires a safe recall mark");
                    MatterSkills.input(player, 6, 0);
                    require(SantoryuSkills.energy(player) == 125, "the Corta-Tudo mark spends the same 75 energy as Matter");
                    player.invulnerableTime = 0;
                    float before = player.getHealth();
                    player.hurt(player.damageSources().mobAttack(target), 7);
                    require(player.position().distanceToSqr(mark) < .09 && player.getHealth() == before,
                            "the next attack activates the Corta-Tudo recall and spares its user");
                    cutRecallStarted = true;
                    next = ticks + 17;
                    return;
                }
                require(stunDummy.getY() < stunStart.y - 1 && stunDummy.position().subtract(stunStart).horizontalDistance() > .15,
                        "a Matter-stunned target retains gravity and horizontal momentum");
                stunDummy.discard();
                player.connection.teleport(cutRecallOrigin.x, cutRecallOrigin.y, cutRecallOrigin.z, 0, 0);
                origin.removeBlock(WALL, false);
                next = ticks + 12;
            }
            case 14 -> {
                if (!crossStarted) {
                    target.discard();
                    command(player, "reset");
                    crossOrigin = player.position();
                    MatterSkills.input(player, 7, 0);
                    require(SantoryuSkills.energy(player) == 125, "crossed throw consumes 75");
                    crossStarted = true;
                    crossTick = ticks;
                    crossAt = player.level().getGameTime();
                    capture = "materia-cruzado-voo";
                    return;
                }
                if (ticks < crossTick + 7) {
                    require(firstGroundCut == null, "no lightning during crossed outward flight");
                    return;
                }
                if (ticks < crossTick + 27) return;
                require(firstGroundCut != null && Math.abs(firstGroundCut.z - crossOrigin.z - 5) < .08,
                        "lightning starts five blocks ahead of the crossed launch: " + firstGroundCut);
                StyleService.toggle(player, StyleMode.COMMON);
                next = ticks + 60;
            }
            case 15 -> {
                require(style == null, "client path leaves attack mode");
                if (!idleQueued) {
                    capture = "materia-embainhada";
                    idleQueued = true;
                    next = ticks + 32;
                    return;
                }
                require(sawEmbainhada, "four sheath views captured after leaving attack mode");
                next = ticks + 32;
                MC.execute(() -> {
                    MC.options.setCameraType(CameraType.FIRST_PERSON);
                    stage = 16;
                });
                return;
            }
            default -> throw new IllegalStateException("unknown stage " + stage);
        }
        System.out.println("FA-MATTER stage " + stage + " passed");
        stage++;
    }

    private static boolean verifyRelease(ServerPlayer player, StyleMode mode) {
        if (releasePosition == null) {
            if (player.getZ() <= grappleStart + .85 && ticks < next + 35) return false;
            require(player.getZ() > grappleStart + .85 && MatterSkills.busy(player) && !player.isNoGravity(),
                    mode + " hook moves with gravity toward the wall: " + player.position());
            releasePosition = player.position();
            releaseRequestedAt = ticks;
            if (mode == StyleMode.COMMON && liveSlingshot != null) jumpWhenCharged = true;
            else jumpKeyTicks = 2;
            return false;
        }
        // Wait for both components of the controlling client's release to reach the server.
        if ((MatterSkills.busy(player) || player.getY() <= releasePosition.y + .23
                || player.getZ() <= releasePosition.z + .12) && ticks < releaseRequestedAt + 13) return false;
        require(!MatterSkills.busy(player) && player.getY() > releasePosition.y + .23,
                mode + " space releases the hook with jump height: " + player.position());
        require(player.getZ() > releasePosition.z + .12,
                mode + " space preserves horizontal momentum: " + player.position().subtract(releasePosition)
                        + " client velocity " + clientReleaseVelocity);
        float fall = 32;
        double vanillaSafeFall = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SAFE_FALL_DISTANCE);
        var landing = new net.neoforged.neoforge.event.entity.living.LivingFallEvent(player, fall, 1);
        NeoForge.EVENT_BUS.post(landing);
        double forgiven = fall - landing.getDistance();
        require(forgiven == 0 || Math.abs(forgiven - Math.max(0, 25 - vanillaSafeFall)) < .001
                        || mode == StyleMode.COMMON && Math.abs(forgiven - Math.max(0, 30 - vanillaSafeFall)) < .001,
                "the first landing only uses a valid safe distance");
        var ordinary = new net.neoforged.neoforge.event.entity.living.LivingFallEvent(player, fall, 1);
        NeoForge.EVENT_BUS.post(ordinary);
        require(ordinary.getDistance() == fall, "the next fall has the usual safe distance");
        System.out.println("FA-MATTER " + mode + " release landing forgiven distance: " + forgiven);
        System.out.println("FA-MATTER " + mode + " release displacement " + player.position().subtract(releasePosition)
                + " client velocity " + clientReleaseVelocity);
        return true;
    }

    private static void aimAt(net.minecraft.world.entity.player.Player player, Vec3 worldPoint) {
        Vec3 heading = worldPoint.subtract(player.getEyePosition());
        player.setYRot((float)Math.toDegrees(Math.atan2(-heading.x, heading.z)));
        player.setXRot((float)-Math.toDegrees(Math.atan2(heading.y, heading.horizontalDistance())));
    }

    private static void verifyChainRider(ServerPlayer owner, MatterGrapple.Chain line) {
        var passenger = net.neoforged.neoforge.common.util.FakePlayerFactory.get(owner.serverLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("c7cd7c7b-fa88-4449-8137-ce2e998c8004"), "ChainFixture"));
        Vec3 hand = line.point(.52);
        Vec3 feet = line.feet(passenger, .52).add(1.10, 0, 0);
        passenger.setPos(feet.x, feet.y, feet.z);
        passenger.setHealth(passenger.getMaxHealth());
        aimAt(passenger, hand);
        MatterChainRide.grab(passenger, owner.getId() << 1 | 1);
        require(MatterChainRide.riding(passenger), "a player without Matéria can grab the owner's chain from below");
        Vec3 onRope = line.feet(passenger, .52);
        passenger.setPos(onRope.x, onRope.y, onRope.z);
        aimAt(passenger, line.end());
        MatterChainRide.tick(new PlayerTickEvent.Post(passenger));
        Vec3 stationary = passenger.getDeltaMovement();
        MatterChainRide.input(passenger, MatterGrapple.RIDE_FORWARD);
        MatterChainRide.tick(new PlayerTickEvent.Post(passenger));
        require(passenger.getDeltaMovement().subtract(stationary).dot(line.end().subtract(line.start()).normalize()) > .08,
                "forward input advances the rider along the chain");
        MatterChainRide.input(passenger, MatterGrapple.RIDE_JUMP_KEY);
        require(!MatterChainRide.riding(passenger) && Math.abs(passenger.getDeltaMovement().y - MatterGrapple.RIDE_JUMP) < .0001,
                "Space detaches a rider and launches it upward");
        double height = 0;
        for (double up = passenger.getDeltaMovement().y; up > 0; up = (up - .08) * .98) height += up;
        require(height >= 4 && height < 4.2, "the rider jump clears four blocks: " + height);
        Vec3 fast = new Vec3(2.4, .3, -1.6);
        Vec3 jump = MatterGrapple.jump(fast, .42);
        require(jump.x == fast.x && jump.z == fast.z && jump.y > fast.y,
                "Space preserves the whole horizontal velocity at high swing speeds");
        double releaseHeight = 0;
        for (double up = jump.y; up > 0; up = (up - .08) * .98) releaseHeight += up;
        require(releaseHeight >= 2 && releaseHeight < 2.04, "releasing the grapple clears two blocks: " + releaseHeight);
        require(MatterGrapple.jump(new Vec3(0, .8, 0), .42).y == .8,
                "releasing the grapple preserves stronger upward momentum");
        Vec3 highLaunch = new Vec3(2.1, .9, 0);
        require(MatterGrapple.safeReleaseFall(new Vec3(1.24, -3, 0), highLaunch, true) == 0,
                "vertical speed alone never grants protection");
        require(MatterGrapple.safeReleaseFall(new Vec3(1.25, 0, 0), highLaunch, false) == 25
                        && MatterGrapple.safeReleaseFall(fast, jump, true) == 25,
                "fast releases and low slingshots get 25 blocks");
        require(MatterGrapple.safeReleaseFall(fast, highLaunch, true) == 30,
                "only a fast and upward slingshot gets 30 blocks");
        double hopHeight = 0;
        for (double up = MatterGrapple.pullJump(Vec3.ZERO).y; up > 0; up = (up - .08) * .98) hopHeight += up;
        require(Math.abs(hopHeight - 3) < .04, "the unimpeded grappling hop targets a three-block apex");
        Vec3 center = Vec3.ZERO, right = new Vec3(7, 2, 14), left = new Vec3(-7, 2, 14);
        var single = MatterGrapple.prepareSlingshot(100, center, right, null);
        var dual = MatterGrapple.prepareSlingshot(100, center, right, left);
        require(single != null && dual != null && dual.pull() > single.pull() && dual.direction().z > .97,
                "two converging anchors accelerate harder along the middle");
        double pulled = MatterGrapple.length(12, StyleMode.AWAKENED, false, MatterNetwork.CLIMB);
        double letOut = MatterGrapple.length(12, StyleMode.AWAKENED, false, MatterNetwork.DESCEND);
        require(Math.abs(pulled + letOut - 24) < 1e-8 && Math.abs(12 - pulled - .22) < 1e-8,
                "manual reel and payout use the same speed");
        require(dual.reel(104, center, 0, pulled, 12) < 9.15,
                "the slingshot keeps its faster reel speed during charge");
        Vec3 highAnchor = MatterGrapple.harness(owner).add(0, 6, 0);
        Vec3 forward = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 steering = MatterGrapple.swingInput(owner, highAnchor, Vec3.ZERO, 1, 0);
        Vec3 pumping = MatterGrapple.swingInput(owner, highAnchor, forward.scale(1.2), 1, 0);
        require(steering.length() < .10 && pumping.dot(forward) > steering.dot(forward)
                        && Math.abs(pumping.y) < 1e-8,
                "gentle steering adds momentum when pumping along the tangent");
        var movement = dual.direction().scale(1.5);
        require(dual.release(106, movement, .42).dot(dual.direction())
                        > dual.release(101, movement, .42).dot(dual.direction()) + .75
                        && dual.release(200, movement, .42).equals(dual.release(101, movement, .42)),
                "release speed is amplified only inside the timing window");
        var nearSling = MatterGrapple.prepareSlingshot(100, center, new Vec3(0, 0, 10), null);
        var farSling = MatterGrapple.prepareSlingshot(100, center, new Vec3(0, 0, 38), null);
        require(nearSling != null && farSling != null && farSling.travel() > 36
                        && farSling.accelerate(107, center, Vec3.ZERO).z > nearSling.accelerate(107, center, Vec3.ZERO).z
                        && farSling.accelerate(107, new Vec3(0, 0, 30), Vec3.ZERO).z
                                > farSling.accelerate(107, center, Vec3.ZERO).z
                        && farSling.reeling(123, new Vec3(0, 0, 30))
                        && !farSling.reeling(123, new Vec3(0, 0, 38 - MatterGrapple.REST_LENGTH))
                        && farSling.release(107, new Vec3(0, 0, 5), .42).z
                                > nearSling.release(107, new Vec3(0, 0, 5), .42).z,
                "far anchors sustain a rising pull until minimum length and allow a faster launch");
        require(MatterRecall.withinRange(center, new Vec3(0, 0, 192))
                        && !MatterRecall.withinRange(center, new Vec3(0, 0, 192.01)),
                "recall remains valid up to 12 chunk widths");
    }

    private record EyeView(String name, float yaw, float pitch) {}
    private record HeadPose(float body, float oldBody, float yaw, float oldYaw, float head, float oldHead,
                            float pitch, float oldPitch) {}

    private static boolean posedAlong(float requested, float measured) {
        return requested == 0 || Math.signum(requested) == Math.signum(measured)
                && Math.abs(measured) >= Math.abs(requested) * .45f;
    }

    private static EyeView eyeView(String name) {
        if (name == null || !(name.startsWith("materia-olhos-") || name.startsWith("corta-olhos-"))) return null;
        for (EyeView view : EYE_VIEWS) if (name.endsWith("-" + view.name)) return view;
        return null;
    }

    private static String firstEyeView(String mode, long now) {
        eyeViewAt = now;
        eyeBodyYaw = MC.player.yBodyRot;
        eyePitchCorrection = 0;
        setEyeTestTime(6000);
        return mode + "-olhos-" + EYE_VIEWS[0].name;
    }

    private static String nextEyeView(String previous, long now) {
        var current = eyeView(previous);
        boolean night = previous.contains("-olhos-noite-");
        String prefix = (previous.startsWith("materia") ? "materia" : "corta") + "-olhos-";
        for (int i = 0; i < EYE_VIEWS.length - 1; i++) {
            if (EYE_VIEWS[i] != current) continue;
            eyeViewAt = now;
            return prefix + (night ? "noite-" : "") + EYE_VIEWS[i + 1].name;
        }
        setEyeTestTime(night ? 6000 : 18000);
        if (night) return null;
        eyeViewAt = now;
        return prefix + "noite-" + EYE_VIEWS[0].name;
    }

    private static void setEyeTestTime(long dayTime) {
        var server = MC.getSingleplayerServer();
        server.execute(() -> origin.setDayTime(dayTime));
    }

    private static java.lang.reflect.Method fixtureMethod(String owner, String name, Class<?>... inputs) {
        try {
            var method = Class.forName("fightingarts.client." + owner).getDeclaredMethod(name, inputs);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static Object fixtureCall(java.lang.reflect.Method method, Object... inputs) {
        try {
            return method.invoke(null, inputs);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void verifyLeftHookOrigin() {
        try {
            var method = Class.forName("fightingarts.client.MatterWeaponRig").getDeclaredMethod(
                    "firstPersonWrist", int.class, net.minecraft.client.Camera.class);
            method.setAccessible(true);
            var camera = MC.gameRenderer.getMainCamera();
            Vec3 wrist = (Vec3)method.invoke(null, 1, camera);
            require(wrist != null && wrist.subtract(camera.getPosition()).dot(new Vec3(camera.getLeftVector())) > .05,
                    "the pinned rope's first-person wrist is left of the camera");
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static LivingEntity target(ServerPlayer player, double distance) {
        var mob = EntityType.COW.create(player.level());
        if (mob == null) throw new IllegalStateException("missing fixture cow");
        mob.setNoAi(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        mob.setHealth(200);
        Vec3 at = player.position().add(0, 0, distance);
        mob.moveTo(at.x, at.y, at.z, 0, 0);
        player.serverLevel().addFreshEntity(mob);
        return mob;
    }

    private static void command(ServerPlayer player, String action) {
        CommandSourceStack source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        player.serverLevel().getServer().getCommands().performPrefixedCommand(source, "fightingarts debug " + action);
    }

    private static boolean active(StyleState style, StyleMode mode) {
        return style != null && style.style() == StyleId.MATERIA && style.mode() == mode && style.phase().equals("ACTIVE");
    }

    private static void require(boolean test, String message) {
        if (!test) throw new IllegalStateException("FA-MATTER FAIL " + message);
    }
}
