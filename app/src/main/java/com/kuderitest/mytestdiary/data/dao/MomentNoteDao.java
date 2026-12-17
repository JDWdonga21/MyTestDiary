package com.kuderitest.mytestdiary.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.kuderitest.mytestdiary.data.entity.MomentNote;

import java.util.List;

@Dao
public interface MomentNoteDao {

    @Insert
    long insert(MomentNote note);

    @Update
    void update(MomentNote note);

    @Delete
    void delete(MomentNote note);

    @Query("SELECT * FROM moment_notes WHERE record_date = :date ORDER BY recorded_at ASC")
    List<MomentNote> getByDate(String date);

    @Query("DELETE FROM moment_notes WHERE id = :id")
    void deleteById(int id);

    @Query("SELECT * FROM moment_notes ORDER BY recorded_at ASC")
    List<MomentNote> getAll();

    @Query("SELECT * FROM moment_notes WHERE id = :id LIMIT 1")
    MomentNote getById(int id);
}
