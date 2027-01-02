package fightingarts;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Use the style's wire format. Some effects take a direction, others a world endpoint. */
final class MobEffectsBridge {
    private MobEffectsBridge() {}

    static void start(Mob actor, LivingEntity target, MobTechnique move, long now) {
        int id = actor.getId();
        CustomPacketPayload cue = switch (move.id()) {
            case "dragoes" -> new KungFu.Fx(KungFu.Effect.DRAGONS,id,target.getId(),now,58,actor.getEyePosition(),target.position());
            case "chave" -> new KungFu.Fx(KungFu.Effect.JUMP,id,-1,now,9,actor.position(),actor.position());
            case "dominio" -> new MatterNetwork.Effect(MatterNetwork.Visual.ANGEL_CHARGE,id,now,move.windup(),
                    actor.position(),actor.position(),8);
            case "alma" -> new Esgrima.Fx(Esgrima.Effect.GIANT,id,-1,now,Esgrima.REQUIEM_TICKS+8,
                    true,actor.position(),Vec3.ZERO);
            case "boca" -> SaqueMob.jaws(actor,target,now);
            case "corte_rubro" -> new Saque.Fx(Saque.Effect.GATHER,id,now,move.windup(),true,2,actor.position(),new Vec3(5,0,0));
            case "iai","recuo","pisada","viagem","ziguezague" -> new Saque.Fx(Saque.Effect.COIL,id,now,8,false,move.slot(),actor.position(),actor.getLookAngle());
            case "jarona" -> new Flowery.Fx(Flowery.Effect.DASH,id,now+move.windup()-2,16,false,0,actor.position(),target.getBoundingBox().getCenter().subtract(actor.position().add(0,1,0)).normalize());
            case "mouton","concasse","hachis","mesa_festa" -> DiableMob.start(actor,move,now);
            case "voadora" -> new Teatro.Fx(Teatro.Effect.KICK,id,now+5,16,false,0,actor.position(),actor.getLookAngle());
            default -> null;
        };
        StyleVoices.prepares(actor,move);
        if (cue != null) PacketDistributor.sendToPlayersTrackingEntity(actor,cue);
    }

    static void impact(Mob actor, LivingEntity target, StyleId style, MobTechnique move,
                       boolean awake, Vec3 point, long tick, int pulse) {
        if (move.id().equals("dragoes")) {
            PacketDistributor.sendToPlayersTrackingEntity(actor,new KungFu.Fx(KungFu.Effect.SPLASH,actor.getId(),
                    target.getId(),tick,7,point,actor.getLookAngle()));
            return;
        }
        if (style == StyleId.SAQUE) {
            SaqueMob.draw(actor,target,move,awake,point,tick,pulse);
            return;
        }
        if (style == StyleId.TEATRO) {
            var goal = MobStyles.opponent(actor);
            TeatroMob.impact(actor,target,move,awake,point,goal == null ? 0 : goal.strike,pulse);
            return;
        }
        if (style == StyleId.DIABLE) {
            var goal = MobStyles.opponent(actor);
            DiableMob.impact(actor,target,move,awake,point,goal == null ? 0 : goal.strike,pulse);
            return;
        }
        if (style == StyleId.FLOWERY) {
            var goal = MobStyles.opponent(actor);
            FloweryMob.impact(actor,target,move,awake,point,goal == null ? 0 : goal.strike);
            return;
        }
        int id = actor.getId(), victim = target.getId(), slot = move.slot();
        Vec3 eye = actor.getEyePosition(), feet = actor.position();
        Vec3 dir = point.subtract(eye).normalize();
        CustomPacketPayload packet = switch (style) {
            case KUNGFU -> {
                var effect = switch (move.effect()) {
                    case THROW -> KungFu.Effect.SLAM;
                    case PUSH -> KungFu.Effect.PALM;
                    case STUN -> KungFu.Effect.HEEL;
                    case WAVE -> KungFu.Effect.SURGE;
                    case LEAP -> KungFu.Effect.JUMP;
                    case MIST -> KungFu.Effect.DROWN;
                    case POOL -> KungFu.Effect.POOL;
                    case DRAGON -> KungFu.Effect.DRAGONS;
                    case RAIN -> KungFu.Effect.RAIN;
                    default -> awake ? KungFu.Effect.WATER : KungFu.Effect.WIND;
                };
                Vec3 end = switch (effect) {
                    case WATER, WIND -> dir.scale(2.4);
                    case PALM, HEEL, SLAM -> dir;
                    case POOL, DRAGONS -> target.position();
                    default -> point;
                };
                yield new KungFu.Fx(effect,id,victim,tick,slot == 5 ? 32 : 10,
                        effect == KungFu.Effect.SLAM ? target.position() : eye,end);
            }
            case SANTORYU -> {
                int kind = switch (slot) {
                    case 1 -> 1;
                    case 3 -> 3;
                    case 4 -> 7;
                    case 5 -> SantoryuSkills.RUSH;
                    case 6 -> 8;
                    case 7 -> SantoryuSkills.DRAGON;
                    default -> 6;
                };
                yield new SantoryuSkills.Effect(kind,slot == 0 || slot == 2 ? eye : feet,
                        switch (slot) {
                            case 5 -> dir;
                            case 4 -> actor.getDeltaMovement();
                            case 6 -> feet;
                            default -> point;
                        },id);
            }
            case ENXADA -> {
                var visual = switch (slot) {
                    case 1,4 -> EnxadaNetwork.Visual.FURROW;
                    case 3 -> EnxadaNetwork.Visual.CHOP;
                    case 5 -> EnxadaNetwork.Visual.ROOT;
                    case 6 -> EnxadaNetwork.Visual.HOLE;
                    case 7 -> EnxadaNetwork.Visual.FOG;
                    case 8 -> EnxadaNetwork.Visual.CROW;
                    default -> EnxadaNetwork.Visual.SLASH;
                };
                yield new EnxadaNetwork.Effect(visual,id,slot == 8 ? 0 : victim,tick,slot >= 5 ? 32 : 10,
                        slot == 1 || slot == 4 ? feet : slot == 0 || slot == 2 ? eye : target.position(),
                        slot == 1 || slot == 4 ? target.position().subtract(feet) : dir,slot == 5 ? 2 : 0);
            }
            case MATERIA -> {
                var visual = switch (slot) {
                    case 1,4 -> MatterNetwork.Visual.SPARK;
                    case 2 -> MatterNetwork.Visual.HAND;
                    case 3 -> MatterNetwork.Visual.CROSS;
                    case 5 -> MatterNetwork.Visual.BOLT;
                    case 6 -> MatterNetwork.Visual.STRAIGHT_SLASH;
                    case 7 -> MatterNetwork.Visual.ANGEL;
                    default -> MatterNetwork.Visual.SLASH;
                };
                yield new MatterNetwork.Effect(visual,id,tick,12,slot == 1 ? point : eye,point,awake ? 2.2f : 1.3f);
            }
            case HIGHWOOD -> new Highwood.Fx(switch (slot) {
                case 1,2,3 -> Highwood.Effect.VOLLEY;
                case 4 -> Highwood.Effect.ROPE;
                case 5 -> Highwood.Effect.RAIN;
                case 6 -> Highwood.Effect.ARC;
                case 7 -> Highwood.Effect.BURST;
                default -> Highwood.Effect.SHOT;
            },id,slot == 2 ? 1 : 0,tick,9,slot == 5 ? point.add(0,7,0) : eye,point);
            case TEATRO -> throw new IllegalStateException("drawn by TeatroMob");
            case NUNCHAKU -> Nunchaku.mob(slot,id,tick,awake,MobStyles.opponent(actor) == null ? 0 : MobStyles.opponent(actor).strike%3,feet,eye,point);
            case BOXE -> Boxe.mob(slot,id,tick,awake,MobStyles.opponent(actor) == null ? 0 : MobStyles.opponent(actor).strike%3,feet,eye,point);
            case PISTOLAS -> Pistolas.mob(slot,id,tick,awake,MobStyles.opponent(actor) == null ? 0 : MobStyles.opponent(actor).strike%3,feet,eye,point);
            case BASTAO -> Bastao.mob(actor,slot,tick,awake,MobStyles.opponent(actor) == null ? 0 : MobStyles.opponent(actor).strike%3,feet,point);
            case YOYO -> Yoyo.mob(slot,id,victim,tick,awake,MobStyles.opponent(actor) == null ? 0 : MobStyles.opponent(actor).strike%3,feet,eye,point);
            case DIABLE -> throw new IllegalStateException("drawn by DiableMob");
            case FLOWERY -> throw new IllegalStateException("drawn by FloweryMob");
            case SAQUE -> throw new IllegalStateException("drawn by SaqueMob");
            case ESGRIMA -> new Esgrima.Fx(switch (slot) {
                case 1 -> Esgrima.Effect.DASH;
                case 2 -> Esgrima.Effect.PIERCE;
                case 3 -> Esgrima.Effect.WAVE;
                case 4 -> Esgrima.Effect.LAUNCH;
                case 5 -> Esgrima.Effect.REAP;
                case 6 -> Esgrima.Effect.LULL;
                case 7 -> Esgrima.Effect.HUSH;
                default -> Esgrima.Effect.THRUST;
            },id,victim,tick,slot == 5 ? 160 : 16,awake,slot >= 4 ? feet : eye,
                    slot == 5 ? new Vec3(pulse,actor.getYRot(),0) : slot == 6 ? new Vec3(10,0,0) : slot == 4 ? actor.getDeltaMovement() : point);
        };
        StyleVoices.lands(actor,style,move,awake,slot >= 5 ? target.position() : point);
        PacketDistributor.sendToPlayersTrackingEntity(actor, packet);
    }
}
