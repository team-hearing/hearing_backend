# Hearing Backend

한국 시대별 역사 사건을 다루는 Hearing 프로젝트의 백엔드.

## 스택

- Spring Boot 4.x (JDK 21 toolchain)
- Spring Data JPA + PostgreSQL 15
- Flyway (스키마 마이그레이션)
- Gradle (Wrapper 포함, 별도 설치 불필요)

## 도메인 구조

```
com.example.hearing
├── HearingApplication        - main
├── config                    - WebConfig (CORS 등)
└── domain
    ├── histevent             - 사건 + 이미지 + 영상
    │   ├── HistEvent / HistImage / HistVideo / ImageLicense
    │   ├── HistEventRepository
    │   ├── HistEventService / HistEventResponse
    │   └── HistEventController  (GET /hist-events/*)
    └── user                  - 사용자 (골격만)
        ├── User / UserRole
        └── UserRepository
```

## 첫 실행

### 1. PostgreSQL DB·사용자 생성 (1회)

PowerShell에서 (Postgres 슈퍼유저 비밀번호 입력 필요):

```powershell
$env:Path += ";C:\Program Files\PostgreSQL\15\bin"
psql -U postgres -c "CREATE USER hearing WITH PASSWORD 'hearing';"
psql -U postgres -c "CREATE DATABASE hearing OWNER hearing ENCODING 'UTF8';"
psql -U postgres -d hearing -c "GRANT ALL ON SCHEMA public TO hearing;"
```

### 2. 환경변수 (선택)

기본값을 그대로 쓰면 별도 설정 불필요. 운영에서는 다음 변수 사용:

| 변수 | 기본값 |
|-----|------|
| `DB_HOST` | localhost |
| `DB_PORT` | 5432 |
| `DB_NAME` | hearing |
| `DB_USER` | hearing |
| `DB_PASSWORD` | hearing |
| `SERVER_PORT` | 8080 |
| `SPRING_PROFILES_ACTIVE` | dev |

### 3. 실행

```powershell
.\gradlew bootRun
```

서버는 `http://localhost:8080`에서 동작. 첫 실행 시 Flyway가 `V1__init.sql`을 적용한다.

## 엔드포인트 (현재 단계)

| Method | Path | 설명 |
|-------|------|----|
| GET | `/hist-events/grouped-by-year` | 사건을 연도별로 그룹핑 (FE Admin/Timeline용) |
| GET | `/hist-events/{id}` | 사건 상세 |
| GET | `/actuator/health` | 헬스체크 |

## TODO

- [ ] 사건 등록/수정/삭제 (`POST/PUT/DELETE /hist-events`) — F301
- [ ] 미디어 업로드 (`POST /files/upload/:eventId`) — F302
- [ ] 위키미디어 / 국사편찬위 / 대한민국역사박물관 외부 API 연동 (Step 3)
- [ ] 공지사항·업데이트 엔드포인트
- [ ] 인증·권한 (admin)
- [ ] 다국어(한·영) 컨텐츠 응답
