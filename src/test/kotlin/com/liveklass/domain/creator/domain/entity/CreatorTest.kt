package com.liveklass.domain.creator.domain.entity

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class CreatorTest :
    StringSpec({
        "크리에이터를 생성하면 이름이 설정된다" {
            val creator = Creator.create("이강혁")

            creator.name shouldBe "이강혁"
        }

        "크리에이터 이름은 비어 있을 수 없다" {
            shouldThrow<IllegalArgumentException> {
                Creator.create(" ")
            }
        }
    })
