import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

// The contract tests read the repository's own files — the wordlist, the
// committed index and the web's stylesheet — so the port is checked against
// what the page ships, not against a copy.
val repoRoot = rootProject.projectDir.resolve("../..").canonicalFile
tasks.test {
    systemProperty("bip39.repoRoot", repoRoot.path)
    inputs.file(repoRoot.resolve("data/english.txt"))
    inputs.file(repoRoot.resolve("data/semantic-index.json"))
    inputs.file(repoRoot.resolve("apps/web/src/styles.css"))
}
