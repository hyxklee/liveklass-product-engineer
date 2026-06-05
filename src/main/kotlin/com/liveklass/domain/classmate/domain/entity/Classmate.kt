package com.liveklass.domain.classmate.domain.entity

import com.liveklass.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "classmate")
class Classmate private constructor(
    name: String,
) : BaseEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "classmate_id")
    var id: Long = 0L
        private set

    @Column(name = "name", nullable = false, length = 100)
    var name: String = name
        private set

    companion object {
        fun create(name: String): Classmate {
            require(name.isNotBlank()) { "클래스메이트 이름은 비어 있을 수 없습니다." }
            return Classmate(name)
        }
    }
}
