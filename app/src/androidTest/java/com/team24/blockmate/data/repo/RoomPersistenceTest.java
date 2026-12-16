package com.team24.blockmate.data.repo;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.team24.blockmate.data.db.AppDatabase;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.engine.EngineLedgerBootstrap;
import com.team24.blockmate.model.ListingStatus;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class RoomPersistenceTest {
  @Test
  public void reservationSurvivesReopenAndResetRestoresSeed() {
    Context context = ApplicationProvider.getApplicationContext();
    String name = "reservation-persistence-test.db";
    context.deleteDatabase(name);
    LocalDate today = LocalDate.of(2026, 10, 18);
    AppDatabase db =
        Room.databaseBuilder(context, AppDatabase.class, name).allowMainThreadQueries().build();
    long id;
    try {
      RoomRepository repo = new RoomRepository(db, new EngineLedgerBootstrap());
      assertTrue(repo.isEmpty());
      repo.resetDemoData(today);
      Listing listing =
          repo.getListings().stream()
              .filter(l -> l.status == ListingStatus.AVAILABLE)
              .findFirst()
              .get();
      id = listing.id;
      listing.status = ListingStatus.RESERVED;
      listing.reservedById = 1L;
      repo.updateListing(listing);
      assertFalse(repo.getLedgerForUnit(508).isEmpty());
    } finally {
      db.close();
    }
    db = Room.databaseBuilder(context, AppDatabase.class, name).allowMainThreadQueries().build();
    try {
      RoomRepository repo = new RoomRepository(db, new EngineLedgerBootstrap());
      assertFalse(repo.isEmpty());
      assertEquals(ListingStatus.RESERVED, repo.getListing(id).status);
      assertEquals(Long.valueOf(1), repo.getListing(id).reservedById);
      repo.resetDemoData(today);
      assertEquals(ListingStatus.AVAILABLE, repo.getListing(id).status);
    } finally {
      db.close();
      context.deleteDatabase(name);
    }
  }
}
