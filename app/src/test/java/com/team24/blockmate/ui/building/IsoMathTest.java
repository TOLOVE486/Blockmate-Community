package com.team24.blockmate.ui.building;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class IsoMathTest {

    private static final double EPS = 1e-9;

    @Test
    public void originProjectsToOrigin() {
        double[] p = IsoMath.project(0, 0, 0);
        assertEquals(0, p[0], EPS);
        assertEquals(0, p[1], EPS);
    }

    @Test
    public void axesProjectAt30Degrees() {
        double[] x = IsoMath.project(1, 0, 0);
        assertEquals(Math.sqrt(3) / 2, x[0], EPS);
        assertEquals(0.5, x[1], EPS);

        double[] y = IsoMath.project(0, 1, 0);
        assertEquals(-Math.sqrt(3) / 2, y[0], EPS);
        assertEquals(0.5, y[1], EPS);

        double[] z = IsoMath.project(0, 0, 1);   // up on screen means smaller y
        assertEquals(0, z[0], EPS);
        assertEquals(-1, z[1], EPS);
    }

    @Test
    public void pointInsideAndOutsideASquare() {
        double[] xs = {0, 10, 10, 0};
        double[] ys = {0, 0, 10, 10};
        assertTrue(IsoMath.contains(xs, ys, 5, 5));
        assertTrue(IsoMath.contains(xs, ys, 0.1, 9.9));
        assertFalse(IsoMath.contains(xs, ys, -1, 5));
        assertFalse(IsoMath.contains(xs, ys, 5, 11));
    }

    @Test
    public void concavePolygonNotchIsOutside() {
        // A "U" shape: the notch between the arms is outside.
        double[] xs = {0, 9, 9, 6, 6, 3, 3, 0};
        double[] ys = {0, 0, 9, 9, 3, 3, 9, 9};
        assertTrue(IsoMath.contains(xs, ys, 1.5, 7));
        assertTrue(IsoMath.contains(xs, ys, 7.5, 7));
        assertFalse(IsoMath.contains(xs, ys, 4.5, 7));
    }

    @Test
    public void sceneHasTenWindowsPerResidentialLevel() {
        List<IsoScene.Face> faces = IsoScene.build(12, 508);
        long windows = faces.stream().filter(f -> f.unit != 0).count();
        assertEquals(11 * 10, windows);
    }

    @Test
    public void sceneIsSortedBackToFront() {
        List<IsoScene.Face> faces = IsoScene.build(12, 508);
        for (int i = 1; i < faces.size(); i++) {
            assertTrue(faces.get(i - 1).depth <= faces.get(i).depth);
        }
    }

    @Test
    public void onlyTheViewersUnitIsLit() {
        List<IsoScene.Face> faces = IsoScene.build(12, 508);
        for (IsoScene.Face f : faces) {
            assertEquals(f.unit == 508, f.color == IsoScene.WINDOW_MINE);
        }
    }

    @Test
    public void tappingAWindowCentreFindsItsUnit() {
        List<IsoScene.Face> faces = IsoScene.build(12, 508);
        for (int unit : new int[] {101, 106, 107, 110, 508, 1110}) {
            IsoScene.Face w = faces.stream().filter(f -> f.unit == unit).findFirst().get();
            double cx = (w.xs[0] + w.xs[2]) / 2;
            double cy = (w.ys[0] + w.ys[2]) / 2;
            assertEquals(unit, IsoScene.unitAt(faces, cx, cy));
        }
    }

    @Test
    public void tappingAWallOrTheSkyFindsNoUnit() {
        List<IsoScene.Face> faces = IsoScene.build(12, 508);
        assertEquals(0, IsoScene.unitAt(faces, 0, -1000));
        // Ground-floor centre of the left face is the lobby: wall, no window.
        double[] lobby = IsoMath.project(1, IsoScene.DEPTH, 0.5);
        assertEquals(0, IsoScene.unitAt(faces, lobby[0], lobby[1]));
    }
}
