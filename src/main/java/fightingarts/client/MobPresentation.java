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

    static void receive(MobFrame frame) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(frame.id()) instanceof Mob mob)
                || !mob.getUUID().equals(frame.uuid())) return;
        if ("stop".equals(frame.action())) frames.remove(mob);
        else frames.put(mob,frame);
    }

    static Track track(StyleId style, String name) {
        return switch (style) {
            case KUNGFU -> KungFuAnimation.mobTrack(name);
            case SANTORYU -> AnimationRenderer.mobTrack(name);
            case HIGHWOOD -> HighwoodAnimation.mobTrack(name);
            case ESGRIMA -> EsgrimaAnimation.mobTrack(name);
            case ENXADA -> EnxadaAnimation.mobTrack(name);
            case MATERIA -> MatterAnimation.mobTrack(name);
        };
    }

    static String clip(MobFrame f, boolean hit) {
        return switch (f.action()) {
            case "guard","parry" -> hit ? "defend_loop" : "defend_start";
            case "dash","corrida" -> "run";
            case "awaken" -> f.style() == StyleId.MATERIA ? "enter_mode_full_matter" : "enter_mode_full";
            case "basic" -> switch (f.style()) {
                case ESGRIMA -> "hit" + (f.combo()+1);
                case MATERIA -> "hit_combo" + (f.combo()+1) + (hit ? "_final" : "_inicio");
                case KUNGFU -> f.empowered() ? (f.combo()==1 ? "hit_combopunch2" : "hit_combopunch")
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
            case "barragem" -> hit ? "hit_combo2" : "hit_combo1";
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
            case "alma" -> "requiem";
            case "cantiga" -> "lullaby";
            case "silencio" -> "hush";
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
        String gait = actor.walkAnimation.speed() > .04f ? "walk" : "idle";
        Track base = track(f.style(),gait);
        Pose pose = base.clip.sample((actor.tickCount + partial)/20.);
        if (active) {
            String name = clip(f,hit);
            var motion = track(f.style(),name).clip;
            if (motion != null) {
                boolean split = !clip(f,false).equals(clip(f,true));
                double t = hit ? (now-f.contact())/Math.max(1,f.end()-f.contact())
                        : (now-f.start())/Math.max(1,f.contact()-f.start());
                if (!split) t = hit ? .55 + .45*t : .55*t;
                float blend = (float)Math.clamp(Math.min(now-f.start(),f.end()-now)/2,0,1);
                pose = pose.mix(motion.sampleOnce(motion.length()*t),blend);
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
        for (int i=0;i<parts.length;i++) {
            ModelPart part = parts[i];
            save(part,undo);
            part.resetPose();
            if (model instanceof IllagerModel<?> && (i==2 || i==3)) part.visible = true;
            modelBone(part,bones[i],world,bind);
        }
        if (f.action().equals("dash")) CombatContactWorld.stridePose(actor,partial,parts[0],parts[5],parts[4]);
        if (model instanceof HumanoidModel<?> h) h.hat.copyFrom(h.head);
        if (!actor.isInvisible()) MobWeapons.draw(actor,f,pose,parts,stack,buffers,light,partial,now);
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
        if (f == null || mc.player == null || actor.isInvisibleTo(mc.player)
                || actor.distanceToSqr(mc.player)>32*32 || !actor.isAlive()) return;
        var stack = e.getPoseStack();
        stack.pushPose();
        stack.translate(0,actor.getBbHeight()+.65,0);
        stack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        stack.scale(.022f,-.022f,.022f);
        var matrix = stack.last().pose();
        var out = e.getMultiBufferSource().getBuffer(RenderType.textBackground());
        long left = f.awakeUntil() - actor.level().getGameTime();
        float power = left > 0 ? (float)left/f.duration() : (float)f.charge()/f.required();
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
