package com.liveklass.domain.enrollment.domain.entity

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "enrollment")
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
