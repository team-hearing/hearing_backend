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

### 4. 한국사 시드 (1회)

빈 DB에 한국사 38건을 위키백과에서 자동 수집해 채워넣는다.
이미 동일 이름 사건이 있으면 스킵하므로 여러 번 돌려도 안전.

```powershell
.\gradlew bootRun --args='--spring.profiles.active=seed'
```

시드 작업 후 자동 종료. 결과 통계가 로그에 출력된다 (예: `삽입 38건 (이미지 있음 26, 이미지 없음 12)`). 위키 페이지를 못 찾거나 이미지가 없는 사건은 추후 공공데이터 API(`contents.history.go.kr`, `archive.much.go.kr`)로 보완 예정.

## 엔드포인트 (현재 단계)

| Method | Path | 설명 |
|-------|------|----|
| GET | `/hist-events/grouped-by-year` | 사건을 연도별로 그룹핑 (FE Admin/Timeline용) |
| GET | `/hist-events/{id}` | 사건 상세 |
| GET | `/actuator/health` | 헬스체크 |

## TODO

- [ ] 사건 등록/수정/삭제 (`POST/PUT/DELETE /hist-events`) — F301
- [ ] 미디어 업로드 (`POST /files/upload/:eventId`) — F302
- [x] 위키백과 외부 API 연동 (한국사 시드 — 26/38 이미지)
- [ ] 위키미디어 Commons API로 이미지 라이선스 정확히 조회 (현재 모두 OTHER)
- [ ] 누락 12건 보완: 국사편찬위 / 대한민국역사박물관 API
- [ ] 세계사 시드 (en.wikipedia.org)
- [ ] 공지사항·업데이트 엔드포인트
- [ ] 인증·권한 (admin)
- [ ] 다국어(한·영) 컨텐츠 응답
