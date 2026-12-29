package fightingarts;

import java.util.EnumMap;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

public final class Mastery {
    private Mastery() {}
    private static final String ROOT = "fightingarts_mastery";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    private static final EnumMap<StyleId, DeferredItem<Item>> SCROLLS = new EnumMap<>(StyleId.class);
    public static Consumer<CompoundTag> receive = data -> {};

    static void register(IEventBus bus) {
        for (StyleId style : StyleId.values()) {
            SCROLLS.put(style, style == StyleId.KUNGFU ? KungFu.SCROLL :
                    ITEMS.registerSimpleItem(style.id()+"_scroll", new Item.Properties().stacksTo(1)));
        }
        ITEMS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT)
                SCROLLS.forEach((style,item) -> { if (style != StyleId.KUNGFU) e.accept(item); });
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(
                Snapshot.TYPE, Snapshot.CODEC, (packet,ctx) -> ctx.enqueueWork(() -> receive.accept(packet.data))));
        NeoForge.EVENT_BUS.register(Mastery.class);
    }

    public static ItemStack scroll(StyleId style) { return SCROLLS.get(style).get().getDefaultInstance(); }

    public static Item ingredient(StyleId style) {
        return switch (style) {
            case KUNGFU -> Items.BAMBOO;
            case ENXADA -> Items.WHEAT;
            case SANTORYU -> Items.IRON_INGOT;
            case MATERIA -> Items.AMETHYST_SHARD;
            case HIGHWOOD -> Items.FEATHER;
            case ESGRIMA -> Items.GOLD_INGOT;
        };
    }

    public static int max(StyleId style) {
        return switch (style) { case KUNGFU -> 6; case ENXADA -> 8; default -> 7; };
    }

    // Posted before charging items. Integrations can replace the librarian by cancelling this event.
    public static final class Offer extends Event implements ICancellableEvent {
        public final ServerPlayer player;
        public final Villager teacher;
        public final StyleId style;
        Offer(ServerPlayer player, Villager teacher, StyleId style) {
            this.player = player;
            this.teacher = teacher;
            this.style = style;
        }
    }

    /** Override the acquisition hint with a translation key from an integration. */
    public static final class Hint extends Event {
        public final ServerPlayer player;
        public final StyleId style;
        public String key = "mastery.teacher";
        Hint(ServerPlayer player, StyleId style) {
            this.player=player;
            this.style=style;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void trade(PlayerInteractEvent.EntityInteract e) {
        if (e.getHand() != InteractionHand.MAIN_HAND || !e.getItemStack().is(Items.BOOK)
                || !(e.getTarget() instanceof Villager v) || v.isBaby() || !v.isAlive() || v.isTrading()
                || v.getVillagerData().getProfession() != VillagerProfession.LIBRARIAN
                || e.getEntity().isSpectator()) return;
        var payment = e.getEntity().getOffhandItem();
        for (StyleId style : StyleId.values()) {
            if (!payment.is(ingredient(style))) continue;
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            if (e.getEntity() instanceof ServerPlayer p && !NeoForge.EVENT_BUS.post(new Offer(p,v,style)).isCanceled()) {
                e.getItemStack().consume(1,p);
                payment.consume(1,p);
                var reward = scroll(style);
                if (!p.addItem(reward)) p.drop(reward,false);
                p.displayClientMessage(Component.translatable("mastery.read"),true);
            }
            return;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void read(PlayerInteractEvent.RightClickItem e) {
        if (e.getEntity().isSpectator()) return;
        for (StyleId style : StyleId.values()) {
            if (!e.getItemStack().is(SCROLLS.get(style).get())) continue;
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            if (e.getEntity() instanceof ServerPlayer p) {
                if (!learn(p,style)) p.displayClientMessage(Component.translatable("mastery.known"),true);
                else if (style != StyleId.KUNGFU) e.getItemStack().consume(1,p);
            }
            return;
        }
    }

    private static CompoundTag child(CompoundTag parent, String key) {
        if (!parent.contains(key,10)) parent.put(key,new CompoundTag());
        return parent.getCompound(key);
    }

    private static CompoundTag data(ServerPlayer p) {
        return child(child(p.getPersistentData(),Player.PERSISTED_NBT_TAG),ROOT);
    }

    public static int rank(ServerPlayer p, StyleId style) { return data(p).getInt(style.id()); }

    /** -1 before initiation, 0 after initiation, then the highest awakened technique.
     * Existing saves above rank four already earned their advanced techniques. */
    public static int awakened(ServerPlayer p, StyleId style) {
        int level = rank(p, style);
        if (level > 4) return level;
        if (level < 4) return -1;
        return Math.clamp(data(p).getInt(style.id()+"_awakening") - 1, -1, 4);
    }

    public static boolean canAwaken(ServerPlayer p, StyleId style) {
        return p.isCreative() || awakened(p,style)>=0;
    }

    static boolean checkAwakening(ServerPlayer p, StyleId style) {
        if (canAwaken(p,style)) return true;
        p.displayClientMessage(Component.translatable("mastery.sealed"),true);
        return false;
    }

    static boolean check(ServerPlayer p, StyleId style, int slot) {
        if (p.isCreative()) return true;
        if (StyleService.awakened(p,style) && awakened(p,style)<slot) {
            p.displayClientMessage(Component.translatable("mastery.sealed_skill",slot),true);
            return false;
        }
        if (rank(p,style)>=slot) return true;
        p.displayClientMessage(Component.translatable(rank(p,style)==0 ? "mastery.locked" : "mastery.required",
                scroll(style).getHoverName(), slot),true);
        return false;
    }

    public static boolean learn(ServerPlayer p, StyleId style) {
        if (rank(p,style) != 0) return false;
        promote(p,style,1);
        return true;
    }

    private static void promote(ServerPlayer p, StyleId style, int level) {
        data(p).putInt(style.id(),level);
        reward(p,style,Component.translatable("mastery.unlocked",scroll(style).getHoverName(),level));
    }

    private static void reward(ServerPlayer p, StyleId style, Component message) {
        data(p).remove(style.id()+"_count");
        data(p).remove(style.id()+"_task");
        p.displayClientMessage(message,false);
        p.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,net.minecraft.sounds.SoundSource.PLAYERS,.45f,1.25f);
        sync(p);
    }

    public record Mission(String key, int goal) {
        public Mission {
            if (key.isBlank() || key.length()>128 || goal<1) throw new IllegalArgumentException("Invalid mastery mission");
        }
    }

    public enum Stage { BASIC, INITIATION, AWAKEN_TECHNIQUE, ADVANCED }

    public static final class SelectMission extends Event {
        public final ServerPlayer player;
        public final StyleId style;
        public final Stage stage;
        /** Technique number, or zero for the awakening itself. */
        public final int next;
        public Mission mission;
        SelectMission(ServerPlayer p, StyleId style, int level, int awakened) {
            player=p;
            this.style=style;
            if (level == 4 && awakened < 4) {
                next = awakened + 1;
                stage = next == 0 ? Stage.INITIATION : Stage.AWAKEN_TECHNIQUE;
                mission = switch (next) {
                    case 0 -> new Mission("mastery.parry",3);
                    case 1 -> new Mission("mastery.awakened",2);
                    case 2 -> new Mission("mastery.moon",4);
                    case 3 -> new Mission("mastery.counter",2);
                    case 4 -> new Mission("mastery.cavern",5);
                    default -> throw new IllegalStateException();
                };
            } else {
                next = level+1;
                stage = level < 4 ? Stage.BASIC : Stage.ADVANCED;
                mission = standard(next);
            }
        }
    }

    public static Mission standard(int next) {
        return switch (next) {
            case 2 -> new Mission("mastery.hunt",3);
            case 3 -> new Mission("mastery.night",5);
            case 4 -> new Mission("mastery.depth",6);
            case 5 -> new Mission("mastery.awakened",6);
            case 6 -> new Mission("mastery.nether",6);
            case 7 -> new Mission("mastery.awakened",10);
            case 8 -> new Mission("mastery.final",8);
            default -> throw new IllegalArgumentException("Invalid mastery rank");
        };
    }

    public static Mission mission(ServerPlayer p, StyleId style) {
        int level=rank(p,style);
        if (level==0 || level>=max(style)) return null;
        return NeoForge.EVENT_BUS.post(new SelectMission(p,style,level,awakened(p,style))).mission;
    }

    private static int progress(CompoundTag data, StyleId style, Mission mission) {
        return mission.key.equals(data.getString(style.id()+"_task")) ? data.getInt(style.id()+"_count") : 0;
    }

    public static boolean advance(ServerPlayer p, StyleId style, String key, int amount) {
        var task=mission(p,style);
        if (amount<=0 || task==null || !task.key.equals(key)) return false;
        var data=data(p);
        long count=(long)progress(data,style,task)+amount;
        if (count>=task.goal) {
            int level=rank(p,style), prior=awakened(p,style);
            if (level==4 && prior<4) {
                int next=prior+1;
                data.putInt(style.id()+"_awakening",next+1);
                reward(p,style,Component.translatable(next==0 ? "mastery.initiated" : "mastery.empowered",
                        scroll(style).getHoverName(),next));
            } else promote(p,style,level+1);
        } else {
            data.putString(style.id()+"_task",key);
            data.putInt(style.id()+"_count",(int)count);
            p.displayClientMessage(Component.translatable(key).append("  "+count+" / "+task.goal),true);
            sync(p);
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void kill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || !(event.getEntity() instanceof Enemy)
                || p.isCreative() || p.isSpectator()) return;
        var state=StyleService.current(p);
        if (state==null || !"ACTIVE".equals(state.phase())) return;
        var task=mission(p,state.style());
        if (task==null) return;
        boolean qualifies=switch (task.key) {
            case "mastery.hunt" -> true;
            case "mastery.awakened" -> state.mode()==StyleMode.AWAKENED;
            case "mastery.moon" -> state.mode()==StyleMode.AWAKENED && p.level().isNight();
            case "mastery.cavern" -> state.mode()==StyleMode.AWAKENED && p.getY()<0;
            case "mastery.final" -> state.mode()==StyleMode.AWAKENED
                    && p.level().dimension()==net.minecraft.world.level.Level.NETHER;
            case "mastery.night" -> p.level().isNight();
            case "mastery.depth" -> p.getY()<0;
            case "mastery.nether" -> state.mode()==StyleMode.AWAKENED && p.level().dimension()==net.minecraft.world.level.Level.NETHER;
            default -> false;
        };
        if (qualifies) advance(p,state.style(),task.key,1);
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    public static void sync(ServerPlayer p) {
        var view=new CompoundTag();
        view.putBoolean("admin",StyleAccess.admin(p));
        for (StyleId style : StyleId.values()) {
            String id=style.id();
            view.putInt(id,rank(p,style));
            view.putInt(id+"_awake",awakened(p,style));
            if (rank(p,style)==0) view.putString(id+"_hint",NeoForge.EVENT_BUS.post(new Hint(p,style)).key);
            var task=mission(p,style);
            if (task==null) continue;
            view.putString(id+"_task",task.key);
            view.putInt(id+"_goal",task.goal);
            view.putInt(id+"_count",progress(data(p),style,task));
        }
        PacketDistributor.sendToPlayer(p,new Snapshot(view));
    }

    private record Snapshot(CompoundTag data) implements CustomPacketPayload {
        static final Type<Snapshot> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID,"mastery"));
        static final StreamCodec<RegistryFriendlyByteBuf,Snapshot> CODEC=StreamCodec.of(
                (buf,s)->buf.writeNbt(s.data),buf->new Snapshot(buf.readNbt()));
        public Type<Snapshot> type() { return TYPE; }
    }
}
