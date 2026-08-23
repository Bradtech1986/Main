package com.bradguard.child.detection

import com.bradguard.child.data.db.KeywordEntity
import com.bradguard.common.KeywordCategory

data class KeywordHit(val term: String, val category: KeywordCategory)

/**
 * Simple, explainable keyword matching: single-word terms match on word
 * boundaries (so "ass" doesn't fire inside "assignment"), multi-word phrases
 * match as a plain substring. Good enough for a configurable watch-list;
 * it is not meant to be a sophisticated NLP classifier.
 */
class KeywordMatcher(private val keywords: List<KeywordEntity>) {

    private val compiled: List<Pair<KeywordEntity, Regex>> = keywords
        .filter { it.enabled && it.term.isNotBlank() }
        .map { it to buildPattern(it.term) }

    fun findMatches(text: String): List<KeywordHit> {
        if (text.isBlank() || compiled.isEmpty()) return emptyList()
        val hits = mutableListOf<KeywordHit>()
        for ((entity, pattern) in compiled) {
            if (pattern.containsMatchIn(text)) {
                hits += KeywordHit(entity.term, entity.category)
            }
        }
        return hits
    }

    private fun buildPattern(term: String): Regex {
        val trimmed = term.trim()
        val escaped = Regex.escape(trimmed)
        val pattern = if (trimmed.contains(' ')) escaped else "\\b$escaped\\b"
        return Regex(pattern, setOf(RegexOption.IGNORE_CASE))
    }
}
