package com.team24.blockmate.data.repo;

import android.content.Context;

import com.team24.blockmate.data.db.AppDatabase;

import java.time.LocalDate;

/** Gives every page the same repository instance. */
public final class RepositoryProvider {

    /**
     * true: in-memory FakeRepository (works today, data resets when the app restarts).
     * false: RoomRepository (switch once Room is wired in and RoomRepositoryContractTest passes).
     */
    private static final boolean USE_FAKE_REPOSITORY = false;

    private static BlockmateRepository instance;
    private static LedgerBootstrap ledgerBootstrap = LedgerBootstrap.NONE;

    private RepositoryProvider() {
    }

    /** Call once from Application.onCreate() before the first get(), e.g. with the engine's implementation. */
    public static synchronized void setLedgerBootstrap(LedgerBootstrap bootstrap) {
        if (instance != null) {
            throw new IllegalStateException("Set the ledger bootstrap before the repository is first used.");
        }
        ledgerBootstrap = bootstrap;
    }

    public static synchronized BlockmateRepository get(Context context) {
        if (instance == null) {
            if (USE_FAKE_REPOSITORY) {
                instance = new FakeRepository(LocalDate.now(), ledgerBootstrap);
            } else {
                RoomRepository room = new RoomRepository(AppDatabase.getInstance(context), ledgerBootstrap);
                if (room.isEmpty()) {
                    room.resetDemoData(LocalDate.now());
                }
                instance = room;
            }
        }
        return instance;
    }
}
