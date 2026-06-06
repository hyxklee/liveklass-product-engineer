package com.liveklass.domain.enrollment.domain.entity

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.policy.EnrollmentCancellationPolicy
import com.liveklass.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.LocalDateTime

@Entity
@Table(
    name = "enrollment",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_enrollment_course_classmate",
            columnNames = ["course_id", "classmate_id"],
        ),
    ],
    indexes = [
        Index(
            name = "idx_enrollment_classmate_status_id",
            columnList = "classmate_id, status, enrollment_id",
        ),
        Index(
            name = "idx_enrollment_course_status_id",
            columnList = "course_id, status, enrollment_id",
        ),
    ],
)
class Enrollment private constructor(
    courseId: Long,
    classmateId: Long,
    status: EnrollmentStatus,
) : BaseEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "enrollment_id")
    var id: Long = 0L
        private set

    @Column(name = "course_id", nullable = false)
    var courseId: Long = courseId
        private set

    @Column(name = "classmate_id", nullable = false)
    var classmateId: Long = classmateId
        private set

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    var status: EnrollmentStatus = status
        private set

    @Column(name = "confirmed_at")
    var confirmedAt: LocalDateTime? = null
        private set

    @Column(name = "cancelled_at")
    var cancelledAt: LocalDateTime? = null
        private set

    fun isPending(): Boolean = status == EnrollmentStatus.PENDING

    fun isCancelled(): Boolean = status == EnrollmentStatus.CANCELLED

    fun isCancellable(now: LocalDateTime): Boolean =
        EnrollmentCancellationPolicy.isCancellable(status, confirmedAt, now)

    fun validateOwner(classmateId: Long) {
        require(classmateId > 0) { "클래스메이트 ID는 0보다 커야합니다." }
        require(this.classmateId == classmateId) { "수강신청 소유자만 접근할 수 있습니다." }
    }

    fun confirm(now: LocalDateTime) {
        require(isPending()) { "결제 대기 상태만 확정할 수 있습니다." }
        this.status = EnrollmentStatus.CONFIRMED
        this.confirmedAt = now
    }

    fun cancel(now: LocalDateTime) {
        require(EnrollmentCancellationPolicy.isCancellable(status, confirmedAt, now)) {
            "현재 상태에서 취소할 수 없습니다."
        }
        this.status = EnrollmentStatus.CANCELLED
        this.cancelledAt = now
    }

    fun reEnroll() {
        require(status == EnrollmentStatus.CANCELLED) { "취소된 신청만 재신청할 수 있습니다." }
        this.status = EnrollmentStatus.PENDING
        this.confirmedAt = null
        this.cancelledAt = null
    }

    companion object {
        fun create(
            courseId: Long,
            classmateId: Long,
        ): Enrollment {
            require(courseId > 0) { "강의 ID는 0보다 커야합니다." }
            require(classmateId > 0) { "클래스메이트 ID는 0보다 커야합니다." }
            return Enrollment(
                courseId = courseId,
                classmateId = classmateId,
                status = EnrollmentStatus.PENDING,
            )
        }
    }
}
