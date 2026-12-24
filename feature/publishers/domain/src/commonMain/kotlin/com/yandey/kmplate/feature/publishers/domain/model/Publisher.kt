package com.yandey.kmplate.feature.publishers.domain.model

/** One publisher as the app understands it: no DTO or database types here (kmp-clean-architecture). */
data class Publisher(
    val id: Long,
    val title: String,
)