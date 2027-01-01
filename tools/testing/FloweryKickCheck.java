package fightingarts;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static fightingarts.Flowery.*;

/**
 * Os tres chutes do clique vistos em terceira pessoa: a perna que chuta tem que subir de verdade na hora do golpe, no modelo que o
 * jogo desenha, para ele mesmo e para quem olha, parado e andando, nos tres modos.
 */
final class FloweryKickCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int LENGTH = 24;
    private record Case(boolean remote, StyleMode mode, boolean walking, int combo) {}
    private static final List<Case> CASES = new ArrayList<>();
    private static RemotePlayer watched;
    private static int at, age = -1, failed, settle = 20;
    private static long start;
    private static float peak, before, aside;

    static void install() {
        for (boolean remote : new boolean[]{true, false})
            for (var mode : new StyleMode[]{StyleMode.SIMPLE, StyleMode.COMMON, StyleMode.AWAKENED})
                for (boolean walking : new boolean[]{false, true})
                    for (int combo = 1; combo <= 3; combo++) CASES.add(new Case(remote, mode, walking, combo));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (MC.player == null || MC.level == null || at >= CASES.size()) return;
            MC.options.pauseOnLostFocus = false;
            if (MC.screen != null) MC.setScreen(null);
            if (--settle > 0) return;
            step();
        });
    }

    private static void step() {
        Case c = CASES.get(at);
        long now = MC.level.getGameTime();
        if (watched == null) {
            // Longe da camera, para so este teste mexer na pose dele.
            watched = new RemotePlayer(MC.level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "KickObserverQA"));
            watched.setId(Integer.MAX_VALUE - 9);
            watched.setPos(MC.player.getX(), MC.player.getY() + 180, MC.player.getZ());
            MC.level.addEntity(watched);
        }
        AbstractClientPlayer p = c.remote ? watched : MC.player;
        if (age < 0) {
            age = 0;
            start = now + 5;
            peak = before = aside = 0;
        }
        fightingarts.client.AnimationRenderer.STATES.put(p.getUUID(), new StyleState(p.getUUID(), "ACTIVE", now - 400, 0, 0, List.of(), -1, -1, false, c.mode, now + 4000, StyleId.FLOWERY));
        if (now == start || age == 5) {
            start = now;
            Flowery.status.accept(new Status(p.getUUID(), BASIC, c.combo, now, new long[8], 0, 0, 0, 0));
        }
        p.setOnGround(true);
        p.setSprinting(false);
        p.zo = p.getZ() - (c.walking ? .12 : 0);
        p.xo = p.getX();
        p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = 0;
        p.setYRot(0);
        PlayerModel<AbstractClientPlayer> model = ((PlayerRenderer) MC.getEntityRenderDispatcher().getRenderer(p)).getModel();
        model.setupAnim(p, 0, 0, p.tickCount, 0, 0);
        ModelPart leg = c.combo == 2 ? model.leftLeg : model.rightLeg;
        float raised = raised(leg);
        int since = (int) (now - start);
        if (age < 5) before = Math.max(before, raised);
        else if (since >= BLOW_AT[c.combo] && since <= BLOW_AT[c.combo] + 3) {
            peak = Math.max(peak, raised);
            aside = Math.max(aside, Math.abs(leg.x + 12 * foot(leg).x));
        }
        if (++age < LENGTH) return;
        // O tronco tem 4 para cada lado. Por tras, o pe dos dois primeiros tem que aparecer ao lado dele.
        boolean ok = peak > 62 && peak > before + 15 && (c.combo == 3 || aside > 7);
        System.out.printf("[QA] kick %s leg %.0f degrees, %.0f before, foot %.1f aside%n", c, peak, before, aside);
        if (!ok) { failed++; System.out.println("FA-KICK FAIL the leg stays down or behind the body in " + c); }
        age = -1;
        if (++at < CASES.size()) return;
        MC.level.removeEntity(watched.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        System.out.println(failed == 0 ? "FA-REVIEW PASS Flowery kicks " + CASES.size() + " cases" : "FA-KICK FAIL total " + failed);
        MC.stop();
    }

    /** Graus entre a perna e a vertical. */
    private static float raised(ModelPart leg) {
        return (float) Math.toDegrees(Math.acos(Math.clamp(foot(leg).y, -1, 1)));
    }

    private static Vector3f foot(ModelPart leg) {
        return new Quaternionf().rotationZYX(leg.zRot, leg.yRot, leg.xRot).transform(new Vector3f(0, 1, 0));
    }
}
