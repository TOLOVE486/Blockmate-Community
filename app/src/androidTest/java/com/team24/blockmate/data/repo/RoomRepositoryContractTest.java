package com.team24.blockmate.data.repo;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.team24.blockmate.data.db.AppDatabase;

import org.junit.After;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;

/** Runs the shared repository contract against SQLite on an emulator. */
@RunWith(AndroidJUnit4.class)
public class RoomRepositoryContractTest extends RepositoryContractTest {

    private final List<AppDatabase> opened = new ArrayList<>();

    @Override
    protected BlockmateRepository createRepository(LedgerBootstrap bootstrap) {
        AppDatabase db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        opened.add(db);
        RoomRepository repository = new RoomRepository(db, bootstrap);
        repository.resetDemoData(TODAY);
        return repository;
    }

    @After
    public void closeDatabases() {
        for (AppDatabase db : opened) {
            db.close();
        }
    }
}
