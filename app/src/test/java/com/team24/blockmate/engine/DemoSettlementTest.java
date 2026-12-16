package com.team24.blockmate.engine;

import com.team24.blockmate.data.repo.*;
import com.team24.blockmate.data.seed.DemoSeed;
import org.junit.Test;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;

public class DemoSettlementTest {
    @Test public void lateGasAndConfirmedPaymentLeaveExactlyTwoTransfers() {
        LocalDate today = LocalDate.of(2026,10,18);
        FakeRepository repo = new FakeRepository(today,new EngineLedgerBootstrap());
        SettlementService service = new SettlementService(repo,today);
        service.addBill(DemoSeed.lateGasBill(today),Collections.emptyList());
        service.confirmPayment(3);
        Map<Long,Long> balances = service.balances(DemoSeed.UNIT_508);
        assertEquals(Long.valueOf(10710),balances.get(DemoSeed.ALEX));
        assertEquals(Long.valueOf(3714),balances.get(DemoSeed.MIA));
        assertEquals(Long.valueOf(-14424),balances.get(DemoSeed.NOAH));
        assertEquals(Long.valueOf(0),balances.get(DemoSeed.LUCA));
        List<Transfer> transfers = service.simplified(DemoSeed.UNIT_508);
        assertEquals(2,transfers.size());
        assertEquals(DemoSeed.NOAH,transfers.get(0).fromId);
        assertEquals(DemoSeed.ALEX,transfers.get(0).toId);
        assertEquals(10710,transfers.get(0).cents);
        assertEquals(DemoSeed.MIA,transfers.get(1).toId);
        assertEquals(3714,transfers.get(1).cents);
    }
}
