package com.liveklass.domain.classmate.domain.repository

interface ClassmateReader {
    fun existsById(id: Long): Boolean
}
