package radon.jujutsu_kaisen.client.render.liquid;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class LiquidMetalShapes {
    public static final float RING_RADIUS = 1.05F;
    public static final float RING_HEIGHT = 1.0F;

    private LiquidMetalShapes() {
    }

    public static List<Vector3f> curve(List<Vector3f> anchors, int samples) {
        List<Vector3f> points = new ArrayList<>(samples);

        int count = anchors.size();

        if (count < 2) return new ArrayList<>(anchors);

        for (int i = 0; i < samples; i++) {
            float t = (float) i / (samples - 1) * (count - 1);

            int index = Math.min((int) t, count - 2);

            float local = t - index;

            Vector3f p0 = anchors.get(Math.max(0, index - 1));
            Vector3f p1 = anchors.get(index);
            Vector3f p2 = anchors.get(index + 1);
            Vector3f p3 = anchors.get(Math.min(count - 1, index + 2));

            points.add(spline(p0, p1, p2, p3, local));
        }
        return points;
    }

    private static Vector3f spline(Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float t) {
        float t2 = t * t;
        float t3 = t2 * t;

        float a = -0.5F * t3 + t2 - 0.5F * t;
        float b = 1.5F * t3 - 2.5F * t2 + 1.0F;
        float c = -1.5F * t3 + 2.0F * t2 + 0.5F * t;
        float d = 0.5F * t3 - 0.5F * t2;

        return new Vector3f(
                p0.x * a + p1.x * b + p2.x * c + p3.x * d,
                p0.y * a + p1.y * b + p2.y * c + p3.y * d,
                p0.z * a + p1.z * b + p2.z * c + p3.z * d);
    }

    public static List<Vector3f> window(List<Vector3f> path, float from, float to, int count) {
        int size = path.size();

        List<Vector3f> points = new ArrayList<>(count);

        if (size < 2 || count < 2) return new ArrayList<>(path);

        float[] cumulative = new float[size];

        for (int i = 1; i < size; i++) {
            cumulative[i] = cumulative[i - 1] + path.get(i).distance(path.get(i - 1));
        }

        float total = cumulative[size - 1];

        if (total <= 1.0E-5F) return new ArrayList<>(path);

        for (int i = 0; i < count; i++) {
            float u = Mth.clamp(Mth.lerp((float) i / (count - 1), from, to), 0.0F, 1.0F);

            points.add(at(path, cumulative, u * total));
        }
        return points;
    }

    private static Vector3f at(List<Vector3f> path, float[] cumulative, float distance) {
        int size = path.size();

        for (int i = 1; i < size; i++) {
            if (cumulative[i] < distance) continue;

            float span = cumulative[i] - cumulative[i - 1];

            float local = span <= 1.0E-5F ? 0.0F : (distance - cumulative[i - 1]) / span;

            return new Vector3f(path.get(i - 1)).lerp(path.get(i), local);
        }
        return new Vector3f(path.get(size - 1));
    }

    public static List<Vector3f> ring(float radius, float height, int segments, float time, float wobble) {
        List<Vector3f> points = new ArrayList<>(segments);

        for (int i = 0; i < segments; i++) {
            float angle = (float) (i * 2.0D * Math.PI / segments);

            float ripple = Mth.sin(angle * 3.0F + time * 2.1F) * wobble
                    + Mth.sin(angle * 5.0F - time * 1.3F) * wobble * 0.5F;

            float current = radius + ripple;

            points.add(new Vector3f(
                    Mth.cos(angle) * current,
                    height + Mth.sin(angle * 2.0F + time * 1.7F) * wobble * 1.5F,
                    Mth.sin(angle) * current));
        }
        return points;
    }

    public static float[] thickness(int count, float base, float time, float variance) {
        float[] radii = new float[count];

        for (int i = 0; i < count; i++) {
            float phase = (float) i / count * (float) Math.PI * 2.0F;

            radii[i] = base + Mth.sin(phase * 4.0F + time * 2.6F) * variance;
        }
        return radii;
    }

    public static List<Vector3f> spear(Vector3f from, Vector3f to, int segments, float time, float wobble) {
        List<Vector3f> points = new ArrayList<>(segments + 1);

        Vector3f axis = new Vector3f(to).sub(from);

        Vector3f side = Math.abs(axis.y) > 0.9F * axis.length()
                ? new Vector3f(1.0F, 0.0F, 0.0F)
                : new Vector3f(0.0F, 1.0F, 0.0F);

        side.cross(axis);

        if (side.lengthSquared() > 1.0E-7F) side.normalize();

        Vector3f other = new Vector3f(axis).cross(side);

        if (other.lengthSquared() > 1.0E-7F) other.normalize();

        for (int i = 0; i <= segments; i++) {
            float progress = (float) i / segments;

            float sway = Mth.sin(progress * (float) Math.PI * 2.0F + time * 3.0F) * wobble * (1.0F - progress);

            points.add(new Vector3f(
                    from.x + axis.x * progress + side.x * sway + other.x * sway * 0.5F,
                    from.y + axis.y * progress + side.y * sway + other.y * sway * 0.5F,
                    from.z + axis.z * progress + side.z * sway + other.z * sway * 0.5F));
        }
        return points;
    }

    public static float[] taper(int count, float base, float tip) {
        float[] radii = new float[count];

        for (int i = 0; i < count; i++) {
            float progress = (float) i / (count - 1);

            radii[i] = Mth.lerp(progress * progress, base, tip);
        }
        return radii;
    }
}
