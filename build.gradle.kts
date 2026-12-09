// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // Google Services traduce google-services.json a recursos de Firebase.
    // Se declara acá (sin aplicar) para que el módulo lo aplique solo cuando
    // el proyecto tenga su archivo de configuración.
    alias(libs.plugins.google.services) apply false
}