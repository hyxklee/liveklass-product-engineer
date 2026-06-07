# Liveklass 수강 신청 시스템

## 프로젝트 개요

라이브클래스(퓨처스콜레) 프로덕트 엔지니어 인턴 채용 과제 **BE-A: 수강 신청 시스템** 구현 결과물입니다.

크리에이터가 강의를 개설하고, 클래스메이트가 수강 신청 후 결제를 확정하거나 기간 내 취소할 수 있는 흐름을 구현했습니다. 객체 상태 전이, 정원 초과 방지, 동시성 상황에서의 정합성 유지에 집중했습니다.

구현 범위는 다음과 같습니다.

- 크리에이터 / 클래스메이트 등록
- 강의 등록, 강의 목록 조회, 강의 상세 조회, 모집 시작, 모집 마감
- 수강 신청, 결제 확정, 수강 취소, 내 신청 목록 조회
- 강의별 수강생 조회(크리에이터 전용)
- 정원 초과시 대기열 등록, 대기열 조회, 대기 취소
- 취소 가능 기간 설정
- 수강신청 / 대기열 동시성 테스트

추가 참고 문서

- `docs/result/api-spec.md`: API 계약과 응답 코드
- `docs/result/enrollment-concurrency-test.md`: 정원 초과 방지 동시성 테스트 결과

## 기술 스택

| 영역 | 선택 | 이유                                                         |
|---|---|------------------------------------------------------------|
| Language | Kotlin 2.2.21 | null 안정성, 코드 가독성, 확장함수 등의 장점을 활용하고, 현재 가장 익숙한 언어           |
| Runtime | JDK 21 | 현재 LTS 버전                                                  |
| Framework | Spring Boot 4.0.6, WebMVC, Data JPA, Validation | API, 트랜잭션, JPA, 요청 검증을 빠르게 구성 가능                           |
| DB | MySQL 8.4 | 비관락, 트랜잭션 격리 수준, 유니크 제약 기반 동시성 제어를 실제 DB에 구현하고, 현재 가장 익숙한 데이터베이스 |
| Build | Gradle 9.5.1, Kotlin DSL | Kotlin 프로젝트 의존성 관리와 테스트 실행 구성을 단순하게 가져가기 위해 사용             |
| Test | Kotest 5.9.1, MockK 1.13.14, springmockk 4.0.2 | 상태 전이와 동시성 시나리오를 BDD 형태로 가독성 좋게 표현하기 위해 Kotest를 사용         |
| Integration Test | Testcontainers MySQL 8.4 | 단위테스트가 아닌 실제 DB 환경에서 통합 테스트 구축                             |
| Lint | ktlint 1.8.0 | 코드 포맷을 일관적으로 유지하기 위해 활용                                    |
| Load Test | k6 | 수강 신청 API와 동시 정합성을 간단하게 확인하기 위해 사용                         |

## 실행 방법

### 1. 사전 준비

- JDK 21
- Docker(MySQL 8.4 구동을 위함. 로컬 DB도 사용 가능)

### 2. MySQL 실행

```bash
docker run -d --name liveklass-mysql \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=liveklass \
  -p 3306:3306 \
  mysql:8.4
```

### 3. 환경 변수 설정

`application.yaml`은 DB 접속 정보를 환경 변수로 받습니다.

```bash
export DB_URL=jdbc:mysql://localhost:3306/liveklass
export DB_USER=root
export DB_PASSWORD=root
```

### 4. 애플리케이션 실행

```bash
./gradlew bootRun
```

스키마는 `spring.jpa.hibernate.ddl-auto=create-drop`으로 실행 시 자동 생성됩니다. 실행 중 문제가 생기면 아래 명령으로 빌드 상태를 먼저 확인합니다.
시나리오 테스트의 경우 정합성을 위해 DB는 매 시나리오 별로 초기화하는 것을 권장합니다.

```bash
./gradlew clean build
```

Swagger UI는 애플리케이션 실행 후 `http://localhost:8080/swagger-ui.html`에서 확인할 수 있습니다.

## 요구사항 해석 및 가정
- 과제의 핵심은 "동시에 여러 사람이 마지막 자리에 신청하는 경우"라고 봤습니다. 그래서 CRUD보다 **강의 상태별 신청 가능 여부**, **수강 신청 상태 전이**, **정원을 넘지 않는 동시성 제어**를 먼저 설계 기준으로 잡았습니다.
- 강의의 `startAt`, `endAt`은 모집 기간이 아니라 실제 수강 기간으로 해석했습니다. 신청 가능 여부는 별도 모집 기간 필드 대신 `DRAFT -> OPEN -> CLOSED` 상태로 제어했고, 재오픈은 요구사항 밖이라고 판단해 제외했습니다.
- 수강 신청은 신청 시점에 좌석을 선점하는 모델입니다. `PENDING + CONFIRMED`가 정원을 점유하며, `PENDING` 자동 만료는 도입하지 않았습니다. 결제 제한 시간, 정리 배치, 대기열 승급까지 같이 설계해야 해서 이번 핵심 범위와 다르다고 봤습니다.
- 인증/인가와 외부 PG 연동은 생략했습니다. 크리에이터와 클래스메이트는 역할이 달라 별도 도메인으로 분리했고, 행위 주체는 쿼리 파라미터의 id로 전달했습니다.
- 취소 가능 기간은 사용자 관점에서 일 단위 7일로 해석했습니다. 대기열은 RDB로 구현하되 Redis 등 외부 인프라 교체 가능성을 고려했고, 동시성 제어는 비관락을 기본으로 낙관락/원자적 UPDATE와 비교했습니다.

## 설계 결정과 이유

### 1. 도메인-아키텍처 설계

과제 규모는 크지 않지만, 정원 차감과 상태 전이는 한 번 흩어지면 버그를 찾기 어려운 영역이라고 봤습니다. 그래서 도메인별로 `presentation -> application -> domain <- infrastructure` 흐름을 유지했습니다. Controller는 요청/응답을 담당하고, UseCase는 트랜잭션과 오케스트레이션만 담당합니다. 강의 상태 변경, 수강 신청 상태 전이, 취소 가능 여부 같은 규칙은 `Course`, `Enrollment`, `Waitlist`, `EnrollmentCancellationPolicy`에 두었습니다.

같은 도메인에서는 Repository를 직접 사용하고, 다른 도메인 조회는 Reader 인터페이스를 통해 필요한 기능만 의존하게 했습니다. 수강 신청 UseCase는 `CourseReader`, `ClassmateReader`로 강의 락 조회와 클래스메이트 존재 확인만 수행합니다. 객체 간 관계도 `@ManyToOne` 대신 `creatorId`, `courseId`, `classmateId` 같은 ID 참조로 표현했습니다. 이번 과제의 핵심은 객체 그래프 탐색이 아니라 강의별 정원과 신청 상태를 정확히 바꾸는 것이기 때문입니다.

완전한 헥사고날 구조처럼 모든 Repository를 Port-Adapter로 감싸지는 않았습니다. 현재는 JPA를 명확히 사용하는 단일 모듈이고, 모든 저장소를 감싸면 보일러플레이트가 더 커집니다. 대신 외부 인프라 교체 가능성이 있는 대기열에만 Port를 적용했습니다. QueryService는 목록/상세 응답 조립에만 사용하고, Command UseCase와 분리했습니다.

### 2. 객체 상태 변경(강의, 수강)

강의와 수강신청은 단순 CRUD 객체가 아니라 상태를 가진 객체입니다. 상태 변경을 필드 대입으로 열어두면 마감된 강의 신청, 취소된 신청 확정, 정원 카운터와 신청 상태 불일치 같은 문제가 생기기 쉽습니다. 그래서 엔티티 필드는 `private set`으로 막고, 상태 변경은 명시적인 도메인 메서드로만 처리했습니다.

| 객체 | 상태 전이 |
|---|---|
| `Course` | `DRAFT -> OPEN -> CLOSED` |
| `Enrollment` | `PENDING -> CONFIRMED`, `PENDING -> CANCELLED`, `CONFIRMED -> CANCELLED`, `CANCELLED -> PENDING` |

수강신청은 신청 시점에 좌석을 선점합니다. `PENDING`도 활성 신청으로 보고 `enrolledCount`에 포함하며, 결제 확정은 좌석 수를 바꾸지 않고 `Enrollment.confirm(now)`으로 상태와 확정 시각만 변경합니다. 취소 후 재신청은 새 row를 만들지 않고 기존 `Enrollment`를 `CANCELLED -> PENDING`으로 되돌렸습니다. `(course_id, classmate_id)` 유니크 제약을 단순하게 유지하기 위한 선택입니다.

취소/재신청 이력을 별도 테이블로 남기는 방법도 고려했지만, 과제 요구사항에는 없고 구현 범위가 커져 제외했습니다. `PENDING` 자동 만료도 넣지 않았습니다. 결제 제한 시간을 도입하려면 만료 시간, 정리 배치, 대기열 승급 트랜잭션까지 같이 설계해야 합니다. 상태 전이는 엔티티 테스트와 UseCase 테스트로 검증했고, 동시성 테스트에서는 상태 변경 후 `enrolledCount`와 활성 신청 수가 일치하는지도 확인했습니다.

### 3. 동시성 제어

정원은 강의별로 하나의 경쟁 자원입니다. 단순히 신청 row를 만드는 것만으로는 부족하고, 최종적으로 `PENDING + CONFIRMED` 신청 수와 `course.enrolledCount`가 항상 같아야 합니다. 그래서 정원 차감은 `Course` row에 `PESSIMISTIC_WRITE` 락을 걸고 처리했습니다. 신청 시에는 `Course.enroll()`, 취소 시에는 `Course.cancelEnrollment()`을 호출합니다.

취소 흐름에서는 같은 신청을 두 번 취소하는 문제를 막기 위해 `Enrollment` row도 `PESSIMISTIC_WRITE`로 잠급니다. `CreateEnrollmentUseCase`는 `Course` 락을 먼저 잡고, `CancelEnrollmentUseCase`는 `Enrollment -> Course` 순서로 잠급니다. 신청 흐름은 `Enrollment` row 락을 잡지 않고 일반 조회와 `(course_id, classmate_id)` 유니크 제약으로 중복을 막기 때문에, 두 흐름이 서로 반대 방향으로 같은 두 락을 기다리는 구조는 만들지 않았습니다.

대안으로 낙관락과 원자적 UPDATE도 비교했습니다. 낙관락은 마지막 좌석처럼 같은 row에 요청이 몰리는 상황에서 재시도 로직이 커집니다. 원자적 UPDATE는 단일 카운터만 보면 좋지만, 신청 row 생성, 취소 상태 변경, 대기열 승급까지 한 트랜잭션에 묶이면 예외 원인 분리와 JPA 영속성 컨텍스트 동기화가 복잡해졌습니다.

Testcontainers MySQL 8.4에서 UseCase를 멀티스레드로 직접 호출해 검증했습니다. 마지막에는 DB 값을 다시 읽어 `enrolledCount`, 활성 신청 수, 대기열 수를 확인했습니다.

| 테스트 | 결과 |
|---|---|
| 정원 5명 강의에 50건 동시 신청 | PASS, 5건 신청, 45건 대기열, `enrolledCount=5` |
| 정원 1명 강의에 100건 동시 신청 | PASS, 1건 신청, 99건 대기열, `enrolledCount=1` |
| 정원 100명 강의에 800건 동시 신청 | PASS, `enrolledCount <= capacity`, 활성 신청 수와 카운터 일치 |
| 같은 클래스메이트의 동시 신청 10건 | PASS, 신청 row 1건만 생성, `enrolledCount=1` |
| 같은 신청 건의 동시 취소 20건 | PASS, 취소 성공 1건, 정원 복원 1회, `enrolledCount=0` |
| 만석 강의에서 기존 신청 취소 + 신규 신청 경합 | PASS, 최종 활성 신청 수가 정원을 넘지 않음 |

| 비교 항목 | 비관락 | 원자적 UPDATE |
|---|---:|---:|
| 대기열 도입 전, 정원 100 / 동시 800건 | 평균 597~610ms | 평균 678~700ms |
| 대기열 도입 후, 정원 100 / 동시 800건 | 평균 2,825ms | 평균 2,450ms |

대기열 도입 후 800-thread burst에서는 atomic이 약 13% 빠른 구간도 있었습니다. 다만 `READ_COMMITTED` 격리수준 조정과 대기열용 추가 락이 필요했고, 작은 시나리오에서는 차이가 크지 않았습니다. 이번 과제에서는 성능 차이보다 정원 규칙이 `Course.enroll()`과 `Course.cancelEnrollment()`에 남는 비관락 방식을 선택했습니다.

### 4. 대기열 설계와 position 중복 해결

만석 강의 신청을 전부 실패로 돌릴 수도 있지만, 실제 수강 신청 서비스에서는 대기열이 자연스럽다고 봤습니다. 다만 대기열을 `Enrollment.status`에 넣으면 `PENDING + CONFIRMED`가 정원을 점유한다는 정의가 흔들립니다. 그래서 대기열은 별도 `waitlist` 테이블로 분리했습니다. 만석이면 `POST /enrollments` 요청이 `Enrollment` 대신 `Waitlist`를 생성하고, 신청 취소로 자리가 생기면 같은 트랜잭션 안에서 대기열 첫 번째 사용자를 `Enrollment.PENDING`으로 승급합니다.

UseCase는 `WaitlistRepository`가 아니라 `WaitlistPort`에 의존합니다. 현재 구현은 `JpaWaitlistAdapter`가 담당합니다. Port 메서드는 `enqueue`, `peekNext`, `remove`, `exists`처럼 저장소 기술이 드러나지 않는 이름으로 두었습니다. Redis 같은 외부 인프라로 바꿀 여지는 남겼지만, 지금은 `Enrollment.save`, `Course.enroll()`, `Waitlist.remove()`가 한 DB 트랜잭션 안에서 원자적으로 처리됩니다. Redis로 옮기려면 outbox나 saga 같은 별도 설계가 필요합니다.

`position`은 강의별 `MAX(position) + 1`로 계산하고, `(course_id, classmate_id)`, `(course_id, position)`에 유니크 제약을 걸었습니다. 대기 취소로 position 중간에 빈 값이 생겨도 재정렬하지 않습니다. FIFO에는 정렬 순서만 필요하고, 빈 번호를 메우는 것은 동시성 비용을 늘린다고 봤습니다.

초기에는 락 점유 시간을 줄이려고 `classmate` 존재 확인 일반 SELECT를 먼저 하고, 그 다음 `Course` 락을 잡았습니다. 이 순서에서는 MySQL `REPEATABLE_READ`에서 트랜잭션 스냅샷이 락 대기 전에 만들어질 수 있었습니다. 그 결과 앞선 트랜잭션이 대기열을 insert하고 commit해도, 뒤의 트랜잭션이 오래된 스냅샷 기준으로 같은 `MAX(position)`을 읽어 `(course_id, position)` 중복이 발생했습니다.

해결은 신청 트랜잭션의 첫 DB 읽기를 `Course` 락 획득으로 바꾸는 것이었습니다. 먼저 `SELECT ... FOR UPDATE`로 강의 row를 잡고, 그 안에서 만석 여부와 대기열 position을 계산했습니다. 이후에는 앞 트랜잭션이 commit한 position을 다음 트랜잭션이 읽게 되어 position이 1, 2, 3 순서로 증가했습니다.

| 테스트 | 결과 |
|---|---|
| 만석 상태에서 50건 동시 신청 | PASS, 모두 대기열 진입, position 1~50 중복 없음 |
| 만석 상태에서 1건 취소 + 10건 신규 신청 경합 | PASS, 최종 `enrolledCount`가 정원을 넘지 않음 |
| 대기 10명 상태에서 5건 동시 취소 | PASS, 정확히 5명 승급, 남은 position은 6~10 |
| 자동 승급과 대기 취소 경합 | PASS, 둘 중 하나만 성공 |

### 5. 취소 가능 기간 정책

요구사항의 "일정 기간 내 취소 가능"은 정책 해석이 필요했습니다. `PENDING`은 아직 결제 확정 전이므로 기간 제한 없이 취소 가능하게 했고, `CONFIRMED`는 확정일로부터 7일째 되는 날의 끝까지 취소 가능하게 했습니다. 예를 들어 6월 5일 10시에 확정했다면 6월 12일 23:59:59까지 취소할 수 있습니다. `CANCELLED`는 다시 취소할 수 없습니다.

정확히 168시간만 허용하는 방식도 가능하지만, 한국어 "7일 이내"는 보통 7일째 되는 날까지로 받아들여진다고 봤습니다. 1초 차이로 취소가 막히는 것보다 일 단위 정책이 사용자에게 더 자연스럽습니다.

취소 가능 여부는 `EnrollmentCancellationPolicy`로 분리했습니다. UseCase는 `Clock`으로 현재 시각을 구해 `Enrollment.cancel(now)`에 전달하고, Entity 내부에서는 `LocalDateTime.now()`를 직접 호출하지 않습니다. 현재는 정책 객체의 상수로 관리하지만, 실제 운영에서는 백오피스나 설정값으로 취소 가능 기간을 바꿀 수 있게 확장하는 것이 맞다고 봤습니다.

`EnrollmentCancellationPolicyTest`에서 7일째 되는 날까지 가능하고 다음 날부터 불가능한 경계를 확인했습니다. `CancelEnrollmentUseCaseTest`에서는 `Clock.fixed`로 현재 시각을 고정해 테스트 실행 시각과 무관하게 취소 성공/실패를 검증했습니다.

## API 목록 및 예시

전체 API 계약과 응답 코드는 제출용 결과 문서인 `docs/result/api-spec.md`에 별도로 정리했습니다.
예시 시나리오 및 API는 `http/review-scenarios.http`를 기준으로 확인할 수 있습니다. IntelliJ IDEA의 HTTP Client나 VS Code REST Client에서 바로 실행할 수 있도록, 공통 셋업과 주요 시나리오를 순서대로 정리했습니다.

| Domain | Method | Path | 설명                   |
|---|---|---|----------------------|
| Creator | `POST` | `/creators` | 크리에이터 등록             |
| Classmate | `POST` | `/classmates` | 클래스메이트 등록            |
| Course | `POST` | `/courses?creatorId=` | 강의 등록                |
| Course | `GET` | `/courses?status=&page=&size=` | 강의 목록 조회             |
| Course | `GET` | `/courses/{courseId}` | 강의 상세 조회             |
| Course | `PATCH` | `/courses/{courseId}/open?creatorId=` | 모집 시작                |
| Course | `PATCH` | `/courses/{courseId}/close?creatorId=` | 모집 마감                |
| Course | `GET` | `/courses/{courseId}/enrollments?creatorId=&status=` | 강의별 수강생 조회(크리에이터 전용) |
| Course | `GET` | `/courses/{courseId}/waitlists?creatorId=` | 강의별 대기열 조회           |
| Enrollment | `POST` | `/enrollments?classmateId=` | 수강 신청 또는 대기열 등록      |
| Enrollment | `PATCH` | `/enrollments/{enrollmentId}/confirm?classmateId=` | 결제 확정                |
| Enrollment | `PATCH` | `/enrollments/{enrollmentId}/cancel?classmateId=` | 수강 취소                |
| Enrollment | `GET` | `/enrollments?classmateId=` | 내 수강 신청 목록 조회        |
| Waitlist | `GET` | `/waitlists?classmateId=` | 내 대기열 목록 조회          |
| Waitlist | `DELETE` | `/waitlists/{waitlistId}?classmateId=` | 대기 취소                |

응답은 전역 `CommonResponse<T>` 형식으로 통일했습니다.

```json
{
  "code": 10200,
  "message": "수강신청이 접수되었습니다.",
  "data": {
    "enrollmentId": 1,
    "courseId": 1,
    "classmateId": 1,
    "status": "PENDING"
  }
}
```

## 데이터 모델 설명

![erd.png](docs/result/erd.png)

| 테이블 | 핵심 필드 | 역할                                                                         |
|---|---|----------------------------------------------------------------------------|
| `creator` | `creator_id`, `name` | 강의를 개설하는 주체입니다.                                                            |
| `classmate` | `classmate_id`, `name` | 수강 신청을 하는 사용자입니다.                                                          |
| `course` | `course_id`, `creator_id`, `title`, `price`, `capacity`, `enrolled_count`, `start_at`, `end_at`, `status` | 강의 정보와 정원을 관리합니다. `enrolled_count`는 좌석을 점유한 `PENDING + CONFIRMED` 신청 수입니다. |
| `enrollment` | `enrollment_id`, `course_id`, `classmate_id`, `status`, `confirmed_at`, `cancelled_at` | 수강 신청의 현재 상태를 관리합니다. 상태는 `PENDING`, `CONFIRMED`, `CANCELLED`입니다.           |
| `waitlist` | `waitlist_id`, `course_id`, `classmate_id`, `position` | 만석 강의에 대한 대기열을 관리합니다. `position`으로 강의별 대기 순서를 표현합니다.                       |

| 테이블 | 제약 / 인덱스 | 목적 |
|---|---|---|
| `course` | `INDEX(status, course_id)` | 상태별 강의 목록 조회 |
| `course` | `INDEX(creator_id, status, course_id)` | 크리에이터별 강의 목록 조회 |
| `enrollment` | `UNIQUE(course_id, classmate_id)` | 동일 클래스메이트의 같은 강의 중복 신청 방어 |
| `enrollment` | `INDEX(classmate_id, status, enrollment_id)` | 내 수강 신청 목록 조회 |
| `enrollment` | `INDEX(course_id, status, enrollment_id)` | 강의별 수강생 목록 조회 |
| `waitlist` | `UNIQUE(course_id, classmate_id)` | 동일 클래스메이트의 같은 강의 중복 대기 방어 |
| `waitlist` | `UNIQUE(course_id, position)` | 강의별 대기 순번 중복 방어 |


| Entity | 핵심 메서드 | 설명                                           |
|---|---|----------------------------------------------|
| `Course` | `open()`, `close()` | 강의 상태를 `DRAFT -> OPEN -> CLOSED`로 변경합니다.     |
| `Course` | `enroll()`, `cancelEnrollment()` | 정원 초과 여부를 검증하고 `enrolledCount`를 증가 / 감소시킵니다. |
| `Course` | `isFull()` | 현재 강의 정원이 초과되었는지 판단합니다.                      |
| `Enrollment` | `confirm(now)` | 신청을 결제 확정 상태로 변경합니다.                         |
| `Enrollment` | `cancel(now)` | 취소 가능 기간과 상태를 검증한 뒤 취소 처리합니다.                |
| `Enrollment` | `reEnroll()` | 취소된 신청을 재신청 상태로 변경합니다.                       |
| `Waitlist` | `create(courseId, classmateId, position)` | 강의별 대기 순번을 가진 대기 row를 생성합니다.                 |

## 테스트 실행 방법

전체 테스트:

```bash
./gradlew test
```

UseCase 테스트:

```bash
./gradlew test --tests "*UseCaseTest"
```

동시성 통합 테스트:

```bash
./gradlew test --tests "*EnrollmentConcurrencyTest"
./gradlew test --tests "*WaitlistConcurrencyTest"
```

포맷 검사:

```bash
./gradlew ktlintCheck
```

주요 검증 시나리오:

- 정원 5인 강의에 50명이 동시에 신청해도 활성 신청 수는 5명을 넘지 않음
- 정원 1인 강의에 100명이 동시에 신청해도 1명만 신청되고 나머지는 대기열 등록
- 같은 클래스메이트가 동시에 같은 강의를 신청해도 신청 row는 1건만 유지
- 같은 신청 건을 동시에 취소해도 정원 복원은 1회만 발생
- 만석 강의에서 기존 신청 취소와 신규 신청이 경합해도 활성 신청 수가 정원을 넘지 않음
- 대기열 동시 등록 시 position 중복 없이 순서가 유지됨

## 미구현 / 제약사항

- 인증/인가, 알림, 외부 PG 연동은 구현하지 않았습니다.
- 취소 / 재신청 이력은 별도 테이블로 보존하지 않습니다.
- `confirm`과 `cancel`이 같은 enrollment에 동시에 들어오는 경합은 별도로 막지 않았습니다. 이번 구현에서는 PG webhook이 붙기 전의 단순 상태 전이로 두고, 핵심 동시성 검증은 정원 차감 / 취소 / 대기열 승급에 집중했습니다.
- 스키마 마이그레이션 도구는 도입하지 않았습니다.

## AI 활용 범위

Claude Code와 Codex를 보조 도구로 사용했습니다. 작업 흐름은 **"제가 결정 → AI가 정리/구현 보조 → 제가 테스트로 검증"** 순서를 유지했습니다.

- **직접 결정**: 레이어 구조, 상태 전이 정의(`PENDING` 좌석 점유 포함), 동시성 전략(`PESSIMISTIC_WRITE`)과 락 순서, 대기열 별도 테이블 분리, 취소 가능 기간 일 단위 해석. 
- **구현**: Controller/DTO/Exception은 AI로 빠르게 생성했고, 엔티티, 비즈니스 로직은 직접 작성했습니다.
- **디버깅**: 대기열 `(course_id, position)` 중복 사건은 직접 테스트로 발견하고 MySQL `REPEATABLE_READ` 스냅샷 문제로 원인 진단, "첫 DB 읽기를 `Course` 락 획득으로 옮기는" 해결책까지 직접 결정했습니다.
- **테스트**: 동시성 시나리오 6종은 직접 설계, Kotest/MockK/Testcontainers 반복 코드와 k6 스크립트 골격은 AI로 작성했습니다. 결과 해석은 직접 했습니다.
- **문서**: API 스펙 표 정리와 README 문장 다듬기에 활용했고, 설계 "왜"에 해당하는 문장은 직접 작성했습니다.

모든 AI 산출물은 단위/통합 테스트, ktlintCheck, 실제 API 호출로 검증한 뒤 채택했고, 이해하지 못한 코드는 반영하지 않았습니다.
