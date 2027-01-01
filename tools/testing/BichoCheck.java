package fightingarts;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** What a player killing a peaceful animal does to the server of the pack: caught, by the real hit of a client, by an arrow. */
final class BichoCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 ARENA = new Vec3(420.5, 100, -290.5);
    private static final EntityType<?>[] TYPES = {EntityType.PIG, EntityType.COW, EntityType.SHEEP, EntityType.CHICKEN, EntityType.RABBIT, EntityType.VILLAGER, EntityType.HORSE, EntityType.SQUID, EntityType.WOLF, EntityType.ZOMBIE};
    private static volatile int stage, target = -1;
    private static int tick, at;
    private static long opened;
    private static LivingEntity mob;
    private static volatile int wrong;

    static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> client());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre event) -> {
            var players = event.getServer().getPlayerList().getPlayers();
            if (!players.isEmpty()) server(players.getFirst());
        });
    }

    private static void client() {
        if (MC.player == null || MC.level == null) return;
        MC.options.pauseOnLostFocus = false;
        if (MC.screen != null) MC.setScreen(null);
        if (target >= 0) {
            var entity = MC.level.getEntity(target);
            if (entity == null) return;
            target = -1;
            MC.gameMode.attack(MC.player, entity);
            MC.player.swing(InteractionHand.MAIN_HAND);
        }
        if (stage == 100) { stage = 101; if (wrong > 0) throw new AssertionError("FA-BICHO " + wrong + " problemas"); say("FA-REVIEW PASS bicho"); MC.stop(); }
    }

    private static void say(String s) { System.out.println(s); }

    private static long items(ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(ARENA, ARENA).inflate(12)).size(); }

    private static LivingEntity place(ServerPlayer p, EntityType<?> type) {
        var it = (Mob) type.create(p.serverLevel());
        it.setNoAi(true);
        it.moveTo(ARENA.x, 101, ARENA.z + 2.2, 180, 0);
        it.setHealth(1);
        p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(ARENA, ARENA).inflate(12)).forEach(ItemEntity::discard);
        p.serverLevel().addFreshEntity(it);
        return it;
    }

    private static void server(ServerPlayer p) {
        if (opened == 0) opened = System.currentTimeMillis();
        if (System.currentTimeMillis() - opened < 60_000) return;
        tick++;
        p.setHealth(p.getMaxHealth());
        switch (stage) {
            case 0 -> {
                for (BlockPos b : BlockPos.betweenClosed(412, 100, -298, 429, 106, -282)) p.serverLevel().setBlockAndUpdate(b, b.getY() == 100 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(p.serverLevel(), ARENA.x, 101, ARENA.z, 0, 20);
                p.getInventory().clearContent();
                stage = 1; tick = 0;
            }
            // Every type by hand, with the error caught, so that one run lists all.
            case 1 -> {
                if (tick < 40) return;
                if (at == TYPES.length) { stage = 2; tick = 0; return; }
                var type = TYPES[at++];
                mob = place(p, type);
                String how = "ok";
                try { mob.hurt(p.damageSources().playerAttack(p), 1000); } catch (Throwable t) { wrong++; how = "ERRO " + t.getMessage() + " em " + first(t); }
                say("FA-BICHO " + BuiltInRegistries.ENTITY_TYPE.getKey(type) + " ataque=" + mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) + " morto=" + mob.isDeadOrDying() + " itens=" + items(p) + " " + how);
                mob.discard();
            }
            // The real hit of a client, as the packet arrives.
            case 2 -> {
                if (tick == 20) mob = place(p, EntityType.PIG);
                if (tick == 50) { say("FA-BICHO golpe de verdade no porco"); target = mob.getId(); }
                if (tick == 110) {
                    say("FA-BICHO depois do golpe: servidor de pe, morto=" + mob.isDeadOrDying() + " removido=" + mob.isRemoved() + " itens=" + items(p) + " online=" + p.getServer().getPlayerList().getPlayerCount());
                    if (!mob.isDeadOrDying() || items(p) == 0) wrong++;
                    mob.discard();
                    stage = 3; tick = 0;
                }
            }
            case 3 -> {
                if (tick == 20) mob = place(p, EntityType.COW);
                if (tick == 50) {
                    say("FA-BICHO flecha na vaca");
                    var arrow = new Arrow(p.serverLevel(), p, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
                    arrow.setPos(ARENA.x, 101.8, ARENA.z + .6);
                    arrow.shoot(0, 0, 1, 3, 0);
                    p.serverLevel().addFreshEntity(arrow);
                }
                if (tick == 110) { say("FA-BICHO depois da flecha: servidor de pe, morto=" + mob.isDeadOrDying() + " itens=" + items(p)); if (!mob.isDeadOrDying() || items(p) == 0) wrong++; stage = 100; }
            }
            default -> { }
        }
    }

    private static String first(Throwable t) {
        for (var f : t.getStackTrace()) if (f.getClassName().contains("tpirateswg")) return f.getClassName() + ":" + f.getLineNumber();
        return "" + t.getStackTrace()[0];
    }
}
