package fightingarts;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Bodies, items and the place of the masters. One set serves every style. */
public final class MasterContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, FightingArts.MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, FightingArts.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, FightingArts.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<StyleMaster>> MASTER = ENTITIES.register("style_master", () ->
            EntityType.Builder.of(StyleMaster::new, MobCategory.MISC).sized(.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10).build("style_master"));
    public static final DeferredHolder<EntityType<?>, EntityType<StyleDisciple>> DISCIPLE = ENTITIES.register("style_disciple", () ->
            EntityType.Builder.of(StyleDisciple::new, MobCategory.MISC).sized(.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8).build("style_disciple"));
    public static final DeferredHolder<EntityType<?>, EntityType<StyleBoss>> BOSS = ENTITIES.register("style_boss", () ->
            EntityType.Builder.of(StyleBoss::new, MobCategory.MISC).sized(.6f, 1.8f).eyeHeight(1.62f).fireImmune().clientTrackingRange(12).updateInterval(1).build("style_boss"));
    public static final DeferredHolder<EntityType<?>, EntityType<TrainingDummy>> DUMMY = ENTITIES.register("training_dummy", () ->
            EntityType.Builder.of(TrainingDummy::new, MobCategory.MISC).sized(.75f, 1.95f).eyeHeight(1.6f).clientTrackingRange(8).build("training_dummy"));

    public static final DeferredItem<Item> DUMMY_ITEM = ITEMS.register("training_dummy", () -> new TrainingDummy.Placer(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> LETTER = ITEMS.register("master_letter", () -> new MasterLetter(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<StructureType<?>, StructureType<DojoStructure>> DOJO = STRUCTURES.register("dojo", () -> () -> DojoStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> DOJO_PIECE = PIECES.register("dojo", () -> (StructurePieceType.ContextlessType) DojoStructure.Piece::new);

    private MasterContent() {}

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        STRUCTURES.register(bus);
        PIECES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(MASTER.get(), StyleDisciple.attributes().build());
            e.put(DISCIPLE.get(), StyleDisciple.attributes().build());
            e.put(BOSS.get(), StyleBoss.attributes().build());
            e.put(DUMMY.get(), TrainingDummy.attributes().build());
        });
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() != CreativeModeTabs.COMBAT) return;
            e.accept(DUMMY_ITEM.get());
            e.accept(LETTER.get());
        });
    }
}
