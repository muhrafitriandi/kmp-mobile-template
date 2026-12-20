package com.yandey.kmplate.di

import com.yandey.kmplate.core.presentation.message.UserMessageController
import org.koin.core.annotation.Single

/** One queue for the whole app: a message outlives the screen that sent it. */
@Single
fun userMessageController(): UserMessageController = UserMessageController()