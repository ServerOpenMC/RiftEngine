package fr.openmc.riftengine.core.managers.converter.writers.furniture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.DisplayTransformation;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.Quat;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.Vec3;

import static fr.openmc.riftengine.core.utils.model.JavaModelToGeometryConverter.ROOT_BONE;

/**
 * Applique les transformations du modèle Java sur le modèle déjà existant
 */
public final class FurnitureGeometryTransformation {
    public static void applyTransformation(JsonObject geometryRoot, DisplayTransformation t, JsonObject modelDisplay) {
        JsonObject geometry = geometryRoot.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonArray bones = geometry.getAsJsonArray("bones");

        Vec3 fixedScale = displayVec(modelDisplay, "scale", Vec3.ONE);
        Vec3 fixedTranslation = displayVec(modelDisplay, "translation", Vec3.ZERO);
        Vec3 s = t.scale();

        double sx = s.x() * fixedScale.x();
        double sy = s.y() * fixedScale.y();
        double sz = s.z() * fixedScale.z();

        double cx = -(t.translation().x() * 16 + s.x() * fixedTranslation.x());
        double cy = t.translation().y() * 16 + s.y() * fixedTranslation.y();
        double cz = t.translation().z() * 16 + s.z() * fixedTranslation.z();

        double ox = cx;
        double oy = cy - sy * 8;
        double oz = cz;

        double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};

        for (JsonElement b : bones) {
            JsonObject bone = b.getAsJsonObject();
            if (!bone.has("cubes")) continue;

            for (JsonElement c : bone.getAsJsonArray("cubes")) {
                JsonObject cube = c.getAsJsonObject();
                double[] origin = vec(cube.getAsJsonArray("origin"));
                double[] size = vec(cube.getAsJsonArray("size"));

                double[] newOrigin = {origin[0] * sx + ox, origin[1] * sy + oy, origin[2] * sz + oz};
                double[] newSize = {size[0] * sx, size[1] * sy, size[2] * sz};
                cube.add("origin", array(newOrigin));
                cube.add("size", array(newSize));

                if (cube.has("pivot")) {
                    double[] p = vec(cube.getAsJsonArray("pivot"));
                    cube.add("pivot", array(new double[]{p[0] * sx + ox, p[1] * sy + oy, p[2] * sz + oz}));
                }

                for (int i = 0; i < 3; i++) {
                    min[i] = Math.min(min[i], Math.min(newOrigin[i], newOrigin[i] + newSize[i]));
                    max[i] = Math.max(max[i], Math.max(newOrigin[i], newOrigin[i] + newSize[i]));
                }
            }
        }

        double yaw = yawDegrees(t.leftRotation()) + yawDegrees(t.rightRotation());
        if (Math.abs(yaw) > 1e-6) {
            for (JsonElement b : bones) {
                JsonObject bone = b.getAsJsonObject();
                if (!bone.get("name").getAsString().equals(ROOT_BONE + "_y")) continue;
                bone.add("pivot", array(new double[]{cx, cy, cz}));
                bone.add("rotation", array(new double[]{0, -yaw, 0}));
            }
        }

        double radius = Math.max(Math.max(Math.abs(min[0]), Math.abs(max[0])),
                Math.max(Math.abs(min[2]), Math.abs(max[2])));
        JsonObject description = geometry.getAsJsonObject("description");
        description.addProperty("visible_bounds_width", Math.max(1, radius * 3 / 16));
        description.addProperty("visible_bounds_height", Math.max(1, (max[1] - min[1]) / 16 + 1));
        description.add("visible_bounds_offset", array(new double[]{0, (min[1] + max[1]) / 32, 0}));
    }

    private static double yawDegrees(Quat q) {
        if (Math.abs(q.x()) > 1e-6 || Math.abs(q.z()) > 1e-6) return 0;
        return Math.toDegrees(2 * Math.atan2(q.y(), q.w()));
    }

    private static Vec3 displayVec(JsonObject display, String key, Vec3 def) {
        if (display == null || !display.has("fixed")) return def;
        JsonObject fixed = display.getAsJsonObject("fixed");
        if (!fixed.has(key) || !fixed.get(key).isJsonArray() || fixed.getAsJsonArray(key).size() < 3) return def;
        JsonArray a = fixed.getAsJsonArray(key);
        return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
    }

    private static double[] vec(JsonArray a) {
        return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    private static JsonArray array(double[] v) {
        JsonArray a = new JsonArray();
        for (double d : v) a.add(Math.round(d * 10000.0) / 10000.0);
        return a;
    }
}