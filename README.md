# ChannelFlow

웹 커뮤니티에서 개인·그룹 채팅, 첨부, 음성·영상 통화를 함께 제공하는 백엔드 포트폴리오 프로젝트다.

**S01 · 두 계정이 같은 개인 대화방 열기.** 별도 브라우저로 가입·로그인해 공개 ID를 교환한다. 서로 동시에 대화를 열어도 같은 방이 생기며 새로고침 후에도 다시 찾을 수 있다. 아직 메시지를 주고받지 않는다. 루트의 Gradle 빌드·소스·페이지는 이전 실습용이다.

## 로컬 실행

Java 21, Node.js·npm(검증 버전 25.8.1·11.11.0), Docker Desktop과 Compose, OpenSSL이 필요하다. [보안 점검표](docs/automation/security.md)를 먼저 확인한다. **저장소 루트에서 서로 다른 두 터미널**을 사용한다. 외부에 공개하지 않는다.

**터미널 1 — 첫 실행, 빈 전용 DB.** 예시는 새 로컬 프로젝트를 위한 일회 설정이다. 기존 볼륨이 있다면 암호를 다시 생성하지 말고 최초 설정을 비공개 저장소에서 불러온다. 기존 환경을 그대로 두려면 별도 Compose 프로젝트 이름과 비어 있는 포트를 사용한다.

```sh
export CF_DB_PASSWORD="$(openssl rand -hex 24)"
export CF_REDIS_PASSWORD="$(openssl rand -hex 24)"
export CF_ROOT_PASSWORD="$(openssl rand -hex 24)"
export CF_INSTANCE_ID=local-1 SPRING_PROFILES_ACTIVE=local
docker compose -f infra/local/compose.yaml up -d --wait
cd backend
env -u CF_ROOT_PASSWORD ./gradlew bootRun
```

로그인 상태는 Redis, 계정과 방은 MySQL에 남는다. 위 변수는 셸 종료 때 사라진다. **재기동할 때 같은 암호가 필요하다.** 저장소에 적거나 화면에 출력하지 않는다. 앱은 `127.0.0.1:18080`, DB와 Redis는 `127.0.0.1`의 13306·16379만 사용한다.

**터미널 2 — 화면.**

```sh
cd frontend
npm ci --ignore-scripts
npm run dev
```

[http://127.0.0.1:5173/](http://127.0.0.1:5173/)에서 일반 창과 시크릿 창을 사용한다. 같은 프로필의 탭끼리는 로그인 쿠키를 공유한다. 각 계정으로 회원가입 → 로그인 → **내 공개 ID 복사** → 상대방 화면에 붙여넣기 → **대화 열기** → 양쪽의 대화방 ID 비교 → 새로고침 후 내 대화방에서 재진입. [검증·테스트 방법과 알려진 한계](docs/work/S01-direct-room.md)를 참고한다.

종료는 각 터미널에서 Ctrl+C. 터미널 1에서 저장소 루트로 돌아와 `docker compose -f infra/local/compose.yaml stop`을 실행한다. DB 볼륨은 유지된다. 다른 프로젝트나 볼륨을 삭제하지 않는다.

## 프로젝트 문서

- [문서 지도와 현재 상태](docs/README.md) · [12단계 구현 로드맵](docs/README.md#구현-로드맵) · [8개 실험](docs/README.md#실험-배치) · [완료 기준](docs/README.md#완료-기준)
- [기존 자산 분류](docs/README.md#제품-전환) · [보안 도구 준비 상태](docs/automation/security.md#최초-준비) · [제품 디렉터리](docs/project/architecture.md#제품-디렉터리) · [S01 구현 계약](docs/project/architecture.md#s01-구현-계약)
- [기술 선택 및 미확정 사항](docs/project/decisions.md)
- [아키텍처와 데이터 구조 제안](docs/project/architecture.md) · [메시지 전송과 복구 예시](docs/project/message-flow.md)
- [문제 발견과 실험 기록](docs/automation/findings.md) · [포트폴리오 작성 기준](docs/automation/findings.md#포트폴리오-작성-기준)
- [커밋·푸시·배포 전 보안 점검](docs/automation/security.md)
- [에이전트 작업 지침](AGENTS.md)

로컬 개발을 기본으로 한다. 유료 클라우드 실험은 범위·비용과 회수 계획을 합의한 뒤에만 진행한다.
