package com.kuderitest.mytestdiary.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
    tableName = "JournalTag",
    primaryKeys = {"journalId", "tagId"},
    foreignKeys = {
        @ForeignKey(entity = JournalEntry.class, parentColumns = "id", childColumns = "journalId", onDelete = ForeignKey.CASCADE),
        @ForeignKey(entity = Tag.class, parentColumns = "id", childColumns = "tagId", onDelete = ForeignKey.CASCADE)
    },
    indices = {@Index("tagId")}
)
public class JournalTag {
    public int journalId;
    public int tagId;
}
