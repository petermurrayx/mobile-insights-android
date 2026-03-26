package com.example.palmistryshowcase.util

data class PalmSection(val title: String, val rating: String, val content: String)

fun parsePalmReading(text: String): List<PalmSection> {
    if (text.isBlank()) return emptyList()
    return text.split("###").mapNotNull { block ->
        val lines = block.trim().lines()
        if (lines.isEmpty()) return@mapNotNull null
        val title = lines[0].trim()
        var rating = ""
        var start = 1
        if (lines.size > 1) {
            val r = lines[1].trim()
            if (r.contains("★") || r.contains("☆") || r.contains("🌙")) {
                rating = if (r == "特になし") "☆☆☆☆☆" else r
                start = 2
            }
        }
        val content = lines.drop(start).joinToString("\n").trim().ifEmpty {
            if (title == "特徴的なサイン")
                "この写真では M字や丘の特大ふくらみなどの強いサインは目立たない印象。全体としては穏やかで協調性が持ち味のタイプかも。"
            else ""
        }
        PalmSection(title, rating, content)
    }
}
