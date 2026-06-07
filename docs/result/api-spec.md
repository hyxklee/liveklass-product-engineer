# API 구현 명세

## Summary

| Domain | Method | Path | Description |
|---|---|---|---|
| Creator | `POST` | `/creators` | 크리에이터 등록 |
| Classmate | `POST` | `/classmates` | 클래스메이트 등록 |
| Course | `POST` | `/courses` | 강의 등록 |
| Course | `GET` | `/courses` | 강의 목록 조회 |
| Course | `GET` | `/courses/{courseId}` | 강의 상세 조회 |
| Course | `PATCH` | `/courses/{courseId}/open` | 강의 모집 시작 |
| Course | `PATCH` | `/courses/{courseId}/close` | 강의 모집 마감 |
| Course | `GET` | `/courses/{courseId}/enrollments` | 강의별 수강생 목록 조회 |
| Course | `GET` | `/courses/{courseId}/waitlists` | 강의별 대기열 목록 조회 |
| Enrollment | `POST` | `/enrollments` | 수강 신청 (만석 시 대기열 등록) |
| Enrollment | `PATCH` | `/enrollments/{enrollmentId}/confirm` | 결제 확정 |
| Enrollment | `PATCH` | `/enrollments/{enrollmentId}/cancel` | 수강 취소 |
| Enrollment | `GET` | `/enrollments` | 내 수강신청 목록 조회 |
| Waitlist | `GET` | `/waitlists` | 내 대기열 목록 조회 |
| Waitlist | `DELETE` | `/waitlists/{waitlistId}` | 대기열 이탈 |

## Common

### Response Wrapper

모든 응답은 `CommonResponse<T>` 형태를 사용한다.

```json
{
  "code": 10100,
  "message": "응답 메시지",
  "data": {}
}
```

오류 응답의 `data`는 `null`이다.

```json
{
  "code": 20201,
  "message": "정원이 초과되었습니다.",
  "data": null
}
```

### Page Response

목록 조회의 `data`는 `PageResponse<T>` 형태다.

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

### Enums

| Enum | Values |
|---|---|
| `CourseStatus` | `DRAFT`, `OPEN`, `CLOSED` |
| `EnrollmentStatus` | `PENDING`, `CONFIRMED`, `CANCELLED` |

### Identity Parameters

행위 주체 식별자는 query parameter로 받는다.

| Parameter | Used by |
|---|---|
| `creatorId` | 강의 생성, 강의 OPEN/CLOSE, 강의별 수강생 목록 조회, 강의별 대기열 목록 조회 |
| `classmateId` | 수강 신청, 결제 확정, 수강 취소, 내 수강신청 목록 조회, 내 대기열 목록 조회, 대기열 이탈 |

Path/query ID 파라미터는 양수만 허용한다.

## Creator

### `POST /creators`

크리에이터를 등록한다.

Request

```json
{
  "name": "김크리에이터"
}
```

Validation

| Field | Rule |
|---|---|
| `name` | not blank, max 100 |

Response `201 Created`

```json
{
  "code": 10400,
  "message": "크리에이터가 등록되었습니다.",
  "data": {
    "creatorId": 1,
    "name": "김크리에이터"
  }
}
```

## Classmate

### `POST /classmates`

클래스메이트를 등록한다.

Request

```json
{
  "name": "김수강"
}
```

Validation

| Field | Rule |
|---|---|
| `name` | not blank |

Response `201 Created`

```json
{
  "code": 10300,
  "message": "클래스메이트가 등록되었습니다.",
  "data": {
    "classmateId": 1,
    "name": "김수강"
  }
}
```

## Course

### `POST /courses`

강의를 등록한다. 생성 직후 상태는 `DRAFT`다.

Query

| Name | Required | Description |
|---|---|---|
| `creatorId` | Y | 강의를 등록하는 크리에이터 ID |

Request

```json
{
  "title": "Kotlin 마스터 클래스",
  "description": "Kotlin 기초부터 실전까지",
  "price": 49000,
  "capacity": 30,
  "startAt": "2026-07-01T10:00:00",
  "endAt": "2026-08-31T10:00:00"
}
```

Validation

| Field | Rule |
|---|---|
| `title` | not blank, max 200 |
| `description` | nullable, max 5000 |
| `price` | positive or zero |
| `capacity` | min 1 |
| `startAt` | `LocalDateTime` |
| `endAt` | `LocalDateTime`, 도메인에서 `startAt <= endAt` 검증 |

Response `201 Created`

```json
{
  "code": 10100,
  "message": "강의가 등록되었습니다.",
  "data": {
    "courseId": 10
  }
}
```

### `GET /courses`

강의 목록을 조회한다.

Query

| Name | Required | Description |
|---|---|---|
| `status` | N | `DRAFT`, `OPEN`, `CLOSED` |
| `page` | N | Spring `Pageable` query parameter |
| `size` | N | 기본값 20 |
| `sort` | N | 기본값 `id,DESC` |

Response `200 OK`

```json
{
  "code": 10103,
  "message": "강의 목록을 조회했습니다.",
  "data": {
    "content": [
      {
        "courseId": 10,
        "creatorId": 1,
        "title": "Kotlin 마스터 클래스",
        "price": 49000,
        "capacity": 30,
        "status": "OPEN",
        "startAt": "2026-07-01T10:00:00",
        "endAt": "2026-08-31T10:00:00"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

### `GET /courses/{courseId}`

강의 상세를 조회한다.

Path

| Name | Description |
|---|---|
| `courseId` | 강의 ID |

Response `200 OK`

```json
{
  "code": 10104,
  "message": "강의 상세를 조회했습니다.",
  "data": {
    "courseId": 10,
    "creatorId": 1,
    "title": "Kotlin 마스터 클래스",
    "description": "Kotlin 기초부터 실전까지",
    "price": 49000,
    "capacity": 30,
    "enrolledCount": 12,
    "status": "OPEN",
    "startAt": "2026-07-01T10:00:00",
    "endAt": "2026-08-31T10:00:00"
  }
}
```

### `PATCH /courses/{courseId}/open`

강의 모집을 시작한다. `DRAFT` 상태에서만 가능하다.

Path

| Name | Description |
|---|---|
| `courseId` | 강의 ID |

Query

| Name | Required | Description |
|---|---|---|
| `creatorId` | Y | 강의 소유자 검증용 크리에이터 ID |

Response `200 OK`

```json
{
  "code": 10101,
  "message": "강의 모집이 시작되었습니다.",
  "data": {
    "courseId": 10,
    "status": "OPEN"
  }
}
```

### `PATCH /courses/{courseId}/close`

강의 모집을 마감한다. `OPEN` 상태에서만 가능하다.

Path

| Name | Description |
|---|---|
| `courseId` | 강의 ID |

Query

| Name | Required | Description |
|---|---|---|
| `creatorId` | Y | 강의 소유자 검증용 크리에이터 ID |

Response `200 OK`

```json
{
  "code": 10102,
  "message": "강의 모집이 마감되었습니다.",
  "data": {
    "courseId": 10,
    "status": "CLOSED"
  }
}
```

### `GET /courses/{courseId}/enrollments`

강의별 수강생 목록을 조회한다. 강의 소유자만 조회할 수 있다.

Path

| Name | Description |
|---|---|
| `courseId` | 강의 ID |

Query

| Name | Required | Description |
|---|---|---|
| `creatorId` | Y | 강의 소유자 검증용 크리에이터 ID |
| `status` | N | `PENDING`, `CONFIRMED`, `CANCELLED` |
| `page` | N | Spring `Pageable` query parameter |
| `size` | N | 기본값 20 |
| `sort` | N | 기본값 `id,DESC` |

Response `200 OK`

```json
{
  "code": 10105,
  "message": "강의별 수강생 목록을 조회했습니다.",
  "data": {
    "content": [
      {
        "enrollmentId": 100,
        "courseId": 10,
        "classmateId": 3,
        "classmateName": "김수강",
        "enrollmentStatus": "PENDING"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

### `GET /courses/{courseId}/waitlists`

강의별 대기열 목록을 조회한다. 강의 소유자만 조회할 수 있다.

Path

| Name | Description |
|---|---|
| `courseId` | 강의 ID |

Query

| Name | Required | Description |
|---|---|---|
| `creatorId` | Y | 강의 소유자 검증용 크리에이터 ID |
| `page` | N | Spring `Pageable` query parameter |
| `size` | N | 기본값 20 |
| `sort` | N | 기본값 `position,ASC` |

Response `200 OK`

```json
{
  "code": 10106,
  "message": "강의별 대기열 목록을 조회했습니다.",
  "data": {
    "content": [
      {
        "waitlistId": 200,
        "courseId": 10,
        "classmateId": 5,
        "classmateName": "김대기",
        "position": 1
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

## Enrollment

### `POST /enrollments`

수강 신청을 접수한다. 정원에 여유가 있으면 `Enrolled`, 만석이면 `Waitlisted` 응답을 반환한다.

Query

| Name | Required | Description |
|---|---|---|
| `classmateId` | Y | 신청하는 클래스메이트 ID |

Request

```json
{
  "courseId": 10
}
```

Validation

| Field | Rule |
|---|---|
| `courseId` | positive |

Response `201 Created` — 수강 등록 성공

```json
{
  "code": 10200,
  "message": "수강신청이 접수되었습니다.",
  "data": {
    "enrollmentId": 100,
    "courseId": 10,
    "classmateId": 3,
    "status": "PENDING",
    "confirmedAt": null,
    "cancelledAt": null
  }
}
```

Response `201 Created` — 만석으로 대기열 등록

```json
{
  "code": 10204,
  "message": "대기열에 등록되었습니다.",
  "data": {
    "waitlistId": 200,
    "courseId": 10,
    "classmateId": 3,
    "position": 1
  }
}
```

### `PATCH /enrollments/{enrollmentId}/confirm`

결제를 확정한다. `PENDING` 상태에서만 가능하다.

Path

| Name | Description |
|---|---|
| `enrollmentId` | 수강신청 ID |

Query

| Name | Required | Description |
|---|---|---|
| `classmateId` | Y | 수강신청 소유자 검증용 클래스메이트 ID |

Response `200 OK`

```json
{
  "code": 10201,
  "message": "결제가 확정되었습니다.",
  "data": {
    "enrollmentId": 100,
    "courseId": 10,
    "classmateId": 3,
    "status": "CONFIRMED",
    "confirmedAt": "2026-07-01T10:00:00",
    "cancelledAt": null
  }
}
```

### `PATCH /enrollments/{enrollmentId}/cancel`

수강 신청을 취소한다.

취소 가능 규칙:

- `PENDING`: 취소 가능
- `CONFIRMED`: 확정일로부터 7일째 되는 날 23:59:59.999999999까지 취소 가능
- `CANCELLED`: 취소 불가

Path

| Name | Description |
|---|---|
| `enrollmentId` | 수강신청 ID |

Query

| Name | Required | Description |
|---|---|---|
| `classmateId` | Y | 수강신청 소유자 검증용 클래스메이트 ID |

Response `200 OK`

```json
{
  "code": 10202,
  "message": "수강신청이 취소되었습니다.",
  "data": {
    "enrollmentId": 100,
    "courseId": 10,
    "classmateId": 3,
    "status": "CANCELLED",
    "confirmedAt": "2026-07-01T10:00:00",
    "cancelledAt": "2026-07-02T10:00:00"
  }
}
```

### `GET /enrollments`

내 수강신청 목록을 조회한다.

Query

| Name | Required | Description |
|---|---|---|
| `classmateId` | Y | 조회하는 클래스메이트 ID |
| `page` | N | Spring `Pageable` query parameter |
| `size` | N | 기본값 20 |
| `sort` | N | 기본값 `id,DESC` |

Response `200 OK`

```json
{
  "code": 10203,
  "message": "수강신청 목록을 조회했습니다.",
  "data": {
    "content": [
      {
        "enrollmentId": 100,
        "courseId": 10,
        "classmateId": 3,
        "status": "CONFIRMED",
        "confirmedAt": "2026-07-01T10:00:00",
        "cancelledAt": null
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

## Waitlist

### `GET /waitlists`

내 대기열 목록을 조회한다.

Query

| Name | Required | Description |
|---|---|---|
| `classmateId` | Y | 조회하는 클래스메이트 ID |
| `page` | N | Spring `Pageable` query parameter |
| `size` | N | 기본값 20 |
| `sort` | N | 기본값 `id,DESC` |

Response `200 OK`

```json
{
  "code": 10205,
  "message": "대기열 목록을 조회했습니다.",
  "data": {
    "content": [
      {
        "waitlistId": 200,
        "courseId": 10,
        "classmateId": 3,
        "position": 1
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

### `DELETE /waitlists/{waitlistId}`

대기열에서 이탈한다.

Path

| Name | Description |
|---|---|
| `waitlistId` | 대기열 ID |

Query

| Name | Required | Description |
|---|---|---|
| `classmateId` | Y | 대기열 소유자 검증용 클래스메이트 ID |

Response `200 OK`

```json
{
  "code": 10206,
  "message": "대기열에서 이탈했습니다.",
  "data": null
}
```

## Response Codes

### Success

| Code | HTTP | Message |
|---:|---|---|
| `10100` | `201 Created` | 강의가 등록되었습니다. |
| `10101` | `200 OK` | 강의 모집이 시작되었습니다. |
| `10102` | `200 OK` | 강의 모집이 마감되었습니다. |
| `10103` | `200 OK` | 강의 목록을 조회했습니다. |
| `10104` | `200 OK` | 강의 상세를 조회했습니다. |
| `10105` | `200 OK` | 강의별 수강생 목록을 조회했습니다. |
| `10106` | `200 OK` | 강의별 대기열 목록을 조회했습니다. |
| `10200` | `201 Created` | 수강신청이 접수되었습니다. |
| `10201` | `200 OK` | 결제가 확정되었습니다. |
| `10202` | `200 OK` | 수강신청이 취소되었습니다. |
| `10203` | `200 OK` | 수강신청 목록을 조회했습니다. |
| `10204` | `201 Created` | 대기열에 등록되었습니다. |
| `10205` | `200 OK` | 대기열 목록을 조회했습니다. |
| `10206` | `200 OK` | 대기열에서 이탈했습니다. |
| `10300` | `201 Created` | 클래스메이트가 등록되었습니다. |
| `10400` | `201 Created` | 크리에이터가 등록되었습니다. |

### Error

| Code | HTTP | Message |
|---:|---|---|
| `20000` | `400 Bad Request` | 잘못된 요청 |
| `20001` | `403 Forbidden` | 권한 없음 |
| `20002` | `404 Not Found` | 리소스 없음 |
| `20100` | `404 Not Found` | 강의를 찾을 수 없습니다. |
| `20101` | `409 Conflict` | 현재 상태에서 요청한 작업을 수행할 수 없습니다. |
| `20102` | `403 Forbidden` | 해당 강의에 대한 권한이 없습니다. |
| `20103` | `404 Not Found` | 크리에이터를 찾을 수 없습니다. |
| `20200` | `404 Not Found` | 수강신청을 찾을 수 없습니다. |
| `20201` | `409 Conflict` | 정원이 초과되었습니다. |
| `20202` | `409 Conflict` | 이미 활성화된 수강신청이 존재합니다. |
| `20203` | `409 Conflict` | 취소 가능 기간이 지났습니다. |
| `20204` | `409 Conflict` | 현재 상태에서 요청한 작업을 수행할 수 없습니다. |
| `20205` | `403 Forbidden` | 해당 수강신청에 대한 권한이 없습니다. |
| `20206` | `404 Not Found` | 클래스메이트를 찾을 수 없습니다. |
| `20207` | `404 Not Found` | 강의를 찾을 수 없습니다. |
| `20208` | `404 Not Found` | 대기열을 찾을 수 없습니다. |
| `20209` | `403 Forbidden` | 해당 대기열에 대한 권한이 없습니다. |
| `50000` | `500 Internal Server Error` | 서버 오류 |
| `50001` | `503 Service Unavailable` | 잠시 후 다시 시도 |
