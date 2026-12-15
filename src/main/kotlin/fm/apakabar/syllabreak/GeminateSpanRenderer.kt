package fm.apakabar.syllabreak

internal class GeminateSpanRenderer(
    private val tokens: List<SyllableToken>,
    private val geminateSpans: List<LanguageRule.GeminateSpan>,
    private val softHyphen: String,
) {
    fun render(boundaries: List<Int>): String {
        val boundarySet = boundaries.toSet()
        val spanRanges = spanTokenRanges()
        val spansWithInternal = spansContainingAnyBoundary(spanRanges, boundarySet)
        val tokenToSpan = tokenToSpanIndex(spanRanges)

        val output = StringBuilder()
        var i = 0
        while (i < tokens.size) {
            val sIdx = tokenToSpan[i]
            if (sIdx != null && sIdx !in spansWithInternal) {
                val (first, last, compact) = spanRanges[sIdx]
                if (i == first && i in boundarySet) {
                    output.append(softHyphen)
                }
                output.append(compact)
                i = last + 1
            } else {
                if (i in boundarySet) {
                    output.append(softHyphen)
                }
                output.append(tokens[i].surface)
                i++
            }
        }
        return output.toString()
    }

    private data class TokenSpanRange(
        val first: Int,
        val last: Int,
        val compact: String,
    )

    private fun spanTokenRanges(): List<TokenSpanRange> {
        val ranges = mutableListOf<TokenSpanRange>()
        for (span in geminateSpans) {
            val end = span.start + span.length
            var first: Int? = null
            var last: Int? = null
            tokens.forEachIndexed { i, token ->
                if (token.startIdx >= span.start && token.endIdx <= end) {
                    if (first == null) first = i
                    last = i
                }
            }
            if (first != null && last != null) {
                ranges.add(TokenSpanRange(first, last, span.compactOriginal))
            }
        }
        return ranges
    }

    private fun spansContainingAnyBoundary(
        ranges: List<TokenSpanRange>,
        boundarySet: Set<Int>,
    ): Set<Int> {
        val result = mutableSetOf<Int>()
        ranges.forEachIndexed { sIdx, range ->
            for (b in boundarySet) {
                if (b > range.first && b <= range.last) {
                    result.add(sIdx)
                    break
                }
            }
        }
        return result
    }

    private fun tokenToSpanIndex(ranges: List<TokenSpanRange>): Map<Int, Int> {
        val mapping = mutableMapOf<Int, Int>()
        ranges.forEachIndexed { sIdx, range ->
            for (t in range.first..range.last) {
                mapping[t] = sIdx
            }
        }
        return mapping
    }
}
