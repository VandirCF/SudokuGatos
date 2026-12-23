import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.ksp)
    alias(libs.plugins.aboutLibraries)
    alias(libs.plugins.hilt)
    alias(libs.plugins.serialization)
    alias(libs.plugins.compose.compiler)
}

// ---- Publicação: IDs do AdMob e assinatura do release (ver CHECKLIST_PUBLICACAO.md)
// Debug usa SEMPRE os IDs de teste do Google. Release exige os IDs reais (-PadmobAppId, -PadmobInterstitialId e
// -PadmobRewardedId, no ~/.gradle/gradle.properties) ou, para builds de teste interno, -PallowTestAds=true.
val admobTestAppId = "ca-app-pub-3940256099942544~3347511713"
val admobTestInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val admobTestRewardedId = "ca-app-pub-3940256099942544/5224354917"

fun gradleProp(name: String): String = (project.findProperty(name) as String?)?.trim().orEmpty()

val releaseAdmobAppId = gradleProp("admobAppId").ifEmpty { admobTestAppId }
val releaseAdmobInterstitialId = gradleProp("admobInterstitialId").ifEmpty { admobTestInterstitialId }
val releaseAdmobRewardedId = gradleProp("admobRewardedId").ifEmpty { admobTestRewardedId }
val releaseUsesTestAds = releaseAdmobAppId == admobTestAppId ||
    releaseAdmobInterstitialId == admobTestInterstitialId || releaseAdmobRewardedId == admobTestRewardedId

// Chave de assinatura: arquivo keystore.properties na raiz (fora do Git) com storeFile, storePassword, keyAlias e keyPassword.
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.vandircavalheiro.sudokugatos"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.vandircavalheiro.sudokugatos"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "1.0.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Endereço https do JSON de configuração remota (vazio = só valores locais). Ex.: -PremoteConfigUrl=https://...
        buildConfigField("String", "REMOTE_CONFIG_URL", "\"${project.findProperty("remoteConfigUrl") ?: ""}\"")

        vectorDrawables {
            useSupportLibrary = true
        }

        // So pt, es e en vao para o app (en-rXA = pseudo-locale de textos longos, gerado apenas no debug)
        resourceConfigurations += listOf("pt", "es", "en", "en-rXA")


        ksp {
            arg("room.schemaLocation", "${projectDir}/schemas")
        }
    }

    // F-Droid
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    lint {
        // As pastas de idiomas herdadas do LibreSudoku não são empacotadas (resourceConfigurations: pt, es, en),
        // então traduções "extras" (textos removidos do idioma padrão) são só ruído e quebravam o lint vital.
        disable += "ExtraTranslation"
    }

    buildTypes {
        debug {
            isPseudoLocalesEnabled = true
            manifestPlaceholders["admobAppId"] = admobTestAppId
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$admobTestInterstitialId\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$admobTestRewardedId\"")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["admobAppId"] = releaseAdmobAppId
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$releaseAdmobInterstitialId\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$releaseAdmobRewardedId\"")
            // -PreleaseDebugSigned=true assina com a chave de debug, só para testar o release (R8) no emulador
            signingConfig = signingConfigs.findByName("release")
                ?: if (gradleProp("releaseDebugSigned") == "true") signingConfigs.getByName("debug") else null
        }
    }

    bundle {
        // O app troca de idioma por dentro (bandeiras): sem isso a Play entrega só o idioma do aparelho
        // e pt/es/en deixam de estar juntos no APK instalado.
        language { enableSplit = false }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

aboutLibraries {
    // Remove the "generated" timestamp to allow for reproducible builds
    excludeFields = arrayOf("generated")
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.activity.compose)
    implementation(libs.ui)
    implementation(libs.ui.util)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.material.icons.extended)
    implementation(project(":Color-Picker"))
    debugImplementation(libs.ui.tooling)
    debugImplementation(libs.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.kxml2)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation("io.mockk:mockk:1.13.13")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation("androidx.test:runner:1.6.2")
    implementation(libs.graphics.shape)

    implementation(libs.accompanist.systemuicontroller)
    implementation(libs.accompanist.pager.indicators)

    implementation(libs.hilt)
    implementation(libs.hilt.navigation)
    ksp(libs.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)

    implementation(libs.appcompat)

    implementation(libs.aboutLibraries)

    implementation(libs.compose.destinations)
    ksp(libs.compose.destinations.ksp)

    implementation(libs.serialization.json)
    implementation(libs.documentFile)
    implementation(libs.workRuntimeKtx)
    implementation(libs.hilt.work)
    implementation(libs.hilt.common)
    ksp(libs.hilt.common.compiler)
    ksp(libs.hilt.work)
    implementation(libs.materialKolor)
    implementation(libs.play.services.ads)
    implementation(libs.billing.ktx)

}

// Impede publicar por engano com anúncios de teste: o build de release falha sem os IDs reais do AdMob,
// a menos que -PallowTestAds=true (permitido só para builds de teste interno ou fechado).
tasks.register("checkReleaseAdIds") {
    doLast {
        if (releaseUsesTestAds && gradleProp("allowTestAds") != "true") {
            throw GradleException(
                "Build de release com IDs de TESTE do AdMob. Informe os IDs reais (-PadmobAppId, " +
                    "-PadmobInterstitialId, -PadmobRewardedId) ou use -PallowTestAds=true apenas em teste interno."
            )
        }
    }
}
tasks.whenTaskAdded {
    if (name == "preReleaseBuild") dependsOn("checkReleaseAdIds")
}
