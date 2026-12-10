package fightingarts;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import fightingarts.client.StyleClient;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** A fixture-only technique running on an existing kit. The action has no registry ID or assets. */
final class NextStyleCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final StyleId KIT = StyleId.ENXADA;
    private static final int PREPARATION = 6;
    private static final int COST = 7;
    private static final int RECOVERY = 14;
    private static final String MUTATION = System.getProperty("fa.fixture.mutation", "");
    private static final AtomicInteger DISPLAYED_HITS = new AtomicInteger();
    private static volatile int stage;
    private static long start;
    private static long readyAt;
    private static long deadImpactAt;
    private static ServerPlayer deadPlayer;
    private static int ticks;
    private static int impacts;
    private static int damageEvents;
    private static List<Zombie> targets;

    private NextStyleCheck() {}

    static void install() {
        var original = StyleNetwork.clientDamageReceiver;
        StyleNetwork.clientDamageReceiver = damage -> {
            original.accept(damage);
            DISPLAYED_HITS.incrementAndGet();
        };
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (targets != null && targets.contains(event.getEntity()) && event.getSource().getEntity() instanceof ServerPlayer) {
                damageEvents++;
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player && stage < 9) serverTick(player);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (stage == 9 && deadPlayer.level().getGameTime() >= deadImpactAt + 2) {
                require(impacts == 1 && damageEvents == 1 && !StyleService.inAttackMode(deadPlayer),
                        "death leaves no impact or active style past the windup");
                stage = 10;
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (MC.player == null) return;
            MC.options.pauseOnLostFocus = false;
            if (stage == 0) MC.options.setCameraType(CameraType.FIRST_PERSON);
            var state = StyleClient.local();
            if (stage == 1 && state != null && state.style() == KIT && state.phase().equals("OFF")) {
                stage = 2;
                StyleNetwork.requestToggle(StyleMode.COMMON);
            }
            if (stage == 6 && (state == null || state.phase().equals("OFF"))) {
                require(MC.options.getCameraType() == CameraType.FIRST_PERSON, "camera restored after leaving combat");
                stage = 7;
            }
            if (stage == 10 && (state == null || state.phase().equals("OFF"))) {
                require(DISPLAYED_HITS.get() == 1, "one actual damage display packet");
                System.out.println("FA-REVIEW PASS fixture-only technique, one impact, target gates, cancellation and death");
                stage = 11;
                MC.stop();
            }
        });
    }

    private static void serverTick(ServerPlayer player) {
        require(++ticks < 420, "timeout at stage " + stage);
        long now = player.level().getGameTime();
        switch (stage) {
            case 0 -> {
                if (ticks == 1) StyleWeapons.of(player).clearContent();
                if (ticks < 15 || StyleService.current(player) != null) return;
                setup(player);
                stage = 1;
            }
            case 2 -> {
                if (!StyleService.canAct(player, KIT)) return;
                require(StyleService.current(player).mode() == StyleMode.COMMON, "toggle packet enters Common");
                require(StyleId.saved(KIT.id()) == KIT, "existing style resolves from saved ID");
                FixtureCommands.reset(player);
                int energy = SantoryuSkills.energy(player);
                require(open(player, now) && !open(player, now), "accept once and reject duplicate");
                require(SantoryuSkills.energy(player) == energy - COST, "one debit before impact");
                stage = 3;
            }
            case 3 -> {
                if (now < start + PREPARATION) {
                    require(damageEvents == 0, "damage before the impact tick");
                    return;
                }
                require(now == start + PREPARATION, "server impact tick");
                impact(player);
                require(targets.get(1).getHealth() == 20, "ignore-wall");
                require(damageEvents == 1 && targets.getFirst().getHealth() < 20, "double-hit");
                require(targets.get(2).getHealth() == 20 && targets.get(3).getHealth() == 20, "range and rear targets");
                require(!open(player, now), "recall during recovery");
                stage = 4;
            }
            case 4 -> {
                if (now < readyAt) return;
                require(open(player, now), "first tick after cooldown");
                stage = 5;
            }
            case 5 -> {
                if (now == start + 2) StyleWeapons.of(player).clearContent();
                if (now < start + PREPARATION + 2) return;
                if (StyleService.canAct(player, KIT)) impact(player);
                require(StyleService.current(player) == null && !StyleService.inAttackMode(player), "invalid kit cancels combat");
                require(impacts == 1 && damageEvents == 1, "cancelled action produces no late impact");
                System.out.println("FA-NEXT-STYLE PASS kit, cost, cooldown, six ticks to damage, release after removing weapon");
                stage = 6;
            }
            case 7 -> {
                StyleWeapons.of(player).setItem(0, new ItemStack(Items.IRON_HOE));
                StyleService.toggle(player, StyleMode.SIMPLE);
                stage = 8;
            }
            case 8 -> {
                if (!StyleService.canAct(player, KIT) || now < readyAt) return;
                require(open(player, now), "start a windup before death");
                CombatDash.request(player, 1, 0);
                require(CombatDash.moving(player), "exercise death during an active dash");
                player.hurt(player.damageSources().genericKill(), Float.MAX_VALUE);
                require(!player.isAlive() && !StyleService.inAttackMode(player) && !StyleService.canAct(player, KIT)
                        && !CombatDash.moving(player), "death clears shared combat state");
                deadImpactAt = start + PREPARATION;
                deadPlayer = player;
                System.out.println("FA-NEXT-STYLE PASS death clears style, action permission and active dash during windup");
                targets.forEach(Zombie::discard);
                stage = 9;
            }
        }
    }

    private static boolean open(ServerPlayer player, long now) {
        if (!StyleService.canAct(player, KIT) || now < readyAt || !SantoryuSkills.spendEnergy(player, COST)) return false;
        start = now;
        readyAt = now + PREPARATION + RECOVERY;
        return true;
    }

    private static void impact(ServerPlayer player) {
        impacts++;
        for (Zombie target : targets) {
            double forward = player.getLookAngle().dot(target.position().subtract(player.position()).normalize());
            if (forward <= .3 || (!"ignore-wall".equals(MUTATION) && !CombatTargets.direct(player, target))) continue;
            var source = StyleDeathMessage.source(player.damageSources().playerAttack(player), "enxada_basic");
            var weapons = StyleService.attackWeapons(player, target);
            StyleWeaponEffects.hurt(player, target, source, 3, weapons);
            if ("double-hit".equals(MUTATION)) {
                target.invulnerableTime = 0;
                StyleWeaponEffects.hurt(player, target, source, 3, weapons);
            }
        }
    }

    private static void setup(ServerPlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        StyleWeapons.of(player).setItem(0, new ItemStack(Items.IRON_HOE));
        BlockPos floor = new BlockPos(player.getBlockX(), player.getBlockY(), player.getBlockZ());
        var level = player.serverLevel();
        level.getGameRules().getRule(GameRules.RULE_DO_IMMEDIATE_RESPAWN).set(false, level.getServer());
        level.setDayTime(18000);
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-3, 0, -3), floor.offset(3, 4, 8))) {
            level.setBlockAndUpdate(pos, (pos.getY() == floor.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }
        level.setBlockAndUpdate(floor.offset(1, 1, 1), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(floor.offset(1, 2, 1), Blocks.STONE.defaultBlockState());
        Vec3 origin = Vec3.atBottomCenterOf(floor.above());
        player.connection.teleport(origin.x, origin.y, origin.z, 0, 0);
        targets = List.of(zombie(player, origin.add(0, 0, 2.3)), zombie(player, origin.add(2.1, 0, 2.3)),
                zombie(player, origin.add(0, 0, 6)), zombie(player, origin.add(0, 0, -2.1)));
    }

    private static Zombie zombie(ServerPlayer player, Vec3 position) {
        var level = player.serverLevel();
        Zombie zombie = EntityType.ZOMBIE.create(level);
        zombie.setNoAi(true);
        zombie.setPersistenceRequired();
        zombie.setPos(position);
        level.addFreshEntity(zombie);
        return zombie;
    }

    private static void require(boolean result, String reason) {
        if (!result) throw new AssertionError("FA-NEXT-STYLE FAIL " + reason);
    }
}
