// build.gradle.kts (root / project level)
// Declares the plugins the project uses, WITHOUT applying them here ("apply false").
// Each module (like :app) then applies the ones it needs.
// The "libs.plugins.xxx" names come from gradle/libs.versions.toml.

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
