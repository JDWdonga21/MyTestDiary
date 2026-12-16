package com.kuderitest.mytestdiary.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "Attachment",
    foreignKeys = @ForeignKey(entity = JournalEntry.class, parentColumns = "id", childColumns = "journalId", onDelete = ForeignKey.CASCADE),
    indices = {@Index("journalId")}
)
public class Attachment {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int journalId;
    public String filePath;
    public String mimeType;
    public int sortOrder;
    public String createdAt;
}
