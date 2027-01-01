package fightingarts.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.CombatFeedback;
import fightingarts.CombatPresentationConfig;
import fightingarts.CombatSounds;
import fightingarts.StyleId;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Blows in a row beside the crosshair, and the breath of colour at the edges of the screen when a skill leaves. */
final class ComboHud {
    static final int WINDOW = 45;
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation EDGES = ResourceLocation.withDefaultNamespace("textures/misc/vignette.png");
    private static int blows, tint;
    private static double last = -999, glow = -999, mark = -999;
    private static int marked;
    private static float force, health;

    private ComboHud() {}

    static void clear() {
        blows = 0;
        last = glow = mark = -999;
    }

    static void hit(CombatFeedback.Cue cue) {
        double now = time();
        blows = now - last > WINDOW ? 1 : blows + 1;
        last = now;
        int step = step(blows);
        if (step == 0) return;
        mark = now;
        marked = blows;
        if (MC.player != null && !hidden())
            MC.level.playLocalSound(MC.player.getX(), MC.player.getEyeY(), MC.player.getZ(), CombatSounds.COMBO.get(), SoundSource.PLAYERS, .55f,
                    (float) Math.pow(2, Math.min(step - 1, 6) * 2 / 12.0), false);
    }

    /** 1 for the tenth blow, 2 for the twenty-fifth, and one more for every fifty. 0 for all the others. */
    static int step(int blows) {
        return blows == 10 ? 1 : blows == 25 ? 2 : blows > 0 && blows % 50 == 0 ? 2 + blows / 50 : 0;
    }

    static int blows() { return blows; }

    /** The last enemy fell: the count shines once more before it goes. */
    static void finish() {
        mark = time();
        marked = blows;
        if (blows > 0) last = Math.max(last, mark - 1);
        var style = StyleClient.local();
        if (style != null) breathe(CombatHud.accent(style.style()), .7f);
    }

    static void skill(StyleId style) {
        breathe(CombatHud.light(style), .55f);
    }

    static void hurt(float strength) {
        breathe(0xe0281c, .35f + .45f * strength);
    }

    private static void breathe(int color, float strength) {
        tint = color;
        force = strength;
        glow = time();
    }

    private static double time() {
        return MC.level == null ? 0 : MC.level.getGameTime() + (double) MC.getTimer().getGameTimeDeltaPartialTick(false);
    }

    private static boolean hidden() {
        return MC.level == null || MC.player == null || MC.options.hideGui || StyleClient.isCinematic() || SkillHud.sightActive()
                || MatterClient.domain() != null;
    }

    /** Any wound while a style is out tints the edges, not only the blow of another fighter. */
    private static void wounds() {
        var player = MC.player;
        if (player == null) return;
        float life = player.getHealth() + player.getAbsorptionAmount();
        var style = StyleClient.local();
        if (life < health - .01f && player.hurtTime > 0 && style != null && style.phase().equals("ACTIVE"))
            hurt(Math.min(1, (health - life) / 12));
        health = life;
    }

    static void behind(RenderGuiEvent.Pre event) {
        wounds();
        double age = time() - glow;
        // An impact frame shows two colours and nothing else.
        if (age < 0 || age >= 11 || hidden() || CombatFeedbackClient.isSceneFrozen() || !CombatPresentationConfig.POST_PROCESSING.get()
                || CombatPresentationConfig.PROFILE.get() == CombatPresentationConfig.Profile.OFF) return;
        float light = (float) (force * Math.min(1, age / 1.2) * Math.pow(1 - age / 11, 1.6));
        if (CombatPresentationConfig.PROFILE.get() == CombatPresentationConfig.Profile.REDUCED) light *= .4f;
        GuiGraphics g = event.getGuiGraphics();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        g.setColor((tint >> 16 & 255) / 255f * light, (tint >> 8 & 255) / 255f * light, (tint & 255) / 255f * light, 1);
        g.blit(EDGES, 0, 0, -90, 0, 0, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight());
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    static void render(RenderGuiEvent.Post event) {
        double age = time() - last;
        var style = StyleClient.local();
        if (blows < 2 || age < 0 || age >= WINDOW || style == null || hidden()) return;
        GuiGraphics g = event.getGuiGraphics();
        int x = g.guiWidth() / 2 + Math.clamp(g.guiWidth() / 6, 58, 110), y = g.guiHeight() / 2 - 26;
        double pop = Math.exp(-age * .55), out = AttackHotbar.ease((age - WINDOW + 8) / 8);
        int color = blows >= 10 ? CombatHud.accent(style.style()) : CombatHud.light(style.style());
        x += (int) Math.round(out * 14);
        if (out > .6) return;
        var pose = g.pose();
        pose.pushPose();
        int lean = blows % 2 == 0 ? 1 : -1;
        pose.translate(x + lean * pop * 1.5, y - pop * 2, 0);
        // It swings to the side of the blow, and a long row stands taller than a short one.
        double since = time() - mark, shine = since >= 0 && since < 12 && marked > 0 ? 1 - since / 12 : 0;
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) (lean * pop * 9)));
        float size = (float) (2 + Math.min(.9, blows * .018) + pop * .9 + shine * shine * .5);
        pose.scale(size, size, 1);
        if (shine > .55) color = 0xffffff;
        CombatHud.text(g, Integer.toString(blows), 0, -4, 0xff000000 | color, 0xff101018);
        pose.popPose();
        if (shine > 0) {
            RenderSystem.enableBlend();
            CombatHud.pulse(g, x, y, 1 - shine, CombatHud.accent(style.style()), 1.5f);
            if (shine < .85) CombatHud.pulse(g, x, y, (.85 - shine) / .85, CombatHud.light(style.style()), 1);
        }
        CombatHud.text(g, Component.translatable("fightingarts.combo.blows").getString(), x, y + 11, 0xffffffff, 0xff101018);
        int left = (int) Math.round(34 * (1 - age / WINDOW));
        for (int row = 0; row < 3; row++) {
            g.fill(x - 18 - row, y + 22 + row, x + 18 - row, y + 23 + row, 0xb0101018);
            if (left > 0) g.fill(x - 17 - row, y + 22 + row, x - 17 - row + left, y + 23 + row, 0xff000000 | (row == 0 ? 0xffffff : color));
        }
    }
}
