# Codex Task Template

## Task

- [Step](../docs/README.md#구현-로드맵) · 상태(Planned / In Progress / Blocked / Done) · 승인 범위:
- 선행 단계와 달라지는 사용자 행동 및 관찰 가능한 결과 한 문장:
- [예비·본검증·회귀](../docs/README.md#실험-배치) EXP와 필수 통과 조건 또는 해당 없음 사유:

## Required Context

- [작업 지침](../AGENTS.md) · [제품 결정](../docs/project/decisions.md) · [기록 절차](../docs/automation/findings.md)
- 관련 문서:
- 관련 코드:

## In Scope

- 이번에 제공할 결과:

## Out of Scope

- 제외·추가 승인 필요:

## Existing Contracts

### REST

### STOMP

### Database

### Events

## Invariants

- 장애·재시도 중에도 유지할 데이터와 사용자 권한:

## Security Requirements

- [보안 점검](../docs/automation/security.md) 대상·단계별 승인·중단 조건:

## Concurrency Risks

- 경쟁하는 요청과 허용/금지할 결과:

## Planned Files

- create:
- modify:
- delete:

## Test Plan

### Unit

### Integration

### Multi-instance E2E

### Failure

- [사용자 시나리오](CHAT_E2E_SCENARIO_TEMPLATE.md) · [장애](FAILURE_EXPERIMENT_TEMPLATE.md) · [성능](BENCHMARK_REPORT_TEMPLATE.md) 중 적용할 계획과 복구 절차:

## Observability

- logs:
- metrics:
- alerts/runbook:

## Completion Criteria

- [ ] [완료 기준](../docs/README.md#완료-기준) 및 [인계 점검](MILESTONE_COMPLETION_CHECKLIST.md) 대조, 같은 Todo에 판정과 다음 결정 반영
- [ ] 실제 결과·한계·재현 절차 및 [발견한 문제](../docs/automation/findings.md) 기록 확인
- [ ] Git 작업·배포를 별도로 승인받았다면 매 작업 직전 [보안 점검](../docs/automation/security.md) 수행

## 재현과 인계

- 실제 실행·결과 링크(runId) / 미실행·실패·한계 / 재개 조건:
- 발견한 문제(TS 링크 또는 관찰 범위와 없음·확인 불가 사유):
- 비식별 포트폴리오 후보 또는 보류 이유 / 다음 결정:

[현재 지침](../AGENTS.md)에 따라 실행 방법·핵심 데이터 흐름·실제 확인 결과와 수동 확인 항목을 구분한다. 줄별 설명은 요청 시에만 제공한다.

## Stop Conditions

요구사항 충돌, dependency 호환성 문제, data migration 위험이 발견되면 구현을 중단하고 보고한다.
