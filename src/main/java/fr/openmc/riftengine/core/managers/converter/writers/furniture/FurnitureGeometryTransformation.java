
package fr.openmc.riftengine.core.managers.converter.writers.furniture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.DisplayTransformation;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.DisplayTransformation.ItemDisplayMode;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.Quat;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Locale;

import static fr.openmc.riftengine.core.utils.model.JavaModelToGeometryConverter.ROOT_BONE;

/**
 * Applique les transformations du modèle Java sur la géométrie Bedrock.
 */
public final class FurnitureGeometryTransformation {

    public static void applyTransformation(
            JsonObject geometryRoot,
            DisplayTransformation t,
            JsonObject modelDisplay
    ) {
        JsonObject geometry = geometryRoot.getAsJsonArray("minecraft:geometry")
                .get(0).getAsJsonObject();
        JsonArray bones = geometry.getAsJsonArray("bones");

        JsonObject display = getDisplayMode(modelDisplay, t.mode());
        Vec3 ms = displayVec(display, "scale", Vec3.ONE);
        Vec3 mt = displayVec(display, "translation", Vec3.ZERO);
        Vec3 mr = displayVec(display, "rotation", Vec3.ZERO);
        Vec3 fs = t.scale();

        // Même ordre que Java : left * right * Y180 * rotation du modèle
        Quaternionf q = quat(t.leftRotation())
                .mul(quat(t.rightRotation()))
                .rotateY((float) Math.PI);

        Vector3f moved = q.transform(new Vector3f(
                (float) (mt.x() * fs.x()),
                (float) (mt.y() * fs.y()),
                (float) (mt.z() * fs.z())));

        q.mul(new Quaternionf().rotationXYZ(
                (float) Math.toRadians(mr.x()),
                (float) Math.toRadians(mr.y()),
                (float) Math.toRadians(mr.z())));

        place(geometry, bones, q,
                t.translation().x() * 16 + moved.x,
                t.translation().y() * 16 + moved.y,
                -(t.translation().z() * 16 + moved.z),
                fs.x() * ms.x(), fs.y() * ms.y(), fs.z() * ms.z());
    }

    public static void applyArmorStand(
            JsonObject geometryRoot,
            JsonObject modelDisplay,
            boolean small
    ) {
        JsonObject geometry = geometryRoot.getAsJsonArray("minecraft:geometry")
                .get(0).getAsJsonObject();
        JsonArray bones = geometry.getAsJsonArray("bones");

        JsonObject head = getDisplayMode(modelDisplay, ItemDisplayMode.HEAD);
        Vec3 ms = displayVec(head, "scale", Vec3.ONE);
        Vec3 mt = displayVec(head, "translation", Vec3.ZERO);
        Vec3 mr = displayVec(head, "rotation", Vec3.ZERO);

        double pivot = small ? 12 : 24;
        double f = small ? 0.75 : 1;
        double comp = small ? 1 / 0.55 : 1;
        double s = 0.625 * f * comp;

        Quaternionf q = new Quaternionf()
                .rotateY((float) Math.PI)
                .rotateXYZ((float) Math.toRadians(mr.x()),
                        (float) Math.toRadians(mr.y()),
                        (float) Math.toRadians(mr.z()));

        place(geometry, bones, q,
                -mt.x() * s,
                (pivot + 4 * f) * comp + mt.y() * s,
                mt.z() * s,
                ms.x() * s, ms.y() * s, ms.z() * s);
    }

    public static void applyItemFrame(JsonObject geometryRoot, JsonObject modelDisplay, boolean ceiling) {
        JsonObject geometry = geometryRoot.getAsJsonArray("minecraft:geometry")
                .get(0).getAsJsonObject();

        JsonObject fixed = getDisplayMode(modelDisplay, ItemDisplayMode.FIXED);
        Vec3 ms = displayVec(fixed, "scale", Vec3.ONE);
        Vec3 mt = displayVec(fixed, "translation", Vec3.ZERO);
        Vec3 mr = displayVec(fixed, "rotation", Vec3.ZERO);

        Quaternionf q = new Quaternionf()
                .rotationX((float) (ceiling ? Math.PI / 2 : -Math.PI / 2))
                .rotateY((float) Math.PI);

        Vector3f moved = q.transform(new Vector3f(
                (float) (mt.x() * 0.5),
                (float) (mt.y() * 0.5),
                (float) (mt.z() * 0.5)));

        q.mul(new Quaternionf().rotationXYZ(
                (float) Math.toRadians(mr.x()),
                (float) Math.toRadians(mr.y()),
                (float) Math.toRadians(mr.z())));

        place(geometry, geometry.getAsJsonArray("bones"), q,
                moved.x, moved.y + (ceiling ? 16 : 0), -moved.z,
                ms.x() * 0.5, ms.y() * 0.5, ms.z() * 0.5);
    }

    public static void applyWallItemFrame(JsonObject geometryRoot, JsonObject modelDisplay) {
        JsonObject geometry = geometryRoot.getAsJsonArray("minecraft:geometry")
                .get(0).getAsJsonObject();

        JsonObject fixed = getDisplayMode(modelDisplay, ItemDisplayMode.FIXED);
        Vec3 ms = displayVec(fixed, "scale", Vec3.ONE);
        Vec3 mt = displayVec(fixed, "translation", Vec3.ZERO);
        Vec3 mr = displayVec(fixed, "rotation", Vec3.ZERO);

        Quaternionf q = new Quaternionf().rotationY((float) Math.PI);
        Vector3f moved = q.transform(new Vector3f(
                (float) (mt.x() * 0.5), (float) (mt.y() * 0.5), (float) (mt.z() * 0.5)));
        q.rotateXYZ((float) Math.toRadians(mr.x()),
                (float) Math.toRadians(mr.y()),
                (float) Math.toRadians(mr.z()));

        place(geometry, geometry.getAsJsonArray("bones"), q,
                moved.x, moved.y + 8, -moved.z + 7,
                ms.x() * 0.5, ms.y() * 0.5, ms.z() * 0.5);
    }

    private static void place(
            JsonObject geometry, JsonArray bones, Quaternionf q,
            double cx, double cy, double cz,
            double sx, double sy, double sz
    ) {
        double ox = cx;
        double oy = cy - sy * 8;
        double oz = cz;

        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double radius = 0;

        for (JsonElement b : bones) {
            JsonObject bone = b.getAsJsonObject();
            if (!bone.has("cubes")) continue;

            for (JsonElement c : bone.getAsJsonArray("cubes")) {
                JsonObject cube = c.getAsJsonObject();
                double[] o = vec(cube.getAsJsonArray("origin"));
                double[] s = vec(cube.getAsJsonArray("size"));

                double[] no = {o[0] * sx + ox, o[1] * sy + oy, o[2] * sz + oz};
                double[] ns = {s[0] * sx, s[1] * sy, s[2] * sz};

                cube.add("origin", array(no));
                cube.add("size", array(ns));

                if (cube.has("pivot")) {
                    double[] p = vec(cube.getAsJsonArray("pivot"));
                    cube.add("pivot", array(new double[]{
                            p[0] * sx + ox, p[1] * sy + oy, p[2] * sz + oz}));
                }

                minY = Math.min(minY, Math.min(no[1], no[1] + ns[1]));
                maxY = Math.max(maxY, Math.max(no[1], no[1] + ns[1]));

                for (int i : new int[]{0, 2}) {
                    radius = Math.max(radius,
                            Math.max(Math.abs(no[i]), Math.abs(no[i] + ns[i])));
                }
            }
        }

        if (Math.abs(q.x) < 1e-3 && Math.abs(q.z) < 1e-3) {
            double yaw = 180 - Math.toDegrees(2 * Math.atan2(q.y, q.w));

            for (JsonElement b : bones) {
                JsonObject bone = b.getAsJsonObject();
                if (!bone.get("name").getAsString().equals(ROOT_BONE + "_y")) continue;

                bone.add("pivot", array(new double[]{cx, cy, cz}));
                bone.add("rotation", array(new double[]{0, yaw, 0}));
            }
        }

        JsonObject description = geometry.getAsJsonObject("description");
        description.addProperty("visible_bounds_width", Math.max(1, radius * 3 / 16));
        description.addProperty("visible_bounds_height", Math.max(1, (maxY - minY) / 16 + 1));
        description.add("visible_bounds_offset",
                array(new double[]{0, (minY + maxY) / 32, 0}));
    }

    private static Quaternionf quat(Quat q) {
        return new Quaternionf((float) q.x(), (float) q.y(), (float) q.z(), (float) q.w());
    }

    private static JsonObject getDisplayMode(
            JsonObject display,
            ItemDisplayMode mode
    ) {
        if (display == null || mode == null) return null;

        String key = mode.name().toLowerCase(Locale.ROOT);

        if (!display.has(key) || !display.get(key).isJsonObject()) {
            return null;
        }

        return display.getAsJsonObject(key);
    }

    private static Vec3 displayVec(
            JsonObject display,
            String key,
            Vec3 def
    ) {
        if (display == null
                || !display.has(key)
                || !display.get(key).isJsonArray()
                || display.getAsJsonArray(key).size() < 3) {
            return def;
        }

        JsonArray a = display.getAsJsonArray(key);

        return new Vec3(
                a.get(0).getAsDouble(),
                a.get(1).getAsDouble(),
                a.get(2).getAsDouble()
        );
    }

    private static double[] vec(JsonArray a) {
        return new double[]{
                a.get(0).getAsDouble(),
                a.get(1).getAsDouble(),
                a.get(2).getAsDouble()
        };
    }

    private static JsonArray array(double[] v) {
        JsonArray a = new JsonArray();

        for (double d : v) {
            a.add(Math.round(d * 10000.0) / 10000.0);
        }

        return a;
    }
}