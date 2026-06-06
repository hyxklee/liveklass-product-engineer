package com.liveklass.domain.classmate.domain.repository

import com.liveklass.domain.classmate.domain.entity.Classmate
import org.springframework.data.jpa.repository.JpaRepository

interface ClassmateRepository :
    JpaRepository<Classmate, Long>,
    ClassmateReader
