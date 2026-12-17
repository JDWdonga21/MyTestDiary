package com.kuderitest.mytestdiary.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "moment_notes")
public class MomentNote {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "record_date")
    public String recordDate; // yyyy-MM-dd

    @ColumnInfo(name = "recorded_at")
    public long recordedAt; // System.currentTimeMillis()

    @ColumnInfo(name = "content")
    public String content; // max 300자

    @ColumnInfo(name = "updated_at")
    public long updatedAt; // System.currentTimeMillis()

    @ColumnInfo(name = "is_deleted")
    public int isDeleted; // 0 or 1
}
