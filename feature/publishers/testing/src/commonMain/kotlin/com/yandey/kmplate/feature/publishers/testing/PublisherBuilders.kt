package com.yandey.kmplate.feature.publishers.testing

import com.yandey.kmplate.feature.publishers.domain.model.Publisher

/** A publisher for tests: name only what the test is about. */
fun aPublisher(
    id: Long = 1,
    title: String = "Publisher $id",
): Publisher = Publisher(id = id, title = title)