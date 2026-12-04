package fm.apakabar.syllabreak

internal class BoundaryPlacer(
    private val tokens: List<SyllableToken>,
    private val rule: LanguageRule,
) {
    private val onsetSplitter = OnsetSplitter(tokens, rule)

    fun place(nuclei: List<Int>): List<Int> = nuclei.zipWithNext().mapNotNull { (nk, nk1) -> boundaryBetween(nk, nk1) }

    private fun boundaryBetween(
        nk: Int,
        nk1: Int,
    ): Int? {
        val between = (nk + 1) until nk1
        val separator = between.firstOrNull { tokens[it].tokenClass == TokenClass.SEPARATOR }
        if (separator != null) return separator
        val cluster = between.filter { tokens[it].tokenClass == TokenClass.CONSONANT }
        return when (cluster.size) {
            0 -> hiatusBoundary(nk, nk1)
            1 -> singleConsonantBoundary(cluster.single(), nk, nk1)
            else -> onsetSplitter.boundaryIn(cluster, nk)
        }
    }

    private fun hiatusBoundary(
        nk: Int,
        nk1: Int,
    ): Int? {
        val vowelPair = tokens[nk].surface.lowercase() + tokens[nk1].surface.lowercase()
        val splits = rule.splitHiatus && nk1 == nk + 1 && vowelPair !in rule.digraphVowels
        return if (splits) nk1 else null
    }

    private fun singleConsonantBoundary(
        consonant: Int,
        nk: Int,
        nk1: Int,
    ): Int? {
        val sequence = lowerSurfaces(nk, nk1 + 1)
        return if (sequence in rule.finalSequencesKeep) finalSequenceBoundary(consonant, nk1) else consonant
    }

    private fun finalSequenceBoundary(
        consonant: Int,
        nk1: Int,
    ): Int? {
        val restWithVowel = lowerSurfaces(nk1, tokens.size)
        val restAfterVowel = lowerSurfaces(nk1 + 1, tokens.size)
        val breaksBeforeVowel = rule.suffixesBreakVre.any { restWithVowel.startsWith(it) }
        val staysTogether =
            nk1 == tokens.lastIndex ||
                (restAfterVowel.isNotEmpty() && restAfterVowel in rule.suffixesKeepVre)
        return when {
            breaksBeforeVowel -> nk1
            staysTogether -> null
            else -> consonant
        }
    }

    private fun lowerSurfaces(
        from: Int,
        to: Int,
    ): String = tokens.subList(from, to).joinToString("") { it.surface.lowercase() }
}
