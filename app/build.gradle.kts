import org.apache.tools.ant.taskdefs.condition.Os
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import java.io.FileInputStream
import java.net.URI
import java.util.Properties
import kotlin.math.sign

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

val enableReleaseShrinker = providers.gradleProperty("lastchat.release.minify")
    .map(String::toBoolean)
    .orElse(true)

val releaseRuntimeTests = providers.gradleProperty("lastchat.releaseRuntimeTests")
    .map(String::toBoolean).orElse(false)

val webUiDir = rootProject.file("web-ui")
val webUiBuildDir = File(webUiDir, "build/client")
val catalogDir = rootProject.file("catalog")
val generatedCatalogAssetsDir = layout.buildDirectory.dir("generated/assets/catalog")

val prepareBundledCatalogAssets by tasks.registering(Sync::class) {
    group = "build"
    description = "Copies the bundled model catalog into app assets without shadowing existing assets."

    from(catalogDir) {
        include("lastchat_catalog.json")
        include("icons/**")
        eachFile {
            val appAsset = layout.projectDirectory.file("src/main/assets/$path").asFile
            if (appAsset.exists()) {
                exclude()
            }
        }
    }
    into(generatedCatalogAssetsDir)
}

val buildWebUi by tasks.registering(Exec::class) {
    group = "build"
    description = "Builds the React web UI bundle used by the Android app."
    workingDir = webUiDir

    inputs.dir(File(webUiDir, "app"))
    inputs.dir(File(webUiDir, "public"))
    inputs.file(File(webUiDir, "package.json"))
    inputs.file(File(webUiDir, "react-router.config.ts"))
    inputs.file(File(webUiDir, "tsconfig.json"))
    inputs.file(File(webUiDir, "vite.config.ts"))
    val packageLock = File(webUiDir, "package-lock.json")
    if (packageLock.exists()) {
        inputs.file(packageLock)
    }
    outputs.dir(webUiBuildDir)

    commandLine(
        if (Os.isFamily(Os.FAMILY_WINDOWS)) listOf("cmd", "/c", "npm", "run", "build")
        else listOf("npm", "run", "build")
    )
}

android {
    namespace = "me.rerere.rikkahub"
    compileSdk = 36

    sourceSets {
        getByName("androidTest").java.srcDir("src/releaseRuntimeTest/java")
        getByName("main") {
            assets.srcDir("../web-ui/build/client")
            assets.srcDir(prepareBundledCatalogAssets.map { it.destinationDir })
        }
    }

    defaultConfig {
        applicationId = "lastchat.rikkafork.cocolal"
        minSdk = 28
        targetSdk = 36
        versionCode = 49
        versionName = "1.4.15"

        // Optional *public* client ID metadata URL approved by Canva for this app and callback.
        val canvaClientMetadataUrl = providers.gradleProperty("lastchat.canva.publicClientMetadataUrl").orNull.orEmpty()
        require(canvaClientMetadataUrl.isEmpty() || runCatching {
            val uri = URI(canvaClientMetadataUrl)
            canvaClientMetadataUrl.matches(Regex("[A-Za-z0-9._~:/%+-]+")) &&
                uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.rawPath.length > 1 &&
                uri.rawQuery == null && uri.rawFragment == null && uri.rawUserInfo == null
        }.getOrDefault(false)) { "Canva requires a public HTTPS client metadata URL, never a secret." }
        buildConfigField("String", "CANVA_MCP_CLIENT_METADATA_URL", "\"$canvaClientMetadataUrl\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    flavorDimensions += "version"

    productFlavors {
        create("stable") {
            dimension = "version"
        }
        create("dev") {
            dimension = "version"
            applicationIdSuffix = ".dev"
        }
    }

    // Low-RAM escape hatch: packaging 3 ABI splits + a universal APK (each
    // ~150-250 MB with the bundled web UI) inside one Gradle daemon OOMs on
    // 8 GB dev machines (see :app:packageStableRelease IncrementalSplitterRunnable).
    //   -Plastchat.abi.splits=false -> single APK (all ABIs), least memory
    // NOTE: there is intentionally no universal-only opt-out: with splits enabled
    // but isUniversalApk=false, AGP rejects the ndk.abiFilters + splits combination
    // ("Conflicting configuration ... cannot be present when splits abi filters
    // are set"). CI defaults (splits + universal APK) are unchanged.
    val disableAbiSplits = providers.gradleProperty("lastchat.abi.splits")
        .map { it.equals("false", ignoreCase = true) }
        .orElse(false)

    splits {
        abi {
            // AppBundle tasks usually contain "bundle" in their name
            //noinspection WrongGradleMethod
            val isBuildingBundle = gradle.startParameter.taskNames.any { it.lowercase().contains("bundle") }
            isEnable = !isBuildingBundle && !disableAbiSplits.get()
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    signingConfigs {
        create("release") {
            val localProperties = Properties()
            val localPropertiesFile = rootProject.file("local.properties")

            if (localPropertiesFile.exists()) {
                localProperties.load(FileInputStream(localPropertiesFile))

                val storeFilePath = localProperties.getProperty("storeFile")
                val storePasswordValue = localProperties.getProperty("storePassword")
                val keyAliasValue = localProperties.getProperty("keyAlias")
                val keyPasswordValue = localProperties.getProperty("keyPassword")

                if (storeFilePath != null && storePasswordValue != null &&
                    keyAliasValue != null && keyPasswordValue != null
                ) {
                    storeFile = file(storeFilePath)
                    storePassword = storePasswordValue
                    keyAlias = keyAliasValue
                    keyPassword = keyPasswordValue
                }
            }
        }
    }

    buildTypes {
        release {
            // Use release signing if configured, otherwise fall back to debug signing
            val releaseSigningConfig = signingConfigs.findByName("release")
            if (releaseSigningConfig?.storeFile != null && releaseSigningConfig.storeFile?.exists() == true) {
                signingConfig = releaseSigningConfig
            } else {
                signingConfig = signingConfigs.getByName("debug")
            }
            // Shrinking stays opt-in so it can be verified against runtime-only
            // loading paths before becoming the default release behavior.
            isMinifyEnabled = enableReleaseShrinker.get()
            isShrinkResources = enableReleaseShrinker.get()
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
                "proguard-release-test-api.pro"
            )
            buildConfigField("String", "VERSION_NAME", "\"${android.defaultConfig.versionName}\"")
            buildConfigField("String", "VERSION_CODE", "\"${android.defaultConfig.versionCode}\"")
        }
        debug {

            buildConfigField("String", "VERSION_NAME", "\"${android.defaultConfig.versionName}\"")
            buildConfigField("String", "VERSION_CODE", "\"${android.defaultConfig.versionCode}\"")
        }
        create("baseline") {
            initWith(getByName("release"))
            matchingFallbacks.add("release")
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".debug"
            isDebuggable = false
            isMinifyEnabled = false
            isShrinkResources = false
            isProfileable = true
        }
    }
    testOptions {
        unitTests {
            // Avatar render harness (Robolectric native graphics) needs assets/res.
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
                it.systemProperty("lastchat.renderDir", System.getProperty("lastchat.renderDir") ?: "")
                it.systemProperty("lastchat.rollbackPreviewDir", System.getProperty("lastchat.rollbackPreviewDir") ?: "")
                it.systemProperty("lastchat.videoDir", System.getProperty("lastchat.videoDir") ?: "")
                it.systemProperty("lastchat.videoOnly", System.getProperty("lastchat.videoOnly") ?: "")
                it.systemProperty("lastchat.videoShapes", System.getProperty("lastchat.videoShapes") ?: "")
                it.systemProperty("lastchat.gridModes", System.getProperty("lastchat.gridModes") ?: "")
                it.systemProperty("lastchat.markColor", System.getProperty("lastchat.markColor") ?: "")
                it.maxHeapSize = "2g"
            }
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
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/*.kotlin_module"
            )
        }
        jniLibs {
            useLegacyPackaging = true
            pickFirsts += "lib/*/libtermux.so"
        }
    }
    androidResources {
        generateLocaleConfig = true
    }
    applicationVariants.all {
        outputs.all {
            this as com.android.build.gradle.internal.api.ApkVariantOutputImpl

            val variantName = baseName
            val apkName = "LastChat_" + defaultConfig.versionName + "_" + variantName + ".apk"

            outputFileName = apkName
        }
    }
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions.optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
        compilerOptions.optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
        compilerOptions.optIn.add("androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi")
        compilerOptions.optIn.add("androidx.compose.animation.ExperimentalAnimationApi")
        compilerOptions.optIn.add("androidx.compose.animation.ExperimentalSharedTransitionApi")
        compilerOptions.optIn.add("androidx.compose.foundation.ExperimentalFoundationApi")
        compilerOptions.optIn.add("androidx.compose.foundation.layout.ExperimentalLayoutApi")
        compilerOptions.optIn.add("kotlin.uuid.ExperimentalUuidApi")
        compilerOptions.optIn.add("kotlin.time.ExperimentalTime")
        compilerOptions.optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")
    }
}

tasks.register("buildAll") {
    dependsOn("assembleRelease", "bundleRelease")
    description = "Build both APK and AAB"
}

tasks.named("preBuild") {
    dependsOn(buildWebUi)
    dependsOn(":speech:downloadSherpaOnnxAar")
}

tasks.matching { it.name.startsWith("merge") && it.name.endsWith("Assets") }.configureEach {
    dependsOn(prepareBundledCatalogAssets)
}

tasks.matching { it.name.contains("Lint", ignoreCase = true) }.configureEach {
    dependsOn(prepareBundledCatalogAssets)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}


dependencies {
    implementation("androidx.dynamicanimation:dynamicanimation:1.1.0")
    implementation(project(":ui-core"))
    implementation(project(":farmtools"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.profileinstaller)

    // Compose
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.material3.adaptive)
    implementation(libs.androidx.material3.adaptive.layout)

    // Navigation 2
    implementation(libs.androidx.navigation2)

    // Firebase (Analytics removed for privacy - only crash reporting and remote config)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.config)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Security - EncryptedSharedPreferences for API keys
    implementation(libs.androidx.security.crypto)

    // Image metadata extractor
    // https://github.com/drewnoakes/metadata-extractor
    implementation(libs.metadata.extractor)

    // Haze (background blur for glassy floating controls)
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.haze.blur.materials)

    // koin
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.koin.androidx.workmanager)

    // jetbrains markdown parser
    implementation(libs.jetbrains.markdown)

    // okhttp
    implementation(libs.okhttp)
    implementation(libs.okhttp.sse)
    implementation(libs.okhttp.dnsoverhttps)

    // ktor client
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.server.auth.jwt)
    implementation(libs.ktor.server.compression)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.default.headers)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.jmdns)


    // pebble (template engine)
    implementation(libs.pebble)

    // coil
    implementation(libs.coil.compose)
    implementation(libs.coil.okhttp)
    implementation(libs.coil.svg)

    // serialization
    implementation(libs.kotlinx.serialization.json)

    // zxing
    implementation(libs.zxing.core)

    // quickie (qrcode scanner)
    implementation(libs.quickie.bundled)
    implementation(libs.barcode.scanning)
    implementation(libs.androidx.camera.core)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)
    ksp(libs.androidx.room.compiler)

    // Paging3
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    
    // Palette (for color extraction from images)
    implementation(libs.androidx.palette.ktx)

    // WebDav
    implementation(libs.dav4jvm) {
        exclude(group = "org.ogce", module = "xpp3")
    }

    // Reorderable (https://github.com/Calvin-LL/Reorderable/)
    implementation(libs.reorderable)

    // image viewer
    implementation(libs.image.viewer)

    // JLatexMath
    // https://github.com/rikkahub/jlatexmath-android
    implementation(libs.jlatexmath)
    implementation(libs.jlatexmath.font.greek)
    implementation(libs.jlatexmath.font.cyrillic)

    // mcp
    implementation(libs.modelcontextprotocol.kotlin.sdk)

    // modules
    implementation(project(":shared"))
    implementation(project(":ai"))
    implementation(project(":document"))
    implementation(project(":highlight"))
    implementation(project(":search"))
    implementation(project(":tts"))
    implementation(project(":speech"))
    // sherpa-onnx AAR must be provided at the app level because :speech uses compileOnly
    // (AGP forbids direct local AAR deps inside library modules)
    implementation(files(rootProject.file("speech/build/sherpa/sherpa-onnx-1.13.4.aar")))
    implementation(project(":common"))
    implementation(project(":workspace"))
    implementation(project(":local-llm"))
    implementation(libs.jsoup)
    implementation(kotlin("reflect"))
    implementation(libs.termux.terminal.view)
    implementation(libs.termux.terminal.emulator)

    // Glance (Widgets)
    implementation(libs.androidx.glance)
    implementation(libs.androidx.glance.material3)

    // tests
    testImplementation(libs.junit)
    testImplementation(libs.commons.compress)
    testImplementation("com.squareup.okhttp3:mockwebserver:5.1.0")
    testImplementation(libs.androidx.ui.test.junit4)
    // Avatar render harness: Robolectric native-graphics screenshots of the mark.
    testImplementation("org.robolectric:robolectric:4.16")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    // Keep app/test resolution aligned: AndroidX Test 1.7 requires SuspendToFutureAdapter.
    implementation(libs.androidx.concurrent.futures.ktx)
    if (!releaseRuntimeTests.get()) {
        androidTestImplementation(libs.androidx.espresso.core)
        androidTestImplementation(platform(libs.androidx.compose.bom))
        androidTestImplementation(libs.androidx.ui.test.junit4)
    }
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
