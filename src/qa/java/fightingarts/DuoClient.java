package fightingarts;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** One of the two connected games of Duo: looks at the other player and presses real keys. */
@EventBusSubscriber(modid = FightingArts.MOD_ID, value = Dist.CLIENT)
final class DuoClient {
    private static int beat, shots;
    private static String last = "";

    private DuoClient() {}

    private static void tap(KeyMapping k) { k.setDown(true); KeyMapping.click(k.getKey()); }

    @SubscribeEvent
    static void tick(ClientTickEvent.Pre e) {
        if (!Duo.SIDE.equals("client")) return;
        Minecraft mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        if (mc.level == null || mc.player == null) return;
        if (mc.screen != null) mc.setScreen(null);
        for (KeyMapping k : mc.options.keyMappings) if (k.isDown()) k.setDown(false);
        Player other = mc.level.players().stream().filter(x -> x != mc.player).findFirst().orElse(null);
        var s = fightingarts.client.StyleClient.local();
        if (other == null || s == null || !s.phase().equals("ACTIVE")) return;
        String now = s.style() + "_" + s.mode();
        if (!now.equals(last)) { last = now; shots = 0; beat = 0; }
        beat++;
        Vec3 d = other.getEyePosition().subtract(mc.player.getEyePosition()).subtract(0, .3, 0);
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        if (d.horizontalDistance() > 2.4) mc.options.keyUp.setDown(true);
        mc.options.setCameraType(beat / 60 % 2 == 0 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
        if (s.style() == StyleId.HIGHWOOD) mc.options.keyAttack.setDown(beat % 26 < 22);
        else if (beat % 5 == 0) tap(mc.options.keyAttack);
        // The two do not press the same thing at the same time.
        int shift = mc.player.getScoreboardName().equals("Ana") ? 0 : 3;
        if ((beat + shift * 6) % 24 == 0) tap(mc.options.keyHotbarSlots[((beat + shift * 24) / 24) % 6]);
        if (beat % 37 == 0 && shots++ < 5) Screenshot.grab(mc.gameDirectory, "duo_" + now.toLowerCase(java.util.Locale.ROOT) + "_" + shots + ".png", mc.getMainRenderTarget(), c -> {});
    }
}
