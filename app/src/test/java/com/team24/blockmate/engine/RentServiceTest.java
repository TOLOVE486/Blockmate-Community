package com.team24.blockmate.engine;

import static org.junit.Assert.*;

import com.team24.blockmate.data.entity.*;
import com.team24.blockmate.data.repo.*;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.model.PaymentStatus;
import java.time.LocalDate;
import org.junit.Test;

public class RentServiceTest {
  private final BlockmateRepository repo =
      new FakeRepository(LocalDate.of(2026, 10, 18), LedgerBootstrap.NONE);
  private final RentService service = new RentService(repo);

  @Test
  public void tenantLogsLandlordConfirmsWithoutFlatmateLedger() {
    RentAgreement a = repo.getRentAgreementForTenant(DemoSeed.LUCA);
    long id = service.record(a.tenantId, a.id, 35000, LocalDate.of(2026, 10, 18), "rent");
    service.respond(a.landlordId, a.id, id, true);
    RentPayment p = repo.getRentPayments(a.id).stream().filter(x -> x.id == id).findFirst().get();
    assertEquals(PaymentStatus.CONFIRMED, p.status);
    assertTrue(repo.getLedgerForUnit(DemoSeed.UNIT_508).isEmpty());
  }

  @Test(expected = IllegalArgumentException.class)
  public void flatmateCannotSeeLease() {
    service.requireVisible(DemoSeed.MIA, repo.getRentAgreementForTenant(DemoSeed.LUCA).id);
  }

  @Test(expected = IllegalArgumentException.class)
  public void tenantCannotConfirmOwnPayment() {
    RentAgreement a = repo.getRentAgreementForTenant(DemoSeed.LUCA);
    long id = service.record(a.tenantId, a.id, 100, LocalDate.of(2026, 10, 18), "");
    service.respond(a.tenantId, a.id, id, true);
  }

  @Test(expected = IllegalArgumentException.class)
  public void rejectedCannotLaterBeConfirmed() {
    RentAgreement a = repo.getRentAgreementForTenant(DemoSeed.LUCA);
    long id = service.record(a.tenantId, a.id, 100, LocalDate.of(2026, 10, 18), "");
    service.respond(a.landlordId, a.id, id, false);
    service.respond(a.landlordId, a.id, id, true);
  }
}
