package fightingarts;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** For other mods: the way of a player through the missions of a master. Posted on the game bus, server side. */
public abstract class MasteryEvent extends Event {
    public final ServerPlayer player;
    public final StyleId style;
    public final Masters.Mission mission;

    MasteryEvent(ServerPlayer player, StyleId style, Masters.Mission mission) {
        this.player = player;
        this.style = style;
        this.mission = mission;
    }

    /** Cancel it to refuse the mission. */
    public static final class Start extends MasteryEvent implements ICancellableEvent {
        Start(ServerPlayer p, Masters.Mission m) { super(p, m.style(), m); }
    }

    /** amount may be changed, 0 or cancel means that this step does not count. */
    public static final class Progress extends MasteryEvent implements ICancellableEvent {
        public final int objective;
        public int amount;
        Progress(ServerPlayer p, Masters.Mission m, int objective, int amount) {
            super(p, m.style(), m);
            this.objective = objective;
            this.amount = amount;
        }
    }

    public static final class Complete extends MasteryEvent {
        Complete(ServerPlayer p, Masters.Mission m) { super(p, m.style(), m); }
    }

    /** The last mission of a style is done. */
    public static final class Mastered extends MasteryEvent {
        Mastered(ServerPlayer p, Masters.Mission m) { super(p, m.style(), m); }
    }
}
