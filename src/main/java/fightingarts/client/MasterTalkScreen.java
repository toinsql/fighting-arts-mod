package fightingarts.client;

import fightingarts.MasterNetwork;
import fightingarts.StyleId;
import fightingarts.StyleMaster;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** What the master says is written at the bottom, letter by letter, and the answers stand on the right. */
final class MasterTalkScreen extends Screen {
    private static final int CREAM = 0xefe9dc, MUTED = 0x9aa2b2;
    private MasterNetwork.Say say;
    private float shown, age, answers;
    private int length, chosen = -1, picked = -1, wait;
    private final float[] hover = new float[16];

    MasterTalkScreen(MasterNetwork.Say say) {
        super(say.name());
        say(say);
    }

    void say(MasterNetwork.Say s) {
        say = s;
        length = s.text().getString().length();
        shown = answers = 0;
        picked = -1;
        // A single way on needs no search.
        chosen = s.choices().size() == 1 ? 0 : -1;
        wait = 0;
    }

    float speaking() { return shown < length ? 1 : Math.max(0, 1 - answers / 8); }

    private static int light() { return MasterClient.npc() instanceof StyleMaster m ? CombatHud.light(m.style()) : CombatHud.light(StyleId.SANTORYU); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {}
    @Override public void onClose() { MasterClient.close(true); }

    private void sound(net.minecraft.sounds.SoundEvent event, float pitch, float volume) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }

    @Override public void tick() {
        age++;
        if (age < 7) return;
        if (shown < length) {
            char c = say.text().getString().charAt(Math.min((int) shown, length - 1));
            // Breathes at the stops, as people do.
            shown = Math.min(length, shown + (c == '.' || c == '?' || c == '!' ? .55f : c == ',' || c == ':' ? .85f : 2.2f));
            if (age % 2 == 0 && Character.isLetter(c))
                sound(SoundEvents.NOTE_BLOCK_BASS.value(), say.voice() * (1.1f + .3f * (Character.toLowerCase(c) * 7 % 5) / 4f), .16f);
        } else answers++;
        if (picked >= 0 && ++wait == 3) MasterNetwork.pick(say.choices().get(picked).id());
        if (wait == 60) { picked = -1; wait = 0; }
    }

    private int buttonWidth() {
        int need = 0;
        for (var c : say.choices()) need = Math.max(need, font.width(c.label()) + 46);
        return Math.min(Math.max(need, 150), width * 52 / 100);
    }
    private int column() { return width - buttonWidth() - 16; }
    private int rowY(int i) { return Math.round(height * .46f - say.choices().size() * 12f) + i * 24; }

    private int at(double mx, double my) {
        if (answers < 3) return -1;
        for (int i = 0; i < say.choices().size(); i++)
            if (mx >= column() && mx < column() + buttonWidth() && my >= rowY(i) && my < rowY(i) + 21) return i;
        return -1;
    }

    private void choose(int i) {
        if (i < 0 || i >= say.choices().size() || picked >= 0) return;
        picked = i;
        wait = 0;
        sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.1f, .3f);
    }

    private void focus(int i) {
        if (i != chosen) sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.5f, .12f);
        chosen = i;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (shown < length) { shown = length; return true; }
        int i = at(mx, my);
        choose(i < 0 && say.choices().size() == 1 ? 0 : i);
        return true;
    }

    @Override public void mouseMoved(double mx, double my) { int i = at(mx, my); if (i >= 0) focus(i); }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        int n = say.choices().size();
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_E;
        if (shown < length) { if (enter) shown = length; return true; }
        if (n == 0) return true;
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S) focus(Math.floorMod(chosen + 1, n));
        else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) focus(chosen < 0 ? n - 1 : Math.floorMod(chosen - 1, n));
        else if (enter) choose(chosen);
        else if (key >= GLFW.GLFW_KEY_1 && key < GLFW.GLFW_KEY_1 + n) choose(key - GLFW.GLFW_KEY_1);
        return true;
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        MasterHud.letterbox(g, partial);
        MasterClient.sway(Mth.clamp((mx - width / 2f) / (width / 2f), -1, 1), Mth.clamp((my - height / 2f) / (height / 2f), -1, 1));
        float in = MasterHud.out((age + partial - 4) / 11);
        if (in <= .02f) return;
        int light = light(), bar = Math.round(height * .085f), w = Math.clamp(width * 54 / 100, 200, 340);
        if (say.choices().size() > 3) w = Math.min(w, Math.max(160, column() - 24));
        List<FormattedText> rows = font.getSplitter().splitLines(say.text(), w - 32, Style.EMPTY);
        // A narrow box has no room for the name and the title side by side.
        int second = font.width(say.name()) + font.width(say.role()) + 42 > w ? 10 : 0;
        int h = Math.max(66, 34 + rows.size() * 10) + second, x = 14 - Math.round((1 - in) * 20), y = height - bar - h - 6;
        MasterHud.panel(g, x, y, w, h, light, in);
        g.drawString(font, say.name(), x + 16, y + 8, MasterHud.alpha(light, in), false);
        g.drawString(font, say.role(), second > 0 ? x + 16 : x + w - 16 - font.width(say.role()), y + 8 + second, MasterHud.alpha(MUTED, in), false);
        g.fill(x + 14, y + 19 + second, x + w - 14, y + 20 + second, MasterHud.alpha(light, in * .28f));
        int line = y + 25 + second, left = (int) (shown + (shown < length ? partial * 1.5f : 0));
        for (FormattedText row : rows) {
            if (left <= 0) break;
            int size = row.getString().length();
            var part = left >= size ? row : font.substrByWidth(row, font.width(row.getString().substring(0, left)) + 1);
            g.drawString(font, Language.getInstance().getVisualOrder(part), x + 16, line, MasterHud.alpha(CREAM, in), false);
            left -= size + 1;
            line += 10;
        }
        int bw = buttonWidth();
        for (int i = 0; i < say.choices().size(); i++) {
            float t = MasterHud.back((shown < length ? 0 : answers + partial - i * 1.5f) / 9);
            if (t <= .02f) continue;
            boolean on = i == chosen;
            hover[i] += ((on ? 1 : 0) - hover[i]) * .25f;
            float a = Math.min(1, t) * (picked >= 0 && picked != i ? .35f : 1);
            int bx = column() + Math.round((1 - t) * 36 - hover[i] * 6 + (picked == i ? 2 : 0)), by = rowY(i);
            MasterHud.button(g, bx, by, bw, 21, on || picked == i, light, a);
            g.setColor(1, 1, 1, a);
            g.pose().pushPose();
            g.pose().translate(bx + 14, by + 10.5, 0);
            float z = .82f + .18f * hover[i];
            g.pose().scale(z, z, 1);
            g.renderItem(say.choices().get(i).icon(), -8, -8);
            g.pose().popPose();
            g.setColor(1, 1, 1, 1);
            Component label = say.choices().get(i).label();
            // A long answer gets smaller before it loses a word.
            float fit = Math.min(1, (bw - 42f) / Math.max(1, font.width(label)));
            g.pose().pushPose();
            g.pose().translate(bx + 27, by + 7 + 4 * (1 - fit), 0);
            g.pose().scale(fit, fit, 1);
            g.drawString(font, label, 0, 0, MasterHud.alpha(on ? 0xffffff : CREAM, a), true);
            g.pose().popPose();
            g.drawString(font, String.valueOf(i + 1), bx + bw - 12, by + 7, MasterHud.alpha(light, a * .75f), true);
        }
    }
}
