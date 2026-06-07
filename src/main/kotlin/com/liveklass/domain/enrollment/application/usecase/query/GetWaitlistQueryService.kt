package com.liveklass.domain.enrollment.application.usecase.query

import com.liveklass.domain.enrollment.application.dto.response.WaitlistResponse
import com.liveklass.domain.enrollment.domain.entity.Waitlist
import com.liveklass.domain.enrollment.domain.port.WaitlistPort
import com.liveklass.global.common.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class GetWaitlistQueryService(
    private val waitlistPort: WaitlistPort,
) {
    fun getMyWaitlists(
        classmateId: Long,
        pageable: Pageable,
    ): PageResponse<WaitlistResponse> {
        val waitlists = waitlistPort.findByClassmate(classmateId, pageable)

        return PageResponse.from(waitlists) { it.toResponse() }
    }

    private fun Waitlist.toResponse(): WaitlistResponse =
        WaitlistResponse(
            waitlistId = id,
            courseId = courseId,
            classmateId = classmateId,
            position = position,
        )
}
