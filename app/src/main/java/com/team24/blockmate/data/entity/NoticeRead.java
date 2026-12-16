package com.team24.blockmate.data.entity;

import androidx.room.Entity;

/** Marks that a person has opened a notice. Used for the unread count on Home. */
@Entity(tableName = "notice_reads", primaryKeys = {"noticeId", "personId"})
public class NoticeRead {

    public long noticeId;
    public long personId;

    public static NoticeRead of(long noticeId, long personId) {
        NoticeRead r = new NoticeRead();
        r.noticeId = noticeId;
        r.personId = personId;
        return r;
    }
}
