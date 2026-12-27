package fightingarts;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The second hand stays empty in the attack mode, and the dash has the measures of the step of Zenith. */
final class DashCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 ARENA = new Vec3(420.5, 100, -290.5);
    private static final int OFFHAND = 45, BAG = 9;
    private static volatile int stage;
    private static volatile boolean clientRefuses;
    private static int timeout, tick;
    private static volatile int smooth;
    private static long frame;
    private static Vec3 from;
    private static float health;

    static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> client());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            var players = event.getServer().getPlayerList().getPlayers();
            if (!players.isEmpty()) server(players.getFirst());
        });
    }

    private static void client() {
        if (MC.player == null || MC.getSingleplayerServer() == null) return;
        MC.options.pauseOnLostFocus = false;
        if (MC.screen != null) MC.setScreen(null);
        require(++timeout < 4800, "fixture timeout at stage " + stage);
        // The software renderer can stop for a second, and the body of the player with it. Measure only at full speed.
        long now = System.nanoTime();
        smooth = now - frame < 150_000_000L ? smooth + 1 : 0;
        frame = now;
        clientRefuses = !MC.player.inventoryMenu.getSlot(OFFHAND).mayPlace(new ItemStack(Items.TORCH));
        if (stage == 100) {
            stage = 101;
            System.out.println("FA-REVIEW PASS second hand and dash");
            MC.stop();
        }
    }

    private static void server(ServerPlayer p) {
        tick++;
        var bag = p.getInventory();
        var menu = p.inventoryMenu;
        switch (stage) {
            case 0 -> {
                StyleWeapons.of(p).clearContent();
                bag.clearContent();
                p.setGameMode(GameType.SURVIVAL);
                for (BlockPos at : BlockPos.betweenClosed(405, 99, -306, 436, 99, -275)) p.serverLevel().setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
                for (BlockPos at : BlockPos.betweenClosed(405, 100, -306, 436, 104, -275)) p.serverLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                home(p, 0);
                go(1);
            }
            case 1 -> {
                if (tick < 40 || StyleService.current(p) != null) return;
                for (int i = 0; i < 3; i++) StyleWeapons.of(p).setItem(i, new ItemStack(Items.IRON_SWORD));
                p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                StyleService.toggle(p, StyleMode.COMMON);
                StyleService.toggle(p, StyleMode.SIMPLE);
                require(StyleService.current(p) == null && !StyleService.inAttackMode(p), "no attack mode with an item in the second hand");
                require(p.getOffhandItem().is(Items.SHIELD), "the item stays where it was");
                p.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                StyleService.toggle(p, StyleMode.COMMON);
                go(2);
            }
            case 2 -> {
                if (!ready(p) || tick < 40) return;
                require(clientRefuses, "the client refuses the slot too");
                bag.setItem(BAG, new ItemStack(Items.SHIELD));
                menu.clicked(BAG, 0, ClickType.QUICK_MOVE, p);
                require(p.getOffhandItem().isEmpty(), "shift click");
                bag.clearContent();
                bag.setItem(BAG, new ItemStack(Items.TORCH, 5));
                menu.clicked(BAG, 40, ClickType.SWAP, p);
                require(p.getOffhandItem().isEmpty() && bag.getItem(BAG).getCount() == 5, "swap key in the inventory");
                menu.clicked(BAG, 0, ClickType.PICKUP, p);
                menu.clicked(OFFHAND, 0, ClickType.PICKUP, p);
                require(p.getOffhandItem().isEmpty() && menu.getCarried().getCount() == 5, "click with the item in hand");
                menu.clicked(BAG, 0, ClickType.PICKUP, p);
                bag.setItem(0, new ItemStack(Items.BREAD));
                menu.clicked(OFFHAND, 0, ClickType.SWAP, p);
                require(p.getOffhandItem().isEmpty() && bag.getItem(0).is(Items.BREAD), "number key over the slot");
                // Another mod or a command puts it there all the same.
                p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                go(3);
            }
            case 3 -> {
                if (tick < 4) return;
                require(p.getOffhandItem().isEmpty() && bag.countItem(Items.TOTEM_OF_UNDYING) == 1 && bag.countItem(Items.TORCH) == 5,
                        "a forced item goes back to the bag");
                require(ready(p), "and the style goes on");
                bag.clearContent();
                home(p, 0);
                go(4);
            }
            case 4 -> {
                if (tick < 20 || smooth < 40) return;
                from = p.position();
                CombatDash.request(p, 0, 0);
                require(CombatDash.moving(p), "dash without a direction");
                health = p.getHealth();
                go(5);
            }
            case 5 -> {
                if (tick == 2) {
                    var husk = EntityType.HUSK.create(p.serverLevel());
                    husk.moveTo(ARENA.x + 6, ARENA.y, ARENA.z);
                    p.invulnerableTime = 0;
                    p.hurt(p.damageSources().mobAttack(husk), 4);
                    require(p.getHealth() < health, "only a boss is dodged");
                }
                if (tick == 16) {
                    CombatDash.request(p, 1, 0);
                    require(!CombatDash.moving(p), "still recharging one tick before");
                }
                if (tick == 17) {
                    CombatDash.request(p, 1, 0);
                    require(CombatDash.moving(p), "ready after 17 ticks");
                    go(50);
                }
            }
            // The effects are loaded by now. The body of the player moves on the client, so wait for its ticks.
            case 50 -> {
                if (tick < 30 || smooth < 40) return;
                home(p, 0);
                go(51);
            }
            case 51 -> {
                if (tick < 20 || smooth < 20) return;
                from = p.position();
                CombatDash.request(p, 0, 0);
                require(CombatDash.moving(p), "a dash to measure");
                smooth = 0;
                go(52);
            }
            case 52 -> {
                if (tick < 14 || smooth < 14) return;
                double back = from.z - p.getZ();
                System.out.println("FA-DASH back " + back + " after " + tick + " ticks, height " + (p.getY() - from.y));
                require(back > 2 && back < 4.5, "it goes back, away from the foe: " + back);
                go(6);
            }
            case 6 -> {
                if (tick == 25) {
                    p.getFoodData().setFoodLevel(0);
                    CombatDash.request(p, 1, 0);
                    require(!CombatDash.moving(p), "no dash with an empty stomach");
                    p.getFoodData().setFoodLevel(20);
                    home(p, 40);
                }
                if (tick < 30) return;
                require(!p.onGround(), "in the air");
                CombatDash.request(p, 1, 0);
                require(CombatDash.moving(p), "first dash in the air");
                go(7);
            }
            case 7 -> {
                if (tick < 18) return;
                require(!p.onGround(), "still in the air");
                CombatDash.request(p, 1, 0);
                require(CombatDash.moving(p), "second dash in the air");
                p.fallDistance = 0;
                home(p, 0);
                // Water, as under a ship.
                for (BlockPos at : BlockPos.betweenClosed(415, 100, -296, 426, 102, -285)) p.serverLevel().setBlockAndUpdate(at, Blocks.WATER.defaultBlockState());
                go(8);
            }
            case 8 -> {
                if (tick < 40) return;
                require(p.isInWater() && ready(p), "fights in the water");
                from = p.position();
                CombatDash.request(p, 1, 0);
                require(CombatDash.moving(p), "dash in the water");
                smooth = 0;
                go(9);
            }
            case 9 -> {
                if (tick < 14 || smooth < 14) return;
                System.out.println("FA-DASH water " + (p.getZ() - from.z));
                require(p.getZ() - from.z > 1.2, "the water lets it move: " + (p.getZ() - from.z));
                go(100);
            }
        }
    }

    private static boolean ready(ServerPlayer p) {
        var style = StyleService.current(p);
        return style != null && style.phase().equals("ACTIVE");
    }

    private static void home(ServerPlayer p, double up) {
        p.connection.teleport(ARENA.x, ARENA.y + up, ARENA.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        p.setHealth(p.getMaxHealth());
    }

    private static void go(int next) {
        stage = next;
        tick = 0;
    }

    private static void require(boolean ok, String what) {
        if (!ok) throw new AssertionError("FA-DASH " + what);
    }
}
