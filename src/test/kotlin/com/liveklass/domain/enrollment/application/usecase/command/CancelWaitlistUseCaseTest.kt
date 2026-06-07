package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.enrollment.application.exception.WaitlistAccessDeniedException
import com.liveklass.domain.enrollment.application.exception.WaitlistNotFoundException
import com.liveklass.domain.enrollment.domain.entity.Waitlist
import com.liveklass.domain.enrollment.domain.port.WaitlistPort
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class CancelWaitlistUseCaseTest :
    DescribeSpec({
        val waitlistPort = mockk<WaitlistPort>(relaxed = true)
        val useCase = CancelWaitlistUseCase(waitlistPort)

        val waitlistId = 10L
        val courseId = 1L
        val classmateId = 2L

        beforeTest {
            clearMocks(waitlistPort)
        }

        describe("execute") {
            it("대기열이 존재하지 않으면 예외를 던진다") {
                every { waitlistPort.findByIdWithLock(waitlistId) } returns null

                shouldThrow<WaitlistNotFoundException> {
                    useCase.execute(waitlistId, classmateId)
                }

                verify(exactly = 0) { waitlistPort.remove(any()) }
            }

            it("소유자가 아니면 예외를 던진다") {
                val waiter = createWaitlist(waitlistId, courseId, classmateId)
                every { waitlistPort.findByIdWithLock(waitlistId) } returns waiter

                shouldThrow<WaitlistAccessDeniedException> {
                    useCase.execute(waitlistId, classmateId = 999L)
                }

                verify(exactly = 0) { waitlistPort.remove(any()) }
            }

            it("대기열 소유자가 취소하면 해당 대기열을 삭제한다") {
                val waiter = createWaitlist(waitlistId, courseId, classmateId)
                every { waitlistPort.findByIdWithLock(waitlistId) } returns waiter

                useCase.execute(waitlistId, classmateId)

                verify(exactly = 1) { waitlistPort.remove(waitlistId) }
            }
        }
    }) {
    private companion object {
        fun createWaitlist(
            waitlistId: Long,
            courseId: Long,
            classmateId: Long,
            position: Long = 1L,
        ): Waitlist =
            Waitlist
                .create(courseId = courseId, classmateId = classmateId, position = position)
                .also { setId(it, waitlistId) }

        private fun setId(
            waitlist: Waitlist,
            id: Long,
        ) {
            val idField = Waitlist::class.java.getDeclaredField("id")
            idField.isAccessible = true
            idField.set(waitlist, id)
        }
    }
}
