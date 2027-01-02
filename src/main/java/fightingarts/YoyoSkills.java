package fightingarts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Yoyo.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end. O balanco e o voo sao a excecao: quem
 * move o corpo e a maquina do proprio jogador (YoyoClient), e aqui se confere e se bate em quem ele encontra.
 */
public final class YoyoSkills {
    private static final Map<ServerPlayer, YoyoSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_yoyo_";
    private static final ResourceLocation SADDLE = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "yoyo_griffin");
    private static int serial;

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int repaid, queued;
    private long queuedUntil;
    /** Quem este golpe ja acertou. */
    private final Set<UUID> done = new HashSet<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();
    private final List<Later> later = new ArrayList<>();

    /** O Giro em spunAt, se esta acao comecou na Ventania e quantas vezes ela ja encheu o Giro. */
    private double spin;
    private long spunAt;
    private boolean gale;
    private int fed;
    /** O botao do clique esta apertado. A tecla 1 foi solta. */
    private boolean holding, released;
    /** Onde o yo-yo esta quando dorme ou corre no chao, para onde ele corre, e quanto ele dormiu. */
    private Vec3 spot = Vec3.ZERO, aim = Vec3.ZERO;
    private int slept;
    /** Quem esta no laco ou nas garras do grifo, e o chefe que nao sai do lugar: ai quem vai ate ele e o jogador. */
    private final Set<LivingEntity> caught = new LinkedHashSet<>();
    private LivingEntity tow;
    private final List<Twister> twisters = new ArrayList<>();
    private final Map<UUID, Integer> plucked = new HashMap<>();

    private boolean sticks;
    private final List<Bar> bars = new ArrayList<>();
    private Bar held;
    private double length;
    private long hookAt;
    private Vec3 before = Vec3.ZERO;
    private final Map<UUID, Long> kicked = new HashMap<>();
    /** Esta queda nao machuca, ate ele pousar. */
    private boolean soft;
    private long aloft;

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    private record Later(long at, Runnable run) {}

    /** O tornado que a tecla 1 desperta solta: anda sozinho e leva junto quem encontra. */
    private static final class Twister {
        Vec3 at;
        final Vec3 way;
        int age;

        Twister(Vec3 at, Vec3 way) {
            this.at = at;
            this.way = way;
        }
    }

    private YoyoSkills() {}

    // ================================================================ O GIRO

    private double spin(ServerPlayer p) { return Yoyo.spin(spin, spunAt, p.level().getGameTime()); }

    /** Muda o Giro. Positivo enche, negativo tira. */
    private void feed(ServerPlayer p, double by) {
        double old = spin(p), next = Math.clamp(old + by, 0, SPIN_MAX);
        spin = next;
        spunAt = p.level().getGameTime();
        if (old < GALE && next >= GALE) {
            fx(p, Effect.GALE, 20, 0, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), CombatSounds.GALE_UP, 1, 1);
        }
    }

    // ================================================================ O CLIQUE

    /** Direita, esquerda, e um reto que acerta na ida e na volta. */
    private void blow(ServerPlayer p, int age, double power) {
        int hit = BLOW_AT[combo];
        if (age == 0) sound(p, p.position(), CombatSounds.YO_THROW, 1, combo == 3 ? .9f : .98f + combo * .05f);
        if (age == hit - 1) fx(p, Effect.SWING, 10, combo + (gale ? 4 : 0), Vec3.ZERO, Vec3.ZERO);
        double more = (1 + SPIN_BONUS * spin(p) / SPIN_MAX) * (awake ? AWAKE_BLOW : 1);
        if (age >= hit && age <= hit + BLOW_SWEEP) strike(p, (age - hit + 1.0) / (BLOW_SWEEP + 1), power * BLOW_POWER[combo] * more, SPIN_BLOW);
        if (combo == 3 && age == BACK_AT) {
            done.clear();
            fx(p, Effect.BACK, 8, 0, Vec3.ZERO, Vec3.ZERO);
            strike(p, 1, power * BACK_POWER * more, SPIN_BLOW);
        }
        if (age == (combo == 3 ? BACK_AT + 3 : hit + 4)) sound(p, p.position(), CombatSounds.YO_CATCH, .8f, 1);
        // Botao ainda apertado: ele fica girando la na ponta.
        if (holding && age >= hit + BLOW_SWEEP && age <= hit + BLOW_SWEEP + 3) nap(p);
    }

    private void strike(ServerPlayer p, double progress, double damage, double feed) {
        for (var e : BasicArea.reached(p, BasicArea.Blow.yoyo(combo, gale), progress, done)) {
            done.add(e.getUUID());
            if (hit(p, e, damage, "basic")) feed(p, feed);
        }
    }

    private void nap(ServerPlayer p) {
        long now = p.level().getGameTime();
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        spot = clip(p, eye, eye.add(look.scale(BLOW_REACH[1][gale ? 1 : 0]))).getLocation().subtract(look.scale(.3));
        boolean met = landed;
        become(p, SLEEP, SLEEP_TICKS + 1);
        landed = met;
        slept = 0;
        fx(p, Effect.NAP, SLEEP_TICKS, 0, Vec3.ZERO, Vec3.ZERO);
        last = now;
    }

    /** Dormindo: gira parado na ponta da linha, segue a mira devagar e moi quem estiver ali. */
    private void sleep(ServerPlayer p, int age, double power) {
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        double reach = BLOW_REACH[1][spin(p) >= GALE ? 1 : 0];
        Vec3 want = clip(p, eye, eye.add(look.scale(reach))).getLocation().subtract(look.scale(.3));
        spot = spot.lerp(want, .34);
        slept = age;
        place(p);
        if (age % 9 == 1) sound(p, spot, CombatSounds.YO_HUM, .9f, (float) (.9 + .35 * spin(p) / SPIN_MAX));
        if (age % SLEEP_EVERY == 0) {
            boolean any = false;
            for (var e : near(p, spot, SLEEP_RADIUS)) if (hit(p, e, power * SLEEP_POWER * (1 + SPIN_BONUS * spin(p) / SPIN_MAX), "basic")) {
                any = true;
                // A linha segura quem esta nela: sem isto o primeiro corte ja jogaria ele para fora.
                gather(e, spot);
                slow(e, 8, 1);
            }
            if (any) {
                fx(p, Effect.SPARK, 8, 0, spot, look);
                sound(p, spot, CombatSounds.YO_GRIND, .8f, 1 + age * .006f);
            }
            feed(p, any ? SPIN_SLEEP * 2 : SPIN_SLEEP);
            sync(p);
        }
        if (!holding || age >= SLEEP_TICKS) pull(p);
    }

    private void pull(ServerPlayer p) {
        boolean met = landed;
        become(p, RETURN, RETURN_TICKS);
        landed = met;
        done.clear();
        fx(p, Effect.BACK, 9, 1, spot, Vec3.ZERO);
        sound(p, p.position(), CombatSounds.YO_THROW, 1, 1.25f);
    }

    /** Volta com tudo: quem esta no caminho vem junto. */
    private void back(ServerPlayer p, int age, double power) {
        if (age == RETURN_AT) for (var e : line(p, p.getEyePosition().add(0, -.4, 0), spot, .8)) {
            if (!hit(p, e, power * (RETURN_POWER + RETURN_MORE * slept / SLEEP_TICKS) * (1 + SPIN_BONUS * spin(p) / SPIN_MAX), "basic")) continue;
            Vec3 way = p.position().subtract(e.position()).multiply(1, 0, 1);
            shove(e, way.scale(Math.min(.16, .7 / Math.max(.1, way.length()))).add(0, .16, 0));
            feed(p, SPIN_BLOW);
        }
        if (age == RETURN_TICKS - 2) sound(p, p.position(), CombatSounds.YO_CATCH, 1, .9f);
    }

    // ================================================================ AS SKILLS

    /** Tecla 1, segurando: a helice na frente bate em quem chega perto e devolve o que vier voando. Desperta: um tornado deitado. */
    private void shield(ServerPlayer p, int age, double power) {
        p.setSprinting(false);
        if (age == 0) fx(p, Effect.SPIN, SHIELD_TO + 6, 0, Vec3.ZERO, Vec3.ZERO);
        if (age % 10 == 1) sound(p, p.position(), CombatSounds.YO_WHIRL, 1, awake ? .86f : 1);
        if (age >= SHIELD_FROM) deflect(p, .15);
        if (age >= SHIELD_FROM && age <= SHIELD_TO && (age - SHIELD_FROM) % SHIELD_EVERY == 0) {
            Vec3 look = p.getLookAngle();
            for (var e : cone(p, awake ? CONE_REACH : SHIELD_REACH, awake ? .80 : .55)) {
                if (!hit(p, e, power * SHIELD_POWER[awake ? 1 : 0], "1")) continue;
                if (age == SHIELD_FROM) stun(p, e, 10, true);
                // Quem encosta fica preso nas pas. Desperto o vento ainda puxa quem esta longe.
                gather(e, p.position().add(look.multiply(1, 0, 1).normalize().scale(awake ? 3 : 2.6)));
            }
        }
        if (age < SHIELD_TO + 2 && !(released && age >= SHIELD_FROM + 4)) return;
        boolean met = landed;
        become(p, GUST, awake ? 18 : 11);
        landed = met;
        if (!awake) sound(p, p.position(), CombatSounds.YO_CATCH, 1, 1);
    }

    /** Soltou: a ultima volta joga para longe. Desperta: o tornado fica em pe e sai andando. */
    private void gust(ServerPlayer p, int age) {
        if (age != GUST_AT) return;
        if (!awake) {
            for (var e : cone(p, SHIELD_REACH + .4, .55)) shove(e, flat(p).scale(.8).add(0, .3, 0));
            fx(p, Effect.GUST, 16, 0, p.getEyePosition(), p.getLookAngle());
            return;
        }
        Vec3 way = flat(p), from = ground(p, p.position().add(way.scale(2.2)));
        twisters.add(new Twister(from, way));
        fx(p, Effect.TORNADO, TORNADO_TICKS + 10, 0, from, way);
        fx(p, Effect.GUST, 16, 0, p.getEyePosition(), p.getLookAngle());
        sound(p, from, CombatSounds.TORNADO, 2, 1);
    }

    private void twist(ServerPlayer p) {
        double power = power(p);
        twisters.removeIf(t -> {
            t.age++;
            Vec3 next = t.at.add(t.way.scale(TORNADO_SPEED));
            if (clip(p, t.at.add(0, 1.2, 0), next.add(0, 1.2, 0)).getType() == HitResult.Type.MISS) t.at = ground(p, next);
            boolean end = t.age >= TORNADO_TICKS, beat = t.age % TORNADO_EVERY == 0;
            for (var e : around(p, t.at, TORNADO_RADIUS + 1.2, 6)) {
                if (beat && !hit(p, e, power * TORNADO_POWER, "1b")) continue;
                if (Bodies.unshaken(e) || e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) continue;
                if (end) {
                    shove(e, t.way.scale(.5).add(0, .7, 0));
                    stun(p, e, 14, true);
                    continue;
                }
                // Gira em volta do olho e sobe devagar.
                Vec3 in = t.at.subtract(e.position()).multiply(1, 0, 1), round = new Vec3(-in.z, 0, in.x).normalize();
                double high = e.getY() - t.at.y;
                e.setDeltaMovement(round.scale(.34).add(in.scale(.16)).add(t.way.scale(TORNADO_SPEED)).add(0, high < 2.4 ? .16 : .02, 0));
                e.fallDistance = 0;
                e.hurtMarked = true;
            }
            return end;
        });
    }

    /** Tecla 2: o yo-yo desce, corre no chao para onde ele olha e leva junto quem encontra. Desperta: quem corre e o filhote do grifo. */
    private void walk(ServerPlayer p, int age, double power) {
        if (age == 0) {
            aim = flat(p);
            spot = ground(p, p.position().add(aim.scale(1.3)));
            caught.clear();
            fx(p, Effect.DOG, WALK_TO + 4, 0, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), CombatSounds.YO_THROW, 1, .8f);
        }
        if (age == WALK_FROM) sound(p, spot, awake ? CombatSounds.CUB_CRY : CombatSounds.YO_ROLL, 1.4f, 1);
        if (age == WALK_FROM && awake) sound(p, spot, CombatSounds.YO_ROLL, 1, .8f);
        if (age < WALK_FROM) { place(p); return; }
        aim = aim.lerp(flat(p), .22).multiply(1, 0, 1).normalize();
        Vec3 next = spot.add(aim.scale(WALK_SPEED));
        boolean wall = clip(p, spot.add(0, 1.15, 0), next.add(aim.scale(.4)).add(0, 1.15, 0)).getType() != HitResult.Type.MISS;
        if (!wall) spot = ground(p, next);
        place(p);
        for (var e : around(p, spot, WALK_RADIUS, 2)) if (!caught.contains(e) && hit(p, e, power * WALK_POWER[awake ? 1 : 0], "2")) {
            caught.add(e);
            stun(p, e, WALK_TO - age + UP_AT + 4, true);
        }
        if (awake) for (var e : around(p, spot, TRAIL_PULL, 3)) {
            if ((age - WALK_FROM) % 5 == 4 && e.position().distanceTo(spot) < 2.4) hit(p, e, power * CUB_POWER, "2");
            Vec3 way = spot.subtract(e.position()).multiply(1, 0, 1);
            if (!caught.contains(e)) shove(e, way.normalize().scale(.16));
        }
        carry(p, spot.add(aim.scale(.6)), .55);
        if (wall || age >= WALK_TO) rise(p);
    }

    private void rise(ServerPlayer p) {
        boolean met = landed;
        become(p, UP, 16);
        landed = met;
        sound(p, p.position(), CombatSounds.YO_UP, 1, awake ? .85f : 1);
    }

    /** O puxao para cima. */
    private void up(ServerPlayer p, int age, double power) {
        if (age < UP_AT) carry(p, spot, .5);
        if (age != UP_AT) return;
        fx(p, Effect.UP, 26, 0, spot, aim);
        if (awake) {
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, spot.add(0, 1.2, 0), new Vec3(0, 1, 0));
            sound(p, spot, CombatSounds.CUB_CRY, 2, 1.2f);
        }
        for (var e : around(p, spot, UP_RADIUS, 4)) if (hit(p, e, power * UP_POWER[awake ? 1 : 0], "2")) {
            e.setDeltaMovement(e.getDeltaMovement().multiply(.2, 0, .2));
            shove(e, aim.scale(.12).add(0, awake ? 1.0 : .82, 0));
            stun(p, e, 18, true);
        }
        caught.clear();
    }

    /** Leva junto quem foi pego, sem prender chefe. */
    private void carry(ServerPlayer p, Vec3 to, double pull) {
        for (var e : caught) {
            if (!valid(p, e) || Bodies.unshaken(e) || e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) continue;
            Vec3 way = to.subtract(e.position());
            e.setDeltaMovement(way.length() > 2.6 ? way.normalize().scale(2.6 * pull) : way.scale(pull));
            e.fallDistance = 0;
            e.hurtMarked = true;
        }
    }

    /** Tecla 3: o laco. Nao tira vida. Desperto: antes de sair, um funil de vento junta todo mundo na linha. */
    private void lasso(ServerPlayer p, int age) {
        int w = awake ? 1 : 0;
        Vec3 eye = p.getEyePosition().add(0, -.25, 0);
        if (age == 0) {
            caught.clear();
            tow = null;
            sound(p, p.position(), awake ? CombatSounds.FUNNEL : CombatSounds.YO_WHIRL, 1.2f, awake ? 1 : 1.2f);
        }
        if (awake && age < THROW_AT + LASSO_TICKS) {
            Vec3 look = p.getLookAngle(), end = clip(p, eye, eye.add(look.scale(LASSO_REACH[1]))).getLocation();
            for (var e : line(p, eye, end, FUNNEL)) {
                Vec3 c = e.getBoundingBox().getCenter(), on = eye.add(look.scale(Math.clamp(c.subtract(eye).dot(look), 1.5, LASSO_REACH[1])));
                Vec3 way = on.subtract(c);
                if (way.length() > .5 && e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) {
                    e.setDeltaMovement(way.scale(.26).add(0, .03, 0));
                    e.hurtMarked = true;
                }
            }
        }
        if (age == THROW_AT) {
            aim = p.getLookAngle();
            spot = eye;
            Vec3 end = clip(p, eye, eye.add(aim.scale(LASSO_REACH[w]))).getLocation();
            fx(p, Effect.LASSO, LASSO_TICKS + 4, 0, eye, end);
            sound(p, p.position(), CombatSounds.LASSO_THROW, 1.2f, 1);
        }
        if (age < THROW_AT || age >= THROW_AT + LASSO_TICKS) return;
        Vec3 next = clip(p, spot, spot.add(aim.scale(LASSO_REACH[w] / LASSO_TICKS))).getLocation();
        for (var e : line(p, spot, next, awake ? 2.2 : LASSO_RADIUS)) {
            if (caught.contains(e) || caught.size() >= LASSO_MOST[w]) continue;
            caught.add(e);
            landed = true;
            if (Bodies.unshaken(e) || e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) tow = e;
            else {
                e.setDeltaMovement(Vec3.ZERO);
                e.hurtMarked = true;
                stun(p, e, e instanceof ServerPlayer ? 18 : HELD_TICKS + LASSO_TICKS + 4, true);
            }
            fx(p, Effect.CATCH, LASSO_TICKS + HELD_TICKS + 8, caught.size() - 1, Vec3.ZERO, Vec3.ZERO, e.getId());
            sound(p, e.position(), CombatSounds.LASSO_WRAP, 1.2f, 1 + .06f * caught.size());
            feed(p, SPIN_SKILL);
        }
        spot = next;
        if (age == THROW_AT + LASSO_TICKS - 1 && !caught.isEmpty()) {
            become(p, HELD, HELD_TICKS + 2);
            landed = true;
        }
    }

    /** Alguem no laco: olhar escolhe para onde vai, apertar 3 de novo joga, e sozinho ele puxa. */
    private void held(ServerPlayer p, int age) {
        caught.removeIf(e -> !valid(p, e) || e.distanceTo(p) > 40);
        if (caught.isEmpty()) { end(p); return; }
        for (var e : caught) if (e != tow && e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) e.setDeltaMovement(e.getDeltaMovement().multiply(.3, .6, .3));
        if (age >= HELD_TICKS) hurl(p, 1);
    }

    /** @param how 1 = puxa, 2 = joga */
    private void hurl(ServerPlayer p, int how) {
        become(p, HURL, 14);
        combo = how;
        landed = true;
        sync(p);
    }

    private void hurling(ServerPlayer p, int age) {
        Vec3 look = p.getLookAngle();
        if (age > HURL_AT && combo == 1) {
            // Quem vem puxado para na frente dele, na distancia da skill 1, e nao atravessa.
            Vec3 flat = look.multiply(1, 0, 1).normalize();
            for (var e : caught) if (valid(p, e) && e.position().subtract(p.position()).dot(flat) < 2.9) {
                e.setDeltaMovement(e.getDeltaMovement().multiply(.15, 1, .15));
                e.hurtMarked = true;
            }
        }
        if (age != HURL_AT) return;
        sound(p, p.position(), combo == 1 ? CombatSounds.LASSO_TUG : CombatSounds.LASSO_HURL, 1.3f, 1);
        for (var e : caught) {
            if (!valid(p, e)) continue;
            fx(p, combo == 1 ? Effect.TUG : Effect.HURL, 16, combo, p.getEyePosition(), look, e.getId());
            if (e == tow) {
                Vec3 way = e.getBoundingBox().getCenter().subtract(p.position());
                propel(p, way.normalize().scale(Math.min(1.7, way.length() * .24)).add(0, .3, 0));
                soft(p);
                continue;
            }
            e.fallDistance = 0;
            if (combo == 2) e.setDeltaMovement(look.scale(1.55).add(0, .42, 0));
            else {
                Vec3 way = p.position().add(look.multiply(1, 0, 1).normalize().scale(2.1)).subtract(e.position());
                e.setDeltaMovement(way.multiply(.25, .12, .25).add(0, .22 + way.length() * .012, 0));
            }
            e.hurtMarked = true;
            stun(p, e, 16, true);
        }
        if (combo != 1) caught.clear();
        caught.remove(tow);
        tow = null;
    }

    // ---------------------------------------------------------------- tecla 4: as barras

    /** Tecla R: o yo-yo vai para o dedo mindinho e os bastoes vem para a mao, ou o contrario. */
    private void swap(ServerPlayer p) {
        if (action != 0 && action != LEAP && action != BASIC && action != HOOKED) return;
        sticks = !sticks;
        fx(p, Effect.SWAP, 14, sticks ? 1 : 0, Vec3.ZERO, Vec3.ZERO);
        sound(p, p.position(), CombatSounds.SWAP_STICK, 1, sticks ? 1 : 1.2f);
        if (action == 0 || action == BASIC) become(p, SWAP, 9);
        else sync(p);
    }

    /** Joga uma barra para onde ele olha. Devolve a barra, ou null se la nao tem onde cravar. */
    private Bar plant(ServerPlayer p) {
        long now = p.level().getGameTime();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), from = eye.add(look.scale(.6)).add(0, -.3, 0);
        var wall = clip(p, eye, eye.add(look.scale(BAR_RANGE)));
        double power = power(p);
        for (var e : line(p, eye, wall.getLocation(), .4)) {
            int flight = (int) Math.ceil(e.position().distanceTo(from) / BAR_FLIGHT);
            later(p, flight, () -> {
                if (valid(p, e) && hit(p, e, power * BAR_POWER, "bar")) shove(e, look.multiply(1, 0, 1).normalize().scale(.25).add(0, .1, 0));
            });
        }
        sound(p, p.position(), CombatSounds.BAR_THROW, 1, 1);
        if (wall.getType() == HitResult.Type.MISS || !holds(p.level(), wall.getBlockPos(), wall.getDirection())) {
            fx(p, Effect.DUD, 26, wall.getType() == HitResult.Type.MISS ? 1 : 0, from, wall.getLocation());
            if (wall.getType() != HitResult.Type.MISS) later(p, (int) Math.ceil(wall.getLocation().distanceTo(from) / BAR_FLIGHT), () -> sound(p, wall.getLocation(), CombatSounds.BAR_DUD, 1, 1));
            return null;
        }
        // Longe da quina, para ela nunca ficar pela metade para fora do bloco.
        Vec3 c = Vec3.atCenterOf(wall.getBlockPos()), at = wall.getLocation(), n = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
        at = new Vec3(n.x != 0 ? at.x : Math.clamp(at.x, c.x - .3, c.x + .3), n.y != 0 ? at.y : Math.clamp(at.y, c.y - .3, c.y + .3), n.z != 0 ? at.z : Math.clamp(at.z, c.z - .3, c.z + .3));
        while (bars.size() >= BARS) {
            var old = bars.getFirst() == held && bars.size() > 1 ? bars.remove(1) : bars.removeFirst();
            fx(p, Effect.DROPPED, 16, 0, old.at(), old.way());
        }
        var bar = new Bar(++serial, wall.getBlockPos(), wall.getDirection(), at, from, now);
        bars.add(bar);
        publish(p);
        Vec3 where = at;
        int flight = (int) Math.ceil(where.distanceTo(from) / BAR_FLIGHT);
        fx(p, Effect.BAR, flight + 16, flight, where, n);
        later(p, flight, () -> sound(p, where, CombatSounds.BAR_STICK, 1.2f, 1));
        return bar;
    }

    /** Devolve true se ele agarrou alguma coisa. Sem barra na mira: no ar, ou com os bastoes na mao, ele crava uma e ja se pendura. */
    private boolean hook(ServerPlayer p, StyleState s, long now) {
        if (now < hookAt) return false;
        var bar = wanted(p, bars, held == null ? -1 : held.id());
        boolean fresh = bar == null && (sticks || !p.onGround() && !p.isInWater());
        if (bar == null && !fresh) return false;
        if (fresh) {
            Vec3 eye = p.getEyePosition();
            var wall = clip(p, eye, eye.add(p.getLookAngle().scale(HOOK_RANGE)));
            if (wall.getType() == HitResult.Type.MISS || !holds(p.level(), wall.getBlockPos(), wall.getDirection())) return false;
        }
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, HOOK_ENERGY)) return false;
        if (fresh) bar = plant(p);
        if (bar == null) return false;
        CombatBuffer.clear(p);
        begin(p, s, HOOKED, now);
        limit = HOOK_TICKS;
        held = bar;
        // A linha encolhe ate o arco passar livre do chao.
        Vec3 chest = harness(p), tip = bar.tip();
        double far = chest.distanceTo(tip), low = tip.y - clip(p, tip, tip.subtract(0, 40, 0)).getLocation().y - 2.0;
        length = tip.y < chest.y + 1 ? Math.max(1.6, far) : Math.max(2.0, Math.min(far * .88, low > 2.5 ? low : far));
        combo = (int) Math.max(3, fresh ? Math.ceil(bar.lands() - now) + 1 : far / 4.5);
        before = p.position();
        kicked.clear();
        soft(p);
        hookAt = now + HOOK_REST;
        if (p.isFallFlying()) p.stopFallFlying();
        fx(p, Effect.HOOK, combo + 10, combo, chest, tip);
        sound(p, p.position(), CombatSounds.YO_THROW, 1, 1.15f);
        later(p, combo, () -> sound(p, tip, CombatSounds.HOOK_ON, 1.1f, 1));
        sync(p);
        return true;
    }

    private void hanging(ServerPlayer p, int age, double power) {
        p.fallDistance = 0;
        CombatSlide.aloft(p);
        // Quem balanca e o cliente. Parado na linha ele nao manda posicao nova, e o servidor somava a queda ate "encostar" no chao e soltar.
        p.setDeltaMovement(p.getDeltaMovement().multiply(1, 0, 1).add(0, -.08, 0));
        Vec3 here = p.position(), went = here.subtract(before);
        before = here;
        double speed = went.length();
        if (held == null || !bars.contains(held) || p.isInWater() || harness(p).distanceTo(held.tip()) > length + 9 || p.getAbilities().flying || age > 24 && p.onGround()) { unhook(p, false); return; }
        if (speed < .45 || speed > 6) return;
        if (age % 4 == 0) {
            feed(p, SPIN_SWING * 4);
            sync(p);
        }
        long now = p.level().getGameTime();
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(.7).expandTowards(went.scale(.6)), e -> valid(p, e) && !BasicArea.spared(p, e) && kicked.getOrDefault(e.getUUID(), -99L) < now - 10)) {
            kicked.put(e.getUUID(), now);
            if (!hit(p, e, power * KICK_POWER * Math.min(1.7, .5 + speed * .7), "4")) continue;
            shove(e, went.multiply(1, 0, 1).normalize().scale(.55 + speed * .35).add(0, .36, 0));
            stun(p, e, 14, true);
            fx(p, Effect.KICK, 14, 0, e.getBoundingBox().getCenter(), went.normalize());
            sound(p, e.position(), CombatSounds.KNOCK, 1, 1.1f);
        }
    }

    /** @param jump ele soltou por querer: o impulso ja foi dado na maquina dele */
    private void unhook(ServerPlayer p, boolean jump) {
        held = null;
        hookAt = p.level().getGameTime() + 3;
        soft(p);
        if (jump) {
            fx(p, Effect.FLICK, 18, 0, p.position().add(0, 1, 0), p.getLookAngle());
            sound(p, p.position(), CombatSounds.HOOK_OFF, 1, 1);
        }
        end(p);
    }

    private void soft(ServerPlayer p) {
        soft = true;
        aloft = p.level().getGameTime();
    }

    private void publish(ServerPlayer p) { PacketDistributor.sendToPlayersInDimension(p.serverLevel(), new Bars(p.getUUID(), List.copyOf(bars))); }

    /** Bloco quebrado, folha no lugar, longe demais: a barra cai. */
    private void check(ServerPlayer p, long now) {
        if (now % 5 != 0 || bars.isEmpty()) return;
        boolean any = false;
        for (var b : List.copyOf(bars)) {
            if (b.at().distanceTo(p.position()) < 96 && (!p.level().isLoaded(b.block()) || holds(p.level(), b.block(), b.face()))) continue;
            bars.remove(b);
            any = true;
            fx(p, Effect.DROPPED, 16, 1, b.at(), b.way());
            sound(p, b.at(), CombatSounds.BAR_DUD, .8f, 1);
        }
        if (any) publish(p);
    }

    // ---------------------------------------------------------------- desperto

    /** Tecla 5: o yo-yo sobe ao ceu, vira uma lua, cai, moi o chao puxando todo mundo e estoura. */
    private void moon(ServerPlayer p, int age, double power) {
        if (age < MOON_AT) still(p);
        if (age == 0) {
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), to = clip(p, eye, eye.add(look.scale(MOON_RANGE))).getLocation();
            spot = clip(p, to.add(0, .4, 0).subtract(look.scale(.3)), to.subtract(0, 24, 0)).getLocation();
            // Com alguem na mira a lua cai em cima dele, e nao no chao la atras.
            var prey = line(p, eye, to, .5).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
            if (prey.isPresent()) spot = clip(p, prey.get().position().add(0, .5, 0), prey.get().position().subtract(0, 24, 0)).getLocation();
            fx(p, Effect.MOON, MOON_BURST + 14, 0, p.position(), spot);
            sound(p, p.position(), CombatSounds.MOON_UP, 2, 1);
        }
        if (age == MOON_DROP - 4) sound(p, spot, CombatSounds.MOON_FALL, 4, 1);
        if (age == MOON_AT) {
            CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, spot.add(0, 1, 0), new Vec3(0, -1, 0));
            sound(p, spot, CombatSounds.MOON_LAND, 4, 1);
            for (var e : around(p, spot, MOON_RADIUS, 5)) if (hit(p, e, power * MOON_POWER, "5")) {
                gather(e, spot);
                stun(p, e, MOON_BURST - MOON_AT + 2, true);
            }
        }
        if (age > MOON_AT && age < MOON_BURST) {
            for (var e : around(p, spot, MOON_PULL, 5)) {
                Vec3 way = spot.subtract(e.position()).multiply(1, 0, 1);
                if (way.length() > 1.6) shove(e, way.normalize().scale(.13));
            }
            if ((age - MOON_AT) % MOON_EVERY == 0) {
                sound(p, spot, CombatSounds.MOON_GRIND, 2, .9f + (age - MOON_AT) * .015f);
                for (var e : around(p, spot, MOON_RADIUS, 5)) if (hit(p, e, power * GRIND_POWER, "5")) gather(e, spot);
            }
        }
        if (age != MOON_BURST) return;
        fx(p, Effect.BURST, 34, 0, spot, new Vec3(MOON_RADIUS + 1, 0, 0));
        sound(p, spot, CombatSounds.MOON_BURST, 4, 1);
        for (var e : around(p, spot, MOON_RADIUS + 1, 5)) if (hit(p, e, power * BURST_POWER, "5")) {
            e.setDeltaMovement(Vec3.ZERO);
            shove(e, e.position().subtract(spot).multiply(1, 0, 1).normalize().scale(1.5).add(0, .62, 0));
            stun(p, e, 18, true);
        }
    }

    /** Tecla 6: ele gira, o vento puxa, os cortes sobem, e no fim tudo sobe junto. */
    private void storm(ServerPlayer p, int age, double power) {
        p.setSprinting(false);
        if (age == 0) {
            fx(p, Effect.STORM, STORM_END + 12, 0, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), CombatSounds.STORM_SPIN, 3, 1);
        }
        if (age >= STORM_FROM - 4 && age <= STORM_END) {
            deflect(p, -2);
            for (var e : around(p, p.position(), STORM_RADIUS + 2, 5)) {
                Vec3 way = p.position().subtract(e.position()).multiply(1, 0, 1), round = new Vec3(-way.z, 0, way.x).normalize();
                if (e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1 && !Bodies.unshaken(e) && way.length() > 1.9) {
                    e.setDeltaMovement(way.normalize().scale(.20).add(round.scale(.20)).add(0, Math.max(-.1, e.getDeltaMovement().y), 0));
                    e.hurtMarked = true;
                }
            }
        }
        int n = (age - STORM_FROM) / STORM_EVERY;
        if (age >= STORM_FROM && n < STORM_HITS && (age - STORM_FROM) % STORM_EVERY == 0) {
            fx(p, Effect.SWEEP, 16, n, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), CombatSounds.YO_THROW, 1.4f, .8f + .06f * n);
            for (var e : around(p, p.position(), STORM_RADIUS, 4)) if (hit(p, e, power * STORM_POWER, "6")) {
                e.setDeltaMovement(e.getDeltaMovement().multiply(.4, 0, .4).add(0, .16, 0));
                e.hurtMarked = true;
                if (n == 0 || n == 3) stun(p, e, 20, true);
            }
        }
        if (age != STORM_END) return;
        fx(p, Effect.BURST, 34, 1, p.position(), new Vec3(STORM_RADIUS, 0, 0));
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.position().add(0, 1.2, 0), new Vec3(0, 1, 0));
        sound(p, p.position(), CombatSounds.STORM_END, 4, 1);
        for (var e : around(p, p.position(), STORM_RADIUS, 5)) if (hit(p, e, power * STORM_LAST, "6")) {
            e.setDeltaMovement(Vec3.ZERO);
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.25).add(0, 1.15, 0));
            stun(p, e, 22, true);
        }
    }

    /** Tecla 7: assobia, a linha sobe, o grifo desce e passa por baixo dele. */
    private void call(ServerPlayer p, int age) {
        still(p);
        if (age == 0) {
            fx(p, Effect.CALL, MOUNT_AT + 4, 0, p.position(), flat(p));
            sound(p, p.position(), CombatSounds.GRIFFIN_CALL, 3, 1);
        }
        if (age == 12) sound(p, p.position().add(0, 8, 0), CombatSounds.GRIFFIN_CRY, 5, 1);
        if (age != MOUNT_AT) return;
        become(p, RIDE, RIDE_TICKS + 1);
        landed = false;
        plucked.clear();
        caught.clear();
        saddle(p, true);
        soft(p);
        if (p.isFallFlying()) p.stopFallFlying();
        fx(p, Effect.MOUNT, 24, 0, p.position(), flat(p));
        sound(p, p.position(), CombatSounds.WING_BEAT, 3, .9f);
    }

    /** Sem isto um servidor comum expulsa quem fica no ar. Nao fica gravado no jogador. */
    private static void saddle(ServerPlayer p, boolean on) {
        var fly = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (fly == null) return;
        fly.removeModifier(SADDLE);
        if (on) fly.addTransientModifier(new AttributeModifier(SADDLE, 1, AttributeModifier.Operation.ADD_VALUE));
    }

    /** Voando: quem guia e a maquina dele. A cada batida de asa saem penas para quem esta na frente ou embaixo. */
    private void ride(ServerPlayer p, int age, double power) {
        p.fallDistance = 0;
        if (age % 12 == 4) sound(p, p.position(), CombatSounds.WING_BEAT, 2, 1);
        if (age >= RIDE_TICKS) { plunge(p); return; }
        if (age < VOLLEY_FROM || (age - VOLLEY_FROM) % VOLLEY_EVERY != 0) return;
        Vec3 eye = p.position(), look = p.getLookAngle();
        var prey = around(p, p.position(), VOLLEY_RANGE, VOLLEY_RANGE);
        prey.removeIf(e -> plucked.getOrDefault(e.getUUID(), 0) >= FEATHERS
                || e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look.add(0, -.8, 0).normalize()) < .1);
        prey.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        int count = Math.min(4, prey.size());
        for (int i = 0; i < 4; i++) {
            LivingEntity e = count == 0 ? null : prey.get(i % count);
            // Quem ja tem a sua pena deixa as outras cairem em volta.
            boolean real = e != null && i < count;
            if (real) plucked.merge(e.getUUID(), 1, Integer::sum);
            Vec3 to = e == null ? clip(p, eye, eye.add(look.add((i - 1.5) * .22, -.9, (i % 2) * .2).normalize().scale(18))).getLocation() : e.getBoundingBox().getCenter().add(real ? Vec3.ZERO : new Vec3(Math.cos(i * 2.1), -.6, Math.sin(i * 2.1)));
            fx(p, Effect.FEATHER, FEATHER_FLIGHT + 14, i, eye, to, real ? e.getId() : -1);
            if (real) later(p, FEATHER_FLIGHT, () -> {
                if (hit(p, e, power * FEATHER_POWER, "7")) slow(e, 14, 1);
            });
        }
        sound(p, p.position(), CombatSounds.FEATHER_SHOT, 2, 1);
    }

    private void plunge(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        become(p, PLUNGE, PLUNGE_TICKS + 2);
        // Sempre para baixo: o mergulho acaba no chao.
        aim = new Vec3(look.x, Math.min(look.y, -.42), look.z).normalize();
        before = p.position();
        caught.clear();
        fx(p, Effect.PLUNGE, PLUNGE_TICKS, 0, Vec3.ZERO, aim);
        sound(p, p.position(), CombatSounds.GRIFFIN_DIVE, 4, 1);
        sync(p);
    }

    private void plunging(ServerPlayer p, int age, double power) {
        p.fallDistance = 0;
        Vec3 here = p.position();
        double went = here.distanceTo(before);
        before = here;
        for (var e : near(p, here.add(0, .2, 0), TALON_RADIUS)) if (!caught.contains(e) && hit(p, e, power * TALON_POWER, "7")) {
            caught.add(e);
            stun(p, e, 20, true);
        }
        carry(p, here.add(aim.scale(1.4)).add(0, -.6, 0), .8);
        if (age > 1 && (p.onGround() || p.isInWater()) || age > 5 && went < .35 || age >= PLUNGE_TICKS) crush(p, power);
    }

    private void crush(ServerPlayer p, double power) {
        saddle(p, false);
        soft(p);
        boolean met = landed;
        become(p, CRASH, 20);
        landed = true;
        Vec3 at = p.position();
        fx(p, Effect.CRASH, 46, 0, at, new Vec3(CRASH_RADIUS, 0, 0));
        CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, at.add(0, 1, 0), new Vec3(0, -1, 0));
        sound(p, at, CombatSounds.GRIFFIN_CRASH, 5, 1);
        for (var e : around(p, at, CRASH_RADIUS, 5)) if (hit(p, e, power * CRASH_POWER, "7")) {
            e.setDeltaMovement(Vec3.ZERO);
            shove(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.95).add(0, .72, 0));
            stun(p, e, 22, true);
        }
        caught.clear();
        landed |= met;
    }

    // ================================================================ AS CENAS

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 8) k.fx(p, Effect.COCOON, IMPACT - 6, 0, p.position(), Vec3.ZERO);
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 50, 0, p.position(), flat(p));
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            if (age == IMPACT + 6) sound(p, p.position(), CombatSounds.GRIFFIN_CRY, 4, .9f);
            return;
        }
        boolean simple = phase.equals(StyleService.SIMPLE_DRAWING);
        int[] throwing = simple ? new int[]{7} : phase.equals("UPGRADING") ? new int[]{3, 15} : new int[]{18, 37};
        for (int at : throwing) if (age == at) sound(p, p.position(), CombatSounds.YO_THROW, .9f, 1);
        if (!simple && age == throwing[0] + 6) sound(p, p.position(), CombatSounds.YO_HUM, .8f, 1);
        if (age == (simple ? 14 : phase.equals("UPGRADING") ? 23 : 48)) {
            sound(p, p.position(), CombatSounds.YO_CATCH, 1.1f, 1);
            if (!simple) k.fx(p, Effect.READY, 20, 0, p.position(), Vec3.ZERO);
        }
    }

    // ================================================================ O MOTOR

    private static YoyoSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new YoyoSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.drop(p);
        k.action = k.queued = 0;
        k.spin = 0;
        k.hookAt = 0;
        k.soft = k.sticks = k.holding = false;
        k.bars.clear();
        k.chains.clear();
        k.later.clear();
        k.publish(p);
        sync(p);
    }

    /** Larga tudo o que estava na ponta da linha. */
    private void drop(ServerPlayer p) {
        if (action == RIDE || action == PLUNGE) soft(p);
        saddle(p, false);
        caught.clear();
        twisters.clear();
        tow = null;
        held = null;
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        // Com alguem no laco, a 3 joga de graca. Com barra na mira a 4 nao espera o salto.
        if (action == HELD) ready[LASSO] = 0;
        Vec3 line = action == HOOKED && held != null ? held.tip() : action == PLUNGE ? aim : Vec3.ZERO;
        return new Status(p.getUUID(), action, combo, start, ready, sticks, (float) spin, spunAt, line, (float) length);
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) {
        var k = of(p);
        PacketDistributor.sendToPlayer(watcher, k.snapshot(p));
        PacketDistributor.sendToPlayer(watcher, new Bars(p.getUUID(), List.copyOf(k.bars)));
    }

    /** Manda um desenho para todos que veem o jogador. Vec3.ZERO em from quer dizer "siga o jogador". */
    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to) { fx(p, kind, ticks, n, from, to, -1); }

    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to, int target) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(kind, p.getId(), target, p.level().getGameTime(), ticks, awake, n, from, to));
    }

    private void place(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Spot(p.getId(), p.level().getGameTime(), spot)); }

    private void later(ServerPlayer p, int ticks, Runnable run) { later.add(new Later(p.level().getGameTime() + Math.max(1, ticks), run)); }

    private static void sound(ServerPlayer p, Vec3 at, java.util.function.Supplier<SoundEvent> sound, float volume, float pitch) {
        CombatSounds.play(p, at, sound, volume, pitch);
    }

    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && k.action != 0 && k.action != BASIC && k.action != DIVE_LAND && k.action != SWAP && k.action != PLANT;
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.action == 0 || k.action == LEAP || k.action == BASIC || k.action == DIVE_LAND || k.action == RIDE || k.action == HOOKED || k.action == PLANT || k.action == SWAP
                || k.action == RETURN || k.action != SLEEP && k.open(p));
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) {
        return (landed || fliesAlone(action)) && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        k.drop(p);
        k.action = 0;
        k.sticks = false;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
        if (!k.bars.isEmpty()) {
            k.bars.clear();
            k.publish(p);
        }
    }

    private void end(ServerPlayer p) {
        action = combo = 0;
        sync(p);
    }

    /** Uma skill vira a parte seguinte dela mesma: conserva quem ja apanhou no combo e o que ela gastou. */
    private void become(ServerPlayer p, int next, int ticks) {
        action = next;
        start = p.level().getGameTime();
        last = start;
        combo = 0;
        limit = ticks;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.YOYO) return;
        var k = of(p);
        // Soltar sempre vale, mesmo atordoado: senao ele volta do atordoamento ainda apertando.
        if (key == HOLD_CLICK) k.holding = true;
        else if (key == LET_CLICK) k.holding = false;
        else if (key == LET_SHIELD) k.released = true;
        else if (key == JUMP_OFF && k.action == HOOKED) k.unhook(p, true);
        if (key != FORM && !enabled(s.mode(), key)) return;
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.YOYO) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (key == FORM) { k.swap(p); return; }
        if (key == LASSO && k.action == HELD) { k.hurl(p, 2); return; }
        if (key == GRIFFIN && k.action == RIDE) { k.plunge(p); return; }
        // Pendurado, qualquer skill solta a barra e sai dali mesmo.
        if (k.action == HOOKED && key != LEAP) k.unhook(p, false);
        boolean free = k.action == 0 || k.action == DIVE_LAND || k.action == PLANT || k.action == SWAP || k.open(p);
        // De barra em barra, e no meio do salto. A barra e da mesma licao do salto.
        if (key == LEAP && !Mastery.mayUse(p, StyleId.YOYO, LEAP)) return;
        if (key == LEAP && (free || k.action == LEAP || k.action == HOOKED) && k.hook(p, s, now)) { Mastery.used(p, StyleId.YOYO, LEAP); return; }
        if (k.action == HOOKED && key == LEAP) return;
        if (!free) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (now < ready(p, key) || key == LEAP && p.getAbilities().flying) return;
        LeapTrajectory.Plan leap = null;
        if (key == LEAP) {
            leap = LeapTrajectory.aim(p, p.position(), p.getEyePosition(), p.getLookAngle(), s.mode());
            if (leap == null) return;
        }
        if (!Mastery.mayUse(p, StyleId.YOYO, key)) return;
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        Mastery.used(p, StyleId.YOYO, key);
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = TICKS[key][k.awake ? 1 : 0];
        if (leap != null) {
            if (p.isFallFlying()) p.stopFallFlying();
            p.setOnGround(false);
            propel(p, leap.velocity());
            p.fallDistance = 0;
            k.fx(p, Effect.LAUNCH, 18, 0, p.position(), leap.velocity());
            sound(p, p.position(), CombatSounds.LEAP, 1, 1);
        } else if (k.sticks) k.sticks = false;
        sync(p);
        k.advance(p, now);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        if (action == RIDE || action == PLUNGE) drop(p);
        action = key;
        start = now;
        last = -1;
        combo = repaid = queued = fed = 0;
        landed = released = false;
        awake = s.mode() == StyleMode.AWAKENED;
        gale = spin(p) >= GALE;
        done.clear();
    }

    /** Clique: golpe do combo, uma barra quando os bastoes estao na mao, ou o mergulho quando esta no salto ou no grifo. */
    static void basic(ServerPlayer p, StyleState s) {
        var k = of(p);
        if (!canBasic(p)) return;
        long now = p.level().getGameTime();
        if (k.action == RIDE) {
            if (now - k.start > 6) k.plunge(p);
            return;
        }
        if (k.sticks && k.action != HOOKED) {
            boolean air = k.action == LEAP;
            if (!air) {
                k.begin(p, s, PLANT, now);
                k.limit = 7;
                sync(p);
            }
            k.later(p, PLANT_AT, () -> k.plant(p));
            return;
        }
        if (k.action == LEAP || k.action == HOOKED) {
            if (now - k.start < 7 || p.onGround()) return;
            if (k.action == HOOKED) k.unhook(p, false);
            k.begin(p, s, DIVE, now);
            k.limit = 60;
            k.aim = flat(p);
            sound(p, p.position(), CombatSounds.DIVE, 1, 1);
            sync(p);
            return;
        }
        k.begin(p, s, BASIC, now);
        k.holding = false;
        k.combo = s.combo();
        k.limit = RECOVERY[k.combo];
        sync(p);
        k.advance(p, now);
    }

    static void tick(ServerPlayer p, long now) {
        var k = of(p);
        if (k.action != 0 && (CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p))) {
            k.drop(p);
            k.end(p);
        }
        k.advance(p, now);
        if (k.queued != 0) {
            int key = k.queued;
            if (now > k.queuedUntil) k.queued = 0;
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                boolean let = k.released;
                input(p, key);
                if (key == SHIELD) k.released = let;
            }
        }
        for (var run : List.copyOf(k.later)) if (run.at <= now) {
            k.later.remove(run);
            run.run.run();
        }
        k.twist(p);
        k.check(p, now);
        if (k.soft) {
            p.fallDistance = 0;
            if (k.action != HOOKED && k.action != RIDE && k.action != PLUNGE && now - k.aloft > 8 && (p.onGround() || p.isInWater())) k.soft = false;
        }
        k.kicked.values().removeIf(at -> at < now - 40);
        k.chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    private void advance(ServerPlayer p, long now) {
        if (action == 0 || last == now) return;
        last = now;
        int age = (int) (now - start);
        if (age >= limit) {
            if (action == HOOKED) unhook(p, false);
            else end(p);
            return;
        }
        double power = power(p);
        switch (action) {
            case BASIC -> blow(p, age, power);
            case SLEEP -> sleep(p, age, power);
            case RETURN -> back(p, age, power);
            case SHIELD -> shield(p, age, power);
            case GUST -> gust(p, age);
            case WALK -> walk(p, age, power);
            case UP -> up(p, age, power);
            case LASSO -> lasso(p, age);
            case HELD -> held(p, age);
            case HURL -> hurling(p, age);
            case HOOKED -> hanging(p, age, power);
            case MOON -> moon(p, age, power);
            case STORM -> storm(p, age, power);
            case GRIFFIN -> call(p, age);
            case RIDE -> ride(p, age, power);
            case PLUNGE -> plunging(p, age, power);
            case LEAP -> {
                p.fallDistance = 0;
                if (age > 2 && p.onGround()) {
                    fx(p, Effect.LANDING, 20, 0, p.position(), Vec3.ZERO);
                    end(p);
                }
            }
            case DIVE -> {
                p.fallDistance = 0;
                if (age >= 2 && (p.onGround() || p.isInWater())) { crash(p, power); return; }
                if (age >= 2) propel(p, aim.scale(.42).add(0, -1.75, 0));
                else propel(p, p.getDeltaMovement().multiply(.3, 0, .3));
            }
            default -> {}
        }
    }

    private void crash(ServerPlayer p, double power) {
        fx(p, Effect.LANDING, 24, 1, p.position(), Vec3.ZERO);
        sound(p, p.position(), CombatSounds.SLAM, 1, 1.1f);
        for (var e : around(p, p.position(), 3.4, 3)) if (hit(p, e, power * DIVE_POWER, "dive")) {
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        boolean met = landed;
        become(p, DIVE_LAND, 13);
        landed = met;
    }

    // ================================================================ O QUE CHEGA NELE

    /** Devolve flecha, bola de fogo e tudo que voa. least = de que lado vale: 1 e a frente, -1 e em volta. */
    private void deflect(ServerPlayer p, double least) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        for (var shot : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(3.4), x -> x.getOwner() != p && x.getDeltaMovement().lengthSqr() > .01)) {
            Vec3 way = shot.position().subtract(eye);
            if (shot.getDeltaMovement().dot(way) > 0 || way.normalize().dot(look) < least) continue;
            if (!shot.deflect(ProjectileDeflection.REVERSE, p, p, true)) continue;
            shot.setDeltaMovement(shot.getDeltaMovement().scale(1.15));
            shot.hurtMarked = true;
            fx(p, Effect.DEFLECT, 12, 0, shot.position(), look);
            sound(p, shot.position(), CombatSounds.YO_DEFLECT, 1.2f, 1);
            feed(p, 4);
        }
    }

    /** A helice segura tres quartos do que vem pela frente. Apanhar freia o yo-yo. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void incoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var k = ACTIVE.get(p);
        if (k == null) return;
        Vec3 from = event.getSource().getSourcePosition();
        if (k.action == SHIELD && from != null && p.level().getGameTime() - k.start >= SHIELD_FROM && from.subtract(p.getEyePosition()).normalize().dot(p.getLookAngle()) > .15) {
            event.setAmount(event.getAmount() * .25f);
            k.fx(p, Effect.DEFLECT, 12, 1, p.getEyePosition().add(p.getLookAngle().scale(1.2)), p.getLookAngle());
            sound(p, p.position(), CombatSounds.YO_DEFLECT, 1.2f, .9f);
            return;
        }
        if (event.getAmount() >= 1 && k.spin(p) > 0) {
            k.feed(p, -SPIN_HURT);
            sync(p);
        }
    }

    // ================================================================ FERRAMENTAS para escrever skills

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    /** Primeiro bloco solido entre dois pontos. */
    private static BlockHitResult clip(ServerPlayer p, Vec3 a, Vec3 b) {
        return p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    /** Quem esta numa linha grossa, sem parede no meio. */
    private static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 to, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(radius), e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            AABB box = e.getBoundingBox().inflate(radius);
            return (box.contains(from) || box.clip(from, to).isPresent()) && clip(p, from, e.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS;
        });
    }

    /** Quem esta em volta de um ponto do chao, sem parede no meio. high = quanto para cima e para baixo. */
    private static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius, double high) {
        return new ArrayList<>(Bodies.near(p, new AABB(center, center).inflate(radius, high, radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && Bodies.box(e).getCenter().subtract(center).horizontalDistance() <= radius + e.getBbWidth() / 2
                && clip(p, center.add(0, 1, 0), Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS));
    }

    /** Quem encosta numa bola. */
    private static List<LivingEntity> near(ServerPlayer p, Vec3 center, double radius) {
        return Bodies.near(p, new AABB(center, center).inflate(radius), e -> valid(p, e) && !BasicArea.spared(p, e) && Bodies.box(e).distanceToSqr(center) <= radius * radius
                && clip(p, center, Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS);
    }

    /** Quem esta na frente, num cone. least = cosseno da metade da abertura. Colado nele sempre vale. */
    private static List<LivingEntity> cone(ServerPlayer p, double reach, double least) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        return Bodies.near(p, p.getBoundingBox().inflate(reach), e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            Vec3 way = Bodies.box(e).getCenter().subtract(eye.subtract(look.scale(.8)));
            return way.length() - e.getBbWidth() / 2 <= reach + .8 && way.normalize().dot(look) > least && clip(p, eye, Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS;
        });
    }

    private static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }

    /** O chao debaixo de um ponto: sobe ate um bloco e um pouco, e cai devagar num buraco. */
    private static Vec3 ground(ServerPlayer p, Vec3 at) {
        var floor = clip(p, at.add(0, 1.25, 0), at.subtract(0, .7, 0));
        return floor.getType() == HitResult.Type.MISS ? at.subtract(0, .7, 0) : floor.getLocation();
    }

    /** Muda a velocidade do proprio jogador e avisa o cliente dele. */
    private static void propel(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    private static void still(ServerPlayer p) { if (p.onGround()) p.setDeltaMovement(0, p.getDeltaMovement().y, 0); }

    /** Empurra respeitando a resistencia do alvo. */
    private static void shove(LivingEntity e, Vec3 push) {
        double hold = 1 - Math.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (hold <= 0) return;
        e.push(push.x * hold, push.y * hold, push.z * hold);
        e.hurtMarked = true;
    }

    /** Segura quem vai levar mais golpes: tira o empurrao do dano e puxa de leve para um lugar. */
    private static void gather(LivingEntity e, Vec3 spot) {
        if (e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) return;
        e.setDeltaMovement(Vec3.ZERO);
        Vec3 way = spot.subtract(e.position()).multiply(1, 0, 1);
        shove(e, way.scale(Math.min(.2, .5 / Math.max(.1, way.length()))).add(0, .06, 0));
    }

    private static void slow(LivingEntity e, int ticks, int level) { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false, true)); }

    /** Atordoa. So os dois primeiros de um combo seguram. moving = o corpo continua voando com o empurrao. */
    private void stun(ServerPlayer p, LivingEntity e, int ticks, boolean moving) {
        var chain = chains.get(e);
        if (chain != null && ++chain.stuns > CHAIN_STUNS) return;
        if (moving) SantoryuSkills.stunWithMomentum(e, ticks);
        else SantoryuSkills.stun(e, ticks);
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.yoyo_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0)) * (gale ? 1 + GALE_BONUS : 1);
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "yoyo_" + id);
        int old = e.invulnerableTime, energy = SantoryuSkills.energy(p);
        e.invulnerableTime = 0;
        if (!SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, skill, List.of(weapon))) {
            e.invulnerableTime = old;
            return false;
        }
        // Um grupo de inimigos nao paga a skill inteira de volta.
        if (skill && ++repaid > REPAID_BLOWS) SantoryuSkills.spendEnergy(p, Math.max(0, SantoryuSkills.energy(p) - energy));
        landed = true;
        if (skill && fed++ < 4) feed(p, SPIN_SKILL);
        if (chain != null) {
            if (skill) chain.moves.add(id);
            chain.until = p.level().getGameTime() + CHAIN_TICKS;
        }
        return true;
    }

    /** O que os testes olham. */
    static Status peek(ServerPlayer p) { return of(p).snapshot(p); }

    static List<Bar> bars(ServerPlayer p) { return List.copyOf(of(p).bars); }

    static void spin(ServerPlayer p, double to) {
        var k = of(p);
        k.spin = to;
        k.spunAt = p.level().getGameTime();
        sync(p);
    }
}
