package fightingarts.client;

import fightingarts.MatterNetwork;
import fightingarts.MatterSkillSpec;
import fightingarts.SantoryuSkills;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** The shared combat panel layout adapted to the two Matter forms and their per-second costs. */
final class MatterHud {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int WIDTH = 78, AWAKENED_FOOTER = 38;
    private static final int INK = 0xff171922, SILVER = 0xfff0f2f8;
    private static final HudTile CROWN = tile("panel_crown", 160, 28);
    private static final HudTile BASE = tile("panel_base", 156, 18);
    private static final HudTile ENERGY = tile("panel_energy", 124, 18);
    private static final HudTile AWAKENING = tile("panel_awakening", 124, 18);
    private static final HudTile ENERGY_FILL = tile("panel_energy_fill", 112, 6);
    private static final HudTile AWAKENING_FILL = tile("panel_awakening_fill", 112, 6);
    private static final HudTile RAIL = tile("panel_rail", 10, 56);
    private static final HudTile GRAIN = tile("panel_grain", 32, 12);

    private MatterHud() {}

    private static HudTile tile(String name, int width, int height) {
        return new HudTile(MatterClient.texture(name), width, height, 0, 0, width, height, 2);
    }

    static void render(GuiGraphics g, StyleState style, SantoryuSkills.Status shared, MatterNetwork.Status status,
                       double now, double visibility, float energyFill, float awakeningFill, KeyMapping form, int aimingSkill) {
        if (status == null || MC.player.isSpectator()) return;
        boolean awakened = style.mode() == StyleMode.AWAKENED;
        boolean pearl = awakened && status.has(MatterNetwork.MATTER);
        int rows = awakened ? 7 : 4;
        int footer = awakened ? AWAKENED_FOOTER : 49;
        int rowHeight = rowHeight(g.guiHeight(), rows, footer);
        int height = rows * rowHeight + footer + 15;
        var layout = SkillHud.panelLayout(g, rows, rowHeight, visibility);
        int x = layout.x() - (WIDTH - 57) + (int)Math.round((1 - visibility) * (WIDTH - 63));
        int y = panelTop(g.guiHeight(), height);
        g.pose().pushPose();
        g.pose().setIdentity();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        int foot = y + height - 5;
        int railHeight = foot + 6 - (y + 13);
        g.fill(x + 2, y + 10, x + WIDTH - 2, foot + 5, INK);
        GRAIN.fill(g, x + 4, y + 11, WIDTH - 8, foot + 4 - (y + 11), false);
        RAIL.fill(g, x, y + 13, 5, railHeight, false);
        RAIL.fill(g, x + WIDTH - 5, y + 13, 5, railHeight, true);
        CROWN.draw(g, x - 1, y, false);
        BASE.draw(g, x, foot, false);
        if (pearl && status.flightEnd() > now && !status.has(MatterNetwork.ANGEL)) {
            String flight = Math.max(0, (int)Math.ceil((status.flightEnd() - now) / 20)) + "s";
            SkillHud.drawNumber(g, flight, x + 65, y + 8, status.has(MatterNetwork.FLYING) ? SILVER : 0xffa0a6b6);
        }
        for (int i = 0; i < rows; i++) {
            int skill = MatterSkillSpec.skillForSlot(i + 1, style.mode(), pearl);
            int row = y + 15 + i * rowHeight, middle = row + rowHeight / 2;
            var spec = MatterSkillSpec.get(skill, pearl);
            boolean active = aimingSkill == skill || status.action() == skill || skill == 6 && status.has(MatterNetwork.MARK)
                    || skill == 4 && status.has(MatterNetwork.ANGEL);
            float silver = active ? .98f : (i % 2 == 0 ? .78f : .72f);
            g.setColor(silver, silver, active ? 1 : silver + .05f, 1);
            g.blit(MatterClient.texture("panel_row"), x + 5, row, WIDTH - 10, rowHeight - 1,
                    0, 0, 144, 40, 144, 40);
            g.setColor(1, 1, 1, 1);
            if (active) {
                g.hLine(x + 10, x + WIDTH - 11, row + 1, 0xffaee5ff);
                g.fill(x + 8, row + 3, x + WIDTH - 8, row + rowHeight - 4, 0x2b8ebcd8);
            }
            int icon = Math.min(17, rowHeight - 2);
            double wait = Math.max(0, status.ready().get(skill - 1) - now);
            if (skill == 4 && status.has(MatterNetwork.ANGEL)) wait = 0;
            if (wait > 0 && !active) g.setColor(.65f, .70f, .79f, 1);
            MatterClient.sprite(g, spec.icon(), x + 26 - icon / 2, middle - icon / 2, icon, icon, false);
            g.setColor(1, 1, 1, 1);
            String key = MC.font.plainSubstrByWidth(MC.options.keyHotbarSlots[i].getTranslatedKeyMessage().getString(), 13);
            SkillHud.drawNumber(g, key, x + 11, middle, SILVER);
            if (wait > 0 && (!active || skill == 4 && !pearl))
                SkillHud.drawNumber(g, Long.toString((long)Math.ceil(wait / 20)), x + 43, middle, 0xffb6bfcb);
            SkillHud.drawNumber(g, spec.cost() + (spec.sustained() ? "/s" : ""), x + 63, middle,
                    shared.energy() >= (spec.sustained() ? 1 : spec.cost()) ? SILVER : 0xffefa9a9);
        }
        int meters = y + 19 + rows * rowHeight;
        bar(g, x + 8, meters, ENERGY, ENERGY_FILL, shared.energy() == 0 ? 0 : energyFill);
        g.drawCenteredString(MC.font, shared.energy() + "/" + SantoryuSkills.MAX_ENERGY, x + WIDTH / 2,
                meters + 10, SILVER);
        float charge = status.has(MatterNetwork.ANGEL) ? 0 : awakeningFill;
        bar(g, x + 8, meters + 20, AWAKENING, AWAKENING_FILL,
                !awakened && shared.awakening() == 0 ? 0 : charge);
        if (!awakened) {
            var key = StyleClient.awakeningKey();
            g.drawString(MC.font, key, x + WIDTH - 9 - MC.font.width(key), meters + 31,
                    shared.awakening() >= 100 ? SILVER : 0xff858b9c, false);
            int orb = status.has(MatterNetwork.SELECTED) ? 22 : 0;
            g.blit(MatterClient.texture("panel_orb"), x + 8, meters + 29, 11, 11, orb, 0, 22, 22, 44, 22);
            g.drawString(MC.font, form.getTranslatedKeyMessage(), x + 22, meters + 31, SILVER, false);
        } else if (status.has(MatterNetwork.ANGEL)) {
            int tint = status.has(MatterNetwork.ANGEL_SILENT) ? 0xff9297a5 : SILVER;
            SkillHud.drawNumber(g, form.getTranslatedKeyMessage().getString(), x + WIDTH - 11, meters + 11, tint);
        }
        if (!MatterClient.domainLocked() && !status.has(MatterNetwork.ANGEL))
            ConsumableClient.renderSlot(g, x - 20, y + 3, MC.getTimer().getGameTimeDeltaPartialTick(false));
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        g.pose().popPose();
    }

    private static int rowHeight(int screenHeight, int rows, int footer) {
        return Math.clamp((screenHeight - footer - 26) / rows, 12, 22);
    }

    private static int panelTop(int screenHeight, int height) {
        return Math.max(5, screenHeight - height - 8);
    }

    static float crownClearance(int screenWidth, int screenHeight, double x, double y, double dx, double dy) {
        int height = 7 * rowHeight(screenHeight, 7, AWAKENED_FOOTER) + AWAKENED_FOOTER + 15;
        int top = panelTop(screenHeight, height);
        double horizontal = screenWidth - WIDTH - 10 - x - dx;
        double vertical = Math.max(top - y - dy, y - dy - top - CROWN.height());
        return (float)AttackHotbar.ease(Math.max(horizontal, vertical) / 9);
    }

    private static void bar(GuiGraphics g, int x, int y, HudTile frame, HudTile fill, float progress) {
        int filled = Math.round(fill.width() * Math.clamp(progress, 0, 1));
        if (filled > 0) fill.fill(g, x + 3, y + 3, filled, fill.height(), false);
        frame.draw(g, x, y, false);
    }
}
