package com.kuderitest.mytestdiary.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "JournalEntry")
public class JournalEntry {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String recordDate;   // yyyy-MM-dd
    public String title;
    public String content;
    public int weatherType;     // 0~5, -1=미선택
    public int moodScore;       // 1~5, 0=미선택
    public int isFavorite;      // 0 or 1
    public int isDeleted;       // 0 or 1 (소프트 삭제)
    public String gratitude;     // 줄바꿈(\n) 구분 감사 항목
    public String createdAt;    // yyyy-MM-dd HH:mm:ss
    public String updatedAt;
}
