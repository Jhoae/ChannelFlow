# 문제 기록부

[발견 시 기록하는 절차](automation/findings.md) · [보안 점검표](automation/security.md)

예상 밖 결과는 수정·재시도 전 기록한다. 실제 관찰한 사건만 아래 양식으로 추가하고, 기존 사건이면 내용을 이어 쓴다. 계획한 장애 주입은 [실험 양식](../templates/FAILURE_EXPERIMENT_TEMPLATE.md)을 사용한다.

## 새 사건 양식

### TS-번호 · YYYY-MM-DD - 문제 제목

#### Status

Investigating / Mitigated / Resolved / Unresolved

- 최초 관찰 시각(KST) · 작업 기록(Step) · 관련 EXP/runId(해당 시) · 버전:
- 수정·재시도 전 남긴 기대와 실제 차이 · 비식별 증거 · 다음 확인:

#### Symptom

관찰된 현상을 해석 없이 적는다.

#### Impact

사용자, 데이터, 운영, 일정 영향을 적는다.

#### Context / Reproduction

재현 조건, 입력, 환경, 빈도를 적고 비밀값과 개인정보는 제거한다.

#### Baseline and Evidence

- 변경 전 동작 또는 측정값
- 비식별 로그 요약, 오류, 테스트와 관측 결과 링크(원본은 Git 제외, 비밀·개인정보 금지)

#### Hypotheses

| Hypothesis | Supporting Evidence | Contradicting Evidence | Test | Result |
|---|---|---|---|---|
|  |  |  |  |  |

#### Cause

확인된 원인을 적고, 미확인 상태면 `Unknown`으로 둔다.

#### Considered Options

임시 우회와 근본 해결을 구분한다.

#### Decision / Resolution

선택한 조치, 범위, 이유를 적는다.

#### Safety / Rollback

위험, 중단 조건, 복구 절차를 적는다.

#### Verification

| Check | Before | After | Conditions | Result | Evidence |
|---|---|---|---|---|---|
|  |  |  |  | Pass / Fail / Blocked / Not Run |  |

#### Result and Limits / Follow-up

해결된 범위, 재검증 실행 번호, 남은 한계, 재발 조건, 다음 확인을 적는다. [포트폴리오 후보](automation/findings.md#포트폴리오-작성-기준)로 올릴 때 개발자·에이전트 역할과 근거를 구분한다.

## 정비 도구 점검

### TS-001 · 6차 기획 — 도구 탐색 명령 (제품 장애 아님)

- 2026-12-25 19:37 KST · 로컬 zsh · Resolved(탐색 방법만). 실행 파일 위치를 확인하려던 `command -v -a` 조합이 종료 코드 127로 끝났다. 이 결과로 개별 도구의 설치 여부를 판단할 수 없다.
- 재확인: 지원되지 않는 옵션 조합 대신 `command -v <도구>`로 개별 조회해 Git은 찾았고 Gitleaks는 찾지 못했다. 실제 훅·기본 제외 규칙 확인 결과는 [정비 점검](automation/security.md#최초-준비)에 분리한다. 설치·차단 검증 완료나 제품 성과가 아니다.

### TS-002 · 6차 기획 — 실습 소스 수량 대조 (제품 장애 아님)

- 2026-12-25 19:43 KST · 로컬 · Resolved. 정비 문서의 `src/main/java` Java 소스 예상 66개, 최초 정적 검사에서 디렉터리 내 전체 일반 파일 68개로 경로 비교 실패. 제품 실행·실험은 하지 않았다.
- 확인: 숨김 파일 포함 목록에서 `.DS_Store` 2개를 확인했다. 소스와 리소스를 확장자별로 재집계해 본체 Java 66개·리소스 10개·테스트 Java 23개·리소스 1개를 확인했다. 새 제품 경로는 없었다. 파일 정리나 제품 개선 성과가 아니다.

### TS-003 · 로컬 보안 준비 — 기존 실습 테스트 경로 탐지

- 2026-12-25 19:52 KST · macOS, Git 2.47.0, Gitleaks 8.30.1 · 최초 검사. 로컬 훅 격리 검증 후 작업 디렉터리 전체를 `gitleaks dir`로 추가 검사했다. 예상은 탐지 없음이었으나 로컬 기존 실습 테스트(`src/test/java/com/crowdtrip/identity/lab/M3AuthLabMessageAuthorizationIntegrationTest.java`)에서 탐지 판정으로 중단했다. 의도한 모의 차단과 다른 결과다. 추적 파일·커밋·등록 원격 없음. [보안 점검표](automation/security.md) 6절에 따라 추가·커밋·전송·배포 중단.
- 19:53 KST · 원인 확인, 전체 검사 **Blocked**. `generic-api-key` 2건(148·174행)은 로그에 특정 권한 규칙과 허용·거부 판정이 포함됐는지 검사하는 고정 문구다. 로컬 로그 생성 코드(`src/main/java/com/crowdtrip/identity/lab/M3AuthLabMessageAuthorizationEventPublisher.java`) 57·64·79행의 형식·판정·규칙명과 두 문구를 값 출력 없이 대조했다. 이 두 건은 실제 자격증명이 아닌 오탐이다. 동일 조건 재검사에서도 같은 경로 2건만 탐지했다.
- 실습 원본·기본 탐지 규칙 유지, 예외 등록 없음. 첫 커밋 후보에 실습 전체를 넣지 않는다. 이 테스트가 필요하면 별도 승인 후 검증 의미를 유지하면서 고정 문구를 구조화하는 방안을 우선 검토하고 다시 검사한다. 전체 검사 통과나 제품 장애 개선으로 기록하지 않는다.

### TS-004 · S01 · Gradle 실행 스크립트 출처 대조

- 2026-12-25 20:00:56 KST · 로컬 사전 검사. Gradle 9.5.1의 공식 Wrapper JAR·ZIP 체크섬은 일치했으나 실습의 두 실행 스크립트는 Gradle 소스 저장소 태그의 스크립트와 달랐다. 변조로 단정하지 않는다. 기존 스크립트를 실행하지 않고 제품용 원본을 별도 확인한다.
- Resolved · 차이는 기본 JVM 문자 인코딩 옵션이었다. 공식 v9.5.1 실행 스크립트 사용(Windows 줄바꿈 정규화), Wrapper JAR과 ZIP을 [공식 체크섬](https://gradle.org/release-checksums/)으로 대조했다. 별도 다운로드 경로와 SHA-256 검증으로 빌드 통과. 기존 루트 파일은 변경하지 않았다.

### TS-005 · S01 · Spring Boot 플러그인 조회

- 2026-12-25 20:07:52 KST · Gradle 9.5.1 배포판 확인 후 dependencies가 기본 플러그인 저장소에서 Boot 4.1.4 마커를 찾지 못해 종료했다. Maven Central의 마커·본체·의존성을 확인하고 지원되는 동일 계열을 사용한다.
- Resolved · Maven Central에서 마커·플러그인·스타터 제공을 대조한 뒤 backend/settings.gradle의 pluginManagement를 Maven Central로 지정했다. 같은 4.1.4로 runtimeClasspath와 빌드 통과. 기본 저장소에서 찾지 못한 내부 원인은 미확정이다.

### TS-006 · S01 · 화면 빌드의 빈 응답 타입

- 2026-12-25 20:24:12 KST · 프론트 빌드 A: TS 5.9.3이 frontend/src/api/index.ts에서 본문 없는 가입·로그인·로그아웃 응답을 항상 데이터가 있는 반환형으로 취급한 코드를 거절했다(TS2322). JSON과 빈 응답 처리를 구분한 뒤 재검증한다.
- Resolved · 성공 상태와 JSON 본문 처리를 분리했다. 빌드 B·C와 실제 브라우저의 201·204 후 화면 전환 통과.

### TS-007 · S01 · 로컬 실행 권한 검토 시간 초과

- 2026-12-25 20:26:39 KST · backend의 Gradle test bootJar 실행 요청 A가 프로세스 생성 전 승인 검토 제한 시간으로 거절됐다. 빌드 실패가 아니라 실행 전 환경 문제다. 같은 로컬 대상만 재요청한다.
- Resolved · 해당 프로세스만 재요청 후 정상 종료 확인. 다른 앱은 변경하지 않았다.
- Gradle B는 재요청 후 통과. 20:33 KST 테스트 앱 종료도 최초 요청이 같은 권한 검토 제한 시간으로 중단됐다. 해당 로컬 세션에만 다시 종료를 요청한다.

### TS-008 · S01 · 기본 API 포트 충돌

- 2026-12-25 20:27:53 KST · 로컬 사전 검사에서 Docker가 8080을 사용하고 있었다. 다른 프로세스를 중단하지 않고 독립 API·Vite 프록시 대상 포트를 18080으로 맞춰 재확인한다.
- Resolved · 18080 루프백과 5173 프록시를 통해 Chrome 검증이 통과했다. 8080을 사용하던 프로세스는 중단하지 않았다.

### TS-009 · S01 · Redis 장애 검증 도구의 작업 환경

- 2026-12-25 20:35:19 KST · 전용 Redis 중단 실험 A에서 정상 로그인과 목록 200 뒤 Compose stop과 복구 명령이 모두 1로 종료됐다. 앱의 503 여부는 미검증. 대상 컨테이너 상태와 Compose 필수 변수 전달을 값 없이 점검한다.
- Resolved · 앱 실행에서 제외한 필수 Compose 환경 변수가 제어 명령에도 빠졌다. B에서는 Compose 설정 검증과 두 컨테이너의 건강 상태 확인 후 중단·복구했다. 목록·개설 503, 복구 후 재로그인 204·목록 200을 확인했다.

### TS-010 · S01 · macOS DNS 대체 경고

- 2026-12-25 20:36:49 KST · JUnit 통합 결과를 검토할 때 Netty가 macOS 전용 DNS 모듈 대신 시스템 기본 해석기를 사용한 경고 1건을 확인했다. 이번 MySQL·Redis 연결은 127.0.0.1을 직접 사용했고 통합 6건이 통과했다. 외부 이름 해석 동작은 미검증. 이 경고만으로 네이티브 의존성을 늘리지 않고 호스트명 전환 시 재확인한다.

### TS-011 · S01 첫 커밋 전 경로 보호 점검

- 2026-12-25 23:03 KST · Git 2.47.0, Gitleaks 8.30.1. 실제 비밀이 아닌 가상 경로로 검사했다. `.env`는 제외됐지만 브라우저 로그인 상태·시험 녹화, DB 백업·메모리 덤프, 일부 인증 파일 경로는 제외되지 않았다. 추적 중인 제외 파일은 없었다.
- 기존 훅은 텍스트 탐지와 실행 실패를 막지만 인덱스의 제외 경로를 따로 확인하지 않았다. 민감 자료를 생성하지 않고 제외·유지 양방향과 격리된 인덱스에서의 동작을 검증한다. 첫 커밋 후보 바깥의 실습 파일로 연결되는 문서 링크도 로컬 전용 경로로 구분한다.
- 23:06 KST · Resolved. `.gitignore`의 브라우저 상태·백업·프로파일·인증 경로 보강 후 제외 48개·유지 15개 예상 일치. 마이그레이션 SQL과 의존성 잠금 파일은 유지한다. [훅](../.githooks/pre-commit)은 이미 인덱스에 든 제외 대상도 차단한다. 전역·로컬 제외 규칙과 충돌해도 우회하지 말고 해당 경로를 점검한다.
- 격리 임시 저장소의 실제 훅 11/11 예상 일치: [기존 10건](automation/security.md#로컬-훅-검증)과 제외 경로에 정상 내용이 든 경우(차단). 원문 출력 없음, 임시 저장소 정리. 첫 커밋 후보는 제품·문서·도구만 선별한다. TS-003 전체 검사 차단과 구분하며 실습 원본·스크린샷·검사 예외는 포함하지 않는다. 푸시·Docker·AWS·배포는 대상 아님.

### TS-012 · 공개 전 커밋 메타데이터 검사

- 2026-12-25 23:43 KST · SEC-01, macOS zsh / Git 2.47.0. 서명 상태 조회에서 따옴표 없는 형식 문자열 끝의 물음표를 셸이 파일 패턴으로 해석해 Git 실행 전 중단했다. 서명 유무를 판정하지 않고 커밋 객체 헤더와 인용된 형식의 종료 상태를 대조한다. 제품 장애 아님.
- 23:44 KST · Resolved. 형식 인용 후 정상 종료, 미서명 판정과 객체 헤더 일치. 이후 인자 인용 및 종료 코드부터 확인한다.

### TS-013 · 공개 전 규칙 조회

- 2026-12-25 23:47 KST · SEC-01, gh 2.88.1. 빈 비공개 개인 저장소에서 공개 전 영향 확인을 위한 규칙 목록 조회가 403. 관리자 권한은 별도 확인했다. 브랜치 규칙과 비밀 차단은 별개다. 공개 변경 전에 요금제 제한과 권한 부족을 구분한다.
- 23:48 KST · 비공개 개인 저장소에 적용되는 요금제 제한 응답 확인. [GitHub 규칙 지원 범위](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/about-rulesets)에 따르면 개인 무료 비공개에는 적용되지 않는다. 공개 후 재확인한다. 추가 결제·권한 변경 없음.
- 23:50 KST · Resolved. 승인된 빈 저장소 공개 전환 후 규칙 목록 정상 응답(0개). 저장소용 비밀 스캔과 푸시 차단은 별도 활성화·재조회했다.

## 이전 프로젝트 공통 빌드 참고

아래 내용은 과거 환경에서 관찰한 기록이다. 현재 제품의 해결 성과가 아니다.

## 2026-08-10 - System Gradle native library로 실행 실패

### Status

Mitigated

### Symptom

프로젝트에 Wrapper가 없던 상태에서 `gradle --version`을 실행하면 `Failed to load native library 'libnative-platform.dylib' for Mac OS X aarch64`로 종료됐다.

### Impact

시스템 Gradle에 의존하면 첫 build를 시작할 수 없었다. 애플리케이션 코드나 dependency 자체의 오류는 아니었다.

### Cause

시스템 Gradle 설치 또는 사용자 cache의 native-platform 호환 문제로 추정하지만, 시스템 Gradle을 프로젝트 요구사항으로 삼지 않으므로 세부 원인은 확정하지 않았다.

### Decision / Resolution

공식 Spring Initializr가 생성한 Gradle Wrapper 9.5.1을 저장소에 포함했다. 이후 명령은 시스템 `gradle` 대신 `./gradlew`를 사용한다.

### Verification

| Check | Before | After | Conditions | Result | Evidence |
|---|---|---|---|---|---|
| build tool 실행 | system `gradle --version` native library 실패 | `./gradlew build` 성공 | Java 21.0.7, macOS arm64 | Pass | `BUILD SUCCESSFUL`, Gradle 9.5.1 |

### Result and Limits / Follow-up

프로젝트 build 차단은 해소됐다. 시스템 Gradle 자체는 복구하지 않았으며 CrowdTrip build는 Wrapper를 기준으로 한다.

## 2026-08-10 - Initializr의 RELEASE suffix로 BOM 해석 실패

### Status

Resolved

### Symptom

공식 Initializr metadata의 기본 ID인 `4.1.0.RELEASE`로 starter를 요청하면 server가 `Bom 'org.springframework.boot:spring-boot-dependencies:4.1.0.RELEASE' could not be resolved`라는 HTTP 500 JSON을 반환했다.

### Cause

공식 metadata가 노출한 ID와 실제 BOM version 문자열 사이의 불일치를 관찰했다. Initializr server 내부 원인은 확인하지 않았다.

### Decision / Resolution

Spring Boot 공식 Gradle plugin 문서에 게시된 정규 version `4.1.0`으로 같은 Initializr 요청을 다시 수행했다. snapshot이나 임의 하위 version으로 바꾸지 않았다.

### Verification

| Check | Before | After | Conditions | Result | Evidence |
|---|---|---|---|---|---|
| starter archive | `4.1.0.RELEASE` 요청이 JSON 500 | `4.1.0` 요청이 ZIP 생성 | 공식 `start.spring.io` | Pass | generated build가 `org.springframework.boot` 4.1.0 사용 |

### Result and Limits / Follow-up

현재 scaffold 생성은 완료됐다. 향후 version 변경 때 metadata ID를 그대로 신뢰하지 않고 공식 plugin·system requirement 문서와 실제 build를 함께 확인한다.

## 2026-08-12 - 실행 중인 boot JAR 교체로 shutdown class loading 실패

### Status

Resolved

### Symptom

기존 빌드 검증 중 `java -jar build/libs/crowdtrip-0.0.1-SNAPSHOT.jar`가 실행 중인 상태에서 `./gradlew build`로 같은 JAR을 교체한 뒤 `Ctrl+C`로 종료하자 shutdown hook에서 `NoClassDefFoundError`가 발생했다.

### Cause

실행 중인 JVM이 필요할 때 읽는 nested dependency와 디스크의 boot JAR이 build로 교체되어, 시작 시점과 종료 시점의 archive 내용이 일치하지 않았다. 애플리케이션 Ping/Pong 코드의 오류가 아니었다.

### Decision / Resolution

실행 중인 boot JAR을 먼저 종료하고 build한 뒤 새 process로 검증했다. 이후에는 실행 중인 JAR 경로를 build로 덮어쓰지 않는다.

### Verification

새 최종 JAR을 18081에서 실행해 one-shot Ping/Pong과 text broadcast를 확인한 뒤 `Ctrl+C`로 종료했다. graceful shutdown과 `@PreDestroy` 로그가 정상 출력됐다.
