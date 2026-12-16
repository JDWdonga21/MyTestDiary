# DATABASE.md

## DB 버전 이력

| 버전 | 변경 내용 |
|------|----------|
| 1 | 초기 스키마 (DiaryInfo 단일 테이블) |
| 2 | Phase 1: 전체 스키마 재설계, DiaryInfo → JournalEntry 마이그레이션 |

---

## Phase 1 테이블 구조

### JournalEntry (일기)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | INTEGER PK AUTOINCREMENT | 고유 ID |
| recordDate | TEXT NOT NULL | 기록 대상 날짜 (yyyy-MM-dd) |
| title | TEXT | 제목 |
| content | TEXT | 본문 |
| weatherType | INTEGER | 날씨 (0~5, -1=미선택) |
| moodScore | INTEGER | 감정 점수 (1~5, 0=미선택) |
| isFavorite | INTEGER DEFAULT 0 | 즐겨찾기 |
| isDeleted | INTEGER DEFAULT 0 | 소프트 삭제 |
| createdAt | TEXT NOT NULL | 작성 시간 (yyyy-MM-dd HH:mm:ss) |
| updatedAt | TEXT NOT NULL | 수정 시간 |

### Tag (태그)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | INTEGER PK AUTOINCREMENT | |
| name | TEXT NOT NULL UNIQUE | 태그 이름 |
| colorHex | TEXT | 색상 코드 |
| createdAt | TEXT NOT NULL | |

### JournalTag (일기-태그 연결)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| journalId | INTEGER FK | JournalEntry.id |
| tagId | INTEGER FK | Tag.id |

### Attachment (첨부파일/사진)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | INTEGER PK AUTOINCREMENT | |
| journalId | INTEGER FK | JournalEntry.id |
| filePath | TEXT NOT NULL | 내부 저장소 경로 |
| mimeType | TEXT | image/jpeg 등 |
| sortOrder | INTEGER DEFAULT 0 | 정렬 순서 |
| createdAt | TEXT NOT NULL | |

### AppSettings (앱 설정)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| key | TEXT PK | 설정 키 |
| value | TEXT | 설정 값 |

---

## 마이그레이션 전략 (1 → 2)

```sql
-- 1. 새 테이블 생성
CREATE TABLE JournalEntry (...)
CREATE TABLE Tag (...)
CREATE TABLE JournalTag (...)
CREATE TABLE Attachment (...)
CREATE TABLE AppSettings (...)

-- 2. 기존 데이터 이전
INSERT INTO JournalEntry (id, recordDate, title, content, weatherType, createdAt, updatedAt)
SELECT id, substr(userDate, 1, 10), title, content, weatherType, writeDate, writeDate
FROM DiaryInfo

-- 3. 기존 테이블 보존 (백업용, 추후 삭제)
-- DiaryInfo는 삭제하지 않고 유지
```

---

## 향후 추가 테이블 (Phase 2~3)

- CalendarEvent, RecurrenceRule
- Todo, TodoOccurrence
- Habit, HabitLog
- MoodLog, ActivityLog
- TrackerDefinition, TrackerLog
- Template, TemplateField, TemplateEntry
- Goal, Review
- ModuleConfig, Reminder
