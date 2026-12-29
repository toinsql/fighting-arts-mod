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
        FxStage.play(f.from(),f.duration(),(p,t)-> {
            if(f.n()==70) {
                var state=AtlasClient.state(actor);
                if(state==null || state.action()!=7 || p.now-state.start()>f.duration()) return;
                t=Math.max(t,p.now-state.start());
            }
            render(p,id,f,t);
        });
    }
    static void render(Pen p,int id,Atlas.Fx f,double t) {
        Vec3 a=f.from(), b=f.to(), x=new Vec3(1,0,0),z=new Vec3(0,0,1);
        int n=f.n();
        double k=t/f.duration(),fade=ease((k-.62)/.38);
        p.ink(tint(id),.95,fade).seed(f.start());
        if(n==69) { p.sparks(a,UP,2.4,20,2.7,t,f.duration(),.08,f.start()); return; }
        if(n==71) {
            Vec3 right=side(b);
            p.ring(a,right,UP,2.2,.1);
            for(int j=0;j<9;j++) p.ink(Ramp.GOLD,.84,fade).crystal(a.add(turn(right,UP,j*.698+t*.06).scale(2.2)),b,.42,.09);
            return;
        }
        if(n==72) {
            Vec3 right=side(b);
            p.box(a,right.scale(.58),UP.scale(.66),b.scale(.19));
            p.ink(Ramp.GOLD).ring(a.add(0,.89,0),right,UP,.41,.04);
            p.ink(Ramp.PEARL).beam(a.add(0,-1,0),a.add(0,1.05,0),.065);
            return;
        }
        if(n==73) {
            for(int i=0;i<10;i++) p.ink(Ramp.INK,.73,fade).smoke(a.lerp(b,i/9.),.79,1.5,3,1.25,k,f.start()+i);
            return;
        }
        if(n==74) {
            p.ink(Ramp.INK,.92,fade).streak(a.add(0,-.91,0),b.add(0,-.91,0),.26);
            p.ink(Ramp.PEARL).beam(a.add(0,-.89,0),b.add(0,-.89,0),.031);
            p.ink(Ramp.GOLD).box(b,x.scale(.19),UP.scale(.27),z.scale(.19));
            p.ink(Ramp.RUST).ring(b.add(0,.24,0),x,z,.3,.055);
            return;
        }
        if(n==76) {
            for(int j=0;j<7;j++) p.box(a.add(b.scale(j*.43-1.3)).add(0,-1+j*.22,0),side(b).scale(1.14),UP.scale(.11),b.scale(.22));
            return;
        }
        if(n==77) {
            for(int i=0;i<8;i++) {
                Vec3 v=a.add(polar(i*.7854,4,-1));
                p.bolt(v,v.add(0,3,0),.032,i,.3,1);
            }
            p.ring(a.add(0,2,0),x,z,4,.045); return;
        }
        if(n==78) {
            Vec3 d=flat(b),r=side(d);
            p.box(a,d.scale(.46),r.scale(.2),UP.scale(.21));
            p.box(a.add(d.scale(.48)).add(0,.22,0),d.scale(.21),r.scale(.18),UP.scale(.19));
            for(int i:new int[]{-1,1}) {
                for(int j:new int[]{-1,1}) {
                    Vec3 hip=a.add(r.scale(i*.16)).add(d.scale(j*.31));
                    p.shaft(hip,hip.add(0,-.36,0).add(d.scale(i*j*.18*Math.sin(p.now))),.065);
                }
                p.spike(a.add(d.scale(.47)).add(r.scale(i*.14)).add(0,.34,0),a.add(d.scale(.37)).add(r.scale(i*.14)).add(0,.61,0),.085);
            }
            return;
        }
        if(n==79) {
            Vec3 d=Vec3.directionFromRotation(0,(float)b.z),r=side(d);
            for(int j=-2;j<=2;j++) {
                Vec3 v=a.add(r.scale(j*1.3));
                if(b.x==1) p.box(v,r.scale(.52),UP.scale(.73),d.scale(.1));
                else if(b.x==2) p.shaft(v.subtract(d.scale(3)),v.add(d.scale(2)),.095);
                else p.streak(v.add(0,6,0),v,.075);
            }
            return;
        }
        if(n==80) {
            p.shaft(a.add(0,-1,0),a.add(0,2.6,0),.062);
            for(int i=0;i<10;i++) {
                Vec3 v=a.add(b.scale(i*.15)).add(0,2.5+.12*Math.sin(p.now*.25-i*.56),0);
                p.ink(Ramp.DRAGON).shaft(v,v.add(0,-.9,0),.084);
                p.ink(Ramp.GOLD).shaft(v,v.add(0,.08,0),.085);
            }
            return;
        }
        if(n==81) {
            for(int i=-7;i<=7;i++) {
                double reach=Math.sqrt(64-i*i);
                Vec3 v=a.add(i,.22*Math.sin(p.now*.14+i),0);
                p.ink(i%2==0?Ramp.WATER:Ramp.FOAM,.35,fade).streak(v.add(0,0,-reach),v.add(0,0,reach),.29);
            }
            p.ink(Ramp.FOAM,.8,fade).ring(a,x,z,8,.07); return;
        }
        if(n==82) {
            for(int i=0;i<5;i++) p.ink(Ramp.BREEZE,.68,fade).smoke(a.add(polar(i*1.25,.69,0)),.55,.28,2,.29,k,i);
            p.ink(Ramp.GOLD).ring(a,x,z,1.3,.04); return;
        }
        if(n==83) {
            p.shaft(a,b,.21);
            for(int i=1;i<=4;i++) p.ink(Ramp.GOLD).ring(a.lerp(b,i*.24),x,z,.31,.05);
            return;
        }
        if(n==84) {
            Vec3 fall=a.add(0,5*(1-k),0);
            p.root(u->fall.lerp(b,u),u->.29*(1-u)+.052,9);
            p.ink(Ramp.BLOOD).sparks(b,UP,2,16,1.8,t,11,.07,f.start()); return;
        }
        if(n==85) {
            Vec3 v=a.add(0,2.8+.13*Math.sin(p.now*.25),0);
            p.shaft(v,v.add(0,1.7,0),.08);
            p.slash(v,UP.scale(-1),side(b),1.12,-1.1,1.1,.38,.6);
            p.ring(a.add(0,-.9,0),x,z,2,.05); return;
        }
        if(n==86) {
            Vec3 d=Vec3.directionFromRotation(0,(float)b.z),r=side(d);
            if(b.x==0) {
                for(int i=0;i<6;i++) p.ink(Ramp.GOLD).ring(a.add(0,i*.23,0),r,d,.83,.084);
                p.box(a.add(0,1.44,0),r.scale(.92),d.scale(.92),UP.scale(.14));
            } else if(b.x==1) {
                p.shaft(a.subtract(d.scale(2)),a.add(d.scale(2)),.42);
                for(int j:new int[]{-1,1}) p.ink(Ramp.GOLD).ring(a.add(d.scale(j*1.72)),r,UP,.51,.11);
            } else {
                p.ring(a,UP,d,1.24,.14);
                for(int i=0;i<14;i++) {
                    Vec3 v=turn(UP,d,i*.449+p.now*.22);
                    p.spike(a.add(v.scale(1.18)),a.add(v.scale(1.7)),.185);
                }
            }
            return;
        }
        if(n==87) { p.ring(a,x,z,.35,.07); return; }
        if(n==88) {
            Vec3 r=side(b),u=b.cross(r).normalize();
            p.ring(a,r,u,3.25,.088);
            p.ink(Ramp.WHITE,.82,fade).ring(a,r,u,.25+3*(1-k),.054); return;
        }
        if(n==89) {
            Vec3 r=side(b.subtract(a).normalize());
            for(int i=0;i<7;i++) {
                Vec3 v=a.lerp(b,k).add(r.scale(Math.sin(i*2.6)*1.35)).add(0,Math.sin(t*.66+i),0);
                for(int j:new int[]{-1,1}) p.spike(v,v.add(r.scale(j*.56)).add(0,.45*Math.cos(i+t),0),.116);
            }
            return;
        }
        if(n==90) {
            p.ink(Ramp.GOLD).ring(a,side(b),UP,.29,.085); return;
        }
        if(n==91) {
            Vec3 axis=polar(b.y*1.04,1,0);
            p.ink(Math.abs(b.z%24-12)<=4?Ramp.GOLD:Ramp.PEARL,.82,fade);
            p.ring(a,axis,turn(side(axis),UP,b.y*.52),b.x,.065); return;
        }
        if(n==92 || n==93) {
            Vec3 r=side(b),d=flat(b);
            for(int j=0;j<4;j++) {
                Vec3 foot=a.add(polar(j*1.571,.65,-.4));
                p.shaft(foot,foot.add(0,-1.82,0),.105);
            }
            p.box(a.add(0,-.39,0),x.scale(.76),UP.scale(.15),z.scale(.76));
            p.ink(n==93?Ramp.GOLD:Ramp.RUST).shaft(a,a.add(b.scale(1.3)),.13);
            p.ring(a,r,UP,.49,.065);
            p.shaft(a.add(r.scale(.8)),a.subtract(r.scale(.8)),.066);
            return;
        }
        if(n==94) {
            Vec3 r=side(b);
            p.box(a,b.scale(.49),UP.scale(.18),r.scale(.31));
            for(int i:new int[]{-1,1}) p.ink(Ramp.GOLD).ring(a.add(r.scale(.31*i)),b,UP,.22,.07);
            return;
        }
        if(n==60) {
            Vec3 dir=flat(b),r=side(dir);
            for(int j=-4;j<=4;j++) {
                Vec3 at=a.add(dir.scale(j*.84)).add(0,Math.sin(j*.43+p.now*.15)*.38,0);
                double radius=1.52*Math.sqrt(1-Math.pow((j-1)/5.4,2));
                p.ink(j%2==0?Ramp.FOAM:Ramp.WATER,.85,fade).ring(at,r,UP,radius,.17);
            }
            for(int j:new int[]{-1,1}) {
                p.spike(a.subtract(dir.scale(3.6)),a.subtract(dir.scale(5)).add(r.scale(j*2.6)),.65);
                p.spike(a,a.add(r.scale(j*3.3)).add(0,-1,0),.57);
                p.ink(Ramp.WHITE).crystal(a.add(dir.scale(2)).add(r.scale(j*1.47)),UP,.31,.12);
            }
            return;
        }
        if(n==61) { p.ring(a.add(0,-.91,0),x,z,Math.max(.2,k*a.distanceTo(b)),.17); return; }
        if(n==62) { p.crystal(a,UP,6*Math.sin(k*Math.PI),1.48); return; }
        if(n==63) {
            Vec3 lateral=side(b);
            for(int j=0;j<18;j++) {
                double angle=.58+j*.302;
                Vec3 lo=turn(b,lateral,angle),hi=turn(b,lateral,angle+.29);
                for(int i=0;i<4;i++) {
                    Vec3 row=a.add(0,i-.82+.23*Math.sin(angle*3+p.now*.11),0);
                    double rad=3.8+i*.21;
                    p.ink(i%2==0?Ramp.JADE:Ramp.BREEZE,.82,fade).streak(row.add(lo.scale(rad)),row.add(hi.scale(rad)),.086);
                }
                if(j==0 || j==17) {
                    Vec3 column=a.add(lo.scale(4));
                    p.ink(Ramp.GOLD,1,fade).beam(column.add(0,-1,0),column.add(0,3,0),.085);
                }
            }
            return;
        }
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
                case 12 -> p.ring(a.add(0,-.92,0),x,z,4,.045);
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
                // next
                case 40 -> {
                    for(int i=0;i<3;i++) {
                        Vec3 axis=turn(r,UP,Math.sin(t*.13)*i*1.1);
                        p.ink(Math.abs(t%24-12)<=4?Ramp.GOLD:Ramp.MOON,.86,fade).ring(a,axis,b,h+i*.42,.115);
                        p.crystal(a.add(turn(axis,b,t*.19+i*2).scale(h+i*.42)),UP,.68,.28);
                    }
                }
                case 45 -> { if(n!=70) p.ink(Ramp.GOLD).ring(a,x,z,h,.08); }
                case 34 -> {
                    for(int i:new int[]{-1,1}) {
                        Vec3 base=a.add(r.scale(3*i)),joint=base.add(0,h,0);
                        p.box(base,r.scale(.72),UP.scale(.66),b.scale(.64));
                        p.shaft(base,joint,.27);
                        p.ring(joint,r,UP,.64,.135);
                        p.shaft(joint,a.add(0,h*.7,0),.21);
                    }
                    p.box(a.add(0,h*.7,0),r.scale(1.2),UP.scale(.52),b.scale(.54));
                }
                case 35 -> {
                    for(int i=0;i<6;i++) {
                        double radius=.25+(i+t*.09)%6;
                        p.ring(a.add(0,-.9+.26*Math.sin(radius*3),0),x,z,radius,.1);
                    }
                }
                case 37 -> {
                    for(int i=0;i<3;i++) {
                        Vec3 orbit=turn(r,UP,i*.74);
                        p.ring(a.add(0,4,0),orbit,b,h,.053);
                        Vec3 moon=a.add(0,4,0).add(turn(orbit,b,i*2.1+t*.09).scale(h));
                        p.ink(Ramp.INK).crystal(moon,UP,1.22,.62);
                        p.ink(Ramp.FOAM).ring(moon,orbit,b,.79,.05);
                    }
                }
                case 38 -> { for(int i=0;i<5;i++) p.slash(a.add(0,i*1.1,0),x,z,3+i*.64,t*.1,t*.1+4.8,.19,.66); }
                case 39 -> {
                    for(int i=0;i<14;i++) {
                        Vec3 v=a.add(polar(i*2.4+t*.09,h,2+Math.sin(i+t*.12)));
                        for(int j:new int[]{-1,1}) p.spike(v,v.add(r.scale(j*.58)).add(0,Math.cos(i+t*.73)*.44,0),.13);
                    }
                }
                case 24 -> {
                    for(int i=0;i<5;i++) p.ink(i%2==0?Ramp.FOAM:Ramp.WATER,.67,fade).ring(a.add(0,3+Math.sin(t*.1+i),0),x,z,h+i,.08);
                }
                case 25 -> {
                    Vec3 top=a.add(0,h*4,0);
                    p.shaft(a,top,.25);
                    for(int i=0;i<6;i++) p.ink(Ramp.GOLD).ring(a.add(0,(t*.25+i*3)%18,0),x,z,.43,.095);
                }
                case 27 -> {
                    for(int i=-5;i<=5;i++) {
                        Vec3 v=a.add(b.scale(i*1.7));
                        for(int j:new int[]{-1,1}) {
                            Vec3 bank=v.add(r.scale(j*3+Math.sin(i+t*.05)));
                            p.streak(bank,bank.add(b.scale(2)),.14);
                            p.crystal(bank.add(0,.65+Math.sin(t*.12+i)*.55,0),UP,.58,.135);
                        }
                    }
                }
                case 29 -> {
                    Vec3 trunk=a.subtract(b.scale(4)).add(r.scale(2.55));
                    p.root(u->trunk.add(0,u*h*2,0),u->.56*(1-u)+.1,9);
                    for(int i=0;i<10;i++) {
                        Vec3 v=trunk.add(polar(i*2.4,h,h*1.7+Math.sin(i)*2));
                        p.spike(trunk.add(0,h,0),v,.34);
                        p.ink(Ramp.BLOOD,.85,fade).sparks(v,UP,2,8,2,t%12,12,.095,i);
                    }
                }
                case 31 -> {
                    Vec3 clock=a.subtract(b.scale(5)).add(0,-.92,0);
                    p.ring(clock,x,z,8,.08);
                    for(int i=0;i<12;i++) p.crystal(clock.add(polar(i*Math.PI/6,8,0)),UP,1,.16);
                    p.beam(clock,clock.add(Vec3.directionFromRotation(0,(float)(t*1.5)).scale(8)),.14);
                }
                case 15 -> {
                    for(int i=-4;i<=4;i++) {
                        Vec3 end=a.add(turn(r,UP,1.57+i*.35).scale(h));
                        p.shaft(a,end,.095);
                        for(int j=-2;j<=2;j++) p.shaft(end.add(r.scale(j*.1)),end.add(r.scale(j*.17)).add(0,.8-Math.abs(j)*.13,0),.062);
                    }
                }
                case 17 -> {
                    for(int i=0;i<3;i++) {
                        Vec3 v=a.add(polar(i*2.094+t*.037,h,4.5));
                        p.ring(v,x,z,1.7,.16);
                        if((int)t%12<5) p.bolt(a,v,.08,f.start()+i,.86,3);
                    }
                }
                case 19 -> {
                    for(int i=0;i<7;i++) {
                        Vec3 v=a.add(polar(i*2.693,h,3+Math.cos(i*2)));
                        p.ring(v,r,UP,.19,.072);
                        p.streak(v,a.add(polar((i+1)*2.693,h,3+Math.cos((i+1)*2))),.024);
                    }
                }
                case 21 -> {
                    for(int i=-4;i<=4;i++) {
                        Vec3 foot=a.add(r.scale(i*1.4)).add(b.scale(-4+4*k));
                        p.shaft(foot.add(0,-1,0),foot.add(0,1,0),.23);
                        p.ring(foot.add(0,1.3,0),r,UP,.28,.09);
                        p.shaft(foot.add(r.scale(.46)),foot.add(r.scale(.46)).add(b.scale(2)),.052);
                    }
                }
                case 22 -> {
                    for(int j:new int[]{-1,1}) for(int i=0;i<6;i++) {
                        Vec3 foot=a.add(r.scale(j*(i+5-4.9*k)));
                        p.shaft(foot.add(0,-1,0),foot.add(0,h+.3*Math.sin(i),0),.24);
                        p.beam(foot,foot.add(r.scale(j)),.08);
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
    static void paint(Pen p,float partial) {
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null) return;
        for(var actor:mc.level.players()) {
            var style=AnimationRenderer.STATES.get(actor.getUUID());
            if(style==null || style.style()!=StyleId.ATLAS || style.mode()!=StyleMode.AWAKENED ||
                    !style.phase().equals("ACTIVE") || actor.isInvisibleTo(mc.player) ||
                    actor==mc.player && SkillEffects.firstPerson() || actor.distanceToSqr(p.eye)>1600) continue;
            int id=Atlas.school(style).number();
            var at=actor.getPosition(partial);
            Vec3 dir=Vec3.directionFromRotation(0,actor.getYRot());
            Vec3 side=side(dir);
            var back=at.subtract(dir.scale(.42)).add(0,1.25,0);
            p.ink(tint(id),.68);
            switch(id) {
                case 10,14,15,21,31 -> {
                    p.ring(back,side,UP,.54,.029);
                    for(int j=-2;j<=2;j++) {
                        Vec3 ray=turn(side,UP,1.57+j*.57);
                        p.spike(back.add(ray.scale(.49)),back.add(ray.scale(.8)),.054);
                    }
                }
                case 13,38,39 -> {
                    for(int i:new int[]{-1,1}) for(int j=0;j<3;j++)
                        p.spike(back,back.add(side.scale(i*(.98-.16*j))).add(0,.37-j*.33+.11*Math.sin(p.now*.23),0),.091);
                }
                case 17,19,24,37,40 -> {
                    for(int j=0;j<3;j++) {
                        Vec3 v=at.add(polar(p.now*.088+j*2.094,.89,1+.28*Math.sin(j+p.now*.12)));
                        p.crystal(v,UP,.28,.078);
                    }
                }
                default -> p.sparks(back,UP,1.2,5,.55,p.now%15,15,.038,id);
            }
        }
    }
}
