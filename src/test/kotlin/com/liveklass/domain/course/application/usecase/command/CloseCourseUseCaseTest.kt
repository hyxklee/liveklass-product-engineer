package com.liveklass.domain.course.application.usecase.command

import com.liveklass.domain.course.application.exception.CourseAccessDeniedException
import com.liveklass.domain.course.application.exception.CourseNotFoundException
import com.liveklass.domain.course.domain.enums.CourseStatus
import com.liveklass.domain.course.domain.repository.CourseRepository
import com.liveklass.domain.course.fixture.CourseTestFixture
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.util.Optional

class CloseCourseUseCaseTest :
    DescribeSpec({
        val courseRepository = mockk<CourseRepository>()
        val useCase = CloseCourseUseCase(courseRepository)

        describe("execute") {
            it("강의 소유자가 OPEN 상태의 강의 모집을 마감한다") {
                val course = CourseTestFixture.createCourse(id = 1L, creatorId = 10L, open = true)
                every { courseRepository.findById(1L) } returns Optional.of(course)

                val response = useCase.execute(courseId = 1L, creatorId = 10L)

                response.courseId shouldBe 1L
                response.status shouldBe CourseStatus.CLOSED
                course.status shouldBe CourseStatus.CLOSED
            }

            it("강의가 없으면 예외를 던진다") {
                every { courseRepository.findById(1L) } returns Optional.empty()

                shouldThrow<CourseNotFoundException> {
                    useCase.execute(courseId = 1L, creatorId = 10L)
                }
            }

            it("강의 소유자가 아니면 예외를 던진다") {
                val course = CourseTestFixture.createCourse(id = 1L, creatorId = 10L, open = true)
                every { courseRepository.findById(1L) } returns Optional.of(course)

                shouldThrow<CourseAccessDeniedException> {
                    useCase.execute(courseId = 1L, creatorId = 20L)
                }
            }
        }
    })
