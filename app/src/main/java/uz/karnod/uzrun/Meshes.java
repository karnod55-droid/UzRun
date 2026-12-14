package uz.karnod.uzrun;

/** Unit-sized shapes as triangles: position (3) then normal (3). */
public class Meshes {
    private static int put(float[] a, int i, float... v) { for (float f : v) a[i++] = f; return i; }

    public static float[] cube() {
        float[] a = new float[36 * 6];
        int i = 0;
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
        for (int axis = 0; axis < 3; axis++)
            for (int side = -1; side <= 1; side += 2)
                for (int[] c : corners) {
                    float[] v = new float[6];
                    v[axis] = side * 0.5f; v[(axis + 1) % 3] = c[0] * 0.5f; v[(axis + 2) % 3] = c[1] * 0.5f;
                    v[3 + axis] = side;
                    i = put(a, i, v);
                }
        return a;
    }

    public static float[] sphere(int rows, int cols) {
        float[] a = new float[rows * cols * 6 * 6];
        int i = 0;
        int[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 0}, {1, 1}, {0, 1}};
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                for (int[] k : corners) {
                    double t = Math.PI * (r + k[0]) / rows, p = 2 * Math.PI * (c + k[1]) / cols;
                    float x = (float) (Math.sin(t) * Math.cos(p)), y = (float) Math.cos(t), z = (float) (Math.sin(t) * Math.sin(p));
                    i = put(a, i, x * 0.5f, y * 0.5f, z * 0.5f, x, y, z);
                }
        return a;
    }

    /** top = 1 gives a cylinder, top = 0 a cone. */
    public static float[] cylinder(int sides, float top) {
        float[] a = new float[sides * 12 * 6];
        int i = 0;
        float r = 0.5f, t = 0.5f * top;
        for (int s = 0; s < sides; s++) {
            double p = 2 * Math.PI * s / sides, q = 2 * Math.PI * (s + 1) / sides;
            float c1 = (float) Math.cos(p), s1 = (float) Math.sin(p), c2 = (float) Math.cos(q), s2 = (float) Math.sin(q);
            i = put(a, i, c1 * r, -0.5f, s1 * r, c1, 0, s1, c2 * r, -0.5f, s2 * r, c2, 0, s2, c2 * t, 0.5f, s2 * t, c2, 0, s2);
            i = put(a, i, c1 * r, -0.5f, s1 * r, c1, 0, s1, c2 * t, 0.5f, s2 * t, c2, 0, s2, c1 * t, 0.5f, s1 * t, c1, 0, s1);
            i = put(a, i, 0, 0.5f, 0, 0, 1, 0, c1 * t, 0.5f, s1 * t, 0, 1, 0, c2 * t, 0.5f, s2 * t, 0, 1, 0);
            i = put(a, i, 0, -0.5f, 0, 0, -1, 0, c2 * r, -0.5f, s2 * r, 0, -1, 0, c1 * r, -0.5f, s1 * r, 0, -1, 0);
        }
        return a;
    }
}
