package fightingarts.client;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.SantoryuSkills;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.SantoryuFx;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

final class RiftDragon {
    private static final Minecraft MC=Minecraft.getInstance();
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("fightingarts",path);}
    private static ResourceLocation texture(String name){return id("textures/effect/"+name+".png");}
    private static final ResourceLocation SKIN=texture("rift_scales");
    private static final Map<Integer,Flight> flights=new HashMap<>();
    private static List<List<ModelPart.Cube>> bones;
    private static Object resources;
    private static final class Flight {
        final List<Vec3> path = new ArrayList<>(), body = new ArrayList<>();
        final long born;
        long updated;
        boolean finished;
        Flight(Vec3 start, long born) {
            path.add(start);
            this.born = this.updated = born;
        }
    }
    static void clear(){flights.clear();}
    static void event(SantoryuSkills.Effect fx){
        long now = MC.level.getGameTime();
        if(fx.kind()==SantoryuSkills.DRAGON){
            flights.put(fx.target(), new Flight(fx.from(), now));
        } else if (fx.kind() == SantoryuSkills.DRAGON_STEP) {
            var flight = flights.computeIfAbsent(fx.target(), id -> new Flight(fx.from(), now - 1));
            flight.path.add(fx.to());
            flight.updated = now;
        } else {
            var flight = flights.get(fx.target());
            if (flight != null) flight.finished = true;
        }
    }
    private static float number(JsonObject cube,String key,int i){return cube.getAsJsonArray(key).get(i).getAsFloat();}
    private static List<List<ModelPart.Cube>> model(){
        if(bones!=null && resources==MC.getResourceManager())return bones;
        resources=MC.getResourceManager();
        var result=new ArrayList<List<ModelPart.Cube>>();
        try(var reader=MC.getResourceManager().openAsReader(id("styles/rift_dragon.geo.json"))){
            var geo=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            for(var item:geo.getAsJsonArray("bones")){
                var bone=item.getAsJsonObject();
                var cubes=new ArrayList<ModelPart.Cube>();
                for(var entry:bone.getAsJsonArray("cubes")){
                    var c=entry.getAsJsonObject();
                    cubes.add(new ModelPart.Cube((int)number(c,"uv",0),(int)number(c,"uv",1),
                        number(c,"origin",0)-number(bone,"pivot",0),
                        number(c,"origin",1)-number(bone,"pivot",1),
                        number(c,"origin",2)-number(bone,"pivot",2),
                        number(c,"size",0),number(c,"size",1),number(c,"size",2),
                        0,0,0,false,64,64,EnumSet.allOf(Direction.class)));
                }
                result.add(cubes);
            }
        }catch(java.io.IOException e){throw new IllegalStateException("Cannot load rift dragon",e);}
        return bones=result;
    }
    private static Vec3 spine(Flight f,double t){
        double sample = Math.clamp(t, 0, f.path.size() - 1);
        int from = (int)sample;
        return f.path.get(from).lerp(f.path.get(Math.min(from + 1, f.path.size() - 1)), sample - from);
    }
    static void render(PoseStack pose,MultiBufferSource buffers,double now){
        flights.values().removeIf(f -> now - f.updated > 27);
        if(flights.isEmpty())return;
        var parts=model();
        var out=buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN));
        for(var f:flights.values()){
            f.body.clear();
            if (f.path.size() < 2) continue;
            double age = now - f.born - 1.5;
            double stop = f.path.size() - 1;
            double t = f.finished ? age : Math.min(age, stop);
            for(int i=0;i<parts.size();i++){
                if(t<0)break;
                double sample=Math.min(t,stop);
                Vec3 tangent=spine(f,sample).subtract(spine(f,Math.max(0,sample-.15))).normalize();
                double speedAtContact=Math.max(.36,spine(f,stop).distanceTo(spine(f,stop-1)));
                double penetration=Math.max(0,t-stop)*speedAtContact;
                if(penetration<.76){
                    Vec3 pos=spine(f,sample).add(tangent.scale(penetration));
                    f.body.add(pos);
                    pose.pushPose();pose.translate(pos.x,pos.y,pos.z);
                    pose.mulPose(Axis.YP.rotation((float)Math.atan2(-tangent.x,-tangent.z)));
                    pose.mulPose(Axis.XP.rotation((float)Math.asin(Math.clamp(tangent.y,-1,1))));
                    pose.mulPose(Axis.ZP.rotation((float)(.14*Math.sin(t*.4))));
                    pose.scale(2.75f,2.75f,2.75f);
                    for(var cube:parts.get(i)){
                        // The lower jaw hinges below the snout, then closes on contact.
                        boolean jaw=i==0 && cube.minY<=-5 && cube.minZ<=-13;
                        if(jaw){
                            pose.pushPose();pose.translate(0,-.21,-.25);
                            pose.mulPose(Axis.XP.rotationDegrees((float)(-21*Math.sin(Math.PI*Math.clamp(t/stop,0,1)))));
                            pose.translate(0,.21,.25);
                        }
                        cube.compile(pose.last(),out,0xf000f0,OverlayTexture.NO_OVERLAY,0xffffffff);
                        if(jaw)pose.popPose();
                    }
                    pose.popPose();
                }
                double speed=spine(f,Math.clamp(t,1,stop)).distanceTo(spine(f,Math.clamp(t,1,stop)-1));
                t-=.86/Math.max(.36,speed);
            }
        }
    }
    /** Wind and lightning around the bodies that were drawn in this frame. */
    static void paint(Pen p){
        for(var f:flights.values()) SantoryuFx.dragonWind(p,f.body,f.finished?Math.clamp((p.now-f.updated)/14,0,1):0);
    }
    static void flush(MultiBufferSource.BufferSource buffers){
        buffers.endBatch(RenderType.entityCutoutNoCull(SKIN));
    }
}
