package fightingarts.preview;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

@Mod(value = AnimationPreview.MOD_ID, dist = Dist.CLIENT)
public final class AnimationPreview {
    public static final String MOD_ID = "fa_animation_preview";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Path BRIDGE = Path.of(System.getProperty("user.home"), ".fightingarts-animation-preview");
    private static final Path REQUEST = BRIDGE.resolve("request.json");
    private static final long BYTE_LIMIT = 20L * 1024 * 1024;
    private static final ExecutorService READER = Executors.newSingleThreadExecutor(task -> {
        var thread = new Thread(task, "Blockbench animation preview");
        thread.setDaemon(true);
        return thread;
    });
    private static final String KEY_CATEGORY = "key.categories.fa_animation_preview";
    private static final KeyMapping PAUSE = new KeyMapping("key.fa_animation_preview.pause", GLFW.GLFW_KEY_KP_5, KEY_CATEGORY);
    private static final KeyMapping REPLAY = new KeyMapping("key.fa_animation_preview.replay", GLFW.GLFW_KEY_KP_4, KEY_CATEGORY);
    private static final KeyMapping STOP = new KeyMapping("key.fa_animation_preview.stop", GLFW.GLFW_KEY_KP_6, KEY_CATEGORY);

    private static Session active;
    private static CompletableFuture<Message> incoming;
    private static FileStamp lastFile;
    private static String lastMessage;
    private static int tick;

    public AnimationPreview(IEventBus modBus) {
        modBus.addListener(AnimationPreview::registerKeys);
        NeoForge.EVENT_BUS.addListener(AnimationPreview::tick);
        NeoForge.EVENT_BUS.addListener(AnimationPreview::registerCommands);
        NeoForge.EVENT_BUS.addListener(AnimationPreview::thirdPerson);
        NeoForge.EVENT_BUS.addListener(AnimationPreview::fov);
        NeoForge.EVENT_BUS.addListener(AnimationPreview::angles);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(PAUSE);
        event.register(REPLAY);
        event.register(STOP);
    }

    private static void registerCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("animation_preview")
                .then(Commands.literal("pause").executes(ctx -> pause()))
                .then(Commands.literal("replay").executes(ctx -> replay()))
                .then(Commands.literal("stop").executes(ctx -> stop(true)))
                .then(Commands.literal("first").executes(ctx -> view(CameraType.FIRST_PERSON)))
                .then(Commands.literal("third").executes(ctx -> view(CameraType.THIRD_PERSON_BACK))));
    }

    private static void tick(ClientTickEvent.Post event) {
        var game = Minecraft.getInstance();
        if (active != null && (game.player != active.player || game.level != active.level)) stop(false);
        if (game.player == null || game.level == null) return;
        if (incoming != null && incoming.isDone()) {
            var message = incoming.getNow(null);
            incoming = null;
            if (message != null && !message.id().equals(lastMessage)) {
                lastMessage = message.id();
                receive(game, message);
            }
        }
        if (++tick % 4 == 0 && incoming == null) incoming = CompletableFuture.supplyAsync(AnimationPreview::read, READER);
        while (PAUSE.consumeClick()) if (active != null) pause();
        while (REPLAY.consumeClick()) if (active != null) replay();
        while (STOP.consumeClick()) if (active != null) stop(true);
        if (active != null && active.play && active.clip.loop().equals("once")
                && active.time(0) > active.clip.length() + 0.05f) stop(false);
    }

    private record FileStamp(java.nio.file.attribute.FileTime modified, Object key, long size) {}
    private record Message(String id, PreviewClip clip, boolean stop, String error) {}

    private static Message read() {
        String id = "";
        try {
            if (!Files.isRegularFile(REQUEST)) return null;
            var stat = Files.readAttributes(REQUEST, BasicFileAttributes.class);
            var stamp = new FileStamp(stat.lastModifiedTime(), stat.fileKey(), stat.size());
            if (stamp.equals(lastFile)) return null;
            if (stat.size() > BYTE_LIMIT) {
                lastFile = stamp;
                return null;
            }
            String json = Files.readString(REQUEST);
            lastFile = stamp;
            var data = JsonParser.parseString(json).getAsJsonObject();
            id = java.util.UUID.fromString(data.get("id").getAsString()).toString();
            long age = System.currentTimeMillis() - data.get("sent").getAsLong();
            if (age < -10000 || age > 120000) return null;
            if (data.get("version").getAsInt() != 1) return new Message(id, null, false, "Versão de prévia incompatível.");
            if (data.has("stop") && data.get("stop").getAsBoolean()) return new Message(id, null, true, null);
            return new Message(id, PreviewClip.parse(data.getAsJsonObject("clip")), false, null);
        } catch (IOException error) {
            // Windows may briefly hold the path while the next request is being published.
            return null;
        } catch (RuntimeException error) {
            LOGGER.warn("Invalid Blockbench animation preview", error);
            return new Message(id, null, false, "O Minecraft recebeu uma prévia inválida.");
        }
    }

    private static void receive(Minecraft game, Message message) {
        String text = message.error();
        try {
            if (message.stop()) {
                stop(false);
                text = "Prévia do Minecraft encerrada.";
            } else if (message.clip() != null) {
                install(game, message.clip());
                text = "Minecraft exibindo " + message.clip().name();
            }
        } catch (IOException | RuntimeException error) {
            LOGGER.warn("Could not install Blockbench animation preview", error);
            text = "O Minecraft não conseguiu abrir as texturas da prévia.";
        }
        if (text != null) {
            say(text);
            acknowledge(message.id(), text);
        }
    }

    private static void acknowledge(String id, String text) {
        if (id.isEmpty()) return;
        READER.execute(() -> {
            var json = new JsonObject();
            json.addProperty("id", id);
            json.addProperty("message", text);
            Path file = BRIDGE.resolve("status-" + id + ".tmp");
            try {
                Files.writeString(file, json.toString());
                var status = BRIDGE.resolve("status.json");
                try {
                    Files.move(file, status, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(file, status, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException error) {
                LOGGER.debug("Could not acknowledge animation preview", error);
            } finally {
                try { Files.deleteIfExists(file); } catch (IOException ignored) {}
            }
        });
    }

    private static void install(Minecraft game, PreviewClip clip) throws IOException {
        var images = new NativeImage[clip.textures().length];
        try {
            for (int i = 0; i < images.length; i++) {
                if (clip.textures()[i].length == 0) {
                    images[i] = new NativeImage(1, 1, true);
                    images[i].setPixelRGBA(0, 0, -1);
                } else {
                    images[i] = NativeImage.read(clip.textures()[i]);
                }
            }
            var camera = active == null ? game.options.getCameraType() : active.originalCamera;
            if (active != null) releaseTextures(game, active.clip.textures().length);
            for (int i = 0; i < images.length; i++) {
                game.getTextureManager().register(texture(i), new DynamicTexture(images[i]));
                images[i] = null;
            }
            active = new Session(game.player, game.level, camera, clip);
            if (clip.view().equals("first")) view(CameraType.FIRST_PERSON);
            if (clip.view().equals("third")) view(CameraType.THIRD_PERSON_BACK);
            LOGGER.info("Blockbench preview '{}' loaded ({} poses, {} faces)", clip.name(), clip.frames().length, clip.quads().length);
        } finally {
            for (var image : images) if (image != null) image.close();
        }
    }

    private static void releaseTextures(Minecraft game, int count) {
        for (int i = 0; i < count; i++) game.getTextureManager().release(texture(i));
    }

    private static ResourceLocation texture(int id) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, "preview/" + id);
    }

    private static int view(CameraType type) {
        if (active == null) return inactive();
        Minecraft.getInstance().options.setCameraType(type);
        return 1;
    }

    private static int pause() {
        if (active == null) return inactive();
        active.position = active.playbackTime(0);
        active.startTick = active.player.tickCount;
        active.play = !active.play;
        say(active.play ? "Prévia retomada." : "Prévia pausada.");
        return 1;
    }

    private static int replay() {
        if (active == null) return inactive();
        active.position = 0;
        active.startTick = active.player.tickCount;
        active.play = true;
        return 1;
    }

    private static int stop(boolean announce) {
        if (active == null) return announce ? inactive() : 0;
        var game = Minecraft.getInstance();
        game.options.setCameraType(active.originalCamera);
        releaseTextures(game, active.clip.textures().length);
        active = null;
        if (announce) say("Prévia encerrada.");
        return 1;
    }

    private static int inactive() {
        say("Envie uma animação pelo Blockbench para iniciar a prévia.");
        return 0;
    }

    private static void say(String message) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal(message), true);
    }

    private static boolean firstPerson() {
        var game = Minecraft.getInstance();
        return active != null && active.player == game.getCameraEntity() && game.options.getCameraType().isFirstPerson();
    }

    public static boolean suppressViewBob() {
        return firstPerson();
    }

    private static void fov(ViewportEvent.ComputeFov event) {
        if (firstPerson()) event.setFOV(active.clip.fov());
    }

    private static void angles(ViewportEvent.ComputeCameraAngles event) {
        if (!firstPerson() || !active.clip.worldCamera()) return;
        var rotation = active.frame((float) event.getPartialTick()).rotation(3).getEulerAnglesYXZ(new Vector3f());
        event.setYaw(event.getYaw() - rotation.y * Mth.RAD_TO_DEG);
        event.setPitch(Mth.clamp(event.getPitch() - rotation.x * Mth.RAD_TO_DEG, -90, 90));
        event.setRoll(event.getRoll() - rotation.z * Mth.RAD_TO_DEG);
    }

    public static Vector3f worldOffset(LocalPlayer player, float yaw, float partialTick) {
        if (!firstPerson() || player != active.player || !active.clip.worldCamera()) return null;
        return active.frame(partialTick).vector(7).mul(1 / 16f).rotateY((180 - yaw) * Mth.DEG_TO_RAD);
    }

    public static boolean renderHands(LocalPlayer player, PoseStack pose, MultiBufferSource.BufferSource buffers, int light, float partialTick) {
        if (!firstPerson() || player != active.player) return false;
        var frame = active.frame(partialTick);
        var eye = frame.vector(0);
        pose.pushPose();
        try {
            pose.mulPose(frame.rotation(3).conjugate());
            pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            pose.translate(-eye.x, -eye.y, -eye.z);
            render(active, frame, pose.last(), buffers, light, active.clip.hands());
            buffers.endBatch();
        } finally { pose.popPose(); }
        return true;
    }

    private static void thirdPerson(RenderPlayerEvent.Pre event) {
        if (active == null || active.player != event.getEntity() || firstPerson()) return;
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            float yaw = Mth.rotLerp(event.getPartialTick(), active.player.yBodyRotO, active.player.yBodyRot);
            pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            render(active, active.frame(event.getPartialTick()), pose.last(), event.getMultiBufferSource(), event.getPackedLight(), false);
            event.setCanceled(true);
        } finally { pose.popPose(); }
    }

    private static void render(Session session, PreviewClip.Frame frame, PoseStack.Pose pose,
                               MultiBufferSource buffers, int light, boolean armsOnly) {
        int anchors = (frame.a().length - PreviewClip.CAMERA_VALUES) / PreviewClip.POSE_VALUES;
        var matrices = new Matrix4f[anchors];
        var normals = new Matrix3f[anchors];
        for (int i = 0; i < anchors; i++) {
            int index = PreviewClip.CAMERA_VALUES + i * PreviewClip.POSE_VALUES;
            var scale = frame.vector(index + 7);
            if (Math.abs(scale.x * scale.y * scale.z) < 1e-9f) continue;
            var model = new Matrix4f().translationRotateScale(frame.vector(index), frame.rotation(index + 3), scale);
            matrices[i] = new Matrix4f(pose.pose()).mul(model);
            normals[i] = model.normal(new Matrix3f());
        }
        for (int texture = 0; texture < session.faces.length; texture++) {
            var consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture(texture)));
            for (var face : session.faces[texture]) {
                var matrix = matrices[face.anchor()];
                if (matrix == null || (armsOnly && !face.hand())) continue;
                var normal = new Vector3f(face.normal()).mul(normals[face.anchor()]).normalize();
                float[] v = face.vertices();
                for (int i = 0; i < v.length; i += 5) {
                    consumer.addVertex(matrix, v[i], v[i + 1], v[i + 2]).setColor(-1)
                            .setUv(v[i + 3], v[i + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                            .setNormal(pose, normal.x, normal.y, normal.z);
                }
            }
        }
    }

    private static final class Session {
        final LocalPlayer player;
        final ClientLevel level;
        final CameraType originalCamera;
        final PreviewClip clip;
        final PreviewClip.Quad[][] faces;
        float position;
        int startTick;
        boolean play;

        Session(LocalPlayer player, ClientLevel level, CameraType originalCamera, PreviewClip clip) {
            this.player = player;
            this.level = level;
            this.originalCamera = originalCamera;
            this.clip = clip;
            faces = new PreviewClip.Quad[clip.textures().length][];
            for (int i = 0; i < faces.length; i++) {
                int textureIndex = i;
                faces[i] = Arrays.stream(clip.quads()).filter(quad -> quad.texture() == textureIndex).toArray(PreviewClip.Quad[]::new);
            }
            position = clip.start();
            startTick = player.tickCount;
            play = clip.play();
        }

        float time(float partialTick) {
            return play ? position + (player.tickCount - startTick + partialTick) * clip.speed() / 20 : position;
        }

        float playbackTime(float partialTick) {
            float now = time(partialTick);
            return play && clip.loop().equals("loop") && clip.length() > 0 && now > clip.length()
                    ? now % clip.length() : Math.min(clip.length(), now);
        }

        PreviewClip.Frame frame(float partialTick) { return clip.at(playbackTime(partialTick)); }
    }
}
