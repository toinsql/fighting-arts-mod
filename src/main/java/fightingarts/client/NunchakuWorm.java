package fightingarts.client;

import fightingarts.Nunchaku;
import fightingarts.client.fx.NunchakuFx;
import fightingarts.client.fx.Pen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A minhoca em viagem. O servidor diz onde a boca esta a cada tick, e o corpo passa por onde ela passou. */
final class NunchakuWorm {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<Integer, NunchakuWorm> ALIVE = new HashMap<>();
    private static final double LENGTH = 7.5, THICK = .56;
    /** Quanto ela ainda afunda depois do tombo. */
    private static final int SINK = 16;

    private final List<Vec3> trail = new ArrayList<>();
    private Vec3 way = new Vec3(0, 1, 0);
    private int age;
    private long told;

    static void clear() { ALIVE.clear(); }

    static void move(Nunchaku.Fx f) {
        long now = MC.level.getGameTime();
        var w = ALIVE.get(f.actor());
        if (w == null || f.duration() < w.age) ALIVE.put(f.actor(), w = new NunchakuWorm());
        if (w.trail.isEmpty()) for (int i = 12; i > 0; i--) w.trail.add(f.from().add(0, -.75 * i, 0));
        w.trail.add(f.from());
        w.way = f.to();
        w.age = f.duration();
        w.told = now;
        // Quem esta na boca anda junto com ela, sem o atraso normal das criaturas.
        if (f.n() > 0 && MC.level.getEntity(f.n() - 1) instanceof LivingEntity e && e != MC.player) {
            Vec3 at = f.from().subtract(0, e.getBbHeight() * .5, 0);
            e.lerpTo(at.x, at.y, at.z, e.getYRot(), e.getXRot(), 1);
        }
    }

    static void tick() {
        long now = MC.level.getGameTime();
        ALIVE.values().removeIf(w -> {
            long quiet = now - w.told;
            if (quiet < 2) return false;
            // Sem noticia: ela caiu. A boca some no portal e o corpo vai atras.
            w.trail.add(w.trail.getLast().add(0, -.95, 0));
            w.age++;
            return quiet > SINK;
        });
    }

    static void paint(Pen p, float partial) {
        ALIVE.forEach((id, w) -> w.draw(p, partial, id));
    }

    private void draw(Pen p, float partial, int seed) {
        int n = trail.size();
        if (n < 3) return;
        // A boca fica um tick atras do servidor para andar lisa.
        Vec3 head = trail.get(n - 2).lerp(trail.get(n - 1), partial);
        List<Vec3> line = new ArrayList<>();
        List<Double> far = new ArrayList<>();
        line.add(head);
        far.add(0.0);
        double sum = 0;
        for (int i = n - 2; i >= 0 && sum < LENGTH; i--) {
            double step = trail.get(i).distanceTo(line.getLast());
            if (step < .02) continue;
            sum += step;
            line.add(trail.get(i));
            far.add(sum);
        }
        double length = Math.min(LENGTH, sum);
        if (length < 1) return;
        Vec3 face = head.subtract(at(line, far, .7));
        double open = age < Nunchaku.BITE_AT ? .9 : .12;
        for (int c : Nunchaku.CHOMP_AT) open = Math.max(open, .75 * Math.exp(-Math.pow((age + partial - c + 2.5) / 1.3, 2)));
        if (age >= Nunchaku.CRASH_AT) open = .7;
        double wave = age > Nunchaku.BITE_AT && age < Nunchaku.CLIMB_AT ? .16 : .06;
        Vec3 side = Pen.side(Pen.flat(way));
        NunchakuFx.worm(p, u -> {
            double back = (1 - u) * length;
            return at(line, far, back).add(side.scale(wave * Math.min(1, back) * Math.sin(back * 1.5 - p.now * .55)));
        }, face, length, THICK, open, 0, seed);
    }

    /** O ponto do rastro a essa distancia da boca. */
    private static Vec3 at(List<Vec3> line, List<Double> far, double back) {
        for (int i = 1; i < line.size(); i++) if (back <= far.get(i)) {
            double a = far.get(i - 1), b = far.get(i);
            return line.get(i - 1).lerp(line.get(i), b - a < 1e-6 ? 0 : (back - a) / (b - a));
        }
        return line.getLast();
    }
}
