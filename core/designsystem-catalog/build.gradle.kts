plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.compose.ui.test)
    alias(libs.plugins.convention.spec.parity)
}

// The optional components on top of the kit (ADR 0014). An app that doesn't use them deletes this module.
kotlin {
    sourceSets {
        // api: the components take the kit's types (tones, sizes, AppIcons) as parameters.
        commonMain.dependencies {
            api(projects.core.designsystem)
            // Declared here too: the plugin generates `Res` only for a module that depends on the resources library itself.
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}