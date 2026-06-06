package com.liveklass.domain.course.domain.entity

import com.liveklass.domain.course.domain.enums.CourseStatus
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
import java.time.LocalDateTime

// TODO: Class로 도메인 명칭 수정
@Entity
@Table(
    name = "course",
    indexes = [
        Index(
            name = "idx_course_status_id",
            columnList = "status, course_id",
        ),
        Index(
            name = "idx_course_creator_status_id",
            columnList = "creator_id, status, course_id",
        ),
    ],
)
class Course private constructor(
    title: String,
    description: String? = null,
    price: Long,
    creatorId: Long,
    capacity: Int,
    status: CourseStatus,
    startAt: LocalDateTime,
    endAt: LocalDateTime,
) : BaseEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "course_id")
    var id: Long = 0L
        private set

    @Column(name = "title", nullable = false, length = 200)
    var title: String = title
        private set

    @Column(name = "description", columnDefinition = "TEXT", nullable = true)
    var description: String? = description
        private set

    @Column(name = "price", nullable = false)
    var price: Long = price
        private set

    /**
     * 크리에이터 정보
     * 의존성을 낮추기 위해 객체간 연관관계가 아닌 id 소유로 설정
     */
    @Column(name = "creator_id", nullable = false)
    var creatorId: Long = creatorId
        private set

    @Column(name = "capacity", nullable = false)
    var capacity: Int = capacity
        private set

    /**
     * 수강 인원
     */
    @Column(name = "enrolled_count", nullable = false)
    var enrolledCount: Int = 0
        private set

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    var status: CourseStatus = status
        private set

    /**
     * 수강 시작일
     */
    @Column(name = "start_at", nullable = false)
    var startAt: LocalDateTime = startAt
        private set

    /**
     * 수강 종료일
     */
    @Column(name = "end_at", nullable = false)
    var endAt: LocalDateTime = endAt
        private set

    fun open() {
        require(status == CourseStatus.DRAFT) { "DRAFT 상태에서만 모집을 시작할 수 있습니다." }
        this.status = CourseStatus.OPEN
    }

    fun close() {
        require(status == CourseStatus.OPEN) { "OPEN 상태에서만 모집을 마감할 수 있습니다." }
        this.status = CourseStatus.CLOSED
    }

    fun isOpen(): Boolean = status == CourseStatus.OPEN

    fun isFull(): Boolean = enrolledCount >= capacity

    fun enroll() {
        require(isOpen()) { "모집 중인 강의만 신청할 수 있습니다." }
        require(!isFull()) { "정원이 초과되었습니다." }
        this.enrolledCount += 1
    }

    fun cancelEnrollment() {
        require(enrolledCount > 0) { "취소할 수강 인원이 없습니다." }
        this.enrolledCount -= 1
    }

    fun validateOwner(creatorId: Long) {
        require(creatorId > 0) { "크리에이터 ID는 0보다 커야합니다." }
        require(this.creatorId == creatorId) { "강의 소유자만 접근할 수 있습니다." }
    }

    companion object {
        fun create(
            title: String,
            description: String? = null,
            price: Long,
            creatorId: Long,
            capacity: Int,
            startAt: LocalDateTime,
            endAt: LocalDateTime,
        ): Course {
            require(title.isNotBlank()) { "강의 제목은 비어 있을 수 없습니다." }
            require(creatorId > 0) { "크리에이터 ID는 0보다 커야합니다." }
            require(capacity > 0) { "정원은 0보다 커야합니다." }
            require(price >= 0) { "가격은 0보다 작을 수 없습니다." }
            require(!startAt.isAfter(endAt)) { "수강 시작일은 수강 종료일보다 이전이어야 합니다." }
            return Course(
                title = title,
                description = description,
                price = price,
                creatorId = creatorId,
                capacity = capacity,
                status = CourseStatus.DRAFT,
                startAt = startAt,
                endAt = endAt,
            )
        }
    }
}
