import com.android.build.api.artifact.SingleArtifact

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The app has no server and no network. "Run on this phone" is a native
// explorer (Jetpack Compose) over the committed semantic index, which the
// build copies into the APK's assets byte for byte; "Connect to a server"
// hands the server's address to the phone's browser, which has a network of
// its own. Nothing here builds or carries the web page any more.
//
//   -PappVersionName=v…      the release's version (the release workflow
//   -PappVersionCode=N       passes both; N is the commit count)
val repoRoot = rootProject.projectDir.resolve("../..").canonicalFile
val semanticIndex = repoRoot.resolve("data/semantic-index.json")

android {
    namespace = "io.github.chinmay28.bip39explorer"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.chinmay28.bip39explorer"
        minSdk = 29
        targetSdk = 35
        // Stamped by the release workflow: the release's version as the name,
        // its commit count (which only grows) as the code.
        versionCode = (findProperty("appVersionCode") as String?)?.toInt() ?: 1
        versionName = (findProperty("appVersionName") as String?) ?: "dev"
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Signed with the release key when the build is handed one (the
            // release workflow decodes it from the ANDROID_KEYSTORE_* secrets),
            // so every release installs over the last. Without one, the debug
            // key: it sideloads, but it differs from machine to machine, so an
            // APK signed with it never installs over one built elsewhere.
            signingConfig = System.getenv("ANDROID_KEYSTORE")?.takeIf { it.isNotEmpty() }?.let { path ->
                signingConfigs.create("release") {
                    storeFile = file(path)
                    storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                    keyAlias = System.getenv("ANDROID_KEY_ALIAS")?.takeIf { it.isNotEmpty() } ?: "harbor"
                    keyPassword = System.getenv("ANDROID_KEY_PASSWORD")?.takeIf { it.isNotEmpty() }
                        ?: System.getenv("ANDROID_KEYSTORE_PASSWORD")
                }
            } ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    lint {
        disable += setOf(
            // allowBackup is off; there is nothing for fullBackupContent to say.
            "DataExtractionRules",
            // Versions move on purpose, together, not whenever lint notices.
            "GradleDependency",
        )
    }
}

/**
 * Copies the committed semantic index into the APK's assets, unchanged: the
 * same bytes the web bundle inlines, so the phone and the page read one
 * graph. Fails loudly when it is missing — an APK without it would open on
 * nothing.
 */
abstract class BundleIndex : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val index: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val source = index.singleFile
        if (!source.isFile) throw GradleException("no semantic index at $source")
        val out = outputDir.get().asFile
        out.deleteRecursively()
        out.mkdirs()
        source.copyTo(out.resolve("semantic-index.json"), overwrite = true)
    }
}

val bundleIndex = tasks.register<BundleIndex>("bundleIndex") {
    description = "Packages data/semantic-index.json as an asset"
    index.from(semanticIndex)
    outputDir.set(layout.buildDirectory.dir("generated/semanticIndex"))
}

/**
 * The app makes no network requests, and the strongest way to say so is that
 * it cannot: without the INTERNET permission Android gives it no sockets at
 * all. This reads the merged manifest — the app's own plus every library's —
 * and fails the build if any permission is requested beyond the one AndroidX
 * declares for its own broadcast receivers.
 */
abstract class CheckPermissions : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:Input
    abstract val applicationId: Property<String>

    @TaskAction
    fun check() {
        val xml = manifest.get().asFile.readText()
        val requested = Regex("""<uses-permission(?:-sdk-23)?\b[^>]*android:name="([^"]+)"""")
            .findAll(xml).map { it.groupValues[1] }.toSet()
        val allowed = setOf("${applicationId.get()}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        val extra = requested - allowed
        if (extra.isNotEmpty()) {
            throw GradleException(
                "the merged manifest asks for ${extra.sorted()} — BIP-39 Explorer must hold no " +
                    "network (or any other) permission. See apps/android/README.md.",
            )
        }
    }
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(bundleIndex, BundleIndex::outputDir)

        val name = variant.name.replaceFirstChar { it.uppercase() }
        val check = tasks.register<CheckPermissions>("check${name}Permissions") {
            description = "Fails if the merged $name manifest requests any permission"
            manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            applicationId.set(variant.applicationId)
        }
        tasks.matching { it.name == "assemble$name" || it.name == "lint$name" || it.name == "check" }
            .configureEach { dependsOn(check) }
    }
}

dependencies {
    implementation(project(":core"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")

    // The native explorer ("Run on this phone").
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.3")
}
