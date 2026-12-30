package fightingarts;

import java.util.HashSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;

/** Exercise every candidate through the public scores event, including energy and mode gates. */
final class MobKitCheck {
    private static Mob actor;
    private static String requested;

    static void install() {
        NeoForge.EVENT_BUS.addListener((MobStyles.Decision event) -> {
            if (event.mob == actor) event.scores.keySet().removeIf(id -> !id.equals(requested));
        });
        FixtureCommands.prepareAfterClearingKit(MobKitCheck::test);
    }

    private static void check(boolean result, String s) {
        if (!result) throw new AssertionError("FA-KIT " + requested + " " + s);
    }

    private static void test(ServerPlayer p) {
        var level = p.serverLevel();
        p.setGameMode(GameType.SPECTATOR);
        int tested = 0;
        for (StyleId style : StyleId.values()) {
            var ids = new HashSet<String>();
            for (var move : MobTechnique.kit(style)) {
                requested = move.id();
                check(ids.add(requested), "duplicate");
                actor = EntityType.HUSK.create(level);
                Mob target = EntityType.COW.create(level);
                actor.moveTo(.5,-60,.5,0,0);
                target.moveTo(.5,-60,2.5,180,0);
                target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                target.setHealth(100);
                level.addFreshEntity(actor);
                level.addFreshEntity(target);
                MobStyles.assign(actor, style);
                actor.setTarget(target);
                var goal = MobStyles.opponent(actor);
                check(goal.canUse() && goal.style == style, "assignment");
                goal.start();
                if (move.ultimate()) {
                    goal.tick();
                    check(goal.cast == null, "locked skill");
                    goal.nextThink = 0;
                }
                goal.awakeUntil = level.getGameTime() + 200;
                if (move.cost() > 0) {
                    goal.energy = 0;
                    goal.tick();
                    check(goal.cast == null, "overdraw");
                    goal.nextThink = 0;
                }
                goal.energy = 200;
                goal.tick();
                check(goal.cast == move && goal.energy == 200 - move.cost(), "selection/cost");
                check(goal.ready.get(requested) == level.getGameTime() + move.cooldown(), "cooldown");
                goal.hitAt = 0;
                goal.tick();
                if (style != StyleId.HIGHWOOD && move.damage() > 0)
                    check(target.getHealth() < 100, "no damage");
                MobStyles.assign(actor, null);
                check(MobStyles.style(actor) == null, "detach");
                actor.discard();
                target.discard();
                tested++;
            }
            System.out.println("FA-KIT " + style + " " + ids);
        }
        System.out.println("FA-REVIEW PASS " + tested + " mob techniques");
        net.minecraft.client.Minecraft.getInstance().execute(() -> net.minecraft.client.Minecraft.getInstance().stop());
    }
}
