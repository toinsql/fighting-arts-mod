package fightingarts;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The master shows a technique to the empty air. The clip and its effect are those of the fighters of the style. */
public final class MasterDemo {
    private record Later(long at, ServerLevel level, Runnable act) {}
    private static final List<Later> QUEUE = new ArrayList<>();

    private MasterDemo() {}

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        for (Later l : List.copyOf(QUEUE)) if (l.level.getGameTime() >= l.at) {
            QUEUE.remove(l);
            l.act.run();
        }
    }

    private static void later(ServerLevel level, int ticks, Runnable act) { QUEUE.add(new Later(level.getGameTime() + ticks, level, act)); }

    static void show(StyleMaster master, String id) {
        if (!(master.level() instanceof ServerLevel level)) return;
        StyleId style = master.style();
        long now = level.getGameTime() + 10;
        int windup = 8, length = 46;
        MobTechnique move = null;
        for (MobTechnique t : MobTechnique.kit(style)) if (t.id().equals(id)) move = t;
        if (move != null) { windup = Math.max(5, move.windup()); length = Math.max(windup + 14, move.duration(style, true, 0)); }
        if (id.equals("awaken")) { windup = MobTechnique.awakening(style); length = windup; }
        boolean awake = move != null && move.ultimate() || id.equals("awaken");
        int hit = windup, end = length;
        // A pose fades after a while without news, so a long one is told again.
        for (int i = 0; i < end + 10; i += 10) later(level, i, () -> {
            if (!master.isRemoved()) PacketDistributor.sendToPlayersTrackingEntity(master, new MobFrame(master.getId(), master.getUUID(), style, id,
                    now, now + hit, now + end, awake, false, 0, 200, 0, 1, awake ? now + end : 0, end, level.getGameTime(), null, null));
        });
        Vec3 look = Vec3.directionFromRotation(0, master.getYRot());
        // The blow itself goes past the student, towards the sand.
        Vec3 way = look.yRot((float) Math.toRadians(38));
        Vec3 eye = master.getEyePosition(), feet = master.position();
        if (style == StyleId.SANTORYU && move != null) {
            int kind = switch (move.slot()) { case 1 -> 1; case 3 -> 3; case 4 -> 7; case 5 -> SantoryuSkills.RUSH; case 6 -> 8; default -> 6; };
            Vec3 to = switch (move.slot()) { case 5 -> way; case 4 -> new Vec3(0, .5, 0); case 6 -> feet; default -> eye.add(way.scale(5)); };
            int delay = windup + 10;
            var packet = new SantoryuSkills.Effect(kind, move.slot() == 2 || move.slot() == 0 ? eye : feet, to, master.getId());
            later(level, delay, () -> { if (!master.isRemoved()) PacketDistributor.sendToPlayersTrackingEntity(master, packet); });
        }
        if (style == StyleId.SANTORYU) {
            master.playSound(id.equals("awaken") ? CombatSounds.SANTORYU_AWAKEN.get() : CombatSounds.THREE_SWORDS.get(), 1, 1);
            return;
        }
        if (id.equals("awaken")) { StyleVoices.awakened(master, style); return; }
        master.playSound(BossArts.cry(style), 1, 1);
        if (move == null) return;
        // The effects of a style look for somebody: an unseen body on the sand takes the blow.
        var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, feet.x + way.x * 5, feet.y, feet.z + way.z * 5);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.setInvulnerable(true);
        stand.setSilent(true);
        level.addFreshEntity(stand);
        MobTechnique shown = move;
        later(level, 10, () -> { if (!master.isRemoved()) MobEffectsBridge.start(master, stand, shown, level.getGameTime()); });
        int at = windup + 10;
        for (int pulse = 0; pulse < 12; pulse++) {
            int n = pulse;
            later(level, at, () -> {
                if (!master.isRemoved()) MobEffectsBridge.impact(master, stand, style, shown, awake, stand.position().add(0, 1, 0), level.getGameTime(), n);
            });
            int step = move.interval(pulse, awake);
            if (step <= 0) break;
            at += step;
        }
        later(level, Math.max(at, end) + 30, stand::discard);
    }
}
