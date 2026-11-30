package io.github.chinmay28.bip39explorer.core

import java.io.File

/** The repository's own files, for tests that hold the port to the web's contract. */
object Repo {
    val root: File = File(System.getProperty("bip39.repoRoot") ?: "../../..").canonicalFile

    fun file(path: String): File = root.resolve(path).also { require(it.isFile) { "missing $it" } }

    val WORDS: List<String> by lazy { file("data/english.txt").readLines().filter { it.isNotBlank() } }

    val INDEX: SemanticIndex by lazy { SemanticIndex.parse(file("data/semantic-index.json").readText()) }
}
