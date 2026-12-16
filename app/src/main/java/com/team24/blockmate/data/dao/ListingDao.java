package com.team24.blockmate.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.team24.blockmate.data.entity.Listing;

import java.util.List;

@Dao
public interface ListingDao {

    @Insert
    long insert(Listing listing);

    @Insert
    void insertAll(List<Listing> listings);

    @Update
    void update(Listing listing);

    @Query("SELECT * FROM listings ORDER BY createdOn DESC, id DESC")
    List<Listing> getAll();

    @Query("SELECT * FROM listings WHERE id = :listingId")
    Listing getById(long listingId);

    @Query("DELETE FROM listings")
    void deleteAll();
}
