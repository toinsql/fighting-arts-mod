package fightingarts;

import java.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Run mob arrows through the same collision, steering and ricochet integrator as HighwoodFlight. */
final class MobFlight {
    static final String TAG = "fightingarts_mob_arrow";
    private static final Map<AbstractArrow,Shot> active = new IdentityHashMap<>();

    static void remove(AbstractArrow arrow) { active.remove(arrow); }

    static void fire(FighterGoal goal, MobTechnique move, Vec3 point, boolean awake, double damage) {
        var actor = goal.mob;
        int count = move.slot()==1 ? (awake ? 8 : 3) : 1;
        int rebounds = move.slot()==3 ? (awake ? 12 : 3) : 0;
        boolean rain = move.slot()==5;
        var lock = goal.marked > goal.level.getGameTime() ? goal.enemy : null;
        Vec3 from = actor.getEyePosition();
        if (rain) {
            var roof = HighwoodFlight.clip(actor,point,point.add(0,8,0));
            from = roof.getLocation().add(0,-.25,0);
            if (from.y <= point.y + .5) return;
        }
        Vec3 forward = point.subtract(from).normalize();
        for (int i=0;i<count;i++) {
            float yaw = (float)Math.toRadians((i-(count-1)*.5)*(count==8?4:6));
            var velocity = forward.yRot(yaw).scale(Highwood.SHOT_SPEED);
            var arrow = ((ArrowItem)Items.ARROW).createArrow(goal.level,new ItemStack(Items.ARROW),actor,new ItemStack(Items.BOW));
            arrow.pickup=AbstractArrow.Pickup.DISALLOWED;
            arrow.setPos(from);
            arrow.shoot(velocity.x,velocity.y,velocity.z,(float)velocity.length(),0);
            arrow.setDeltaMovement(velocity);
            arrow.addTag(TAG);
            if (goal.level.addFreshEntity(arrow)) active.put(arrow,new Shot(goal,
                    new HighwoodFlight.Path(from,velocity,rebounds,lock),(float)damage,move.slot(),new HashSet<>()));
        }
    }

    private record Shot(FighterGoal owner,HighwoodFlight.Path path,float damage,int slot,Set<UUID> hit) {}

    static void advance(AbstractArrow arrow) {
        var shot = active.get(arrow);
        if (shot == null || shot.owner.mob.isRemoved() || shot.owner.level != arrow.level() || ++arrow.tickCount > 80) {
            remove(arrow);
            arrow.discard();
            return;
        }
        var goal = shot.owner;
        var actor = goal.mob;
        var path = shot.path;
        for (var leg : path.step(actor)) {
            var target = leg.enemy();
            if (target != null && shot.hit.add(target.getUUID())) {
                if (Bodies.hurt(target,actor.damageSources().arrow(arrow,actor),shot.damage)) {
                    if (shot.slot==2) target.igniteForSeconds(3);
                    if (MobStyles.opponent(actor)==goal) goal.reward(shot.slot,goal.level.getGameTime());
                }
            }
            if (leg.rebound() || target != null || leg.wall()!=null)
                PacketDistributor.sendToPlayersTrackingEntity(actor,new Highwood.Fx(Highwood.Effect.IMPACT,
                        actor.getId(),shot.slot==2?1:0,goal.level.getGameTime(),9,leg.to(),path.velocity.normalize()));
        }
        arrow.setPos(path.pos);
        arrow.setDeltaMovement(path.velocity);
        if (path.done) {
            remove(arrow);
            arrow.discard();
        }
    }
}
