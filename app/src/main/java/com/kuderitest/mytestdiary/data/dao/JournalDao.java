package com.kuderitest.mytestdiary.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.kuderitest.mytestdiary.data.entity.JournalEntry;

import java.util.List;

@Dao
public interface JournalDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(JournalEntry entry);

    @Update
    void update(JournalEntry entry);

    @Query("SELECT * FROM JournalEntry WHERE isDeleted = 0 ORDER BY recordDate DESC, createdAt DESC")
    List<JournalEntry> getAll();

    @Query("SELECT * FROM JournalEntry WHERE recordDate = :date AND isDeleted = 0 ORDER BY createdAt DESC")
    List<JournalEntry> getByDate(String date);

    @Query("SELECT * FROM JournalEntry WHERE id = :id")
    JournalEntry getById(int id);

    @Query("SELECT * FROM JournalEntry WHERE isDeleted = 0 AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%') ORDER BY recordDate DESC")
    List<JournalEntry> search(String query);

    @Query("SELECT * FROM JournalEntry WHERE isDeleted = 0 AND isFavorite = 1 ORDER BY recordDate DESC")
    List<JournalEntry> getFavorites();

    @Query("SELECT * FROM JournalEntry WHERE isDeleted = 1 ORDER BY updatedAt DESC")
    List<JournalEntry> getDeleted();

    @Query("SELECT DISTINCT recordDate FROM JournalEntry WHERE isDeleted = 0")
    List<String> getDatesWithEntries();

    @Query("UPDATE JournalEntry SET isDeleted = 1, updatedAt = :now WHERE id = :id")
    void softDelete(int id, String now);

    @Query("UPDATE JournalEntry SET isDeleted = 0, updatedAt = :now WHERE id = :id")
    void restore(int id, String now);

    @Query("DELETE FROM JournalEntry WHERE id = :id")
    void hardDelete(int id);

    @Query("DELETE FROM JournalEntry WHERE isDeleted = 1")
    void hardDeleteAll();

    @Query("SELECT COUNT(*) FROM JournalEntry WHERE isDeleted = 0")
    int getTotalCount();

    @Query("SELECT AVG(moodScore) FROM JournalEntry WHERE isDeleted = 0 AND moodScore > 0")
    float getAvgMood();
}
