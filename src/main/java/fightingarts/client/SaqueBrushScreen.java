package fightingarts.client;

import com.mojang.blaze3d.platform.InputConstants;
import fightingarts.Saque;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** A folha invisivel da skill 7: solta o cursor do mouse para riscar o corte dentro do circulo. O jogo nao para. */
final class SaqueBrushScreen extends Screen {
    private long last = Util.getMillis();
    /** A tecla que abriu o circulo ainda pode estar apertada, e o teclado repete ela. So um novo toque desiste. */
    private boolean fresh;

    SaqueBrushScreen() {
        super(Component.translatable("fightingarts.saque.name"));
        var key = net.minecraft.client.Minecraft.getInstance().options.keyHotbarSlots[Saque.CUT - 1].getKey();
        fresh = key.getType() != InputConstants.Type.KEYSYM || !InputConstants.isKeyDown(net.minecraft.client.Minecraft.getInstance().getWindow().getWindow(), key.getValue());
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float partial) {}

    /** Onde o cursor esta no circulo, de -1 a 1 para a direita e para cima. */
    private double[] place(double x, double y) {
        double tall = Math.tan(Math.toRadians(SaqueClient.fov) / 2) / Math.tan(Saque.CIRCLE);
        return new double[]{(x / width * 2 - 1) * tall * width / height, (1 - y / height * 2) * tall};
    }

    @Override
    public void render(GuiGraphics g, int x, int y, float partial) {
        long now = Util.getMillis();
        double seconds = Math.min(.1, (now - last) / 1000.0);
        last = now;
        // Fora do circulo, sem riscar, o cursor empurra a mira devagar para aquele lado.
        double[] at = place(x, y);
        double far = Math.hypot(at[0], at[1]);
        if (SaqueClient.line() != null || far < 1.12 || minecraft.player == null) return;
        double push = Math.min(1, (far - 1.12) / .8) * 46 * seconds / .15;
        minecraft.player.turn(at[0] / far * push, -at[1] / far * push);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return true;
        double[] at = place(x, y);
        SaqueClient.start(at[0], at[1]);
        return true;
    }

    @Override
    public void mouseMoved(double x, double y) {
        double[] at = place(x, y);
        SaqueClient.brush(at[0], at[1]);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button != 0) return true;
        double[] at = place(x, y);
        SaqueClient.brush(at[0], at[1]);
        SaqueClient.drop();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean again = minecraft.options.keyHotbarSlots[Saque.CUT - 1].matches(key, scan);
        if (key == GLFW.GLFW_KEY_ESCAPE || again && fresh) Saque.input(Saque.GIVE_UP);
        if (key == GLFW.GLFW_KEY_ESCAPE || again) return true;
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (minecraft.options.keyHotbarSlots[Saque.CUT - 1].matches(key, scan)) fresh = true;
        return super.keyReleased(key, scan, mods);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
}
