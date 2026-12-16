package com.team24.blockmate.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.NoticeRead;

import java.util.List;

@Dao
public interface NoticeDao {

    @Insert
    long insert(Notice notice);

    @Insert
    void insertAll(List<Notice> notices);

    @Query("SELECT * FROM notices ORDER BY date, id")
    List<Notice> getAll();

    /** Marking twice is harmless. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void markRead(NoticeRead read);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertReads(List<NoticeRead> reads);

    @Query("SELECT COUNT(*) FROM notice_reads WHERE noticeId = :noticeId AND personId = :personId")
    int countReads(long noticeId, long personId);

    @Query("SELECT COUNT(*) FROM notices WHERE id NOT IN "
            + "(SELECT noticeId FROM notice_reads WHERE personId = :personId)")
    int countUnread(long personId);

    @Query("DELETE FROM notices")
    void deleteAllNotices();

    @Query("DELETE FROM notice_reads")
    void deleteAllReads();
}
