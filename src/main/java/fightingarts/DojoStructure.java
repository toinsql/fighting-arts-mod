package fightingarts;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Puts a dojo in the world where the ground is dry and even enough. */
public final class DojoStructure extends Structure {
    public static final MapCodec<DojoStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
            Codec.STRING.fieldOf("style").forGetter(s -> s.style)).apply(i, DojoStructure::new));
    private final String style;

    public DojoStructure(StructureSettings settings, String style) {
        super(settings);
        this.style = style;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ(), sea = c.chunkGenerator().getSeaLevel();
        int sum = 0, min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, n = 0;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            int h = c.chunkGenerator().getFirstOccupiedHeight(x + i * 28, z - 8 + k * 32, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
            if (h < sea - 1) return Optional.empty();
            sum += h;
            min = Math.min(min, h);
            max = Math.max(max, h);
            n++;
        }
        if (max - min > 20) return Optional.empty();
        BlockPos o = new BlockPos(x, Math.max(sea + 2, sum / n + 2), z);
        long seed = c.random().nextLong();
        return Optional.of(new GenerationStub(o, b -> b.addPiece(new Piece(style, seed, o))));
    }

    @Override public StructureType<?> type() { return MasterContent.DOJO.get(); }

    public static final class Piece extends StructurePiece {
        private final String style;
        private final long seed;
        private final BlockPos origin;
        private Dojo dojo;

        Piece(String style, long seed, BlockPos o) {
            super(MasterContent.DOJO_PIECE.get(), 0, Dojo.box(o));
            this.style = style;
            this.seed = seed;
            origin = o;
        }

        public Piece(CompoundTag t) {
            super(MasterContent.DOJO_PIECE.get(), t);
            style = t.getString("Style");
            seed = t.getLong("Seed");
            origin = BlockPos.of(t.getLong("Origin"));
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext c, CompoundTag t) {
            t.putString("Style", style);
            t.putLong("Seed", seed);
            t.putLong("Origin", origin.asLong());
        }

        @Override
        public void postProcess(WorldGenLevel w, StructureManager m, ChunkGenerator g, RandomSource r, BoundingBox box, ChunkPos c, BlockPos p) {
            StyleId id = Masters.style(style);
            if (id == null) return;
            Dojo d;
            synchronized (this) {
                if (dojo == null) dojo = Dojo.of(id, seed);
                d = dojo;
            }
            // Open to all heights, so that the foundation reaches the ground.
            BoundingBox tall = new BoundingBox(box.minX(), w.getMinBuildHeight(), box.minZ(), box.maxX(), w.getMaxBuildHeight(), box.maxZ());
            d.write(w, origin, tall);
            d.inhabit(w, id, origin, tall);
        }
    }
}
