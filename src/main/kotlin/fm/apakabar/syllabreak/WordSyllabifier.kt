package fm.apakabar.syllabreak

class WordSyllabifier(
    private val rule: LanguageRule,
) {
    fun syllabifyWord(
        word: String,
        softHyphen: String,
    ): String {
        val syllabifier = WordSyllabification(word, rule, softHyphen)
        return syllabifier.syllabify()
    }
}

private class WordSyllabification(
    private val originalWord: String,
    private val rule: LanguageRule,
    private val softHyphen: String,
) {
    fun syllabify(): String {
        val exception = rule.exceptions[originalWord.lowercase()]
        return if (exception != null) applyException(exception) else syllabifyByRules()
    }

    private fun syllabifyByRules(): String {
        val (word, geminateSpans) = rule.expandGeminateDigraphs(originalWord)
        val tokens = reclassifyVowelGlides(SyllableTokenizer(word, rule).tokenize())
        val nuclei = NucleusFinder(word, tokens, rule).find()
        val boundaries = BoundaryPlacer(tokens, rule).place(nuclei)
        return if (boundaries.isEmpty()) {
            originalWord
        } else {
            GeminateSpanRenderer(tokens, geminateSpans, softHyphen).render(boundaries)
        }
    }

    private fun reclassifyVowelGlides(tokens: List<SyllableToken>): List<SyllableToken> {
        val result = tokens.toMutableList()
        for (i in result.indices) {
            if (isGlideAfterVowel(result, i)) {
                result[i] = result[i].copy(tokenClass = TokenClass.CONSONANT)
            }
        }
        return result
    }

    private fun isGlideAfterVowel(
        tokens: List<SyllableToken>,
        index: Int,
    ): Boolean {
        val token = tokens[index]
        val lower = token.surface.lowercase()
        val isGlide = token.tokenClass == TokenClass.VOWEL && lower.length == 1 && lower[0] in rule.vowelGlides
        return isGlide && previousNonSeparatorIsVowel(tokens, index)
    }

    private fun previousNonSeparatorIsVowel(
        tokens: List<SyllableToken>,
        index: Int,
    ): Boolean {
        val previous = tokens.subList(0, index).lastOrNull { it.tokenClass != TokenClass.SEPARATOR }
        return previous?.tokenClass == TokenClass.VOWEL
    }

    private fun applyException(splitLower: String): String {
        val result = StringBuilder()
        var srcIdx = 0
        for (ch in splitLower) {
            if (ch == '-') {
                result.append(softHyphen)
            } else {
                result.append(originalWord[srcIdx])
                srcIdx++
            }
        }
        return result.toString()
    }
}
