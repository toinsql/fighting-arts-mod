package fightingarts.client;

import fightingarts.*;
import fightingarts.client.fx.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

final class AtlasVfx {
    static Ramp tint(int id) {
        return switch(id) {
            case 9 -> Ramp.LEAFY;
            case 10 -> Ramp.RUST;
            case 12 -> Ramp.PEARL;
            case 13 -> Ramp.SPARK;
            case 14 -> Ramp.GOLD;
            case 15 -> Ramp.AIR;
            case 17 -> Ramp.VOLT;
            case 19 -> Ramp.MOON;
            case 21 -> Ramp.DRAGON;
            case 22 -> Ramp.BARK;
            case 24 -> Ramp.WATER;
            case 25 -> Ramp.JADE;
            case 27 -> Ramp.SOUL;
            case 29 -> Ramp.MOSS;
            case 31 -> Ramp.BLOOD;
            case 34 -> Ramp.FIRE;
            case 35 -> Ramp.STORM;
            case 37 -> Ramp.FOAM;
            case 38 -> Ramp.WIND;
            case 39 -> Ramp.THUNDER;
            case 40 -> Ramp.HOLY;
            default -> Ramp.BLAST;
        };
    }
    static void start(Atlas.Fx f) {
        var mc=Minecraft.getInstance();
        if(mc.level==null) return;
        var actor=mc.level.getEntity(f.actor());
        if(actor==null) return;
        int id=Atlas.school(AnimationRenderer.STATES.get(actor.getUUID())).number();
        FxStage.play(f.from(),f.duration(),(p,t)->render(p,id,f,t));
    }
    static void render(Pen p,int id,Atlas.Fx f,double t) {
        Vec3 a=f.from(), b=f.to(), x=new Vec3(1,0,0),z=new Vec3(0,0,1);
        int n=f.n();
        double k=t/f.duration(),fade=ease((k-.62)/.38);
        p.ink(tint(id),.95,fade).seed(f.start());
        if(n>=100) {
            SchoolFx.paint(p,StyleId.ATLAS,n,a,b,f.awake(),t,f.duration(),f.start(),tint(id));
        } else if(n==40 || n==52) {
            if(id==17) p.bolt(a,b,.07,f.start(),.4,2);
            else p.streak(a,b,.085);
            if(n==52) p.ring(b,x,UP,.34,.085);
        } else if(n==70 || n==10 || n==75) {
            Vec3 r=side(b);
            double size=n==10?3:5;
            double h=size*ease(k*5);
            switch(id) {
                case 9 -> {
                    for(int i=-6;i<6;i++) {
                        Vec3 tip=a.add(r.scale(i*.87)).add(b.scale((36-i*i)*k*.15));
                        p.shaft(tip,tip.add(0,h,0),.074);
                        p.ink(Ramp.GOLD).streak(tip.add(0,h,0),a.add(0,2,0),.025);
                        p.ink(Ramp.LEAFY);
                    }
                }
                case 10 -> {
                    for(int i=-2;i<=2;i++) for(int j:new int[]{-1,1}) {
                        Vec3 foot=a.add(b.scale(i*2)).add(r.scale(j*3));
                        p.shaft(foot,foot.add(0,h,0),.18);
                        p.beam(foot.add(0,h,0),a.add(b.scale(i*2)).add(0,h*1.5,0),.12);
                    }
                }
                case 12 -> { for(int i=0;i<4;i++) p.ring(a.add(polar(t*.025+i*1.57,4,.8)),r,UP,.46,.08); }
                case 13 -> { for(int i=0;i<6;i++) p.ring(a,polar(i*.52,1,0),UP,h,.053); }
                case 14 -> {
                    p.shaft(a,a.add(0,h,0),.15);
                    for(int j:new int[]{-1,1}) {
                        Vec3 tip=a.add(r.scale(3*j));
                        p.beam(a.add(0,h,0),tip.add(0,h,0),.12);
                        p.shaft(tip.add(0,h,0),tip,.035);
                        p.ring(tip,x,z,2.8,.12);
                    }
                }
                default -> p.ring(a,r,UP,h,.12);
            }
            if(n==75) p.ink(Ramp.WHITE,1,fade).sparks(a,UP,2.8,36,4,t,16,.1,f.start());
        } else {
            double radius=n==50?b.x:n==51?.52:1.15;
            p.ring(a,x,z,radius,.075);
            if(n==51 || n==9) p.ring(a,side(b),UP,radius,.065);
        }
    }
    static void paint(Pen p,float partial) {}
}
