package fightingarts.client;
import fightingarts.*;
import fightingarts.client.mixin.MultiPlayerGameModeInvoker;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.*;
import org.lwjgl.glfw.GLFW;
public final class StyleClient {
 private static final Minecraft MC=Minecraft.getInstance();
 private static final KeyMapping TOGGLE=new KeyMapping("key.fightingarts.toggle",GLFW.GLFW_KEY_X,"Fighting Arts");
 private static final KeyMapping AWAKEN=new KeyMapping("key.fightingarts.awaken",GLFW.GLFW_KEY_V,"Fighting Arts");
 static net.minecraft.network.chat.Component awakeningKey() { return AWAKEN.getTranslatedKeyMessage(); }
 private static EntryCamera entryCamera;
 private static double entryImpactTick = Long.MIN_VALUE;
 public static void install(IEventBus bus){
  installAnimationIntent();
  CombatFeedbackClient.install();
  CombatDashClient.install(bus);
  bus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(
          (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> {
              CombatScreenPass.reload();
              ImpactFrames.reload();
              SlowView.reload();
              ScabbardModel.clear();
          }));
  bus.addListener((RegisterKeyMappingsEvent e)->e.register(TOGGLE));
  bus.addListener((RegisterKeyMappingsEvent e)->e.register(AWAKEN));
  bus.addListener(SwordLayer::register);
  bus.addListener((EntityRenderersEvent.RegisterRenderers event)->event.registerEntityRenderer(fightingarts.Teatro.PAPER.get(),PaperRenderer::new));
  bus.addListener((EntityRenderersEvent.RegisterRenderers event)->event.registerEntityRenderer(fightingarts.Nunchaku.GHOST.get(),GhostRenderer::new));
  bus.addListener((EntityRenderersEvent.AddLayers event)->MoonMarkLayer.register(event));
  bus.addListener(BlindSight::registerShader);
  SkillHud.install();
  AwakeningAtmosphere.install();
  EnxadaClient.install(bus);
  MatterClient.install(bus);
  KungFuClient.install();
  EsgrimaClient.install();
  NunchakuClient.install();
  BoxeClient.install();
  PistolasClient.install();
  BastaoClient.install();
  YoyoClient.install();
  DiableClient.install();
  FloweryClient.install();
  TeatroClient.install();
  SaqueClient.install();
  HighwoodClient.install(bus);
  StyleNetwork.clientJumpReceiver=AnimationRenderer::remoteJump;
  CombatRestrictions.clientAttackMode=player->{
   var state=AnimationRenderer.STATES.get(player.getUUID());
   return state!=null && !state.phase().equals("OFF");
  };
  DefenseClient.install();
  ConsumableClient.install();
  AwakeningEffects.install(bus);
  FxStage.install(bus);
  SlideClient.install();
  MasterClient.install(bus);
  StyleNetwork.clientDamageReceiver = DamageNumbers::add;
  StyleNetwork.clientDashReceiver = impulse -> {
   if (MC.player != null) MC.player.setDeltaMovement(impulse.x(), MC.player.getDeltaMovement().y, impulse.z());
  };
  NeoForge.EVENT_BUS.addListener(DamageNumbers::render);
  StyleNetwork.clientMobFrame = MobPresentation::receive;
  NeoForge.EVENT_BUS.addListener(MobPresentation::bars);
  StyleNetwork.clientReceiver=s-> {
   StyleState old=AnimationRenderer.STATES.put(s.playerId(),s);
   EnxadaCinematic.observe(s);
   MatterCinematic.observe(s);
   if (s.style() == StyleId.SANTORYU && MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof net.minecraft.client.player.AbstractClientPlayer player)
    AnimationRenderer.entryStateChanged(player, old, s);
   AnimationRenderer.recordAttack(old,s);
   DefenseClient.stateChanged(s);
   WorldEffects.stateChanged(s);
   SwingFx.changed(old, s);
   CombatCamera.swing(old, s);
   MatterClient.styleChanged(old, s);
   KungFuClient.changed(s);
   EsgrimaClient.changed(s);
   NunchakuClient.changed(s);
   BoxeClient.changed(s);
   PistolasClient.changed(s);
   BastaoClient.changed(s);
   YoyoClient.changed(s);
   DiableClient.changed(s);
   FloweryClient.changed(s);
   TeatroClient.changed(s);
   SaqueClient.changed(s);
   if (MC.player != null && s.playerId().equals(MC.player.getUUID())) {
    SlideClient.stepIn(old, s);
    if (s.style() == StyleId.SANTORYU && MC.options.getCameraType().isFirstPerson()) AnimationRenderer.recordFirstPersonAttack(MC.player, old, s);
    AttackHotbar.stateChanged(old, s);
    // With the scroll removed the OFF snapshot resolves to the empty kit (Santoryu).
    if (old!=null && (old.style()==StyleId.KUNGFU || old.style()==StyleId.HIGHWOOD || old.style()==StyleId.SAQUE || old.style()==StyleId.TEATRO || old.style()==StyleId.FLOWERY || old.style()==StyleId.DIABLE || old.style()==StyleId.NUNCHAKU || old.style()==StyleId.BOXE || old.style()==StyleId.PISTOLAS || old.style()==StyleId.BASTAO || old.style()==StyleId.YOYO || old.style()==StyleId.ESGRIMA) && s.phase().equals("OFF")) SkillHud.clearPanel();
    if (isCinematic()) {
     startEntryCamera();
     if (s.phase().equals(StyleService.AWAKENING)) entryImpactTick = Long.MIN_VALUE;
     else if (s.style() == StyleId.KUNGFU || s.style()==StyleId.HIGHWOOD || s.style()==StyleId.SAQUE || s.style()==StyleId.TEATRO || s.style()==StyleId.FLOWERY || s.style()==StyleId.DIABLE || s.style()==StyleId.NUNCHAKU || s.style()==StyleId.BOXE || s.style()==StyleId.PISTOLAS || s.style()==StyleId.BASTAO || s.style()==StyleId.YOYO || s.style()==StyleId.ESGRIMA) entryImpactTick = Long.MIN_VALUE;
     else if (s.style() == StyleId.ENXADA)
      entryImpactTick = s.phaseStart() + EnxadaAnimationTiming.seconds(EnxadaAnimationTiming.transition(s.phase(), s.mode())) * 20;
     else if (s.style() == StyleId.MATERIA)
      entryImpactTick = s.phaseStart() + MatterAnimationTiming.cinematicCatch(s.phase(), false) * 20;
     else entryImpactTick = s.phaseStart() + StyleService.DRAW_TICKS;
    } else {
     restore();
     if (s.phase().equals("OFF") || s.phase().equals(StyleService.SIMPLE_DRAWING)) entryImpactTick = Long.MIN_VALUE;
    }
   }
  };
  NeoForge.EVENT_BUS.addListener(StyleClient::tick); NeoForge.EVENT_BUS.addListener(StyleClient::hud);NeoForge.EVENT_BUS.addListener(WorldEffects::render);
  NeoForge.EVENT_BUS.addListener(StyleClient::lockPerspective);
  NeoForge.EVENT_BUS.addListener(StyleClient::lockMovement);
  NeoForge.EVENT_BUS.addListener(StyleClient::removeSheathingZoom);
  NeoForge.EVENT_BUS.addListener(WeaponSlotsHud::render);
  NeoForge.EVENT_BUS.addListener(WeaponSlotsHud::tooltip);
  NeoForge.EVENT_BUS.addListener(WeaponSlotsHud::press);
  NeoForge.EVENT_BUS.addListener(WeaponSlotsHud::release);
  NeoForge.EVENT_BUS.addListener(AttackHotbar::render);
  NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent e) -> {
   if (MC.screen == null && attackMode()) e.setCanceled(true);
  });
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered e)->{
   if (MC.player!=null && SantoryuSkills.stunned(MC.player)) {e.setSwingHand(false);e.setCanceled(true);return;}
   if(!e.isAttack() || MatterClient.equipped())return;
   if(SkillHud.sightActive() || DefenseClient.localGuarding()){e.setSwingHand(false);e.setCanceled(true);return;}
   boolean leapHit=SkillHud.local()!=null && SkillHud.local().skill()==4 && MC.player!=null && !MC.player.onGround();
   if(SkillHud.local()!=null && SkillHud.local().skill()!=0 && !leapHit){e.setSwingHand(false);e.setCanceled(true);return;}
   if (leapHit && !(MC.hitResult instanceof net.minecraft.world.phys.EntityHitResult)) {
    StyleNetwork.requestAttack(false);e.setSwingHand(false);e.setCanceled(true);return;
   }
   StyleState s=local();
   long age=MC.level==null||s==null?0:MC.level.getGameTime()-s.comboStart();
   if(s!=null&&StyleService.isAttackLocked(s.phase(),s.combo(),age)){
    if (s.phase().equals("ACTIVE") && s.style() == StyleId.SANTORYU)
     StyleNetwork.requestBufferedBasic(MC.hitResult instanceof net.minecraft.world.phys.EntityHitResult entity
             ? entity.getEntity().getId() : -1);
    else if (s.phase().equals("ACTIVE") && s.style() == StyleId.ENXADA) StyleNetwork.requestAttack(false);
    e.setSwingHand(false);e.setCanceled(true);return;
   }
   if(s!=null&&s.phase().equals("ACTIVE")&&MC.hitResult!=null&&MC.hitResult.getType()==net.minecraft.world.phys.HitResult.Type.MISS) StyleNetwork.requestAttack(false);
  });
 }

 private static void installAnimationIntent() {
  try {
   Class<?> api = Class.forName("punchymoves.api.client.AnimationIntent");
   Class<?> kind = Class.forName("punchymoves.api.client.AnimationIntent$Kind");
   java.util.function.Function<Object,Object> reader = object -> {
    var player = (net.minecraft.client.player.AbstractClientPlayer)object;
    var state = AnimationRenderer.STATES.get(player.getUUID());
    String intent = state == null || state.phase().equals("OFF")
            || state.style() == StyleId.MATERIA && MatterPunchy.usesFlight(player)
            ? "UNSPECIFIED" : "SPECIAL_ACTION";
    for (Object candidate : kind.getEnumConstants()) if (candidate.toString().equals(intent)) return candidate;
    return null;
   };
   api.getMethod("register", java.util.function.Function.class).invoke(null, reader);
  } catch (ReflectiveOperationException ignored) {}
 }
 public static boolean hasFallingAttack() {
  StyleState state = local();
  return state != null && state.phase().equals("ACTIVE") && state.fallingAttackStart() >= 0;
 }
 public static StyleState local(){return MC.player==null?null:AnimationRenderer.STATES.get(MC.player.getUUID());}
 private static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){
  DefenseClient.tick();
  ConsumableClient.tick();
  HighwoodClient.tick();
  KungFuClient.tick();
  EsgrimaClient.tick();
  NunchakuClient.tick();
  BoxeClient.tick();
  PistolasClient.tick();
  BastaoClient.tick();
  YoyoClient.tick();
  DiableClient.tick();
  FloweryClient.tick();
  TeatroClient.tick();
  SaqueClient.tick();
  if(MC.level==null){restore();AwakeningEffects.clear();AttackHotbar.reset();entryImpactTick=Long.MIN_VALUE;AnimationRenderer.STATES.clear();AnimationRenderer.clearAttacks();DamageNumbers.clear();return;}
  StyleState s=local(); boolean drawing=isCinematic();
  if(MC.player!=null && !EnxadaClient.equipped()) AnimationRenderer.tickMotion(MC.player);
  if(MC.player!=null&&(s==null||!s.phase().equals("ACTIVE")||!MC.options.getCameraType().isFirstPerson())) AnimationRenderer.cancelHandGesture(MC.player);
  if(MC.player!=null&&(s==null||s.phase().equals("OFF")||!MC.options.getCameraType().isFirstPerson())) {
   AnimationRenderer.resetHandBlend(MC.player);
   AnimationRenderer.clearFirstPersonStrikes(MC.player);
  }
  if(drawing){
   startEntryCamera();
   if (entryCamera != null) {
    MC.player.setYBodyRot(entryCamera.heading);
    MC.player.yBodyRotO = entryCamera.heading;
   }
  }
  else restore();
 }

 public static boolean attackMode() {
  StyleState state = local();
  return state != null && !state.phase().equals("OFF");
 }

 /** The rites and harpoons of a boss fight answer to the hand even with the weapons drawn. */
 public static boolean usesBlock() {
  return MC.level != null && MC.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
          && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && MC.level.getBlockState(hit.getBlockPos()).is(Bodies.USABLE);
 }

 public static void handleCombatKeys() {
  if (MC.player == null || MC.player.isSpectator()) return;
  MatterClient.globalKeys();
  CombatDashClient.keys();
  HighwoodClient.globalKeys();
  boolean active = attackMode();
  if (active) {
   DefenseClient.tick();
   if (MatterClient.equipped()) MatterClient.keys();
   else if (EnxadaClient.equipped()) EnxadaClient.keys();
   else if (KungFuClient.equipped()) KungFuClient.keys();
   else if (EsgrimaClient.equipped()) EsgrimaClient.keys();
   else if (NunchakuClient.equipped()) NunchakuClient.keys();
   else if (BoxeClient.equipped()) BoxeClient.keys();
   else if (PistolasClient.equipped()) PistolasClient.keys();
   else if (BastaoClient.equipped()) BastaoClient.keys();
   else if (YoyoClient.equipped()) YoyoClient.keys();
   else if (DiableClient.equipped()) DiableClient.keys();
   else if (FloweryClient.equipped()) FloweryClient.keys();
   else if (TeatroClient.equipped()) TeatroClient.keys();
   else if (SaqueClient.equipped()) SaqueClient.keys();
   else if (HighwoodClient.equipped()) HighwoodClient.keys();
   else SkillHud.keys();
   discardClicks(MC.options.keyDrop);
   discardClicks(MC.options.keyPickItem);
  }
  if (active || (MC.player.getMainHandItem().isEmpty() && MC.player.getOffhandItem().isEmpty())) {
   while (MC.options.keySwapOffhand.consumeClick()) {
    if (active || StyleService.hasKit(MC.player)) {
     // Send any pending scroll selection before the server checks the selected stack.
     ((MultiPlayerGameModeInvoker) MC.gameMode).fightingarts$ensureCarriedItemSent();
     StyleNetwork.requestToggle(StyleMode.SIMPLE);
    }
   }
  }
  while (TOGGLE.consumeClick()) {
   StyleNetwork.requestToggle(StyleMode.COMMON);
  }
  while (AWAKEN.consumeClick()) StyleNetwork.requestToggle(StyleMode.AWAKENED);
 }

 private static void discardClicks(KeyMapping key) {
  while (key.consumeClick()) {
   // Reserve hotbar controls for the style while it is active.
  }
 }

 public static boolean isCinematic() {
  return isCinematic(MC.getTimer().getGameTimeDeltaPartialTick(false));
 }

 private static boolean isCinematic(float partial) {
  StyleState state = local();
  return MC.level != null && state != null && (state.phase().equals(StyleService.AWAKENING)
          || state.phase().equals("DRAWING") || state.phase().equals("UPGRADING"))
          && (state.style() != StyleId.MATERIA || MatterAnimation.age(MC.player, state, partial)
          < MatterAnimationTiming.phaseSeconds(state.phase(), state.mode(), MatterAnimation.matter(MC.player)));
 }

 public static void updateRenderCamera(float partial) {
  if (entryCamera != null && local() != null && local().style() == StyleId.MATERIA && !isCinematic(partial))
   restore();
 }

 private static void lockMovement(MovementInputUpdateEvent event) {
  if (event.getEntity()==MC.player) HighwoodClient.movement(event);
  if (event.getEntity()==MC.player) EsgrimaClient.movement(event);
  if (event.getEntity()==MC.player) YoyoClient.movement(event);
  if (event.getEntity()==MC.player) SaqueClient.movement();
  if (event.getEntity() == MC.player && (MatterClient.movement(event) || EnxadaClient.movement(event))) return;
  if(event.getEntity()==MC.player && SkillHud.autoRunning()){
   var input=event.getInput();
   input.up=true;input.down=input.left=input.right=input.jumping=input.shiftKeyDown=false;
   input.forwardImpulse=1;input.leftImpulse=0;
   MC.player.setSprinting(true);
   if(!MC.player.onGround()){
    var forward=net.minecraft.world.phys.Vec3.directionFromRotation(0,MC.player.getYRot());
    double speed=SkillHud.local().visionStart()>=0?.275:.55;
    MC.player.setDeltaMovement(forward.scale(speed).add(0,MC.player.getDeltaMovement().y,0));
   }
   return;
  }
  if (event.getEntity() != MC.player || !(isCinematic() || KungFuClient.lock() || SaqueClient.lock() || TeatroClient.lock() || FloweryClient.lock() || DiableClient.lock() || NunchakuClient.lock() || BoxeClient.lock() || PistolasClient.lock() || BastaoClient.lock() || YoyoClient.lock() || EsgrimaClient.lock() || SkillHud.movementLocked() || local()!=null && local().phase().equals("UPGRADING"))) return;
  var input = event.getInput();
  input.forwardImpulse = input.leftImpulse = 0;
  input.up = input.down = input.left = input.right = false;
  input.jumping = input.shiftKeyDown = false;
 }

 private static void startEntryCamera() {
  if (entryCamera != null) return;
  if (local().style() == StyleId.SANTORYU && MC.options.getCameraType().isFirstPerson()
          && AttackHotbar.loweringVanillaHand(local(), MC.level.getGameTime())) return;
  entryCamera = new EntryCamera(MC.options.getCameraType(), MC.player.getYRot());
  MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
  MC.player.setYBodyRot(entryCamera.heading);
  MC.player.yBodyRotO = entryCamera.heading;
 }

 private static void restore() {
  if (entryCamera == null) return;
  MC.options.setCameraType(entryCamera.previous);
  entryCamera = null;
 }

 private static void lockPerspective(ClientTickEvent.Pre event) {
  if (isCinematic()) {
   while (MC.options.keyTogglePerspective.consumeClick()) {
    // Discard perspective changes before Minecraft processes them.
   }
  }
 }

 public static double[] camera(float partialTick) {
  if (!isCinematic(partialTick) || entryCamera == null || MC.getCameraEntity() != MC.player) return null;
  double elapsed = MC.level.getGameTime() - local().phaseStart() + (double)partialTick;
  if (local().style()==StyleId.HIGHWOOD || local().style()==StyleId.KUNGFU || local().style()==StyleId.SAQUE || local().style()==StyleId.TEATRO || local().style()==StyleId.FLOWERY || local().style()==StyleId.DIABLE || local().style()==StyleId.NUNCHAKU || local().style()==StyleId.BOXE || local().style()==StyleId.PISTOLAS || local().style()==StyleId.BASTAO || local().style()==StyleId.YOYO || local().style()==StyleId.ESGRIMA || local().phase().equals(StyleService.AWAKENING)) {
   Vec3 feet = MC.player.getPosition(partialTick);
   double[] pose = switch (local().style()) {
    case HIGHWOOD -> HighwoodClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case KUNGFU -> KungFuClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case ESGRIMA -> EsgrimaClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case NUNCHAKU -> NunchakuClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case BOXE -> BoxeClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case PISTOLAS -> PistolasClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case BASTAO -> BastaoClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case YOYO -> YoyoClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case DIABLE -> DiableClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case FLOWERY -> FloweryClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case TEATRO -> TeatroClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case SAQUE -> SaqueClient.camera(entryCamera.heading, feet, local(), elapsed / 20);
    case ENXADA -> EnxadaCinematic.camera(entryCamera.heading, feet, EnxadaAwakening.seconds(elapsed));
    case MATERIA -> MatterCinematic.camera(entryCamera.heading, feet, MatterAnimation.matter(MC.player), elapsed / 20);
    default -> AwakeningEffects.camera(entryCamera.heading, feet, elapsed / 20);
   };
   Vec3 target = MC.player.getPosition(partialTick).add(0,1.1,0);
   var hit = MC.level.clip(new net.minecraft.world.level.ClipContext(target, new Vec3(pose[0],pose[1],pose[2]),
           net.minecraft.world.level.ClipContext.Block.VISUAL,net.minecraft.world.level.ClipContext.Fluid.NONE,MC.player));
   if (hit.getType()!=net.minecraft.world.phys.HitResult.Type.MISS) {
    Vec3 safe = hit.getLocation().add(target.subtract(hit.getLocation()).normalize().scale(.2));
    pose[0]=safe.x;pose[1]=safe.y;pose[2]=safe.z;
   }
   return pose;
  }
  double length = switch (local().style()) {
   case ENXADA -> EnxadaAnimationTiming.seconds(EnxadaAnimationTiming.transition(local().phase(), local().mode())) * 20;
   case MATERIA -> MatterAnimationTiming.seconds(MatterAnimationTiming.clip(local().phase(), local().mode(), false)) * 20;
   default -> StyleService.DRAW_TICKS;
  };
  boolean upgrading = local().phase().equals("UPGRADING");
  double toss = local().style() == StyleId.ENXADA && (local().phase().equals("DRAWING") || upgrading)
          ? EnxadaAnimation.commonTossFraming(elapsed / 20, upgrading) : 0;
  if (local().style() == StyleId.MATERIA) {
   double age = elapsed / 20;
   double launch = local().phase().equals("UPGRADING") ? MatterAnimationTiming.UPGRADE_THROW : MatterAnimationTiming.COMMON_THROW;
   double catchAt = local().phase().equals("UPGRADING") ? MatterAnimationTiming.UPGRADE_CATCH : MatterAnimationTiming.COMMON_CATCH;
   toss = MatterAnimationTiming.ease((age - launch + .17) / .35)
           * (1 - MatterAnimationTiming.ease((age - catchAt + .18) / .46));
  }
  return entryCamera.pose(elapsed, MC.player.getPosition(partialTick), length, toss);
 }

 static double entryImpactAge(float partialTick) {
  if (MC.level == null || entryImpactTick == Long.MIN_VALUE) return Double.NEGATIVE_INFINITY;
  return MC.level.getGameTime() - entryImpactTick + (double)partialTick;
 }

 private record EntryCamera(CameraType previous, float heading) {
  private double[] pose(double elapsed, Vec3 playerPosition, double drawTicks, double toss) {
   double approachTicks = 20;
   double approachStart = Math.max(1, drawTicks - approachTicks);
   double progress = Math.clamp(elapsed / approachStart, 0, 1);
   double approach = Math.clamp((elapsed - approachStart) / approachTicks, 0, 1);
   double ease = approach * approach * (3 - 2 * approach);
   // Ease into the frontal framing while the camera pulls back and moves in again.
   double orbit = progress * progress * (3 - 2 * progress);
   double yaw = heading + 50 - 96 * orbit + 42 * ease;
   double angle = Math.toRadians(yaw);
   double zoomOut = Math.sin(Math.PI * approach);
   double radius = 3 + .85 * zoomOut - .30 * ease + 3.4 * toss;
   double height = 1.45 + .75 * ease + .40 * toss;
   double lookYaw = yaw + 180;
   double pitch = Math.toDegrees(Math.atan2(height - (1.0 + 1.1 * toss), radius));
   double sinceImpact = elapsed - drawTicks;
   double shakeTicks = 8;
   if (sinceImpact >= 0 && sinceImpact < shakeTicks) {
    double fade = 1 - sinceImpact / shakeTicks;
    double strength = fade * fade;
    height += Math.sin(sinceImpact * 2.9) * .06 * strength;
    lookYaw += Math.sin(sinceImpact * 2.3) * 2.4 * strength;
    pitch += Math.sin(sinceImpact * 3.4) * 1.7 * strength;
   }
   return new double[]{playerPosition.x - Math.sin(angle) * radius, playerPosition.y + height,
           playerPosition.z + Math.cos(angle) * radius, lookYaw, pitch};
  }
 }

 private static void removeSheathingZoom(ComputeFovModifierEvent event) {
  if (event.getPlayer() != MC.player) return;
  var player = event.getPlayer();
  var movement = player.getAttribute(Attributes.MOVEMENT_SPEED);
  if (movement == null || player.getAbilities().getWalkingSpeed() <= 0) return;
  var slowdown = movement.getModifier(StyleService.SHEATH_SLOW);
  if (slowdown == null) return;

  // Undo the style's multiplier for FOV only, retaining other FOV effects.
  double speedRatio = movement.getValue() / player.getAbilities().getWalkingSpeed();
  double withoutSlowdown = speedRatio / (1 + slowdown.amount());
  double correction = (withoutSlowdown - speedRatio) / (speedRatio + 1);
  event.setNewFovModifier(event.getNewFovModifier()
          + (float)(event.getFovModifier() * correction * MC.options.fovEffectScale().get()));
 }
 private static void hud(RenderGuiEvent.Post e){
  if(MasterClient.staged())return;
  if(MC.level==null)return;
  float partialTick = e.getPartialTick().getGameTimeDeltaPartialTick(false);
  boolean draw=isCinematic(partialTick);
  if (MatterClient.equipped() && !draw) return;
  double impactAge=entryImpactAge(partialTick);
  boolean showTitle=impactAge>=0&&impactAge<35;
  if(!draw&&!showTitle)return;
  GuiGraphics g=e.getGuiGraphics();int w=g.guiWidth(),h=g.guiHeight();
  com.mojang.blaze3d.systems.RenderSystem.enableBlend();
  if (draw) {
   double age = MC.level.getGameTime() - local().phaseStart() + (double) partialTick;
   int barHeight = (int) Math.round(h * .1 * AttackHotbar.ease(age / AttackHotbar.SLIDE_TICKS));
   g.fill(0, 0, w, barHeight, 0xff000000);
   g.fill(0, h - barHeight, w, h, 0xff000000);
  }
  if (HighwoodClient.equipped()) {
   if(draw) HighwoodClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (SaqueClient.equipped()) {
   if(draw) SaqueClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (TeatroClient.equipped()) {
   if(draw) TeatroClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (FloweryClient.equipped()) {
   if(draw) FloweryClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (DiableClient.equipped()) {
   if(draw) DiableClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (NunchakuClient.equipped()) {
   if(draw) NunchakuClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (BoxeClient.equipped()) {
   if(draw) BoxeClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (PistolasClient.equipped()) {
   if(draw) PistolasClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (BastaoClient.equipped()) {
   if(draw) BastaoClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (YoyoClient.equipped()) {
   if(draw) YoyoClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (EsgrimaClient.equipped()) {
   if(draw) EsgrimaClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (KungFuClient.equipped()) {
   if(draw) KungFuClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
   return;
  }
  if (MatterClient.equipped()) {
   MatterCinematic.title(g, local(), partialTick);
   return;
  }
  if(showTitle){
   float alpha=(float)Math.clamp((35-impactAge)/10,0,1);
   int size=titleSize(g),cx=w/2,top=titleTop(g);
   if (local() != null && local().style() == StyleId.ENXADA) EnxadaClient.title(g, cx, top, size, alpha);
   else {
    g.setColor(1,1,1,alpha);
    g.blit(ResourceLocation.fromNamespaceAndPath("fightingarts","textures/gui/style_symbol.png"),
            cx-size/2,top,size,size,0,0,1254,1254,1254,1254);
    g.setColor(1,1,1,1);
    int color=((int)(alpha*255)<<24)|0xffe8c5;
    if(alpha>0)g.drawCenteredString(MC.font,Component.literal("§lEstilo Três Espadas"),cx,top+size+4,color);
   }
  }
  if (local() == null || local().style() == StyleId.SANTORYU) AwakeningEffects.title(g, partialTick);
  else if (local().phase().equals(StyleService.AWAKENING)) {
   double time = EnxadaAwakening.seconds(MC.level.getGameTime() + partialTick - local().phaseStart()) - 4.5;
   if (time >= 0 && time < 2.9) {
    float alpha = (float)(AttackHotbar.ease(time / .28) * (1 - AttackHotbar.ease((time - 2.45) / .45)));
    float change = (float)AttackHotbar.ease((time - .6) / .20);
    int size = titleSize(g);
    EnxadaClient.title(g, w / 2, titleTop(g), size, alpha * (1 - change), false);
    EnxadaClient.title(g, w / 2, titleTop(g), size, alpha * change, true);
   }
  }
 }
 static int titleSize(GuiGraphics graphics) { return Math.min(graphics.guiHeight() / 6, 72); }
 static int titleTop(GuiGraphics graphics) { return graphics.guiHeight() / 10 + 12; }
}
