package com.yandey.kmplate.feature.publishers.testing

import com.yandey.kmplate.feature.publishers.domain.model.Publisher

/** A publisher for tests: name only what the test is about. */
fun aPublisher(name: String = "NASA"): Publisher = Publisher(name)