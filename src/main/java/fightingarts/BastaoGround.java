package fightingarts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * De que e feito o chao. A Crosta tem a cara do bloco pisado e cada familia pesa de um jeito. As obras da tecla 6 usam so
 * blocos comuns da mesma familia, para ninguem ganhar material caro com elas.
 */
public enum BastaoGround {
    /** Joga mais alto e segura mais. */ STONE(Blocks.STONE, Blocks.STONE_STAIRS, Blocks.STONE, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE),
    /** Cura o lutador e os aliados. */ SOIL(Blocks.DIRT, Blocks.MUD_BRICK_STAIRS, Blocks.PACKED_MUD, Blocks.COARSE_DIRT, Blocks.DIRT, Blocks.PACKED_MUD, Blocks.ROOTED_DIRT),
    /** Entra no olho: cega. */ SAND(Blocks.SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE),
    /** Gela: muito lento. */ ICE(Blocks.PACKED_ICE, Blocks.DIORITE_STAIRS, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.DIORITE),
    /** Navio e floresta: devolve energia. */ WOOD(Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS, Blocks.STRIPPED_OAK_WOOD, Blocks.SPRUCE_PLANKS),
    /** Nether: queima. */ FIRE(Blocks.NETHERRACK, Blocks.NETHER_BRICK_STAIRS, Blocks.BLACKSTONE, Blocks.NETHERRACK, Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, Blocks.NETHERRACK),
    /** Fundo do mundo: o mesmo que pedra, mais escuro. */ DEEP(Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE);

    private final Block face, stairs;
    private final Block[] palette;

    BastaoGround(Block face, Block stairs, Block... palette) {
        this.face = face;
        this.stairs = stairs;
        this.palette = palette;
    }

    public static BastaoGround of(BlockState s) {
        if (s.is(BlockTags.ICE) || s.is(BlockTags.SNOW)) return ICE;
        if (s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.SMOOTH_SANDSTONE) || s.is(Blocks.CUT_SANDSTONE)
                || s.is(Blocks.SOUL_SAND) || s.is(Blocks.SOUL_SOIL)) return SAND;
        if (s.is(Blocks.NETHERRACK) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.NYLIUM) || s.is(Blocks.BLACKSTONE) || s.is(Blocks.BASALT) || s.is(Blocks.SMOOTH_BASALT)) return FIRE;
        if (s.is(Blocks.TUFF) || BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("deepslate")) return DEEP;
        if (s.is(BlockTags.MINEABLE_WITH_SHOVEL)) return SOIL;
        if (s.is(BlockTags.MINEABLE_WITH_AXE) || s.is(BlockTags.WOOL)) return WOOD;
        return STONE;
    }

    /** O bloco que aparece nos desenhos: o do chao, ou o da familia quando ele nao e um cubo simples. */
    static BlockState look(BlockGetter level, BlockPos pos, BlockState s) {
        return s.hasBlockEntity() || !s.isCollisionShapeFullBlock(level, pos) || !s.canOcclude() ? of(s).face.defaultBlockState() : s;
    }

    /** O chao debaixo de um ponto, ja pronto para desenhar. No ar e na agua vale pedra. */
    static BlockState under(Level level, Vec3 at) {
        for (int i = 0; i < 4; i++) {
            BlockPos pos = BlockPos.containing(at.x, at.y - .05 - i, at.z);
            BlockState s = level.getBlockState(pos);
            if (!s.isAir() && s.getFluidState().isEmpty() && !s.getCollisionShape(level, pos).isEmpty()) return look(level, pos, s);
        }
        return Blocks.STONE.defaultBlockState();
    }

    static int id(BlockState s) { return Block.getId(s); }

    /** Um bloco da obra, sempre o mesmo para o mesmo lugar. */
    BlockState brick(BlockPos pos) { return palette[Math.floorMod(pos.getX() * 31 + pos.getY() * 17 + pos.getZ() * 13 + (pos.getX() ^ pos.getZ()), palette.length)].defaultBlockState(); }

    BlockState step(Direction up) { return stairs.defaultBlockState().setValue(StairBlock.FACING, up); }
}
