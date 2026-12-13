package com.discgolf.card.data

/** Optional labels describing what kind of round was played. */
enum class RoundTag(val key: String) {
    SINGLES("singles"),
    TEAM("team"),
    MATCH("match"),
    SKINS("skins"),
    PDGA("pdga"),
    CLUB("club")
}

/** Parses raw tag keys, ignoring blanks and unknown values, in enum declaration order. */
fun parseTags(keys: Iterable<String>): Set<RoundTag> {
    val wanted = keys.mapNotNullTo(HashSet()) { it.trim().lowercase().ifBlank { null } }
    return RoundTag.entries.filterTo(LinkedHashSet()) { it.key in wanted }
}

/** Parses a comma separated tag string such as `"singles,club"`. */
fun parseTags(stored: String): Set<RoundTag> = parseTags(stored.split(','))

/** Encodes tags as comma separated keys in enum declaration order. */
fun encodeTags(tags: Iterable<RoundTag>): String =
    tags.toSet().sortedBy { it.ordinal }.joinToString(",") { it.key }
