package fightingarts;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Flowery.*;

/**
 * O que o Flowery planta e luta sozinho: bambuzal, espinheiro, cipo, amigos e copias. Cada coisa destas e um Plot com relogio
 * proprio, entao o dono fica livre para emendar outra skill. Serve tambem para as criaturas.
 */
public final class FloweryGarden {
    private static final List<Plot> PLOTS = new ArrayList<>();

    private FloweryGarden() {}

    /** Uma coisa plantada. times = quanto ela vale a mais quando saiu Omega. */
    private abstract static class Plot {
        final LivingEntity owner;
        final String id;
        final boolean awake;
        final double times;
        final long start;
        final int life;
        final Set<UUID> done = new HashSet<>();
        /** Quantos golpes dela ja devolveram energia ao dono. */
        final int[] repaid = new int[1];
        LivingEntity mark;
        Vec3 spot;

        Plot(LivingEntity owner, String id, boolean awake, double times, int life) {
            this.owner = owner;
            this.id = id;
            this.awake = awake;
            this.times = times;
            this.life = life;
            start = owner.level().getGameTime();
        }

        abstract void grow(int age);

        boolean strike(LivingEntity e, double power) { return FloweryGarden.strike(owner, e, power * times, id, repaid); }

        /** O alvo, ou o lugar em que ele estava. Se morreu, quem estiver mais perto assume. */
        Vec3 chest(double reach) {
            if (!foe(owner, mark)) {
                mark = null;
                double best = reach;
                for (var e : PaperProps.around(owner, owner.position(), reach)) {
                    double far = e.distanceTo(owner);
                    if (far < best) { best = far; mark = e; }
                }
            }
            return mark == null ? spot : (spot = mark.getBoundingBox().getCenter());
        }
    }

    // ---------------------------------------------------------------- ferramentas
    static void fx(LivingEntity owner, Effect kind, int ticks, boolean awake, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(owner, new Fx(kind, owner.getId(), owner.level().getGameTime(), ticks, awake, n, from, to));
    }

    static void sound(LivingEntity owner, Vec3 at, SoundEvent sound, float volume, float pitch) { PaperProps.sound(owner, at, sound, volume, pitch); }

    static boolean foe(LivingEntity owner, LivingEntity e) { return PaperProps.foe(owner, e); }

    private static void stun(LivingEntity owner, LivingEntity e, int ticks) {
        if (Bodies.unshaken(e)) return;
        if (owner instanceof ServerPlayer p) FlowerySkills.stun(p, e, ticks);
        else SantoryuSkills.stunWithMomentum(e, ticks);
    }

    static boolean strike(LivingEntity owner, LivingEntity e, double times, String id, int[] repaid) {
        if (owner instanceof ServerPlayer p) return FlowerySkills.hit(p, e, times, id, repaid);
        int old = e.invulnerableTime;
        e.invulnerableTime = 0;
        if (Bodies.hurt(e, owner.damageSources().mobAttack(owner), (float) (times * 4 * MobStyles.DAMAGE.get()))) return true;
        e.invulnerableTime = old;
        return false;
    }

    /** Quem esta perto de um ponto no ar. */
    private static List<LivingEntity> near(LivingEntity owner, Vec3 at, double radius) {
        return owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> foe(owner, e)
                && e.getBoundingBox().distanceToSqr(at) <= radius * radius && PaperProps.open(owner, owner.getEyePosition(), e));
    }

    private static Vec3 side(Vec3 look) { return new Vec3(-look.z, 0, look.x); }

    static float yaw(Vec3 look) { return (float) Math.toDegrees(Math.atan2(-look.x, look.z)); }

    private static void gather(LivingEntity e, Vec3 to) {
        if (Bodies.unshaken(e)) return;
        e.setDeltaMovement(Vec3.ZERO);
        Vec3 way = to.subtract(e.position()).multiply(1, 0, 1);
        PaperProps.shove(e, way.scale(Math.min(.2, .5 / Math.max(.1, way.length()))).add(0, .06, 0));
    }

    // ---------------------------------------------------------------- 2: bambuzal
    /** Fileiras de bambu branco. Uma coluna e azul, e so a Jarona quebra ela. */
    private static final class Grove extends Plot {
        final Vec3 base, look;
        final int blue;
        boolean broken;

        Grove(LivingEntity owner, Vec3 base, Vec3 look, boolean awake, double times, int blue) {
            super(owner, "2", awake, times, BAMBOO_TICKS);
            this.base = base;
            this.look = look;
            this.blue = blue;
        }

        @Override void grow(int age) {
            if (age == 0) fx(owner, Effect.BAMBOO, life, awake, blue, base, new Vec3(yaw(look), 0, 0));
            for (int row = 0; row < BAMBOO_ROWS; row++) {
                if (age != row * BAMBOO_STEP) continue;
                Vec3 middle = base.add(look.scale(BAMBOO_FAR + row * BAMBOO_GAP));
                sound(owner, middle, SoundEvents.BAMBOO_PLACE, 1, .8f + row * .12f);
                sound(owner, middle, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), .7f, .9f + row * .14f);
                for (var e : PaperProps.around(owner, middle, 3.4)) {
                    Vec3 off = e.position().subtract(middle);
                    if (Math.abs(off.dot(look)) > BAMBOO_GAP * .75 + e.getBbWidth() / 2 || Math.abs(off.dot(side(look))) > BAMBOO_SPREAD * 2.5 + e.getBbWidth() / 2 || !done.add(e.getUUID())) continue;
                    if (!strike(e, BAMBOO_POWER[awake ? 1 : 0])) continue;
                    e.setDeltaMovement(0, 0, 0);
                    PaperProps.shove(e, new Vec3(0, .46, 0));
                    stun(owner, e, 14);
                }
            }
            // Quem fica no meio do bambu anda devagar.
            if (age > 12 && age % 10 == 0 && !broken) for (var e : PaperProps.around(owner, base.add(look.scale(BAMBOO_FAR + 3)), 4))
                if (Math.abs(e.position().subtract(base).dot(side(look))) < BAMBOO_SPREAD * 2.6) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 1, false, false, true));
        }

        Vec3 stalk(int row) { return base.add(look.scale(BAMBOO_FAR + row * BAMBOO_GAP)).add(side(look).scale((blue - 2) * BAMBOO_SPREAD)); }

        /** O pe passou pelo azul. */
        boolean touched(Vec3 at, long now) {
            if (broken) return false;
            for (int row = 0; row < BAMBOO_ROWS; row++)
                if (now - start >= row * BAMBOO_STEP && stalk(row).subtract(at).horizontalDistance() < 1.35 && Math.abs(stalk(row).y - at.y) < 3) return true;
            return false;
        }
    }

    static void bamboo(LivingEntity owner, Vec3 look, LivingEntity mark, boolean awake, double times) {
        int blue = 1 + owner.getRandom().nextInt(3);
        // A brecha fica onde o alvo esta, para a Jarona passar por ela.
        Vec3 flat = look.multiply(1, 0, 1).normalize(), base = owner.position();
        if (mark != null) {
            flat = mark.position().subtract(base).multiply(1, 0, 1).normalize();
            blue = 2;
        }
        PLOTS.add(new Grove(owner, base, flat, awake, times, blue));
        if (!awake) return;
        // Desperto: outro bambuzal vem do outro lado e fecha no alvo.
        double far = mark == null ? 8 : Math.clamp(mark.position().subtract(base).horizontalDistance(), 2.5, 14);
        Vec3 over = PaperProps.floor(owner, base.add(flat.scale(far + BAMBOO_FAR + 2 * BAMBOO_GAP)));
        if (over != null) PLOTS.add(new Grove(owner, over, flat.scale(-1), true, times, blue));
    }

    /** A Jarona passou por at. Quebra o azul, machuca quem esta encostado e devolve energia. @return quebrou */
    static boolean pass(LivingEntity owner, Vec3 at) {
        boolean any = false;
        long now = owner.level().getGameTime();
        for (var plot : List.copyOf(PLOTS)) {
            if (!(plot instanceof Grove grove) || grove.owner != owner || !grove.touched(at, now)) continue;
            grove.broken = any = true;
            PLOTS.remove(grove);
            fx(owner, Effect.BLUE, 26, grove.awake, grove.blue, grove.base, new Vec3(yaw(grove.look), 0, 0));
            sound(owner, at, SoundEvents.GLASS_BREAK, 1, 1.2f);
            sound(owner, at, SoundEvents.BAMBOO_BREAK, 1.2f, .7f);
            var hit = new HashSet<UUID>();
            for (int row = 0; row < BAMBOO_ROWS; row++) for (var e : PaperProps.around(owner, grove.stalk(row), 1.7)) if (hit.add(e.getUUID())) grove.strike(e, BLUE_POWER);
        }
        return any;
    }

    static boolean planted(LivingEntity owner) {
        for (var plot : PLOTS) if (plot instanceof Grove && plot.owner == owner) return true;
        return false;
    }

    // ---------------------------------------------------------------- 3: espinheiro
    /** Nasce atras do alvo e vem empurrando todo mundo ate o dono. */
    private static final class Hedge extends Plot {
        final Vec3 from, to, look;

        Hedge(LivingEntity owner, Vec3 from, Vec3 to, Vec3 look, double times) {
            super(owner, "3", false, times, THORNS_RUN + 4);
            this.from = from;
            this.to = to;
            this.look = look;
        }

        @Override void grow(int age) {
            if (age == 0) {
                fx(owner, Effect.THORNS, THORNS_TICKS, false, 0, from, to);
                sound(owner, from, SoundEvents.SWEET_BERRY_BUSH_PLACE, 1.4f, .6f);
                sound(owner, from, SoundEvents.ROOTED_DIRT_BREAK, 1.2f, .7f);
            }
            if (age > THORNS_RUN) return;
            double k = (double) age / THORNS_RUN;
            Vec3 wall = from.lerp(to, k * k * (3 - 2 * k)), step = to.subtract(from).scale(1.0 / THORNS_RUN);
            boolean end = age == THORNS_RUN;
            if (age % 3 == 1) sound(owner, wall, SoundEvents.SWEET_BERRY_BUSH_BREAK, 1, .6f + .05f * age);
            for (var e : PaperProps.around(owner, wall, THORNS_WIDE / 2 + 1)) {
                Vec3 off = e.position().subtract(wall);
                // look aponta do dono para a parede: negativo = ja esta do lado do dono.
                double deep = off.dot(look);
                if (Math.abs(off.dot(side(look))) > THORNS_WIDE / 2 + e.getBbWidth() / 2 || deep > 1.0 || deep < -1.9) continue;
                if (done.add(e.getUUID()) && strike(e, THORNS_POWER[0])) stun(owner, e, THORNS_RUN + 6);
                if (end) {
                    if (strike(e, THORNS_END)) { stun(owner, e, 14); e.setDeltaMovement(Vec3.ZERO); PaperProps.shove(e, new Vec3(0, .30, 0)); }
                } else if (!Bodies.unshaken(e)) {
                    // Fica sempre um passo na frente dos espinhos, e para na frente do dono em vez de passar por ele.
                    Vec3 run = step.add(look.scale((-.5 - deep) * .5));
                    e.setDeltaMovement(run.x, Math.max(-.1, e.getDeltaMovement().y), run.z);
                    e.hurtMarked = true;
                }
            }
        }
    }

    /** Desperto: o cipo sobe em espiral e leva todo mundo junto. */
    private static final class Vine extends Plot {
        Vine(LivingEntity owner, Vec3 middle, double times) {
            super(owner, "3", true, times, VINE_HITS * VINE_STEP + 6);
            spot = middle;
        }

        @Override void grow(int age) {
            if (age == 0) {
                fx(owner, Effect.VINE, VINE_TICKS, true, 0, spot, Vec3.ZERO);
                sound(owner, spot, SoundEvents.CAVE_VINES_PLACE, 1.4f, .6f);
                sound(owner, spot, SoundEvents.ROOTED_DIRT_BREAK, 1.4f, .6f);
            }
            boolean beat = age % VINE_STEP == 2 && age / VINE_STEP < VINE_HITS;
            if (beat) sound(owner, spot, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 1, .8f + .2f * (age / VINE_STEP));
            for (var e : PaperProps.around(owner, spot, VINE_RADIUS)) {
                if (beat && strike(e, VINE_POWER)) stun(owner, e, 12);
                if (Bodies.unshaken(e) || !done.contains(e.getUUID()) && !beat) continue;
                done.add(e.getUUID());
                // Gira em volta do meio enquanto sobe.
                Vec3 off = e.position().subtract(spot).multiply(1, 0, 1), turn = new Vec3(-off.z, 0, off.x).scale(.16);
                double lift = Math.clamp((spot.y + VINE_HIGH - e.getY()) * .16, 0, .34);
                e.setDeltaMovement(turn.x - off.x * .06, lift, turn.z - off.z * .06);
                e.fallDistance = 0;
                e.hurtMarked = true;
            }
        }
    }

    static void thorns(LivingEntity owner, Vec3 look, LivingEntity mark, boolean awake, double times) {
        Vec3 flat = mark == null ? look.multiply(1, 0, 1).normalize() : mark.position().subtract(owner.position()).multiply(1, 0, 1).normalize(), base = owner.position();
        double far = mark == null ? 7 : Math.min(THORNS_REACH, mark.position().subtract(base).horizontalDistance());
        if (awake) {
            Vec3 at = mark == null ? PaperProps.floor(owner, base.add(flat.scale(Math.min(far, 6)))) : PaperProps.floor(owner, mark.position());
            PLOTS.add(new Vine(owner, at == null ? base.add(flat.scale(2)) : at, times));
            return;
        }
        Vec3 from = null;
        for (double behind = THORNS_BEHIND; from == null && behind > -far + 1.5; behind -= .8) from = PaperProps.floor(owner, base.add(flat.scale(far + behind)));
        if (from == null) from = base.add(flat.scale(THORNS_NEAR + .5));
        PLOTS.add(new Hedge(owner, from, base.add(flat.scale(THORNS_NEAR)), flat, times));
    }

    // ---------------------------------------------------------------- 5: amigos
    /** Seis flores coloridas, cada uma com o jeito dela de atacar. */
    private static final class Band extends Plot {
        final Vec3 look;

        Band(LivingEntity owner, LivingEntity mark, Vec3 look, double times) {
            super(owner, "5", true, times, FRIENDS_TICKS);
            this.mark = mark;
            this.look = look;
            spot = mark == null ? owner.position().add(look.scale(6)).add(0, 1, 0) : mark.getBoundingBox().getCenter();
        }

        /** Onde a flor n fica quando ataca: em volta do alvo, do lado do dono. */
        private Vec3 stand(int n, Vec3 at) {
            Vec3 back = owner.position().subtract(at).multiply(1, 0, 1);
            back = back.lengthSqr() < .01 ? look.scale(-1) : back.normalize();
            double turn = Math.toRadians(new double[]{-60, 48, 0, -35, 62, 180}[n]), c = Math.cos(turn), s = Math.sin(turn);
            return at.add(new Vec3(back.x * c - back.z * s, 0, back.x * s + back.z * c).scale(n == 2 ? 1.7 : n == 5 ? .1 : 3.6)).add(0, n == 3 ? 1.5 : n == 5 ? 1.6 : .7, 0);
        }

        @Override void grow(int age) {
            if (age == 0) fx(owner, Effect.FRIENDS, FRIENDS_TICKS, true, 0, owner.position(), new Vec3(yaw(look), 0, 0));
            for (int n = 0; n < FRIEND_AT.length; n++) {
                int t = age - FRIEND_AT[n];
                if (t == -6) {
                    Vec3 at = chest(FRIENDS_REACH);
                    Vec3 ground = n == 3 ? PaperProps.floor(owner, at) : null;
                    fx(owner, Effect.ACT, 26, true, n, stand(n, at), ground == null ? at : ground.add(0, 1, 0));
                }
                if (t < 0 || t > 6) continue;
                Vec3 at = chest(FRIENDS_REACH);
                switch (n) {
                    // 0: as palavras caem uma atras da outra.
                    case 0 -> { if (t == 0) blow(at, 1.9, WORD_POWER, 12, Vec3.ZERO, SoundEvents.BOOK_PUT, .8f); }
                    case 1 -> { if (t % 2 == 0 && t < 6) blow(at, 1.3, KNIFE_POWER, t == 0 ? 10 : 0, Vec3.ZERO, SoundEvents.TRIDENT_HIT, 1.3f + .1f * t); }
                    case 2 -> {
                        if (t == 0 || t == 3) blow(at, 1.7, GLOVE_POWER, 10, Vec3.ZERO, SoundEvents.PLAYER_ATTACK_STRONG, 1);
                        if (t == 6) blow(at, 1.9, UPPERCUT_POWER, 14, new Vec3(0, .58, 0), SoundEvents.PLAYER_ATTACK_KNOCKBACK, .8f);
                    }
                    case 3 -> { if (t == 0) blow(at.add(0, -.4, 0), FIRE_RADIUS, FIRE_POWER, 12, Vec3.ZERO, SoundEvents.FIRECHARGE_USE, 1.1f); }
                    case 4 -> { if (t == 0) blow(at, 1.5, SHOT_POWER, 10, Vec3.ZERO, SoundEvents.CROSSBOW_SHOOT, .8f); }
                    default -> { if (t == 3) blow(at, WINGS_RADIUS, WINGS_POWER, 14, new Vec3(0, .34, 0), SoundEvents.AMETHYST_BLOCK_BREAK, .8f); }
                }
            }
        }

        private void blow(Vec3 at, double radius, double power, int stun, Vec3 push, SoundEvent noise, float pitch) {
            sound(owner, at, noise, 1, pitch);
            for (var e : near(owner, at, radius)) {
                if (!strike(e, power)) continue;
                if (push == Vec3.ZERO) gather(e, at.add(0, -e.getBbHeight() / 2, 0));
                else PaperProps.shove(e, push);
                if (stun > 0) stun(owner, e, stun);
            }
        }
    }

    static void friends(LivingEntity owner, Vec3 look, LivingEntity mark, double times) { PLOTS.add(new Band(owner, mark, look.multiply(1, 0, 1).normalize(), times)); }

    // ---------------------------------------------------------------- 6: quatro copias
    private static final class Copies extends Plot {
        final Vec3 look;
        Vec3 last, way;

        Copies(LivingEntity owner, LivingEntity mark, Vec3 look, double times) {
            super(owner, "6", true, times, COPIES_TICKS);
            this.mark = mark;
            this.look = look;
            way = look;
            spot = mark == null ? owner.position().add(look.scale(7)).add(0, 1, 0) : mark.getBoundingBox().getCenter();
        }

        @Override void grow(int age) {
            if (age == 0) {
                fx(owner, Effect.COPIES, COPIES_TICKS, true, 0, owner.position(), new Vec3(yaw(look), 0, 0));
                sound(owner, owner.position(), SoundEvents.ENDER_EYE_DEATH, 1, 1.3f);
            }
            for (int n = 0; n < COPY_AT.length; n++) {
                if (age == COPY_AT[n] - COPY_RUN) {
                    Vec3 at = chest(14), from = corner(owner.position(), look, n).add(0, 1, 0);
                    way = at.subtract(from);
                    way = way.lengthSqr() < .01 ? look : way.normalize();
                    last = from;
                    fx(owner, Effect.COPY, COPY_RUN + 12, true, n, from, at);
                    sound(owner, from, SoundEvents.BREEZE_SHOOT, .8f, 1 + .12f * n);
                }
                if (age != COPY_AT[n]) continue;
                Vec3 at = chest(14);
                sound(owner, at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 1 + .12f * n);
                for (var e : near(owner, at, 1.9)) if (strike(e, COPY_POWER)) { gather(e, e.position()); stun(owner, e, 12); }
            }
            if (age != FAN_AT) return;
            // A ultima copia para do outro lado e abre um leque de petalas de volta.
            Vec3 flat = way.multiply(1, 0, 1).normalize(), from = spot.add(flat.scale(2.6)), back = flat.scale(-1);
            fx(owner, Effect.FAN, 20, true, 0, from, back);
            sound(owner, from, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, .7f);
            sound(owner, from, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 1.4f);
            for (var e : near(owner, from.add(back.scale(FAN_FAR / 2)), FAN_FAR / 2 + 1)) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(from).multiply(1, 0, 1);
                if (to.length() > 1.5 && to.normalize().dot(back) < .70 || !strike(e, FAN_POWER)) continue;
                PaperProps.shove(e, back.scale(.6).add(0, .34, 0));
                stun(owner, e, 14);
            }
        }
    }

    /** O canto de cada copia quando elas param de girar: dois na frente, dois atras. O desenho usa o mesmo. */
    public static Vec3 corner(Vec3 feet, Vec3 look, int n) {
        Vec3 side = side(look);
        return feet.add(side.scale((n % 2 == 0 ? -1 : 1) * (n < 2 ? 2.3 : 1.7))).add(look.scale(n < 2 ? .9 : -1.5));
    }

    static void copies(LivingEntity owner, Vec3 look, LivingEntity mark, double times) { PLOTS.add(new Copies(owner, mark, look.multiply(1, 0, 1).normalize(), times)); }

    // ---------------------------------------------------------------- relogio
    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (PLOTS.isEmpty()) return;
        for (var plot : List.copyOf(PLOTS)) {
            long age = plot.owner.level().getGameTime() - plot.start;
            if (plot.owner.isRemoved() || !plot.owner.isAlive() || age >= plot.life) PLOTS.remove(plot);
            else plot.grow((int) age);
        }
    }

    /** O estilo saiu, ou o lutador morreu. */
    static void dismiss(LivingEntity owner) { PLOTS.removeIf(plot -> plot.owner == owner); }
}
