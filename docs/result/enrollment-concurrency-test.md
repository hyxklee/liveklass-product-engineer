# Enrollment Concurrency Test Result

## 2026-06-06 22:20 KST - 정합성 통합 테스트

### Command

```bash
sh gradlew test --tests "com.liveklass.domain.enrollment.application.usecase.EnrollmentConcurrencyTest"
```

### Result

| Item | Value |
|---|---:|
| Status | PASS |
| Tests | 5 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Test suite time | 12.205s |

### Scenarios

| Scenario | Result | Time |
|---|---|---:|
| 정원이 5명인 강의에 50건이 동시 신청되어도 정원을 초과하지 않는다 | PASS | 0.400s |
| 정원 하나 남은 강의에 100건이 동시 신청되어도 1명만 성공한다 | PASS | 0.426s |
| 같은 클래스메이트의 동시 신청은 한 번만 성공하고 row 1건만 유지된다 | PASS | 0.080s |
| 같은 신청 건에 동시 취소가 몰려도 정원 복원은 1회만 일어난다 | PASS | 0.036s |
| 만석 강의의 기존 신청 취소와 신규 신청이 경합해도 활성 신청 수가 정원을 넘지 않는다 | PASS | 0.160s |

---

## 2026-06-06 23:30 KST - 전략 비교 재측정

### Command

```bash
./gradlew test --rerun-tasks --tests com.liveklass.domain.enrollment.application.usecase.EnrollmentConcurrencyTest
```

### Environment

| Item | Value |
|---|---|
| Test DB | Testcontainers MySQL 8.4 |
| Database version | MySQL 8.4.9 |
| Isolation level | REPEATABLE_READ |
| Docker runtime | OrbStack |
| Spring Boot | 4.0.6 |
| Java | 21.0.2 |
| HikariCP | 기본 풀 설정 |
| Load model | UseCase 직접 호출, 800개 JVM thread 동시 출발 burst |

### Large Event Scenario

- 정원: 100
- 동시 신청 시도: 800
- 기대 불변식: `success <= capacity`, `course.enrolledCount == activeEnrollmentCount == success`
- 모든 run에서 `success=100`, `capacityFail=700`, `duplicateFail=0`, `lockFail=0`, `otherFail=0`

#### Initial Measurement

| Strategy | Run 1 | Run 2 | Run 3 | Average | Avg Throughput |
|---|---:|---:|---:|---:|---:|
| Pessimistic lock | 575ms | 618ms | 599ms | 597ms | ~1,340 req/s |
| Atomic UPDATE | 628ms | 723ms | 684ms | 678ms | ~1,180 req/s |

#### Cross-Check Measurement

| Strategy | Run 1 | Run 2 | Run 3 | Average | Avg Throughput |
|---|---:|---:|---:|---:|---:|
| Pessimistic lock | 608ms | 597ms | 626ms | 610ms | ~1,311 req/s |
| Atomic UPDATE | 629ms | 820ms | 652ms | 700ms | ~1,142 req/s |

---

## 2026-06-07 17:50 KST - 대기열 라우팅 반영 후 재측정

### Background

이전 측정(2026-06-06) 이후 만석 시 정원 초과 신청을 **거절**하는 대신 **대기열로 라우팅**하는 흐름이 도입됐다.
이 변경으로 동시성 핫패스가 단순한 카운터 경쟁이 아니라 `course.enrolled_count` 갱신 + `waitlist` insert(unique `(course_id, position)`) 경쟁으로 확장됐다.
같은 환경에서 두 전략을 다시 비교해 의사결정 근거를 갱신했다.

### Command

```bash
./gradlew test --rerun-tasks --tests com.liveklass.domain.enrollment.application.usecase.EnrollmentConcurrencyTest
```

### Environment

| Item | Value |
|---|---|
| Test DB | Testcontainers MySQL 8.4 |
| Database version | MySQL 8.4.9 |
| Docker runtime | OrbStack |
| Spring Boot | 4.0.6 |
| Java | 21.0.2 |
| HikariCP | 기본 풀 설정 |
| Pessimistic 격리수준 | REPEATABLE_READ (기본) |
| Atomic 격리수준 | READ_COMMITTED (스냅샷으로 인한 `max(position)` 스테일 회피용) |
| Load model | UseCase 직접 호출, 동시 시나리오는 thread 수 = 시도 수로 burst |

#### Pessimistic Lock (현재 main 구현)

| Scenario | Run 1 | Run 2 | Run 3 | Average |
|---|---:|---:|---:|---:|
| capacity=5, attempts=50 (waitlist 45) | 503ms | 504ms | 510ms | 506ms |
| capacity=1, attempts=100 (waitlist 99) | 422ms | 525ms | 426ms | 458ms |
| capacity=100, attempts=800 (waitlist 700) | 3,094ms | 2,689ms | 2,691ms | 2,825ms |

#### Atomic UPDATE (READ_COMMITTED + 만석 시 short lock fallback)

| Scenario | Run 1 | Run 2 | Run 3 | Average |
|---|---:|---:|---:|---:|
| capacity=5, attempts=50 | 1,107ms | 374ms | 402ms | 628ms (median 402ms) |
| capacity=1, attempts=100 | 800ms | 604ms | 406ms | 603ms |
| capacity=100, attempts=800 | 2,413ms | 2,449ms | 2,488ms | 2,450ms |

> Run 1의 atomic 측정치는 Hibernate 메타데이터/2차 캐시/JIT 워밍업이 섞여 있어 일관되게 큼. 평균과 함께 median을 같이 표시.


### Decision

- **비관락 유지**.
- 800-thread burst에서 atomic이 13% 우위지만, 작은 시나리오에서는 무차이 또는 워밍업 노이즈에 묻힌다.
- atomic 채택 시 `READ_COMMITTED` 강제, 대기열 enqueue용 추가 락 fallback, 카운터/엔티티 영속성 컨텍스트 동기화 등 코드 복잡도가 늘어난다.
- 본 과제 규모에서 13% 처리량 차이는 인프라/캐시/큐 도입으로 충분히 흡수 가능한 수준이며, 정원 불변식이 도메인 메서드 안에 머무는 비관락의 가독성을 더 우선한다.
- 대형 이벤트(수천 req/s 지속)와 다중 강의 burst에서 실측이 더 필요해질 때 atomic을 재검토한다.
