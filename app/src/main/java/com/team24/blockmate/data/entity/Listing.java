package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.team24.blockmate.model.Availability;
import com.team24.blockmate.model.ItemCondition;
import com.team24.blockmate.model.ListingCategory;
import com.team24.blockmate.model.ListingStatus;

import java.time.LocalDate;

/**
 * A second-hand item for sale inside the building. Structured fields are enums rendered per language;
 * the optional free-text note is shown in the language it was written in (noteLanguage).
 */
@Entity(tableName = "listings", indices = {@Index("sellerId")})
public class Listing {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long sellerId;
    public String title;
    public ListingCategory category;
    public ItemCondition condition;
    public Availability availability;
    public long priceCents;
    public String note;
    public String noteLanguage;
    public ListingStatus status;
    /** Set while status is RESERVED. */
    public Long reservedById;
    public LocalDate createdOn;

    public static Listing of(long id, long sellerId, String title, ListingCategory category,
                             ItemCondition condition, Availability availability, long priceCents,
                             String note, String noteLanguage, LocalDate createdOn) {
        Listing l = new Listing();
        l.id = id;
        l.sellerId = sellerId;
        l.title = title;
        l.category = category;
        l.condition = condition;
        l.availability = availability;
        l.priceCents = priceCents;
        l.note = note;
        l.noteLanguage = noteLanguage;
        l.status = ListingStatus.AVAILABLE;
        l.createdOn = createdOn;
        return l;
    }

    public Listing copy() {
        Listing l = of(id, sellerId, title, category, condition, availability, priceCents, note, noteLanguage, createdOn);
        l.status = status;
        l.reservedById = reservedById;
        return l;
    }
}
