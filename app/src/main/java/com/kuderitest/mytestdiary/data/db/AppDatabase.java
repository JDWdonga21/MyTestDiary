package com.kuderitest.mytestdiary.data.db;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.kuderitest.mytestdiary.data.dao.AttachmentDao;
import com.kuderitest.mytestdiary.data.dao.JournalDao;
import com.kuderitest.mytestdiary.data.dao.MomentNoteDao;
import com.kuderitest.mytestdiary.data.dao.TagDao;
import com.kuderitest.mytestdiary.data.entity.AppSettings;
import com.kuderitest.mytestdiary.data.entity.Attachment;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.data.entity.JournalTag;
import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.data.entity.Tag;

@Database(
    entities = {JournalEntry.class, Tag.class, JournalTag.class, Attachment.class, AppSettings.class, MomentNote.class},
    version = 6,
    exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public abstract JournalDao journalDao();
    public abstract TagDao tagDao();
    public abstract AttachmentDao attachmentDao();
    public abstract MomentNoteDao momentNoteDao();

    // 기존 DiaryInfo(v1) → 새 스키마(v2) 마이그레이션
    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            // 새 테이블 생성
            db.execSQL("CREATE TABLE IF NOT EXISTS `JournalEntry` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "`recordDate` TEXT NOT NULL," +
                "`title` TEXT," +
                "`content` TEXT," +
                "`weatherType` INTEGER NOT NULL DEFAULT -1," +
                "`moodScore` INTEGER NOT NULL DEFAULT 0," +
                "`isFavorite` INTEGER NOT NULL DEFAULT 0," +
                "`isDeleted` INTEGER NOT NULL DEFAULT 0," +
                "`createdAt` TEXT NOT NULL," +
                "`updatedAt` TEXT NOT NULL)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `Tag` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "`name` TEXT," +
                "`colorHex` TEXT," +
                "`createdAt` TEXT)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `JournalTag` (" +
                "`journalId` INTEGER NOT NULL," +
                "`tagId` INTEGER NOT NULL," +
                "PRIMARY KEY(`journalId`, `tagId`)," +
                "FOREIGN KEY(`journalId`) REFERENCES `JournalEntry`(`id`) ON DELETE CASCADE," +
                "FOREIGN KEY(`tagId`) REFERENCES `Tag`(`id`) ON DELETE CASCADE)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `Attachment` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "`journalId` INTEGER NOT NULL," +
                "`filePath` TEXT NOT NULL," +
                "`mimeType` TEXT," +
                "`sortOrder` INTEGER NOT NULL DEFAULT 0," +
                "`createdAt` TEXT NOT NULL," +
                "FOREIGN KEY(`journalId`) REFERENCES `JournalEntry`(`id`) ON DELETE CASCADE)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `AppSettings` (" +
                "`key` TEXT NOT NULL," +
                "`value` TEXT," +
                "PRIMARY KEY(`key`))");

            // 기존 DiaryInfo 데이터를 JournalEntry로 이전
            // userDate는 "yyyy/MM/dd E요일" 형식 → recordDate는 "yyyy-MM-dd" 형식으로 변환
            db.execSQL("INSERT OR IGNORE INTO JournalEntry (id, recordDate, title, content, weatherType, moodScore, isFavorite, isDeleted, createdAt, updatedAt) " +
                "SELECT id, " +
                "REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(substr(userDate,1,10),'/','-'),'월요일',''),'화요일',''),'수요일',''),'목요일',''),'금요일',''),'토요일',''),'일요일',''),' ',''),'','')" +
                ", title, content, weatherType, 0, 0, 0, writeDate, writeDate FROM DiaryInfo");
        }
    };

    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE JournalEntry ADD COLUMN `gratitude` TEXT");
        }
    };

    static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_JournalTag_tagId` ON `JournalTag` (`tagId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_Attachment_journalId` ON `Attachment` (`journalId`)");
        }
    };

    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE moment_notes ADD COLUMN `updated_at` INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE moment_notes ADD COLUMN `is_deleted` INTEGER NOT NULL DEFAULT 0");
        }
    };

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `moment_notes` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "`record_date` TEXT," +
                "`recorded_at` INTEGER NOT NULL," +
                "`content` TEXT)");
        }
    };

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AppDatabase.class,
                        "MyDiart.db"
                    )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
