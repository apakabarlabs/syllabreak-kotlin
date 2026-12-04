package fm.apakabar.syllabreak

class Tokenizer {
    fun tokenize(text: String): List<Token> {
        val tokens = mutableListOf<Token>()
        val wordPattern = Regex("[\\p{L}\\p{M}]+")

        var lastEnd = 0
        wordPattern.findAll(text).forEach { match ->
            if (match.range.first > lastEnd) {
                tokens.add(
                    Token(
                        text = text.substring(lastEnd, match.range.first),
                        type = TokenType.NON_WORD,
                    ),
                )
            }

            tokens.add(
                Token(
                    text = match.value,
                    type = TokenType.WORD,
                ),
            )

            lastEnd = match.range.last + 1
        }

        if (lastEnd < text.length) {
            tokens.add(
                Token(
                    text = text.substring(lastEnd),
                    type = TokenType.NON_WORD,
                ),
            )
        }

        return tokens
    }
}

class SyllableTokenizer(
    rawWord: String,
    private val rule: LanguageRule,
) {
    private val word = recomposeCategoryFlips(rawWord, rule)
    private val wordLower = word.lowercase()
    private val letterGroups = LetterGroupMatcher(word.length, wordLower)
    private val tokens = mutableListOf<SyllableToken>()
    private var pos = 0

    fun tokenize(): List<SyllableToken> {
        while (pos < word.length) {
            val matched =
                tryMatchLeftModifier() ||
                    tryMatchSeparator() ||
                    tryMatchConsonantDigraph() ||
                    tryMatchVowelDigraph()
            if (!matched) addSingleCharacterToken()
        }
        return tokens
    }

    private fun tryMatchLeftModifier(): Boolean {
        val char = wordLower[pos]
        val attaches = char in rule.modifiersAttachLeft || isNonspacingMark(char)
        if (!attaches) return false

        if (tokens.isNotEmpty()) {
            tokens.last().apply {
                surface += word[pos]
                endIdx = pos + 1
                isModifier = true
            }
        } else {
            tokens.add(
                SyllableToken(
                    surface = word[pos].toString(),
                    tokenClass = TokenClass.OTHER,
                    isModifier = true,
                    startIdx = pos,
                    endIdx = pos + 1,
                ),
            )
        }
        pos++
        return true
    }

    private fun tryMatchSeparator(): Boolean {
        val char = wordLower[pos]
        if (char !in rule.modifiersSeparators) return false

        tokens.add(
            SyllableToken(
                surface = word[pos].toString(),
                tokenClass = TokenClass.SEPARATOR,
                startIdx = pos,
                endIdx = pos + 1,
            ),
        )
        pos++
        return true
    }

    private fun tryMatchConsonantDigraph(): Boolean = tryMatchDigraph(rule.dontSplitDigraphs, TokenClass.CONSONANT)

    private fun tryMatchVowelDigraph(): Boolean = tryMatchDigraph(rule.digraphVowels, TokenClass.VOWEL)

    private fun tryMatchDigraph(
        source: Set<String>,
        tokenClass: TokenClass,
    ): Boolean {
        val end = letterGroups.matchEnd(pos, source)
        if (end != null) {
            tokens.add(
                SyllableToken(
                    surface = word.substring(pos, end),
                    tokenClass = tokenClass,
                    startIdx = pos,
                    endIdx = end,
                ),
            )
            pos = end
        }
        return end != null
    }

    private fun addSingleCharacterToken() {
        val char = wordLower[pos]
        val tokenClass = classifyLetter(char, rule) ?: TokenClass.OTHER
        tokens.add(
            SyllableToken(
                surface = word[pos].toString(),
                tokenClass = tokenClass,
                startIdx = pos,
                endIdx = pos + 1,
            ),
        )
        pos++
    }

    companion object {
        private fun classifyLetter(
            char: Char,
            rule: LanguageRule,
        ): TokenClass? =
            when {
                char in rule.vowels -> TokenClass.VOWEL
                char in rule.consonants -> TokenClass.CONSONANT
                else -> null
            }

        private fun recomposeCategoryFlips(
            word: String,
            rule: LanguageRule,
        ): String {
            val sb = StringBuilder()
            var i = 0
            while (i < word.length) {
                var end = i + 1
                while (end < word.length && isNonspacingMark(word[end])) end++
                if (end > i + 1) {
                    val composed = java.text.Normalizer.normalize(word.substring(i, end), java.text.Normalizer.Form.NFC)
                    if (composed.length == 1) {
                        val baseClass = classifyLetter(word[i].lowercaseChar(), rule)
                        val composedClass = classifyLetter(composed[0].lowercaseChar(), rule)
                        if (composedClass != null && composedClass != baseClass) {
                            sb.append(composed)
                            i = end
                            continue
                        }
                    }
                }
                sb.append(word[i])
                i++
            }
            return sb.toString()
        }
    }
}
