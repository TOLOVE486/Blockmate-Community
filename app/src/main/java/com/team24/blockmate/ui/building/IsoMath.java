package com.team24.blockmate.ui.building;

/**
 * Pure geometry for the building view, kept free of android.* so it can be unit tested.
 *
 * <p>Projection: the standard 2:1-style isometric projection with 30-degree axes,
 * screenX = (x - y)·cos30°, screenY = (x + y)·sin30° - z. World x runs along the front-left face,
 * y along the front-right face, z is height. The view scales the result to fit the screen afterwards.
 *
 * <p>Hit test: ray casting (even-odd rule). A horizontal ray from the point crosses the polygon's
 * edges an odd number of times exactly when the point is inside. O(n) for an n-vertex polygon.
 */
public final class IsoMath {

    static final double COS30 = Math.cos(Math.PI / 6);
    static final double SIN30 = Math.sin(Math.PI / 6);

    private IsoMath() {
    }

    /** Returns {screenX, screenY} for a world point, before scaling. O(1). */
    public static double[] project(double x, double y, double z) {
        return new double[] {(x - y) * COS30, (x + y) * SIN30 - z};
    }

    /** True if (px, py) lies inside the polygon with vertices (xs[i], ys[i]). O(n). */
    public static boolean contains(double[] xs, double[] ys, double px, double py) {
        boolean inside = false;
        int n = xs.length;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            boolean crosses = (ys[i] > py) != (ys[j] > py);
            if (crosses && px < (xs[j] - xs[i]) * (py - ys[i]) / (ys[j] - ys[i]) + xs[i]) {
                inside = !inside;
            }
        }
        return inside;
    }
}
