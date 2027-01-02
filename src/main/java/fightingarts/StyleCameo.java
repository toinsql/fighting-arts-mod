package fightingarts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * As figuras do Teatro: outros estilos do mod recortados em papelao. A lista vem de StyleId, entao um estilo novo entra sozinho.
 * Sao sempre TROUPE figuras, sorteadas. A cor vem da HUD do estilo e o golpe vem dos clipes dele (client/PaperCast).
 */
public final class StyleCameo {
    /** Quantas figuras aparecem, no Elenco e no despertar, seja qual for o numero de estilos. */
    public static final int TROUPE = 7;

    private StyleCameo() {}

    /** O mesmo sorteio em todo lugar que souber o numero. Ninguem repete enquanto houver estilo que ainda nao saiu. */
    public static List<StyleId> pick(int seed) {
        var all = new ArrayList<StyleId>();
        for (StyleId style : StyleId.values()) if (style != StyleId.TEATRO) all.add(style);
        var random = new Random(seed * 0x9E3779B97F4A7C15L);
        var out = new ArrayList<StyleId>();
        while (out.size() < TROUPE) {
            Collections.shuffle(all, random);
            out.addAll(all.subList(0, Math.min(all.size(), TROUPE - out.size())));
        }
        return out;
    }

    /** O que a figura segura. Um estilo sem linha aqui luta de maos vazias. O gerador de estilos escreve a linha dele. */
    public static ItemStack prop(StyleId style) {
        return switch (style) {
            case SANTORYU -> new ItemStack(Items.DIAMOND_SWORD);
            case ENXADA -> new ItemStack(Items.IRON_HOE);
            case MATERIA -> new ItemStack(MatterItems.BLADE.get());
            case HIGHWOOD -> new ItemStack(Items.BOW);
            case ESGRIMA -> new ItemStack(Esgrima.CANE_SWORD.get());
            case SAQUE -> Saque.sample();
            case NUNCHAKU -> Nunchaku.sample();
            case BOXE -> Boxe.sample();
            case PISTOLAS -> Pistolas.sample();
            case BASTAO -> Bastao.sample();
            case YOYO -> Yoyo.sample();
            case DIABLE -> Diable.sample();
            default -> ItemStack.EMPTY;
        };
    }
}
