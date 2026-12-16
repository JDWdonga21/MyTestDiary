# AGENTS.md — 개발 에이전트 공통 작업 규칙

## 프로젝트 기본 정보

- 언어: Java
- DB: Room ORM (SQLite), DB_VERSION 관리 필수
- UI: Fragment + ViewBinding + Material Design 3
- 패키지: com.kuderitest.mytestdiary

## 필수 준수 사항

1. 기능 추가 시 TASKS.md의 해당 항목을 완료로 표시한다.
2. DB 스키마 변경 시 반드시 마이그레이션을 작성하고 DATABASE.md를 갱신한다.
3. 기존 사용자 데이터를 삭제하는 작업은 사용자 확인 후 진행한다.
4. 테스트 없이 기능이 완료되었다고 보고하지 않는다.
5. 하드코딩된 더미 데이터로 기능이 완성된 것처럼 위장하지 않는다.
6. API 키와 민감 정보를 소스 코드에 포함하지 않는다.

## 코드 작성 규칙

- 모든 DB 접근은 Repository를 통해 수행한다.
- Activity/Fragment에서 직접 DAO를 호출하지 않는다.
- ViewBinding을 사용하고 findViewById를 최소화한다.
- 비동기 DB 작업은 Thread 또는 ExecutorService를 사용한다 (LiveData 미사용 시).
- 이미지 파일은 앱 내부 저장소(getFilesDir())에 저장한다.

## 단계별 작업 순서

Phase N 작업 시:
1. TASKS.md에서 해당 Phase 항목 확인
2. 구현
3. 빌드 확인
4. 기능 동작 확인
5. TASKS.md 체크 업데이트
6. 사용자에게 결과 보고

## 알려진 제약사항

- targetSdk 36 (Android 16) — 엣지-투-엣지 UI 필수 대응
- minSdk 21 — API 21 미만 기능 사용 금지
- AdMob 배너는 MainActivity 하단에 유지
