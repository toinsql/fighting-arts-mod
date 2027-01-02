package fightingarts;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Runs in the disposable flat world created by Qa. The spectators never select attacks. */
final class MobDuelCheck {
    static Mob left, right;
    static final Minecraft MC = Minecraft.getInstance();
    static final Set<String> actions = new HashSet<>();
    static volatile int tick = -100;
    static int frame = -1;
    static final boolean film = System.getenv("FA_RECORD") != null && "MobDuelCheck".equals(System.getProperty("fa.qa.fixture"));
    static final int HP = 120;
    /** MobDuelCheck_saque puts that style against Kung Fu. */
    static final StyleId RIGHT = System.getenv("FA_STYLE") == null ? StyleId.SANTORYU : StyleId.valueOf(System.getenv("FA_STYLE").toUpperCase(java.util.Locale.ROOT));

    static void install() {
        FixtureCommands.prepareAfterClearingKit(MobDuelCheck::arena);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player) || left == null) return;
            if (++tick == 0) {
                left.setNoAi(false);
                right.setNoAi(false);
                left.setTarget(right);
                right.setTarget(left);
                System.out.println("FA-DUEL START");
            }
            if (tick < 0) return;
            if (film && left.isAlive() && right.isAlive()) {
                var midpoint = left.position().lerp(right.position(),.5);
                double range = Math.max(6, 3.8 + left.distanceTo(right)*.65);
                var goal = new net.minecraft.world.phys.Vec3(midpoint.x,82.25,midpoint.z-range);
                var camera = player.position().lerp(goal,.115);
                player.connection.teleport(camera.x,camera.y,camera.z,0,17);
            }
            if (left.isAlive() && right.isAlive()) {
                if (left.getTarget() == null) left.setTarget(right);
                if (right.getTarget() == null) right.setTarget(left);
                if (tick % 60 == 0) for (Mob m : List.of(left, right)) {
                    var g = MobStyles.opponent(m);
                    System.out.printf(java.util.Locale.ROOT, "FA-PACE %d %s %s HP %.1f energy %d charge %d at %.1f %.1f %.1f%n", tick, g.style, g.action, m.getHealth(), g.energy, g.charge, m.getX(), m.getY(), m.getZ());
                }
                for (Mob m : List.of(left, right)) {
                    var g = MobStyles.opponent(m);
                    if (g == null || g.energy < 0 || g.energy > 200) throw new AssertionError("FA-DUEL state");
                    if (film) System.out.println("FA-FRAME " + tick + " " + g.style + " " + g.action + " " + m.getHealth() + " " + (g.awakeUntil > m.level().getGameTime()) + " " + g.energy
                            + " " + g.fist + " " + (g.cast!=null && g.pulses==0 && g.hitAt>m.level().getGameTime())
                            + " " + (g.waking || g.cast!=null || g.recover>m.level().getGameTime()
                                || g.guardUntil>m.level().getGameTime() || g.dashUntil>m.level().getGameTime()
                                || StyleDefense.disarmed(m)));
                    if (actions.add(g.style + ":" + g.action)) System.out.println("FA-DUEL " + tick + " " + g.style
                            + " " + g.action + " " + g.energy + " HP " + left.getHealth() + " " + right.getHealth());
                }
                if (tick < 1800) return;
            }
            if (left.getHealth() >= HP || right.getHealth() >= HP || actions.size() < 8
                    || actions.stream().noneMatch(s -> s.endsWith(":awaken"))
                    || actions.stream().noneMatch(s -> s.endsWith(":dash") || s.endsWith(":block") || s.endsWith(":parry")))
                throw new AssertionError("FA-DUEL " + actions);
            System.out.println("FA-REVIEW PASS duel ticks=" + tick + " HP=" + left.getHealth() + "/" + right.getHealth());
            left = null;
            MC.execute(MC::stop);
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post event) -> {
            if (MC.player == null) return;
            MC.options.hideGui = true;
            int time = tick;
            if (time < -15 || time == frame || time < frame && frame >= 0) return;
            frame = time;
            if (film || time == 45 || time == 140 || time == 260)
                Screenshot.grab(MC.gameDirectory, "duel-" + (10000 + time) + ".png", MC.getMainRenderTarget(), msg -> {});
        });
    }

    static void arena(ServerPlayer player) {
        var level = player.serverLevel();
        player.setGameMode(GameType.SPECTATOR);
        player.teleportTo(level, .5, 81.8, -9, 0, 14);
        level.setDayTime(11500);
        for (int x=-11;x<=11;x++) for (int z=-7;z<=8;z++) {
            boolean edge = Math.abs(x)==11 || z==-7 || z==8;
            double r = Math.hypot(x,z);
            var floor = edge ? Blocks.POLISHED_BLACKSTONE_BRICKS :
                    Math.abs(r-5)<.48 || Math.abs(r-5.8)<.28 ? Blocks.OXIDIZED_CUT_COPPER :
                    r<1.5 ? Blocks.GILDED_BLACKSTONE : Blocks.SMOOTH_STONE;
            level.setBlockAndUpdate(new BlockPos(x,79,z),floor.defaultBlockState());
            if (edge) for (int y=80;y<=83;y++) {
                var wall = z < 0 ? Blocks.BARRIER : y == 80 ? Blocks.DEEPSLATE_BRICKS : Blocks.AIR;
                if (z >= 0 && x%5==0 && z==8) wall = y==83 ? Blocks.SOUL_LANTERN : Blocks.POLISHED_BASALT;
                if (wall == Blocks.AIR) wall = Blocks.BARRIER;
                level.setBlockAndUpdate(new BlockPos(x,y,z),wall.defaultBlockState());
            }
        }
        left = EntityType.HUSK.create(level);
        right = EntityType.VINDICATOR.create(level);
        right.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.DIAMOND_SWORD));
        for (Mob m : List.of(left,right)) {
            m.moveTo(m==left ? -3.5 : 4.5,80,.5,m==left ? -90 : 90,0);
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
            m.setHealth(HP);
            m.setPersistenceRequired();
            m.setNoAi(true);
            m.getRandom().setSeed(m==left ? 314 : 982);
            MobStyles.assign(m,m==left ? StyleId.KUNGFU : RIGHT);
            level.addFreshEntity(m);
        }
        if (film) level.getServer().tickRateManager().setTickRate(6);
    }
}
