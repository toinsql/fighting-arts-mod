package fightingarts;

import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Who teaches each style and what they ask for. Everything here is data, so a pack or another mod may change it:
 * {@code data/<any>/fightingarts/master/<style>.json} is the person and
 * {@code data/<any>/fightingarts/mission/<style>/<id>.json} is one mission.
 * Of several files with the same mission id, the one with the highest priority whose "requires" are installed is used.
 */
public final class Masters {
    /** One thing to do. Unknown types are legal: another mod moves them with {@link Mastery#advance}. */
    public record Objective(String type, int count, String text, JsonObject data) {
        public Component label() { return Component.translatable(text); }
        boolean flag(String name) { return GsonHelper.getAsBoolean(data, name, false); }
        int number(String name, int or) { return GsonHelper.getAsInt(data, name, or); }
        /** Names are entity ids or tags that start with #. None means everybody. */
        boolean meets(Entity entity) { return !data.has("target") || named(data.get("target"), entity); }
    }

    public record Mission(StyleId style, String id, int order, int priority, String title, String theme, Item icon, List<String> unlock,
                          List<String> offer, String remind, List<String> complete, String demo,
                          List<Objective> objectives, JsonObject trial, int xp, List<ItemStack> items) {
        public Component name() { return Component.translatable(title); }
        boolean bossFight() { return trial != null && GsonHelper.getAsString(trial, "kind", "").equals("boss"); }
    }

    public record Story(String ask, List<String> lines) {}

    /** difficulty goes from 0 to 1 and follows the strength of the style. */
    public record Master(StyleId style, String name, String title, ResourceLocation skin, double difficulty, float voice,
                         List<String> greeting, List<String> between, List<String> mastered, List<String> defeat, List<Story> stories,
                         String beastName, String beastTitle, double duelLife, double fullLife) {
        /** Some are hard to hit, others stand in front of their prey: this evens out how long the fights last. */
        double life(int form) { return form == 0 ? duelLife : fullLife; }
    }

    private static final Map<StyleId, Master> MASTERS = new EnumMap<>(StyleId.class);
    private static final Map<StyleId, List<Mission>> MISSIONS = new EnumMap<>(StyleId.class);

    private Masters() {}

    public static Master of(StyleId style) { return MASTERS.get(style); }
    public static List<Mission> missions(StyleId style) { return MISSIONS.getOrDefault(style, List.of()); }
    public static boolean exists(StyleId style) { return MASTERS.containsKey(style) && !missions(style).isEmpty(); }

    public static Mission mission(StyleId style, String id) {
        for (Mission m : missions(style)) if (m.id.equals(id)) return m;
        return null;
    }

    static StyleId style(String id) {
        for (StyleId style : StyleId.values()) if (style.id().equals(id)) return style;
        return null;
    }

    static boolean named(JsonElement names, Entity entity) {
        if (names.isJsonArray()) {
            for (JsonElement one : names.getAsJsonArray()) if (named(one, entity)) return true;
            return false;
        }
        String name = names.getAsString();
        if (name.equals("@ranged")) return entity instanceof net.minecraft.world.entity.monster.RangedAttackMob;
        if (name.equals("@monster")) return entity instanceof net.minecraft.world.entity.monster.Enemy;
        if (name.startsWith("#")) return entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(name.substring(1))));
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(ResourceLocation.parse(name));
    }

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        event.addListener(new Loader("fightingarts/master", files -> {
            MASTERS.clear();
            files.forEach((id, json) -> master(id, json));
        }));
        event.addListener(new Loader("fightingarts/mission", Masters::missions));
    }

    private static void master(ResourceLocation id, JsonObject o) {
        StyleId style = style(GsonHelper.getAsString(o, "style", id.getPath()));
        if (style == null || !installed(o)) return;
        List<Story> stories = new ArrayList<>();
        for (JsonElement s : GsonHelper.getAsJsonArray(o, "stories", new JsonArray()))
            stories.add(new Story(GsonHelper.getAsString(s.getAsJsonObject(), "ask"), lines(s.getAsJsonObject(), "lines")));
        MASTERS.put(style, new Master(style, GsonHelper.getAsString(o, "name"), GsonHelper.getAsString(o, "title", ""),
                ResourceLocation.parse(GsonHelper.getAsString(o, "skin", "fightingarts:textures/entity/master/" + style.id() + ".png")),
                Math.clamp(GsonHelper.getAsDouble(o, "difficulty", .5), 0, 1), GsonHelper.getAsFloat(o, "voice", .7f),
                lines(o, "greeting"), lines(o, "between"), lines(o, "mastered"), lines(o, "defeat"), List.copyOf(stories),
                GsonHelper.getAsString(o, "beast_name", GsonHelper.getAsString(o, "name")), GsonHelper.getAsString(o, "beast_title", ""),
                GsonHelper.getAsDouble(o, "duel_life", 1), GsonHelper.getAsDouble(o, "full_life", 1)));
    }

    private static void missions(Map<ResourceLocation, JsonObject> files) {
        MISSIONS.clear();
        Map<String, Mission> best = new TreeMap<>();
        files.forEach((file, o) -> {
            if (!installed(o)) return;
            String[] path = file.getPath().split("/");
            StyleId style = style(GsonHelper.getAsString(o, "style", path[0]));
            if (style == null) return;
            String id = GsonHelper.getAsString(o, "id", path[path.length - 1]);
            String key = style.id() + "/" + id;
            int priority = GsonHelper.getAsInt(o, "priority", 0);
            Mission old = best.get(key);
            if (old != null && old.priority >= priority) return;
            if (GsonHelper.getAsBoolean(o, "remove", false)) {
                best.put(key, new Mission(style, id, 0, priority, "", "", Items.AIR, List.of(), List.of(), "", List.of(), "", List.of(), null, 0, List.of()));
                return;
            }
            List<Objective> goals = new ArrayList<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(o, "objectives")) {
                JsonObject g = e.getAsJsonObject();
                goals.add(new Objective(GsonHelper.getAsString(g, "type"), Math.max(1, GsonHelper.getAsInt(g, "count", 1)),
                        GsonHelper.getAsString(g, "text"), g));
            }
            JsonObject reward = GsonHelper.getAsJsonObject(o, "reward", new JsonObject());
            List<ItemStack> items = new ArrayList<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(reward, "items", new JsonArray())) {
                Item item = item(GsonHelper.getAsString(e.getAsJsonObject(), "id"));
                if (item != Items.AIR) items.add(new ItemStack(item, GsonHelper.getAsInt(e.getAsJsonObject(), "count", 1)));
            }
            best.put(key, new Mission(style, id, GsonHelper.getAsInt(o, "order"), priority, GsonHelper.getAsString(o, "title"),
                    GsonHelper.getAsString(o, "theme", ""), item(GsonHelper.getAsString(o, "icon", "minecraft:iron_sword")),
                    lines(o, "unlock"), lines(o, "offer"), GsonHelper.getAsString(o, "remind", ""), lines(o, "complete"),
                    GsonHelper.getAsString(o, "demo", ""), List.copyOf(goals),
                    o.has("trial") ? o.getAsJsonObject("trial") : null, GsonHelper.getAsInt(reward, "xp", 0), List.copyOf(items)));
        });
        for (Mission m : best.values()) if (!m.title.isEmpty()) MISSIONS.computeIfAbsent(m.style, s -> new ArrayList<>()).add(m);
        MISSIONS.values().forEach(list -> list.sort(Comparator.comparingInt(Mission::order)));
    }

    private static Item item(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)); }

    private static boolean installed(JsonObject o) {
        for (String mod : lines(o, "requires")) if (!ModList.get().isLoaded(mod)) return false;
        for (String mod : lines(o, "unless")) if (ModList.get().isLoaded(mod)) return false;
        return true;
    }

    static List<String> lines(JsonObject o, String name) {
        if (!o.has(name)) return List.of();
        if (o.get(name).isJsonPrimitive()) return List.of(o.get(name).getAsString());
        List<String> all = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray(name)) all.add(e.getAsString());
        return List.copyOf(all);
    }

    private static final class Loader extends SimpleJsonResourceReloadListener {
        private final java.util.function.Consumer<Map<ResourceLocation, JsonObject>> done;

        Loader(String folder, java.util.function.Consumer<Map<ResourceLocation, JsonObject>> done) {
            super(new Gson(), folder);
            this.done = done;
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
            Map<ResourceLocation, JsonObject> good = new TreeMap<>();
            files.forEach((id, json) -> { if (json.isJsonObject()) good.put(id, json.getAsJsonObject()); });
            try {
                done.accept(good);
            } catch (RuntimeException error) {
                // A broken file of a pack must not stop the world from loading.
                LogUtils.getLogger().error("Could not read the masters of the fighting arts", error);
            }
        }
    }
}
