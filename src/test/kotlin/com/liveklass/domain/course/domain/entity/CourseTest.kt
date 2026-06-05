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
                    startDate = startAt,
                    endDate = endAt,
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
                Course.create(
                    title = " ",
                    description = "Kotlin 기초부터 실전까지",
                    price = 49_000L,
                    creatorId = 1L,
                    capacity = 30,
                    startDate = LocalDateTime.of(2026, 7, 1, 10, 0),
                    endDate = LocalDateTime.of(2026, 8, 1, 10, 0),
                )
            }
        }

        "크리에이터 ID는 양수여야 한다" {
            shouldThrow<IllegalArgumentException> {
                Course.create(
                    title = "Kotlin 마스터 클래스",
                    description = "Kotlin 기초부터 실전까지",
                    price = 49_000L,
                    creatorId = 0L,
                    capacity = 30,
                    startDate = LocalDateTime.of(2026, 7, 1, 10, 0),
                    endDate = LocalDateTime.of(2026, 8, 1, 10, 0),
                )
            }
        }

        "가격은 0보다 작을 수 없다" {
            shouldThrow<IllegalArgumentException> {
                Course.create(
                    title = "Kotlin 마스터 클래스",
                    description = "Kotlin 기초부터 실전까지",
                    price = -1L,
                    creatorId = 1L,
                    capacity = 30,
                    startDate = LocalDateTime.of(2026, 7, 1, 10, 0),
                    endDate = LocalDateTime.of(2026, 8, 1, 10, 0),
                )
            }
        }

        "정원은 0보다 커야 한다" {
            shouldThrow<IllegalArgumentException> {
                Course.create(
                    title = "Kotlin 마스터 클래스",
                    description = "Kotlin 기초부터 실전까지",
                    price = 49_000L,
                    creatorId = 1L,
                    capacity = 0,
                    startDate = LocalDateTime.of(2026, 7, 1, 10, 0),
                    endDate = LocalDateTime.of(2026, 8, 1, 10, 0),
                )
            }
        }

        "수강 시작일은 종료일보다 이후일 수 없다" {
            shouldThrow<IllegalArgumentException> {
                Course.create(
                    title = "Kotlin 마스터 클래스",
                    description = "Kotlin 기초부터 실전까지",
                    price = 49_000L,
                    creatorId = 1L,
                    capacity = 30,
                    startDate = LocalDateTime.of(2026, 8, 1, 10, 0),
                    endDate = LocalDateTime.of(2026, 7, 1, 10, 0),
                )
            }
        }
    })
