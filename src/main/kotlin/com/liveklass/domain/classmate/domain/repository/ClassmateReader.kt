package com.liveklass.domain.classmate.domain.repository

import com.liveklass.domain.classmate.domain.entity.Classmate

interface ClassmateReader {
    fun existsById(id: Long): Boolean

    fun findAllById(ids: Iterable<Long>): Iterable<Classmate>
}
