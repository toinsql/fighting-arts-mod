package fightingarts;

import java.nio.file.*;
import java.util.List;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import static fightingarts.Highwood.*;

final class HighwoodFocusCheck {
    private static final Minecraft mc=Minecraft.getInstance();
    private static volatile int tick=Integer.MIN_VALUE;
    private static int last=-1;
    private static final java.util.concurrent.ExecutorService writer=java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final java.util.List<java.util.concurrent.Future<?>> writes=new java.util.ArrayList<>();
    private static double height;
    private static net.minecraft.world.entity.animal.IronGolem target;

    static void install() {
        FixtureCommands.prepareAfterClearingKit(p->{
            var w=p.serverLevel();
            p.setGameMode(GameType.SURVIVAL);
            w.setDayTime(2000);
            w.setWeatherParameters(10000,0,false,false);
            for(var b:BlockPos.betweenClosed(-12,99,-8,12,99,25))
                w.setBlockAndUpdate(b,Blocks.GRASS_BLOCK.defaultBlockState());
            for(int x=-12;x<=12;x+=4) {
                for(int y=100;y<105;y++) w.setBlockAndUpdate(new BlockPos(x,y,21),Blocks.SPRUCE_LOG.defaultBlockState());
                for(var b:BlockPos.betweenClosed(x-2,104,19,x+2,106,23))
                    w.setBlockAndUpdate(b,Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true));
            }
            for(int x:new int[]{-6,6}) for(int z=1;z<=17;z+=4)
                for(int y=100;y<105;y++) w.setBlockAndUpdate(new BlockPos(x,y,z),
                        (y==104?Blocks.LANTERN:Blocks.STONE_BRICKS).defaultBlockState());
            for(var b:BlockPos.betweenClosed(-3,100,-6,3,102,-1))
                w.setBlockAndUpdate(b,Blocks.STONE_BRICKS.defaultBlockState());
            var kit=StyleWeapons.of(p);
            kit.setItem(0,new ItemStack(Items.BOW));
            var bag=new ItemStack(QUIVER.get());
            bag.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.ARROW,32))));
            kit.setItem(1,bag);
            kit.setChanged();
            home(p);
            tick=-180;
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,(PlayerTickEvent.Post e)->{
            if(tick==Integer.MIN_VALUE || !(e.getEntity() instanceof ServerPlayer p)) return;
            int t=++tick;
            if(t==-100) StyleService.toggle(p,StyleMode.SIMPLE);
            // Compile the post effect before the measured jump on software OpenGL.
            if(t==-30) HighwoodSkills.input(p,DRAW);
            if(t==40) HighwoodSkills.input(p,CANCEL);
            if(t<85 || t>225) return;
            int age=(t-85)%72;
            var s=HighwoodSkills.state(p);
            // doTick simulates gravity before the connection restores the accepted position.
            // yo is the height saved by the connection immediately before doTick.
            switch(age) {
                case 0 -> {
                    home(p);
                    if(target!=null) target.discard();
                    target=EntityType.IRON_GOLEM.create(p.serverLevel());
                    target.setNoAi(true);
                    target.moveTo(.5,100,13.5,180,0);
                    p.serverLevel().addFreshEntity(target);
                }
                case 14 -> { p.setDeltaMovement(0,.42,.45); p.hurtMarked=true; }
                case 17 -> HighwoodSkills.input(p,DRAW);
                case 22 -> {
                    height=p.yo;
                    check(s.focusEnd>p.level().getGameTime(),"focus active");
                }
                case 28 -> {
                    // Leave room for the chase camera as the archer lands.
                    if(t>157) for(var b:BlockPos.betweenClosed(-3,100,-6,3,102,-1))
                        p.serverLevel().setBlockAndUpdate(b,Blocks.AIR.defaultBlockState());
                }
                case 34 -> {
                    System.out.println("[QA] Highwood drop over 12 ticks: "+(height-p.yo));
                    check(Math.abs(height-p.yo)<.65 && !p.onGround(),"slow descent");
                    HighwoodSkills.input(p,RELEASE);
                    check(s.action==RELEASE && s.focusEnd==0,"shot");
                }
                case 58 -> {
                    check(p.onGround(),"landed");
                    HighwoodSkills.input(p,AIM);
                }
                case 68 -> {
                    if(t>200) {
                        mc.execute(()->{
                            writer.shutdown();
                            try { for(var write:writes) write.get(); }
                            catch(Exception ex) { throw new IllegalStateException(ex); }
                            System.out.println("FA-REVIEW PASS HighwoodFocusCheck frames="+writes.size());
                            mc.stop();
                        });
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->{
            if(tick==Integer.MIN_VALUE || mc.player==null) return;
            if(mc.screen!=null) mc.setScreen(null);
            mc.getToasts().clear();
            mc.options.setCameraType(tick<157 && (tick<-35 || tick>5)?CameraType.FIRST_PERSON:CameraType.THIRD_PERSON_BACK);
            mc.player.setXRot((float)Math.toDegrees(Math.atan2(mc.player.getEyeY()-101.6,13.5-mc.player.getZ())));
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e)->{
            int t=tick;
            if(t<85 || t==last || t>=225 || writer.isShutdown()) return;
            last=t;
            var image=Screenshot.takeScreenshot(mc.getMainRenderTarget());
            writes.add(writer.submit(()->{
                try(image) {
                    Files.createDirectories(Path.of("screenshots"));
                    image.writeToFile(Path.of("screenshots","focus-"+t+".png"));
                }
                return null;
            }));
        });
    }
    private static void home(ServerPlayer p) {
        p.connection.teleport(.5,103,-.6,0,12);
        p.setDeltaMovement(0,0,0);
        p.fallDistance=0;
    }
    private static void check(boolean ok,String message) {
        if(!ok) throw new AssertionError("FA-HIGHWOOD "+tick+" "+message);
    }
}
