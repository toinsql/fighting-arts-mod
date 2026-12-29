package fightingarts;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import static fightingarts.Atlas.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:AtlasCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=AtlasCheck. Os numeros vem de Atlas.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class AtlasCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 BASE = new Vec3(411.5, 105, -290.5);
    private record Step(int after, String name, Consumer<ServerPlayer> act) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static volatile boolean ready, done;
    private static boolean reported;
    private static final int sample=Integer.parseInt(System.getenv("FA_STYLE"));
    private static final School card=BOOK.get(sample>=451?45:sample);
    private static String item() {
        return switch(sample) {
            case 451 -> "arsenal:heavy_crossbow";
            case 452 -> "arsenal:dual_crossbow";
            case 453 -> "arsenal:scatter_crossbow";
            default -> card.item();
        };
    }
    private static volatile String shot;
    private static ServerPlayer actor;
    private static int at, left;
    private static Mob target, other;

    private static void then(int wait, String name, Consumer<ServerPlayer> act) { STEPS.add(new Step(wait, name, act)); }

    private static void require(boolean ok, String what) {
        if (!ok) throw new AssertionError("FA-ATLAS FAIL " + what);
    }

    private static Mob cow(ServerPlayer p, double x, double z) {
        var cow = EntityType.COW.create(p.serverLevel());
        cow.setNoAi(true);
        cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        cow.setHealth(500);
        cow.setPos(BASE.add(x, 0, z));
        p.serverLevel().addFreshEntity(cow);
        return cow;
    }

    /** Jogador no lugar, energia cheia, recargas zeradas, um alvo na frente e outro 11 blocos para o lado. */
    private static void fresh(ServerPlayer p, double distance) {
        p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        AtlasSkills.reset(p);
        SantoryuSkills.debugReset(p);
        p.removeAllEffects();
        if (target != null) target.discard();
        if (other != null) other.discard();
        target = cow(p, 0, distance);
        other = cow(p, 11, distance);
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    /** O alvo perdeu exatamente isto, em vezes o dano da arma. */
    private static void lost(ServerPlayer p, double swords, String what) {
        double took = (500 - target.getHealth()) / power(p);
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] atlas %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        AtlasSkills.input(p, key);
        require(before - SantoryuSkills.energy(p) == card.moves()[key-1].energy(), "custo da tecla " + key + ": " + (before - SantoryuSkills.energy(p)));
    }

    static void install() {
        script();
        FixtureCommands.prepareAfterClearingKit(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().setItem(8,new ItemStack(net.minecraft.world.item.Items.ARROW,64));
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            for (var b : BlockPos.betweenClosed(396, 104, -306, 428, 122, -262))
                p.level().setBlockAndUpdate(b, b.getY() == 104 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
            require(Atlas.weapon(FloodbornGear.sample(item())), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(FloodbornGear.sample(item())), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, FloodbornGear.sample(item()));
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.ATLAS, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] atlas " + step.name);
            step.act.accept(actor);
            if (++at == STEPS.size()) done = true;
            else left = STEPS.get(at).after;
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (MC.player == null) return;
            MC.options.pauseOnLostFocus = false;
            if (MC.player.tickCount >= 10 && MC.screen == null) ready = true;
            if (MC.screen != null && !MC.player.isDeadOrDying()) MC.setScreen(null);
            if(shot!=null) {
                net.minecraft.client.Screenshot.grab(new java.io.File("."), "atlas"+sample+"-"+shot+".png", MC.getMainRenderTarget(), text->System.out.println(text.getString()));
                shot=null;
            }
            if (done && !reported) {
                reported = true;
                System.out.println("FA-REVIEW PASS Atlas " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.ATLAS && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples só tem manobra", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            AtlasSkills.input(p, THRUST);
            require(!AtlasSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(70, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(18,"básico isolado",p->{ if(card.number()==45) require(p.getInventory().getItem(8).getCount()==(sample==453?61:63),"munição"); require(target.getHealth()<500,"sem dano básico"); require(other.getHealth()==500,"colateral"); });
        for(int key:new int[]{1,2,3,4}) check(key);
        then(28,"parede",p->{
            fresh(p,3);
            p.level().setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,1)),Blocks.STONE.defaultBlockState());
            StyleService.attack(p,false);
        });
        then(18,"bloqueio",p->{
            require(target.getHealth()==500,"atravessou parede");
            p.level().setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,1)),Blocks.AIR.defaultBlockState());
        });
        then(25, "prioridade", p -> {
            fresh(p,3);
            var inv = p.getInventory();
            inv.setItem(0,new ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE));
            inv.setItem(32,new ItemStack(CombatConsumables.AURORA.get()));
            require(CombatConsumables.firstSlot(inv) == 0 && CombatConsumables.firstSlot(inv,true) == 32,"Shift Q");
            CombatConsumables.setHeld(p,true,true);
        });
        then(6, "interromper", p -> {
            CombatConsumables.setHeld(p,false);
            require(!p.getInventory().getItem(32).isEmpty(),"gastou cedo");
            CombatConsumables.setHeld(p,true,true);
        });
        then(32, "despertar", p -> {
            require(p.getInventory().getItem(32).isEmpty() && p.getInventory().getItem(0).getCount() == 1,"consumo");
            StyleService.toggle(p, StyleMode.AWAKENED);
        });
        then(Atlas.duration(StyleService.AWAKENING,StyleMode.AWAKENED)+6,"ativo",p -> active(p,StyleMode.AWAKENED));
        for(int key=1;key<=7;key++) check(key);
        then(9,"ordem",p->{
            AtlasSkills.input(p,9);
            if(card.number()==21 || card.number()==15) AtlasSkills.input(p,1);
        });
        then(5,"confirmar 7",p->{
            var kit=AtlasSkills.of(p);
            if(kit instanceof Form9 bamboo) require(bamboo.launchTick>=0,"anéis não lançados");
            if(kit instanceof Form15 sai) require(sai.gate==1,"guarda incorreta");
            if(kit instanceof Form21 general) require(general.orders.equals(List.of(1)),"ordem perdida");
            if(kit instanceof Form22 gate) require(gate.turned,"portão não girou");
            if(kit instanceof Form24 sea) require(sea.breach>0,"mergulho perdido");
            if(kit instanceof Form34 smith) require(smith.part==1,"máquina incorreta");
            if(kit instanceof Form38 twin) require(twin.spin==-1,"sentido do giro");
            if(kit instanceof Form40 ring) require(ring.aligned,"soltura na janela dourada");
            if(kit instanceof Form45 base) require(Integer.bitCount(base.orders)==1 && base.taps==1,"disparo de torre");
            long before=AtlasSkills.peek(p).start();
            int energy=SantoryuSkills.energy(p);
            AtlasSkills.input(p,7);
            require(AtlasSkills.peek(p).start()<before || card.number()==40 && ((Form40)AtlasSkills.of(p)).aligned,"confirmação não adiantou o relógio");
            require(energy==SantoryuSkills.energy(p),"segunda cobrança");
        });
        then(10,"desfecho",p->{ shot="impacto"; require(other.getHealth()==500,"colateral final"); });
        then(24,"encerrar",p->{
            require(!AtlasSkills.busy(p),"técnica travada");
            StyleWeapons.of(p).setItem(0,ItemStack.EMPTY);
        });
        then(8,"limpeza",p->require(!AtlasSkills.busy(p),"ação sem arma"));
    }
    private static void check(int key) {
        then(52,"tecla "+key,p->{
            fresh(p,2.1);
            press(p,key);
            require(AtlasSkills.peek(p).action()==key,"ação "+key);
            MC.execute(()->MC.options.setCameraType(key>=4?net.minecraft.client.CameraType.THIRD_PERSON_BACK:net.minecraft.client.CameraType.FIRST_PERSON));
        });
        then(key==7?24:10,"contato",p->{
            if(key==7) AtlasSkills.input(p,8);
            if(StyleService.current(p).mode()==StyleMode.AWAKENED) shot="skill"+key;
            if(key==7) require(AtlasSkills.of(p).kit.number()==card.number(),"forma incorreta");
            if(key==1) {
                int before=SantoryuSkills.energy(p);
                AtlasSkills.input(p,1);
                require(before==SantoryuSkills.energy(p),"recarga");
            }
            require(other.getHealth()==500,"alvo lateral");
        });
    }
}
