package fightingarts.client;

import com.mojang.blaze3d.vertex.*;
import fightingarts.*;
import java.util.function.DoubleFunction;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.KungFu.*;
import static java.lang.Math.*;

/** World-space water. Cross sections share vertices along the curve, with a pale crest and deep keel. */
final class KungFuWater {
    private static final Minecraft MC=Minecraft.getInstance();
    private static final Vec3 UP=new Vec3(0,1,0);
    private static final int[] WATER={0x8effff,0xf3fff9,0x58d9ff,0x228edf,0x284ace,0x53c5fc};
    private final PoseStack pose;
    private final VertexConsumer out;
    private final double now;
    private final float partial;
    private final Vec3 eye;
    private KungFuWater(PoseStack pose,MultiBufferSource.BufferSource buffers,Camera camera,double now,float partial) {
        this.pose=pose; this.now=now; this.partial=partial; eye=camera.getPosition();
        out=buffers.getBuffer(WaterLayer.DEPTH);
    }
    private static final ResourceLocation GRAIN=ResourceLocation.withDefaultNamespace("block/calcite");
    private static final ResourceLocation VAPOR=ResourceLocation.withDefaultNamespace("block/white_wool");
    private final TextureAtlasSprite grain=MC.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(GRAIN);
    private final TextureAtlasSprite vapor=MC.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(VAPOR);
    // Clouds are drawn after particles. The stock emissive layer only writes
    // color, so a distant cloud can otherwise paint over the entire mesh.
    private static final class WaterLayer extends RenderType {
        static final RenderType DEPTH=create("kungfu_water",DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,65536,false,true,CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                        .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS,false,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .setCullState(NO_CULL)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(false));
        private WaterLayer() {
            super("kungfu_water",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,
                    65536,false,true,()->{},()->{});
        }
    }
    static void render(PoseStack pose,MultiBufferSource.BufferSource buffers,Camera camera,double now,float partial) {
        if(KungFuClient.effects.isEmpty() && MC.level.players().stream().noneMatch(p->KungFuClient.state(p)!=null)) return;
        var water=new KungFuWater(pose,buffers,camera,now,partial);
        for(var p:MC.level.players()) {
            if(p.distanceToSqr(water.eye)>64*64 || p.isInvisibleTo(MC.player)) continue;
            var s=AnimationRenderer.STATES.get(p.getUUID());
            if(s!=null && s.style()==StyleId.KUNGFU) water.actor(p,s,KungFuClient.state(p));
        }
        for(var f:KungFuClient.effects) water.effect(f);
        buffers.endBatch(WaterLayer.DEPTH);
    }
    private static Vec3 polar(double a,double r,double y) { return new Vec3(cos(a)*r,y,sin(a)*r); }
    private record Sample(double at, Vec3 tip, long start) {}
    private static final java.util.Map<Entity,java.util.ArrayDeque<Sample>> trails=new java.util.WeakHashMap<>();
    static void trace(Entity p,Status k,Vec3 tip,float partial) {
        double time=p.level().getGameTime()+partial;
        var q=trails.computeIfAbsent(p,x->new java.util.ArrayDeque<>());
        if(!q.isEmpty() && (q.getLast().start!=k.start() || q.getLast().tip.distanceToSqr(tip)>4)) q.clear();
        if(q.isEmpty() || time-q.getLast().at>=.18) q.addLast(new Sample(time,tip,k.start()));
        while(q.size()>24) q.removeFirst();
    }
    private void ribbon(Entity p,boolean wet) {
        var q=trails.get(p);
        if(q==null) return;
        while(!q.isEmpty() && now-q.getFirst().at>3.6) q.removeFirst();
        Sample prev=null;
        Vec3 edge=null;
        for(var s:q) {
            Vec3 inside=s.tip.lerp(p.getPosition(partial).add(0,1,0),.29);
            if(prev!=null) {
                double a=ease(1-(now-s.at)/3.6);
                point(prev.tip,0xffffff,a*.84,grain,0,0); point(s.tip,0xeaffff,a*.95,grain,1,0);
                point(inside,wet?0x257aff:0xe0e7ed,.04*a,grain,1,1); point(edge,wet?0x1445bf:0xe0e7ed,.04*a,grain,0,1);
                Vec3 start=prev.tip;
                tube(u->start.lerp(s.tip,u),3,.037*a,.82*a,wet?0x50ddff:0xfffefa);
            }
            prev=s;edge=inside;
        }
    }
    // Each lobe is a small stepped volume. Cache its exposed faces once, then
    // roll the lobes out from the collision and let the outer edges break up.
    private record SmokeFace(int a,int b,int c,int d,int color) {}
    private static final int[] WIDTH={2,4,5,6,6,6,5,4,2};
    private static final java.util.List<SmokeFace> SMOKE=smokeMesh();
    private static java.util.List<SmokeFace> smokeMesh() {
        var faces=new java.util.ArrayList<SmokeFace>();
        for(int i=0;i<WIDTH.length;i++) {
            int y=i*8;
            for(int j=0;j<8;j++) {
                int k=(j+1)%8;
                int color=i>=6?0xfff7e3:i>=4?0xe5ded2:i>=2?0xb7b0ac:0x837f85;
                if(i>0) faces.add(new SmokeFace(y-8+j,y-8+k,y+k,y+j,color));
                if(i==0 || i==8) faces.add(new SmokeFace(y+j,y+k,72+i/8,72+i/8,color));
            }
        }
        return faces;
    }
    private final Vec3[] cloudVertices=new Vec3[74];
    private void puff(Vec3 c,double r,double alpha) {
        if(r<.035 || alpha<.05) return;
        for(int i=0;i<9;i++) for(int j=0;j<8;j++) {
            double a=(j+.5)*PI/4;
            cloudVertices[i*8+j]=c.add(polar(a,r*WIDTH[i]/6.,(i-4)*r*.22));
        }
        cloudVertices[72]=c.add(0,-.88*r,0);
        cloudVertices[73]=c.add(0,.88*r,0);
        for(var f:SMOKE) {
            float u=(f.a%8)/8f,v=(f.a/8)/10f;
            surface(vapor,cloudVertices[f.a],cloudVertices[f.b],cloudVertices[f.c],cloudVertices[f.d],
                    f.color,alpha,u,u+.125f,v,v+.1f);
        }
    }
    private void cloud(Fx f,double t) { cloud(f,t,1.28); }
    private void cloud(Fx f,double t,double radius) {
        boolean drag=f.kind()==Effect.DRAG, wall=f.kind()==Effect.WALL;
        Vec3 back=f.to().multiply(-1,0,-1).normalize(), side=back.cross(UP);
        double seed=f.start()*2.39996;
        int count=drag?4:wall?32:20;
        if(f.from().distanceToSqr(eye)>32*32) count/=2;
        for(int i=0;i<count;i++) {
            double u=max(0,t-.025*(i%5)), a=seed+i*2.4;
            double spread=1-pow(1-u,5),lift=u*(.7+.3*sin(a));
            double size=(drag?.28:.78)*(.77+.26*cos(a*3))*(.25+.88*spread)*(1-ease((t-.56)/.44)*.72);
            Vec3 c=f.from();
            if(drag) {
                c=c.add(side.scale((i%2==0?1:-1)*(.24+.48*spread)))
                     .add(back.scale(.18*i+u*.45)).add(0,.08+.47*lift+.14*sin(a+5*u),0);
            } else if(wall) {
                // Two rolling fronts deflected back along the surface.
                double band=i%3==0?.46:1;
                c=c.add(side.scale(cos(a)*spread*band*(1.35+.55*sin(3*a))))
                     .add(back.scale(.2+spread*(.65+.57*cos(2*a))))
                     .add(0,.2+spread*(.96+.88*band*sin(a))+lift*1.9,0);
            } else c=c.add(polar(a,spread*(radius+.65*sin(4*a)),.13+.95*lift));
            double fade=1-ease((t-.48)/.52);
            puff(c,size,.98*fade);
            if(!drag || i<2) puff(c.add(polar(a+4*u,size*.78,size*(.42+.36*sin(a+5*u)))),size*.61,.94*fade);
        }
    }
    private void actor(Entity p,StyleState s,Status k) {
        Vec3 feet=p.getPosition(partial);
        ribbon(p,s.mode()==StyleMode.AWAKENED);
        boolean scene=s.phase().equals(StyleService.AWAKENING);
        double t=(now-s.phaseStart())/20.;
        if(scene || s.mode()==StyleMode.AWAKENED && s.phase().equals("ACTIVE")) {
            boolean launched=k!=null && k.action()==6 && !k.fist();
            if(!launched) {
                boolean fp=p==MC.player && MC.options.getCameraType().isFirstPerson();
                for(int i=0;i<3;i++) {
                    double phi=i*2*PI/3+now*.056;
                    double emerge=scene?ease((t-.29-i*.085)/1.15):1;
                    double lift=scene?height(t):0;
                    double size=scene?1+1.3*ease((t-.29)/.45)*(1-ease((t-2.25)/.45)):1;
                    Vec3 root=feet.add(polar(i*2*PI/3,1.65,-lift+.03));
                    if(scene && t>.29 && t<2.65) puddle(root,.75*ease((t-.29)*5),1-ease((t-2.25)/.4));
                    if(emerge<=0) continue;
                    double detach=scene?ease((t-1.05)/.58):1;
                    DoubleFunction<Vec3> path=u->{
                        double v=u*emerge;
                        Vec3 orbit=feet.add(polar(phi+v*4.7+.13*sin(v*9+phi),size*(.68+.29*sin(v*6+phi)),
                                .91+size*(v*1.5-.77+.22*sin(phi+v*7)+.05*sin(v*17+phi))));
                        return root.lerp(orbit,detach+(1-detach)*v);
                    };
                    if(!fp || scene) tube(path,24,.117*size*emerge,.81,0);
                    if(!fp && eye.distanceToSqr(feet)<24*24) {
                        tube(u->path.apply(u).add(polar(phi+u*12,.135*size,.09*sin(u*15+phi))),
                                20,.018*size*emerge,.72,0xb7faff);
                        for(int j=0;j<5;j++) {
                            double v=(now*.019+j*.2)%1;
                            drop(path.apply(v).add(polar(phi+v*7,.27*size,.19*sin(v*20))),
                                    size*emerge*(.014+.018*sin(v*PI)),.85);
                        }
                    }
                }
            }
        }
        if(k!=null && k.action()==6 && k.fist()) {
            Vec3 look=p.getViewVector(partial), hub=p.getEyePosition(partial).add(look.scale(1.24));
            Vec3 x=dropOffset(look,0), y=x.cross(look);
            tube(u->hub.add(x.scale(cos(u*2*PI))).add(y.scale(sin(u*2*PI))),36,.025,.65,0);
            int n=(int)((now-k.start())/2);
            for(int i=0;i<10;i++) {
                Vec3 pos=hub.add(dropOffset(look,n+i));
                drop(pos,.09+.023*sin(now+i),.96);
            }
        }
    }
    private void effect(Fx f) {
        double age=now-f.start(), t=age/f.duration();
        if(t<0 || t>=1) return;
        Entity target=MC.level.getEntity(f.target());
        Vec3 from=f.from(), to=f.to();
        Vec3 feet=target==null?to:target.getPosition(partial);
        Vec3 head=target==null?to:target.getEyePosition(partial);
        if(from.distanceToSqr(eye)>80*80 && feet.distanceToSqr(eye)>80*80) return;
        double fade=1-ease((t-.65)/.35);
        switch(f.kind()) {
            case WAVE -> {
                cloud(f,t,2.25);
                for(int i=0;i<3;i++) ring(from.add(0,.08+i*.15,0),max(.01,age*1.25-i*.48),.18-i*.04,fade);
            }
            case JUMP -> {
                cloud(f,t,1.15);
                tube(u->from.add(polar(u*2*PI,t*2,.09+.12*sin(8*u))),28,.06,fade*.56,0xfffcf0);
            }
            case WATER,WIND,PALM,HEEL -> {
                boolean air=f.kind()==Effect.WIND || f.kind()==Effect.PALM;
                Vec3 axis=to.normalize(), x=SkillMesh.facingSide(axis,UP), y=axis.cross(x);
                double strength=f.kind()==Effect.PALM?1.6:1;
                for(int i=0;i<5;i++) {
                    double phase=i*2.4+t*2.6, spread=(.17+.065*i+.48*t)*strength;
                    tube(u->{
                        double a=phase+u*2.7;
                        double r=spread*(.34+.66*u);
                        return from.add(axis.scale((.12+1.4*t+u*1.28)*strength))
                                .add(x.scale(r*cos(a))).add(y.scale(r*sin(a)));
                    },16,.038*strength,fade*(air?.42:.78),air?0xf5f7f6:0);
                }
                Vec3 center=from.add(axis.scale((.8+1.7*t)*strength));
                double r=strength*(.15+.91*sqrt(t));
                tube(u->center.add(x.scale(r*cos(2*PI*u))).add(y.scale(r*sin(2*PI*u))),32,
                        .047*strength,fade*(air?.34:.68),air?0xfafafa:0);
            }
            case PIN -> {
                for(int i=0;i<3;i++) {
                    double y=.16+i*.105+.064*sin(now*.44+i);
                    ring(feet.add(0,y,0),.85-.47*ease((t-.75)/.23),.085,fade);
                }
            }
            case SLAM,DRAG,WALL,SPLASH -> {
                if(f.kind()!=Effect.SPLASH) {
                    cloud(f,f.kind()==Effect.SLAM?min(1,age/16):t);
                    break;
                }
                int count=22;
                for(int i=0;i<count;i++) {
                    Vec3 dir=polar(i*2.39996,.65+.45*sin(i),.3+(i%4)*.38);
                    double r=2.1*(1-pow(1-t,2));
                    Vec3 pos=from.add(dir.scale(r)).add(0,-.85*t*t,0);
                    tube(u->pos.add(dir.scale(u*.36)),4,.084*fade,fade,0);
                }
            }
            case DROWN -> {
                if(target==null || !target.isAlive()) break;
                for(int i=0;i<7;i++) {
                    double u=(age*.053+i*.143)%1;
                    drop(head.add(polar(i*2.4+age*.08,.43,u-.52)),.055*sin(u*PI),fade*.8);
                }
                double travel=ease(age/10), alpha=target==MC.player?.19:.69;
                if(age<16) tube(u->from.lerp(head,u*travel).add(0,sin(u*PI)*1.6,0),18,.15,1-ease((age-10)/6),0);
                if(age>5) for(int i=0;i<2;i++) {
                    double a=now*.22+i*PI;
                    tube(u->head.add(polar(a+u*6,.36,.28*sin(u*6+a))),16,.12,alpha*fade,0);
                }
            }
            case POOL -> {
                if(age<9) tube(u->from.lerp(to,u*ease(age/8)).add(0,sin(u*PI)*1.5,0),16,.14,1-t,0);
                puddle(to,POOL_RADIUS*ease(age/10),1-ease((t-.94)/.06));
                for(int i=0;i<3;i++){
                    double u=(age/30+i/3.)%1;
                    ring(to.add(0,.045,0),u*POOL_RADIUS,.042,fade*sin(PI*u));
                }
            }
            case RISE -> {
                double rise=ease(age/9.);
                dragon(u->from.lerp(head,u*rise).add(polar(3*u+age*.12,1.6*(1-u),sin(PI*u)*1.5-1+rise)),.24*rise,fade);
            }
            case DRAGONS -> {
                if(target==null || !target.isAlive()) break;
                for(int i=0;i<KungFu.DRAGONS;i++) {
                    double phase=i*2*PI/3+age*.128, hit=39+i*7;
                    if(age>=hit+4) continue;
                    double flight=ease(age/12), coil=ease((age-10)/5), squeeze=ease((age-18)/6);
                    double ascent=ease((age-hit+9)/9);
                    final int lane=i;
                    Vec3 base=feet.add(0,-10*ease((age-25)/10),0);
                    DoubleFunction<Vec3> path=u->{
                        Vec3 missile=from.lerp(head,u*flight).add(polar(phase+u*1.45,1.35*flight,
                                (lane-1)*.72+sin(u*PI)*.66));
                        // Bend the neck inward for the bite without collapsing the coils.
                        double bite=ease((u-.72)/.4);
                        Vec3 loop=base.add(polar(phase+u*3.8,1.85-squeeze*.83-.54*bite,
                                .32+lane*.94+u*.68+.15*sin(phase+u*6)));
                        Vec3 rise=base.lerp(head,Math.max(0,1-(1-u)*.6)).add(polar(phase+u*2.9,1.72*(1-u),0));
                        return missile.lerp(loop,coil).lerp(rise,ascent);
                    };
                    dragon(path,.22*ease(age/6),1-ease((age-hit)/4));
                }
            }
            case SURGE,RAIN -> {
                Vec3 d=to.subtract(from);
                double size=f.kind()==Effect.RAIN?.12:.36;
                tube(u->from.lerp(to,u),8,size*(1-.65*t),fade,0);
                drop(to,size*(1-t),fade);
                for(int i=0;i<4;i++) drop(from.lerp(to,i*.24).add(polar(age+i*2,size*.93,.06*sin(i+age))),size*.23,fade);
                if(f.kind()==Effect.SURGE) {
                    Vec3 right=SkillMesh.facingSide(d,UP);
                    tube(u->from.lerp(to,u).add(right.scale(sin(u*7+age)*.4)).add(0,cos(u*7+age)*.4,0),14,.056,fade,0);
                }
            }
        }
    }
    // A continuous tapered spine. Parallel transport keeps the crest upright
    // through the vertical strike, independent of the observer's position.
    private static final int[] SCALES={0x72efff,0x25cbee,0x197bc4,0x194697,0x8ae5ef,0xecffed,0x8ae5ef,0x194697,0x197bc4,0x25cbee};
    private void dragon(DoubleFunction<Vec3> path,double radius,double alpha) {
        if(radius<.025 || alpha<.04) return;
        Vec3 prev=path.apply(0), forward=path.apply(.04).subtract(prev).normalize();
        Vec3 right=SkillMesh.facingSide(forward,UP);
        Vec3[] a=new Vec3[10], b=new Vec3[10];
        Vec3 up=UP;
        for(int i=0;i<=32;i++) {
            double u=i/32.;
            Vec3 center=path.apply(u);
            Vec3 tangent=path.apply(min(1,u+.018)).subtract(path.apply(max(0,u-.018)));
            if(tangent.lengthSqr()>1e-8) forward=tangent.normalize();
            up=right.cross(forward).normalize();
            if(i==0 && up.y<0) up=up.reverse();
            right=forward.cross(up).normalize();
            double r=radius*(.05+.95*sqrt(u))*(1+.05*cos(14*PI*u-now*.4));
            for(int j=0;j<10;j++) {
                double theta=j*PI/5;
                b[j]=center.add(up.scale(cos(theta)*r)).add(right.scale(sin(theta)*r));
            }
            if(i>0) {
                for(int j=0;j<10;j++) {
                    int k=(j+1)%10;
                    int color=(j==2 || j==7) && i%4==1?0x55def8:SCALES[j];
                    surface(grain,a[j],a[k],b[k],b[j],color,alpha,j/10f,(j+1)/10f,(i-1)%8/8f,((i-1)%8+1)/8f);
                }
                if(i%2==0 && i>4) {
                    for(int side=-1;side<=1;side+=2) {
                        Vec3 scale=center.add(right.scale(side*r*1.03));
                        Vec3 front=scale.add(forward.scale(.36*r));
                        Vec3 rear=scale.subtract(forward.scale(.76*r));
                        Vec3 middle=scale.add(right.scale(.12*r*side));
                        face(front,scale.add(up.scale(.41*r)),rear,middle,0x58ecf4,alpha);
                        face(front,middle,rear,scale.subtract(up.scale(.41*r)),0x1467b8,alpha);
                    }
                }
                if(i%3==0) {
                    Vec3 peak=center.add(up.scale(r*1.76)).subtract(forward.scale(r*1.45));
                    face(a[9],b[0],peak,peak,0x2e9ed9,alpha);
                    face(b[0],a[1],peak,peak,0xabffff,alpha);
                }
            }
            var tmp=a;a=b;b=tmp;prev=center;
        }
        double head=radius*1.24;
        new Head(prev,forward.scale(head),up.scale(head),right.scale(head),alpha).render();
    }
    private void face(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,double alpha) {
        surface(grain,a,b,c,d,color,alpha,0,.5f,0,.5f);
    }
    private void surface(TextureAtlasSprite tile,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,double alpha,
                         float u0,float u1,float v0,float v1) {
        point(a,color,alpha,tile,u0,v0);point(b,color,alpha,tile,u1,v0);
        point(c,color,alpha,tile,u1,v1);point(d,color,alpha,tile,u0,v1);
    }

    // Coordinates are in neck radii, positive X follows the bite.
    private final class Head {
        final Vec3 origin,x,y,z;
        final double alpha;
        Head(Vec3 origin,Vec3 x,Vec3 y,Vec3 z,double alpha) {
            this.origin=origin;this.x=x;this.y=y;this.z=z;this.alpha=alpha;
        }
        Vec3 at(double a,double b,double c) {
            return origin.add(x.scale(a)).add(y.scale(b)).add(z.scale(c));
        }
        void box(double a,double b,double c,double l,double h,double w,int top,int side,int bottom) {
            Vec3 o=at(a-l/2,b-h/2,c-w/2),dx=x.scale(l),dy=y.scale(h),dz=z.scale(w);
            Vec3 e=o.add(dx),f=e.add(dz),g=o.add(dz);
            Vec3 i=o.add(dy),j=e.add(dy),k=f.add(dy),m=g.add(dy);
            face(i,m,k,j,top,alpha);face(o,e,f,g,bottom,alpha);
            face(o,i,j,e,side,alpha);face(g,f,k,m,side,alpha);
            face(e,j,k,f,side,alpha);face(o,g,m,i,bottom,alpha);
        }
        void render() {
            int ice=0xc3fff5,blue=0x188ec9,deep=0x103875,foam=0xf1ffff,gold=0xffcd58;
            double open=.23+.32*(1+sin(now*.54));
            box(.18,.18,0,2.25,2.05,2.48,0x53ddf6,blue,deep);
            box(1.86,.02,0,1.75,.92,1.88,0x59ecf5,0x177bbc,deep);
            box(1.63,-.68-open,0,2.1,.42,1.78,deep,ice,0x329aba);
            box(2.63,.27,0,.5,.64,2,ice,blue,deep);
            for(int s:new int[]{-1,1}) {
                box(2.7,.6,s*.56,.34,.13,.35,deep,deep,deep);
                box(.94,.38,s*1.16,.97,.68,.38,deep,deep,deep);
                box(1.12,.36,s*1.26,.7,.37,.27,foam,gold,gold);
                box(1.25,.36,s*1.41,.16,.34,.08,deep,deep,deep);
                box(.57,.8,s*1.21,1.74,.35,.57,foam,ice,blue);
                box(-.44,1.1,s*1.13,.98,.42,.58,foam,ice,blue);
                box(2.23,-.66,s*.73,.29,.55,.26,foam,foam,ice);
                box(1.72,-.55,s*.73,.24,.3,.24,foam,foam,ice);
                // Branching horns and three swept cheek fins.
                box(-.54,1.55,s*.75,.5,.84,.43,foam,gold,0xc38433);
                box(-1.16,1.88,s*.75,1.58,.38,.4,foam,gold,0xc38433);
                box(-1.81,2.24,s*.75,.32,.67,.32,foam,gold,gold);
                box(-.97,2.23,s*.75,.28,.58,.32,foam,gold,gold);
                for(int k=0;k<3;k++) {
                    double h=.46-k*.56;
                    box(-.98,h,s*1.14,1.58-k*.23,.48,.51,ice,0x37cbeb,blue);
                    box(-1.86+k*.22,h+.2,s*1.23,.76,.36,.38,foam,ice,blue);
                }
                tube(u->at(2.56-4.3*u,.1+.69*sin(2*PI*u+now*.18)*u,s*(.88+1.55*sin(2.5*u))),
                        12,x.length()*.105,alpha,0xffed9b);
            }
        }
    }
    private void puddle(Vec3 pos,double r,double alpha) {
        for(int i=0;i<28;i++) {
            Vec3 a=pos.add(polar(i*PI/14,r,0)), b=pos.add(polar((i+1)*PI/14,r,0));
            double angle=(i+1)*PI/14+now*.012;
            point(pos,0x1454bb,.21*alpha,grain,.5f,.5f);
            point(b,0x2bbffd,.49*alpha,grain,(float)(.5+.5*cos(angle)),(float)(.5+.5*sin(angle)));
            angle-=PI/14;
            point(a,0x279aff,.48*alpha,grain,(float)(.5+.5*cos(angle)),(float)(.5+.5*sin(angle)));
            point(pos,0x1454bb,.21*alpha,grain,.5f,.5f);
        }
        ring(pos,r,.039,alpha);
        ring(pos,r*((now%26)/26),.018,.66*alpha);
    }
    private void ring(Vec3 at,double r,double w,double alpha) {
        tube(u->at.add(polar(u*PI*2,r,0)),Math.clamp((int)(r*14),22,104),w,alpha,0);
    }
    private void drop(Vec3 pos,double radius,double alpha) {
        tube(u->pos.add(0,(u-.5)*radius*2.7,0),6,radius,alpha,0);
    }
    private void tube(DoubleFunction<Vec3> path,int count,double radius,double alpha,int tint) {
        if(alpha<.015 || radius<.001) return;
        Vec3[] prev=new Vec3[6], next=new Vec3[6];
        Vec3 center=path.apply(0), tangent=path.apply(1./count).subtract(center).normalize();
        Vec3 side=SkillMesh.facingSide(tangent,UP);
        for(int i=0;i<=count;i++) {
            double u=i/(double)count;
            Vec3 ahead=path.apply(min(1,(i+1.)/count));
            if(i<count && ahead.distanceToSqr(center)>1e-8) tangent=ahead.subtract(center).normalize();
            Vec3 normal=tangent.cross(side).normalize();
            side=normal.cross(tangent).normalize();
            double rad=radius*pow(max(0,sin(PI*u)),.52)*(.93+.18*cos(21*u-now*.5)+.09*sin(38*u+now*.15));
            for(int n=0;n<6;n++) {
                double a=PI*n/3+.32*sin(u*9+now*.18);
                next[n]=center.add(side.scale(rad*cos(a))).add(normal.scale(rad*sin(a)));
            }
            if(i>0) for(int n=0;n<6;n++) {
                int m=(n+1)%6, color=tint!=0?tint:WATER[(n+(int)(u*3+now*.09))%6];
                float flow=(float)((i-1-now*.24)%8+8)%8/16f;
                surface(grain,prev[n],prev[m],next[m],next[n],color,alpha,n/6f,(n+1)/6f,flow,flow+.0625f);
            }
            var tmp=prev;prev=next;next=tmp;center=ahead;
        }
    }
    private void point(Vec3 p,int color,double opacity,TextureAtlasSprite tile,float u,float v) {
        double distance=eye.distanceToSqr(p);
        if(distance<1.3) opacity*=ease((sqrt(distance)-.42)/.72);
        out.addVertex(pose.last(),(float)p.x,(float)p.y,(float)p.z)
                .setColor(color>>16&255,color>>8&255,color&255,(int)(255*clamp(opacity,0,1)))
                .setUv(tile.getU(.03125f+u*.9375f),tile.getV(.03125f+v*.9375f)).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(0xf000f0).setNormal(pose.last(),0,1,0);
    }
}

