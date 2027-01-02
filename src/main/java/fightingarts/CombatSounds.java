package fightingarts;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The own sounds of the styles. tools/art/sons.py builds the files and says where every recording comes from.
 * All of them already have the loudness they need, so 1 is the normal volume. More only carries a sound further.
 */
public final class CombatSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, FightingArts.MOD_ID);
    private static final Map<String, Supplier<SoundEvent>> FRAMES = new HashMap<>();

    /** The fights with the masters. tools/art/musica_mestre.py */
    public static final Supplier<SoundEvent> MUSIC_DUEL = sound("music_duel"), MUSIC_FULL = sound("music_full"), MUSIC_FINAL = sound("music_final");

    // <sons>
    /** Every style: what passes, what lands, the ground, the walls and the defence. */
    public static final Supplier<SoundEvent> SWING_BLADE = sound("swing_blade"), SWING_HEAVY = sound("swing_heavy"), SWING_KICK = sound("swing_kick"),
            SWING_LIGHT = sound("swing_light"), SWING_PAPER = sound("swing_paper"), HIT_BLADE = sound("hit_blade"), HIT_FIST = sound("hit_fist"),
            HIT_KICK = sound("hit_kick"), HIT_WOOD = sound("hit_wood"), HIT_CRYSTAL = sound("hit_crystal"), HIT_ARROW = sound("hit_arrow"),
            HIT_PAPER = sound("hit_paper"), HIT_BAMBOO = sound("hit_bamboo"), HIT_FIRE = sound("hit_fire"), HIT_HEAVY = sound("hit_heavy"),
            KNOCK = sound("knock"), SLAM = sound("slam"), BLAST = sound("blast"), WALL = sound("wall"), GUARD = sound("guard"), PARRY = sound("parry"),
            DASH = sound("dash"), LEAP = sound("leap"), DIVE = sound("dive"), LAND = sound("land"), FINAL = sound("final");
    /** Santoryu: three swords, a beast, a demon, a storm and the dragons. */
    public static final Supplier<SoundEvent> DRAGON_WAKE = sound("dragon_wake"), DRAGON_ROAR = sound("dragon_roar"), DRAGON_PASS = sound("dragon_pass"),
            DRAGON_BITE = sound("dragon_bite"), DRAGON_CRASH = sound("dragon_crash"), FANG = sound("fang"), FANG_GO = sound("fang_go"),
            BLADE_WAVE = sound("blade_wave"), MOON_CUT = sound("moon_cut"), MOON_ECHO = sound("moon_echo"), DEMON_WIND = sound("demon_wind"),
            DEMON_CUT = sound("demon_cut"), DEMON_THUNDER = sound("demon_thunder"), CRANE = sound("crane"), STORM_RUN = sound("storm_run"),
            STORM_STEP = sound("storm_step"), STORM_CUT = sound("storm_cut"), EYE_OPEN = sound("eye_open"), EYE_CLOSE = sound("eye_close"),
            THREE_SWORDS = sound("three_swords"), SANTORYU_AWAKEN = sound("santoryu_awaken"), SANTORYU_CHARGE = sound("santoryu_charge");
    /** Enxada: earth, roots, fog and straw. */
    public static final Supplier<SoundEvent> HOE_TAKE = sound("hoe_take"), HOE_CUT = sound("hoe_cut"), HARVEST_WAVE = sound("harvest_wave"),
            HOE_RUSH = sound("hoe_rush"), HOE_HOOK = sound("hoe_hook"), HOE_THROW = sound("hoe_throw"), HOE_CHOP = sound("hoe_chop"), THORNS = sound("thorns"),
            ROOTS = sound("roots"), ROOT_GRAB = sound("root_grab"), FURROW = sound("furrow"), BURY = sound("bury"), UNEARTH = sound("unearth"),
            FOG = sound("fog"), CROW_CALL = sound("crow_call"), CROW_FLUTTER = sound("crow_flutter"), FOG_END = sound("fog_end"), SCARECROW = sound("scarecrow"),
            SCARECROW_GUARD = sound("scarecrow_guard"), BLOOM = sound("bloom"), ENXADA_AWAKEN = sound("enxada_awaken"), ENXADA_CHARGE = sound("enxada_charge");
    /** Matter: chains, crystal and light. */
    public static final Supplier<SoundEvent> CHAIN_THROW = sound("chain_throw"), CHAIN_CATCH = sound("chain_catch"), CHAIN_PIN = sound("chain_pin"),
            CHAIN_REEL = sound("chain_reel"), CHAIN_WHIRL = sound("chain_whirl"), CRYSTAL_CUT = sound("crystal_cut"), BLADE_CLASH = sound("blade_clash"),
            MATTER_BOLT = sound("matter_bolt"), CROSS_CUT = sound("cross_cut"), DEEP_CUT = sound("deep_cut"), WHITE_FIRE = sound("white_fire"),
            WARP_OUT = sound("warp_out"), WARP_IN = sound("warp_in"), MARK = sound("mark"), REBUILD = sound("rebuild"), ANGEL_CHARGE = sound("angel_charge"),
            ANGEL_RISE = sound("angel_rise"), ANGEL_RAY = sound("angel_ray"), ANGEL_HUM = sound("angel_hum"), DOMAIN_OPEN = sound("domain_open"),
            DOMAIN_CLOSE = sound("domain_close"), IRON_ENTRY = sound("iron_entry"), DOMAIN_HUM = sound("domain_hum"), MATTER_RISE = sound("matter_rise"),
            MATTER_STORM = sound("matter_storm"), MATTER_FORM = sound("matter_form"), MATERIA_AWAKEN = sound("materia_awaken"),
            MATERIA_CHARGE = sound("materia_charge");
    /** Kung Fu: water and fists. */
    public static final Supplier<SoundEvent> WATER_BLOW = sound("water_blow"), IRON_PALM = sound("iron_palm"), PALM_DRAG = sound("palm_drag"),
            HEEL = sound("heel"), WATER_WAVE = sound("water_wave"), WATER_BURST = sound("water_burst"), WATER_BULLET = sound("water_bullet"),
            GRAB_THROW = sound("grab_throw"), HEAD_SLAM = sound("head_slam"), WATER_PIN = sound("water_pin"), DROWN = sound("drown"), POOL = sound("pool"),
            POOL_BITE = sound("pool_bite"), WATER_DRAGONS = sound("water_dragons"), DRAGON_LIFT = sound("dragon_lift"), WATER_LEAP = sound("water_leap"),
            KATA = sound("kata"), KUNGFU_AWAKEN = sound("kungfu_awaken"), KUNGFU_CHARGE = sound("kungfu_charge");
    /** Highwood: string, wood and the elements. */
    public static final Supplier<SoundEvent> ARROW_TAKE = sound("arrow_take"), BOW_DRAW = sound("bow_draw"), BOW_SHOT = sound("bow_shot"),
            BOW_FAN = sound("bow_fan"), ROPE_SHOT = sound("rope_shot"), ROPE_PIN = sound("rope_pin"), ROPE_RIDE = sound("rope_ride"),
            ARROW_FIRE = sound("arrow_fire"), ARROW_ICE = sound("arrow_ice"), ARROW_GUST = sound("arrow_gust"), ARROW_BOLT = sound("arrow_bolt"),
            ARROW_WEB = sound("arrow_web"), STEAM = sound("steam"), STORM_CALL = sound("storm_call"), ARROW_RAIN = sound("arrow_rain"),
            HAWK_MARK = sound("hawk_mark"), GALE_CHARGE = sound("gale_charge"), GALE_SHOT = sound("gale_shot"), AFTERSHOCK = sound("aftershock"),
            LEAVES = sound("leaves"), BIRD_HIT = sound("bird_hit"), HIGHWOOD_AWAKEN = sound("highwood_awaken"), HIGHWOOD_CHARGE = sound("highwood_charge");
    /** Esgrima: a thin blade, ice and a song. */
    public static final Supplier<SoundEvent> CANE_CLICK = sound("cane_click"), CANE_DRAW = sound("cane_draw"), CIRCLE = sound("circle"),
            PIERCE = sound("pierce"), GHOST_WAVE = sound("ghost_wave"), GHOST_DASH = sound("ghost_dash"), GHOST_LEAP = sound("ghost_leap"),
            SOUL_RISE = sound("soul_rise"), SOUL_SWING = sound("soul_swing"), SOUL_CUT = sound("soul_cut"), SOUL_SLAM = sound("soul_slam"),
            VIOLIN_NOTE = sound("violin_note"), VIOLIN_SONG = sound("violin_song"), SOUL_NOTE = sound("soul_note"), HUSH_READY = sound("hush_ready"),
            HUSH_OPEN = sound("hush_open"), HUSH_CUTS = sound("hush_cuts"), SHEATH_THROW = sound("sheath_throw"), SHEATH_STICK = sound("sheath_stick"),
            SHEATH_CATCH = sound("sheath_catch"), ESGRIMA_AWAKEN = sound("esgrima_awaken"), ESGRIMA_CHARGE = sound("esgrima_charge");
    /** Saque Rubro: nothing, a cut, and the click of the sheath. */
    public static final Supplier<SoundEvent> HEART = sound("heart"), BLINK_OUT = sound("blink_out"), BLINK_IN = sound("blink_in"),
            SHEATH_SNAP = sound("sheath_snap"), COIL = sound("coil"), RIFT = sound("rift"), LATE_BOOM = sound("late_boom"), RED_THUNDER = sound("red_thunder"),
            CRATER = sound("crater"), MAW_OPEN = sound("maw_open"), MAW_BITE = sound("maw_bite"), WORLD_OPEN = sound("world_open"),
            WORLD_CUT = sound("world_cut"), WORLD_FALL = sound("world_fall"), VOYAGE = sound("voyage"), GLINT = sound("glint"),
            SAQUE_AWAKEN = sound("saque_awaken"), SAQUE_CHARGE = sound("saque_charge");
    /** Teatro: cardboard, curtain and bell. */
    public static final Supplier<SoundEvent> PAGE_FLIP = sound("page_flip"), STAGE_BELL = sound("stage_bell"), PAPER_CLONE = sound("paper_clone"),
            POOF = sound("poof"), HIDDEN = sound("hidden"), PAPER_KICK = sound("paper_kick"), TRUE_KICK = sound("true_kick"), CAST_UP = sound("cast_up"),
            BOARD_BREAK = sound("board_break"), BOARD_RISE = sound("board_rise"), BOARD_FALL = sound("board_fall"), LIE_MARK = sound("lie_mark"),
            TRUTH = sound("truth"), SIGN_UP = sound("sign_up"), CURTAIN = sound("curtain"), SUN_CHAIN = sound("sun_chain"), SUN_FALL = sound("sun_fall"),
            STAGE_LAUNCH = sound("stage_launch"), APPLAUSE = sound("applause"), PAPER_BOUNCE = sound("paper_bounce"), TEATRO_AWAKEN = sound("teatro_awaken"),
            TEATRO_CHARGE = sound("teatro_charge");
    /** Flowery: bamboo, petals and seven colours. */
    public static final Supplier<SoundEvent> PETAL_BELL = sound("petal_bell"), WHITE_CUE = sound("white_cue"), JARONA = sound("jarona"),
            JARONA_HIT = sound("jarona_hit"), JARONA_FALL = sound("jarona_fall"), PETAL_SKIP = sound("petal_skip"), BAMBOO_GROW = sound("bamboo_grow"),
            BAMBOO_BREAK = sound("bamboo_break"), THORNS_BLOOM = sound("thorns_bloom"), THORN_SNAP = sound("thorn_snap"), VINE_GROW = sound("vine_grow"),
            LILY_BOING = sound("lily_boing"), FRIEND_WORD = sound("friend_word"), FRIEND_KNIFE = sound("friend_knife"), FRIEND_FIRE = sound("friend_fire"),
            FRIEND_SHOT = sound("friend_shot"), FRIEND_WINGS = sound("friend_wings"), COPIES = sound("copies"), COPY_GO = sound("copy_go"),
            PETAL_FAN = sound("petal_fan"), FOUNTAIN_OPEN = sound("fountain_open"), FOUNTAIN_CLOSE = sound("fountain_close"), TURN_BOX = sound("turn_box"),
            TURN_BOX_OPEN = sound("turn_box_open"), SEAL_CRACK = sound("seal_crack"), SEAL_END = sound("seal_end"), FRIEND_MADE = sound("friend_made"),
            ONCE_MORE = sound("once_more"), DARK_FULL = sound("dark_full"), PLUNGE = sound("plunge"), OMEGA = sound("omega"), LAST_CHARGE = sound("last_charge"),
            LAST_END = sound("last_end"), FLOWERY_AWAKEN = sound("flowery_awaken"), FLOWERY_CHARGE = sound("flowery_charge");
    /** Diable: legs, fire and a kitchen. */
    public static final Supplier<SoundEvent> FLAME_KICK = sound("flame_kick"), FLAME_SLASH = sound("flame_slash"), FOOT_SCRAPE = sound("foot_scrape"),
            SPIN_UP = sound("spin_up"), AIR_DIVE = sound("air_dive"), STOMP_FIRE = sound("stomp_fire"), WHIRL = sound("whirl"), PARTY_END = sound("party_end"),
            FIRE_WHEEL = sound("fire_wheel"), GRILL = sound("grill"), SIZZLE = sound("sizzle"), ORDER_UP = sound("order_up"),
            IFRIT_IGNITE = sound("ifrit_ignite"), IFRIT_GONE = sound("ifrit_gone"), IFRIT_PASS = sound("ifrit_pass"), IFRIT_BURST = sound("ifrit_burst"),
            HELL_ON = sound("hell_on"), HELL_OFF = sound("hell_off"), HELL_LOOP = sound("hell_loop"), EMBERS = sound("embers"), SKY_STEP = sound("sky_step"),
            SHOE_TAP = sound("shoe_tap"), DIABLE_AWAKEN = sound("diable_awaken"), DIABLE_CHARGE = sound("diable_charge");
    /** Nunchaku: wood and chain in the hand, and what answers from the other side. */
    public static final Supplier<SoundEvent> CHUCK_SWING = sound("chuck_swing"), CHUCK_HIT = sound("chuck_hit"),
            CHUCK_RATTLE = sound("chuck_rattle"), CHUCK_MILL = sound("chuck_mill"), CHUCK_DISC = sound("chuck_disc"),
            CHUCK_CYCLONE = sound("chuck_cyclone"), CHUCK_THROW = sound("chuck_throw"), CHUCK_SLAM = sound("chuck_slam"),
            CHUCK_STOMP = sound("chuck_stomp"), CHUCK_COPTER = sound("chuck_copter"), ECHO_STORE = sound("echo_store"),
            ECHO_STRIKE = sound("echo_strike"), GHOST_OUT = sound("ghost_out"), GHOST_POP = sound("ghost_pop"), PORTAL_OPEN = sound("portal_open"),
            WORM_ROAR = sound("worm_roar"), WORM_BITE = sound("worm_bite"), WORM_CRASH = sound("worm_crash"), GIANT_FALL = sound("giant_fall"),
            GIANT_STOMP = sound("giant_stomp"), LINK_JOIN = sound("link_join"), LINK_SWEEP = sound("link_sweep"), LINK_CRASH = sound("link_crash"),
            NUNCHAKU_CHARGE = sound("nunchaku_charge"), NUNCHAKU_AWAKEN = sound("nunchaku_awaken");
    /** Boxe: leather, bone and a bird of fire. */
    public static final Supplier<SoundEvent> GLOVE_SWING = sound("glove_swing"), GLOVE_HEAVY = sound("glove_heavy"), GLOVE_BOOM = sound("glove_boom"), GLOVE_TAP = sound("glove_tap"), HIT_GLOVE =
            sound("hit_glove"), RISE = sound("boxe_rise"), RISE_FIRE = sound("rise_fire"), FIRE_BOLT = sound("fire_bolt"), GRAB = sound("head_grab"), KNEE_CRACK =
            sound("knee_crack"), PALM_TOUCH = sound("palm_touch"), PALM_FIRE = sound("palm_fire"), DASH_LOW = sound("dash_low"), DASH_FIRE = sound("dash_fire"),
            HADOU_CHARGE = sound("hadou_charge"), HADOU = sound("hadou"), HADOU_BOOM = sound("hadou_boom"), HEAT_RISE = sound("heat_rise"), AIR_CRACK =
            sound("air_crack"), AIR_BREAK = sound("air_break"), CINDER_POP = sound("cinder_pop"), EMBER_FULL = sound("ember_full"), KINDLE =
            sound("glove_kindle"), PHOENIX_KINDLE = sound("phoenix_kindle"), PHOENIX_CRY = sound("phoenix_cry"), PHOENIX_FLY = sound("phoenix_fly"), PHOENIX_CRASH
            = sound("phoenix_crash"), REBIRTH = sound("phoenix_rebirth"), BOXE_AWAKEN = sound("boxe_awaken"), BOXE_CHARGE = sound("boxe_charge");
    /** Pistolas: powder, brass and snakes. */
    public static final Supplier<SoundEvent> GUN_SHOT = sound("gun_shot"), GUN_BOTH = sound("gun_both"), GUN_FANG = sound("gun_fang"),
            GUN_UZI = sound("gun_uzi"), GUN_HEAVY = sound("gun_heavy"), GUN_RECOIL = sound("gun_recoil"), GUN_CHARGE = sound("gun_charge"),
            GUN_BEAM = sound("gun_beam"), GUN_BURST = sound("gun_burst"), GUN_RICOCHET = sound("gun_ricochet"), GUN_EMPTY = sound("gun_empty"),
            GUN_SPIN = sound("gun_spin"), GUN_COOL = sound("gun_cool"), HOLSTER = sound("holster"), SLIDE_RACK = sound("slide_rack"),
            MAG_OUT = sound("mag_out"), MAG_IN = sound("mag_in"), RELOAD_CUE = sound("reload_cue"), RELOAD_PERFECT = sound("reload_perfect"),
            UZI_TURN = sound("uzi_turn"), COIN_TOSS = sound("coin_toss"), COIN_HIT = sound("coin_hit"), SNAKE_MARK = sound("snake_mark"),
            SNAKE_HISS = sound("snake_hiss"), SNAKE_RUSH = sound("snake_rush"), SNAKE_BITE = sound("snake_bite"), SNAKE_COIL = sound("snake_coil"),
            SNAKE_SQUEEZE = sound("snake_squeeze"), VIPER_SHOT = sound("viper_shot"), VIPER_STICK = sound("viper_stick"), BOIUNA_RISE = sound("boiuna_rise"),
            BOIUNA_CHARGE = sound("boiuna_charge"), BOIUNA_FIRE = sound("boiuna_fire"), BOIUNA_BITE = sound("boiuna_bite"), HIT_BULLET = sound("hit_bullet"),
            PISTOLAS_AWAKEN = sound("pistolas_awaken"), PISTOLAS_CHARGE = sound("pistolas_charge");
    /** Bastao: a hollow staff that grows, blocks that leave the ground and a mountain that wakes. */
    public static final Supplier<SoundEvent> STAFF_SWING = sound("staff_swing"), STAFF_SPIN = sound("staff_spin"), STAFF_OPEN = sound("staff_open"),
            STAFF_CLOSE = sound("staff_close"), STAFF_CLICK = sound("staff_click"), STAFF_TOSS = sound("staff_toss"), STAFF_TAP = sound("staff_tap"),
            STAFF_SLAM = sound("staff_slam"), STAFF_THROW = sound("staff_throw"), STAFF_BOUNCE = sound("staff_bounce"),
            STAFF_CATCH = sound("staff_catch"), HIT_STAFF = sound("hit_staff"), CRUST_TAKE = sound("crust_take"), CRUST_LOCK = sound("crust_lock"),
            CRUST_BREAK = sound("crust_break"), CRUST_HEAVY = sound("crust_heavy"), POLE_PLANT = sound("pole_plant"), POLE_KICK = sound("pole_kick"),
            STONE_RISE = sound("stone_rise"), STONE_SINK = sound("stone_sink"), EARTH_GRAB = sound("earth_grab"), EARTH_CRUSH = sound("earth_crush"),
            PILE_HIT = sound("pile_hit"), PILE_UNDER = sound("pile_under"), ERUPT = sound("erupt"), VAULT = sound("vault"), HELIX = sound("helix"),
            BLOCK_POP = sound("block_pop"), BOULDER_POP = sound("boulder_pop"), BLOCK_BAT = sound("block_bat"), BLOCK_BURST = sound("block_burst"),
            BOULDER_BURST = sound("boulder_burst"), WALL_RISE = sound("wall_rise"), TOWER_RISE = sound("tower_rise"), SHIELD_UP = sound("shield_up"),
            SHIELD_FIRE = sound("shield_fire"), COLUMN_GROW = sound("column_grow"), COLUMN_FALL = sound("column_fall"),
            COLUMN_HIT = sound("column_hit"), BASTAO_CHARGE = sound("bastao_charge"), BASTAO_AWAKEN = sound("bastao_awaken");
    /** Yo-yo: the disc hums, the string snaps, and the wind has wings. */
    public static final Supplier<SoundEvent> YO_THROW = sound("yo_throw"), YO_CATCH = sound("yo_catch"), YO_HUM = sound("yo_hum"), YO_GRIND = sound("yo_grind"), YO_WHIRL = sound("yo_whirl"),
            YO_DEFLECT = sound("yo_deflect"), YO_ROLL = sound("yo_roll"), YO_UP = sound("yo_up"), TORNADO = sound("tornado"), FUNNEL = sound("funnel"),
            LASSO_THROW = sound("lasso_throw"), LASSO_WRAP = sound("lasso_wrap"), LASSO_TUG = sound("lasso_tug"), LASSO_HURL = sound("lasso_hurl"), SWAP_STICK = sound("swap_stick"),
            BAR_THROW = sound("bar_throw"), BAR_STICK = sound("bar_stick"), BAR_DUD = sound("bar_dud"), HOOK_ON = sound("hook_on"), HOOK_OFF = sound("hook_off"),
            GALE_UP = sound("gale_up"), MOON_UP = sound("moon_up"), MOON_FALL = sound("moon_fall"), MOON_LAND = sound("moon_land"), MOON_GRIND = sound("moon_grind"),
            MOON_BURST = sound("moon_burst"), STORM_SPIN = sound("storm_spin"), STORM_END = sound("storm_end"), GRIFFIN_CALL = sound("griffin_call"), GRIFFIN_CRY = sound("griffin_cry"),
            CUB_CRY = sound("cub_cry"), WING_BEAT = sound("wing_beat"), FEATHER_SHOT = sound("feather_shot"), GRIFFIN_DIVE = sound("griffin_dive"), GRIFFIN_CRASH = sound("griffin_crash"),
            YOYO_CHARGE = sound("yoyo_charge"), YOYO_AWAKEN = sound("yoyo_awaken"), HIT_YOYO = sound("hit_yoyo");
    // </sons>

    /** One for every series of ImpactFrames, cut at the times of its drawings. */
    static {
        plates("light_a"); plates("light_b"); plates("medium_a"); plates("medium_b"); plates("medium_c"); plates("heavy_a"); plates("heavy_b"); plates("cut"); plates("silence");
    }

    private CombatSounds() {}

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name)));
    }

    private static void plates(String series) { FRAMES.put(series, sound("frame_" + series)); }

    /** What an impact frame sounds like, by the name of its series. */
    public static SoundEvent frame(String series) { return FRAMES.get(series).get(); }

    static void register(IEventBus bus) { SOUNDS.register(bus); }

    /** Everybody near hears it at that place. */
    public static void play(Entity actor, Vec3 at, Supplier<SoundEvent> sound, float volume, float pitch) {
        actor.level().playSound(null, at.x, at.y, at.z, sound.get(), actor instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE, volume, Math.clamp(pitch, .5f, 2));
    }

    /** A long sound that walks with whoever makes it, like a song. */
    public static void follow(Entity actor, Supplier<SoundEvent> sound, float volume) {
        actor.level().playSound(null, actor, sound.get(), actor instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE, volume, 1);
    }

    /** The song ends at once for everybody who was hearing it. */
    public static void hush(Entity actor, Supplier<SoundEvent> sound) {
        if (actor.level() instanceof net.minecraft.server.level.ServerLevel level) level.getChunkSource().broadcastAndSend(actor,
                new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(sound.get().getLocation(), actor instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE));
    }

    /** What the weapon of a style sounds like on its way. */
    public static SoundEvent swing(StyleId style) {
        return (switch (style) {
            case ENXADA -> SWING_HEAVY;
            case BASTAO -> STAFF_SWING;
            case KUNGFU, FLOWERY, DIABLE -> SWING_KICK;
            case TEATRO -> SWING_PAPER;
            case ESGRIMA, PISTOLAS, YOYO -> SWING_LIGHT;
            case BOXE -> GLOVE_SWING;
            default -> SWING_BLADE;
        }).get();
    }

    /** What the blows of a style sound like. */
    public static SoundEvent hit(StyleId style, boolean awakened) {
        return (switch (style) {
            case SANTORYU, ESGRIMA, SAQUE -> HIT_BLADE;
            case NUNCHAKU -> CHUCK_HIT;
            case BOXE -> awakened ? HIT_FIRE : HIT_GLOVE;
            case PISTOLAS -> HIT_BULLET;
            case BASTAO -> HIT_STAFF;
            case YOYO -> HIT_YOYO;
            case ENXADA -> HIT_WOOD;
            case MATERIA -> HIT_CRYSTAL;
            case KUNGFU -> HIT_FIST;
            case HIGHWOOD -> HIT_ARROW;
            case TEATRO -> HIT_PAPER;
            case FLOWERY -> HIT_BAMBOO;
            case DIABLE -> awakened ? HIT_FIRE : HIT_KICK;
        }).get();
    }
}
