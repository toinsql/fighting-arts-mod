package fightingarts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import static fightingarts.MasterStage.*;

/** The dojo as the world itself builds it, in an ordinary world. */
final class MasterWorldCheck {
    private static BlockPos at;
    private static Vec3 middle;

    static void install() { MasterStage.install("MasterWorldCheck", MasterWorldCheck::script); }

    private static void photo(String name, double x, double y, double z) {
        step(name, () -> { MC.options.hideGui = true; Qa.look(middle.add(x, y, z), middle.add(0, 3, -6)); }, new java.util.function.BooleanSupplier() {
            int age;
            public boolean getAsBoolean() { if (++age == 60) Qa.photo(name); return age > 62 && Qa.recorded(); }
        }, 900);
    }

    private static void script() {
        run("find", () -> me(p -> {
            var level = p.serverLevel();
            var key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("fightingarts", "dojo_" + STYLE.id()));
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                    HolderSet.direct(level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(key)), p.blockPosition(), 60, false);
            check(found != null, "the world has a dojo");
            at = found.getFirst();
            System.out.println("FA-MASTER dojo at " + at + ", " + (int) Math.sqrt(at.distSqr(p.blockPosition().atY(at.getY()))) + " blocks away");
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(level, at.getX() + 8, 140, at.getZ() + 8, 180, 60);
            MC.execute(() -> MC.options.renderDistance().set(8));
        }));
        step("inhabited", () -> {}, () -> ask(p -> p.serverLevel().getEntitiesOfClass(StyleMaster.class, p.getBoundingBox().inflate(70, 200, 70)).stream().filter(m -> m.swept).count() == 1
                && p.serverLevel().getEntitiesOfClass(TrainingDummy.class, p.getBoundingBox().inflate(70, 200, 70)).size() == 5), 2400);
        run("ground", () -> me(p -> {
            StyleMaster m = p.serverLevel().getEntitiesOfClass(StyleMaster.class, p.getBoundingBox().inflate(70, 200, 70)).getFirst();
            check(m.arena != null, "the master knows the arena");
            middle = Vec3.atBottomCenterOf(m.arena);
            check(!m.isInWall(), "the master stands free");
            var level = p.serverLevel();
            for (int x = -17; x <= 17; x++) for (int z = -17; z <= 17; z++) if (x * x + z * z < 17 * 17) {
                var o = m.arena.offset(x, 0, z);
                check(level.getBlockState(o.below()).isCollisionShapeFullBlock(level, o.below()), "floor at " + o + " " + level.getBlockState(o.below()));
                for (int y = 0; y < 6; y++) check(level.getBlockState(o.above(y)).getCollisionShape(level, o.above(y)).isEmpty(), "room at " + o.above(y) + " " + level.getBlockState(o.above(y)));
            }
            p.teleportTo(level, middle.x, middle.y + 24, middle.z, 180, 60);
        }));
        pause(60);
        photo("mundo_1", 46, 26, 48);
        photo("mundo_2", -40, 14, 44);
        photo("mundo_3", 10, 5, 54);
        photo("mundo_5", 7, 4, 42);
        photo("mundo_4", -46, 30, -52);
        run("letter", () -> me(p -> check(DojoBook.nearest(p.serverLevel(), STYLE, p.blockPosition()) != null, "the letter finds it")));
    }
}
