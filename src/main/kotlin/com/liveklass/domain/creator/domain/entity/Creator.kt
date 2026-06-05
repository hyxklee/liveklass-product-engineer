package com.liveklass.domain.creator.domain.entity

import com.liveklass.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "creator")
class Creator private constructor(
    name: String,
) : BaseEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "creator_id")
    var id: Long = 0L
        private set

    @Column(name = "name", nullable = false, length = 100)
    var name: String = name
        private set

    companion object {
        fun create(name: String): Creator {
            require(name.isNotBlank()) { "크리에이터 이름은 비어 있을 수 없습니다." }
            return Creator(name)
        }
    }
}
