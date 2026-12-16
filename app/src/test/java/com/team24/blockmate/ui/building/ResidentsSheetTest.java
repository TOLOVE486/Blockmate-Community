package com.team24.blockmate.ui.building;

import static org.junit.Assert.assertEquals;

import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.FakeRepository;
import com.team24.blockmate.data.repo.LedgerBootstrap;
import com.team24.blockmate.data.seed.DemoSeed;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class ResidentsSheetTest {

    @Test
    public void unit508ShowsTheThreeCurrentFlatmatesNotNoahWhoMovedOut() {
        LocalDate today = LocalDate.of(2026, 10, 18);
        FakeRepository repo = new FakeRepository(today, LedgerBootstrap.NONE);
        List<Long> ids = new ArrayList<>();
        for (Person p : ResidentsSheet.currentResidents(repo, DemoSeed.UNIT_508, today)) ids.add(p.id);
        assertEquals(Arrays.asList(DemoSeed.ALEX, DemoSeed.MIA, DemoSeed.LUCA), ids);
    }
}
