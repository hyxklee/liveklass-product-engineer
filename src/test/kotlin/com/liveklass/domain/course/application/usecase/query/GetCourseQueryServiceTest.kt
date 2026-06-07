package com.liveklass.domain.course.application.usecase.query

import com.liveklass.domain.classmate.domain.repository.ClassmateReader
import com.liveklass.domain.course.application.exception.CourseNotFoundException
import com.liveklass.domain.course.domain.enums.CourseStatus
import com.liveklass.domain.course.domain.repository.CourseRepository
import com.liveklass.domain.enrollment.domain.repository.EnrollmentReader
import com.liveklass.domain.enrollment.domain.repository.WaitlistReader
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import java.util.Optional

class GetCourseQueryServiceTest :
    DescribeSpec({
        val courseRepository = mockk<CourseRepository>()
        val classmateReader = mockk<ClassmateReader>()
        val enrollmentReader = mockk<EnrollmentReader>()
        val waitlistReader = mockk<WaitlistReader>(relaxed = true)
        val queryService =
            GetCourseQueryService(courseRepository, classmateReader, enrollmentReader, waitlistReader)

        beforeTest {
            clearMocks(courseRepository, classmateReader, enrollmentReader, waitlistReader)
        }

        describe("getDetail") {
            it("강의가 없으면 예외를 던진다") {
                every { courseRepository.findById(1L) } returns Optional.empty()

                shouldThrow<CourseNotFoundException> {
                    queryService.getDetail(courseId = 1L)
                }
            }
        }

        describe("getCourses") {
            it("상태가 주어지면 findAllByStatus를 호출한다") {
                val pageable = PageRequest.of(0, 20)
                every {
                    courseRepository.findAllByStatus(CourseStatus.OPEN, pageable)
                } returns Page.empty(pageable)

                queryService.getCourses(status = CourseStatus.OPEN, pageable = pageable)

                verify(exactly = 1) { courseRepository.findAllByStatus(CourseStatus.OPEN, pageable) }
                verify(exactly = 0) { courseRepository.findAll(pageable) }
            }

            it("상태가 없으면 findAll을 호출한다") {
                val pageable = PageRequest.of(0, 20)
                every { courseRepository.findAll(pageable) } returns Page.empty(pageable)

                queryService.getCourses(status = null, pageable = pageable)

                verify(exactly = 1) { courseRepository.findAll(pageable) }
                verify(exactly = 0) { courseRepository.findAllByStatus(any(), any()) }
            }
        }
    })
