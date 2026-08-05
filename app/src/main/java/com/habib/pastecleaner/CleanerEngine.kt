package com.habib.pastecleaner

object CleanerEngine {

    data class CleanResult(
        val original: String,
        val cleaned: String,
        val charsBefore: Int,
        val charsAfter: Int,
        val percentCleaned: Int
    )

    fun clean(text: String, preset: CleanPreset): CleanResult {
        val cleaned = when (preset) {
            CleanPreset.PDF       -> cleanPdf(text)
            CleanPreset.LINES     -> removeLineBreaks(text)
            CleanPreset.SPACES    -> fixSpacing(text)
            CleanPreset.CODE_DATA -> fixCodeText(text)
        }
        val before = text.length
        val after = cleaned.length
        val percent = if (before > 0) ((before - after) * 100 / before).coerceAtLeast(0) else 0
        return CleanResult(text, cleaned, before, after, percent)
    }

    // ── Preset implementations ─────────────────────────────────────────────

    /**
     * PDF Text: rejoins mid-sentence line breaks, fixes hyphenated word splits,
     * collapses whitespace, normalises paragraph gaps.
     */
    private fun cleanPdf(text: String): String = text
        .replace(Regex("(\\w)-\\n(\\w)"), "$1$2")                          // re-join hyphenated splits: "inter-\nface" → "interface"
        .replace(Regex("([a-z,;:])\\n([a-zA-Z\\(\"'])"), "$1 $2")          // mid-sentence break → space
        .replace(Regex("[ \\t]{2,}"), " ")                                  // multiple spaces → one
        .replace(Regex("\\n{3,}"), "\n\n")                                  // 3+ blank lines → 2
        .replace(Regex("[ \\t]+$", RegexOption.MULTILINE), "")             // trailing whitespace per line
        .trim()

    /**
     * Remove Line Breaks: collapses all single newlines into spaces,
     * keeps paragraph gaps (double newlines).
     */
    private fun removeLineBreaks(text: String): String = text
        .replace("\r\n", "\n")
        .replace("\r", "\n")
        .replace(Regex("([^\\n])\\n([^\\n])"), "$1 $2")                    // single newline → space
        .replace(Regex(" {2,}"), " ")                                       // dedup spaces
        .replace(Regex("\\n{2,}"), "\n\n")                                  // normalise paragraph gaps
        .trim()

    /**
     * Fix Spacing: strips leading/trailing space per line,
     * collapses multiple spaces/tabs, normalises blank lines.
     */
    private fun fixSpacing(text: String): String = text
        .replace(Regex("[ \\t]{2,}"), " ")
        .replace(Regex("^[ \\t]+", RegexOption.MULTILINE), "")
        .replace(Regex("[ \\t]+$", RegexOption.MULTILINE), "")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    /**
     * Code / Data: replaces all typographic / Unicode characters that break
     * code — smart quotes, dashes, ellipsis, zero-width chars, BOM, etc.
     */
    private fun fixCodeText(text: String): String = text
        // Zero-width / invisible chars
        .replace("\u200B", "").replace("\u200C", "").replace("\u200D", "")
        .replace("\uFEFF", "").replace("\u00AD", "")
        // Smart double quotes → straight
        .replace("\u201C", "\"").replace("\u201D", "\"")
        .replace("\u00AB", "\"").replace("\u00BB", "\"")
        // Smart single quotes / apostrophe → straight
        .replace("\u2018", "'").replace("\u2019", "'")
        .replace("\u201A", "'").replace("\u201B", "'")
        // Dashes → hyphen-minus
        .replace("\u2013", "-").replace("\u2014", "-")
        .replace("\u2012", "-").replace("\u2015", "-")
        // Ellipsis → three dots
        .replace("\u2026", "...")
        // Non-breaking space → regular space
        .replace("\u00A0", " ")
        // Collapse multiple spaces
        .replace(Regex("[ \\t]{2,}"), " ")
        .trim()
}
