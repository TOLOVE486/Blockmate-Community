package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.team24.blockmate.model.NoticeKind;

import java.time.LocalDate;

/** Posted by the landlord; read-only for residents. */
@Entity(tableName = "notices")
public class Notice {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long authorId;
    public String title;
    public String body;
    /** Where in the building, e.g. "Rooftop" or "Levels 5-8". */
    public String location;
    public LocalDate date;
    public NoticeKind kind;

    public static Notice of(long id, long authorId, String title, String body, String location,
                            LocalDate date, NoticeKind kind) {
        Notice n = new Notice();
        n.id = id;
        n.authorId = authorId;
        n.title = title;
        n.body = body;
        n.location = location;
        n.date = date;
        n.kind = kind;
        return n;
    }

    public Notice copy() {
        return of(id, authorId, title, body, location, date, kind);
    }
}
