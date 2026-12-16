package com.team24.blockmate.ui.building;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class IsoSceneTest {

    private static Map<Integer, Integer> windowColours(List<IsoScene.Face> faces) {
        Map<Integer, Integer> colours = new HashMap<>();
        for (IsoScene.Face f : faces) {
            if (f.unit != 0) colours.put(f.unit, f.color);
        }
        return colours;
    }

    @Test
    public void ownUnitIsBrightOccupiedUnitsAreDimmerOthersAreDark() {
        Set<Integer> occupied = new HashSet<>(Arrays.asList(508, 507, 310, 803));
        Map<Integer, Integer> colours = windowColours(IsoScene.build(12, 508, occupied));
        assertEquals(IsoScene.WINDOW_MINE, (int) colours.get(508));
        assertEquals(IsoScene.WINDOW_HOME, (int) colours.get(507));
        assertEquals(IsoScene.WINDOW_HOME, (int) colours.get(310));
        assertEquals(IsoScene.WINDOW_HOME, (int) colours.get(803));
        assertEquals(IsoScene.WINDOW_DARK, (int) colours.get(601));
    }

    @Test
    public void litWindowsAreExactlyTheOccupiedUnits() {
        Set<Integer> occupied = new HashSet<>(Arrays.asList(508, 507, 310, 803));
        Set<Integer> lit = new HashSet<>();
        for (Map.Entry<Integer, Integer> e : windowColours(IsoScene.build(12, 508, occupied)).entrySet()) {
            if (e.getValue() != IsoScene.WINDOW_DARK) lit.add(e.getKey());
        }
        assertEquals(occupied, lit);
    }
}
