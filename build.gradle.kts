plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

subprojects {
    configurations.configureEach {
        resolutionStrategy {
            force(
                "androidx.concurrent:concurrent-futures:1.2.0",
                "com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava",
            )
        }
    }
}
