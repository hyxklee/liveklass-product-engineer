package com.liveklass.domain.classmate.fixture

import com.liveklass.domain.classmate.domain.entity.Classmate

object ClassmateTestFixture {
    fun createClassmate(name: String = "김수강"): Classmate = Classmate.create(name)
}
