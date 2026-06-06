package com.liveklass.domain.course.application.usecase.command

import com.liveklass.domain.course.application.exception.CourseCreatorNotFoundException
import com.liveklass.domain.course.domain.repository.CourseRepository
import com.liveklass.domain.course.fixture.CourseTestFixture
import com.liveklass.domain.creator.domain.repository.CreatorReader
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class CreateCourseUseCaseTest :
    DescribeSpec({
        val courseRepository = mockk<CourseRepository>()
        val creatorReader = mockk<CreatorReader>()
        val useCase = CreateCourseUseCase(courseRepository, creatorReader)

        beforeTest {
            clearMocks(courseRepository, creatorReader)
        }

        describe("execute") {
            it("크리에이터가 존재하지 않으면 예외를 던진다") {
                val creatorId = 999L
                val request = CourseTestFixture.createRequest()
                every { creatorReader.existsById(creatorId) } returns false

                shouldThrow<CourseCreatorNotFoundException> {
                    useCase.execute(creatorId, request)
                }

                verify(exactly = 1) { creatorReader.existsById(creatorId) }
                verify(exactly = 0) { courseRepository.save(any()) }
            }
        }
    })
