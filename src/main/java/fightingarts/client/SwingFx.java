package fightingarts.client;

import fightingarts.StyleId;
import fightingarts.StyleState;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;

/** Wakes of the ordinary blows. Matter, Kung Fu and Highwood already draw theirs with the blow itself. */
final class SwingFx {
    private static final double LIFE = 8, RISE = .24;

    private SwingFx() {}

    static void changed(StyleState before, StyleState now) {
        if (now.combo() == 0 || !now.phase().equals("ACTIVE") || before != null && before.comboStart() == now.comboStart()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getPlayerByUUID(now.playerId()) instanceof AbstractClientPlayer player)) return;
        boolean awakened = now.mode() == fightingarts.StyleMode.AWAKENED;
        long seed = now.comboStart() * 7 + now.combo();
        if (now.style() == StyleId.SANTORYU) {
            var ink = awakened ? Ramp.STORM : Ramp.WIND;
            switch (now.combo()) {
                case 1 -> cut(player, 1.6, ink, .62, 2.15, true, seed);
                case 2 -> cut(player, 1.6, ink, .62, 2.15, false, seed);
                default -> {
                    cut(player, 2.4, ink, .95, 2.35, true, seed);
                    cut(player, 2.9, Ramp.LIME, .95, 2.35, false, seed + 3);
                }
            }
        } else if (now.style() == StyleId.ENXADA) {
            if (now.combo() == 1) cut(player, 2.0, Ramp.RUST, .16, 2.5, true, seed);
            else cut(player, .8, awakened ? Ramp.BLOOD : Ramp.RUST, 1.42, 2.4, false, seed);
        }
    }

    /**
     * A cut starts on the side of the hand that strikes, high, and ends low on the other side, like the blade.
     *
     * @param tilt  how far the cut leans from the horizon, in radians
     * @param right whether the blade comes from the right of the player
     */
    private static void cut(AbstractClientPlayer player, double delay, Ramp ink, double tilt, double reach, boolean right, long seed) {
        FxStage.play(player.position(), delay, LIFE, (p, t) -> {
            Vec3 look = player.getViewVector(p.partial()), flat = new Vec3(look.x, look.y * .5, look.z).normalize();
            Vec3 across = Pen.side(flat), high = across.cross(flat);
            boolean own = player == Minecraft.getInstance().player && SkillEffects.firstPerson();
            // A cut at the height of the eyes would be a line. It starts lower and rises, so that its face can be seen.
            Vec3 ahead = own ? flat.scale(Math.cos(RISE)).add(high.scale(Math.sin(RISE))) : flat;
            if (own) high = across.cross(ahead);
            Vec3 x = across.scale((right ? 1 : -1) * Math.cos(tilt)).add(high.scale(Math.sin(tilt)));
            Vec3 o = player.getPosition(p.partial()).add(0, own ? .98 : 1.12, 0).add(flat.scale(own ? .35 : .10));
            // Up close, a longer cut would pass behind the target.
            double r = own ? reach - .3 : reach, k = t / LIFE;
            p.ink(ink).seed(seed);
            p.slash(o, x, ahead, r, -.25, Math.PI + .1, own ? .46 : .30, k);
            p.ink(Ramp.WHITE).seed(seed + 5);
            p.slash(o, x, ahead, r * 1.02, -.15, Math.PI, .045, k * 1.14);
        });
    }
}
