package fightingarts;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * Navios do Sable, sem precisar dele para compilar nem para rodar. Os blocos de um navio moram num terreno proprio do mesmo
 * mundo, entao o corte e levado para la. O aviso ao Toin's Sable Seas e o mesmo de um tiro de canhao: uma explosao que diz quais
 * blocos vao sumir. E ele que comeca a batalha e guarda o que pode ser reconstruido.
 */
final class SaqueShips {
    private static boolean tried;
    private static Object helper;
    private static Method intersecting, containing, pose, inward, outward;
    private static java.lang.reflect.Constructor<?> box;

    static String log = "";

    private SaqueShips() {}

    /** @param in leva um ponto do mundo para o terreno do navio e @param out traz de volta */
    record Ship(Object body, UnaryOperator<Vec3> in, UnaryOperator<Vec3> out) {}

    private static boolean ready() {
        if (tried) return helper != null;
        tried = true;
        if (!ModList.get().isLoaded("sable")) return false;
        try {
            var bounds = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3dc");
            var body = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
            var place = Class.forName("dev.ryanhcode.sable.companion.math.Pose3dc");
            Object found = Class.forName("dev.ryanhcode.sable.Sable").getField("HELPER").get(null);
            box = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3d").getConstructor(AABB.class);
            intersecting = found.getClass().getMethod("getAllIntersecting", Level.class, bounds);
            containing = found.getClass().getMethod("getContaining", Level.class, Vec3i.class);
            pose = body.getMethod("logicalPose");
            inward = place.getMethod("transformPositionInverse", Vec3.class);
            outward = place.getMethod("transformPosition", Vec3.class);
            helper = found;
        } catch (ReflectiveOperationException | LinkageError error) {
            com.mojang.logging.LogUtils.getLogger().warn("Ships are left alone by the cut: this version of Sable is unknown", error);
        }
        return helper != null;
    }

    static List<Ship> touching(ServerLevel level, AABB area) {
        var ships = new ArrayList<Ship>();
        if (!SaqueConfig.ships() || !ready()) return ships;
        try {
            for (Object body : (Iterable<?>) intersecting.invoke(helper, level, box.newInstance(area))) {
                Object place = pose.invoke(body);
                ships.add(new Ship(body, v -> turn(inward, place, v), v -> turn(outward, place, v)));
            }
        } catch (ReflectiveOperationException error) {
            com.mojang.logging.LogUtils.getLogger().warn("The cut could not reach the ships", error);
        }
        return ships;
    }

    private static Vec3 turn(Method way, Object place, Vec3 at) {
        try {
            return (Vec3) way.invoke(place, at);
        } catch (ReflectiveOperationException error) {
            return at;
        }
    }

    static boolean owns(ServerLevel level, Ship ship, BlockPos pos) {
        try {
            return containing.invoke(helper, level, pos) == ship.body;
        } catch (ReflectiveOperationException error) {
            return false;
        }
    }

    /** O que o Sable Seas sabe reconstruir. Mastros, velas, lemes, canhoes e baus ficam inteiros. */
    static boolean mendable(BlockState s) {
        return !s.hasBlockEntity() && (s.is(BlockTags.PLANKS) || s.is(BlockTags.LOGS) || s.is(Blocks.IRON_BLOCK));
    }

    /** Conta para todo mundo que estes blocos vao sumir. @return os que ninguem protegeu */
    static List<BlockPos> warn(ServerPlayer p, List<BlockPos> blocks) {
        if (blocks.isEmpty()) return blocks;
        Vec3 at = blocks.getFirst().getCenter();
        var blast = new Explosion(p.level(), p, at.x, at.y, at.z, 1, false, Explosion.BlockInteraction.DESTROY, new ArrayList<>(blocks));
        NeoForge.EVENT_BUS.post(new ExplosionEvent.Detonate(p.level(), blast, new ArrayList<>()));
        return blast.getToBlow();
    }
}
