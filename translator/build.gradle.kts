plugins {
  id("com.android.application")
}

android {
  namespace = "id.iing.translator"
  compileSdk = 36
  buildToolsVersion = "35.0.0"

  defaultConfig {
    applicationId = "id.iing.translator"
    minSdk = 23
    targetSdk = 36
    versionCode = 108
    versionName = "1.8"
  }

  signingConfigs.named("debug") {
    storeFile = rootProject.file(System.getenv("DEBUG_KEYSTORE") ?: "debug.keystore")
    storePassword = System.getenv("DEBUG_KEYSTORE_PASSWORD") ?: "debug0"
    keyAlias = System.getenv("DEBUG_KEY_ALIAS") ?: "debug"
    keyPassword = System.getenv("DEBUG_KEY_PASSWORD") ?: "debug0"
  }
}

dependencies {
  implementation("com.google.mlkit:translate:17.0.3")
}
