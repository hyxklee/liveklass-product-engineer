package com.liveklass.domain.enrollment.domain.entity

import com.liveklass.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint

@Entity
@Table(
    name = "waitlist",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_waitlist_course_classmate",
            columnNames = ["course_id", "classmate_id"],
        ),
        UniqueConstraint(
            name = "uk_waitlist_course_position",
            columnNames = ["course_id", "position"],
        ),
    ],
)
class Waitlist private constructor(
    courseId: Long,
    classmateId: Long,
    position: Long,
) : BaseEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "waitlist_id")
    var id: Long = 0L
        private set

    @Column(name = "course_id", nullable = false)
    var courseId: Long = courseId
        private set

    @Column(name = "classmate_id", nullable = false)
    var classmateId: Long = classmateId
        private set

    @Column(name = "position", nullable = false)
    var position: Long = position
        private set

    fun validateOwner(classmateId: Long) {
        require(classmateId > 0) { "클래스메이트 ID는 0보다 커야합니다." }
        require(this.classmateId == classmateId) { "소유주만 접근할 수 있습니다." }
    }

    companion object {
        fun create(
            courseId: Long,
            classmateId: Long,
            position: Long,
        ): Waitlist {
            require(courseId > 0) { "강의 ID는 0보다 커야합니다." }
            require(classmateId > 0) { "클래스메이트 ID는 0보다 커야합니다." }
            require(position > 0) { "position은 0보다 커야합니다." }
            return Waitlist(courseId, classmateId, position)
        }
    }
}
