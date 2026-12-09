import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// El plugin de Google Services solo se aplica cuando el proyecto trae su
// google-services.json (el archivo con el proyecto de Firebase del alumno, que
// no se versiona). Sin el archivo el build sigue funcionando y la pantalla de
// nube avisa que falta configurar Firebase en vez de caerse. La consulta pasa
// por `providers.fileContents` para que la caché de configuración de Gradle
// invalide el modelo en cuanto el archivo aparece.
val hayConfiguracionFirebase = providers.fileContents(layout.projectDirectory.file("google-services.json"))
    .asText.map { it.isNotBlank() }
    .orElse(false)
if (hayConfiguracionFirebase.get()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

android {
    // BidiSpoofing se desactiva porque el detector de lint de AGP 9.3 revienta
    // con JDK 21 (NoSuchMethodError en List.removeLast) y tumba el análisis
    // completo. El proyecto no tiene textos bidireccionales, así que el chequeo
    // no aporta nada acá.
    lint { disable += "BidiSpoofing" }
    // Necesario para inflar layouts en las pruebas JVM (Robolectric).
    testOptions { unitTests.isIncludeAndroidResources = true }
    namespace = "com.android.sistemabodegaappandroid"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.android.sistemabodegaappandroid"
        minSdk = 30
        targetSdk = 36
        versionCode = 10
        versionName = "1.9"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // La firma de la entrega vive en local.properties (no versionado), igual que
    // sdk.dir: el repositorio no lleva la clave privada. Sin esas propiedades el
    // build de release sigue compilando, solo que sin firmar.
    signingConfigs {
        create("entrega") {
            val props = Properties()
            val archivo = rootProject.file("local.properties")
            if (archivo.exists()) {
                archivo.inputStream().use { props.load(it) }
            }
            val ruta: String? = props.getProperty("release.storeFile")
            if (!ruta.isNullOrBlank()) {
                storeFile = file(ruta)
                storePassword = props.getProperty("release.storePassword")
                keyAlias = props.getProperty("release.keyAlias")
                keyPassword = props.getProperty("release.keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (signingConfigs.getByName("entrega").storeFile != null) {
                signingConfigs.getByName("entrega")
            } else {
                null
            }
            // AGP 8.7: sin bloque optimization; R8 ya optimiza por defecto.
            isMinifyEnabled = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.lifecycle.livedata)
    implementation(libs.security.crypto)
    implementation(libs.zxing.embedded)
    // Unidad III: los dos requerimientos de integración.
    implementation(libs.firebase.database)
    implementation(libs.paho.mqtt)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}