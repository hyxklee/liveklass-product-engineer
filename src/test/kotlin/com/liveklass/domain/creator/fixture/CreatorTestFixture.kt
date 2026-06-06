package com.liveklass.domain.creator.fixture

import com.liveklass.domain.creator.domain.entity.Creator

object CreatorTestFixture {
    fun createCreator(name: String = "이강혁"): Creator = Creator.create(name)
}
