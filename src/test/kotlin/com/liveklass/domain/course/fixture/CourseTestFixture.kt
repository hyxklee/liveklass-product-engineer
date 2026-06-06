package com.liveklass.domain.course.fixture

import com.liveklass.domain.course.application.dto.request.CourseCreateRequest
import com.liveklass.domain.course.domain.entity.Course
import java.time.LocalDateTime

object CourseTestFixture {
    fun createRequest(
        title: String = "Kotlin 마스터 클래스",
        description: String? = "Kotlin 기초부터 실전까지",
        price: Long = 49_000L,
        capacity: Int = 30,
        startAt: LocalDateTime = LocalDateTime.of(2026, 7, 1, 10, 0),
        endAt: LocalDateTime = LocalDateTime.of(2026, 8, 1, 10, 0),
    ): CourseCreateRequest =
        CourseCreateRequest(
            title = title,
            description = description,
            price = price,
            capacity = capacity,
            startAt = startAt,
            endAt = endAt,
        )

    fun createCourse(
        id: Long = 1L,
        title: String = "Kotlin 마스터 클래스",
        description: String? = "Kotlin 기초부터 실전까지",
        price: Long = 49_000L,
        creatorId: Long = 1L,
        capacity: Int = 30,
        startAt: LocalDateTime = LocalDateTime.of(2026, 7, 1, 10, 0),
        endAt: LocalDateTime = LocalDateTime.of(2026, 8, 1, 10, 0),
        open: Boolean = false,
    ): Course {
        val course =
            Course.create(
                title = title,
                description = description,
                price = price,
                creatorId = creatorId,
                capacity = capacity,
                startAt = startAt,
                endAt = endAt,
            )
        setId(course, id)
        if (open) {
            course.open()
        }
        return course
    }

    fun createUnsavedCourse(
        title: String = "Kotlin 마스터 클래스",
        description: String? = "Kotlin 기초부터 실전까지",
        price: Long = 49_000L,
        creatorId: Long = 1L,
        capacity: Int = 30,
        startAt: LocalDateTime = LocalDateTime.of(2026, 7, 1, 10, 0),
        endAt: LocalDateTime = LocalDateTime.of(2026, 8, 1, 10, 0),
        open: Boolean = false,
    ): Course {
        val course =
            Course.create(
                title = title,
                description = description,
                price = price,
                creatorId = creatorId,
                capacity = capacity,
                startAt = startAt,
                endAt = endAt,
            )
        if (open) {
            course.open()
        }
        return course
    }

    private fun setId(
        course: Course,
        id: Long,
    ) {
        val idField = Course::class.java.getDeclaredField("id")
        idField.isAccessible = true
        idField.set(course, id)
    }
}
