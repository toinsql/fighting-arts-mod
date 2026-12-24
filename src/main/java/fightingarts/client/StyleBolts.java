package fightingarts.client;

import fightingarts.client.fx.HighwoodFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

/** Lightning that a skill calls is drawn by the effects of the mod. Every other bolt keeps the vanilla look. */
public final class StyleBolts {
    private static final int WAIT = 34;
    private static final double AROUND = 7;
    private static final List<Call> CALLS = new ArrayList<>();
    private static final List<Integer> SEEN = new ArrayList<>();

    private StyleBolts() {}

    private record Call(Vec3 at, long tick) {}

    static void expect(Vec3 at) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        CALLS.removeIf(call -> now - call.tick > WAIT || now < call.tick);
        CALLS.add(new Call(at, now));
    }

    /** True when the vanilla drawing of this bolt has to stay away. */
    public static boolean drawn(LightningBolt bolt) {
        if (CALLS.isEmpty()) return false;
        long now = bolt.level().getGameTime();
        Vec3 at = bolt.position();
        Call near = null;
        for (var call : CALLS)
            if (now - call.tick <= WAIT && now >= call.tick && (near == null || call.at.distanceToSqr(at) < near.at.distanceToSqr(at))) near = call;
        if (near == null || near.at.distanceToSqr(at) > AROUND * AROUND) return false;
        if (!SEEN.contains(bolt.getId())) {
            if (SEEN.size() > 48) SEEN.removeFirst();
            SEEN.add(bolt.getId());
            // The first bolt is part of the impact. The ones around it get their own drawing.
            if (near.at.distanceToSqr(at) > 6.5) {
                double light = FxStage.light(at);
                long seed = bolt.getId() * 31L;
                FxStage.play(at, 18, (p, t) -> HighwoodFx.impact(p, at, HighwoodFx.LIGHTNING, .8, light, t, 18, seed));
            }
        }
        return true;
    }
}
