package com.kuderitest.mytestdiary.data.repository;

import android.content.Context;

import com.kuderitest.mytestdiary.data.db.AppDatabase;
import com.kuderitest.mytestdiary.data.entity.Attachment;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.data.entity.JournalTag;
import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.data.entity.Tag;
import com.kuderitest.mytestdiary.sync.SyncManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class JournalRepository {

    private final AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public JournalRepository(Context context) {
        db = AppDatabase.getInstance(context);
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
    }

    private final SyncManager sync = SyncManager.getInstance();

    // 일기 저장 (동기, 백그라운드 스레드에서 호출)
    public long saveJournal(JournalEntry entry) {
        String now = now();
        if (entry.createdAt == null) entry.createdAt = now;
        entry.updatedAt = now;
        long id = db.journalDao().insert(entry);
        entry.id = (int) id;
        sync.uploadJournal(entry);
        return id;
    }

    public void updateJournal(JournalEntry entry) {
        entry.updatedAt = now();
        db.journalDao().update(entry);
        sync.uploadJournal(entry);
    }

    public void softDeleteJournal(int id) {
        String now = now();
        db.journalDao().softDelete(id, now);
        sync.deleteJournalCloud(id, now);
    }

    public void restoreJournal(int id) {
        String now = now();
        db.journalDao().restore(id, now);
        JournalEntry entry = db.journalDao().getById(id);
        if (entry != null) sync.uploadJournal(entry);
    }

    public void hardDeleteJournal(int id) {
        db.journalDao().hardDelete(id);
        // 완전 삭제는 클라우드에서도 삭제
        sync.deleteJournalCloud(id, now());
    }

    public void hardDeleteAll() {
        db.journalDao().hardDeleteAll();
    }

    public void hardDeleteByIds(List<Integer> ids) {
        for (int id : ids) db.journalDao().hardDelete(id);
    }

    public JournalEntry getById(int id) {
        return db.journalDao().getById(id);
    }

    public List<JournalEntry> getAll() {
        return db.journalDao().getAll();
    }

    public List<JournalEntry> getByDate(String date) {
        return db.journalDao().getByDate(date);
    }

    public List<JournalEntry> search(String query) {
        return db.journalDao().search(query);
    }

    public List<JournalEntry> getFavorites() {
        return db.journalDao().getFavorites();
    }

    public List<JournalEntry> getDeleted() {
        return db.journalDao().getDeleted();
    }

    public List<String> getDatesWithEntries() {
        return db.journalDao().getDatesWithEntries();
    }

    public int getTotalCount() {
        return db.journalDao().getTotalCount();
    }

    public float getAvgMood() {
        return db.journalDao().getAvgMood();
    }

    // 태그
    public long saveTag(Tag tag) {
        tag.createdAt = now();
        return db.tagDao().insertTag(tag);
    }

    public void setTagsForJournal(int journalId, List<Integer> tagIds) {
        db.tagDao().deleteTagsForJournal(journalId);
        for (int tagId : tagIds) {
            JournalTag jt = new JournalTag();
            jt.journalId = journalId;
            jt.tagId = tagId;
            db.tagDao().insertJournalTag(jt);
        }
    }

    public List<Tag> getAllTags() {
        return db.tagDao().getAllTags();
    }

    public List<Tag> getTagsForJournal(int journalId) {
        return db.tagDao().getTagsForJournal(journalId);
    }

    // 첨부파일
    public long saveAttachment(Attachment attachment) {
        attachment.createdAt = now();
        return db.attachmentDao().insert(attachment);
    }

    public List<Attachment> getAttachments(int journalId) {
        return db.attachmentDao().getByJournal(journalId);
    }

    public void deleteAttachment(int id) {
        db.attachmentDao().delete(id);
    }

    public List<Attachment> getAllImages() {
        return db.attachmentDao().getAllImages();
    }

    // 순간 메모
    public long saveMomentNote(MomentNote note) {
        note.updatedAt = System.currentTimeMillis();
        long id = db.momentNoteDao().insert(note);
        note.id = (int) id;
        sync.uploadMomentNote(note);
        return id;
    }

    public List<MomentNote> getMomentNotesByDate(String date) {
        return db.momentNoteDao().getByDate(date);
    }

    public void deleteMomentNote(int id) {
        sync.deleteMomentCloud(id, System.currentTimeMillis());
        db.momentNoteDao().deleteById(id);
    }

    public void updateMomentNote(MomentNote note) {
        note.updatedAt = System.currentTimeMillis();
        db.momentNoteDao().update(note);
        sync.uploadMomentNote(note);
    }

    public List<MomentNote> getAllMomentNotes() {
        return db.momentNoteDao().getAll();
    }

    public ExecutorService getExecutor() {
        return executor;
    }
}
