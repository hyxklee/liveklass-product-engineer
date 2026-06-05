package com.liveklass.domain.classmate.application.usecase.command

import com.liveklass.domain.classmate.application.dto.request.ClassmateCreateRequest
import com.liveklass.domain.classmate.application.dto.response.ClassmateResponse
import com.liveklass.domain.classmate.domain.entity.Classmate
import com.liveklass.domain.classmate.domain.repository.ClassmateRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CreateClassmateUseCase(
    private val classmateRepository: ClassmateRepository,
) {
    @Transactional
    fun execute(request: ClassmateCreateRequest): ClassmateResponse {
        val classmate = Classmate.create(request.name)
        val savedClassmate = classmateRepository.save(classmate)

        return ClassmateResponse(
            classmateId = savedClassmate.id,
            name = savedClassmate.name,
        )
    }
}
