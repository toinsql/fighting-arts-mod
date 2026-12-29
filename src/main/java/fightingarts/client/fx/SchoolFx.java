package fightingarts.client.fx;

import fightingarts.StyleId;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Contact paths are in world space. The cardinal directions below are only used for floor effects. */
public final class SchoolFx {
    private static final Vec3 X = new Vec3(1,0,0), Z = new Vec3(0,0,1);
    private SchoolFx() {}

    public static void paint(Pen p, StyleId school, int shape, Vec3 a, Vec3 b, boolean awake, double t, double life, long seed) {
        paint(p,school,shape,a,b,awake,t,life,seed,null);
    }
    public static void paint(Pen p, StyleId school, int shape, Vec3 a, Vec3 b, boolean awake, double t, double life, long seed, Ramp custom) {
        double k = t/life, fade = ease((k-.52)*2.1), spin = t*.14;
        Ramp tint = custom!=null?custom:switch (school) {
            case SONDA -> awake ? Ramp.WATER : Ramp.STORM;
            case QUILHA -> awake ? Ramp.BLAST : Ramp.RUST;
            case FAROL -> awake ? Ramp.HOLY : Ramp.SPARK;
            case SEDA -> awake ? Ramp.MOON : Ramp.BLOOD;
            case NEVE -> awake ? Ramp.PEARL : Ramp.INK;
            default -> awake ? Ramp.DRAGON : Ramp.BLAST;
        };
        p.ink(tint,1,fade).seed(seed);
        if (shape >= 80 && shape < 100) { finale(p,shape,a,b,t,life,seed); return; }
        if (shape >= 20 && shape < 100) {
            landmark(p,shape,a,b,t,life,seed);
            return;
        }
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
    /** World-space landmarks from the server. b is an endpoint, normal or size per event. */
    private static void landmark(Pen p,int id,Vec3 a,Vec3 b,double t,double life,long seed) {
        double k=t/life, fade=ease((k-.68)*3.125), s=out(k*4), spin=t*.18;
        Vec3 floor=a.add(0,-.91,0);
        switch (id) {
            case 20,25 -> {
                if (a.distanceToSqr(b)<.01) return;
                p.ink(id==20?Ramp.STORM:Ramp.FOAM,.85,fade).water(
                        q->a.lerp(b,q).add(0,-Math.sin(q*Math.PI)*(id==20?.32:0),0),
                        q->id==20?.024:.072,14);
                p.ring(b,side(b.subtract(a)),UP,.3,.03);
            }
            case 21,22,23,24 -> {
                boolean rise=id==22;
                double radius=rise?3*(1-k):id==21?4.6-1.6*k:id==23?4*(1-k):4*s;
                double height=rise?8*s:id==21?1.8*k:.6;
                for (int i=0;i<7;i++) {
                    double angle=i*Math.TAU/7+spin*(id==24?-1:1);
                    p.ink(i%2==0?Ramp.WATER:Ramp.STORM,.88,fade)
                        .water(q->floor.add(polar(angle+q*2.4,radius*(1-.68*q),height*q)),
                               q->(.08+(rise?.38:.13)*q)*(1-.5*k),16);
                    p.ink(Ramp.FOAM,.94,fade).slash(floor.add(0,.12,0),X,Z,radius,angle,angle+.83,.12,.42);
                }
                if (rise) {
                    p.ink(Ramp.FOAM,.86,fade).spike(floor.add(0,10*(1-s),0),floor.add(0,9,0),.42);
                    p.sparks(a,UP,2.7,32,3,t,life,.08,seed);
                }
            }
            case 30,31,32 -> {
                Vec3 base=id==30?a:floor;
                double radius=id==30?1.12:id==31?3.8:b.x;
                for (int i=0;i<(id==30?5:14);i++) {
                    double w=Math.TAU*i/(id==30?5:14);
                    Vec3 foot=base.add(polar(w,radius*(.68+chance(24,i)*.28),0));
                    p.ink(Ramp.BLAST,.96,fade).bolt(base,foot,.044,56+i,.13,1);
                    if (id==30) continue;
                    double h=(id==31?k*k*2.2:Math.sin(Math.PI*out(k))*4.6)*(.65+chance(42,i));
                    Vec3 crown=foot.add(polar(w,-.58,h));
                    p.ink(Ramp.SOOT,1,fade).spike(foot,crown,.42);
                    p.ink(Ramp.RUST,1,fade).bolt(foot,crown,.065,83+i,.11,1);
                }
                if (id==32) p.dust(base,radius,24,1,k,seed);
            }
            case 33 -> {
                p.ink(Ramp.STEEL,.9,fade).slash(a,X,Z,3.45,spin,spin+5.95,.36,k);
                p.dust(floor,3.4,16,.65,k,seed);
            }
            case 34 -> {
                if (a.distanceToSqr(b)>.01) p.ink(Ramp.BLAST,1,fade).bolt(a,b,.082,seed,.18,2);
            }
            case 41,42,43 -> {
                for (int i=0;i<id-40;i++) {
                    Vec3 gem=a.add(side(b).scale(-.63)).add(0,.1+i*.31,0).add(b.scale(.72));
                    p.ink(Ramp.SPARK,.93,fade).crystal(gem,UP,.19,.09);
                }
            }
            case 44,49 -> {
                double r=id==44?2:1;
                Vec3 x=side(b);
                p.ink(Ramp.HOLY,.65,fade);
                rose(p,a,x,UP,r,0);
                for (int i=0;i<8;i++) {
                    Vec3 ray=turn(x,UP,i*Math.PI/4);
                    p.ink(i%2==0?Ramp.SPARK:Ramp.GUARD,.8,fade).streak(a.add(ray.scale(.32)),a.add(ray.scale(r)),.038);
                }
            }
            case 45,46,47,48 -> {
                Vec3 d=b.subtract(a).normalize(),x=side(d),u=x.cross(d).normalize();
                if (d.lengthSqr()<.5) return;
                if (id==45 || id==47) {
                    for (int i=1;i<=4;i++) {
                        Vec3 hub=a.lerp(b,.2*i);
                        p.ink(i%2==0?Ramp.HOLY:Ramp.SPARK,.75,fade);
                        rose(p,hub,x,u,.1+1.4*(id==45?k:s),spin*(i%2==0?1:-1));
                    }
                }
                if (id==48) rose(p.ink(Ramp.SPARK,.9,fade),a.lerp(b,k),x,u,.72,spin);
                else p.ink(Ramp.SPARK,.82,fade).beam(a,b,id==45?.022:id==47?.32*(1-k):.11);
            }
            case 50,51,52,53,54,55 -> {
                Vec3 d=b.subtract(a);
                if (d.lengthSqr()<.01) return;
                if (id==50 || id==51 || id==53) {
                    p.ink(id==50?Ramp.BLOOD:Ramp.MOON,.76,fade).streak(a,b,id==53?.065:.024);
                    p.ring(a,side(d),UP,.29,.04);
                } else {
                    Vec3 mid=a.lerp(b,.5),x=flat(d);
                    double r=Math.max(.6,d.length()*.5);
                    for (int i=0;i<2;i++) {
                        double w=i*Math.PI+spin;
                        p.ink(i==0?Ramp.BLOOD:Ramp.MOON,.95,fade);
                        if (id==54) p.beam(a.add(0,i==0?1:-1,0),b.add(0,i==0?-1:1,0),.13*(1-k));
                        else p.slash(id==55?a:mid,x,id==55?side(d):UP,id==55?2*r:r,w,w+2.92,.25,k);
                    }
                }
            }
            case 60,61,62,63,64,65 -> {
                if (id==61) {
                    p.ink(Ramp.PEARL,.9,fade).board(Cell.TWINKLE,0,a.add(b.scale(.87)).add(side(b).scale(.55)),.34,spin);
                } else if (id==65) {
                    p.ink(Ramp.INK,.72,fade).spike(floor,a.add(0,.8,0),.34);
                    p.ink(Ramp.PEARL,.85,fade).streak(a,a.add(side(b).scale(1.6)),.042);
                } else if (a.distanceToSqr(b)>.01) {
                    p.ink(Ramp.INK,1,fade).streak(a,b,id==63?.31*(1-k):.048);
                    p.ink(Ramp.PEARL,.96,fade).streak(a,b,id==63?.10:.014);
                    if (id==62 || id==63) for (int i=0;i<22;i++) {
                        Vec3 page=a.lerp(b,chance(55,i)).add(polar(i*2.4,(id==62?1-k:k)*3.1,(chance(24,i)-.3)*2));
                        p.ink(i%3==0?Ramp.INK:Ramp.PEARL,.83,fade)
                            .box(page,turn(X,UP,i+spin).scale(.08),turn(X,UP,i+spin+1.57).scale(.17),Z.scale(.012));
                    }
                }
            }
            case 70 -> {
                p.ink(Ramp.SOOT,.97,fade).box(a,X.scale(.19),UP.scale(.24),Z.scale(.19));
                for (int i=-1;i<=1;i+=2) p.ink(Ramp.RUST,.92,fade).ring(a.add(0,.14*i,0),X,Z,.26,.033);
                p.ink(Ramp.SPARK,1,fade).sparks(a.add(0,.26,0),UP,.7,5,.44,t,life,.038,seed);
            }
            case 71,74,75 -> {
                if (a.distanceToSqr(b)<.01) return;
                p.ink(Ramp.BLAST,.95,fade).streak(a,b,id==71?.026:id==75?.21:.087);
                p.ink(Ramp.SPARK,1,fade).board(Cell.TWINKLE,0,a.lerp(b,k),id==71?.23:.91,spin);
            }
            case 72 -> {
                Vec3 right=side(b);
                for (int i=0;i<3;i++) {
                    Vec3 aim=a.add(b.scale(3+i)),gun=aim.add(right.scale(i==1?-4:4)).add(0,5,0);
                    Vec3 axis=aim.subtract(gun).normalize();
                    p.ink(Ramp.SOOT,1,fade).shaft(gun.subtract(axis.scale(2*s)),gun,.49);
                    p.ink(Ramp.SPARK,.94,fade).ring(gun,side(axis),side(axis).cross(axis).normalize(),.43,.102);
                    p.streak(gun,aim,.024);
                }
            }
            case 73 -> {
                p.ink(Ramp.BLAST,1,fade).ring(a,X,Z,b.x*s,.18*(1-k));
                p.ink(Ramp.SPARK,1,fade).sparks(a,UP,3,27,b.x,t,life,.082,seed);
                p.ink(Ramp.SMOKE,.82,fade).dust(a,b.x,14,.77,k,seed);
            }
        }
    }
    // Each scene has its own world anchor. Collapse and release coincide with the server score.
    private static void finale(Pen p,int id,Vec3 a,Vec3 b,double t,double life,long seed) {
        double k=t/life, gone=ease((k-.8)*5), spin=t*.083;
        Vec3 d=flat(b),r=side(d);
        switch (id) {
            case 80 -> {
                // Two jaws of the abyss. The fangs rise around the whirlpool before the bite.
                double open=out(t/18)*(1-ease((t-34)/9)), breach=out((t-42)/13);
                Vec3 mid=a.add(0,-.78+6*breach,0);
                for (int jaw:new int[]{-1,1}) {
                    Vec3 last=null;
                    for (int i=0;i<=16;i++) {
                        double angle=i*Math.PI/16;
                        Vec3 tooth=mid.add(r.scale(Math.cos(angle)*3.05))
                                .add(d.scale(jaw*Math.sin(angle)*3*open)).add(0,.48*Math.sin(angle),0);
                        if (last!=null) {
                            p.ink(Ramp.STORM,.98,gone).shaft(last,tooth,.25);
                            p.ink(Ramp.FOAM,1,gone).spike(tooth,tooth.add(0,(i%2==0?1.85:.98)*open+.18,0)
                                    .add(d.scale(-jaw*.37)),.18);
                        }
                        last=tooth;
                    }
                    Vec3 eye=mid.add(r.scale(jaw*2.38)).add(d.scale(1.88*open)).add(0,.38,0);
                    p.ink(Ramp.SPARK,1,gone).board(Cell.TWINKLE,0,eye,1.16,spin);
                }
                for (int j=0;j<3;j++) {
                    double w=j*Math.TAU/3;
                    p.ink(Ramp.WATER,.82,gone).water(q->mid.add(polar(w+q*4+spin,3.2-q*2,-q*6)),q->.3+.24*q,18);
                }
            }
            case 81 -> {
                for (int i=0;i<4;i++) {
                    double w=i*Math.PI/2;
                    p.ink(i%2==0?Ramp.STORM:Ramp.FOAM,.92,gone).water(
                        q->a.lerp(b,q*out(k*3)).add(polar(w+5*q,.6*q,0)),q->.16*(1-q),14);
                }
            }
            case 82 -> {
                // A suspended, fractured mass drops through three orbiting belts.
                double drop=in((t-39)/13), age=out(t/22);
                Vec3 core=a.add(0,6.4-6.8*drop,0);
                for (int i=0;i<24;i++) {
                    double w=2.4*i+spin;
                    double y=i/12.-1, radius=Math.sqrt(1-y*y)*1.65;
                    Vec3 axis=polar(w,radius,y*1.6);
                    double scale=.11+.44*age;
                    Vec3 rock=core.add(axis.scale(age)).add(0,Math.max(0,t-52)*.08,0);
                    p.ink(Ramp.SOOT,1,gone).box(rock,turn(X,Z,w).scale(scale),UP.scale(scale),turn(X,Z,w+1.57).scale(scale));
                    p.ink(Ramp.BLAST,.96,gone).bolt(core,rock.add(axis.scale(.35)),.087,51+i,.11,0);
                }
                for (int j=0;j<3;j++) {
                    double w=j*2.094+spin;
                    Vec3 x=turn(X,Z,w),y=turn(X,Z,w+1.57).add(0,.55,0).normalize();
                    p.ink(Ramp.BLAST,.9,gone).slash(core,x,y,2.8-.42*j,spin,spin+4.1,.11,.52);
                    p.ink(Ramp.RUST,.93,gone).bolt(core,a.add(x.scale(3.7)),.056,seed+j,.27,2);
                }
            }
            case 83 -> {
                for (int i=0;i<12;i++) {
                    Vec3 foot=a.lerp(b,i/12.).add(0,-.78,0);
                    double h=Math.sin(Math.PI*span(k,i*.027,1))*3.9;
                    p.ink(Ramp.SOOT,.97,gone).spike(foot,foot.add(0,h,0),.43);
                    p.ink(Ramp.BLAST,.86,gone).streak(foot,foot.add(0,h,0),.074);
                }
            }
            case 84 -> {
                Vec3 axis=flat(b.subtract(a)),x=side(axis);
                double grow=out(t/30);
                Vec3 sun=a.lerp(b,.72).add(0,3.3*grow,0);
                for (int i=0;i<12;i++) {
                    double w=Math.TAU*i/12+spin*.4;
                    Vec3 u=turn(x,UP,w),v=turn(x,UP,w+Math.PI/2);
                    Vec3 focus=sun.add(u.scale(2.3*grow));
                    p.ink(i%2==0?Ramp.HOLY:Ramp.SPARK,.89,gone).spike(focus.add(u.scale(1.3)),focus.subtract(u.scale(1.3)),.31*grow);
                    p.ink(Ramp.SPARK,.9,gone).ring(focus,u,v,.45*grow,.046);
                }
                p.ink(Ramp.HOLY,.95,gone);
                rose(p,sun,x,UP,1.45*grow,-spin);
                p.board(Cell.TWINKLE,0,sun,1.4+3*in(t/47),spin);
                for (int i=1;i<=4;i++) {
                    Vec3 center=a.lerp(b,i/5.).add(0,1,0);
                    for (int side:new int[]{-1,1}) {
                        Vec3 col=center.add(x.scale(2.6*side));
                        p.ink(Ramp.SPARK,.7,gone).shaft(col.add(0,-2,0),col.add(0,3*grow,0),.084);
                        p.streak(col.add(0,3*grow,0),center.add(0,4.6*grow,0),.061);
                    }
                }
                if (t>42) p.ink(Ramp.HOLY,.93,gone).beam(sun,b,.36*in((t-42)/5));
            }
            case 85 -> {
                for (int j=0;j<8;j++) p.ink(Ramp.HOLY,.82,gone)
                    .slash(a,turn(X,Z,j*Math.PI/8),UP,5,0,Math.PI,.15,.5);
            }
            case 86,87 -> {
                p.ink(id==86?Ramp.BLOOD:Ramp.MOON,.84,gone).streak(a,b,.042);
                p.ring(a,side(b.subtract(a)),UP,.41,.051);
            }
            case 88 -> {
                Vec3 mid=a.lerp(b,.5).add(0,2.8,0),x=flat(b.subtract(a));
                for (int j:new int[]{-1,1}) {
                    double q=ease(t/56),w=j*(1-q)*Math.PI;
                    Vec3 moon=mid.add(turn(x,UP,w).scale(2.6*j*(1-q)));
                    p.ink(j==1?Ramp.MOON:Ramp.BLOOD,1,gone);
                    p.ring(moon,x,UP,1.29,.11);
                    p.slash(moon,x,UP,1.16,w,w+Math.PI,.65,.52);
                    p.ink(Ramp.PEARL,.9,gone).streak(moon,j==1?a:b,.034);
                }
                if (t>=54) for (int j:new int[]{-1,1})
                    p.ink(Ramp.PEARL,1,gone).beam(mid.add(x.scale(4)).add(0,j*3,0),mid.add(x.scale(-4)).add(0,-j*3,0),.18);
            }
            case 89 -> {
                Vec3 x=side(flat(b.subtract(a))), mid=a.lerp(b,.55);
                double split=out((t-54)/14);
                for (int i=0;i<32;i++) {
                    double w=i*Math.TAU/32;
                    Vec3 unit=turn(x,UP,w);
                    Vec3 at=mid.add(unit.scale(3.4*ease(t/22))).add(x.scale((i<16?1:-1)*split*4));
                    p.ink(Ramp.INK,.92,gone).box(at,unit.scale(.53),turn(x,UP,w+1.57).scale(.34),flat(b.subtract(a)).scale(.023));
                    p.ink(Ramp.PEARL,1,gone).streak(at,at.add(unit.scale(.47)),.036);
                    if (i%4==0) p.ink(Ramp.BLOOD,.97,gone).board(Cell.TWINKLE,0,at,.52,spin);
                }
                if (t>=48) p.ink(Ramp.PEARL,1,gone).beam(mid.subtract(x.scale(6)),mid.add(x.scale(6)),.051);
            }
            case 90 -> {
                // Show the broadside to the swordsman. This basis also drives the three projectiles.
                Vec3 keel=a.add(d.scale(9)).add(0,1.24+1.85*(1-out(t/14)),0);
                for (int i=0;i<6;i++) {
                    double length=2.15+i*.38;
                    double breadth=.36+i*.148;
                    Vec3 deck=keel.add(0,i*.245,0);
                    p.ink(i==5?Ramp.RUST:Ramp.SOOT,1,gone)
                        .box(deck,r.scale(length),UP.scale(.13),d.scale(breadth));
                    for (int j:new int[]{-1,1}) {
                        Vec3 edge=deck.add(r.scale(length*j));
                        p.ink(Ramp.BARK,1,gone).spike(edge,edge.add(r.scale(j*1.04)).add(0,.64,0),breadth*.7);
                    }
                }
                Vec3 prow=keel.add(r.scale(4.35)).add(0,1.55,0);
                p.ink(Ramp.RUST,.98,gone).shaft(prow,prow.add(r.scale(1.55)).add(0,.97,0),.106);
                for (int j=-1;j<=1;j++) {
                    Vec3 port=keel.add(r.scale(j*1.86)).add(0,.76,0).subtract(d.scale(1.54));
                    p.ink(Ramp.STEEL,1,gone).shaft(port,port.add(d.scale(1.3)),.29);
                    p.ink(Ramp.BLAST,1,gone).ring(port,r,UP,.3,.069);
                    double flash=1-Math.min(1,Math.abs(t-(j<0?18:j==0?34:52))/4);
                    if (flash>0) p.ink(Ramp.SPARK,1,gone).board(Cell.TWINKLE,0,port,flash*1.64,spin);
                }
                for (int i=-1;i<=1;i++) {
                    double h=i==0?5.53:4.13, width=i==0?1.3:.81;
                    Vec3 foot=keel.add(r.scale(i*2.52)), mast=foot.add(0,h,0);
                    p.ink(Ramp.BARK,1,gone).shaft(foot,mast,.097);
                    Vec3 yard=mast.add(0,-.46,0);
                    p.ink(Ramp.RUST,1,gone).shaft(yard.subtract(r.scale(width+.16)),yard.add(r.scale(width+.16)),.062);
                    for (int j:new int[]{-1,1}) p.ink(Ramp.SPARK,.75,gone)
                            .streak(mast,foot.add(r.scale(j*1.63)).add(0,1.33,0),.021);
                    for (int row=0;row<12;row++) {
                        double q=row/11.;
                        Vec3 at=yard.add(0,-q*(h-2.23),0).subtract(d.scale(.14+.42*Math.sin(q*3.14)));
                        p.ink(row==0||row==11?Ramp.RUST:Ramp.SOOT,.97,gone)
                                .box(at,r.scale(width*(1-.12*q)),UP.scale((h-2.23)/21),d.scale(.05));
                    }
                    if (i==0) {
                        Vec3 crest=yard.add(0,-1.54,0).subtract(d.scale(.63));
                        p.ink(Ramp.SPARK,.96,gone).ring(crest,r,UP,.58,.085);
                        for (int j:new int[]{-1,1}) p.streak(crest.add(r.scale(.75)).add(0,j*.68,0),
                                crest.subtract(r.scale(.75)).add(0,-j*.68,0),.051);
                        p.ink(Ramp.BLOOD,1,gone).spike(mast,mast.subtract(r.scale(1.52)).add(0,.26*Math.sin(spin),0),.21);
                    }
                }
                for (int i=0;i<4;i++) {
                    double off=i*.4;
                    p.ink(i%2==0?Ramp.BLAST:Ramp.SMOKE,.72,gone).water(
                            q->keel.add(r.scale((q-.5)*9)).add(0,-.13+Math.sin(q*10+spin+off)*.2,0)
                              .add(d.scale(off-.8)),q->.2*Math.sin(q*Math.PI),14);
                }
            }
            case 91 -> {
                Vec3 shell=a.lerp(b,k).add(0,5*k*(1-k),0);
                p.ink(Ramp.BLAST,.95,gone).streak(a,shell,.065);
                p.ink(Ramp.SPARK,1,gone).board(Cell.TWINKLE,0,shell,1.5,spin);
                p.ink(Ramp.DRAGON,.94).ring(b.add(0,-.91,0),X,Z,1.25,.09);
            }
            case 93,94 -> {
                if (a.distanceToSqr(b)<1e-6) return;
                Vec3 side=side(b.subtract(a));
                p.ink(Ramp.INK,.93,gone).scratch(a,b,side.scale(id==93?.24:.05),true);
                p.ink(id==93?Ramp.PEARL:Ramp.BLOOD,1,gone).streak(a,b,id==93?.078:.029);
                if (id==93) {
                    p.ink(Ramp.WHITE,1,gone).board(Cell.TWINKLE,0,b,.6*(1-k),spin);
                    p.bolt(a,b,.021,seed,.22,1);
                }
            }
            case 95 -> {
                Vec3 x=side(b),y=x.cross(b).normalize();
                p.ink(Ramp.PEARL,1,gone).slash(a,x,y,1.2*out(k*3),-.9,4.6,.13,k);
                for (int i=0;i<9;i++) {
                    double w=Math.TAU*i/9;
                    Vec3 shard=a.add(turn(x,y,w).scale((.25+chance(seed,i))*out(k)*1.9))
                            .add(0,.45*k-1.28*k*k,0);
                    p.ink(i%3==0?Ramp.PEARL:i%3==1?Ramp.INK:Ramp.BLOOD,.96,gone)
                            .box(shard,turn(x,y,w+spin).scale(.15),turn(x,y,w+spin+1.57).scale(.063),b.scale(.031));
                }
                p.ink(Ramp.WHITE,.89,gone).sparks(a,UP,2.4,10,1.6,t,life,.045,seed);
            }
            case 92 -> {
                p.ink(Ramp.SOOT,.95,gone).smoke(a,2,3.4,13,1,k,seed);
                p.ink(Ramp.BLAST,1,gone).sparks(a,UP,3.1,35,4,t,life,.13,seed);
            }
        }
    }
}
