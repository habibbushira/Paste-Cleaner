package com.habib.pastecleaner

enum class CleanPreset(
    val label: String,
    val description: String,
    val icon: Int
) {
    PDF("PDF Text", "Fix breaks & hyphens", R.drawable.ic_pdf),
    LINES("Remove Line Breaks", "Join fragmented lines", R.drawable.ic_lines),
    SPACES("Fix Spacing", "Collapse extra spaces", R.drawable.ic_spaces),
    CODE_DATA("Code / Data", "Strip smart quotes & symbols", R.drawable.ic_code)
}
