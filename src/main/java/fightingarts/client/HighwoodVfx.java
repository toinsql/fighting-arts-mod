package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.*;
import java.util.*;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import static fightingarts.Highwood.*;
import static fightingarts.client.HighwoodClient.*;
import static java.lang.Math.*;

/** All envelopes run on the snapshot clock. Billboard accents sit on world-space ribbons and facets. */
final class HighwoodVfx {
    private static final Vec3 Y=new Vec3(0,1,0);
    private static ResourceLocation art(String name) {
        return ResourceLocation.fromNamespaceAndPath("fightingarts","textures/effect/"+name+".png");
    }
    private static ResourceLocation vanilla(String name) {
        return ResourceLocation.withDefaultNamespace("textures/"+name+".png");
    }
    private static final ResourceLocation FLAMES=vanilla("block/fire_0"), FROST=vanilla("block/packed_ice"),
            WEBBING=vanilla("block/cobweb"), SMOKE=art("awakening_clouds"), FLASH=art("spin_spark"),
            EMBERS=art("rift_embers"), CREST=art("awakened_wind"), FILAMENT=art("awakened_filament"),
            IMPACT=art("rift_impact"), LEAF=art("awakened_wave"), WAKE=SkillMesh.SLASH_WAKE, EDGE=SkillMesh.SLASH_EDGE;
    private final PoseStack pose;
    private final MultiBufferSource.BufferSource buffers;
    private final Vec3 eye,right,up;
    private final double now;
    private final Set<ResourceLocation> used=new LinkedHashSet<>();

    HighwoodVfx(PoseStack pose,MultiBufferSource.BufferSource buffers,Camera camera,double now) {
        this.pose=pose; this.buffers=buffers; this.now=now; this.eye=camera.getPosition();
        right=new Vec3(camera.rotation().transform(new Vector3f(1,0,0)));
        up=new Vec3(camera.rotation().transform(new Vector3f(0,1,0)));
    }
    private void quad(ResourceLocation texture,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int tint,double alpha,int frame,int cols,int rows) {
        if(alpha<.015) return;
        used.add(texture);
        var out=buffers.getBuffer(SkillMesh.layer(texture));
        for(int i=0;i<4;i++) {
            Vec3 v=i==0?a:i==1?b:i==2?c:d;
            float u=(frame%cols+(i==1 || i==2?.999f:.001f))/cols;
            float w=(frame/cols+(i<2?.999f:.001f))/rows;
            out.addVertex(pose.last(),(float)v.x,(float)v.y,(float)v.z)
                    .setColor(tint>>16&255,tint>>8&255,tint&255,(int)(255*min(1,alpha)))
                    .setUv(u,w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(0,1,0);
        }
    }
    private void sprite(ResourceLocation texture,Vec3 center,Vec3 x,Vec3 y,int tint,double alpha) {
        quad(texture,center.subtract(x).subtract(y),center.add(x).subtract(y),center.add(x).add(y),
                center.subtract(x).add(y),tint,alpha,0,1,1);
    }
    private void glint(Vec3 at,double r,int tint,double fade) {
        sprite(FLASH,at,right.scale(r),up.scale(r),tint,fade);
        sprite(WAKE,at,right.scale(r*1.6),up.scale(r*.11),0xfff5d9,fade);
    }
    private void dash(Vec3 a,Vec3 b,double width,int tint,double alpha,ResourceLocation texture) {
        Vec3 dir=b.subtract(a);
        if(dir.lengthSqr()<.001 || alpha<.015) return;
        sprite(texture,a.lerp(b,.5),dir.scale(.63),SkillMesh.facingSide(dir,eye.subtract(a)).scale(width),tint,alpha);
    }
    private static Vec3 polar(double a,double r,double y) { return new Vec3(cos(a)*r,y,sin(a)*r); }

    // A tapered, open spiral. The advancing crest is opaque while the trailing edge breaks into wind.
    private void sweep(Vec3 o,Vec3 axis,double angle,double radius,double width,double climb,
                       double arc,int tint,double alpha,ResourceLocation texture) {
        if(radius<=.01 || alpha<.015) return;
        Vec3 x=SkillMesh.facingSide(axis,Y),z=axis.cross(x);
        int steps=radius>3?40:22;
        var knots=new SkillMesh.Knot[steps+1];
        for(int i=0;i<=steps;i++) {
            double u=i/(double)steps,a=angle+arc*u;
            Vec3 radial=x.scale(cos(a)).add(z.scale(sin(a)));
            Vec3 p=o.add(radial.scale(radius*(.83+.17*u))).add(axis.scale(climb*u));
            var side=radial.scale(.75).add(axis.scale(.66)).scale(width*sqrt(sin(PI*u)));
            knots[i]=new SkillMesh.Knot(p,side,(float)u,(float)(alpha*min(1,u*4)));
        }
        used.add(texture);
        SkillMesh.ribbon(pose,buffers,texture,knots,tint);
    }
    private void puff(Vec3 center,double width,int seed,double opacity,int tint) {
        Vec3 x=right.scale(width),y=up.scale(width*.73);
        quad(SMOKE,center.subtract(x).subtract(y),center.add(x).subtract(y),center.add(x).add(y),center.subtract(x).add(y),
                tint,opacity,seed&3,2,2);
    }
    private void arc(Vec3 a,Vec3 b,int seed,double fade) {
        Vec3 last=a,dir=b.subtract(a);
        double size=min(1,dir.length()/4);
        int steps=8;
        for(int i=1;i<=steps;i++) {
            Vec3 next=a.lerp(b,i/(double)steps);
            if(i<steps) next=next.add(polar(seed+2.4*i, (.12+.32*abs(sin(seed+i)))*size,.23*sin(4*i+seed)*size));
            dash(last,next,.24,0x9864ff,.75*fade,WAKE);
            dash(last,next,.082,0xe2e8ff,fade,EDGE);
            if(i%3==0) {
                Vec3 tip=next.add(polar(i*3.8+seed,.8*size,.56));
                dash(next,tip,.11,0xcda3ff,fade,EDGE);
                glint(tip,.24,0xffedff,fade);
            }
            last=next;
        }
    }
    private void crystal(Vec3 o,double h,double r,double lean,double fade) {
        Vec3 pole=o.add(right.scale(lean*h)),peak=pole.add(0,h,0);
        for(int i=0;i<6;i++) {
            Vec3 a=o.add(polar(i*PI/3,r,0)),b=o.add(polar((i+1)*PI/3,r,0));
            Vec3 c=pole.add(polar((i+1)*PI/3,r*.74,h*.65)),d=pole.add(polar(i*PI/3,r*.74,h*.65));
            quad(FROST,a,b,c,d,i%3==0?0x509bf0:i%3==1?0xccffff:0x72d4ff,fade,0,1,1);
            quad(FROST,d,c,peak,peak,i%2==0?0xfeffff:0x94dfff,fade,0,1,1);
        }
        glint(peak,.38,0xafffff,fade);
    }
    private void blast(Vec3 o,double t,double scale) {
        double fade=1-ease((t-.25)/.75),burst=1-pow(1-t,6);
        for(int i=0;i<10;i++) {
            double a=i*2.4;
            Vec3 v=o.add(polar(a,scale*(.36+.72*abs(sin(a)))*burst,scale*(.28+t*(.9+sin(a*3)*.65))));
            puff(v,scale*(.3+.58*burst),i,fade*.91,i%3==0?0xd8ccc3:0x988474);
            Vec3 tip=o.add(polar(a,scale*2.3*burst,scale*burst*(1.25+.91*cos(a))));
            dash(o.lerp(tip,.52+t*.4),tip,.11*scale,0xffb83f,fade,EDGE);
            glint(tip,.14*scale,0xffca53,fade);
        }
        sprite(EMBERS,o.add(0,t*2,0),right.scale(2*scale),up.scale(2*scale),0xffffff,fade);
        if(t<.35) glint(o.add(0,.4,0),scale*2.5,0xffb343,1-t/.35);
    }
    private void impact(Vec3 o,int mask,double t,double scale) {
        if(t<0 || t>=1 || eye.distanceToSqr(o)>80*80) return;
        double fade=1-ease((t-.34)/.66),expand=1-pow(1-t,5);
        scale*=.35+.65*ease(eye.distanceTo(o)/4);
        int tint=HighwoodVisuals.color(mask);
        if(t<.32) {
            glint(o.add(0,.26,0),scale*2,tint,1-t/.32);
            sweep(o.add(0,.16,0),Y,t*6,.24+scale*expand*1.8,.34,0,6.25,0xffefc9,1-t/.32,EDGE);
        }
        if((mask&FIRE)!=0) {
            for(int i=0;i<7;i++) {
                double h=scale*(1.5+.6*sin(i*2.4+now*.51))*fade;
                Vec3 v=o.add(polar(i*2.4,(i%3)*.32*scale,0));
                Vec3 x=right.scale(.42*scale);
                quad(FLAMES,v.subtract(x),v.add(x),v.add(x).add(0,h,0),v.subtract(x).add(0,h,0),
                        0xffffff,fade,(int)(now*.84+i*3)%32,1,32);
                if(i%2==0) puff(v.add(0,scale*(.9+t*1.8),0),scale*(.34+t*.55),i,fade*.72,0x845d4c);
            }
            sprite(EMBERS,o.add(0,scale*(.6+t*1.5),0),right.scale(scale),up.scale(1.4*scale),0xffffff,fade);
        }
        if((mask&ICE)!=0) {
            for(int i=-1;i<=1;i++) crystal(o.add(right.scale(i*.38*scale)),scale*(i==0?2.45:1.36)*expand,
                    .37*scale,.24*i,fade);
            for(int n=0;n<16;n++) {
                Vec3 v=o.add(polar(n*2.4,scale*expand*(.65+.65*abs(cos(n))),.15+scale*sin(PI*t)*(.8+.65*sin(n))));
                glint(v,.22,0xb4ffff,fade);
            }
        }
        if((mask&WIND)!=0) {
            for(int i=0;i<6;i++) {
                double a=i*2.4+t*9;
                sweep(o.add(0,(i*.14+t)*scale,0),Y,a,scale*(.34+expand*(.51+i*.11)),scale*.26,
                        scale*(.75+t),4.65,i%2==0?0xc4ffe6:0xfffce6,fade,CREST);
            }
        }
        if((mask&LIGHTNING)!=0 && t<.64) {
            arc(o.add(0,9,0),o,(int)(now/2),1-t/.64);
            for(int n=0;n<4;n++) arc(o.add(0,.25,0),o.add(polar(n*1.57,scale,.1)),n,fade);
        }
        if((mask&BLAST)!=0) blast(o,t,scale);
        if((mask&WEB)!=0) {
            double size=scale*(.35+.72*expand);
            Vec3 center=o.add(0,size*.81,0);
            for(int i=0;i<3;i++)
                sprite(WEBBING,center,polar(i*1.04,size,0),Y.scale(size*.83),0xfffbea,fade);
            for(int i=0;i<9;i++) dash(center, o.add(polar(i*2.4,1.28*size,.09)),.045,0xfcefd6,fade,EDGE);
        }
    }
    private static Vec3 radial(Vec3 dir,double a) {
        Vec3 u=SkillMesh.facingSide(dir,Y);
        return u.scale(cos(a)).add(dir.cross(u).scale(sin(a)));
    }
    private void charge(Vec3 o,Vec3 axis,double u) {
        double phase=now*(.09+.045*u);
        boolean inside=eye.distanceToSqr(o)<2;
        Vec3 core=o.add(axis.scale(inside?.56:0));
        double radius=.25+1.55*(1-u);
        for(int i=0;i<3;i++) {
            double angle=phase+i*2*PI/3;
            var dir=radial(axis,angle);
            var from=core.add(dir.scale(radius)).add(axis.scale(.42));
            var tip=core.add(radial(axis,angle+.75).scale(.17));
            dash(from,tip,.12,0xffcc63,u,EDGE);
            glint(from,.17,0xffe5a8,u);
            sweep(core,axis,angle,radius,.12+u*.14,.45,2.9,0xbdffb3,u*.78,CREST);
        }
        if(!inside) {
            sprite(FILAMENT,core,right.scale(2*u),up.scale(1.4*u),0xffedb6,u);
            glint(core,.25+u*.76,0xffca4a,u);
        }
        for(int j=0;j<12;j++) {
            double v=(now*.032+j*.37)%1;
            Vec3 d=radial(axis,phase+j*2.4+v);
            Vec3 spark=core.add(d.scale((1-v)*2.6+.2)).add(axis.scale(1-v));
            dash(spark,spark.add(d.scale(.42*(1-v))),.048,0xfaffc4,u*sin(PI*v),EDGE);
        }
    }
    private void supreme(Vec3 a,Vec3 b,double t,int step) {
        Vec3 axis=b.subtract(a).normalize();
        double life=1-ease((t-.19)/.81),flash=1-ease(t/.52);
        double r=.53+3.45*(1-pow(1-t,3));
        double turn=step*.51+t*5.2;
        Vec3 mid=a.lerp(b,.5);
        // Three shells separate the hot filament, the green spiral and the pressure front.
        dash(a,b,1.6*life,0x27e199,.7*life,WAKE);
        dash(a,b,.64*life,0xffad31,life,WAKE);
        dash(a,b,.21*life,0xfffbe6,life,EDGE);
        for(int i=0;i<3;i++) {
            double spin=turn+i*2*PI/3;
            sweep(a,axis,spin,.46+.55*t,.19*life,a.distanceTo(b),1.76,0xffe78b,life,LEAF);
            if(step%6==0) sweep(a,axis,spin,r,.59*life,1.4,3.5,i==0?0xffda74:0xc7fff5,life,CREST);
            Vec3 direction=radial(axis,spin);
            Vec3 spark=mid.add(direction.scale(r*(.63+.31*sin(step+i))));
            dash(spark,spark.add(axis.scale(1.7)),.109*life,0xffea95,life,EDGE);
            if(i==0) glint(spark,.34,0xffdb77,life);
        }
        if(step%6==0 && eye.distanceToSqr(mid)>8) {
            sprite(IMPACT,mid,right.scale(2.4),up.scale(2.4),0xffe485,flash);
            sweep(mid,axis,-turn,r*1.19,.23,0,6.26,0xfff7cd,flash,EDGE);
        }
        if(step==0) {
            for(int i=0;i<16;i++) {
                var d=radial(axis,i*2.4);
                var v=a.add(d.scale((1+sin(i*13)*.24)*r*1.75));
                dash(v,v.add(axis.scale(1.4)).add(d.scale(1.25)),.21,0xffe4a5,life,EDGE);
                if(v.distanceToSqr(eye)>3) puff(v.add(0,t,0),.32+t,i,life*.7,0xf8f1df);
            }
        }
    }
    private void aftershock(Vec3 o,double t,int seed) {
        double power=1-pow(1-t,5),fade=1-ease((t-.24)/.76);
        double radius=TRAIL_RADIUS*(seed%3==0?1:.68);
        double range=eye.distanceTo(o);
        int count=seed%3==0?9:5;
        if(range>3 && t<.31) {
            glint(o,radius*.74,0xffd07a,1-t/.31);
            sprite(IMPACT,o,right.scale(radius),up.scale(radius),0xfff4cc,1-t/.31);
        }
        for(int j=0;j<count;j++) {
            double angle=seed*1.7+j*2.4;
            double h=sin(j*1.7+seed);
            var dir=polar(angle,1,.55*h).normalize();
            Vec3 tip=o.add(dir.scale(radius*power*(1+.27*h)));
            Vec3 smoke=o.lerp(tip,.82).add(0,1.8*t,0);
            if(eye.distanceToSqr(smoke)>5) {
                puff(smoke,(.39+.92*t)*(.92+.32*h),j+seed,.76*fade,j%2==0?0xffefc2:0x96c5b9);
                if(j%3==1) sprite(EMBERS,smoke,right.scale(.83),up.scale(1.02),0xffffff,fade);
            }
            Vec3 fragment=tip.add(0,(1.18+.72*h)*sin(t*PI),0);
            dash(fragment.subtract(dir.scale(.97*fade)),fragment,.12,0xffb435,fade,EDGE);
            glint(fragment,.14+.15*fade,0xffffc1,fade);
        }
        if(seed%3==0) {
            sweep(o,Y,t*3,radius*power,.51*fade,.26,6.2,0xffecac,fade,CREST);
            sweep(o,polar(seed,1,.42).normalize(),-t*4,radius*.87*power,.29*fade,1,5.9,0xbcffdd,fade,LEAF);
        }
    }

    void draw() {
        int budget=180;
        for(var f:pulses.reversed()) {
            double age=now-f.start(),t=age/f.duration();
            if(t<0 || t>=1 || eye.distanceToSqr(f.from())>96*96) continue;
            if(--budget<0) break;
            Vec3 a=f.from(),b=f.to();
            switch(f.kind()) {
                case IMPACT -> {
                    if(f.target()==128) {
                        for(int i=0;i<6;i++) {
                            double u=2.4*i+t*.55;
                            puff(a.add(polar(u,.15+.62*t,t*(.8+.3*cos(u)))),.18+.45*t,i,1-ease(t),0xe4faff);
                        }
                        sweep(a,Y,t*4,.2+ease(t)*1.5,.14,.32,5.95,0xecffff,1-t,CREST);
                    } else impact(a,f.target()&63,t,(f.target()&64)!=0?1.86:.92);
                }
                case GUST -> {
                    Vec3 dir=b.subtract(a).normalize();
                    Vec3 head=a.lerp(b,ease(t)).add(0,.35+t,0);
                    if((f.target()&LIGHTNING)!=0) arc(a,head,(int)now,1-t);
                    if((f.target()&FIRE)!=0) {
                        for(int j=0;j<4;j++) {
                            Vec3 point=head.add(polar(j*2.4,t+.3,j*.26));
                            dash(point.subtract(dir.scale(1.2)),point,.28,0xffad49,1-t,EDGE);
                            puff(point,.18+t*.55,j,(1-t)*.65,0xc29069);
                        }
                    }
                    if((f.target()&ICE)!=0)
                        for(int j=0;j<6;j++) glint(head.add(polar(j*2.4,1.25*t,j*.25)),.17,0x99e9ff,1-t);
                    for(int i=0;i<4;i++) sweep(a.add(0,.2+t*i*.8,0),Y,i*2.33+t*6,8*ease(t),.75,
                            .42+i*.26,4.75,0xccffdd,1-t,CREST);
                }
                case ARC -> arc(a,b,(int)now/2,1-t);
                case SHOT -> dash(a,a.lerp(b,t),.17,0xf9cc64,1-t,EDGE);
                case RAIN -> {
                    int color=HighwoodVisuals.color(f.target());
                    Vec3 dir=b.subtract(a);
                    Vec3 tail=a.subtract(dir.scale(.82)).lerp(b,t);
                    dash(tail,b,.19,color,.85*(1-t),WAKE);
                    dash(tail,b,.06,0xfff6df,1-t,EDGE);
                    if(t<.38) glint(b,.25,color,.94);
                }
                case VOLLEY -> {
                    int color=HighwoodVisuals.color(f.target());
                    double size=.55+.45*ease(eye.distanceTo(b)/5);
                    dash(a,b,size*.26*(1-t),color,1-t,WAKE);
                    dash(a,b,size*.08*(1-t),color,1-t,EDGE);
                    if(t<.4) glint(b,.24*size,color,.95);
                    if(f.target()!=0 && t<.72 && a.distanceToSqr(b)>.1) {
                        var axis=b.subtract(a).normalize();
                        sweep(a,axis,f.start()*1.75+t*4,.14*size,.056*size,a.distanceTo(b),2.9,
                                color,.88*(1-t),CREST);
                    }
                }
                case BURST -> supreme(a,b,t,f.target());
                case AFTERSHOCK -> aftershock(a,t,f.target());
                case ICE -> {
                    var pos=a.lerp(b,ease((t-.3)/.53));
                    crystal(pos,3.2,.92,.06,1-ease((t-.78)/.22));
                    sweep(b.add(0,.08,0),Y,now*.3,1.18,.16,.07,6.2,0xa4edff,1,EDGE);
                    dash(pos,pos.add(0,2.4,0),.59,0x78caff,t,WAKE);
                }
                default -> {}
            }
        }
        for(var p:MC.level.players()) {
            var s=AnimationRenderer.STATES.get(p.getUUID());
            if(s==null || s.style()!=StyleId.HIGHWOOD || eye.distanceToSqr(p.position())>72*72) continue;
            Vec3 base=p.position();
            double t=(now-s.phaseStart())/20;
            if(s.phase().equals(StyleService.AWAKENING)) {
                Vec3 front=Vec3.directionFromRotation(0,p.yBodyRot),side=front.cross(Y);
                if(t<5.46) for(int i=0;i<3;i++)
                    sweep(base.add(0,.09,0),Y,i*2.09+t*1.8,1.1+t*.36,.23,.24,3.65,0xd7ff8c,.75,LEAF);
                if(t>=5.02 && t<7.9) {
                    double elapsed=t-5.46;
                    for(int i=0;i<6;i++) {
                        var site=HighwoodVisuals.site(base,front,side,i);
                        if(elapsed<0) {
                            Vec3 at=site.add(0,max(0,5.46-t)*47,0);
                            glint(at,.8,COLORS[i],1);
                            dash(at,at.add(0,7,0),.25,COLORS[i],1,EDGE);
                        } else impact(site,1<<i,elapsed/2.32,1.36);
                    }
                    if(elapsed>=0 && elapsed<.86)
                        AwakeningEffects.shockwave(pose,buffers,base,elapsed,SkillMesh.WIND,0xffe19c,0x8effb9);
                }
            } else if(s.phase().equals("DRAWING") || s.phase().equals("UPGRADING")) {
                double age=t-Highwood.seconds(s.phase(),s.mode());
                if(age>0 && age<1.65) {
                    for(int n=0;n<4;n++) sweep(base.add(0,.12,0),Y,age*4+n*1.56,.6+age,.25,1.3,3.2,
                            0xdbffb4,1-age/1.65,LEAF);
                    sprite(IMPACT,base.add(0,1,0),right.scale(1.8),up.scale(1.8),0xfaffbb,.76*(1-ease(age/.54)));
                }
            } else if(s.phase().equals("ACTIVE")) {
                var k=state(p);
                if(k!=null && k.action()==7) {
                    double u=Math.clamp((now-k.start())/60,0,1);
                    charge(HighwoodFlight.origin(p),p.getLookAngle(),u);
                }
            }
        }
        for(var texture:used) buffers.endBatch(SkillMesh.layer(texture));
    }
}
