package com.liveklass

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.extensions.spring.SpringExtension
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import

@Import(TestcontainersConfiguration::class)
@SpringBootTest
class ApplicationTests : BehaviorSpec({
    extensions(SpringExtension)

    given("애플리케이션 컨텍스트") {
        `when`("로딩될 때") {
            then("정상적으로 기동된다") {
            }
        }
    }
})
