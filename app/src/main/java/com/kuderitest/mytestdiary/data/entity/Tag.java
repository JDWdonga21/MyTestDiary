package com.kuderitest.mytestdiary.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "Tag")
public class Tag {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String colorHex;
    public String createdAt;
}
