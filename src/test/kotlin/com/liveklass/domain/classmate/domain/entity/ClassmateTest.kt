package com.liveklass.domain.classmate.domain.entity

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ClassmateTest :
    StringSpec({
        "클래스메이트를 생성하면 이름이 설정된다" {
            val classmate = Classmate.create("김수강")

            classmate.name shouldBe "김수강"
        }

        "클래스메이트 이름은 비어 있을 수 없다" {
            shouldThrow<IllegalArgumentException> {
                Classmate.create(" ")
            }
        }
    })
