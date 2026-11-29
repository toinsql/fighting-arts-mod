package fightingarts.preview;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Base64;
import org.joml.Quaternionf;
import org.joml.Vector3f;

record PreviewClip(String name, float length, float start, float speed, String loop, String view,
                   boolean play, float fov, boolean hands, boolean worldCamera,
                   float[][] frames, Quad[] quads, byte[][] textures) {
    static final int CAMERA_VALUES = 10;
    static final int POSE_VALUES = 10;

    record Quad(int anchor, int texture, boolean hand, Vector3f normal, float[] vertices) {}

    static PreviewClip parse(JsonObject data) {
        String name = data.get("name").getAsString();
        float length = range(data.get("length").getAsFloat(), 0, 150);
        float start = range(data.get("start").getAsFloat(), 0, length + 0.001f);
        float speed = range(data.get("speed").getAsFloat(), 0.1f, 4);
        float fov = range(data.get("fov").getAsFloat(), 30, 110);
        String loop = choice(data, "loop", "once", "hold", "loop");
        String view = choice(data, "view", "first", "third", "current");
        boolean play = choice(data, "playback", "play", "pause").equals("play");
        var frames = array(data, "frames", 2, 3601);
        int width = frames.get(0).getAsJsonArray().size();
        int anchors = (width - CAMERA_VALUES) / POSE_VALUES;
        require(anchors > 0 && anchors <= 256 && width == CAMERA_VALUES + anchors * POSE_VALUES);
        require(frames.size() * anchors <= 160000);
        float[][] samples = new float[frames.size()][];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = values(frames.get(i).getAsJsonArray(), 0, width);
        }

        var images = array(data, "textures", 1, 16);
        byte[][] textures = new byte[images.size()][];
        for (int i = 0; i < textures.length; i++) {
            textures[i] = Base64.getDecoder().decode(images.get(i).getAsString());
            validatePng(textures[i]);
        }
        var faces = array(data, "quads", 1, 15000);
        Quad[] quads = new Quad[faces.size()];
        for (int i = 0; i < quads.length; i++) {
            float[] face = values(faces.get(i).getAsJsonArray(), 0, 26);
            int anchor = index(face[0], anchors);
            int texture = index(face[1], textures.length);
            quads[i] = new Quad(anchor, texture, face[2] == 1,
                    new Vector3f(face[3], face[4], face[5]), java.util.Arrays.copyOfRange(face, 6, 26));
        }
        return new PreviewClip(name, length, start, speed, loop, view, play, fov,
                data.get("hands").getAsBoolean(), data.get("worldCamera").getAsBoolean(), samples, quads, textures);
    }

    private static void validatePng(byte[] image) {
        if (image.length == 0) return;
        require(image.length >= 33 && image.length <= 17 * 1024 * 1024);
        var header = java.nio.ByteBuffer.wrap(image);
        require(header.getLong() == 0x89504E470D0A1A0AL && header.getInt() == 13 && header.getInt() == 0x49484452);
        int width = header.getInt(), height = header.getInt();
        require(width > 0 && height > 0 && width <= 2048 && height <= 2048);
    }

    private static JsonArray array(JsonObject data, String key, int min, int max) {
        var values = data.getAsJsonArray(key);
        require(values.size() >= min && values.size() <= max);
        return values;
    }

    private static float[] values(JsonArray array, int start, int end) {
        require(array.size() == end);
        float[] result = new float[end - start];
        for (int i = start; i < end; i++) result[i - start] = range(array.get(i).getAsFloat(), -100000, 100000);
        return result;
    }

    private static String choice(JsonObject data, String key, String... options) {
        String value = data.get(key).getAsString();
        require(java.util.Arrays.asList(options).contains(value));
        return value;
    }

    private static int index(float value, int limit) {
        int i = (int) value;
        require(i == value && i >= 0 && i < limit);
        return i;
    }

    private static float range(float value, float min, float max) {
        require(Float.isFinite(value) && min <= value && value <= max);
        return value;
    }

    private static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException("O arquivo de prévia contém dados inválidos.");
    }

    Frame at(float time) {
        float position = length == 0 ? 0 : Math.max(0, Math.min(1, time / length)) * (frames.length - 1);
        int index = (int) position;
        return new Frame(frames[index], frames[Math.min(index + 1, frames.length - 1)], position - index);
    }

    record Frame(float[] a, float[] b, float mix) {
        private float value(int i) {
            return a[i] + (b[i] - a[i]) * mix;
        }

        Vector3f vector(int i) {
            return new Vector3f(value(i), value(i + 1), value(i + 2));
        }

        Quaternionf rotation(int i) {
            var from = new Quaternionf(a[i], a[i + 1], a[i + 2], a[i + 3]);
            var to = new Quaternionf(b[i], b[i + 1], b[i + 2], b[i + 3]);
            return from.slerp(to, mix).normalize();
        }
    }
}
