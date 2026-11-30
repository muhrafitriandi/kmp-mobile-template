package com.yandey.kmplate

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform