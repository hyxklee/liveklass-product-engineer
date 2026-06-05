package com.liveklass.domain.course.domain.entity

import com.liveklass.domain.course.domain.enums.CourseStatus
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDateTime

class CourseTest :
    StringSpec({
        "강의를 생성하면 DRAFT 상태와 초기 수강 인원 0명이 설정된다" {
            val startAt = LocalDateTime.of(2026, 7, 1, 10, 0)
            val endAt = LocalDateTime.of(2026, 8, 1, 10, 0)

            val course =
                Course.create(
                    title = "Kotlin 마스터 클래스",
                    description = "Kotlin 기초부터 실전까지",
                    price = 49_000L,
                    creatorId = 1L,
                    capacity = 30,
                    startAt = startAt,
                    endAt = endAt,
                )

            course.title shouldBe "Kotlin 마스터 클래스"
            course.description shouldBe "Kotlin 기초부터 실전까지"
            course.price shouldBe 49_000L
            course.creatorId shouldBe 1L
            course.capacity shouldBe 30
            course.enrolledCount shouldBe 0
            course.status shouldBe CourseStatus.DRAFT
            course.startAt shouldBe startAt
            course.endAt shouldBe endAt
        }

        "강의 제목은 비어 있을 수 없다" {
            shouldThrow<IllegalArgumentException> {
                createCourse(
                    title = " ",
                )
            }
        }

        "크리에이터 ID는 양수여야 한다" {
            shouldThrow<IllegalArgumentException> {
                createCourse(
                    creatorId = 0L,
                )
            }
        }

        "가격은 0보다 작을 수 없다" {
            shouldThrow<IllegalArgumentException> {
                createCourse(
                    price = -1L,
                )
            }
        }

        "정원은 0보다 커야 한다" {
            shouldThrow<IllegalArgumentException> {
                createCourse(
                    capacity = 0,
                )
            }
        }

        "수강 시작일은 종료일보다 이후일 수 없다" {
            shouldThrow<IllegalArgumentException> {
                createCourse(
                    startAt = LocalDateTime.of(2026, 8, 1, 10, 0),
                    endAt = LocalDateTime.of(2026, 7, 1, 10, 0),
                )
            }
        }

        "DRAFT 상태 강의는 모집을 시작할 수 있다" {
            val course =
                createCourse()

            course.open()

            course.status shouldBe CourseStatus.OPEN
        }

        "DRAFT 상태가 아닌 강의는 모집을 시작할 수 없다" {
            val course =
                createCourse()
            course.open()

            shouldThrow<IllegalArgumentException> {
                course.open()
            }
        }

        "OPEN 상태 강의는 모집을 마감할 수 있다" {
            val course =
                createCourse()
            course.open()

            course.close()

            course.status shouldBe CourseStatus.CLOSED
        }

        "OPEN 상태가 아닌 강의는 모집을 마감할 수 없다" {
            val course =
                createCourse()

            shouldThrow<IllegalArgumentException> {
                course.close()
            }
        }

        "모집 중인 강의에 신청하면 현재 수강 인원이 1명 증가한다" {
            val course =
                createCourse()
            course.open()

            course.enroll()

            course.enrolledCount shouldBe 1
        }

        "모집 중이 아닌 강의에는 신청할 수 없다" {
            val course =
                createCourse()

            shouldThrow<IllegalArgumentException> {
                course.enroll()
            }
        }

        "정원이 가득 찬 강의에는 신청할 수 없다" {
            val course =
                createCourse(
                    capacity = 1,
                )
            course.open()
            course.enroll()

            shouldThrow<IllegalArgumentException> {
                course.enroll()
            }
        }

        "수강 신청을 취소하면 현재 수강 인원이 1명 감소한다" {
            val course =
                createCourse()
            course.open()
            course.enroll()

            course.cancelEnrollment()

            course.enrolledCount shouldBe 0
        }

        "현재 수강 인원이 0명이면 수강 신청을 취소할 수 없다" {
            val course =
                createCourse()

            shouldThrow<IllegalArgumentException> {
                course.cancelEnrollment()
            }
        }

        "강의 소유자 ID가 일치하면 검증에 성공한다" {
            val course =
                createCourse()

            course.validateOwner(1L)
        }

        "강의 소유자 ID가 일치하지 않으면 검증에 실패한다" {
            val course =
                createCourse()

            shouldThrow<IllegalArgumentException> {
                course.validateOwner(2L)
            }
        }

        "검증 대상 크리에이터 ID는 양수여야 한다" {
            val course =
                createCourse()

            shouldThrow<IllegalArgumentException> {
                course.validateOwner(0L)
            }
        }
    })

private fun createCourse(
    title: String = "Kotlin 마스터 클래스",
    description: String = "Kotlin 기초부터 실전까지",
    price: Long = 49_000L,
    creatorId: Long = 1L,
    capacity: Int = 30,
    startAt: LocalDateTime = LocalDateTime.of(2026, 7, 1, 10, 0),
    endAt: LocalDateTime = LocalDateTime.of(2026, 8, 1, 10, 0),
): Course =
    Course.create(
        title = title,
        description = description,
        price = price,
        creatorId = creatorId,
        capacity = capacity,
        startAt = startAt,
        endAt = endAt,
    )
