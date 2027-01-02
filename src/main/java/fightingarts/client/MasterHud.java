package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** The mission at the edge of the screen, the banners, the name of the master and the life of the one on the sand. */
final class MasterHud {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int CREAM = 0xefe9dc, MUTED = 0x9aa2b2, WON = 0xffdf7a, LOST = 0xe2504a;
    private static final Deque<MasterNetwork.Banner> WAITING = new ArrayDeque<>();
    private static MasterNetwork.Banner banner;
    private static int bannerAge, introAge = 999, introLife = 1;
    private static Component introName = Component.empty(), introTitle = Component.empty();
    private static int introColor = 0xffffff;
    private static StyleBoss boss;
    private static float life, ghost, stance, bossIn;
    private static int ghostWait;
    private static Music music;
    private static float tracker;
    private static boolean high;
    /** What each goal showed last, for the flash when it moves. */
    private static final Map<String, int[]> GOALS = new HashMap<>();

    private MasterHud() {}

    private static ResourceLocation art(String name) { return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/master/" + name + ".png"); }
    static int alpha(int color, float a) { return Math.max(5, Math.round(255 * Math.clamp(a, 0, 1))) << 24 | color & 0xffffff; }
    static float out(float t) { t = Math.clamp(t, 0, 1); return 1 - (1 - t) * (1 - t) * (1 - t); }
    static float back(float t) { t = Math.clamp(t, 0, 1) - 1; return 1 + 2.2f * t * t * t + 1.2f * t * t; }

    private static void tint(GuiGraphics g, int color, float a) { g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, a); }

    /** Keeps the corners and stretches the rest. */
    private static void nine(GuiGraphics g, String name, int x, int y, int w, int h, int tw, int th, int c) {
        var tex = art(name);
        int[] sx = {0, c, tw - c, tw}, sy = {0, c, th - c, th}, dx = {x, x + c, x + w - c, x + w}, dy = {y, y + c, y + h - c, y + h};
        for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++)
            if (dx[i + 1] > dx[i] && dy[j + 1] > dy[j])
                g.blit(tex, dx[i], dy[j], dx[i + 1] - dx[i], dy[j + 1] - dy[j], sx[i], sy[j], sx[i + 1] - sx[i], sy[j + 1] - sy[j], tw, th);
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h, int light, float a) {
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, a);
        nine(g, "panel", x, y, w, h, 64, 48, 14);
        tint(g, light, a);
        nine(g, "panel_rim", x, y, w, h, 64, 48, 14);
        g.setColor(1, 1, 1, 1);
    }

    static void button(GuiGraphics g, int x, int y, int w, int h, boolean on, int light, float a) {
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, a);
        nine(g, on ? "button_on" : "button", x, y, w, h, 48, 20, 6);
        tint(g, light, a * (on ? 1 : .45f));
        nine(g, "button_rim", x, y, w, h, 48, 20, 6);
        g.setColor(1, 1, 1, 1);
    }

    static void letterbox(GuiGraphics g, float partial) {
        int h = Math.round(g.guiHeight() * .085f * MasterClient.bars(partial));
        if (h <= 0) return;
        g.fill(0, 0, g.guiWidth(), h, 0xff000000);
        g.fill(0, g.guiHeight() - h, g.guiWidth(), g.guiHeight(), 0xff000000);
    }

    /** A small lock over a technique that was not learnt yet. */
    static void lock(GuiGraphics g, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x99000000);
        g.blit(art("marks"), x + (size - 12) / 2, y + (size - 12) / 2, 0, 0, 12, 12, 48, 12);
    }

    // ------------------------------------------------------------------ events

    static void clear() {
        WAITING.clear();
        banner = null;
        boss = null;
        bossIn = 0;
        introAge = 999;
        GOALS.clear();
    }

    static void banner(MasterNetwork.Banner b) {
        // News that came too late is no news.
        if (b.look() == 1 || b.look() == 2) WAITING.removeIf(old -> old.look() < 2);
        WAITING.add(b);
    }

    static void introduce(MasterNetwork.Scene s) {
        if (!(MC.level.getEntity(s.master()) instanceof StyleBoss who)) return;
        introName = who.getCustomName() == null ? who.getName() : who.getCustomName();
        introTitle = who.title();
        introColor = CombatHud.light(who.style());
        introAge = -s.ticks() * 36 / 100;
        introLife = s.ticks() * 60 / 100;
    }

    private static void sound(net.minecraft.sounds.SoundEvent e, float pitch, float volume) { MC.getSoundManager().play(SimpleSoundInstance.forUI(e, pitch, volume)); }

    static void tick() {
        introAge++;
        if (introAge == 0) sound(CombatSounds.THREE_SWORDS.get(), .7f, 1);
        if (banner != null && ++bannerAge > (WAITING.isEmpty() ? 78 : 50)) banner = null;
        if (banner == null && !WAITING.isEmpty() && !MasterClient.staged()) {
            banner = WAITING.poll();
            bannerAge = 0;
            high = active() != null && boss == null;
            switch (banner.look()) {
                case 2, 3 -> sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, .7f);
                case 5 -> sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .8f, .6f);
                case 6 -> sound(SoundEvents.BELL_RESONATE, .6f, 1);
                case 1 -> sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, .7f);
                default -> sound(SoundEvents.BOOK_PAGE_TURN, .9f, 1);
            }
        }
        StyleBoss now = null;
        if (MC.level != null && MC.player != null)
            for (StyleBoss b : MC.level.getEntitiesOfClass(StyleBoss.class, MC.player.getBoundingBox().inflate(44))) if (b.isAlive()) now = b;
        if (now != null && now != boss) { life = 0; ghost = 1; bossIn = 0; }
        if (now != null) boss = now;
        boolean show = now != null && now.state() != StyleBoss.WAITING;
        bossIn = Math.clamp(bossIn + (show ? .05f : -.06f), 0, 1);
        if (show) {
            float want = now.getHealth() <= 1.5f ? 0 : now.getHealth() / now.getMaxHealth();
            if (want < life - .001f) ghostWait = 14;
            life += (want - life) * (want < life ? .6f : .12f);
            if (ghostWait > 0) ghostWait--; else ghost += (life - ghost) * .14f;
            if (ghost < life) ghost = life;
            stance += (now.stance() - stance) * .4f;
        } else if (bossIn == 0) boss = null;
        if (show && now.state() != StyleBoss.YIELDED && (music == null || music.isStopped())) MC.getSoundManager().play(music = new Music(now));
        tracker = Math.clamp(tracker + (active() != null && boss == null && !MasterClient.staged() ? .08f : -.12f), 0, 1);
        GOALS.values().forEach(v -> v[1]++);
    }

    /** Goes on as long as the fight and louder with its phases. */
    private static final class Music extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        private final StyleBoss who;
        private final boolean second;
        /** The second life of the full strength has a music of its own. */
        private static boolean second(StyleBoss b) { return b.form() == 1 && b.phase() > 1; }
        Music(StyleBoss who) {
            super((who.form() == 0 ? CombatSounds.MUSIC_DUEL : second(who) ? CombatSounds.MUSIC_FINAL : CombatSounds.MUSIC_FULL).get(), net.minecraft.sounds.SoundSource.RECORDS, net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom());
            this.who = who;
            second = second(who);
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = .01f;
        }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            MC.getMusicManager().stopPlaying();
            boolean on = !who.isRemoved() && who.state() != StyleBoss.YIELDED && who.level() == MC.level && second == second(who);
            // The first life ends in silence.
            float want = on ? who.state() == StyleBoss.TURNING ? second ? .55f : .02f : who.state() == StyleBoss.BROKEN ? .28f : .42f + .08f * who.phase() : 0;
            volume += Math.clamp(want - volume, second == second(who) ? -.012f : -.06f, .03f);
            if (!on && volume <= .012f) stop();
        }
    }

    private static Map.Entry<StyleId, CompoundTag> active() {
        for (StyleId style : StyleId.values()) {
            CompoundTag page = Mastery.client.getCompound(style.id());
            if (page.contains("goals")) return Map.entry(style, page);
        }
        return null;
    }

    static void render(RenderGuiEvent.Post event) {
        if (MC.level == null || MC.player == null) return;
        GuiGraphics g = event.getGuiGraphics();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        if (!(MC.screen instanceof MasterTalkScreen)) letterbox(g, partial);
        if (MC.options.hideGui) return;
        introduction(g, partial);
        if (!MasterClient.staged()) {
            bossBar(g, partial);
            calls(g, partial);
            mission(g);
        }
        if (banner != null) banner(g, partial);
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    private static void introduction(GuiGraphics g, float partial) {
        float t = introAge + partial;
        if (t < 0 || t > introLife) return;
        Font font = MC.font;
        float in = out(t / 9), a = in * Math.clamp((introLife - t) / 8, 0, 1);
        int x = Math.round(g.guiWidth() * .08f), y = Math.round(g.guiHeight() * .62f);
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, a * .9f);
        int wide = Math.round((font.width(introName) * 3 + 70) * in);
        g.blit(art("brush"), x - 22, y - 9, wide, 44, 0, 0, Math.max(1, Math.round(256 * in)), 40, 256, 40);
        g.setColor(1, 1, 1, 1);
        g.pose().pushPose();
        g.pose().translate(x + (1 - in) * -14, y - 1, 0);
        g.pose().scale(3, 3, 1);
        g.drawString(font, introName, 0, 0, alpha(CREAM, a), false);
        g.pose().popPose();
        g.drawString(font, introTitle, x + 2, y + 39, alpha(introColor, a * Math.clamp((t - 6) / 8, 0, 1)), true);
    }

    /** The one on the sand, while the fight runs. */
    static StyleBoss boss() { return boss != null && boss.isAlive() && boss.state() != StyleBoss.WAITING && boss.state() != StyleBoss.YIELDED ? boss : null; }

    private static int callWhich = -1, callTicks;
    private static long callAt;
    /** What the prey has to do right now, in the middle of the screen. */
    static void call(int which, int ticks) { callWhich = which; callTicks = ticks; callAt = MC.level.getGameTime(); }

    private static void calls(GuiGraphics g, float partial) {
        if (callWhich < 0 || MC.level == null || boss() == null) return;
        float t = MC.level.getGameTime() - callAt + partial;
        if (t < 0 || t > callTicks + 6) { callWhich = -1; return; }
        Component text = Component.translatable("gui.fightingarts.master.call." + callWhich);
        float in = Math.clamp(t / 4, 0, 1), a = in * Math.clamp((callTicks + 6 - t) / 6, 0, 1), scale = 2 + 1.2f * (1 - in);
        int light = CombatHud.light(boss().style()), w = Math.round(MC.font.width(text) * 2), cx = g.guiWidth() / 2, y = g.guiHeight() / 4;
        g.pose().pushPose();
        g.pose().translate(cx - MC.font.width(text) * scale / 2, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(MC.font, text, 0, 0, alpha(CREAM, a), true);
        g.pose().popPose();
        int half = Math.round((w / 2f + 12) * Math.clamp(1 - t / callTicks, 0, 1));
        g.fill(cx - half, y + 21, cx + half, y + 23, alpha(light, a));
        RenderSystem.enableBlend();
    }

    private static void bossBar(GuiGraphics g, float partial) {
        if (boss == null || bossIn <= 0) return;
        float a = out(bossIn);
        int w = 260, x = (g.guiWidth() - w) / 2, y = 8 - Math.round((1 - a) * 14), light = CombatHud.light(boss.style());
        Font font = MC.font;
        Component name = boss.getCustomName() == null ? boss.getName() : boss.getCustomName();
        g.drawString(font, name, x + 8, y, alpha(CREAM, a), true);
        // A long name leaves less room for the title.
        float fit = Math.min(1, (w - 42f - font.width(name)) / Math.max(1, font.width(boss.title())));
        g.pose().pushPose();
        g.pose().translate(x + w - 8 - font.width(boss.title()) * fit, y + 4 * (1 - fit), 0);
        g.pose().scale(fit, fit, 1);
        g.drawString(font, boss.title(), 0, 0, alpha(light, a), true);
        g.pose().popPose();
        y += 11;
        RenderSystem.enableBlend();
        var tex = art("boss_bar");
        g.setColor(1, 1, 1, a);
        g.blit(tex, x, y, 0, 0, w, 12, 260, 48);
        int from = x + 7, room = w - 14;
        g.setColor(1, .93f, .8f, a * .8f);
        g.blit(tex, from, y + 3, 0, 24, Math.round(room * ghost), 6, 260, 48);
        tint(g, boss.phase() == 1 ? 0xc92f3a : boss.phase() == 2 ? 0xe0463a : 0xff7a3c, a);
        g.blit(tex, from, y + 3, 0, 24, Math.round(room * life), 6, 260, 48);
        // Two lives: the one that runs, and the one that waits.
        g.setColor(1, 1, 1, 1);
        if (boss.form() == 1) for (int i = 0; i < 2; i++) {
            boolean left = i == 0 || boss.phase() == 1;
            int px = x + 9 + font.width(name) + 6 + i * 8;
            g.fill(px, y - 9, px + 6, y - 3, alpha(0x0a0a0f, a));
            g.fill(px + 1, y - 8, px + 5, y - 4, alpha(left ? light : 0x3a3f4c, a));
        }
        RenderSystem.enableBlend();
        // How close the stance is to breaking grows from the middle.
        boolean broken = boss.state() == StyleBoss.BROKEN;
        float worn = broken ? 1 : stance;
        int half = Math.round(78 * worn), middle = g.guiWidth() / 2;
        g.setColor(1, 1, 1, 1);
        g.fill(middle - 80, y + 14, middle + 80, y + 19, alpha(0x0a0a0f, a * .8f));
        RenderSystem.enableBlend();
        float flash = broken ? .6f + .4f * Mth.sin((MC.level.getGameTime() + partial) * .5f) : 1;
        tint(g, broken ? 0xffe27a : worn > .75f ? 0xffb347 : 0xd9c39a, a * flash);
        g.blit(tex, middle - half, y + 15, 0, 32, half * 2, 3, 260, 48);
        g.setColor(1, 1, 1, 1);
    }

    private static void mission(GuiGraphics g) {
        var page = active();
        if (page == null || tracker <= 0) return;
        Font font = MC.font;
        CompoundTag p = page.getValue();
        int light = CombatHud.light(page.getKey());
        var goals = p.getList("goals", Tag.TAG_COMPOUND);
        boolean ready = p.getBoolean("ready");
        Component title = Component.translatable(p.getString("title"));
        float a = out(tracker);
        int w = 158;
        record Line(Component text, int have, int need, List<net.minecraft.util.FormattedCharSequence> rows) {}
        List<Line> lines = new ArrayList<>();
        int h = 26;
        if (ready) {
            var text = Component.translatable("gui.fightingarts.master.return", Component.translatable(p.getString("master")));
            lines.add(new Line(text, 1, 1, font.split(text, w - 34)));
        } else for (Tag t : goals) {
            CompoundTag goal = (CompoundTag) t;
            var text = Component.translatable(goal.getString("text"));
            lines.add(new Line(text, goal.getInt("have"), goal.getInt("need"), font.split(text, w - 34)));
        }
        for (Line l : lines) h += l.rows.size() * 9 + (ready || l.need == 1 ? 3 : 9);
        int x = 6 - Math.round((1 - a) * 60), y = Math.max(56, Math.round(g.guiHeight() * .3f) - h / 2);
        panel(g, x, y, w, h + 3, light, a * .92f);
        var icon = BuiltInRegistries.ITEM.get(ResourceLocation.parse(p.getString("icon")));
        g.pose().pushPose();
        g.pose().translate(x + 9, y + 6, 0);
        g.pose().scale(.75f, .75f, 1);
        g.renderItem(new ItemStack(icon), 0, 0);
        g.pose().popPose();
        g.drawString(font, font.plainSubstrByWidth(title.getString(), w - 36), x + 25, y + 8, alpha(light, a), false);
        int at = y + 23;
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            boolean done = l.have >= l.need;
            int[] seen = GOALS.computeIfAbsent(page.getKey() + p.getString("mission") + i + ready, k -> new int[]{l.have, 99});
            if (seen[0] != l.have) { seen[0] = l.have; seen[1] = 0; }
            float flash = Math.max(0, 1 - seen[1] / 12f);
            int color = ready ? WON : done ? MUTED : CREAM;
            RenderSystem.enableBlend();
            tint(g, done ? light : 0x70788a, a);
            g.blit(art("marks"), x + 8, at - 2, done ? 12 : 24, 0, 12, 12, 48, 12);
            g.setColor(1, 1, 1, 1);
            for (var row : l.rows) {
                g.drawString(font, row, x + 23, at, alpha(net.minecraft.util.FastColor.ARGB32.lerp(flash, color | 0xff000000, 0xffffffff), a), false);
                at += 9;
            }
            if (!ready && l.need > 1) {
                int room = w - 64;
                g.fill(x + 23, at + 2, x + 23 + room, at + 5, alpha(0x343847, a));
                g.fill(x + 23, at + 2, x + 23 + room * Math.min(l.have, l.need) / l.need, at + 5, alpha(flash > 0 ? 0xffffff : light, a));
                String count = l.have + "/" + l.need;
                g.drawString(font, count, x + w - 10 - font.width(count), at, alpha(done ? light : CREAM, a), false);
                at += 9;
            } else at += 3;
        }
    }

    private static void banner(GuiGraphics g, float partial) {
        float t = bannerAge + partial, in = out(t / 9), a = Math.min(in, Math.clamp(((WAITING.isEmpty() ? 78 : 50) - t) / 10, 0, 1));
        Font font = MC.font;
        int look = banner.look(), color = look == 6 ? LOST : look == 0 || look == 4 ? CREAM : WON;
        boolean big = look >= 2;
        float scale = big ? 2 : 1.5f;
        int tw = Math.round(font.width(banner.title()) * scale);
        if (tw > g.guiWidth() - 90) { scale *= (g.guiWidth() - 90f) / tw; tw = g.guiWidth() - 90; }
        int wide = Math.max(tw, font.width(banner.over())) + 110, cx = g.guiWidth() / 2;
        // The mission at the edge keeps its place, so the banner goes above it.
        int y = high ? 12 : Math.round(g.guiHeight() * .2f);
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, a * .94f);
        int show = Math.round(wide * in);
        g.blit(art("brush"), cx - wide / 2, y - 7, show, 48, 0, 0, Math.max(1, Math.round(256 * in)), 40, 256, 40);
        g.setColor(1, 1, 1, 1);
        int left = cx - tw / 2 - 2;
        g.pose().pushPose();
        g.pose().translate(left - 16, y + 17, 0);
        float pop = 1.25f * back(t / 10);
        g.pose().scale(pop, pop, 1);
        g.renderItem(banner.icon(), -8, -8);
        g.pose().popPose();
        g.drawString(font, banner.over(), left + 4, y + 3, alpha(color, a * .9f), false);
        g.pose().pushPose();
        g.pose().translate(left + 4, y + 14, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, banner.title(), 0, 0, alpha(CREAM, a), false);
        g.pose().popPose();
    }
}
