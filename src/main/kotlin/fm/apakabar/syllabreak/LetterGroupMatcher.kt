package fm.apakabar.syllabreak

private const val LONGEST_LETTER_GROUP = 3
private const val COMBINING_DIAERESIS = '̈'

internal fun isNonspacingMark(ch: Char): Boolean = Character.getType(ch) == Character.NON_SPACING_MARK.toInt()

internal class LetterGroupMatcher(
    private val length: Int,
    private val wordLower: String,
) {
    fun matchEnd(
        pos: Int,
        groups: Set<String>,
    ): Int? {
        val positions = scanBases(pos)
        val bases = if (positions.isNotEmpty()) basesAtPositions(pos, positions) else emptyList()
        return (LONGEST_LETTER_GROUP downTo 1).firstNotNullOfOrNull { groupLength ->
            baseMatchEnd(bases, positions, groupLength, groups) ?: surfaceMatchEnd(pos, groupLength, groups)
        }
    }

    private fun baseMatchEnd(
        bases: List<Char>,
        positions: List<Int>,
        groupLength: Int,
        groups: Set<String>,
    ): Int? {
        if (bases.size < groupLength) return null
        val end = positions[groupLength - 1]
        return end.takeIf { bases.take(groupLength).joinToString("") in groups && !diaeresisVetoesAt(it) }
    }

    private fun surfaceMatchEnd(
        pos: Int,
        groupLength: Int,
        groups: Set<String>,
    ): Int? {
        val end = pos + groupLength
        return end.takeIf { it <= length && wordLower.substring(pos, it) in groups && !diaeresisVetoesAt(it) }
    }

    private fun scanBases(pos: Int): List<Int> {
        val positions = ArrayList<Int>(LONGEST_LETTER_GROUP)
        var p = pos
        while (p < length && positions.size < LONGEST_LETTER_GROUP) {
            if (!isNonspacingMark(wordLower[p])) positions.add(p + 1)
            p++
        }
        return positions
    }

    private fun basesAtPositions(
        pos: Int,
        positions: List<Int>,
    ): List<Char> {
        val chars = ArrayList<Char>(positions.size)
        for ((idx, end) in positions.withIndex()) {
            val start = if (idx == 0) pos else positions[idx - 1]
            for (q in (end - 1) downTo start) {
                if (!isNonspacingMark(wordLower[q])) {
                    chars.add(wordLower[q])
                    break
                }
            }
        }
        return chars
    }

    private fun diaeresisVetoesAt(endPos: Int): Boolean =
        (endPos until length)
            .asSequence()
            .map { wordLower[it] }
            .takeWhile { isNonspacingMark(it) }
            .any { it == COMBINING_DIAERESIS }
}
