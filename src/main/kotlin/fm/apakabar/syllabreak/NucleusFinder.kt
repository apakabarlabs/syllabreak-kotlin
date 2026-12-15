package fm.apakabar.syllabreak

internal class NucleusFinder(
    private val word: String,
    private val tokens: List<SyllableToken>,
    private val rule: LanguageRule,
) {
    fun find(): List<Int> {
        val nuclei = withSyllabicConsonants(withoutFinalSemivowel(vowelNuclei()))
        return nuclei.ifEmpty { syllabicConsonants() }
    }

    private fun vowelNuclei(): List<Int> {
        val silent = silentNucleus()
        return tokens.indices.filter { tokens[it].tokenClass == TokenClass.VOWEL && it != silent }
    }

    private fun silentNucleus(): Int? {
        val lowerWord = word.lowercase()
        val classified =
            rule.vowelNucleusRules.firstNotNullOfOrNull { nucleusRule ->
                nucleusRule
                    .targetStartIn(lowerWord, rule.consonants, rule.vowels)
                    ?.let { target -> vowelTokenAt(target, nucleusRule.vowelLength) }
                    ?.let { index -> index to nucleusRule.outcome }
            }
        return classified?.takeIf { it.second == SILENT_OUTCOME }?.first
    }

    private fun vowelTokenAt(
        start: Int,
        length: Int,
    ): Int? =
        tokens
            .indexOfFirst { it.startIdx == start && it.endIdx == start + length && it.tokenClass == TokenClass.VOWEL }
            .takeIf { it >= 0 }

    private fun withoutFinalSemivowel(nuclei: List<Int>): List<Int> {
        val last = nuclei.lastOrNull()
        val dropLast =
            last != null &&
                last > 0 &&
                isWordFinal(last) &&
                tokens[last].surface.lowercase().firstOrNull() in rule.finalSemivowels &&
                tokens[last - 1].tokenClass == TokenClass.CONSONANT
        return if (dropLast) nuclei.dropLast(1) else nuclei
    }

    private fun isWordFinal(index: Int): Boolean =
        ((index + 1) until tokens.size).all {
            val tokenClass = tokens[it].tokenClass
            tokenClass == TokenClass.SEPARATOR || tokenClass == TokenClass.OTHER
        }

    private fun withSyllabicConsonants(nuclei: List<Int>): List<Int> {
        if (nuclei.isEmpty()) return nuclei
        val betweenConsonants = syllabicConsonants().filter { isBetweenConsonants(it) }
        return (nuclei + betweenConsonants).sorted()
    }

    private fun isBetweenConsonants(index: Int): Boolean {
        val prevIsConsonant = index == 0 || tokens[index - 1].tokenClass == TokenClass.CONSONANT
        val nextIsConsonant = index == tokens.lastIndex || tokens[index + 1].tokenClass == TokenClass.CONSONANT
        return prevIsConsonant && nextIsConsonant
    }

    private fun syllabicConsonants(): List<Int> =
        tokens.indices.filter {
            val token = tokens[it]
            token.tokenClass == TokenClass.CONSONANT &&
                token.surface.lowercase().firstOrNull() in rule.syllabicConsonants
        }

    private companion object {
        const val SILENT_OUTCOME = "silent"
    }
}
