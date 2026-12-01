package com.yandey.kmplate.di

import org.koin.core.annotation.KoinApplication

/** Loads every `@Configuration` module this module can see; the compiler plugin checks the whole graph here. */
@KoinApplication
object KmplateApp