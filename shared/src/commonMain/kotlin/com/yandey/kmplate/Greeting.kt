package com.yandey.kmplate

class Greeting {
    private val platform = getPlatform()

    fun greet(): String = sayHello(platform.name)
}