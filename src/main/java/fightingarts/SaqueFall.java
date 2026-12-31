package fightingarts;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Como um pedaco cortado cai. A conta e a mesma no servidor e em cada cliente: ele sobe um palmo, fica pendurado ate o clique
 * da bainha, escorrega pelo corte, tomba e chega ao chao no tick land.
 *
 * @param start  tick em que ele se soltou
 * @param pivot  lugar em volta do qual ele tomba
 * @param lift   quanto ele sobe quando se solta
 * @param slide  para onde ele escorrega, com o tamanho do caminho
 * @param free   ticks ate o clique
 * @param land   ticks da queda, depois do clique
 * @param turn   quanto ele tomba, em radianos
 */
public record SaqueFall(long start, Vec3 pivot, Vec3 lift, Vec3 slide, int free, int land, double drop, double turn) {
    void write(RegistryFriendlyByteBuf b) {
        b.writeLong(start);
        b.writeVec3(pivot);
        b.writeVec3(lift);
        b.writeVec3(slide);
        b.writeVarInt(free);
        b.writeVarInt(land);
        b.writeFloat((float) drop);
        b.writeFloat((float) turn);
    }

    static SaqueFall read(RegistryFriendlyByteBuf b) {
        return new SaqueFall(b.readLong(), b.readVec3(), b.readVec3(), b.readVec3(), b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat());
    }

    public int end() { return free + land; }

    private static double back(double k) {
        double u = Mth.clamp(k, 0, 1) - 1;
        return 1 + 2.7 * u * u * u + 1.7 * u * u;
    }

    /** Quanto o pedaco ja caiu, de 0 a 1. */
    public double progress(double t) { return Mth.clamp((t - free) / land, 0, 1); }

    public Quaterniond rotation(double t) {
        double u = progress(t);
        Vec3 way = slide.horizontalDistanceSqr() < 1e-8 ? new Vec3(1, 0, 0) : new Vec3(slide.x, 0, slide.z).normalize();
        // O topo tomba para o lado em que ele escorrega.
        return new Quaterniond().rotateAxis(turn * Math.pow(u, 1.8), way.z, 0, -way.x);
    }

    public Vec3 offset(double t) {
        double u = progress(t);
        Vec3 at = lift.scale(back(t / 8) * (1 - u * .4)).add(slide.scale(Math.pow(u, 1.45))).add(0, -drop * u * u, 0);
        // Pendurado ele treme de leve, e mais forte na hora de soltar.
        double shake = t < free ? .012 + .035 * Math.pow(Mth.clamp(t / Math.max(1, free), 0, 1), 6) : .03 * (1 - u);
        return at.add(Math.sin(t * 2.9) * shake, 0, Math.cos(t * 2.3) * shake);
    }

    public Vec3 move(Vec3 point, double t) {
        var v = rotation(t).transform(new Vector3d(point.x - pivot.x, point.y - pivot.y, point.z - pivot.z));
        return pivot.add(v.x, v.y, v.z).add(offset(t));
    }
}
