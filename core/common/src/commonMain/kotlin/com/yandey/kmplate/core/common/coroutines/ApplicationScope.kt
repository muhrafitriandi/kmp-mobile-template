package com.yandey.kmplate.core.common.coroutines

import kotlinx.coroutines.CoroutineScope

/**
 * The process-wide scope, for work that must outlive a screen (StateFlow caches, connectivity, background work). It is
 * its own type, so it is injected by type alone: no qualifier names it, and a plain `CoroutineScope` can't be mistaken
 * for it. Koin binds one in `core.common.di` (`applicationScope`); a test wraps its own scope (`ApplicationScope(backgroundScope)`).
 */
class ApplicationScope(scope: CoroutineScope) : CoroutineScope by scope