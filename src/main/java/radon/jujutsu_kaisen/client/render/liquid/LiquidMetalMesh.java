package radon.jujutsu_kaisen.client.render.liquid;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

public class LiquidMetalMesh {
    private static final int CAP_RINGS = 3;

    private LiquidMetalMesh() {
    }

    public static void tube(VertexConsumer consumer, PoseStack.Pose pose, List<Vector3f> points, float[] radii,
                            int sides, boolean closed, float uScroll, float vDensity,
                            float red, float green, float blue, float alpha, int light) {
        int count = points.size();

        if (count < 2 || sides < 3) return;

        Vector3f[] tangents = tangents(points, closed);
        Vector3f[][] frames = frames(tangents);

        Matrix4f matrix = pose.pose();
        Matrix3f normals = pose.normal();

        float[] distances = new float[count];

        for (int i = 1; i < count; i++) {
            distances[i] = distances[i - 1] + points.get(i).distance(points.get(i - 1));
        }

        int last = closed ? count : count - 1;

        for (int i = 0; i < last; i++) {
            int next = (i + 1) % count;

            float v0 = distances[i] * vDensity + uScroll;
            float v1 = (next == 0 ? distances[count - 1] + points.get(0).distance(points.get(count - 1)) : distances[next]) * vDensity + uScroll;

            for (int s = 0; s < sides; s++) {
                int following = (s + 1) % sides;

                float u0 = (float) s / sides;
                float u1 = (float) (s + 1) / sides;

                Vector3f a = offset(points.get(i), frames[i], radii[i], s, sides);
                Vector3f b = offset(points.get(i), frames[i], radii[i], following, sides);
                Vector3f c = offset(points.get(next), frames[next], radii[next], following, sides);
                Vector3f d = offset(points.get(next), frames[next], radii[next], s, sides);

                Vector3f na = direction(points.get(i), a);
                Vector3f nb = direction(points.get(i), b);
                Vector3f nc = direction(points.get(next), c);
                Vector3f nd = direction(points.get(next), d);

                vertex(consumer, matrix, normals, a, na, u0, v0, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, b, nb, u1, v0, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, c, nc, u1, v1, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, d, nd, u0, v1, red, green, blue, alpha, light);
            }
        }

        if (closed) return;

        cap(consumer, matrix, normals, points.get(0), frames[0], tangents[0], radii[0], sides, false,
                uScroll, red, green, blue, alpha, light);

        cap(consumer, matrix, normals, points.get(count - 1), frames[count - 1], tangents[count - 1], radii[count - 1], sides, true,
                distances[count - 1] * vDensity + uScroll, red, green, blue, alpha, light);
    }

    private static void cap(VertexConsumer consumer, Matrix4f matrix, Matrix3f normals, Vector3f centre, Vector3f[] frame,
                            Vector3f tangent, float radius, int sides, boolean forward, float v,
                            float red, float green, float blue, float alpha, int light) {
        if (radius <= 1.0E-5F) return;

        Vector3f axis = new Vector3f(tangent).mul(forward ? 1.0F : -1.0F);

        Vector3f[][] rings = new Vector3f[CAP_RINGS + 1][sides];
        Vector3f[][] facing = new Vector3f[CAP_RINGS + 1][sides];

        for (int step = 0; step <= CAP_RINGS; step++) {
            float angle = (float) step / CAP_RINGS * ((float) Math.PI / 2.0F);

            float flat = Mth.cos(angle);
            float rise = Mth.sin(angle);

            for (int s = 0; s < sides; s++) {
                float theta = (float) (s * 2.0D * Math.PI / sides);

                float cos = Mth.cos(theta);
                float sin = Mth.sin(theta);

                Vector3f outward = new Vector3f(
                        frame[0].x * cos + frame[1].x * sin,
                        frame[0].y * cos + frame[1].y * sin,
                        frame[0].z * cos + frame[1].z * sin);

                rings[step][s] = new Vector3f(outward).mul(radius * flat)
                        .add(axis.x * radius * rise, axis.y * radius * rise, axis.z * radius * rise)
                        .add(centre);

                Vector3f normal = new Vector3f(outward).mul(flat).add(axis.x * rise, axis.y * rise, axis.z * rise);

                if (normal.lengthSquared() < 1.0E-7F) {
                    normal.set(axis);
                } else {
                    normal.normalize();
                }
                facing[step][s] = normal;
            }
        }

        for (int step = 0; step < CAP_RINGS; step++) {
            for (int s = 0; s < sides; s++) {
                int following = (s + 1) % sides;

                float u0 = (float) s / sides;
                float u1 = (float) (s + 1) / sides;

                float v0 = v + step * 0.04F;
                float v1 = v + (step + 1) * 0.04F;

                if (forward) {
                    vertex(consumer, matrix, normals, rings[step][s], facing[step][s], u0, v0, red, green, blue, alpha, light);
                    vertex(consumer, matrix, normals, rings[step][following], facing[step][following], u1, v0, red, green, blue, alpha, light);
                    vertex(consumer, matrix, normals, rings[step + 1][following], facing[step + 1][following], u1, v1, red, green, blue, alpha, light);
                    vertex(consumer, matrix, normals, rings[step + 1][s], facing[step + 1][s], u0, v1, red, green, blue, alpha, light);
                } else {
                    vertex(consumer, matrix, normals, rings[step + 1][s], facing[step + 1][s], u0, v1, red, green, blue, alpha, light);
                    vertex(consumer, matrix, normals, rings[step + 1][following], facing[step + 1][following], u1, v1, red, green, blue, alpha, light);
                    vertex(consumer, matrix, normals, rings[step][following], facing[step][following], u1, v0, red, green, blue, alpha, light);
                    vertex(consumer, matrix, normals, rings[step][s], facing[step][s], u0, v0, red, green, blue, alpha, light);
                }
            }
        }
    }

    public static void blob(VertexConsumer consumer, PoseStack.Pose pose, Vector3f[][] grid,
                            float tiling, float scroll, float red, float green, float blue, float alpha, int light) {
        int rows = grid.length;

        if (rows < 2) return;

        int columns = grid[0].length;

        if (columns < 3) return;

        int wrap = columns - 1;

        Vector3f centroid = new Vector3f();
        int count = 0;

        for (Vector3f[] row : grid) {
            for (int column = 0; column < wrap; column++) {
                centroid.add(row[column]);
                count++;
            }
        }
        if (count == 0) return;

        centroid.div(count);

        Vector3f[][] facing = new Vector3f[rows][columns];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                Vector3f ahead = grid[Math.min(row + 1, rows - 1)][column];
                Vector3f behind = grid[Math.max(row - 1, 0)][column];
                Vector3f next = grid[row][(column + 1) % wrap];
                Vector3f previous = grid[row][(column - 1 + wrap) % wrap];

                Vector3f normal = new Vector3f(ahead).sub(behind).cross(new Vector3f(next).sub(previous));

                Vector3f outward = new Vector3f(grid[row][column]).sub(centroid);

                if (normal.lengthSquared() < 1.0E-9F) normal = new Vector3f(outward);
                if (normal.lengthSquared() < 1.0E-9F) normal = new Vector3f(0.0F, 1.0F, 0.0F);

                normal.normalize();

                if (normal.dot(outward) < 0.0F) normal.negate();

                facing[row][column] = normal;
            }
        }

        Matrix4f matrix = pose.pose();
        Matrix3f normals = pose.normal();

        for (int row = 0; row < rows - 1; row++) {
            for (int column = 0; column < columns - 1; column++) {
                float u0 = (float) column / (columns - 1) * tiling;
                float u1 = (float) (column + 1) / (columns - 1) * tiling;
                float v0 = ((float) row / (rows - 1)) * tiling + scroll;
                float v1 = ((float) (row + 1) / (rows - 1)) * tiling + scroll;

                vertex(consumer, matrix, normals, grid[row][column], facing[row][column], u0, v0, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, grid[row][column + 1], facing[row][column + 1], u1, v0, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, grid[row + 1][column + 1], facing[row + 1][column + 1], u1, v1, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, grid[row + 1][column], facing[row + 1][column], u0, v1, red, green, blue, alpha, light);
            }
        }
    }

    public static void surface(VertexConsumer consumer, PoseStack.Pose pose, Vector3f[][] grid, Vector3f centre,
                               float tiling, float scroll, float red, float green, float blue, float alpha, int light) {
        int rows = grid.length;

        if (rows < 2) return;

        int columns = grid[0].length;

        if (columns < 2) return;

        Matrix4f matrix = pose.pose();
        Matrix3f normals = pose.normal();

        for (int row = 0; row < rows - 1; row++) {
            for (int column = 0; column < columns - 1; column++) {
                Vector3f a = grid[row][column];
                Vector3f b = grid[row][column + 1];
                Vector3f c = grid[row + 1][column + 1];
                Vector3f d = grid[row + 1][column];

                float u0 = (float) column / (columns - 1) * tiling;
                float u1 = (float) (column + 1) / (columns - 1) * tiling;
                float v0 = ((float) row / (rows - 1)) * tiling + scroll;
                float v1 = ((float) (row + 1) / (rows - 1)) * tiling + scroll;

                vertex(consumer, matrix, normals, a, direction(centre, a), u0, v0, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, b, direction(centre, b), u1, v0, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, c, direction(centre, c), u1, v1, red, green, blue, alpha, light);
                vertex(consumer, matrix, normals, d, direction(centre, d), u0, v1, red, green, blue, alpha, light);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normals, Vector3f position, Vector3f normal,
                               float u, float v, float red, float green, float blue, float alpha, int light) {
        consumer.vertex(matrix, position.x, position.y, position.z)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normals, normal.x, normal.y, normal.z)
                .endVertex();
    }

    private static Vector3f direction(Vector3f centre, Vector3f point) {
        Vector3f result = new Vector3f(point).sub(centre);

        if (result.lengthSquared() < 1.0E-7F) return new Vector3f(0.0F, 1.0F, 0.0F);

        return result.normalize();
    }

    private static Vector3f offset(Vector3f centre, Vector3f[] frame, float radius, int side, int sides) {
        float angle = (float) (side * 2.0D * Math.PI / sides);
        float cos = Mth.cos(angle) * radius;
        float sin = Mth.sin(angle) * radius;

        return new Vector3f(
                centre.x + frame[0].x * cos + frame[1].x * sin,
                centre.y + frame[0].y * cos + frame[1].y * sin,
                centre.z + frame[0].z * cos + frame[1].z * sin);
    }

    private static Vector3f[] tangents(List<Vector3f> points, boolean closed) {
        int count = points.size();

        Vector3f[] result = new Vector3f[count];

        for (int i = 0; i < count; i++) {
            Vector3f previous = points.get(closed ? (i - 1 + count) % count : Math.max(0, i - 1));
            Vector3f next = points.get(closed ? (i + 1) % count : Math.min(count - 1, i + 1));

            Vector3f tangent = new Vector3f(next).sub(previous);

            if (tangent.lengthSquared() < 1.0E-7F) {
                tangent.set(0.0F, 0.0F, 1.0F);
            } else {
                tangent.normalize();
            }
            result[i] = tangent;
        }
        return result;
    }

    private static Vector3f[][] frames(Vector3f[] tangents) {
        int count = tangents.length;

        Vector3f[][] result = new Vector3f[count][2];

        Vector3f reference = Math.abs(tangents[0].y) > 0.9F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);

        Vector3f normal = new Vector3f(reference).cross(tangents[0]);

        if (normal.lengthSquared() < 1.0E-7F) {
            normal.set(1.0F, 0.0F, 0.0F);
        } else {
            normal.normalize();
        }

        result[0][0] = normal;
        result[0][1] = new Vector3f(tangents[0]).cross(normal).normalize();

        for (int i = 1; i < count; i++) {
            Vector3f previous = tangents[i - 1];
            Vector3f current = tangents[i];

            Vector3f axis = new Vector3f(previous).cross(current);

            Vector3f carried = new Vector3f(result[i - 1][0]);

            if (axis.lengthSquared() > 1.0E-7F) {
                axis.normalize();

                float angle = (float) Math.acos(Mth.clamp(previous.dot(current), -1.0F, 1.0F));

                carried.rotateAxis(angle, axis.x, axis.y, axis.z);
            }
            Vector3f binormal = new Vector3f(current).cross(carried);

            if (binormal.lengthSquared() < 1.0E-7F) {
                binormal.set(result[i - 1][1]);
            } else {
                binormal.normalize();
            }
            carried.set(binormal).cross(current).normalize();

            result[i][0] = carried;
            result[i][1] = binormal;
        }
        return result;
    }
}
