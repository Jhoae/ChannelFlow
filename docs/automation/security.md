# Git·Docker·배포 전 필수 보안 점검

적용 대상: 사람과 AI 에이전트 모두. 문서만 변경한 경우, 첫 커밋, amend, CI 재실행과 롤백도 포함한다. **매 작업 직전에 이 원문을 다시 읽는다.** 이 문서는 실행 권한을 주지 않으며, 정책을 작성한 것과 도구가 작동하는 것은 다르다.

Git 푸시(3절)와 Docker 이미지 푸시(4.1절)는 별도 검사다. 로컬·Jenkins 모두 **빌드 전 → 이미지 전송 전 → 실행·배포 전**에 해당 단계를 확인한다. 빌드와 동시에 이미지를 올리는 작업도 전송 전 검사를 생략할 수 없다. AWS 사용 전에는 5절까지 확인한다.

## 판정

- 실제 검사한 **동일한 대상**만 허용한다. 파일, 스테이징 내용, 커밋, 대상 환경, 이미지 또는 권한이 바뀌면 관련 항목을 다시 검사한다.
- 검사가 없거나 실패·오류·누락·판단 불가면 **중단**한다. 해당 시스템을 사용하지 않아 적용 대상이 아니면 이유를 남긴다. 미설치·미설정을 통과나 대상 아님으로 기록하지 않는다.
- 기록: 시각(KST), 작업 종류, 대상(상대 경로·커밋·이미지 식별자), 도구 버전, 각 단계의 통과/중단/미실행/해당 없음과 이유, 다음 조치. **토큰·실제 키·헤더·인증 URL·원본 출력 금지**. 보안 사고도 예외가 아니다.
- 저장소에는 예제 자리표시자만 둔다. AWS 액세스 키·시크릿·임시 토큰·SSH 개인키, API 키, DB 비밀번호, OAuth/JWT 서명키, 세션 쿠키, LiveKit/TURN 자격증명, S3 서명 URL, 실제 채팅·미디어·네트워크 원본은 비공개 브랜치에도 올리지 않는다.

## 최초 준비

**2026-12-25 19:50~19:55 KST · 로컬 보안 준비** — 6차 기획에서 경로를 찾지 못한 도구와 미설정 훅을 재확인했다. **훅 동작 검증은 통과했지만 작업 디렉터리 전체 검사는 차단 상태다.** 이 기록은 다음 작업의 승인이나 검사 증거를 대신하지 않는다.

| 대상 | 확인 결과와 한계 |
|---|---|
| 저장소 | Git 2.47.0 · 로컬 `main`. 첫 커밋 전, 추적·스테이징·등록 원격 없음. 기존 파일은 Git 복구 불가. 기존 실습 전체를 일괄 추가하지 않는다. |
| 검사기 | [Homebrew 공식 패키지](https://formulae.brew.sh/formula/gitleaks) `homebrew/core`의 `/opt/homebrew/bin/gitleaks` 8.30.1이 이미 설치돼 있었다. 실행 경로·설치 기록·버전 확인, 재설치·업그레이드 없음. |
| 제외 규칙 | [루트 .gitignore](../../.gitignore)에 중첩 `.npmrc`·`.docker/config.json`, Compose 로컬 덮어쓰기 파일, `node_modules/`·`/frontend/dist/` 보강. 가상 경로 20개 제외, 10개 유지 확인(예시 환경 파일·잠금 파일·Compose 원본·일반 설정·훅 등). 추적 중인 제외 파일 0건. |
| 로컬 훅 | [Git 기본 pre-commit 훅](../../.githooks/pre-commit) 실행 권한 755, `sh -n` 통과. 기존 활성 훅·경로 설정 없음 확인 후 이 저장소의 `.git/config`에만 `core.hooksPath=.githooks` 설정. 실제 적용 경로와 빈 인덱스 실행 확인. 전역 설정·샘플 훅 변경 없음. |
| 변경 대상 | `.gitignore`, `.githooks/pre-commit`, `docs/README.md`, `docs/automation/security.md`, `docs/troubleshooting.md` 개별 Gitleaks 검사 통과. Git 설정은 훅 경로만 대조했다. |
| 전체 원본 | `gitleaks dir --redact --ignore-gitleaks-allow --exit-code 10 .` → 탐지 2건, 재검사 동일. [TS-003](../troubleshooting.md#정비-도구-점검)에서 실습 테스트 고정 문구 오탐으로 확인. 예외 없이 유지한다. 전체 검사 통과가 아니며, 바이너리·이미지·이력 전수 검토도 하지 않았다. |
| 커밋·전송·배포 | 실제 커밋·푸시·원격 생성, GitHub Secret Scanning·[Push Protection](https://docs.github.com/en/code-security/concepts/secret-security/push-protection) 확인, Docker·Jenkins·AWS·배포는 `Not Run`(미승인). 1~5절을 해당 작업 직전에 확인한다. |

### 로컬 훅 검증

작업 폴더의 파일이 아니라 **다음 커밋에 담길 변경분(인덱스)** 을 검사한다. [Git 훅](https://git-scm.com/docs/githooks#_pre_commit)은 종료 코드가 0이 아니면 커밋을 중단한다. 훅은 `gitleaks git --pre-commit --staged --redact --ignore-gitleaks-allow --exit-code 10`을 사용하며 검사기 원문·오류 출력을 전달하지 않는다. 차단 시 우회하지 말고 해당 단계의 경로·판정만 확인한다.

**격리 검증 10/10 예상 일치.** 별도 로컬 임시 저장소에서 같은 훅 파일을 지정하고 [git hook run pre-commit](https://git-scm.com/docs/git-hook)으로 실행했다. 무해한 모의 문자열만 메모리에서 만들고 `git hash-object`와 `git update-index`로 그곳의 인덱스에만 입력했다. 작업 트리에 시험 파일이 없는 상태에서도 탐지했고, 원본 저장소 인덱스와 Git 이력을 변경하지 않았다.

| 격리 입력 | 횟수 | 실제 판정(종료 코드) |
|---|---:|---|
| 빈 인덱스, 정상 텍스트, 정상으로 교체, 검사 환경 복원 후 정상 | 4 | 허용(0) |
| 모의 비밀 패턴, 같은 패턴에 인라인 허용 주석 추가 | 2 | 차단(10) |
| 실행 경로에서 Gitleaks 누락 | 1 | 차단(127) |
| 격리 환경에서 검사 실행 파일의 오류 종료 모사 | 1 | 차단(1) |
| 별도 규칙 지정, 읽을 수 없는 인덱스 형식 | 2 | 차단(2) |

실제 `git commit` 및 기존 커밋 대비 수정분 검증은 **Not Run**이다. 첫 커밋 전이고 시험 커밋도 허가되지 않았다. 기존 이력이 있는 승인된 격리 사본이 준비되면 일반 수정분의 정상·차단 검증을 보완한다. 빈 인덱스 통과는 미추적 파일의 안전을 증명하지 않는다.

### 새 환경 준비 및 재확인

1. 설치·설정 권한을 먼저 확인한다. Mac에 검사기가 없을 때만 [공식 안내](https://github.com/gitleaks/gitleaks#installing)에 따라 `brew install gitleaks`. `command -v gitleaks`, `brew list --versions gitleaks`, `gitleaks version`을 대조한다. IDE의 Git 실행 환경도 검사기를 찾을 수 있어야 한다. 버전 변경 시 격리 검증을 반복하고 향후 Jenkins도 검토한 버전과 규칙을 사용한다.
2. Git 로컬 설정은 복제되지 않는다. `git config --show-scope --get-all core.hooksPath`와 기존 훅 경로를 확인한다. 기존 설정·훅이 있으면 덮어쓰지 않는다. 파일 내용과 실행 권한을 확인한 뒤 미설정인 경우에만 승인 후 `git config --local --add core.hooksPath .githooks`로 연결한다. 검사 하나에 별도 [pre-commit 관리 프로그램](https://pre-commit.com/)은 쓰지 않는다.
3. `git rev-parse --git-path hooks/pre-commit`이 `.githooks/pre-commit`인지, `test -x .githooks/pre-commit`과 `sh -n .githooks/pre-commit`이 성공하는지 확인한다. `git hook run pre-commit`으로 현재 인덱스를 검사하고 위 격리 검증과 구분한다. 별도 규칙 환경 변수나 루트 `.gitleaks.toml`·`.gitleaksignore`가 있으면 현재 훅은 차단한다.
4. 첫 커밋 전에는 이력 검사가 비어 있을 수 있다. 1절에 따라 미추적 원본과 승인된 후보를 별도 검사하고 2절에서 실제 스테이징을 다시 검사한다. **훅과 .gitignore는 수동 검토, 푸시 보호, Docker 빌드 입력 검사 또는 이력 검사를 대신하지 않는다.**

## 공개와 전송

[SEC-01 실행 기록](../work/SEC-01-publication.md)은 한 번의 결과다. 아래는 매번 반복할 순서이며 1~6절을 대체하지 않는다.

1. **권한:** 개발·테스트·로컬 CI에 장기 AWS 키를 부여하지 않는다. 향후 승인 환경만 서비스별 임시 역할을 쓴다.
2. **보관:** 실제 설정은 저장소 밖에 둔다. 공개 전 전체 이력의 메시지·파일명·내용·이미지·실행 기록·작성자와 커미터를 점검한다. 개인 이메일 대신 [계정에 맞는 noreply](https://docs.github.com/en/account-and-profile/reference/email-addresses-reference)를 저장소에만 설정한다. 이력 변경은 별도 승인 후 수행한다.
3. **경로:** 1절의 제외·추적 검사를 양방향으로 한다. 환경 예시, 마이그레이션, 잠금 파일, 바이너리는 자동 검출에만 의존하지 않는다.
4. **커밋:** 2절의 [pre-commit](../../.githooks/pre-commit) 검증. 저장소 복제 시 검토한 두 훅이 모두 실행 가능하고 실제 hooksPath와 일치해야 한다.
5. **전송:** 3절과 [pre-push](../../.githooks/pre-push) 검증. 브랜치의 실제 전송 객체와 모든 로컬 참조의 전체 변경 이력, 커밋 설명·작성자·커미터를 Gitleaks로 검사한다. 얕은 복제·도구 누락·예외 설정·검사 오류도 중단한다. 태그 등 브랜치 외 객체 추가는 자동 허용하지 않는다. 바이너리, 개인정보, 목적지와 브랜치 등 승인 범위는 별도로 검토한다.
6. **공개와 차단:** 소유자·정확한 저장소·권한·요금·내용과 [공개 영향](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/managing-repository-settings/setting-repository-visibility)을 확인한다. 공개로 전환하면 누구나 내려받을 수 있고 다시 비공개로 바꿔도 복제본을 회수할 수 없다. 첫 공개는 빈 원격만 먼저 전환하고, 본문을 보내기 전 7번 스캔과 [저장소 Push Protection](https://docs.github.com/en/code-security/concepts/secret-security/push-protection)을 순서대로 활성화·재조회한다.
7. **탐지:** [Secret Scanning](https://docs.github.com/en/code-security/how-tos/secure-your-secrets/detect-secret-leaks/enable-secret-scanning)은 알려진 형식으로 탐지한다. 실제 키나 변수 목록을 등록하지 않는다. [대용량·형식 제한](https://docs.github.com/en/code-security/reference/secret-security/secret-scanning-scope)이 있다. [공개 저장소 무료 범위](https://github.com/security/plans)에서만 사용한다. Dependabot 경고·보안 업데이트는 의존성용이며 자동 병합하지 않는다. 전송 후 원격 해시·기본 브랜치·보호 설정과 경고를 확인한다. 경고 0건은 스캔 완료 증명이 아니다.
8. **향후 Jenkins:** 4.2절의 격리된 실행 환경에서 전체 이력을 다시 검사한다. 푸시 전 차단을 대체하지 않는다.
9. **향후 AWS:** 4~5절 승인과 최소 권한·비용 알림·회수 확인이 모두 필요하다. 공개 저장소 운영 자체에 AWS가 필요하지 않다.

**차단 검증 방법:** 파일 프로토콜만 허용한 임시 Git 작업본과 빈 로컬 수신 저장소를 사용한다. 외부 원격과 실제 자격증명 없이 실행 경로가 같은 훅으로 정상 푸시, 모의 패턴(직접 전송하는 커밋·중간에 추가 후 삭제·커밋 메시지), 스캐너 누락·실패·대체 설정을 시험한다. 실패 시 출력에 원문이 없고 수신 참조·객체가 변경되지 않았는지 확인한다. 시험 자료를 정리한다. GitHub는 설정·경고와 정상 전송을 확인하며 모의 패턴을 공개하지 않는다. 드라이런만으로 원격 거부를 검증했다고 기록하지 않는다.

## 1. 파일 추가 전 — .gitignore와 원본

- [ ] 요청과 Git 권한, 저장소·브랜치·기존 변경을 확인한다. `git status --short --branch --untracked-files=all`로 신규 경로를 살핀다. Git에 추가하기 전부터 실제 비밀은 저장소 밖에 둔다.
- [ ] 새 자격증명·설정·배포 도구·실험 산출물이 생길 때마다 [루트 .gitignore](../../.gitignore)를 먼저 보강한다. `git check-ignore -v --no-index -- <경로>`로 실제 제외 규칙, `git ls-files -ci --exclude-standard`로 이미 추적되는 제외 대상을 확인한다. 기존 추적 파일은 자동 해제되지 않는다. `.env.example`과 일반 설정도 내용을 확인한다.
- [ ] 검토할 파일만 담은 범위를 로컬에서 확인하고 Gitleaks로 검사한다(예: `gitleaks dir --redact <검토할-디렉터리>`). 도구가 건너뛴 대용량·압축·바이너리·스크린샷·메타데이터, 링크와 생성 문서도 직접 검토한다. 검증할 수 없으면 포함하지 않는다. 실제 키로 탐지 테스트를 하지 않는다.
- [ ] 승인된 경로만 `git add -- <경로>`로 선택한다. 일괄 추가, 강제 추가, 민감 파일의 임시 커밋 금지.

## 2. 커밋 직전 — Gitleaks + pre-commit

- [ ] `git diff --cached --name-status`와 스테이징된 실제 변경을 로컬에서 검토한다. 다른 사람의 변경·의도하지 않은 파일·비밀값·원본 증거가 섞이면 중단한다. 원문을 채팅·이슈·CI 로그에 복사하지 않는다.
- [ ] 검토한 버전의 Gitleaks로 루트에서 `gitleaks git --pre-commit --staged --redact` 실행. 첫 커밋도 포함한다. 변경분 검사이므로 amend 등 기존 커밋까지 포함하면 대상 트리와 기존 이력도 별도 검사한다. 탐지 규칙·예외 목록 변경도 리뷰한다.
- [ ] 실제 사용 중인 Git hooks 경로와 실행 권한을 확인한다. **pre-commit 훅**이 위 검사를 실행해 탐지·도구 부재·비정상 종료 시 커밋을 막는지 별도 격리 사본의 무해한 검사용 패턴과 정상 파일로 확인한다. 샘플 훅·문서만으로 통과하지 않는다. 도구와 훅 도입 전에는 커밋하지 않는다.
- [ ] `--no-verify`, 훅 비활성화, 무단 예외·무시 목록 추가 금지. 도구 출력 가림은 전체 파일이나 로그를 공개해도 된다는 뜻이 아니다.

## 3. Git 푸시 직전 — 전송 이력 + GitHub Push Protection

- [ ] 1~2절 증거, 원격 저장소·대상 브랜치·태그·실제 전송 범위를 재확인한다. 첫 푸시는 전체 이력, 이후에도 중간 커밋에서 추가 후 삭제한 비밀을 포함한다. 완전한 로컬 이력에서 보수적 검사 예: `gitleaks git --redact --log-opts="--all --full-history --root -m" .`. 얕은 복제, 누락된 참조, 검사되지 않은 병합·바이너리·커밋 설명·태그 등은 보완 검토 전 중단한다.
- [ ] GitHub 사용 시 저장소 가시성·요금제·관리자 설정에서 Secret Scanning과 Push Protection의 실제 활성 여부를 확인한다. 사용자 개인 보호와 저장소 보호는 별개다. 지원되는 보호를 켜고 차단 시 우회하지 않는다. 사용 불가·미확인은 임의로 유료 전환하거나 공개로 바꾸지 말고, 로컬 pre-push 차단과 필수 CI 등 대체책에 별도 승인을 받기 전 푸시를 보류한다.
- [ ] 최초 전송 전 로컬 검사를 생략하지 않는다. GitHub는 지원 패턴에 한계가 있고, 푸시 후 CI는 이미 일어난 유출을 막지 못한다. CI에서도 전체 이력 검사와 필수 검증을 반복하고 실패 시 병합·배포를 차단한다.

## 4. Docker·Jenkins 작업과 배포

### 4.1 Docker 빌드와 이미지 푸시

Git에서 제외한 `.env`도 Docker가 빌드에 사용하는 파일 묶음(빌드 컨텍스트)에 남을 수 있다. **비공개 이미지도 비밀 저장소가 아니다.**

- [ ] **빌드 전:** 실제 빌드 경로마다 [적용되는 제외 파일](https://docs.docker.com/build/concepts/context/)을 확인한다. `.gitignore`와 별개로 컨텍스트 루트의 `.dockerignore`를 점검한다. Dockerfile 전용 제외 파일이 있으면 그것이 우선한다. `.env`·`.env.*`, 키·인증 설정, `.git`, 로그·원시 실험 결과를 제외하고 `COPY`·`ADD`는 필요한 파일만 지정한다. 빌드 입력을 확인할 수 없으면 빌드하지 않는다.
- [ ] **비밀 전달:** Dockerfile의 `ARG`·`ENV`, 빌드 인자, 복사한 파일에 키를 넣지 않는다. 빌드에 꼭 필요한 인증은 [BuildKit 임시 시크릿 마운트](https://docs.docker.com/build/building/secrets/)로 해당 단계에만 제공한다. 실행용 비밀은 저장소 밖에서 [필요한 서비스에만 주입](https://docs.docker.com/compose/how-tos/use-secrets/)한다. 환경변수 전체나 값이 치환된 설정을 콘솔·CI 로그에 출력하지 않는다.
- [ ] **전송 전:** 최종 파일 목록만 보지 말고 이미지 설정·빌드 이력·모든 레이어·중간 산출물·공유 캐시와 로그를 비밀값을 가린 상태로 검사한다. 앞 단계에서 복사한 파일을 뒤에서 삭제해도 통과가 아니다. 검사한 이미지의 식별자와 전송 대상을 대조한다. 사전 검사가 불가능한 자동 푸시는 중단한다.
- [ ] **매 푸시 직전:** [Docker Hub](https://docs.docker.com/docker-hub/repos/manage/access/)·[ECR](https://docs.aws.amazon.com/AmazonECR/latest/userguide/Repositories.html) 등에서 대상 계정·저장소가 실제로 **Private**이고 읽기·쓰기 권한이 필요한 주체로 제한됐는지 확인한다. 최초 푸시로 저장소를 자동 생성하지 않는다. 공개·미확인·미승인 대상에는 전송하지 않는다. 푸시 후에는 레지스트리의 이미지 내용 식별자(digest)를 기록하고 배포 시 대조한다. 태그만으로 동일성을 판단하지 않는다.

### 4.2 Jenkins 작업과 배포 직전 — 실행 격리 + 임시 IAM Role

- [ ] 배포·롤백 승인, 환경, 계정, 리전, 대상 커밋과 변경 불가능한 이미지 식별자, 해당 버전의 보안 검사·테스트·복구 절차를 확인한다. Git을 거치지 않은 배포도 소스와 산출물을 직접 검사한다. 이전 실습용 익명 경로와 테스트용 인증·미디어 키가 외부에 노출되면 중단한다.
- [ ] Docker 사용 시 4.1절의 검사 증거가 배포 대상과 일치하는지 확인한다. 배포 파일, 정적 프론트엔드, 테스트 결과·CI 아티팩트에도 비밀이 없어야 한다.
- [ ] 로컬 Jenkins 관리 화면을 인터넷에 공개하지 않는다. 관리 노드의 빌드 실행 슬롯은 0으로 하고, 격리된 실행 노드에서 테스트한다. Jenkins 홈·백업·키·작업 공간을 저장소와 분리한다. 플러그인 출처·버전·취약점 공지·업데이트와 백업 접근 권한을 검토한다.
- [ ] 외부 PR·신뢰하지 않는 빌드는 배포 노드, 비밀, 사용자 홈, 호스트 Docker 소켓에 접근할 수 없어야 한다. 로컬 CI에 AWS 권한을 주지 않는다. 승인한 브랜치·커밋과 검토한 파이프라인으로 만든 동일한 이미지 식별자만 별도 승인 후 배포한다. 로그·산출물·캐시·작업 공간 잔존 여부와 실패 시 차단을 확인한다.
- [ ] AWS에서는 **IAM Role**로 임시 자격증명을 받는다. 배포 역할과 앱·미디어 작업자의 실행 역할을 분리한다. 건별 승인된 단기 실험에서는 전용 EC2 배포 실행 노드의 인스턴스 역할을 우선 검토한다. 해당 호스트에 다른 작업을 섞지 않는다. 정책 대상·허용 동작·시간·버킷·경로·종료 후 권한 회수를 검증한다. 장기 액세스 키를 저장소·Jenkins 자격증명 저장소·서버 설정에 넣지 않는다.
- [ ] 기존 CI 전용 OIDC 신뢰 관계를 Jenkins가 상속한다고 가정하지 않는다. 별도 외부 신원 연동은 발급자·대상·허용 작업과 역할 신뢰 정책 검증 및 승인 전까지 금지한다. 안전한 임시 자격증명 경로가 없으면 배포를 중단한다.
- [ ] 배포 후 권한 없는 접근 거부, 정상 기능, 로그 비식별화, 회수 결과를 확인한다. 실패하면 사전에 승인한 복구 절차를 따르고 결과를 기록한다.

### 4.3 실행·배포 전 — 서비스 포트와 관리 경로 분리

- [ ] **로컬 Compose:** MySQL·Redis·Kafka는 필요한 컨테이너끼리 내부 네트워크로만 연결하고 호스트에 포트를 공개하지 않는다. Mac에서 직접 실행하는 앱·개발 도구가 꼭 필요로 할 때만 `127.0.0.1` 또는 `::1`로 제한한다. [호스트 주소를 생략한 포트 공개](https://docs.docker.com/engine/network/port-publishing/)를 로컬 전용으로 간주하지 않는다.
- [ ] **외부 시연·배포:** 승인한 웹 진입점(NGINX의 HTTPS/WSS 등)만 공개한다. LiveKit·TURN과 비공개 객체 저장소의 서명 요청은 필요한 경로·프로토콜만 별도 승인한다. DB·Redis·Kafka·Jenkins 관리 화면·모니터링·스토리지 관리 콘솔의 인터넷 직접 접근은 금지한다. RDS는 퍼블릭 액세스를 끄고 [DB 보안 그룹](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/Overview.RDSSecurityGroups.html)에서 승인한 앱 등 필요한 출발지만 허용한다.
- [ ] **EC2 관리:** SSH 인바운드(외부에서 들어오는 연결)는 기본 차단한다. [Session Manager](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager.html) 등 승인된 관리 경로를 우선한다. SSH가 꼭 필요하면 [보안 그룹](https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/security-group-rules-reference.html)에 승인된 관리자 IP 대역·기간만 허용하고 종료 시 회수한다. 포트 번호 변경은 접근 통제가 아니다. SSH에 `0.0.0.0/0`·`::/0` 금지.
- [ ] **검증:** 실행 전 실제 적용될 포트 매핑·방화벽·보안 그룹을 대조한다. 실행 후 승인된 범위에서 필요한 내부 연결은 성공하고 비허용 경로에서는 접근이 차단되는지 확인한다. 불필요한 공개나 미확인이 있으면 외부 시연·후속 배포를 중단한다.

## 5. 비용과 영상 권한

- [ ] **기본은 로컬 실행, 클라우드 상시 리소스 없음.** AWS나 외부 유료 서비스는 실험별 예상 총액·최대 허용 예산·시간·중단 조건·회수 담당과 확인 방법을 제시하고 명시적 승인을 받은 뒤에만 사용한다. 무료 크레딧을 전제로 하지 않는다. 예산 알림은 과금 차단기가 아니다.
- [ ] **AWS 사용 전:** 보안·결제 경고 수신 담당자와 알림 경로를 정한다. 계정 연락처, AWS Budgets의 한도·수신처, [비용 이상 탐지](https://docs.aws.amazon.com/cost-management/latest/userguide/manage-ad.html) 등 이상 지출 감시 방법과 알림 구독·수신 가능 여부를 확인한다. 경고를 확인하고 대응할 사람이 없으면 시작하지 않는다.
- [ ] **실험 중:** 비용 알림은 지연될 수 있고 신규 서비스는 탐지 이력이 부족할 수 있다. 자동 차단을 기다리지 말고 승인된 리전·종류·수량과 실제 실행 리소스를 대조한다. 보안 경고, 예상 밖 인스턴스 생성·지출을 발견하면 신규 작업을 멈추고 즉시 담당자에게 알린다. 무단 사용이 의심되면 6절을 따른다.
- [ ] 실험 후 인스턴스 외에 디스크·스냅샷·공인 IP·로드밸런서·NAT·관리형 서비스·객체와 버전·로그 잔존 여부를 확인한다. 보존 데이터의 삭제는 별도 승인 대상이다. 상태와 지연 청구를 재점검한다.
- [ ] 실시간 미디어는 서버에서 기본 거부한다. 로그인 + 허가 사용자 + 현재 방 권한을 확인한 뒤 방과 작업에 한정한 단기 참가권을 발급한다. 인원·동시 방·사용 시간·대역폭을 제한한다. 권한 회수 시 신규 발급 거부와 기존 참가자 퇴장을 별도로 확인한다. 자체 호스팅 LiveKit에서는 퇴장만으로 기존 토큰이 무효화되지 않으므로 재입장 가능 구간을 시험한다. 로컬 개발 모드를 인터넷에 노출하지 않는다.

## 6. 비밀 의심·노출 시

즉시 추가·커밋·푸시·배포를 멈춘다. 값 없이 경로·영향 범위만 보고하고, 노출된 비밀의 폐기·재발급과 접근 기록 검토를 우선한다. 이미지·캐시·로그·복제본도 확인한다. 파일 삭제만으로 이력은 정리되지 않는다. 추적 해제·이력 재작성·강제 푸시·권한 변경은 별도 승인 없이 하지 않는다. 재검사 후에만 재개한다.

공개 이미지에 비밀이 포함됐다면 **비공개 전환이나 태그 삭제만으로 해결되지 않는다.** 이미 내려받은 사본을 전제로 담당자에게 즉시 배포 차단과 자격증명 회수를 요청한다. AWS 키가 관련되면 [CloudTrail 활동 기록과 권한 사용 내역](https://docs.aws.amazon.com/guardduty/latest/ug/compromised-creds.html), 리전별 미승인 리소스·비용을 확인한다. 증거를 보존하고 승인된 범위에서만 격리·회수한다. 오염되지 않은 입력으로 다시 빌드하고 4절을 재검증한다.

## 근거

[Git 제외 규칙](https://git-scm.com/docs/gitignore) · [Gitleaks](https://github.com/gitleaks/gitleaks) · [공식 훅](https://github.com/gitleaks/gitleaks/blob/master/.pre-commit-hooks.yaml) · [GitHub 보호 범위](https://docs.github.com/en/code-security/getting-started/github-security-features) · [노출 대응](https://docs.github.com/en/code-security/tutorials/remediate-leaked-secrets/remediating-a-leaked-secret) · [IAM](https://docs.aws.amazon.com/IAM/latest/UserGuide/best-practices.html) · [EC2 임시 역할](https://docs.aws.amazon.com/IAM/latest/UserGuide/id_roles_use_switch-role-ec2.html) · [Jenkins 관리 노드](https://www.jenkins.io/doc/book/security/controller-isolation/) · [빌드 격리](https://www.jenkins.io/doc/book/security/securing-builds/) · [AWS Budgets](https://docs.aws.amazon.com/cost-management/latest/userguide/budgets-managing-costs.html) · [LiveKit 권한](https://docs.livekit.io/frontends/reference/tokens-grants/)
