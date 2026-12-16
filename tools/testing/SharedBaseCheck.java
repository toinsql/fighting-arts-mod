package fightingarts;

import fightingarts.client.StyleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Compares shared rules across all kits in a copy of the test world. */
final class SharedBaseCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static volatile int stage;
    private static boolean measured;
    private static int index, age, before;
    private static volatile int diveAge;
    private static double firstY, lowY;
    private static Zombie target;
    private static Vec3 anchor;
    private static int chargeEnergy;
    private static float healthBefore;
    private static volatile double displayedDamage = -1;

    private SharedBaseCheck() {}

    static void install() {
        var damageReceiver = StyleNetwork.clientDamageReceiver;
        StyleNetwork.clientDamageReceiver = number -> {
            damageReceiver.accept(number);
            displayedDamage = number.amount();
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingDamageEvent.Post e) -> {
            if (e.getEntity() == target && e.getSource().getEntity() instanceof ServerPlayer p) before = SantoryuSkills.energy(p);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent.Post e) -> {
            if (e.getEntity()==target && e.getSource().getEntity() instanceof ServerPlayer p) {
                System.out.println("FA-SHARED-BASE ENERGY "+StyleService.current(p).style()+" delta="+(SantoryuSkills.energy(p)-before)+" damage="+e.getNewDamage());
                require(SantoryuSkills.energy(p) - before == 2, "basic hits grant exactly two energy");
                measured = true;
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (MC.player == null) return;
            MC.options.pauseOnLostFocus = false;
            if (MC.screen != null) MC.setScreen(null);
            if (stage == 7) {
                System.out.println("FA-REVIEW PASS");
                stage = 8;
                MC.stop();
                return;
            }
            if (stage != 4 || !MC.player.isUnderWater()) return;
            var p = MC.player;
            if (p.isSwimming() || p.getPose() == Pose.SWIMMING || p.getSwimAmount(1) > 0)
                throw new AssertionError("FA-SHARED-BASE FAIL swim "+index);
            if (diveAge == 0) {
                firstY = p.getY();
                MC.options.keyUp.setDown(true);
                MC.options.keySprint.setDown(true);
                p.setSprinting(true);
                MC.options.keyShift.setDown(true);
            }
            if (diveAge == 12) {
                MC.options.keyUp.setDown(false);
                MC.options.keySprint.setDown(false);
            }
            if (diveAge == 20) {
                fightingarts.client.GeometryCheck.checkWaterPose(p);
                lowY = p.getY();
                MC.options.keyShift.setDown(false);
                MC.options.keyJump.setDown(true);
            }
            if (diveAge >= 35) {
                MC.options.keyJump.setDown(false);
                System.out.println("FA-SHARED-BASE MOVEMENT "+StyleClient.local().style()+" down="+(firstY-lowY)+" up="+(p.getY()-lowY));
                if (firstY-lowY <= .15 || p.getY()-lowY <= .15) throw new AssertionError("FA-SHARED-BASE FAIL vertical");
                stage = 5;
            }
            diveAge++;
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || stage >= 7) return;
            if (++age > 750) throw new AssertionError("FA-SHARED-BASE FAIL timeout "+stage+" "+index+" "+diveAge);
            var s = StyleService.current(p);
            switch (stage) {
                case 0 -> {
                    if (age == 1) StyleWeapons.of(p).clearContent();
                    if (age < 15 || s != null) return;
                    p.setGameMode(GameType.SURVIVAL);
                    p.setHealth(p.getMaxHealth());
                    p.getFoodData().setFoodLevel(20);
                    p.getInventory().selected = 8;
                    p.getInventory().setItem(8, ItemStack.EMPTY);
                    p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    var kit = StyleWeapons.of(p);
                    switch (index) {
                        case 0 -> {
                            for (int slot = 0; slot < 3; slot++) kit.setItem(slot, new ItemStack(Items.IRON_SWORD));
                        }
                        case 1 -> kit.setItem(0, new ItemStack(Items.IRON_HOE));
                        case 3 -> kit.setItem(0, new ItemStack(KungFu.SCROLL.get()));
                        case 2 -> {
                            for (int slot = 0; slot < 2; slot++) kit.setItem(slot, new ItemStack(MatterItems.BLADE.get()));
                        }
                    }
                    if (index == 0) prepareTerrain(p);
                    p.connection.teleport(236.5, 100, -291.5, 0, 0);
                    p.level().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(8)).forEach(Zombie::discard);
                    stage = 1;
                    age = 0;
                }
                case 1 -> {
                    if (age < 12 || !p.onGround()) return;
                    StyleService.toggle(p, StyleMode.COMMON);
                    p.setDeltaMovement(.24, -.18, .31);
                    StyleService.tick(new PlayerTickEvent.Post(p));
                    require(p.getDeltaMovement().equals(new Vec3(0, -.18, 0)), "entry removes X/Z and preserves Y");
                    p.setDeltaMovement(Vec3.ZERO);
                    stage = 2;
                    age = 0;
                }
                case 2 -> {
                    if (s == null || !s.phase().equals("ACTIVE") || p.level().getGameTime() - s.phaseStart() < 8) return;
                    SantoryuSkills.spendEnergy(p, SantoryuSkills.energy(p));
                    target = EntityType.ZOMBIE.create(p.level());
                    target.setNoAi(true);
                    target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    target.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    target.setPos(p.getX(), p.getY(), p.getZ() + 1.65);
                    p.serverLevel().addFreshEntity(target);
                    healthBefore = target.getHealth();
                    displayedDamage = -1;
                    measured = false;
                    var boat = EntityType.BOAT.create(p.level());
                    boat.setPos(p.position());
                    p.serverLevel().addFreshEntity(boat);
                    boolean mounted = p.startRiding(boat, true);
                    boat.discard();
                    require(!mounted, "mounting is blocked in combat");
                    if (index == 0) p.attack(target); else StyleService.attack(p, false);
                    stage = 3;
                    age = 0;
                }
                case 3 -> {
                    if (!measured || age < 23 || displayedDamage < 0) return;
                    double lostHealth = healthBefore - target.getHealth();
                    require(Math.abs(displayedDamage - lostHealth) < .001,
                            "displayed damage agrees with lost health: " + displayedDamage + " vs " + lostHealth);
                    target.discard();
                    target = null;
                    p.connection.teleport(218.5, 97.5, -296.5, 0, 0);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.setAirSupply(p.getMaxAirSupply());
                    diveAge = 0;
                    stage = 4;
                    age = 0;
                }
                case 4 -> {
                    if (p.isInWater()) require(!p.isSwimming() && p.getPose() != Pose.SWIMMING, "server blocks swimming");
                }
                case 5 -> {
                    if (age == 1) {
                        p.connection.teleport(236.5, 100, -291.5, 0, 0);
                        p.setDeltaMovement(Vec3.ZERO);
                    }
                    if (age < 12 || !p.onGround()) return;
                    if (index == 2) MatterSkills.input(p, MatterNetwork.VARIANT, 1);
                    p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2), "fightingarts debug awakening");
                    chargeEnergy = SantoryuSkills.energy(p);
                    anchor = p.position();
                    StyleService.toggle(p, StyleMode.AWAKENED);
                    require(StyleService.current(p).phase().equals("AWAKENING"), "the ceremony starts");
                    stage = 6;
                    age = 0;
                }
                case 6 -> {
                    if (age < (index == 3 ? 32 : index == 2 ? 155 : 105)) return;
                    if (index != 0) require(p.getY() >= anchor.y + 1, "exercise logout during the actual lift");
                    NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p));
                    require(p.position().distanceTo(anchor) < .25 && p.fallDistance == 0 && p.getDeltaMovement().equals(Vec3.ZERO),
                            "logout returns to the standing position and clears motion");
                    require(p.getPersistentData().getInt("fightingarts_awakening_hits") == 65, "logout restores the awakening charge");
                    require(SantoryuSkills.energy(p) >= chargeEnergy, "logout restores the energy spent in the ceremony");
                    require(!MatterSkills.matter(p), "logout clears the incomplete Matter form");
                    StyleService.login(new PlayerEvent.PlayerLoggedInEvent(p));
                    require(StyleService.current(p).mode() == StyleMode.COMMON, "login restores Common");
                    System.out.println("FA-SHARED-BASE REFUND "+s.style());
                    StyleWeapons.of(p).clearContent();
                    index++;
                    stage = index == 4 ? 7 : 0;
                    age = 0;
                }
            }
        });
    }

    private static void prepareTerrain(ServerPlayer player) {
        var level = player.serverLevel();
        for (int x = 209; x <= 229; x++) {
            for (int z = -303; z <= -282; z++) {
                level.setBlock(new BlockPos(x, 91, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 92; y <= 100; y++) level.setBlock(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState(), 2);
            }
        }
        for (int x = 233; x <= 240; x++) {
            for (int z = -295; z <= -285; z++) {
                level.setBlock(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 100; y <= 104; y++) level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError("FA-SHARED-BASE FAIL " + message);
    }
}
