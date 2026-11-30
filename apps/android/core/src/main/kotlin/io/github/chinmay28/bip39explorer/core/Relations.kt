package io.github.chinmay28.bip39explorer.core

/**
 * Eighteen relations, seven colours — apps/web/src/lib/relations.ts.
 *
 * The hue says what *kind* of knowledge an edge is; the label says which
 * relation exactly. "assoc" is kept apart from "link" deliberately: something
 * a source asserted and something the embeddings merely observed keeping
 * company are different sorts of claim. The hues themselves are
 * [WebTokens], checked against the web's stylesheet.
 */
enum class Family(val label: String) {
    IDENTITY("same meaning"),
    HIERARCHY("kinds and categories"),
    PART("parts and materials"),
    USE("use, place and effect"),
    CONTRAST("opposites"),
    LINK("loosely related"),
    ASSOC("turns up together"),
    ;

    /** The CSS name: `--fam-<token>`. */
    val token: String get() = name.lowercase()
}

object Relations {
    private val FAMILY_OF = mapOf(
        "synonym" to Family.IDENTITY,
        "similar" to Family.IDENTITY,
        "derived" to Family.IDENTITY,
        "is-a" to Family.HIERARCHY,
        "kind" to Family.HIERARCHY,
        "sibling" to Family.HIERARCHY,
        "part-of" to Family.PART,
        "has-part" to Family.PART,
        "made-of" to Family.PART,
        "used-for" to Family.USE,
        "at" to Family.USE,
        "can" to Family.USE,
        "causes" to Family.USE,
        "property" to Family.USE,
        "opposite" to Family.CONTRAST,
        "related" to Family.LINK,
        "context" to Family.LINK,
        "associated" to Family.ASSOC,
    )

    fun familyOf(relation: String): Family = FAMILY_OF[relation] ?: Family.LINK

    /**
     * Reading an edge backwards reverses what it says, so the traversal graph
     * flips the label rather than claiming a wing has a bird as a part.
     */
    val INVERSE = mapOf(
        "is-a" to "kind",
        "kind" to "is-a",
        "part-of" to "has-part",
        "has-part" to "part-of",
    )
}
