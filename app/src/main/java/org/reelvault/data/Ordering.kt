package org.reelvault.data

// The order you set by hand: lower sortOrder first, then oldest added first.
fun List<Title>.inCustomOrder(): List<Title> =
    sortedWith(compareBy<Title> { it.sortOrder }.thenBy { it.addedAt }.thenBy { it.id })

// Moves one title up (delta -1) or down (delta 1). Returns null if it cannot move.
fun moveTitle(ordered: List<Title>, id: Long, delta: Int): List<Title>? {
    val from = ordered.indexOfFirst { it.id == id }
    val to = from + delta
    if (from < 0 || to !in ordered.indices) return null
    val result = ordered.toMutableList()
    val moved = result.removeAt(from)
    result.add(to, moved)
    return result
}
