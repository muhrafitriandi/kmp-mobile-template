package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/** What the buttons of a notification run (ADR 0045, kmp-compose-architecture). */
class NotificationActionsTest {
    @Test
    fun actionHandlers_areInternalFactories_inAFeaturesPresentationNotificationPackage() {
        AppSources.productionClasses
            .filter { type -> type.parents().any { it.name == "NotificationActionHandler" } }
            .assertTrue {
                it.containingFile.repoPath.matches(FEATURE_PRESENTATION_PATH) && it.resideInPackage("..presentation.notification") && it.hasInternalModifier &&
                    it.hasAnnotationWithName("Factory")
            }
    }

    private companion object {
        val FEATURE_PRESENTATION_PATH = Regex("/feature/[^/]+/presentation/.*")
    }
}