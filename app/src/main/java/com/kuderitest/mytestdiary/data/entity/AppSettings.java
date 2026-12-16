package com.kuderitest.mytestdiary.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "AppSettings")
public class AppSettings {
    @PrimaryKey
    @NonNull
    public String key = "";
    public String value;
}
