// ============================================================================
// PalmSection.kt - Data model and parser for palm reading sections
// ============================================================================
package com.example.palmistryshowcase.data

import java.util.UUID

data class PalmSection(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val rating: String,
    val content: String
)

/**
 * Parses the markdown-style palm reading into structured sections
 * Ported from iOS PalmSection.swift
 */
fun parsePalmReading(text: String): List<PalmSection> {
    val sections = mutableListOf<PalmSection>()

    // 🔍 MARKED: Lines to filter out (not detected by best.pt YOLO model)
    val excludedLines = setOf("太陽線", "財運線", "結婚線")

    // Split by ### headers
    val components = text.split("###")

    for (component in components) {
        val trimmed = component.trim()
        if (trimmed.isEmpty()) continue

        // Split into lines
        val lines = trimmed.split("\n")
        if (lines.isEmpty()) continue

        val title = lines[0].trim()

        // 🔍 MARKED: Skip excluded lines
        if (excludedLines.contains(title)) continue

        // Check if this section has a rating line (stars or 特になし)
        var rating = ""
        var contentStartIndex = 1

        if (lines.size >= 2) {
            val possibleRating = lines[1].trim()

            // Check if line 2 contains stars or 特になし
            if (possibleRating.contains("★") || possibleRating.contains("☆") ||
                possibleRating.contains("🌙") || possibleRating == "特になし") {
                rating = possibleRating
                contentStartIndex = 2

                // Convert 特になし to empty stars
                if (rating == "特になし") {
                    rating = "☆☆☆☆☆"
                }
            }
        }

        // Remove stars from まとめとアドバイス
        if (title == "まとめとアドバイス") {
            rating = ""
        }

        var content = lines.drop(contentStartIndex)
            .joinToString("\n")
            .trim()

        // If 特徴的なサイン section has no meaningful content, provide a default description
        if (title == "特徴的なサイン") {
            val normalized = content
                .replace("\n", "")
                .trim()
            if (normalized.isEmpty() || normalized == "..." ||
                normalized == "特になし" || normalized == "特になし。") {
                content = "この写真では M字や丘の特大ふくらみなどの強いサインは目立たない印象。全体としては穏やかで、地に足ついた性格と、協調性が持ち味のタイプかも。"
            }
        }

        val section = PalmSection(
            title = title,
            rating = rating,
            content = content
        )
        sections.add(section)
    }

    return sections
}