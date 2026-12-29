package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.FightingArts;
import fightingarts.SantoryuSkills;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The combat HUD of every style: round skills where the hotbar was, and energy, awakening, sidestep and the tools of
 * the style in the lower right corner. A style only answers which skills and tools it has. tools/art/hud_art.py draws
 * the textures, one texel for each GUI pixel.
 */
final class CombatHud {
    /** Picture inside a disc. */
    interface Art {
        void draw(GuiGraphics g, int x, int y, int size);
    }

    /**
     * @param left   ticks until the skill is ready
     * @param total  ticks of the whole cooldown
     * @param cost   what stands under the disc
     * @param active held, toggled or running right now
     */
    record Skill(int key, Art art, double left, double total, String cost, boolean affordable, boolean active) {}

    /** Small disc of the corner. Fill goes from 0 to 1 and a negative count is hidden. */
    record Tool(Art art, String key, double fill, boolean bright, int count, int pips, int pipCount) {
        Tool(Art art, String key, double fill, boolean bright, int count) {
            this(art, key, fill, bright, count, 0, 0);
        }
    }

    private enum Skin {
        SANTORYU(0xffe4ffdc, 0xff6be59a, 0xffc79bf2, 0xff08130f),
        ENXADA(0xfff6d59a, 0xffe0a864, 0xffe0484a, 0xff140a08),
        MATERIA(0xffffffff, 0xffdfe5f2, 0xffbcd2ff, 0xff0d0d14),
        KUNGFU(0xffe6fffb, 0xff5fd4f0, 0xfff7cf62, 0xff06121f),
        HIGHWOOD(0xfff7e6ac, 0xffe0b160, 0xff9bd866, 0xff100b06),
        ESGRIMA(0xfff4eeff, 0xffb3a4e0, 0xff9be4ff, 0xff0d0a18),
        SONDA(0xffe6fff4, 0xff7beacc, 0xff68cbf6, 0xff06151c),
        QUILHA(0xffffe4ce, 0xffe48853, 0xfff9c857, 0xff170b0c),
        FAROL(0xfffff5d0, 0xfff9c857, 0xffefe6ee, 0xff21140b),
        SEDA(0xfff9c0c1, 0xffce333e, 0xffc9cff4, 0xff14060c),
        NEVE(0xfff5f7ff, 0xffc9cff4, 0xffaee5ff, 0xff141522),
        VIELA(0xfff4f8fc, 0xffc3d0e0, 0xfffab466, 0xff14161f);

        final int glare, light, accent, dark;
        final ResourceLocation sheet;

        Skin(int glare, int light, int accent, int dark) {
            this.glare = glare;
            this.light = light;
            this.accent = accent;
            this.dark = dark;
            sheet = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/hud/" + name().toLowerCase(java.util.Locale.ROOT) + ".png");
        }

        static Skin of(StyleId style) {
            return switch (style) {
                case SANTORYU -> SANTORYU;
                case ENXADA -> ENXADA;
                case MATERIA -> MATERIA;
                case KUNGFU -> KUNGFU;
                case HIGHWOOD -> HIGHWOOD;
                case ESGRIMA -> ESGRIMA;
                case VIELA, ATLAS -> VIELA;
                case NEVE -> NEVE;
                case SEDA -> SEDA;
                case FAROL -> FAROL;
                case QUILHA -> QUILHA;
                case SONDA -> SONDA;
            };
        }
    }

    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation COMMON = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/hud/common.png");
    private static final int FRAMES = 24, MARGIN = 5, SHORT = 0xffff7466;
    private static final int[] DISC_ROW = {0, 64, 128}, ARC_ROW = {192, 256, 320}, RING_COLUMN = {0, 44, 84};

    /** What a slot did lately, for the flash of the press and the pulse of the return. */
    private static final class Memory {
        boolean cooling;
        double used = -99, ready = -99, denied = -99;
    }

    private static final Memory[] MEMORY = new Memory[9];
    private static String layout = "";
    private static float ghost;
    private static double ghostTick, fullSince = -1;

    private CombatHud() {}

    static int light(StyleId style) {
        return Skin.of(style).light & 0xffffff;
    }

    static int accent(StyleId style) {
        return Skin.of(style).accent & 0xffffff;
    }

    // ---------------------------------------------------------------- what to show

    private static List<Skill> row(StyleState style, double now) {
        var shared = SkillHud.local();
        if (shared == null || style.mode() == StyleMode.NONE) return List.of();
        return switch (style.style()) {
            case SANTORYU -> SkillHud.row(style, shared, now);
            case ENXADA -> EnxadaClient.row(style, shared, now);
            case MATERIA -> MatterClient.row(style, shared, now);
            case KUNGFU -> KungFuClient.row(style, shared, now);
            case HIGHWOOD -> HighwoodClient.row(style, shared, now);
            case ESGRIMA -> EsgrimaClient.row(style, shared, now);
            case VIELA -> VielaClient.row(style, shared, now);
            case ATLAS -> AtlasClient.row(style, shared, now);
            case NEVE -> NeveClient.row(style, shared, now);
            case SEDA -> SedaClient.row(style, shared, now);
            case FAROL -> FarolClient.row(style, shared, now);
            case QUILHA -> QuilhaClient.row(style, shared, now);
            case SONDA -> SondaClient.row(style, shared, now);
        };
    }

    private static List<Tool> tools(StyleState style, double now) {
        var tools = new ArrayList<Tool>();
        boolean domain = MatterClient.domain() != null;
        if (!domain) tools.add(CombatDashClient.tool(now));
        var item = domain && MatterClient.domainLocked() || MatterClient.angel(style) ? null : ConsumableClient.tool(partial());
        if (item != null) tools.add(item);
        switch (style.style()) {
            case ENXADA -> EnxadaClient.tools(style, tools);
            case MATERIA -> MatterClient.tools(style, now, tools);
            case KUNGFU -> KungFuClient.tools(tools);
            case HIGHWOOD -> HighwoodClient.tools(tools);
            case ESGRIMA -> EsgrimaClient.tools(tools, now);
            case VIELA -> VielaClient.tools(tools, now);
            case ATLAS -> AtlasClient.tools(tools, now);
            case NEVE -> NeveClient.tools(tools, now);
            case SEDA -> SedaClient.tools(tools, now);
            case FAROL -> FarolClient.tools(tools, now);
            case QUILHA -> QuilhaClient.tools(tools, now);
            case SONDA -> SondaClient.tools(tools, now);
            default -> {}
        }
        return tools;
    }

    private static float partial() {
        return MC.getTimer().getGameTimeDeltaPartialTick(false);
    }

    private static int size(int skills) {
        return skills > 5 ? 26 : 30;
    }

    /** How far hearts, hunger and experience move up to make room for the discs. */
    static int lift(StyleState style, double now) {
        int skills = row(style, now).size();
        return skills == 0 ? 0 : size(skills) - 13;
    }

    // ---------------------------------------------------------------- the row

    static void skills(GuiGraphics g, StyleState style, double now) {
        var skin = Skin.of(style.style());
        var row = row(style, now);
        if (row.isEmpty()) return;
        boolean awakened = style.mode() == StyleMode.AWAKENED;
        remember(style.style() + ":" + style.mode() + ":" + row.size());
        int size = size(row.size()), gap = row.size() > 5 ? 4 : 6;
        int width = row.size() * size + (row.size() - 1) * gap;
        int left = (g.guiWidth() - width) / 2, top = g.guiHeight() - MARGIN - size;
        RenderSystem.enableBlend();
        if (left - 56 >= cornerWidth(g, width)) {
            int y = top + size / 2 - 9;
            g.blit(skin.sheet, left - 54, y, 0, 44, 48, 20, 128, 160);
            mirrored(g, skin.sheet, left + width + 6, y, 0, 44, 48, 20);
        }
        switch (style.style()) {
            case ATLAS -> {
                var book = fightingarts.Atlas.school(style);
                var k = AtlasClient.state(MC.player);
                if (k != null) {
                    String code = "fightingarts.atlas" + book.number();
                    String label = k.action()>=1 && k.action()<=7
                            ? Component.translatable(code+".skill."+k.action()).getString()
                            : book.name()+"  ·  "+Component.translatable(code+".meter").getString()+" "+k.ready()[0];
                    int baseline = top - 40;
                    int x = g.guiWidth()/2, half = MC.font.width(label)/2;
                    g.fill(x-half-5,baseline-2,x+half+6,baseline+10,0x99101319);
                    text(g,label,x,baseline,0xff000000 | AtlasVfx.tint(book.number()).light,skin.dark);
                }
            }
            case SONDA, QUILHA, FAROL, SEDA, NEVE, VIELA -> {
                for (var move : row) if (move.active()) {
                    var title = Component.translatable("fightingarts." + style.style().id() + ".skill." + move.key());
                    text(g, title.getString(), g.guiWidth() / 2f, top - 15, awakened ? skin.accent : skin.glare, skin.dark);
                    break;
                }
            }
            default -> {}
        }
        for (int i = 0; i < row.size(); i++) slot(g, skin, row.get(i), i, left + i * (size + gap), top, size, now, awakened);
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    private static void remember(String now) {
        if (now.equals(layout)) return;
        layout = now;
        for (int i = 0; i < MEMORY.length; i++) MEMORY[i] = null;
    }

    private static void slot(GuiGraphics g, Skin skin, Skill skill, int index, int x, int y, int size, double now, boolean awakened) {
        boolean cooling = skill.left > 0;
        var memory = MEMORY[index];
        if (memory == null) {
            memory = MEMORY[index] = new Memory();
            memory.cooling = cooling;
        }
        if (cooling && !memory.cooling) {
            memory.used = now;
            if (StyleClient.local() != null) ComboHud.skill(StyleClient.local().style());
        }
        if (!cooling && memory.cooling) memory.ready = now;
        memory.cooling = cooling;
        boolean pressed = MC.screen == null && MC.options.keyHotbarSlots[skill.key - 1].isDown();
        if (pressed && !skill.active && !skill.affordable && !cooling && now - memory.denied > 9) memory.denied = now;
        double denied = now - memory.denied, used = now - memory.used, ready = now - memory.ready;
        if (denied < 8) x += (int) Math.round(Math.sin(denied * 2.4) * 2 * (1 - denied / 8));
        else if (pressed || used < 2) y += 1;

        int k = size == 30 ? 0 : 1, icon = size - (size == 30 ? 10 : 8), inset = (size - icon) / 2;
        g.blit(COMMON, x, y, 0, DISC_ROW[k], size, size, 512, 512);
        float light = cooling && !skill.active ? .42f : skill.affordable || skill.active ? 1 : .62f;
        if (denied < 8) g.setColor(1, .45f, .42f, 1);
        else g.setColor(light, light, light, 1);
        skill.art.draw(g, x + inset, y + inset, icon);
        g.setColor(1, 1, 1, 1);
        if (used < 5) flash(g, x, y, size, k, 0xffffff, .55f * (float) (1 - used / 5));
        if (ready < 6 && ready >= 0) flash(g, x, y, size, k, skin.glare, .60f * (float) (1 - ready / 6));
        double left = skill.total <= 0 ? 0 : Math.clamp(skill.left / skill.total, 0, 1);
        if (cooling && !skill.active) sweep(g, x, y, size, k, left);

        float rim = cooling && !skill.active ? .55f : 1;
        g.setColor(rim, rim, rim, 1);
        int cell = size + 14;
        g.blit(skin.sheet, x - 7, y - 7, RING_COLUMN[k], awakened ? 104 : 0, cell, cell, 128, 160);
        g.setColor(1, 1, 1, 1);
        if (cooling && !skill.active) arc(g, x, y, size, k, 1 - left, skin.light, .95f);
        if (skill.active) arc(g, x, y, size, k, 1, skin.glare, (float) (.72 + .28 * Math.sin(now * .5)));
        else if (denied < 8) arc(g, x, y, size, k, 1, SHORT, 1);
        if (awakened && !cooling) glint(g, x, y, size, index, now, skin.glare);
        if (ready >= 0 && ready < 9) pulse(g, x + size / 2, y + size / 2, ready / 9, skin.glare, size / 30f);
        else if (used >= 0 && used < 7) pulse(g, x + size / 2, y + size / 2, used / 7, skin.accent, size / 30f);

        if (cooling && !skill.active) {
            String time = skill.left < 60 ? String.format(java.util.Locale.ROOT, "%.1f", Math.ceil(skill.left / 2) / 10) : Integer.toString(Mth.ceil(skill.left / 20));
            text(g, time, x + size / 2f, y + size / 2f - 4, 0xffffffff, skin.dark);
        }
        plate(g, label(MC.options.keyHotbarSlots[skill.key - 1].getTranslatedKeyMessage(), 16), x + size / 2f, y - 5, cooling ? 0xffa9a9b4 : skin.glare, skin.dark);
        if (!skill.cost.isEmpty())
            plate(g, skill.cost, x + size / 2f, y + size - 5, cooling ? 0xff9a9aa6 : skill.affordable ? skin.light : SHORT, skin.dark);
    }

    // ---------------------------------------------------------------- the corner

    private static int cornerWidth(GuiGraphics g, int row) {
        return 40 + barWidth(g, row);
    }

    private static int barWidth(GuiGraphics g, int row) {
        return Math.clamp((g.guiWidth() - row) / 2 - 56 - 40, 54, 80);
    }

    /** @param visibility 0 outside of the screen, 1 in place */
    static void corner(GuiGraphics g, StyleState style, SantoryuSkills.Status shared, double now, double visibility, float energy, float awakening) {
        if (visibility <= 0 || MC.player.isSpectator()) return;
        var skin = Skin.of(style.style());
        boolean awakened = style.mode() == StyleMode.AWAKENED, skills = style.mode().hasSkills();
        int slide = (int) Math.round((1 - visibility) * 130);
        var row = row(style, now);
        int size = size(row.size()), rowWidth = row.size() * size + (row.size() - 1) * (row.size() > 5 ? 4 : 6);
        int x = g.guiWidth() - MARGIN - 31 + slide, y = g.guiHeight() - MARGIN - 31;
        RenderSystem.enableBlend();

        int wide = barWidth(g, rowWidth), right = x + 4;
        if (skills) {
            energyBar(g, skin, shared, now, right - wide, y + 7, wide, energy);
            boolean full = !awakened && shared.awakening() >= 100;
            if (!full) fullSince = -1;
            else if (fullSince < 0) fullSince = now;
            int thin = wide - 9;
            bar(g, skin.sheet, right - thin, y + 18, thin, 70, 86, 6, awakening);
            if (full) {
                float glow = (float) (.35 + .30 * Math.sin((now - fullSince) * .28));
                g.setColor(1, 1, 1, glow);
                g.fill(right - thin + 4, y + 19, right, y + 23, 0xffffffff);
                g.setColor(1, 1, 1, 1);
            }
        } else {
            for (int i = 0; i < SantoryuSkills.SIMPLE_CHARGES; i++) {
                double wait = shared.guardReady(i) - now;
                pip(g, x - 8 - i * 8, y + 14, wait <= 0, wait <= 0 ? skin.light : 0xff6b6b78);
            }
        }
        boolean call = skills && !awakened && shared.awakening() >= 100;
        g.blit(COMMON, x, y, 0, 0, 30, 30, 512, 512);
        if (call) flash(g, x, y, 30, 0, skin.accent, (float) (.22 + .20 * Math.sin(now * .28)));
        if (MatterClient.hotbarEye(style)) MatterClient.eye(g, x + 15, y + 15, style, now);
        else if (style.style()==StyleId.ATLAS) AtlasClient.icon(g,7,x+4,y+4,22);
        else g.blit(skin.sheet, x + 5, y + 5, 50, 44, 20, 20, 128, 160);
        g.blit(skin.sheet, x - 7, y - 7, 0, awakened || call ? 104 : 0, 44, 44, 128, 160);
        if (awakened) {
            arc(g, x, y, 30, 0, awakening, skin.accent, 1);
            glint(g, x, y, 30, 5, now, skin.glare);
        }
        if (call) {
            if ((now - fullSince) % 26 < 9) pulse(g, x + 15, y + 15, (now - fullSince) % 26 / 9, skin.accent, 1);
            text(g, label(StyleClient.awakeningKey(), 24), x + 15, y + 25, skin.glare, skin.dark);
        }

        var tools = tools(style, now);
        for (int i = 0; i < tools.size(); i++) tool(g, skin, tools.get(i), x + 9 - i * 25, y - 30, now);
        g.setColor(1, 1, 1, 1);
        g.flush();
        RenderSystem.disableBlend();
    }

    private static void energyBar(GuiGraphics g, Skin skin, SantoryuSkills.Status shared, double now, int x, int y, int wide, float energy) {
        // What was just spent stays pale for a moment and then drains.
        double passed = Math.clamp(now - ghostTick, 0, 20);
        ghostTick = now;
        ghost = energy >= ghost ? energy : Math.max(energy, ghost - (float) (passed * .012));
        g.blit(skin.sheet, x, y, 0, 66, wide, 9, 128, 160);
        int filled = Math.round((wide - 1) * Math.clamp(energy, 0, 1)), pale = Math.round((wide - 1) * Math.clamp(ghost, 0, 1));
        if (pale > filled) g.fill(x + wide - pale, y + 1, x + wide - filled, y + 8, 0xc8ffffff);
        if (filled > 0) g.blit(skin.sheet, x + wide - filled, y, wide - filled, 76, filled, 9, 128, 160);
        String amount = Integer.toString(shared.energy());
        text(g, amount, x + wide - 9 - MC.font.width(amount) / 2f, y - 8, shared.energy() < 20 ? SHORT : skin.glare, skin.dark);
    }

    private static void bar(GuiGraphics g, ResourceLocation sheet, int x, int y, int wide, int full, int v, int high, float amount) {
        g.blit(sheet, x, y, 0, v, wide, high, 128, 160);
        int filled = Math.round((wide - 1) * Math.clamp(amount, 0, 1));
        if (filled > 0) g.blit(sheet, x + wide - filled, y, wide - filled, v + high + 1, filled, high, 128, 160);
    }

    private static void tool(GuiGraphics g, Skin skin, Tool tool, int x, int y, double now) {
        g.blit(COMMON, x, y, 0, DISC_ROW[2], 20, 20, 512, 512);
        float light = tool.bright ? 1 : .55f;
        g.setColor(light, light, light, 1);
        tool.art.draw(g, x + 3, y + 3, 14);
        g.setColor(1, 1, 1, 1);
        g.pose().pushPose();
        g.pose().translate(0, 0, 220); // in front of items, which have depth
        RenderSystem.enableBlend();
        boolean filling = tool.fill < 1;
        if (filling) sweep(g, x, y, 20, 2, 1 - tool.fill);
        float rim = tool.bright ? 1 : .62f;
        g.setColor(rim, rim, rim, 1);
        g.blit(skin.sheet, x - 2, y - 2, RING_COLUMN[2], 0, 24, 24, 128, 160);
        g.setColor(1, 1, 1, 1);
        if (filling) arc(g, x, y, 20, 2, tool.fill, skin.light, 1);
        for (int i = 0; i < tool.pipCount; i++) pip(g, x - 1 + i * 5, y - 7, (tool.pips >> i & 1) != 0, (tool.pips >> i & 1) != 0 ? skin.light : 0xff6b6b78);
        if (tool.count >= 0) {
            String count = Integer.toString(tool.count);
            text(g, count, x + 21 - MC.font.width(count) / 2f, y - 3, skin.glare, skin.dark);
        }
        if (!tool.key.isEmpty()) plate(g, tool.key, x + 10, y + 16, tool.bright ? skin.glare : 0xffa9a9b4, skin.dark);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- pieces

    private static void sweep(GuiGraphics g, int x, int y, int size, int k, double left) {
        int frame = Math.clamp(Mth.ceil(left * FRAMES) - 1, 0, FRAMES - 1);
        g.blit(COMMON, x, y, 32 + frame % 12 * 32, DISC_ROW[k] + frame / 12 * 32, size, size, 512, 512);
    }

    private static void arc(GuiGraphics g, int x, int y, int size, int k, double amount, int color, float alpha) {
        int frame = Math.clamp((int) Math.round(amount * FRAMES), 0, FRAMES);
        if (frame == 0) return;
        tint(g, color, alpha);
        g.blit(COMMON, x, y, frame % 16 * 32, ARC_ROW[k] + frame / 16 * 32, size, size, 512, 512);
        g.setColor(1, 1, 1, 1);
    }

    /** The disc of the last clock frame covers the whole face, so it also serves as a flash. */
    private static void flash(GuiGraphics g, int x, int y, int size, int k, int color, float alpha) {
        int half = size / 2 - 2;
        int argb = (int) (255 * Math.clamp(alpha, 0, 1)) << 24 | color & 0xffffff;
        for (int row = -half; row < half; row++) {
            int span = (int) Math.sqrt(half * half - (row + .5) * (row + .5));
            g.fill(x + size / 2 - span, y + size / 2 + row, x + size / 2 + span, y + size / 2 + row + 1, argb);
        }
        RenderSystem.enableBlend();
    }

    private static void pulse(GuiGraphics g, int cx, int cy, double t, int color, float scale) {
        int frame = Math.clamp((int) (t * 7), 0, 6);
        tint(g, color, (float) (1 - .5 * t));
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        if (scale != 1) g.pose().scale(scale, scale, 1);
        g.blit(COMMON, -28, -28, frame * 60, 384, 56, 56, 512, 512);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
    }

    /** Three pixels of light that run along the ring of an awakened skill. */
    private static void glint(GuiGraphics g, int x, int y, int size, int index, double now, int color) {
        for (int i = 0; i < 4; i++) {
            double a = now * .085 + index * 1.7 - i * .13;
            int px = (int) Math.round(x + size / 2.0 - .5 + Math.sin(a) * (size / 2.0 - 1.6)), py = (int) Math.round(y + size / 2.0 - .5 - Math.cos(a) * (size / 2.0 - 1.6));
            g.fill(px, py, px + 1, py + 1, (255 - i * 60) << 24 | color & 0xffffff);
        }
        RenderSystem.enableBlend();
    }

    private static void pip(GuiGraphics g, int x, int y, boolean on, int color) {
        g.fill(x - 1, y - 1, x + 5, y + 5, 0x90000000);
        RenderSystem.enableBlend();
        tint(g, color, 1);
        g.blit(COMMON, x, y, on ? 0 : 8, 448, 4, 4, 512, 512);
        g.setColor(1, 1, 1, 1);
    }

    static void arrows(GuiGraphics g, int x, int y, int size) {
        g.blit(COMMON, x + (size - 9) / 2, y + (size - 9) / 2, 16, 448, 9, 9, 512, 512);
    }

    private static void mirrored(GuiGraphics g, ResourceLocation sheet, int x, int y, int u, int v, int w, int h) {
        g.blit(sheet, x, y, w, h, u + w, v, -w, h, 128, 160);
    }

    private static void tint(GuiGraphics g, int color, float alpha) {
        g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha);
    }

    /** Numbers stay readable over any scenery because of their dark rim. */
    static void text(GuiGraphics g, String text, float centerX, float y, int color, int rim) {
        MC.font.drawInBatch8xOutline(Component.literal(text).getVisualOrderText(), Math.round(centerX - MC.font.width(text) / 2f), y,
                color, rim, g.pose().last().pose(), g.bufferSource(), 0xf000f0);
        g.flush();
        RenderSystem.enableBlend();
    }

    /** The same on a small dark plate, where the ring passes behind the number. */
    private static void plate(GuiGraphics g, String text, float centerX, float y, int color, int rim) {
        int wide = MC.font.width(text), left = Math.round(centerX - wide / 2f), top = Math.round(y);
        g.fill(left - 1, top, left + wide, top + 7, rim);
        g.fill(left - 2, top + 1, left + wide + 1, top + 6, rim);
        text(g, text, centerX, y, color, rim);
    }

    /** Key names such as "Left Alt" keep only their last word. */
    static String label(Component key, int width) {
        String name = key.getString();
        if (MC.font.width(name) > width && name.indexOf(' ') > 0) name = name.substring(name.lastIndexOf(' ') + 1);
        return MC.font.plainSubstrByWidth(name, Math.max(width, 18));
    }

    /** 1 where a floating picture of the domain stays clear of the corner, 0 under it. */
    static float clearance(int screenWidth, int screenHeight, double x, double y, double dx, double dy) {
        double horizontal = screenWidth - 130 - x - dx, vertical = screenHeight - 74 - y - dy;
        return (float) AttackHotbar.ease(Math.max(horizontal, vertical) / 9);
    }
}
