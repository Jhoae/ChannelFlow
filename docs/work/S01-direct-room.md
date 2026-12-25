# S01 · 두 계정이 같은 개인 대화방 열기

**Done** · 2026-12-25 19:59~20:41 KST. [로드맵](../README.md#구현-로드맵) 첫 제품 단계. [지침](../../AGENTS.md) · [결정](../project/decisions.md) · [S01 계약](../project/architecture.md#s01-구현-계약) · [기록](../automation/findings.md) · [보안](../automation/security.md).

## 목표·범위와 계약

실습을 실행하지 않고 A와 B가 각자 가입·로그인하고 공개 ID를 교환한다. 양방향 개설 후 같은 빈 방을 목록에서 다시 열 수 있다. C는 조회할 수 없다. HTTP만 사용. 계정·비밀번호·방·정렬된 쌍·멤버 5개 표를 빈 MySQL에 Flyway로 적용한다. 기존 실습·데이터 이관·기본 계정·WebSocket·메시지·이벤트·Google·다중 서버·외부 운영 제외. Git 반영·AWS·배포 금지.

- 생성: 독립 `backend/` Java 21·Boot 4.1 MVC/Security/Session·MyBatis XML·JUnit, `frontend/` React·TS·Vite, `infra/local/compose.yaml` MySQL·Redis, 이 기록. 수정: 문서 지도·실행 안내·문제 기록·제외 정책 필요분. 삭제 없음.
- API: 계약표의 8개 경로. 가입 JSON email/password/displayName, 로그인 폼 email/password, CSRF 응답 headerName/token, 내 정보 userId/displayName, 개인방 생성 peerUserId → roomId, 목록·상세 roomId/peerUserId/peerDisplayName. 로그인·로그아웃 뒤 CSRF 재조회. 비밀번호 10~64자·UTF-8 72바이트 이하, 표시명 1~30자.
- 로컬 기본: 세션 유휴 30분. 60초 창에 원격 주소 기준 가입 10·로그인 20, 인증 사용자별 방 개설 60회까지. 초과 429. 만료·한도는 검증 시만 단축한다. 장애 시 503. 원문·비밀 로그 및 외부 포트 공개 금지.

## 결정과 검증 계획

- A(7)와 B(12) → (7,12) 고유 키, 방·쌍·멤버 2행을 함께 확정한다. 사전 조회만으로 경쟁을 막을 수 없고 별도 분산 잠금은 운영 비용이 든다. 쌍 충돌만 전체 취소 후 새 트랜잭션에서 승자와 권한을 재확인한다. 병목 실측 시에만 재검토한다.
- 단일 앱의 로컬 요청 제한은 메모리 상한과 만료를 둔다. 여러 앱에서 한도를 공유해야 하면 Redis 기반으로 재검토한다. 사용자 목록·비밀번호·방 권한은 세션에 넣지 않는다.
- 전용 Compose 프로젝트와 독립 포트로 실제 MySQL·Redis를 JUnit과 브라우저 양쪽에서 확인한다. Testcontainers의 자동 정리는 편하지만 브라우저·재기동·중단 검사와 같은 격리 환경을 공유하기 위해 이번에는 Compose를 쓴다. 별도 테스트 인스턴스만 사용하고 타 데이터·볼륨 삭제 금지. 테스트용 playwright-core와 설치된 Chrome으로 수동 확인보다 반복 가능한 분리 프로필 경쟁을 검증한다. 추가 개발 의존성 비용만 있다.
- 단위·통합: 입력·정렬·동시 생성·재시도·중간 실패 롤백·목록 SQL 횟수, 쿠키 교체·CSRF·로그아웃·실습 경로 거절·산출물 격리. 로컬 재기동·만료·Redis 중단·세 프로필 시연. DB 최종 행 수와 HTTP 상태를 함께 본다. 시각·인스턴스·판정만 기록. S01 선행·필수 EXP와 다중 앱 검증은 없음.
- 보안: Gitleaks 8.30.1, 훅·Git 상태와 신규 경로 사전 검사. 20:41 KST 최종 대상 46경로(텍스트 45개 개별 검사, Wrapper JAR 공식 SHA-256 대조) 및 현행 문서 로컬 링크 확인. Git 인덱스 0건. TS-003 실습 오탐은 별도 보존하며 전체 저장소 검사 통과를 의미하지 않는다.

## 발견한 문제

- S01 구현 후 별도 승인: 로컬 첫 커밋만 진행. [TS-011](../troubleshooting.md#ts-011--s01-첫-커밋-전-경로-보호-점검)에서 제외 규칙과 훅의 경로 차단을 확인했다. 제품 코드 변경·푸시·AWS·배포 제외.

- [TS-004](../troubleshooting.md#정비-도구-점검) · Gradle 실행 스크립트 출처 대조

- [TS-005](../troubleshooting.md#정비-도구-점검) · Spring Boot 플러그인 조회

- [TS-006](../troubleshooting.md#정비-도구-점검) · 화면 빌드의 빈 응답 타입

- [TS-007](../troubleshooting.md#정비-도구-점검) · 로컬 실행 권한 검토 시간 초과

- [TS-008](../troubleshooting.md#정비-도구-점검) · 기본 API 포트 충돌

- [TS-009](../troubleshooting.md#정비-도구-점검) · Redis 장애 검증 도구의 작업 환경

- [TS-010](../troubleshooting.md#정비-도구-점검) · macOS DNS 대체 경고

## 재현과 인계

### 화면과 수동 확인표

[http://127.0.0.1:5173/](http://127.0.0.1:5173/) · Chrome 자동화로 화면·상태 코드를 확인했다. DevTools 직접 조작은 미실행이다. Network에서 아래 **상태만** 확인한다. 쿠키·토큰·입력값은 복사하거나 캡처하지 않는다.

| 동작 | HTTP | 화면에서 확인 |
|---|---|---|
| 첫 접속 | csrf 200, me 401 | 로그인. 새 세션에서 정상이다. |
| A·B·C 각각 가입 | signup 201 | 로그인으로 돌아가며 자동 로그인하지 않는다. |
| 각각 로그인 | login 204, csrf·me·rooms 200 | 내 공개 ID와 빈 목록. 가입·로그인은 다른 요청이다. |
| 도윤·서윤이 상대 ID 입력 → 대화 열기 | direct 201·200, 상세 200 | 같은 대화방 ID, 각자 상대 이름, ‘아직 메시지가 없어요.’ 전송 버튼 없음. |
| 새로고침 → 내 대화방 선택 | 목록 200, 상세 200 | 두 목록에 같은 방 1개, 재진입 ID 동일. |
| 하린이 같은 상세 요청 | 목록 200, 상세 404 | 목록 비어 있음. 비멤버는 존재하지 않는 방과 구별할 수 없다. |
| 도윤 로그아웃 | logout 204, csrf 200, me 401 | 내 정보·방이 사라진다. 서윤은 계속 상세 200이다. |

### 저장 관계와 코드 읽기

```mermaid
erDiagram
    ACCOUNT ||--|| PASSWORD_CREDENTIAL : login
    ACCOUNT ||--o{ DIRECT_PAIR : low
    ACCOUNT ||--o{ DIRECT_PAIR : high
    ROOM ||--|| DIRECT_PAIR : identifies
    ACCOUNT ||--o{ ROOM_MEMBER : joins
    ROOM ||--|{ ROOM_MEMBER : "two active members"
```

[화면](../../frontend/src/features/rooms/Rooms.tsx) → [HTTP 요청](../../frontend/src/api/index.ts) → [세션 보호](../../backend/src/main/java/com/channelflow/config/SecurityConfig.java) → [계정](../../backend/src/main/java/com/channelflow/account/AccountService.java) → [방 생성](../../backend/src/main/java/com/channelflow/room/RoomService.java) → [방 SQL](../../backend/src/main/resources/mapper/room/RoomMapper.xml) → [스키마](../../backend/src/main/resources/db/migration/V1__accounts_and_direct_rooms.sql). 세션의 사용자 이름은 서버가 만든 `user-<UUID>`, 공개 방 번호는 `dm-<UUID>`다. 내부 번호와 이메일은 방 응답에 없다. 방 목록·상세는 현재 두 계정과 두 멤버의 활성 상태를 묶어 조회한다.

### 인계 판단

- [완료 점검](../../templates/MILESTONE_COMPLETION_CHECKLIST.md): 화면·권한·롤백·마이그레이션·관측·재현·실습 격리 확인. 인증 값·본문 대신 인스턴스·응답 상태 및 테스트 SQL 계측으로 판정했다. 운영 모니터링과 외부 배포·Git 작업·AWS는 미실행. 단일 앱의 분 단위 한도는 재시작하면 초기화되며 프록시 뒤 주소를 공유할 수 있다. 공개 가입용 정책이 아니다.
- 제품 후보: **동시 요청에도 개인방 하나**. 단순 사전 조회의 한계를 DB 제약과 전체 롤백으로 보완했다. 재조회 비용이 있고, 고부하 처리량이나 이전 버전 대비 개선율은 측정하지 않았다. 개발자가 정한 계약을 바탕으로 AI가 구현·검증했다. 본인 재현·설명 검토 전 외부 성과 표기는 보류한다.
- 격리 실험 종료 후 이번에 만든 임시 컨테이너와 모의 데이터 볼륨만 회수했다. 검증 자료는 비식별 요약과 로컬 제외 경로의 가린 화면이다. 실제 공개·기존 자료 삭제·S02 착수는 별도 승인 대상이다.

### 실측 판정 · 2026-12-25 KST

| 실행 | 확인한 결과 |
|---|---|
| S01-DB1 · 20:29 | 빈 전용 MySQL·Redis의 상태와 루프백 포트 확인. Flyway V1 적용, 재기동 시 변경 없음. [단위](../../backend/src/test/java/com/channelflow/room/DirectPairTest.java) 2건·[통합](../../backend/src/test/java/com/channelflow/S01IntegrationTest.java) 6건 실패·건너뜀 0, bootJar 성공. |
| S01-DB1 · 경쟁 | [시험용 계측](../../backend/src/test/java/com/channelflow/SqlProbe.java)으로 독립 DB 연결 2개가 각각 방을 넣은 뒤 쌍 저장 직전에 만나도록 했다. 201·200 동일 ID, 양방향 재요청 200. 방 +1, 쌍 +1, 활성 멤버 2명, 고아 방 0. 멤버 INSERT 직후 예외 주입 시 행 수 변화 0, 재시도 201. |
| S01-DB1 · 권한·조회 | 방 1개와 3개에서 목록 SQL 준비 횟수 각각 1회. 비활성 멤버는 다시 열기·상세 404, 목록 제외. 가입 오류 400·중복 409, 로그인 오류 401, 세션 식별자 교체, CSRF 누락·오류·이전 값 403, 로그아웃 쿠키 재사용 401과 별도 로그인 유지. 응답·캡처 로그의 검사 대상 비밀번호·이메일 등 원문 미검출. |
| S01-UI1 · 20:30 | [브라우저 자동화](../../frontend/tests/direct-room.mjs)로 Chrome 독립 세션 3개, 1280×820·390×844에서 아래 흐름 통과. 가린 화면을 직접 확인했다. 실제 모바일 기기 검증은 아니다. |
| S01-ISO1 | JAR 제품 클래스·리소스 27개와 화면 빌드 3개에서 이전 실습 경로·패키지·실습 HTML 미검출. 백엔드 익명·로그인 모두 실습 HTTP 8경로 및 WebSocket 4경로 전환 거부. Vite 실습 8경로도 404. |
| S01-SESSION1 · 20:35 | 허용하지 않은 Origin 403. 별도 실행에서 가입·로그인·방 개설 한도 각 1로 낮추고 같은 분의 두 번째 요청 모두 429와 재시도 안내 확인. 기존 로그인으로 앱 재시작 후 내 정보 200. 새 세션 유휴 4초 설정, 5.5초 대기 후 401, 다시 로그인 204·내 정보 200. |
| S01-REDIS-A/B · 20:35 | A는 TS-009로 중단. B는 전용 Redis 정지 전 목록 200 → 정지 중 목록·개설 503 → 복구 후 이전 세션 401 → 재로그인 204·목록 200. 로컬 Redis는 디스크에 세션을 저장하지 않는다. |

추가 재현: 위 JAR 실행 시 `--cf.limits.signup=1 --cf.limits.login=1 --cf.limits.direct=1`을 지정해 각 요청을 같은 분 안에 두 번 수행한다. 만료는 별도 실행의 `--spring.session.timeout=4s --server.servlet.session.timeout=4s`로 새 로그인 후 기다린다. Redis 실험은 **테스트 전용** 셸에서 앱을 백그라운드로 실행하고 `cfcompose stop redis` → 목록 조회와 보호된 요청 확인 → `cfcompose start --wait redis` 순으로 진행한다. 기존 로그인 쿠키가 있을 때 검사한다. 이 세 검사는 이 작업에서 별도 실행했으며 기본 JUnit에 포함되지 않는다.

### 로컬 재현

[첫 실행](../../README.md#로컬-실행). 검증 환경은 macOS, Java 21.0.7, Gradle 9.5.1, Boot 4.1.4, Spring Session 4.1.2, MyBatis Starter 4.0.1, Flyway 12.4.0, Docker 29.2.0·Compose 5.0.2, MySQL 8.4.10·redis:7.4-alpine, React 19.3.1·TypeScript 5.9.3·Vite 8.4.6·playwright-core 1.66.1. 실행 위치는 제품 폴더다. `local`에서만 HTTP 쿠키의 Secure를 해제한다. HttpOnly·SameSite=Strict·Path=/는 유지한다. 테스트용 로그인이나 CSRF 예외는 없다.

**별도 터미널, 저장소 루트에서 테스트 전용 빈 환경으로만 실행한다.** [보안 점검](../automation/security.md)을 먼저 확인한다. 아래 이름과 포트가 미사용인지 확인하고, 사용 중이면 별도 이름·포트로 바꾼다. 기존 DB로 실행하지 않는다.

```sh
export CF_TEST_DB_PORT=23306 CF_TEST_REDIS_PORT=26379
export CF_TEST_DB_PASSWORD="$(openssl rand -hex 24)"
export CF_TEST_REDIS_PASSWORD="$(openssl rand -hex 24)"
export CF_ROOT_PASSWORD="$(openssl rand -hex 24)"
export COMPOSE_PROJECT_NAME=cf-s01-test
cfcompose() {
  CF_DB_PASSWORD="$CF_TEST_DB_PASSWORD" CF_REDIS_PASSWORD="$CF_TEST_REDIS_PASSWORD" \
  CF_DB_PORT="$CF_TEST_DB_PORT" CF_REDIS_PORT="$CF_TEST_REDIS_PORT" \
  docker compose -f infra/local/compose.yaml "$@"
}
cfcompose up -d --wait
env -u CF_ROOT_PASSWORD ./backend/gradlew -p backend test integrationTest bootJar
```

통합 테스트는 별도 태스크이며 `test`만으로 실행되지 않는다. 시연 서버를 끈 후 같은 테스트 터미널에서 아래 명령으로 제품 JAR을 실행한다. 화면은 별도 터미널로 README대로 실행한다. 새 터미널의 `frontend/`에서 `npm run build` 후 `npm run test:e2e -- --screenshot`(Chrome 필요). 3개 모의 계정을 만든다. 화면은 `frontend/build/s01-room.png`에 ID를 가려 저장하며 Git 제외다.

```sh
CF_DB_PASSWORD="$CF_TEST_DB_PASSWORD" CF_REDIS_PASSWORD="$CF_TEST_REDIS_PASSWORD" \
CF_DB_PORT="$CF_TEST_DB_PORT" CF_REDIS_PORT="$CF_TEST_REDIS_PORT" \
CF_INSTANCE_ID=s01-check SPRING_PROFILES_ACTIVE=local \
env -u CF_ROOT_PASSWORD java -jar backend/build/libs/channelflow-backend-0.1.0.jar
```

재시작 시 같은 환경·DB·Redis를 유지한다. 종료는 Ctrl+C 후 루트에서 `cfcompose stop`. 마이그레이션 실패 시 해당 전용 환경을 중단하고 원인을 확인한다. 기존 볼륨을 초기화하거나 Flyway 이력을 임의로 수정하지 않는다. S01은 신규 스키마로 이전 제품으로 되돌릴 데이터가 없으며 실습 DB에는 적용하지 않는다.
