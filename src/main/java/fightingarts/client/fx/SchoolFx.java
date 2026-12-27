package fightingarts.client.fx;

import fightingarts.StyleId;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** The server supplies world-space contact points. Keep the hazard visible through the anticipation. */
public final class SchoolFx {
    private SchoolFx() {}

    public static void paint(Pen p, StyleId school, int shape, Vec3 a, Vec3 b, boolean awake, double t, double life, long seed) {
        double k = t/life, fade = ease((k-.66)*3), spin = t*.14;
        Ramp tint = switch (school) {
            case SONDA -> awake ? Ramp.WATER : Ramp.STORM;
            case QUILHA -> awake ? Ramp.GOLD : Ramp.RUST;
            case FAROL -> awake ? Ramp.HOLY : Ramp.SPARK;
            case SEDA -> shape == 6 ? Ramp.WHITE : awake ? Ramp.INK : Ramp.BLOOD;
            case NEVE -> awake ? Ramp.ICE : Ramp.PEARL;
            default -> awake ? Ramp.BLAST : Ramp.STEEL;
        };
        Vec3 x = new Vec3(1,0,0), z = new Vec3(0,0,1);
        p.ink(tint,1,fade).seed(seed);
        if (shape == 9) {
            p.ring(a.add(b.scale(.62)),side(b),UP,.8,.08);
            p.ink(Ramp.WHITE,.85,fade).ring(a.add(b.scale(.62)),side(b),UP,.72,.025);
            return;
        }
        if (shape == 10) {
            // The silhouette behind the awakening differs for each school.
            for (int i=0;i<12;i++) {
                Vec3 foot = a.add(polar(i*Math.PI/6,4+out(k)*2,-1));
                double h = (1.3+chance(seed,i)*4)*out(k*4);
                p.ink(tint,.82,fade);
                switch (school) {
                    case SONDA -> p.water(q -> foot.add(polar(q*4+spin,.54,q*h)), q -> .23*(1-q), 12);
                    case QUILHA -> {
                        p.box(foot.add(0,h*.5,0),x.scale(.4),UP.scale(h*.5),z.scale(.4));
                        p.spike(foot.add(0,h,0),foot.add(0,h+1,0),.65);
                    }
                    case FAROL -> p.beam(a.add(0,3,0),foot.add(polar(spin,2,h*.45)),.23);
                    case SEDA -> p.scratch(foot, a.add(polar(i*Math.PI/6+Math.PI,4,h)), UP.scale(.16),true);
                    case NEVE -> {
                        for (int j=0;j<5;j++) p.board(Cell.SNOW,j,foot.add(polar(j+spin,.9,h+j*.72-k*2)),.26,spin+j);
                    }
                    default -> p.ring(foot.add(0,h*.12,0),x,z,1.1,.08);
                }
            }
            return;
        }
        if (shape == 3) {
            Vec3 bell = a.add(0,.48+.06*Math.sin(spin),0);
            for (int i=0;i<=7;i++) p.ring(bell.add(0,.48-i*.1,0),x,z,.13+.33*Math.sqrt(i/7.)+(i==7?.1:0),.052);
            p.ink(Ramp.GOLD,1,fade).crystal(bell.add(.18*Math.sin(spin),-.47,0),UP,.28,.13);
            p.ink(Ramp.JADE,.85,fade).ring(bell.add(0,-.27,0),x,z,.55,.04);
            return;
        }
        if (shape == 4) {
            Vec3 light = a.add(0,1.3,0);
            p.shaft(a,light,.09);
            p.ring(light,x,z,.45,.05);
            p.beam(light,light.add(b.yRot((float)spin).scale(4)),.18);
            p.ink(Ramp.WHITE,1,fade).board(Cell.TWINKLE,0,light,1,spin);
            return;
        }
        if (shape == 2) {
            if (school == StyleId.SONDA) {
                for (int i=0;i<3;i++) {
                    double w = spin+i*2.094;
                    p.water(q -> a.add(polar(w+q*4,.5*(1-q),q*2*out(k)-.8)),q -> .1*(1-q),12);
                }
                p.ink(Ramp.RUST,1,fade).crystal(a.add(0,1-k,0),UP,.35,.14);
            } else if (school == StyleId.NEVE) {
                for (int i=0;i<9;i++) p.board(Cell.SNOW,i,a.add(polar(i+spin,.72,1.2-k*1.6)),.21,i+spin);
            } else p.sparks(a,b,1,16,.42,t,life,.05,seed);
            return;
        }
        if (a.distanceToSqr(b)<.001) return;
        double width = shape == 7 ? .045 : shape == 8 ? .32 : shape == 1 ? .115 : .038;
        p.beam(a,b,width);
        if (shape == 7) {
            p.ring(b,x,z,.9-.5*k,.052);
            for (int i=0;i<9;i++) p.board(Cell.TWINKLE,i,a.lerp(b,(i+k)/9),.16,.4);
        }
        p.ink(Ramp.WHITE,.86,fade).streak(a,b,width*.38);
        if (shape == 1 || shape == 8) p.ink(tint,1,fade).sparks(b, a.subtract(b).normalize(),.8,12,.45,t,life,.04,seed);
    }
}
