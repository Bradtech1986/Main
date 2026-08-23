package com.bradguard.child.detection

import com.bradguard.child.data.db.KeywordEntity
import com.bradguard.common.KeywordCategory

/**
 * Starter watch-list seeded on first launch. Parents can add, edit, or
 * remove terms from the in-app keyword settings screen - this is only a
 * reasonable default, not a complete list.
 */
object DefaultKeywords {

    fun seedList(): List<KeywordEntity> = buildList {
        addAll(terms(KeywordCategory.BULLYING) {
            listOf(
                "kill yourself", "kys", "nobody likes you", "you're worthless",
                "everyone hates you", "loser", "just die", "you should die",
                "hope you die", "no one would miss you",
            )
        })
        addAll(terms(KeywordCategory.SEXUAL) {
            listOf(
                "send nudes", "send pics", "nude pic", "sexy pic", "sext",
                "hookup", "hook up tonight", "show me your body", "take your clothes off",
            )
        })
        addAll(terms(KeywordCategory.ABUSIVE) {
            listOf(
                "shut up you", "you're pathetic", "worthless piece of",
                "i'll hurt you", "i'm going to hurt you", "you deserve to get hurt",
            )
        })
        addAll(terms(KeywordCategory.MEETUP_REQUEST) {
            listOf(
                "meet up in person", "meet me at", "come over when your parents",
                "pick you up after school", "let's meet somewhere", "sneak out",
                "meet me alone",
            )
        })
        addAll(terms(KeywordCategory.LOCATION_QUESTION) {
            listOf(
                "where do you live", "what's your address", "send me your location",
                "where are you right now", "what school do you go to",
                "are your parents home",
            )
        })
        addAll(terms(KeywordCategory.SECRECY) {
            listOf(
                "don't tell your parents", "don't tell mom", "don't tell dad",
                "keep this a secret", "delete this after you read it",
                "our little secret", "don't tell anyone about us",
            )
        })
    }

    private inline fun terms(category: KeywordCategory, block: () -> List<String>): List<KeywordEntity> =
        block().map { KeywordEntity(term = it, category = category, enabled = true) }
}
