package com.liveklass.domain.enrollment.domain.entity

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EnrollmentTest :
    StringSpec({
        "수강신청을 생성하면 PENDING 상태와 대상 ID가 설정된다" {
            val enrollment =
                Enrollment.create(
                    courseId = 1L,
                    classmateId = 2L,
                )

            enrollment.courseId shouldBe 1L
            enrollment.classmateId shouldBe 2L
            enrollment.status shouldBe EnrollmentStatus.PENDING
            enrollment.confirmedAt shouldBe null
            enrollment.cancelledAt shouldBe null
        }

        "강의 ID는 양수여야 한다" {
            shouldThrow<IllegalArgumentException> {
                Enrollment.create(
                    courseId = 0L,
                    classmateId = 2L,
                )
            }
        }

        "클래스메이트 ID는 양수여야 한다" {
            shouldThrow<IllegalArgumentException> {
                Enrollment.create(
                    courseId = 1L,
                    classmateId = 0L,
                )
            }
        }
    })
