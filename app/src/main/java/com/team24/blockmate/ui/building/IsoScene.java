package com.team24.blockmate.ui.building;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * The building as a list of flat polygons, already projected and sorted back to front.
 * Ported from renderBuilding() in docs/reference/web_prototype.html.
 *
 * <p>Painter's algorithm: every face gets a depth and the list is sorted ascending, so drawing in
 * list order paints far faces first and near faces (windows) over them. Building the scene is
 * O(L·U) for L levels and U units per level; the sort is O(F log F) for F faces.
 */
public final class IsoScene {

    /** Footprint in world units: 6 units wide on the left face, 4 deep on the right face. */
    static final int WIDTH = 6;
    static final int DEPTH = 4;
    static final double FLOOR_HEIGHT = 1.15;

    static final int GROUND = 0xFF101A2E;
    static final int PAVEMENT = 0xFF33425C;
    static final int LEFT_WALL = 0xFF8F98A4;
    static final int RIGHT_WALL = 0xFF717B88;
    static final int ROOF = 0xFFB4BCC6;
    static final int DOOR = 0xFF2A3448;
    static final int WINDOW_DARK = 0xFF243553;
    public static final int WINDOW_MINE = 0xFFF4C34A;
    /** Someone else lives here: lit, but dimmer than the viewer's own unit. */
    public static final int WINDOW_HOME = 0xFFB8933F;

    /** One projected polygon. {@code unit} is the unit number for windows and 0 for everything else. */
    public static final class Face {
        public final double[] xs;
        public final double[] ys;
        public final int color;
        public final double depth;
        public final int unit;

        Face(double[][] world, int color, double depth, int unit) {
            xs = new double[world.length];
            ys = new double[world.length];
            for (int i = 0; i < world.length; i++) {
                double[] p = IsoMath.project(world[i][0], world[i][1], world[i][2]);
                xs[i] = p[0];
                ys[i] = p[1];
            }
            this.color = color;
            this.depth = depth;
            this.unit = unit;
        }
    }

    private IsoScene() {
    }

    /**
     * @param floors   total floors including the lobby (level 0 has no units)
     * @param litUnit  the viewer's unit number, drawn in amber; pass 0 for none
     */
    public static List<Face> build(int floors, int litUnit) {
        return build(floors, litUnit, Collections.emptySet());
    }

    /**
     * @param occupied unit numbers with at least one resident; only these (and {@code litUnit}) are lit,
     *                 so a lit window always means someone lives there and can be tapped
     */
    public static List<Face> build(int floors, int litUnit, Set<Integer> occupied) {
        double h = floors * FLOOR_HEIGHT;
        List<Face> faces = new ArrayList<>();
        faces.add(new Face(rect(-1.5, -1.5, WIDTH + 1.5, DEPTH + 1.5), GROUND, -99, 0));
        faces.add(new Face(rect(-0.4, -0.4, WIDTH + 0.4, DEPTH + 0.4), PAVEMENT, -98, 0));
        faces.add(new Face(new double[][] {{0, DEPTH, 0}, {WIDTH, DEPTH, 0}, {WIDTH, DEPTH, h}, {0, DEPTH, h}},
                LEFT_WALL, 0, 0));
        faces.add(new Face(new double[][] {{WIDTH, 0, 0}, {WIDTH, DEPTH, 0}, {WIDTH, DEPTH, h}, {WIDTH, 0, h}},
                RIGHT_WALL, 0, 0));
        faces.add(new Face(new double[][] {{0, 0, h}, {WIDTH, 0, h}, {WIDTH, DEPTH, h}, {0, DEPTH, h}}, ROOF, 1, 0));
        faces.add(new Face(new double[][] {{2.4, DEPTH, 0}, {3.6, DEPTH, 0}, {3.6, DEPTH, 0.9}, {2.4, DEPTH, 0.9}},
                DOOR, 0.5, 0));

        for (int level = 1; level < floors; level++) {
            double z0 = level * FLOOR_HEIGHT + 0.3;
            double z1 = level * FLOOR_HEIGHT + 0.85;
            for (int i = 0; i < WIDTH; i++) {          // left face: units x01-x06
                int unit = level * 100 + i + 1;
                faces.add(new Face(new double[][] {
                        {i + 0.18, DEPTH, z0}, {i + 0.82, DEPTH, z0}, {i + 0.82, DEPTH, z1}, {i + 0.18, DEPTH, z1}},
                        windowColor(unit, litUnit, occupied), 0.6, unit));
            }
            for (int j = 0; j < DEPTH; j++) {          // right face: units x07-x10
                int unit = level * 100 + 7 + j;
                faces.add(new Face(new double[][] {
                        {WIDTH, j + 0.18, z0}, {WIDTH, j + 0.82, z0}, {WIDTH, j + 0.82, z1}, {WIDTH, j + 0.18, z1}},
                        windowColor(unit, litUnit, occupied), 0.6, unit));
            }
        }
        // List.sort is stable, so faces with equal depth keep their insertion order.
        faces.sort(Comparator.comparingDouble(f -> f.depth));
        return faces;
    }

    /**
     * The unit whose window contains the point, or 0. Checks front to back (reverse paint order)
     * so the face drawn on top wins. O(F) faces, each O(1) since windows have 4 vertices.
     */
    public static int unitAt(List<Face> faces, double x, double y) {
        for (int i = faces.size() - 1; i >= 0; i--) {
            Face f = faces.get(i);
            if (f.unit != 0 && IsoMath.contains(f.xs, f.ys, x, y)) {
                return f.unit;
            }
        }
        return 0;
    }

    private static int windowColor(int unit, int litUnit, Set<Integer> occupied) {
        if (unit == litUnit) {
            return WINDOW_MINE;
        }
        return occupied.contains(unit) ? WINDOW_HOME : WINDOW_DARK;
    }

    private static double[][] rect(double x0, double y0, double x1, double y1) {
        return new double[][] {{x0, y0, 0}, {x1, y0, 0}, {x1, y1, 0}, {x0, y1, 0}};
    }
}
