package com.liveklass.domain.enrollment.domain.repository

import com.liveklass.TestcontainersConfiguration
import com.liveklass.domain.enrollment.fixture.EnrollmentTestFixture
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException

@Import(TestcontainersConfiguration::class)
@DataJpaTest
class EnrollmentRepositoryTest(
    private val enrollmentRepository: EnrollmentRepository,
) : DescribeSpec({
        beforeTest {
            enrollmentRepository.deleteAll()
        }

        describe("수강신청 저장") {
            it("중복 저장시 유니크 제약조건에 의해 예외가 발생한다.") {
                val enrollment1 = EnrollmentTestFixture.createEnrollment()
                val enrollment2 = EnrollmentTestFixture.createEnrollment()

                enrollmentRepository.save(enrollment1)

                shouldThrow<DataIntegrityViolationException> {
                    enrollmentRepository.save(enrollment2)
                }
            }
        }
    })
