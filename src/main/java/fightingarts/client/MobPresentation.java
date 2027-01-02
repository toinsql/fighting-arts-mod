package fightingarts.client;

import com.google.gson.JsonObject;
import fightingarts.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import static fightingarts.client.AnimationRenderer.*;

public final class MobPresentation {
    private MobPresentation() {}
    record Track(Clip clip, Map<String,JsonObject> rig) {}
    private static final Map<LivingEntity,MobFrame> frames = new WeakHashMap<>();
    private static final Map<LivingEntity,List<Runnable>> restores = new IdentityHashMap<>();
    private static final String[] bones = {"torso","head","right_arm","left_arm","right_leg","left_leg"};

    private static final Map<LivingEntity,MobFrame> previous = new WeakHashMap<>();

    /** The last pose drawn, for the shades that a teleport leaves behind. */
    private static final Map<LivingEntity,Map<String,Matrix4f>> BONES = new WeakHashMap<>();

    static Map<String,Matrix4f> bones(LivingEntity mob) { return BONES.get(mob); }

    static net.minecraft.world.phys.Vec3 prior(LivingEntity mob, MobFrame f, int hand) {
        var old=previous.get(mob);
        if (old==null || old.start()!=f.start() || old.style()!=f.style() || f.sent()-old.sent()>2) return null;
        return hand==0 ? old.right() : old.left();
    }

    static void receive(MobFrame frame) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(frame.id()) instanceof Mob mob)
                || !mob.getUUID().equals(frame.uuid())) return;
        var last = frames.get(mob);
        if (last!=null && last.sent()<frame.sent()) previous.put(mob,last);
        if ("stop".equals(frame.action())) { frames.remove(mob); previous.remove(mob); }
        else frames.put(mob,frame);
    }

    static Track track(StyleId style, String name) {
        return switch (style) {
            case KUNGFU -> KungFuAnimation.mobTrack(name);
            case SANTORYU -> AnimationRenderer.mobTrack(name);
            case HIGHWOOD -> HighwoodAnimation.mobTrack(name);
            case ESGRIMA -> EsgrimaAnimation.mobTrack(name);
            case SAQUE -> SaqueAnimation.mobTrack(name);
            case NUNCHAKU -> NunchakuAnimation.mobTrack(name);
            case BOXE -> BoxeAnimation.mobTrack(name);
            case PISTOLAS -> PistolasAnimation.mobTrack(name);
            case BASTAO -> BastaoAnimation.mobTrack(name);
            case YOYO -> YoyoAnimation.mobTrack(name);
            case DIABLE -> DiableAnimation.mobTrack(name);
            case FLOWERY -> FloweryAnimation.mobTrack(name);
            case TEATRO -> TeatroAnimation.mobTrack(name);
            case ENXADA -> EnxadaAnimation.mobTrack(name);
            case MATERIA -> MatterAnimation.mobTrack(name);
        };
    }

    static String clip(MobFrame f, boolean hit) {
        if (f.action().startsWith("=")) return StyleBoss.raw(f.action());
        return switch (f.action()) {
            case "fists" -> "idle2";
            case "kicks","kneel","parried","despertar" -> "idle";
            case "guard","parry" -> hit ? "defend_loop" : "defend_start";
            case "dash","corrida" -> "run";
            case "awaken" -> f.style() == StyleId.MATERIA ? "enter_mode_full_matter" : "enter_mode_full";
            case "basic" -> switch (f.style()) {
                case ESGRIMA, SAQUE, TEATRO -> "hit" + (f.combo()+1);
                case NUNCHAKU -> "hit" + (f.combo()+1);
                case BOXE -> "hit" + (f.combo()+1);
                case PISTOLAS -> "hit" + (f.combo()+1);
                case BASTAO -> "hit" + (f.combo()+1);
                case YOYO -> "hit" + (f.combo()+1);
                case DIABLE -> "hit" + (f.combo()+1);
                case FLOWERY -> "hit" + (f.combo()+1);
                case MATERIA -> "hit_combo" + (f.combo()+1) + (hit ? "_final" : "_inicio");
                case KUNGFU -> f.fist() ? (f.combo()==1 ? "hit_combopunch2" : "hit_combopunch")
                        : "hit_combo" + (1+f.combo()%2);
                default -> "hit_combo" + (1+f.combo()%2);
            };
            case "presas","colheita" -> hit ? "hit_falling" : "attack_falling";
            case "lua","ceifa" -> "hit_combo2";
            case "vendaval","giro","calcanhar" -> "skill3";
            case "garca" -> hit ? "fall" : "jump";
            case "tempestade" -> f.combo()==1 ? "hit_combo2" : "hit_combo1";
            case "olho" -> "skill1_enter";
            case "tres_mares","chave" -> "skill2";
            case "deslize","acrobacia" -> "skill4";
            case "raizes","campo","chuva_flechas" -> "skill5";
            case "enterrar" -> "skill6";
            case "corvo" -> "skill1";
            case "barragem" -> f.fist() ? (hit ? "hit_combopunch2" : "hit_combopunch")
                    : (hit ? "hit_combo2" : "hit_combo1");
            case "faisca","corrente","gancho" -> hit ? "hit_combo1_final" : "hit_combo1_inicio";
            case "retorno","diagonal" -> "skillslash";
            case "dominio" -> hit ? "hit_combo3_final" : "hit_combo3_inicio";
            case "onda" -> "hit_combopunch";
            case "palma","afogamento","poca","dragoes","chuva_punhos" -> "hit_combopunch2";
            case "bow","leque","elemental","ricochete","corda","marca","suprema" -> hit ? "hit_final" : "hit_start";
            case "bainha" -> "throw";
            case "pauta" -> "pierce";
            case "nevoa" -> f.empowered() ? "cut_awake" : "cut";
            case "salto" -> "leap";
            case "shoryuken" -> "skill1";
            case "gatling" -> "skill2";
            case "joelhada" -> "skill3";
            case "investida" -> hit ? "dive" : "leap";
            case "primeira" -> "skill1";
            case "segunda" -> "skill2";
            case "terceira" -> "skill3";
            case "tiro_duplo" -> "skill1";
            case "ricochete_duplo" -> "skill2b";
            case "mini_uzi" -> "skill3";
            case "coice" -> "leap";
            case "alma" -> "requiem";
            case "cantiga" -> "lullaby";
            case "silencio" -> "hush";
            case "iai" -> "skill1";
            case "recuo" -> "skill2";
            case "pisada" -> "skill3";
            case "viagem" -> "leap";
            case "ziguezague" -> "skill5";
            case "boca" -> "skill6";
            case "corte_rubro" -> hit ? "skill7" : "aim";
            case "helice" -> "skill1";
            case "cachorro" -> "up";
            case "laco" -> "tug";
            case "jarona" -> hit ? "skill1_hit" : "skill1";
            case "bambuzal" -> "skill2";
            case "espinheiro" -> "skill3";
            case "vitoria_regia" -> hit ? "dive_land" : "leap";
            case "amigos" -> "skill5";
            case "mastro" -> f.empowered() ? "skill1_awake" : "skill1";
            case "quique" -> "skill2";
            case "estaca" -> "skill3";
            case "mouton" -> f.empowered() ? "skill1_awake" : "skill1";
            case "concasse" -> hit ? "skill2_land" : f.empowered() ? "skill2_awake" : "skill2";
            case "hachis" -> f.empowered() ? "skill3_awake" : "skill3";
            case "passo_ceu" -> hit ? "dive_land" : "leap";
            case "mesa_festa" -> "skill5";
            case "voadora" -> hit ? "skill1_hit" : "skill1";
            case "duble" -> "skill2";
            case "papelao" -> "skill3";
            case "nuvem" -> hit ? "dive_land" : "leap";
            case "elenco" -> "skill5";
            default -> "idle";
        };
    }

    static LivingEntity actor(UUID uuid) {
        var level = Minecraft.getInstance().level;
        var player = level.getPlayerByUUID(uuid);
        if (player != null) return player;
        for (var actor : frames.keySet())
            if (actor.level() == level && actor.getUUID().equals(uuid)) return actor;
        return null;
    }

    static void each(java.util.function.BiConsumer<LivingEntity,MobFrame> render) {
        var level = Minecraft.getInstance().level;
        frames.forEach((actor,f) -> {
            if (actor.level() == level && actor.isAlive() && level.getGameTime()-f.sent() <= 30)
                render.accept(actor,f);
        });
    }

    // Share world effects without registering mobs as players or taking over the viewer's camera.
    static StyleState awakening(LivingEntity actor) {
        MobFrame f = current(actor);
        if (f == null || !actor.isAlive() || actor.isInvisible()) return null;
        long now = actor.level().getGameTime();
        boolean entering = "awaken".equals(f.action()) && now >= f.start() && now < f.contact();
        if (!entering && now >= f.awakeUntil()) return null;
        return new StyleState(f.uuid(), entering ? StyleService.AWAKENING : "ACTIVE",
                entering ? f.start() : f.awakeUntil() - f.duration(), 0, 0, List.of(),
                -1, -1, false, StyleMode.AWAKENED, f.awakeUntil(), f.style());
    }

    static void awakened(StyleId style, java.util.function.BiConsumer<LivingEntity,StyleState> draw) {
        each((actor, f) -> {
            if (f.style() != style) return;
            var state = awakening(actor);
            if (state != null) draw.accept(actor, state);
        });
    }

    static MobFrame current(LivingEntity entity) {
        MobFrame f = frames.get(entity);
        if (f != null && entity.level().getGameTime()-f.sent() > 30) {
            frames.remove(entity);
            return null;
        }
        return f;
    }

    public static boolean armed(LivingEntity actor) { return restores.containsKey(actor); }

    public static void apply(LivingEntity actor, EntityModel<?> model, float partial,
                             com.mojang.blaze3d.vertex.PoseStack stack,
                             net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        if (!(actor instanceof Mob)) return;
        var f = current(actor);
        if (f == null) return;
        double now = actor.level().getGameTime()+partial;
        boolean hit = now >= f.contact();
        boolean active = now < f.end();
        String gait = actor.walkAnimation.speed() > .04f ? "walk" : f.style()==StyleId.KUNGFU && f.fist() ? "idle2" : "idle";
        Track base = track(f.style(),gait);
        Pose pose = base.clip.sample((actor.tickCount + partial)/20.);
        if (active) {
            double age = held(actor,f,Math.max(0,now-f.start()));
            String name = clip(f,hit);
            double time = age / 20.;
            boolean loop = f.action().endsWith("~");
            switch (f.action()) {
                case "presas","colheita" -> {
                    if (hit) time = (now-f.contact()) / 20.;
                    else time = track(f.style(),name).clip.length()*age/Math.max(1,f.contact()-f.start());
                }
                case "voadora" -> time = hit ? (now-f.contact())/20. : Math.max(0,age-4)/20.;
                case "nuvem" -> { if (hit) time = (now-f.contact())/20.; }
                case "garca","guard","parry" -> {
                    if (hit) time = (now-f.contact()) / 20.;
                    loop = hit && !f.action().equals("garca");
                }
                case "bow","leque","elemental","ricochete","corda","marca","suprema" -> {
                    if (hit) time = (now-f.contact()) / 20.;
                    else if (time >= .5) { name = "hit_loop"; time -= .5; loop = true; }
                }
                case "barragem","chuva_punhos" -> {
                    double beat = f.action().equals("barragem") ? 4 : 2;
                    boolean second = (int)(age / beat)%2==1;
                    name = f.fist() ? (second?"hit_combopunch2":"hit_combopunch") : (second?"hit_combo2":"hit_combo1");
                    time = (age%beat)/beat*.18;
                }
                // The clip strikes on its own tick, a little after the warning of a mob.
                case "iai" -> time = Math.max(0,age-2)/20.;
                case "boca" -> time = Math.max(0,age-12+Saque.FANGS_AT)/20.;
                case "viagem" -> loop = true;
                case "corte_rubro" -> {
                    loop = !hit;
                    if (hit) time = (now-f.contact()+Saque.CUT_AT)/20.;
                }
                case "chave" -> time = Math.max(0,age-2)*3/20.;
                case "dash","corrida","giro" -> loop = true;
                case "olho" -> {
                    if (age >= 20) { name = "skill1_idle"; time -= 1; loop = true; }
                }
                default -> {}
            }
            if (f.style()==StyleId.MATERIA && (name.endsWith("_inicio") || name.endsWith("_final"))) {
                String prefix = name.substring(0,name.lastIndexOf('_'));
                double caught = f.action().equals("basic") ? (MatterAnimationTiming.HIT_RELEASE_TICK + MatterAnimationTiming.HIT_FLIGHT_TICKS)/20. : MatterAnimationTiming.HIT_CATCH;
                if (time >= caught) {
                    name = prefix+"_final"; time -= caught;
                } else if (time >= MatterAnimationTiming.HIT_THROW) {
                    name = prefix+"_meioloop"; time -= MatterAnimationTiming.HIT_THROW; loop = true;
                } else name = prefix+"_inicio";
            }
            var motion = track(f.style(),name).clip;
            if (motion != null) {
                float blend = (float)Math.clamp(Math.min(age,f.end()-now)/2,0,1);
                pose = pose.mix(loop ? motion.sample(time) : motion.sampleOnce(time),blend);
            }
        }
        List<Runnable> undo = new ArrayList<>();
        ModelPart[] parts;
        if (model instanceof HumanoidModel<?> h) {
            parts = new ModelPart[]{h.body,h.head,h.rightArm,h.leftArm,h.rightLeg,h.leftLeg};
            save(h.hat,undo);
        } else if (model instanceof IllagerModel<?> illager) {
            ModelPart root = illager.root();
            parts = new ModelPart[]{root.getChild("body"),root.getChild("head"),root.getChild("right_arm"),
                    root.getChild("left_arm"),root.getChild("right_leg"),root.getChild("left_leg")};
            var folded = root.getChild("arms");
            save(folded,undo);
            folded.visible = false;
        } else return;
        restores.put(actor,undo);
        Map<String,Matrix4f> world = new HashMap<>(), bind = new HashMap<>();
        Pose empty = new Pose(Map.of(),Map.of(),Map.of());
        for (String bone : base.rig.keySet()) {
            AnimationRenderer.world(bone,pose,world,base.rig);
            AnimationRenderer.world(bone,empty,bind,base.rig);
        }
        if (f.style() == StyleId.SAQUE) BONES.put(actor,world);
        for (int i=0;i<parts.length;i++) {
            ModelPart part = parts[i];
            save(part,undo);
            part.resetPose();
            if (model instanceof IllagerModel<?> && (i==2 || i==3)) part.visible = true;
            modelBone(part,bones[i],world,bind);
        }
        if (f.action().equals("dash")) CombatContactWorld.stridePose(actor,partial,parts[0],parts[5],parts[4]);
        if (model instanceof PlayerModel<?> p) {
            if (active) moods(actor,p,f,now);
            MasterClient.copy(p);
            if (actor instanceof StyleBoss) SHAPES.put(actor,pose);
        }
        if (model instanceof HumanoidModel<?> h) h.hat.copyFrom(h.head);
        if (!actor.isInvisible()) MobWeapons.draw(actor,f,pose,parts,stack,buffers,light,partial,now);
    }

    private static final Map<LivingEntity,Pose> SHAPES = new WeakHashMap<>();

    /** The weapons once more, for a second body at another place. */
    static void again(LivingEntity actor, PlayerModel<?> m, com.mojang.blaze3d.vertex.PoseStack stack,
                      net.minecraft.client.renderer.MultiBufferSource buffers, int light, float partial) {
        MobFrame f = current(actor);
        Pose pose = SHAPES.get(actor);
        if (f == null || pose == null) return;
        MobWeapons.draw(actor,f,pose,new ModelPart[]{m.body,m.head,m.rightArm,m.leftArm,m.rightLeg,m.leftLeg},stack,buffers,light,partial,
                actor.level().getGameTime()+partial);
    }

    /** A master holds the blade back. The clip waits at the top and then goes on as fast as ever. */
    private static double held(LivingEntity actor, MobFrame f, double age) {
        if (!(actor instanceof StyleBoss) || f.action().equals("presas") || f.action().equals("garca") || f.action().equals("awaken")) return age;
        double contact = f.contact()-f.start(), own = StyleBoss.natural(f.style(),f.action(),f.combo());
        if (f.action().startsWith("=") && own > 0 && contact < own) return age < contact ? age*own/Math.max(1,contact) : own+age-contact;
        if (own <= 0 || contact <= own+.5) return age;
        double top = own*.55, drop = own-top;
        if (age < top*1.6) return age/1.6;
        if (age < contact-drop) return top+.25*(age-top*1.6)/Math.max(1,contact-drop-top*1.6);
        return own-(contact-age);
    }

    private static void moods(LivingEntity actor, PlayerModel<?> m, MobFrame f, double now) {
        double t = now-f.start();
        if (f.action().equals("kneel")) {
            float k = (float)Math.clamp(Math.min(t/5,(f.end()-now)/6),0,1);
            MasterClient.kneel(m,k*k*(3-2*k),(float)Math.sin(now*.16));
        } else if (f.action().equals("despertar")) {
            double hit = f.contact()-f.start();
            float in = (float)Math.clamp(t/Math.max(1,hit*.5),0,1), open = (float)Math.clamp((t-hit)/2.5,0,1);
            float out = (float)Math.clamp((f.end()-now)/5,0,1);
            MasterClient.burst(m,in*in*(3-2*in)*(1-open),open*out,(float)Math.sin(now*2.6));
        } else if (f.action().equals("parried")) {
            float k = (float)(Math.min(1,t/2)*Math.clamp((f.end()-now)/9,0,1));
            MasterClient.bend(m,-22*k);
            m.rightArm.xRot -= 1.9f*k; m.rightArm.zRot += .8f*k;
            m.leftArm.xRot -= 1.3f*k; m.leftArm.zRot -= .9f*k;
            m.head.yRot += .4f*k;
        }
    }

    private static void save(ModelPart part,List<Runnable> undo) {
        var pose = part.storePose();
        boolean visible = part.visible;
        float x = part.xScale, y = part.yScale, z = part.zScale;
        undo.add(() -> {
            part.loadPose(pose);
            part.visible = visible;
            part.xScale = x; part.yScale = y; part.zScale = z;
        });
    }

    static void bars(RenderLivingEvent.Post<?,?> e) {
        var actor = e.getEntity();
        var undo = restores.remove(actor);
        if (undo != null) undo.forEach(Runnable::run);
        MobFrame f = current(actor);
        var mc = Minecraft.getInstance();
        if (actor instanceof StyleBoss || actor instanceof StyleMaster) return;
        if (f == null || f.action().equals("rest") || mc.player == null || actor.isInvisibleTo(mc.player)
                || actor.distanceToSqr(mc.player)>32*32 || !actor.isAlive()) return;
        var stack = e.getPoseStack();
        stack.pushPose();
        stack.translate(0,actor.getBbHeight()+.65,0);
        stack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        stack.scale(.022f,-.022f,.022f);
        var matrix = stack.last().pose();
        var out = e.getMultiBufferSource().getBuffer(RenderType.textBackground());
        long left = f.awakeUntil() - actor.level().getGameTime();
        float power = "awaken".equals(f.action()) ? 1 : left > 0 ? (float)left/f.duration() : (float)f.charge()/f.required();
        rect(out,matrix,-24,-5,24,5,0xe6121522);
        stack.translate(0,0,.35);
        rect(out,matrix,-23,-4,-23+46f*f.energy()/SantoryuSkills.MAX_ENERGY,-1,0xff43dcde);
        rect(out,matrix,-23,0,-23+46*Math.clamp(power,0,1),4,
                left > 0 ? 0xffffce50 : power >= 1 ? 0xfffff3aa : 0xffb483ff);
        stack.popPose();
    }

    private static void rect(com.mojang.blaze3d.vertex.VertexConsumer out, Matrix4f m,
                             float x,float y,float r,float b,int color) {
        if (r <= x) return;
        out.addVertex(m,x,y,0).setColor(color).setLight(15728880);
        out.addVertex(m,x,b,0).setColor(color).setLight(15728880);
        out.addVertex(m,r,b,0).setColor(color).setLight(15728880);
        out.addVertex(m,r,y,0).setColor(color).setLight(15728880);
    }
}
