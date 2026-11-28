import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

fun resolveGoogleHomeSdkVersion(root: File): String? {
    val homeBase = root.resolve("third_party/home-sdk-maven/com/google/android/gms/play-services-home")
    if (!homeBase.isDirectory) return null
    return homeBase
        .listFiles()
        ?.filter { it.isDirectory }
        ?.mapNotNull { dir ->
            val ver = dir.name
            val aar = dir.resolve("play-services-home-$ver.aar")
            val types = root.resolve(
                "third_party/home-sdk-maven/com/google/android/gms/play-services-home-types/$ver/play-services-home-types-$ver.aar",
            )
            if (aar.isFile && types.isFile) ver else null
        }
        ?.maxOrNull()
}

val googleHomeSdkVersion = resolveGoogleHomeSdkVersion(rootProject.projectDir)
val googleHomeSdkPresent = googleHomeSdkVersion != null

android {
    namespace = "pt.nesthub.tablet"
    compileSdk = 36

    defaultConfig {
        applicationId = "pt.nesthub.tablet"
        minSdk = 29
        targetSdk = 35
        versionCode = 9
        versionName = "2.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    // Chave local do projeto (keystore/nesthub-signing.jks, fora do git). O SHA-1 dela está registado
    // no cliente OAuth Android do Google Cloud; sem ela (CI) usa-se a chave de debug normal.
    val localKeystore = rootProject.file("keystore/nesthub-signing.jks")
    signingConfigs {
        if (localKeystore.isFile) {
            create("local") {
                storeFile = localKeystore
                storePassword = "android"
                keyAlias = "nesthub"
                keyPassword = "android"
            }
        }
    }
    val appSigning = signingConfigs.findByName("local") ?: signingConfigs.getByName("debug")

    buildTypes {
        debug {
            signingConfig = appSigning
        }
        release {
            isMinifyEnabled = false
            signingConfig = appSigning
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes +=
                setOf(
                    "/META-INF/{AL2.0,LGPL2.1}",
                    "/META-INF/INDEX.LIST",
                    "/META-INF/io.netty.versions.properties",
                )
        }
    }

    sourceSets {
        named("main") {
            java.setSrcDirs(
                listOf("src/main/java") +
                    if (googleHomeSdkPresent) {
                        listOf("src/googleHome/java")
                    } else {
                        listOf("src/homeStub/java")
                    },
            )
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.01.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.4")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    ksp("androidx.room:room-compiler:2.7.2")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("com.hivemq:hivemq-mqtt-client:1.3.3")

    // Google Home APIs 17.x — só se third_party/home-sdk-maven tiver o ZIP instalado (ver docs/GOOGLE_HOME.md).
    if (googleHomeSdkPresent) {
        val homeVer = googleHomeSdkVersion!!
        implementation("com.google.android.gms:play-services-home:$homeVer")
        implementation("com.google.android.gms:play-services-home-types:$homeVer")
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.11.0")
    }

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("com.google.code.gson:gson:2.11.0")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("org.mockito:mockito-core:5.14.2")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.4.0")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
}