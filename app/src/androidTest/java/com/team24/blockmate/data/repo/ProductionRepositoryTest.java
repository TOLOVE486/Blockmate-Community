package com.team24.blockmate.data.repo;

import static org.junit.Assert.*;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.model.ListingStatus;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Can also be run alone, then followed by an external force-stop/relaunch persistence check. */
@RunWith(AndroidJUnit4.class)
public class ProductionRepositoryTest {
  @Test
  public void productionProviderStoresAReservation() throws Exception {
    BlockmateRepository repo = RepositoryProvider.get(ApplicationProvider.getApplicationContext());
    assertTrue(repo instanceof RoomRepository);
    repo.resetDemoData(LocalDate.now());
    Listing listing =
        repo.getListings().stream()
            .filter(l -> l.status == ListingStatus.AVAILABLE && l.sellerId != DemoSeed.ALEX)
            .findFirst()
            .get();
    listing.status = listing.status.transitionTo(ListingStatus.RESERVED);
    listing.reservedById = DemoSeed.ALEX;
    repo.updateListing(listing);
    assertEquals(ListingStatus.RESERVED, repo.getListing(listing.id).status);
    assertEquals(Long.valueOf(DemoSeed.ALEX), repo.getListing(listing.id).reservedById);
  }
}
