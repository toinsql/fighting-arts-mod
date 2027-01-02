package fightingarts;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Exercise each legal choice through FighterGoal and the real packet handlers. */
final class MobTechniqueCheck {
    record Trial(StyleId style, MobTechnique move, boolean awake, boolean fist) {
        String key() { return style + "/" + move.id() + "/" + awake + "/" + fist; }
    }
    private static final Queue<Trial> queue = new ArrayDeque<>();
    private static final Set<String> seen = ConcurrentHashMap.newKeySet();
    private static final Set<String> hit = ConcurrentHashMap.newKeySet();
    private static String clientAction;
    private static Trial trial;
    private static int delay = 60, age, tested;
    private static FighterGoal goal;
    private static Mob actor, victim;

    static void install() {
        for (var style : StyleId.values()) for (var move : MobTechnique.kit(style)) {
            for (boolean awake : new boolean[]{false,true}) {
                if (!move.allowed(style,awake)) continue;
                queue.add(new Trial(style,move,awake,style==StyleId.KUNGFU && move.fist()));
                if (style==StyleId.KUNGFU && move.slot()<=1) queue.add(new Trial(style,move,awake,true));
            }
        }
        var receiver = StyleNetwork.clientMobFrame;
        StyleNetwork.clientMobFrame = f -> {
            receiver.accept(f);
            clientAction = f.style()+"/"+f.action()+"/"+f.empowered()+"/"+f.fist();
            if (f.end() > f.start()) {
                fightingarts.client.MobClipCheck.verify(f);
                seen.add(clientAction);
            }
        };
        KungFu.effects = KungFu.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Esgrima.effects = Esgrima.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Saque.effects = Saque.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Nunchaku.effects = Nunchaku.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Boxe.effects = Boxe.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Pistolas.effects = Pistolas.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Bastao.effects = Bastao.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Yoyo.effects = Yoyo.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Diable.effects = Diable.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Flowery.effects = Flowery.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Teatro.effects = Teatro.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        Highwood.effects = Highwood.effects.andThen(f -> hit.add(String.valueOf(clientAction)));
        MatterNetwork.clientEffect = MatterNetwork.clientEffect.andThen(f -> hit.add(String.valueOf(clientAction)));
        EnxadaNetwork.clientEffect = EnxadaNetwork.clientEffect.andThen(f -> hit.add(String.valueOf(clientAction)));
        SantoryuSkills.clientEffect = SantoryuSkills.clientEffect.andThen(f -> hit.add(String.valueOf(clientAction)));
        FixtureCommands.prepareAfterClearingKit(p -> {
            MobDuelCheck.arena(p);
            actor = MobDuelCheck.left;
            victim = MobDuelCheck.right;
            MobStyles.assign(victim,null);
        });
        NeoForge.EVENT_BUS.addListener((MobStyles.Decision d) -> {
            if (d.mob == actor && trial != null)
                d.scores.replaceAll((name,value) -> name.equals(trial.move.id()) ? 1000. : 0.);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || actor == null || delay-- > 0) return;
            long now = p.level().getGameTime();
            if (trial == null) {
                trial = queue.poll();
                if (trial == null) {
                    System.out.println("FA-REVIEW PASS techniques=" + tested);
                    actor = null;
                    Minecraft.getInstance().execute(Minecraft.getInstance()::stop);
                    return;
                }
                MobStyles.assign(actor, trial.style);
                goal = MobStyles.opponent(actor);
                age = 0;
                actor.moveTo(-1,80,.5,-90,0);
                victim.moveTo(1,80,.5,90,0);
                actor.setDeltaMovement(0,0,0);
                victim.setDeltaMovement(0,0,0);
                victim.setHealth(victim.getMaxHealth());
                victim.invulnerableTime = 0;
                actor.setTarget(victim);
                goal.start();
                goal.reactAt=0; // Timings below are relative to the selection tick.
                goal.awakeUntil = trial.awake ? now + 400 : 0;
                goal.fist = trial.fist;
            }
            var move = trial.move;
            actor.setNoAi(false);
            if (age == 0 || goal.cast != null || now < goal.recover) goal.tick();
            actor.setNoAi(true);
            if (age == 0) {
                int reference = switch (move.id()) {
                    case "vendaval" -> 43;
                    case "tres_mares" -> 40;
                    case "suprema" -> 60;
                    case "dragoes" -> 24;
                    case "chave" -> 22;
                    case "pauta" -> 11;
                    case "dominio" -> 120;
                    default -> -1;
                };
                if (reference>0) require(goal.hitAt-now==reference,"original contact");
                require(goal.cast == move, "selection");
                require(goal.hitAt-now == move.contactTick(trial.style,0),"preparation");
                require(goal.energy == 200 - move.debit(trial.style,0), "initial cost");
                require(goal.ready.get(move.slot()) == now + move.lockTicks(trial.style), "cooldown");
            }
            if (now < goal.recover)
                require(goal.action.equals(move.id()),"overlapping action");
            require(goal.energy >= 0 && goal.energy <= 200, "energy");
            if (age < move.contactTick(trial.style,0)) require(goal.cast==move && goal.pulses==0,"early impact");
            if (++age > 200) throw new AssertionError("FA-KIT timeout " + trial.key() + " " + seen.contains(trial.key()));
            if (goal.cast != null || now+1 < goal.recover || age < move.windup()+9 || !hit.contains(trial.key())) return;
            if (trial.style==StyleId.HIGHWOOD && move.slot()==0)
                require(victim.getHealth()<victim.getMaxHealth(),"physical arrow hit");
            require(seen.contains(trial.key()), "client animation");
            System.out.println("FA-KIT PASS " + trial.key() + " energy=" + goal.energy);
            tested++;
            goal.stop();
            trial = null;
        });
    }

    static void require(boolean ok,String message) {
        if (!ok) throw new AssertionError("FA-KIT " + trial.key() + " " + message);
    }
}
