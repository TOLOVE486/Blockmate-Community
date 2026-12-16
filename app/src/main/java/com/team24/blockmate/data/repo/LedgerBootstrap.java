package com.team24.blockmate.data.repo;

import com.team24.blockmate.data.entity.LedgerEntry;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * Builds the ledger after the demo seed is loaded, so the seed never contains hand-written ledger lines.
 * The engine calls LedgerService.post() for every ACTIVE bill, plus one PAYMENT entry
 * for every CONFIRMED payment. The default {@link #NONE} leaves the ledger empty.
 */
public interface LedgerBootstrap {

    LedgerBootstrap NONE = (repository, today) -> Collections.emptyList();

    List<LedgerEntry> buildInitialLedger(BlockmateRepository repository, LocalDate today);
}
