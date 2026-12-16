package com.kuderitest.mytestdiary.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.kuderitest.mytestdiary.data.entity.Attachment;

import java.util.List;

@Dao
public interface AttachmentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Attachment attachment);

    @Query("SELECT * FROM Attachment WHERE journalId = :journalId ORDER BY sortOrder ASC")
    List<Attachment> getByJournal(int journalId);

    @Query("DELETE FROM Attachment WHERE id = :id")
    void delete(int id);

    @Query("DELETE FROM Attachment WHERE journalId = :journalId")
    void deleteAllByJournal(int journalId);

    @Query("SELECT * FROM Attachment ORDER BY createdAt DESC")
    List<Attachment> getAllImages();
}
