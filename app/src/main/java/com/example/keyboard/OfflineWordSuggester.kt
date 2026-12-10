package com.example.keyboard

/**
 * Ultra-lightweight, 100% offline Myanmar & English word suggestion engine.
 * Zero network calls, zero ML model overhead, sub-millisecond prefix matching.
 */
object OfflineWordSuggester {

    private val defaultMyanmarSuggestions = listOf(
        "မင်္ဂလာပါ",
        "ကျေးဇူးတင်ပါတယ်",
        "ဟုတ်ကဲ့",
        "ကောင်းပါတယ်",
        "နေကောင်းလား",
        "အဆင်ပြေလား",
        "မြန်မာ"
    )

    private val myanmarDictionary = listOf(
        // Everyday greetings & polite phrases
        "မင်္ဂလာပါ", "ကျေးဇူးတင်ပါတယ်", "ကျေးဇူးပါ", "ဟုတ်ကဲ့", "ဟုတ်ပါတယ်",
        "မဟုတ်ပါဘူး", "ကောင်းပါတယ်", "နေကောင်းလား", "နေကောင်းပါတယ်",
        "အဆင်ပြေလား", "အဆင်ပြေပါတယ်", "တောင်းပန်ပါတယ်", "ကိစ္စမရှိပါဘူး",
        "ရပါတယ်", "မရပါဘူး", "ခဏနေဦး", "ခဏစောင့်ပါ", "နောက်မှတွေ့မယ်",
        "ဂရုစိုက်ပါ", "ကောင်းသောနေ့ပါ", "ကောင်းသောညပါ", "အိပ်မက်လှလှမက်ပါစေ",
        // Pronouns & people
        "ကျွန်တော်", "ကျွန်မ", "သင်", "မင်း", "သူ", "သူမ", "သူတို့",
        "ကျွန်တော်တို့", "မိသားစု", "အမေ", "အဖေ", "အစ်ကို", "အစ်မ",
        "ညီလေး", "ညီမလေး", "သူငယ်ချင်း", "ဆရာ", "ဆရာမ", "လူကြီး", "ကလေး",
        // Common verbs & actions
        "သွားမယ်", "သွားနေတယ်", "လာမယ်", "လာနေတယ်", "စားပြီးပြီလား",
        "စားပြီးပါပြီ", "သောက်မယ်", "အိပ်မယ်", "လုပ်နေတယ်", "လုပ်မယ်",
        "ဘာလုပ်နေလဲ", "ဘယ်သွားမလဲ", "ဘယ်မှာလဲ", "ဘယ်အချိန်လဲ", "ဘာဖြစ်လို့လဲ",
        "သိတယ်", "မသိဘူး", "နားလည်တယ်", "နားမလည်ဘူး", "ကြိုက်တယ်",
        "မကြိုက်ဘူး", "ချစ်တယ်", "လွမ်းတယ်", "ပျော်တယ်", "ဝမ်းသာပါတယ်",
        "စိတ်မပူပါနဲ့", "ကူညီပါ", "ပြောပါ", "ပြောပြပါ", "ဖတ်နေတယ်",
        "ရေးနေတယ်", "ကြည့်နေတယ်", "နားထောင်နေတယ်", "ဝယ်မယ်", "ပို့လိုက်မယ်",
        "ဖုန်းဆက်မယ်", "စာပို့လိုက်မယ်", "တွေ့မယ်", "ပြန်လာမယ်", "စတင်မယ်",
        // Time & days
        "ဒီနေ့", "မနက်ဖြန်", "မနေ့က", "အခု", "မနက်", "နေ့လယ်", "ညနေ", "ည",
        "တနင်္လာ", "အင်္ဂါ", "ဗုဒ္ဓဟူး", "ကြာသပတေး", "သောကြာ", "စနေ", "တနင်္ဂနွေ",
        "အချိန်", "နာရီ", "မိနစ်", "နေ့စဉ်", "အမြဲတမ်း", "တစ်ခါတလေ",
        // Places & culture
        "မြန်မာ", "မြန်မာနိုင်ငံ", "မြန်မာစာ", "ရန်ကုန်", "မန္တလေး", "ပုဂံ",
        "နေပြည်တော်", "တောင်ကြီး", "အင်းလေး", "မော်လမြိုင်", "ပဲခူး",
        "အိမ်", "ရုံး", "ကျောင်း", "ဈေး", "ဆိုင်", "လမ်း", "မြို့", "ရွာ",
        // Food & daily life
        "ထမင်း", "ဟင်း", "မုန့်ဟင်းခါး", "လက်ဖက်သုပ်", "လက်ဖက်ရည်", "ကော်ဖီ",
        "ရေ", "အစားအစာ", "အလုပ်", "စာအုပ်", "ဖုန်း", "ကွန်ပျူတာ", "ကား",
        "ငွေ", "ဈေးနှုန်း", "သတင်း", "ရာသီဥတု", "မိုးရွာနေတယ်", "နေပူတယ်",
        // Connectors & modifiers
        "နှင့်", "လည်း", "တော့", "ပြီး", "ပြီးတော့", "ဒါပေမဲ့", "ကြောင့်",
        "အတွက်", "အကြောင်း", "အားလုံး", "တစ်ခု", "နှစ်ခု", "များများ", "နည်းနည်း",
        "အရမ်း", "တကယ်", "သေချာတယ်", "မြန်မြန်", "ဖြည်းဖြည်း", "လှတယ်",
        "ကောင်းတယ်", "အသစ်", "အဟောင်း", "ကြီးတယ်", "သေးတယ်", "လွယ်တယ်", "ခက်တယ်"
    )

    private val defaultEnglishSuggestions = listOf(
        "Hello", "Thanks", "Myanmar", "Good", "Okay", "Please"
    )

    private val englishDictionary = listOf(
        "hello", "thanks", "thank", "please", "sorry", "good", "morning", "evening",
        "night", "great", "awesome", "okay", "yes", "sure", "welcome", "friend",
        "family", "today", "tomorrow", "yesterday", "always", "never", "maybe",
        "about", "after", "before", "because", "between", "could", "should", "would",
        "where", "when", "what", "which", "while", "with", "without", "work", "home",
        "school", "office", "phone", "message", "email", "send", "reply", "call",
        "meeting", "time", "ready", "coming", "going", "eating", "working", "myanmar",
        "yangon", "mandalay", "fast", "unicode", "keyboard", "offline", "simple"
    )

    /**
     * Returns the raw character count before cursor belonging to the active token (including any
     * temporary pending marker) so applying a suggestion replaces the full typed fragment cleanly.
     */
    fun extractRawTokenLength(textBeforeCursor: String): Int {
        if (textBeforeCursor.isEmpty()) return 0
        var i = textBeforeCursor.length - 1
        while (i >= 0) {
            val ch = textBeforeCursor[i]
            if (ch.isWhitespace() || ch == '\u104A' || ch == '\u104B' || ch in ",.!?;:()[]\"'") {
                break
            }
            i--
        }
        return textBeforeCursor.length - (i + 1)
    }

    /**
     * Extracts the active word token immediately before the cursor, stripped of any temporary
     * pending visual marker.
     */
    fun extractCurrentToken(textBeforeCursor: String): String {
        val rawLen = extractRawTokenLength(textBeforeCursor)
        if (rawLen == 0) return ""
        return textBeforeCursor
            .substring(textBeforeCursor.length - rawLen)
            .replace(MyanmarUnicodeEngine.PENDING_MARKER.toString(), "")
    }

    fun isWordBoundaryDelimiter(incoming: String): Boolean {
        if (incoming.isEmpty()) return false
        return incoming.all { ch ->
            ch.isWhitespace() || ch == '\u104A' || ch == '\u104B' || ch in ",.!?;:()[]\"'"
        }
    }

    /**
     * Extracts the word immediately before a newly typed delimiter so it can be remembered locally.
     */
    fun extractCompletedWord(textBeforeDelimiter: String): String {
        return extractCurrentToken(textBeforeDelimiter)
    }

    private fun isMyanmarWord(word: String): Boolean =
        word.any { it in '\u1000'..'\u109F' }

    fun suggest(
        textBeforeCursor: String,
        isMyanmarMode: Boolean,
        learnedWords: List<com.example.data.LearnedWord> = emptyList(),
        maxResults: Int = 6
    ): List<String> {
        val token = extractCurrentToken(textBeforeCursor)
        val filteredLearned = learnedWords
            .asSequence()
            .map { it.word }
            .filter { word -> if (isMyanmarMode) isMyanmarWord(word) else !isMyanmarWord(word) }

        if (token.isEmpty()) {
            val frequentLearned = learnedWords
                .asSequence()
                .filter { it.count >= 2 }
                .map { it.word }
                .filter { word -> if (isMyanmarMode) isMyanmarWord(word) else !isMyanmarWord(word) }
                .take(3)
                .toList()
            val defaults = if (isMyanmarMode) defaultMyanmarSuggestions else defaultEnglishSuggestions
            return (frequentLearned + defaults).distinct().take(maxResults)
        }

        return if (isMyanmarMode) {
            val learnedPrefix = filteredLearned
                .filter { it.startsWith(token) && it != token }
            val dictPrefix = myanmarDictionary
                .asSequence()
                .filter { it.startsWith(token) && it != token }
            val prefixMatches = (learnedPrefix + dictPrefix).distinct().take(maxResults).toList()
            if (prefixMatches.isNotEmpty()) {
                prefixMatches
            } else {
                val learnedSub = filteredLearned.filter { it.contains(token) && it != token }
                val dictSub = myanmarDictionary.asSequence().filter { it.contains(token) && it != token }
                (learnedSub + dictSub).distinct().take(maxResults).toList()
            }
        } else {
            val lower = token.lowercase()
            val capitalize = token.firstOrNull()?.isUpperCase() == true
            val learnedPrefix = filteredLearned
                .filter { it.lowercase().startsWith(lower) && it.lowercase() != lower }
                .map { word -> if (capitalize) word.replaceFirstChar { it.uppercase() } else word }
            val dictPrefix = englishDictionary
                .asSequence()
                .filter { it.startsWith(lower) && it != lower }
                .map { word -> if (capitalize) word.replaceFirstChar { it.uppercase() } else word }
            (learnedPrefix + dictPrefix).distinctBy { it.lowercase() }.take(maxResults).toList()
        }
    }
}
