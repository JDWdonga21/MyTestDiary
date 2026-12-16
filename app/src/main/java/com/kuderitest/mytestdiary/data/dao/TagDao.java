package com.kuderitest.mytestdiary.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.kuderitest.mytestdiary.data.entity.JournalTag;
import com.kuderitest.mytestdiary.data.entity.Tag;

import java.util.List;

@Dao
public interface TagDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertTag(Tag tag);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertJournalTag(JournalTag journalTag);

    @Query("SELECT * FROM Tag ORDER BY name ASC")
    List<Tag> getAllTags();

    @Query("SELECT t.* FROM Tag t INNER JOIN JournalTag jt ON t.id = jt.tagId WHERE jt.journalId = :journalId")
    List<Tag> getTagsForJournal(int journalId);

    @Query("DELETE FROM JournalTag WHERE journalId = :journalId")
    void deleteTagsForJournal(int journalId);

    @Query("SELECT * FROM JournalEntry WHERE isDeleted = 0 AND id IN (SELECT journalId FROM JournalTag WHERE tagId = :tagId) ORDER BY recordDate DESC")
    List<com.kuderitest.mytestdiary.data.entity.JournalEntry> getJournalsByTag(int tagId);

    @Query("DELETE FROM Tag WHERE id = :tagId")
    void deleteTag(int tagId);
}
