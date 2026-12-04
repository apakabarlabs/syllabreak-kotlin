package fm.apakabar.syllabreak

private const val LONGEST_ONSET = 3

internal class OnsetSplitter(
    private val tokens: List<SyllableToken>,
    private val rule: LanguageRule,
) {
    fun boundaryIn(
        cluster: List<Int>,
        prevNucleus: Int,
    ): Int =
        if (cluster.size == 2) {
            twoConsonantBoundary(cluster, prevNucleus)
        } else {
            longClusterBoundary(cluster, prevNucleus)
        }

    private fun twoConsonantBoundary(
        cluster: List<Int>,
        prevNucleus: Int,
    ): Int = if (isValidOnset(cluster[0], cluster[1], prevNucleus)) cluster[0] else cluster[1]

    private fun longClusterBoundary(
        cluster: List<Int>,
        prevNucleus: Int,
    ): Int {
        val longestOnset = cluster.takeLast(LONGEST_ONSET)
        val longestCandidate = longestOnset.joinToString("") { tokens[it].surface }.lowercase()
        val (secondLast, last) = cluster.takeLast(2)
        return when {
            longestCandidate in rule.clustersKeepNext || longestCandidate in rule.trailingOnsets -> longestOnset.first()
            isValidOnset(secondLast, last, prevNucleus, includeTrailingOnsets = true) -> secondLast
            else -> last
        }
    }

    private fun isValidOnset(
        first: Int,
        second: Int,
        prevNucleus: Int,
        includeTrailingOnsets: Boolean = false,
    ): Boolean {
        val candidate = tokens[first].surface.lowercase() + tokens[second].surface.lowercase()
        val needsLongNucleus = candidate in rule.clustersOnlyAfterLong && !isLongNucleus(prevNucleus)
        val listed =
            candidate in rule.clustersKeepNext ||
                (includeTrailingOnsets && candidate in rule.trailingOnsets)
        return listed && !needsLongNucleus
    }

    private fun isLongNucleus(nucleus: Int): Boolean {
        val vowel = tokens.getOrNull(nucleus)?.surface?.lowercase() ?: return false
        val next = tokens.getOrNull(nucleus + 1)?.surface?.lowercase()
        return vowel in rule.digraphVowels || (next != null && vowel + next in rule.digraphVowels)
    }
}
