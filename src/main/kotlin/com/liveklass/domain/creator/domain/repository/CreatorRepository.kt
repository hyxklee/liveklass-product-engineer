package com.liveklass.domain.creator.domain.repository

import com.liveklass.domain.creator.domain.entity.Creator
import org.springframework.data.jpa.repository.JpaRepository

interface CreatorRepository :
    JpaRepository<Creator, Long>,
    CreatorReader
