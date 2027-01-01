package fightingarts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * One fighter against every boss of the mod Zenith, when its jar lies in run/qa/mods. FA_STYLE picks the style and
 * FA_BOSSES the bosses. Counts what each side really did, so that no style ever switches a boss off again.
 */
final class BossCheck {
    private static final String STYLE = System.getenv().getOrDefault("FA_STYLE", "santoryu");
    private static final int LEN = 160;
    private static final double Y = -60;
    private static final List<String> BOSSES = new ArrayList<>(Arrays.asList(System.getenv().getOrDefault("FA_BOSSES",
            "vesper,heliarch,orogath,maravel,ignaroth,zephyra,sylvaris,noctavar,kronvael,mordrake,ismare,titan").split(",")));
    private static final String[] STAGES = STYLE.equals("flowery") ? new String[]{"still", "fight", "awake", "fountain", "alt", "parts"}
            : new String[]{"still", "fight", "awake", "alt", "parts"};
    private static final int[] TURN_HITS = new int[4], TURN_DENIED = new int[4], TURN_TICKS = new int[4];
    private static volatile String stage = "";
    private static volatile Vec3 aim;
    private static volatile String shot;
    private static int at = -1, step, t, beat, hits, denied, held, struck;
    private static Mob boss;
    private static float taken, given;
    private static final List<String> failures = new ArrayList<>();
    private static int bossHits, stylesHits, struckBefore;
    private static float before;

    private BossCheck() {}

    static void install() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(BossCheck::server);
        bus.addListener(BossCheck::client);
        bus.addListener(EventPriority.LOWEST, true, LivingIncomingDamageEvent.class, BossCheck::incoming);
        bus.addListener(BossCheck::landed);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> { if (!e.getLevel().isClientSide() && e.getEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow) arrows++; });
    }

    private static boolean ofFight(Entity e) {
        return e instanceof LivingEntity && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("zenith");
    }

    private static void command(ServerPlayer p, String c) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), c);
    }

    private static void kit(ServerPlayer p) {
        p.getInventory().clearContent();
        p.getInventory().selected = 8;
        var kit = StyleWeapons.of(p);
        kit.clearContent();
        switch (STYLE) {
            case "santoryu" -> { for (int i = 0; i < 3; i++) kit.setItem(i, new ItemStack(Items.IRON_SWORD)); }
            case "enxada" -> kit.setItem(0, new ItemStack(Items.IRON_HOE));
            case "materia" -> { for (int i = 0; i < 2; i++) kit.setItem(i, new ItemStack(MatterItems.BLADE.get())); }
            case "esgrima" -> kit.setItem(0, new ItemStack(Esgrima.CANE_SWORD.get()));
            case "kungfu" -> kit.setItem(0, new ItemStack(KungFu.SCROLL.get()));
            case "highwood" -> {
                kit.setItem(0, new ItemStack(Items.BOW));
                var bag = new ItemStack(Highwood.QUIVER.get());
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.ARROW, 64),
                        new ItemStack(Items.ARROW, 64), new ItemStack(Items.ARROW, 64))));
                kit.setItem(1, bag);
            }
            case "saque" -> kit.setItem(0, Saque.sample());
            case "teatro" -> kit.setItem(0, Teatro.sample());
            case "flowery" -> kit.setItem(0, Flowery.sample());
            case "diable" -> kit.setItem(0, Diable.sample());
            default -> throw new IllegalArgumentException(STYLE);
        }
    }

    private static void fresh(ServerPlayer p) {
        SantoryuSkills.debugReset(p);
        if (STYLE.equals("enxada")) EnxadaSkills.debugReset(p);
        if (STYLE.equals("materia")) MatterSkills.debugReset(p);
        if (STYLE.equals("saque")) SaqueSkills.reset(p);
        if (STYLE.equals("teatro")) TeatroSkills.reset(p);
        if (STYLE.equals("flowery")) FlowerySkills.reset(p);
        if (STYLE.equals("diable")) DiableSkills.reset(p);
    }

    private static void next(ServerPlayer p) {
        command(p, "zenith clear");
        for (var e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(150), e -> !(e instanceof ServerPlayer))) e.discard();
        boss = null;
        t = 0;
        step = -1;
        if (++at < BOSSES.size()) return;
        stage = "end";
        try {
            boolean dodge = (boolean) Class.forName("dev.toin.zenith.ZenithConfig").getMethod("dodge").invoke(null);
            boolean key = Arrays.stream(Minecraft.getInstance().options.keyMappings).anyMatch(k -> k.getName().equals("key.zenith.dodge"));
            System.out.println("FA-BOSS zenith " + net.neoforged.fml.ModList.get().getModContainerById("zenith").orElseThrow().getModInfo().getVersion()
                    + " dodge " + dodge + " key " + key);
            if (dodge || key) failures.add("the step of Zenith is still there");
        } catch (ReflectiveOperationException error) { failures.add(error.toString()); }
        if (bossHits == 0) failures.add("no boss ever hurt the fighter");
        if (stylesHits == 0) failures.add("the fighter never hurt a boss");
        System.out.println(failures.isEmpty() ? "FA-REVIEW PASS " + STYLE + " against " + BOSSES : "AssertionError: FA-BOSS " + failures);
    }

    private static void server(ServerTickEvent.Post e) {
        if (stage.equals("end") || e.getServer().getPlayerList().getPlayers().isEmpty()) return;
        ServerPlayer p = e.getServer().getPlayerList().getPlayers().getFirst();
        ServerLevel w = p.serverLevel();
        t++;
        if (at < 0) {
            if (t < 60) return;
            e.getServer().tickRateManager().setTickRate(80);
            w.setDayTime(18000);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
            kit(p);
            next(p);
            return;
        }
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        if (p.position().horizontalDistance() > 30 || p.getY() < Y - 1 || p.getY() > Y + 40 && !stage.equals("parts"))
            p.connection.teleport(0, Y, 0, p.getYRot(), 0);
        // Bosses made of parts are climbed in play: stand right in front of the box that can be struck.
        if (stage.equals("parts") && step >= 0 && boss != null && aim != null) {
            Vec3 out = new Vec3(aim.x - boss.getX(), 0, aim.z - boss.getZ());
            out = out.lengthSqr() < .01 ? new Vec3(0, 0, 1) : out.normalize();
            Vec3 at = aim.add(out.scale(2.2)).subtract(0, p.getEyeHeight(), 0);
            if (p.position().distanceTo(at) > 1) p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
        }
        if (step < 0) {
            if (t == 1) {
                stage = "rest";
                aim = null;
                p.connection.teleport(0, Y, 0, 0, 0);
                p.removeAllEffects();
            }
            if (t == 20) command(p, "zenith spawn " + BOSSES.get(at));
            if (t == 24) for (Entity x : w.getAllEntities()) if (boss == null && x instanceof Mob m
                    && BuiltInRegistries.ENTITY_TYPE.getKey(x.getType()).toString().equals("zenith:" + BOSSES.get(at))) boss = m;
            if (t == 25 && !StyleService.inAttackMode(p)) StyleService.toggle(p, StyleMode.COMMON);
            if (t >= 200) begin(p, 0);
            return;
        }
        if (boss == null || boss.isRemoved() || !boss.isAlive()) {
            System.out.println("FA-BOSS " + BOSSES.get(at) + " gone at " + stage);
            next(p);
            return;
        }
        // Orogath takes its damage seal by seal, without the damage event.
        if (boss.getHealth() < before && struck == struckBefore) {
            given += before - boss.getHealth();
            struck++;
        }
        if (boss.getHealth() < boss.getMaxHealth() * .6f) boss.setHealth(boss.getMaxHealth());
        before = boss.getHealth();
        struckBefore = struck;
        if (SantoryuSkills.stunned(boss) || CombatRestrictions.movementRestrained(boss) || StyleDefense.disarmed(boss)) held++;
        aim(p);
        if (stage.equals("fountain")) {
            if (t == 30) FloweryFountain.open(p, p.position().add(6, 0, 0));
            TURN_TICKS[FloweryFountain.turn(p)]++;
            if (t == 120) shot = "boss_" + STYLE + "_" + BOSSES.get(at) + "_fountain_his";
        } else if (t % 100 == 0) fresh(p);
        if (t == LEN / 2 && !stage.equals("still")) shot = "boss_" + STYLE + "_" + BOSSES.get(at) + "_" + stage;
        // A bow draws slowly: give it time for more than one arrow.
        if (t < LEN * (stage.equals("parts") ? 2 : stage.equals("fountain") ? 3 : 1)) return;
        if (stage.equals("fountain")) {
            System.out.printf(Locale.ROOT, "FA-BOSS fountain %s: his turn %d ticks, %d hits, %d denied; free turn %d ticks, %d hits, %d denied%n", BOSSES.get(at),
                    TURN_TICKS[1], TURN_HITS[1], TURN_DENIED[1], TURN_TICKS[2], TURN_HITS[2], TURN_DENIED[2]);
            FloweryFountain.close(p);
        }
        // A part that keeps moving breaks the draw: wait until enough arrows have left before judging them.
        if (STYLE.equals("highwood") && stage.equals("parts") && struck == 0 && arrows < 10 && t < LEN * 14) return;
        System.out.printf(Locale.ROOT, "FA-BOSS %s %s %s: fighter lost %.1f in %d hits, %d denied, boss held %d of %d ticks, boss took %.1f in %d hits%n",
                STYLE, BOSSES.get(at), stage, taken, hits, denied, held, LEN, given, struck);
        bossHits += hits;
        stylesHits += struck;
        if (held > 0) failures.add(BOSSES.get(at) + " held in " + stage);
        if (stage.equals("parts") && STYLE.equals("highwood")) System.out.println("FA-BOSS highwood arrows " + arrows + " aim " + aim + " eye " + p.getEyePosition() + " part " + parts());
        arrows = 0;
        if (stage.equals("parts") && struck == 0) failures.add(BOSSES.get(at) + " has no part that can be struck");
        if (step + 1 < (boss.isMultipartEntity() ? STAGES.length : STAGES.length - 1)) begin(p, step + 1);
        else next(p);
    }

    private static void begin(ServerPlayer p, int n) {
        step = n;
        t = hits = denied = held = struck = struckBefore = 0;
        taken = given = 0;
        Arrays.fill(TURN_HITS, 0);
        Arrays.fill(TURN_DENIED, 0);
        Arrays.fill(TURN_TICKS, 0);
        fresh(p);
        if (!StyleService.inAttackMode(p)) StyleService.toggle(p, StyleMode.COMMON);
        if (STAGES[n].equals("awake")) {
            SantoryuSkills.debugFillAwakening(p);
            StyleService.toggle(p, StyleMode.AWAKENED);
        }
        stage = STAGES[n];
    }

    /** At the nearest box that can be struck. */
    private static int arrows;
    private static String parts() {
        var out = new StringBuilder();
        if (boss.isMultipartEntity()) for (var part : boss.getParts()) if (part.isPickable() && part.getBoundingBox().distanceToSqr(aim) < 4) out.append(part.getBoundingBox()).append(' ');
        return out.toString();
    }

    private static void aim(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), best = boss.getBoundingBox().getCenter();
        double far = Double.MAX_VALUE;
        if (boss.isMultipartEntity()) for (var part : boss.getParts()) {
            double d = part.getBoundingBox().distanceToSqr(eye);
            // Maravel dives below the bottom of this flat world, where no arrow flies.
            if (!part.isPickable() || part.getBoundingBox().getCenter().y < boss.level().getMinBuildHeight() + 1 || d >= far && !(stage.equals("parts") && part.getBoundingBox().getCenter().distanceToSqr(aim == null ? eye : aim) < 9)) continue;
            far = d;
            best = part.getBoundingBox().getCenter();
        }
        aim = best;
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        if (e.isCanceled() && e.getEntity() instanceof ServerPlayer && ofFight(e.getSource().getEntity())) { denied++; if (STYLE.equals("flowery")) TURN_DENIED[FloweryFountain.turn((ServerPlayer) e.getEntity())]++; }
    }

    private static void landed(LivingDamageEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer && ofFight(e.getSource().getEntity())) {
            taken += e.getNewDamage();
            hits++;
            if (STYLE.equals("flowery")) TURN_HITS[FloweryFountain.turn((ServerPlayer) e.getEntity())]++;
        } else if (e.getSource().getEntity() instanceof ServerPlayer && ofFight(e.getEntity())) {
            given += e.getNewDamage();
            struck++;
        }
    }

    private static void tap(KeyMapping k) {
        k.setDown(true);
        KeyMapping.click(k.getKey());
    }

    private static void client(ClientTickEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || stage.isEmpty()) return;
        if (stage.equals("end")) {
            mc.stop();
            return;
        }
        if (mc.screen != null) mc.setScreen(null);
        beat++;
        for (KeyMapping k : mc.options.keyMappings) if (k.isDown()) k.setDown(false);
        if (shot != null) {
            Screenshot.grab(mc.gameDirectory, shot + ".png", mc.getMainRenderTarget(), c -> {});
            shot = null;
        }
        Vec3 to = aim;
        if (to == null || stage.equals("rest")) return;
        Vec3 d = to.subtract(mc.player.getEyePosition());
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        if (stage.equals("still")) return;
        if (d.horizontalDistance() > 2.5 && !stage.equals("parts")) mc.options.keyUp.setDown(true);
        if (stage.equals("alt")) {
            if (beat % 5 == 0) for (KeyMapping k : mc.options.keyMappings) if (k.getName().equals("key.fightingarts.dash")) tap(k);
            return;
        }
        if (STYLE.equals("highwood")) mc.options.keyAttack.setDown(beat % 26 < 22);
        else if (beat % 4 == 0) tap(mc.options.keyAttack);
        if (beat % 24 == 0) tap(mc.options.keyHotbarSlots[beat / 24 % 7]);
    }
}
