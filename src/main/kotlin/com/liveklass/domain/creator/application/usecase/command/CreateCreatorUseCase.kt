package com.liveklass.domain.creator.application.usecase.command

import com.liveklass.domain.creator.application.dto.request.CreatorCreateRequest
import com.liveklass.domain.creator.application.dto.response.CreatorResponse
import com.liveklass.domain.creator.domain.entity.Creator
import com.liveklass.domain.creator.domain.repository.CreatorRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CreateCreatorUseCase(
    private val creatorRepository: CreatorRepository,
) {
    @Transactional
    fun execute(request: CreatorCreateRequest): CreatorResponse {
        val creator = Creator.create(request.name)
        val savedCreator = creatorRepository.save(creator)

        return CreatorResponse(
            creatorId = savedCreator.id,
            name = savedCreator.name,
        )
    }
}
