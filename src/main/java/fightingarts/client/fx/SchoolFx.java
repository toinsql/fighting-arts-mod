package fightingarts.client.fx;

import fightingarts.StyleId;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Contact paths are in world space. The cardinal directions below are only used for floor effects. */
public final class SchoolFx {
    private static final Vec3 X = new Vec3(1,0,0), Z = new Vec3(0,0,1);
    private SchoolFx() {}

    public static void paint(Pen p, StyleId school, int shape, Vec3 a, Vec3 b, boolean awake, double t, double life, long seed) {
        double k = t/life, fade = ease((k-.52)*2.1), spin = t*.14;
        Ramp tint = switch (school) {
            case SONDA -> awake ? Ramp.WATER : Ramp.STORM;
            case QUILHA -> awake ? Ramp.BLAST : Ramp.RUST;
            case FAROL -> awake ? Ramp.HOLY : Ramp.SPARK;
            case SEDA -> awake ? Ramp.MOON : Ramp.BLOOD;
            case NEVE -> awake ? Ramp.PEARL : Ramp.INK;
            default -> awake ? Ramp.DRAGON : Ramp.BLAST;
        };
        p.ink(tint,1,fade).seed(seed);
        if (shape < 0) {
            warn(p, school, a, b, (char)(-shape % 100), (-shape / 10000) / 100., k, tint, seed);
            return;
        }
        if (shape >= 100) {
            int key = shape / 100 % 100;
            char move = (char)(shape % 100);
            double radius = (shape / 10000) / 100.;
            double reach = a.distanceTo(b);
            if (reach < .04) return;
            Vec3 d = b.subtract(a).normalize(), r = side(d), u = r.cross(d).normalize();
            double force = key == 7 ? 2.3 : key == 10 ? .68 : 1;
            double w = .12*force;
            if (school != StyleId.SEDA && "LRIAUDX".indexOf(move) >= 0) {
                double slant = switch (move) {
                    case 'D','U' -> 1.57;
                    case 'X' -> .72;
                    case 'L','A' -> .32;
                    default -> -.14;
                };
                double dir = "LXD".indexOf(move) >= 0 ? -1 : 1;
                for (int j=0;j<(move=='X'?2:1);j++) {
                    Vec3 across = turn(r,u,j==0 ? slant : -slant).scale(j==0 ? dir : -dir);
                    p.ink(j==0?tint:Ramp.PEARL,.92,fade);
                    double angle = Math.atan2(radius*1.65,reach);
                    p.slash(a,d,across,reach,-angle,angle,.36,k*.8+.14);
                    p.ink(Ramp.WHITE,.94,fade).slash(a,d,across,reach*.96,-angle,angle,.04,k*.82+.15);
                }
            }
            p.ink(tint,1,fade);
            switch (school) {
                case SONDA -> {
                    Vec3 tail = move == 'H' ? b : a, head = move == 'H' ? a : b;
                    for (int i=0;i<2;i++) {
                        double phase = spin*2+i*Math.PI;
                        p.water(q -> tail.lerp(head,q).add(turn(r,u,phase+q*9).scale(w*2*Math.sin(q*Math.PI))),
                                q -> w*(.3+q)*(1-k),18);
                    }
                    p.ink(Ramp.FOAM,.92,fade).streak(tail,head,w*.48);
                    for (int i=0;i<4;i++) p.ring(b.add(d.scale(-.36*i)),r,u,(.15+.14*i)*force*out(k*5),.03);
                    if (key == 7) for (int i=0;i<8;i++) {
                        double theta = i*Math.PI/4;
                        p.water(q->b.add(polar(theta+q*2,radius*(1-q),q*5*out(k*4)-1)),q->.21*(1-q),12);
                    }
                }
                case QUILHA -> {
                    int count = key == 7 ? 16 : 6;
                    for (int i=0;i<count;i++) {
                        Vec3 base = (move == 'E' ? b.add(polar(i*Math.TAU/count,radius*out(k*3),0)) :
                                a.lerp(b,(i+1.)/count).add(r.scale((i%2-.5)*radius))).add(0,-.96,0);
                        Vec3 peak = base.add(d.scale(.22)).add(0,force*(.25+chance(seed,i))*Math.sin(k*Math.PI),0);
                        p.ink(Ramp.SOOT,1,fade).spike(base,peak,.24*force);
                        p.ink(tint,1,fade).bolt(base,peak,.045*force,seed+i,.07,0);
                    }
                    p.ink(Ramp.SPARK,.9,fade).bolt(a.add(0,-.85,0),b.add(0,-.85,0),w*.64,seed,.18,2);
                    p.dust(b.add(0,-.95,0),radius,10,.33*force,k,seed);
                }
                case FAROL -> {
                    if (move == 'T' || move == 'P') {
                        p.beam(a,b,w*1.6);
                        p.ink(Ramp.WHITE,.85,fade).beam(a,b,w*.44);
                    }
                    Vec3 hub = key == 5 ? a.lerp(b,out(k*2)) : b;
                    rose(p,hub,r,u,Math.max(.35,radius)*out(k*5),spin*.4);
                    p.ink(Ramp.SPARK,.9,fade).sparks(hub,UP,2.6,14,1.25*force,t,life,.05,seed);
                }
                case SEDA -> {
                    // One blade per contact except the scissor. Keep the offhand
                    // crescent pink even when awakened so the next X is readable.
                    boolean both = move == 'X';
                    for (int i = 0; i < (both ? 2 : 1); i++) {
                        boolean left = move == 'A' || both && i == 1;
                        double sign = left ? 1 : -1;
                        Vec3 sweep = move == 'U' ? u : move == 'R' ? turn(r,u,-.21)
                                : r.scale(sign).add(u.scale(both ? .72 : -.32)).normalize();
                        Vec3 pivot = a.lerp(b,.42);
                        p.ink(left ? Ramp.BLOOD : Ramp.MOON,.91,fade);
                        p.slash(pivot,d,sweep,reach*.58,radius*1.4,-1.46,1.46,.24,k*.74+.16,.04);
                        p.sparks(b,sweep,.48,6,1.35*force,t,life,.041,seed+i);
                        p.ink(Ramp.PEARL,.91,fade);
                        p.slash(pivot,d,sweep,reach*.58,radius*1.4,-1.46,1.46,.036,k*.74+.16,.04);
                    }
                }
                case NEVE -> {
                    Vec3 v = move == 'D' ? UP : r.add(0,.15,0);
                    p.ink(Ramp.INK,1,fade).scratch(a,b,v.scale(.21*force),true);
                    p.ink(Ramp.WHITE,1,fade).streak(a,b,w*.34);
                    for (int i=0;i<9*force;i++) {
                        Vec3 leaf = a.lerp(b,chance(seed,i)).add(polar(i*2.4,1.35*k,k*(chance(seed,i+40)*3-1)));
                        p.ink(i%4==0?Ramp.BLOOD:Ramp.PEARL,.92,fade);
                        p.box(leaf,turn(r,UP,i+spin).scale(.09),turn(r,UP,i+spin+1.57).scale(.14),d.scale(.008));
                    }
                }
                default -> {
                    if (move != 'E') p.streak(a,b,w*.7);
                    double size = move == 'E' ? radius : .58;
                    p.ink(Ramp.SOOT,.66,fade).smoke(b,size*.57,size*.8,7,.5*size,k,seed);
                    p.ink(Ramp.BLAST,1,fade).sparks(b,UP,2.9,24,size*1.35,t,life,w*.65,seed);
                    p.ink(Ramp.SPARK,1,fade).ring(b,X,Z,size*out(k*3),.14*(1-k));
                    p.board(Cell.TWINKLE,0,b,size*1.45*(1-k),spin);
                }
            }
            return;
        }
        if (shape == 9 || shape == 4) {
            rose(p,a.add(b.scale(.75)),side(b),UP,.82,spin);
        } else if (shape == 2 && school == StyleId.SONDA) {
            p.streak(a,b,.034);
            p.ring(b,side(b.subtract(a).normalize()),UP,.29,.038);
        } else if (shape == 2) {
            p.sparks(a,UP,.9,7,.58,t,life,.032,seed);
            p.ink(Ramp.SPARK,1,fade).board(Cell.TWINKLE,0,a,.25,spin);
        } else if (shape == 3) {
            for (int i=0;i<5;i++) p.bolt(a.add(0,-.94,0),a.add(polar(1.26*i,1.36,-.94)),.055,42+i,.14,1);
        } else if (shape == 5) {
            p.streak(a,b,.032);
            p.ink(Ramp.MOON,.85,fade).slash(b,side(flat(b.subtract(a))),UP,.73,spin,spin+4,.3,.34);
        } else if (shape == 6) {
            Vec3 r = side(b);
            for (int i=0;i<4;i++) p.ink(Ramp.BLOOD,1,fade).streak(a.add(turn(r,UP,i*1.57).scale(.58)),
                    a.add(turn(r,UP,(i+1)*1.57).scale(.58)),.055);
        } else if (shape >= 10) {
            boolean rising = shape == 11, large = shape <= 11;
            double size = large ? rising ? 5-4*k : 1+4*out(k*3) : .5+2*out(k*3);
            double h = large ? rising ? k*2 : 4*out(k*4) : 1.2*(1-k);
            for (int i=0;i<12;i++) {
                double angle = i*Math.PI/6;
                Vec3 foot = a.add(polar(angle,size,-.95));
                p.ink(tint,rising?.64:.95,fade);
                switch (school) {
                    case SONDA -> p.water(q -> foot.add(polar(q*5+spin,.44,q*h)),q->.15*(1-q),12);
                    case QUILHA -> p.spike(foot,foot.add(polar(angle,.45,h*(.35+chance(seed,i)))),.38);
                    case FAROL -> p.beam(a.add(0,h,0),foot,.068);
                    case SEDA -> p.ink(i%2==0?Ramp.MOON:Ramp.BLOOD,.85,fade)
                            .slash(foot,UP,turn(X,Z,angle+spin),h*.6,-2,2,.17,.18+.65*k);
                    case NEVE -> p.box(foot.add(0,h*(.25+chance(seed,i)),0),turn(X,Z,spin+i).scale(.18),UP.scale(.38),turn(X,Z,spin+i+1.57).scale(.015));
                    default -> p.sparks(foot,UP,1,9,h,t,life,.078,seed+i);
                }
            }
            if (school == StyleId.FAROL) rose(p,a.add(0,h,0),X,Z,size*.8,spin);
        }
    }

    /** Only confirmed hits get this second, compact effect. Leave the reticle readable. */
    public static void contact(Pen p, StyleId school, Vec3 at, Vec3 dir, double weight, double t, long seed, boolean fp) {
        Vec3 d = dir.normalize(), r = side(d), up = r.cross(d);
        double k = t/9, gone = ease((k-.34)*1.52), size = (.33+.47*weight)*(fp?.64:1);
        p.ink(Ramp.WHITE,.83,gone).seed(seed);
        p.board(Cell.TWINKLE,0,at,size*.53,seed%7);
        switch (school) {
            case SONDA -> {
                for (int j=0;j<5;j++) {
                    Vec3 v = turn(r,up,1.257*j+t*.08);
                    Vec3 tip = at.add(v.scale(size*out(k*3))).add(0,-k*k*.45,0);
                    p.ink(Ramp.FOAM,.93,gone).ring(tip,r,up,.09*(1-k),.022);
                }
                p.ink(Ramp.STORM,.88,gone).sparks(at,d.scale(-1),.9,10,size*2,t,9,.037,seed);
            }
            case QUILHA -> {
                for (int j=0;j<6;j++) {
                    Vec3 chip = at.add(turn(r,up,j*1.047).scale(size*out(k*2))).add(0,.18-.65*k*k,0);
                    p.ink(j%2==0?Ramp.DUSTY:Ramp.RUST,1,gone).crystal(chip,turn(r,up,t*.4+j),.21,.09);
                }
                p.ink(Ramp.SPARK,1,gone).sparks(at,UP,1.5,9,size*1.9,t,9,.045,seed);
            }
            case FAROL -> {
                p.ink(Ramp.GOLD,.9,gone);
                rose(p,at,r,up,size*out(k*3),t*.06);
                for (int j=0;j<4;j++) p.board(Cell.TWINKLE,0,at.add(turn(r,up,j*1.57).scale(size)),.17,t*.1);
            }
            case SEDA -> {
                for (int j : new int[]{-1,1}) {
                    p.ink(j==1?Ramp.MOON:Ramp.BLOOD,1,gone);
                    Vec3 diagonal = turn(r,up,j*.63).scale(size*1.28);
                    p.scratch(at.subtract(diagonal),at.add(diagonal),up.scale(.082*(1-k)),true);
                    p.sparks(at,diagonal,.32,5,size*1.85,t,9,.042,seed+j);
                }
            }
            case NEVE -> {
                p.ink(Ramp.INK,1,gone).sparks(at,UP,2.9,14,size*1.4,t,8,.062,seed);
                Vec3 v = turn(r,up,seed%2==0?.29:-.52).scale(size*1.67);
                p.ink(Ramp.PEARL,1,gone).scratch(at.subtract(v),at.add(v),up.scale(.044),true);
            }
            case VIELA -> {
                p.ink(Ramp.SOOT,.47,gone).smoke(at,size*.42,.61,4,.36,k,seed);
                p.ink(Ramp.BLAST,.95,gone).sparks(at,d.scale(-1).add(0,.35,0),1.48,17,size*1.64,t,8,.05,seed);
            }
            default -> {}
        }
    }

    /** Clockwise fuse for blasts, twin edges for cuts. No flashes until impact. */
    private static void warn(Pen p, StyleId school, Vec3 a, Vec3 b, char gesture,
                             double radius, double k, Ramp color, long seed) {
        Vec3 d = b.subtract(a).normalize(), r = side(d), up = r.cross(d);
        Vec3 foot = b.add(0,-.98,0);
        double strength = .42 + k*k*.5;
        p.ink(color,strength,0);
        if (gesture == 'E') {
            p.ring(foot,X,Z,radius,.034);
            if (school == StyleId.QUILHA) {
                for (int i=0; i<8; i++) {
                    double angle = i*Math.PI/4;
                    Vec3 outer = foot.add(polar(angle,radius,0));
                    p.bolt(outer,outer.lerp(foot,k),.05,seed+i,.13,1);
                }
            } else {
                Vec3 ember = foot.add(polar(k*Math.TAU,radius,.04));
                p.streak(a.lerp(b,.28),b,.019);
                p.ink(Ramp.SPARK,1,0).board(Cell.TWINKLE,0,ember,.32,k*6);
                p.ring(foot,X,Z,radius*(1-k),.024);
            }
            return;
        }
        if (school == StyleId.SEDA) {
            // Stagger the lock-on of the two blades and the final closing X.
            int hand = gesture == 'A' ? 1 : -1;
            if (gesture == 'X' && k < .63) return;
            for (int i=0;i<(gesture=='X'?2:1);i++) {
                int which = i==0 ? hand : -hand;
                Vec3 v = r.scale(which).add(up.scale(.66)).normalize();
                p.ink(which>0?Ramp.BLOOD:Ramp.MOON,strength,0);
                p.streak(b.subtract(v.scale(radius)),b.add(v.scale(radius*(2*k-1))),.046);
            }
            return;
        }
        for (int j=-1;j<=1;j+=2) {
            Vec3 offset = r.scale(j*radius);
            p.streak(a.add(offset),b.add(offset),.024);
        }
        switch (school) {
            case SONDA -> {
                for (int i=0;i<2;i++) {
                    double phase = i*Math.PI + k*5;
                    p.water(q -> a.lerp(b,q).add(turn(r,up,phase+q*4).scale(radius*(1-k*.7))),
                            q -> .046*q,14);
                }
            }
            case FAROL -> rose(p,a.lerp(b,.28+.65*k),r,up,radius,k*1.57);
            case NEVE -> {
                Vec3 brush = a.lerp(b,k);
                p.ink(Ramp.INK,.87,0).scratch(a,brush,r.scale(.12),true);
                p.ink(Ramp.BLOOD,1,0).board(Cell.TWINKLE,0,brush,.26,0);
            }
            default -> {}
        }
    }

    private static void rose(Pen p, Vec3 center, Vec3 r, Vec3 u, double radius, double angle) {
        p.ring(center,r,u,radius,.04);
        for (int i=0;i<8;i++) {
            double t = i*Math.PI/4+angle;
            p.scratch(center.add(turn(r,u,t).scale(radius*.57)),center.add(turn(r,u,t+.785).scale(radius)),
                    turn(r,u,t+1.57).scale(.05),true);
        }
    }
}
