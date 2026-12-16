package com.kuderitest.mytestdiary.data.repository;

import android.content.Context;

import com.kuderitest.mytestdiary.data.db.AppDatabase;
import com.kuderitest.mytestdiary.data.entity.Attachment;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.data.entity.JournalTag;
import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.data.entity.Tag;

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

    // 일기 저장 (동기, 백그라운드 스레드에서 호출)
    public long saveJournal(JournalEntry entry) {
        String now = now();
        if (entry.createdAt == null) entry.createdAt = now;
        entry.updatedAt = now;
        return db.journalDao().insert(entry);
    }

    public void updateJournal(JournalEntry entry) {
        entry.updatedAt = now();
        db.journalDao().update(entry);
    }

    public void softDeleteJournal(int id) {
        db.journalDao().softDelete(id, now());
    }

    public void restoreJournal(int id) {
        db.journalDao().restore(id, now());
    }

    public void hardDeleteJournal(int id) {
        db.journalDao().hardDelete(id);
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
        return db.momentNoteDao().insert(note);
    }

    public List<MomentNote> getMomentNotesByDate(String date) {
        return db.momentNoteDao().getByDate(date);
    }

    public void deleteMomentNote(int id) {
        db.momentNoteDao().deleteById(id);
    }

    public void updateMomentNote(MomentNote note) {
        db.momentNoteDao().update(note);
    }

    public List<MomentNote> getAllMomentNotes() {
        return db.momentNoteDao().getAll();
    }

    public ExecutorService getExecutor() {
        return executor;
    }
}
