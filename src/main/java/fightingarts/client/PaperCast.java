package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import fightingarts.FightingArts;
import fightingarts.StyleCameo;
import fightingarts.StyleId;
import fightingarts.client.AnimationRenderer.Clip;
import fightingarts.client.AnimationRenderer.Pose;
import fightingarts.client.fx.Ramp;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Como cada estilo do mod aparece quando vira figura do Flowery. Nada e escrito a mao por estilo: a cor vem da HUD dele, o golpe vem
 * de animations/ID.json e o corpo de styles/ID_rig.json. Um estilo novo que siga os nomes do gerador entra sozinho, e um que fuja deles
 * usa o golpe do proprio Flowery.
 */
public final class PaperCast {
    /** Os golpes mais bonitos primeiro. O primeiro nome que existir no arquivo do estilo serve. */
    private static final List<String> BLOWS = List.of("hit3", "hit2", "hit1", "hit_combo2", "hit_combo1", "hit_combopunch2", "hit_combo1_final", "hit_final");
    /** Arquivos que nao tem o nome do estilo. */
    private static final Map<StyleId, String> FILES = Map.of(StyleId.HIGHWOOD, "arco", StyleId.MATERIA, "matter");

    /** @param hit instante do golpe dentro do clipe, em segundos */
    record Role(StyleId style, Clip clip, double hit, Map<String, JsonObject> rig, int color, Ramp ramp, ItemStack prop) {
        /** from = ticks antes (negativo) ou depois do golpe. */
        Pose pose(double from) { return clip.sampleOnce(Math.max(0, hit + from / 20)); }

        Component name() { return PaperCast.name(style); }
    }

    private static final Map<StyleId, Role> ROLES = new EnumMap<>(StyleId.class);

    private PaperCast() {}

    static Role role(StyleId style) { return ROLES.computeIfAbsent(style, PaperCast::read); }

    static List<Role> troupe(int seed) { return StyleCameo.pick(seed).stream().map(PaperCast::role).toList(); }

    private static Component name(StyleId style) {
        String id = style.id();
        for (String key : new String[]{"fightingarts." + id + ".name", "fightingarts.style." + id, "style.fightingarts." + id, id + ".name"})
            if (net.minecraft.client.resources.language.I18n.exists(key)) return Component.translatable(key);
        return Component.literal(Character.toUpperCase(id.charAt(0)) + id.substring(1));
    }

    private static JsonObject resource(String name) throws java.io.IOException {
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name + ".json");
        try (var reader = new InputStreamReader(Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static Role read(StyleId style) {
        Clip clip = null;
        Map<String, JsonObject> rig = new LinkedHashMap<>();
        try {
            String file = FILES.getOrDefault(style, style.id());
            var clips = resource("animations/" + file).getAsJsonObject("animations");
            for (String blow : BLOWS) if (clip == null && clips.has("fa_" + blow)) clip = Clip.read(clips.getAsJsonObject("fa_" + blow));
            for (var raw : resource("styles/" + file + "_rig").getAsJsonArray("groups")) rig.put(raw.getAsJsonObject().get("name").getAsString(), raw.getAsJsonObject());
            if (clip != null) AnimationRenderer.world("head", clip.sampleOnce(0), new HashMap<>(), rig);
        } catch (java.io.IOException | RuntimeException error) {
            LogUtils.getLogger().warn("Flowery: {} has no clip of its own, it borrows one", style.id(), error);
            clip = null;
        }
        if (clip == null || !rig.containsKey("right_arm")) {
            clip = FloweryAnimation.raw("hit3");
            rig = FloweryAnimation.RIG;
        }
        return new Role(style, clip, peak(clip), rig, vivid(CombatHud.light(style), CombatHud.accent(style)), CombatContactWorld.ramp(style), StyleCameo.prop(style));
    }

    /** O golpe e quando o braco direito gira mais depressa. */
    private static double peak(Clip clip) {
        double best = 0, at = clip.length() * .3;
        for (double t = .05; t < clip.length() * .8; t += .025) {
            float[] a = clip.sampleOnce(t - .025).transform("right_arm"), b = clip.sampleOnce(t).transform("right_arm");
            double speed = 0;
            for (int i = 3; i < 6; i++) speed += Math.abs(Mth.wrapDegrees(b[i] - a[i]));
            if (speed > best) { best = speed; at = t + .025; }
        }
        return at;
    }

    /** A cor da HUD, mais forte: papel pintado e chapado. */
    private static int vivid(int light, int accent) {
        float[] a = java.awt.Color.RGBtoHSB(light >> 16 & 255, light >> 8 & 255, light & 255, null), b = java.awt.Color.RGBtoHSB(accent >> 16 & 255, accent >> 8 & 255, accent & 255, null);
        float[] c = a[1] >= .2f || a[1] >= b[1] ? a : b;
        return 0xff000000 | java.awt.Color.HSBtoRGB(c[0], Math.max(.62f, c[1]), Math.max(.95f, c[2])) & 0xffffff;
    }

    /** Para os testes: todo estilo do mod precisa resolver, com corpo e cor. */
    public static String check() {
        for (StyleId style : StyleId.values()) {
            var role = role(style);
            if (role.clip.length() <= 0 || Objects.requireNonNull(role.rig).size() < 6 || role.pose(0).transform("right_arm").length < 6) return style.id();
            if (style != StyleId.FLOWERY && role.rig == FloweryAnimation.RIG) return style.id() + " borrowed";
        }
        return "";
    }
}
