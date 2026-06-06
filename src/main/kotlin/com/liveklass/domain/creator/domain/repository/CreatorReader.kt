package com.liveklass.domain.creator.domain.repository

interface CreatorReader {
    fun existsById(id: Long): Boolean
}
