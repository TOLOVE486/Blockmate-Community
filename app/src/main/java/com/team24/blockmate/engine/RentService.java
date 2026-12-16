package com.team24.blockmate.engine;

import com.team24.blockmate.data.entity.*;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.model.PaymentStatus;
import java.time.LocalDate;

/**
 * Rent-only authorization and payment transitions, O(a+p) scans; never touches the flatmate ledger.
 */
public final class RentService {
  private final BlockmateRepository repo;

  public RentService(BlockmateRepository repo) {
    this.repo = repo;
  }

  public RentAgreement requireVisible(long viewer, long agreementId) {
    for (RentAgreement a : repo.getAllRentAgreements()) {
      if (a.id == agreementId && (viewer == a.tenantId || viewer == a.landlordId)) return a;
    }
    throw new IllegalArgumentException("Lease unavailable");
  }

  public long record(long actor, long agreementId, long cents, LocalDate date, String reference) {
    RentAgreement a = requireVisible(actor, agreementId);
    if (actor != a.tenantId || cents <= 0 || date == null || date.isAfter(LocalDate.now()))
      throw new IllegalArgumentException("Invalid rent payment");
    return repo.addRentPayment(
        RentPayment.of(
            0,
            a.id,
            cents,
            date,
            reference == null ? "" : reference.trim(),
            PaymentStatus.PENDING));
  }

  public void respond(long actor, long agreementId, long paymentId, boolean confirm) {
    RentAgreement a = requireVisible(actor, agreementId);
    if (actor != a.landlordId)
      throw new IllegalArgumentException("Only the landlord may confirm rent");
    for (RentPayment p : repo.getRentPayments(a.id)) {
      if (p.id == paymentId && p.status == PaymentStatus.PENDING) {
        repo.updateRentPaymentStatus(
            p.id, confirm ? PaymentStatus.CONFIRMED : PaymentStatus.REJECTED);
        return;
      }
    }
    throw new IllegalArgumentException("Pending payment unavailable");
  }
}
