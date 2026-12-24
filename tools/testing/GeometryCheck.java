package fightingarts.client;
public final class GeometryCheck {
    public static void checkWaterPose(net.minecraft.world.entity.player.Player player) {
        if (AnimationRenderer.usesAirPose(player, true) || !AnimationRenderer.usesAirPose(player, false))
            throw new AssertionError("FA-SHARED-BASE FAIL submerged air poses must be limited to third person");
    }

    public static void checkGuardMouth() {
        var mc=net.minecraft.client.Minecraft.getInstance();
        var bones=java.util.Map.of("right_item2",new float[]{7,11,13},"head",new float[]{2,4,6},
                "body",new float[]{4,8,12},"root",new float[]{1,3,5});
        var neutral=new AnimationRenderer.Pose(bones,bones,bones);
        try {
            var method=AnimationRenderer.class.getDeclaredMethod("defensePose",net.minecraft.client.player.AbstractClientPlayer.class,
                    fightingarts.StyleState.class,AnimationRenderer.Pose.class,double.class,boolean.class);
            method.setAccessible(true);
            var pose=(AnimationRenderer.Pose)method.invoke(null,mc.player,StyleClient.local(),neutral,(double)mc.level.getGameTime(),false);
            if (pose==neutral || !pose.rotation().containsKey("right_arm")) throw new AssertionError("FA-DEFENSE FAIL missing guard pose");
            for (String bone:bones.keySet()) {
                if (!java.util.Arrays.equals(bones.get(bone),pose.position().get(bone))
                        || !java.util.Arrays.equals(bones.get(bone),pose.rotation().get(bone))
                        || !java.util.Arrays.equals(bones.get(bone),pose.scale().get(bone)))
                    throw new AssertionError("FA-DEFENSE FAIL changed mouth hierarchy " + bone);
            }
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    public static void clearStormPreview(){AwakeningStorm.clear();}
    public static double[] focusedStormBolt(java.util.UUID actor,double offset) {
        var strike=AwakeningStorm.schedule(actor.getLeastSignificantBits()).subList(0,2).stream()
                .max(java.util.Comparator.comparingDouble(s->Math.hypot(s.x(),s.z()))).orElseThrow();
        return new double[]{strike.start()+offset,strike.x(),strike.z()};
    }
    private static void stormAssert(boolean ok,String name){if(!ok)throw new AssertionError("FA-STORM FAIL "+name);}
    public static void checkStorm() {
        var strikes=AwakeningStorm.schedule(17);
        stormAssert(strikes.equals(AwakeningStorm.schedule(17)),"same synchronized seed gives identical strikes");
        for(double t=0;t<=5;t+=.002) {
            final double age=t;
            long count=strikes.stream().filter(s->s.active(age)).count();
            if(t<1.5)stormAssert(count==0,"no strikes before section two");
            if(t>=1.5 && t<2.9)stormAssert(count<=1,"only one strike at a time in section two");
            if(t>=3 && t<3.5)stormAssert(count>=8,"simultaneous half-second eruption");
            if(t>=3.5)stormAssert(count<=2,"at most two strikes after eruption");
        }
        for(var strike:strikes) {
            stormAssert(Math.hypot(strike.x(),strike.z())>=3,"strikes avoid the caster");
            stormAssert(strike.start()<=4,"frequency ends at four seconds");
            stormAssert(strike.active(strike.start()) && strike.active(strike.start()+.499)
                    && !strike.active(strike.start()+.5),"entire bolt cuts off exactly at half a second");
        }
        var source=new net.minecraft.world.phys.Vec3(3,7,0);
        var target=new net.minecraft.world.phys.Vec3(4,0,1);
        var first=AwakeningStorm.boltPath(source,target,17,0);
        var later=AwakeningStorm.boltPath(source,target,17,.25);
        stormAssert(first[0].equals(source) && first[first.length-1].distanceTo(target)<1e-9,"full bolt reaches ground immediately");
        stormAssert(first[9].distanceTo(later[9])>.01,"lightning shape animates");
        for(var point:later)stormAssert(Double.isFinite(point.lengthSqr()),"finite lightning geometry");
        stormAssert(AwakeningStorm.cloudOpacity(1.46)==1 && AwakeningStorm.cloudOpacity(5.4)==0,"cloud formation and dissipation");
        stormAssert(ScorchDecals.remainingOpacity(19.99,5)==1 && ScorchDecals.remainingOpacity(20,5)==1
                && ScorchDecals.remainingOpacity(20.75,5)==0,"soot holds for fifteen seconds after fire, then dissipates");
        double low=10,high=-10,minRadius=10,maxRadius=0;
        for(int i=0;i<80;i++) {
            var point=AwakeningEffects.moteOffset(i,.7,17);
            low=Math.min(low,point.y);high=Math.max(high,point.y);
            minRadius=Math.min(minRadius,point.horizontalDistance());maxRadius=Math.max(maxRadius,point.horizontalDistance());
            stormAssert(AwakeningEffects.moteOffset(i,1.46,17).distanceTo(new net.minecraft.world.phys.Vec3(0,.98,0))<1e-9,"every mote absorbed by 1.46 seconds");
        }
        stormAssert(high>1.85 && low<.25 && maxRadius<1 && maxRadius-minRadius>.35,"close noncylindrical orbits cover head and feet");
        var surfaces=ScorchDecals.project(new net.minecraft.world.phys.Vec3(240.5,100,-270.5),2);
        stormAssert(surfaces.stream().anyMatch(f->Math.abs(f.y()-99.5)<1e-9)
                && surfaces.stream().anyMatch(f->Math.abs(f.y()-100)<1e-9),"soot follows slab/stair collision tops");
        stormAssert(surfaces.stream().noneMatch(f->f.block().getX()==242 && f.block().getZ()==-270),"no soot spanning the open hole");
        System.out.println("FA-STORM PASS synchronized strike schedule, whole animated bolts, safe radius, cloud fade, soot lifetime, terrain projection and close spherical orbits");
    }
    public static void checkFirstPersonAttacks(net.minecraft.client.multiplayer.ClientLevel level) {
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"StandingTest");
        var standing = new net.minecraft.client.player.RemotePlayer(level,profile);
        var crouched = new net.minecraft.client.player.RemotePlayer(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"CrouchedTest"));
        standing.setOnGround(true);
        crouched.setOnGround(true);
        crouched.setPose(net.minecraft.world.entity.Pose.CROUCHING);

        long now = level.getGameTime();
        for (int combo=1; combo<=3; combo++) {
            long start = now-60+combo;
            var standingState = new fightingarts.StyleState(standing.getUUID(),"ACTIVE",now-40,combo,start,java.util.List.of());
            var crouchedState = new fightingarts.StyleState(crouched.getUUID(),"ACTIVE",now-40,combo,start,java.util.List.of());
            AnimationRenderer.recordFirstPersonAttack(standing,null,standingState);
            AnimationRenderer.recordFirstPersonAttack(crouched,null,crouchedState);
            AnimationRenderer.resetHandBlend(standing);
            AnimationRenderer.resetHandBlend(crouched);
            try {
                AnimationRenderer.skillLanded(standing);
                AnimationRenderer.sampleFirstPersonPose(standing,standingState,.25f);
                AnimationRenderer.sampleFirstPersonPose(crouched,crouchedState,.25f);
                var normal = AnimationRenderer.sampleFirstPersonPose(standing,standingState,3.25f);
                var low = AnimationRenderer.sampleFirstPersonPose(crouched,crouchedState,3.25f);
                if ((combo!=1) != AnimationRenderer.firstPersonStriking(standing,true)
                        || (combo!=2) != AnimationRenderer.firstPersonStriking(standing,false))
                    throw new AssertionError("FA-CROUCH-ATTACK FAIL expected hands for combo " + combo);
                for (String bone : combo == 3 ? java.util.List.of("right_arm","left_arm")
                        : java.util.List.of(combo == 1 ? "right_arm" : "left_arm")) {
                    if (normal == null || low == null || !java.util.Arrays.equals(normal.transform(bone),low.transform(bone)))
                        throw new AssertionError("FA-CROUCH-ATTACK FAIL combo " + combo + " " + bone);
                }
            } finally {
                AnimationRenderer.clearFirstPersonStrikes(standing);
                AnimationRenderer.clearFirstPersonStrikes(crouched);
            }
        }
        var combo = new fightingarts.StyleState(standing.getUUID(),"ACTIVE",now-70,1,now-10,java.util.List.of());
        var falling = new fightingarts.StyleState(standing.getUUID(),"ACTIVE",now-70,0,now-10,java.util.List.of(),
                -1,now-10,false,fightingarts.StyleMode.SIMPLE);
        AnimationRenderer.recordFirstPersonAttack(standing,null,combo);
        AnimationRenderer.recordFirstPersonAttack(standing,combo,falling);
        AnimationRenderer.sampleFirstPersonPose(standing,falling,.25f);
        AnimationRenderer.sampleFirstPersonPose(standing,falling,80.25f);
        if (!AnimationRenderer.firstPersonStriking(standing,true) || !AnimationRenderer.firstPersonStriking(standing,false))
            throw new AssertionError("FA-CROUCH-ATTACK FAIL a confirmed falling hit starts with both arms and survives a frame stall");
        AnimationRenderer.clearFirstPersonStrikes(standing);

        AnimationRenderer.resetHandBlend(standing);
        var repeat = new fightingarts.StyleState(standing.getUUID(),"ACTIVE",now-70,1,now,java.util.List.of());
        AnimationRenderer.recordFirstPersonAttack(standing,null,combo);
        AnimationRenderer.recordFirstPersonAttack(standing,combo,repeat);
        var firstPose = AnimationRenderer.sampleFirstPersonPose(standing,repeat,.25f).transform("right_arm");
        var intermediatePose = AnimationRenderer.sampleFirstPersonPose(standing,repeat,3.25f).transform("right_arm");
        var restartedPose = AnimationRenderer.sampleFirstPersonPose(standing,repeat,6.25f).transform("right_arm");
        if (java.util.Arrays.equals(firstPose,intermediatePose) || !java.util.Arrays.equals(firstPose,restartedPose))
            throw new AssertionError("FA-CROUCH-ATTACK FAIL queued attacks show motion and restart the same arm at frame zero");
        AnimationRenderer.clearFirstPersonStrikes(standing);
        System.out.println("FA-CROUCH-ATTACK PASS delayed combos, landing, crouching, falling hit and same-arm restart");
    }

    public static boolean liveFirstPersonStrike(net.minecraft.client.player.AbstractClientPlayer player) {
        return AnimationRenderer.firstPersonStriking(player,false) || AnimationRenderer.firstPersonStriking(player,true);
    }

    public static void checkMovingAttacks(net.minecraft.client.multiplayer.ClientLevel level) {
        for (boolean sprinting : new boolean[]{false, true}) {
            var walking = movingPlayer(level, sprinting);
            var attacking = movingPlayer(level, sprinting);
            long now = level.getGameTime();
            var idle = new fightingarts.StyleState(attacking.getUUID(), "ACTIVE", now, 0, -1, java.util.List.of());
            var hit = new fightingarts.StyleState(attacking.getUUID(), "ACTIVE", now, 1, now + 6, java.util.List.of());
            AnimationRenderer.STATES.put(walking.getUUID(),
                    new fightingarts.StyleState(walking.getUUID(), "ACTIVE", now, 0, -1, java.util.List.of()));
            boolean torsoMoving = false, headMoving = false, attackRotating = false;
            float lastTorso = Float.NaN, lastHead = Float.NaN;
            try {
                for (int frame = 0; frame < 16; frame++) {
                    AnimationRenderer.STATES.put(attacking.getUUID(), frame < 6 ? idle : hit);
                    AnimationRenderer.updateFirstPerson(walking, frame + .25f);
                    AnimationRenderer.updateFirstPerson(attacking, frame + .25f);
                    float[] torso = AnimationRenderer.transform(attacking.getUUID(), "body");
                    float[] head = AnimationRenderer.transform(attacking.getUUID(), "head");
                    float[] walkTorso = AnimationRenderer.transform(walking.getUUID(), "body");
                    float[] walkHead = AnimationRenderer.transform(walking.getUUID(), "head");
                    for (int axis = 0; axis < 3; axis++) {
                        if (Math.abs(torso[axis] - walkTorso[axis]) > .00001f || Math.abs(head[axis] - walkHead[axis]) > .00001f)
                            throw new AssertionError("FA-GAIT FAIL attack interrupted the stride at frame " + frame);
                        if (head[axis + 3] != 0) throw new AssertionError("FA-GAIT FAIL attack changed head aim");
                    }
                    if (frame >= 6) {
                        torsoMoving |= Math.abs(torso[1] - lastTorso) > .01f;
                        headMoving |= Math.abs(head[1] - lastHead) > .01f;
                        attackRotating |= Math.abs(torso[4] - walkTorso[4]) > .1f;
                    }
                    lastTorso = torso[1];
                    lastHead = head[1];
                }
                if (!torsoMoving || !headMoving || !attackRotating)
                    throw new AssertionError("FA-GAIT FAIL missing stride translation or attack rotation, sprinting=" + sprinting);
            } finally {
                for (var player : java.util.List.of(walking, attacking)) {
                    AnimationRenderer.STATES.remove(player.getUUID());
                    AnimationRenderer.updateFirstPerson(player, 0);
                }
            }
        }
        System.out.println("FA-GAIT PASS walk/run torso and head positions continue through attack transitions");
    }

    private static net.minecraft.client.player.RemotePlayer movingPlayer(net.minecraft.client.multiplayer.ClientLevel level,
                                                                          boolean sprinting) {
        var player = new net.minecraft.client.player.RemotePlayer(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "GaitTest"));
        player.setPos(0, 100, 0);
        player.setOnGround(true);
        player.setSprinting(sprinting);
        player.zo = sprinting ? -.28 : -.215;
        return player;
    }

    public static void checkSwordTrails(net.minecraft.client.player.AbstractClientPlayer player) {
        var id = player.getUUID();
        var original = AnimationRenderer.STATES.get(id);
        long now = player.level().getGameTime();
        try {
            var field = WorldEffects.class.getDeclaredField("swordHistory");
            field.setAccessible(true);
            var histories = (java.util.Deque<?>[])field.get(null);
            try {
                for (int combo = 1; combo <= 3; combo++) {
                    for (var history : histories) history.clear();
                    AnimationRenderer.STATES.put(id,
                            new fightingarts.StyleState(id, "ACTIVE", now - 20, combo, now - 3, java.util.List.of()));
                    for (int sword = 0; sword < histories.length; sword++) {
                        WorldEffects.recordSwordGeometry(player, sword, 0, new org.joml.Vector3f(),
                                new org.joml.Vector3f(0, 1, 0));
                        boolean expected = sword == 0 && combo != 2 || sword == 1 && combo != 1;
                        if ((!histories[sword].isEmpty()) != expected)
                            throw new AssertionError("FA-SWORD-TRAIL FAIL combo " + combo + ", sword " + sword);
                    }
                }
            } finally {
                for (var history : histories) history.clear();
                AnimationRenderer.STATES.put(id, original);
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
        System.out.println("FA-SWORD-TRAIL PASS only the striking swords record trails for each combo");
    }

    public static void check(){
        var mc=net.minecraft.client.Minecraft.getInstance();
        checkFirstPersonAttacks(mc.level);
        var eye=mc.player.getEyePosition();
        var patches=MoonSurface.project(eye,eye.add(net.minecraft.world.phys.Vec3.directionFromRotation(0,mc.player.getYRot()).scale(4.24)));
        long faces=patches.stream().map(fightingarts.MoonSlashSurface.Patch::normal).distinct().count();
        if(faces<2)throw new AssertionError("FA-GEOMETRY FAIL corner has "+faces+" face orientations");
        double near=patches.stream().flatMap(p->p.vertices().stream()).mapToDouble(v->v.position().z).min().orElseThrow();
        double far=patches.stream().flatMap(p->p.vertices().stream()).mapToDouble(v->v.position().z).max().orElseThrow();
        if(far-near<.9)throw new AssertionError("FA-GEOMETRY FAIL missing depth projection");
        int[] vertices=new int[3];
        double[] ages={2,8,16.5};
        for(int i=0;i<ages.length;i++) {
            int index=i;
            var pen=new fightingarts.client.fx.Pen((pass,x,y,z,color,u,v,mode,seed,gone,wide,nx,ny,nz)->{
                if(!Float.isFinite(x+y+z+nx+ny+nz))throw new AssertionError("FA-SLASH FAIL nonfinite mesh");
                vertices[index]++;
            },eye,new net.minecraft.world.phys.Vec3(1,0,0),new net.minecraft.world.phys.Vec3(0,1,0),new net.minecraft.world.phys.Vec3(0,0,1),0);
            fightingarts.client.fx.SantoryuFx.finishInside(pen,ages[i]);
        }
        if(vertices[0]<300 || vertices[1]<300 || vertices[2]!=0)
            throw new AssertionError("FA-SLASH FAIL the three cuts must cross the view and end, vertices "+java.util.Arrays.toString(vertices));
        System.out.println("FA-SLASH PASS three cuts cross the first person view and end on time");
        System.out.println("FA-GEOMETRY PASS faces="+faces+" depth="+(far-near));
    }

}
