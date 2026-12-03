package com.example.voicejournal.bible.domain

data class BibleReference(
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val startVerse: Int,
    val endVerse: Int,
    val startIndex: Int,
    val endIndex: Int,
    val rawText: String
) {
    val displayLabel: String
        get() = if (endVerse > startVerse) {
            "$bookName $chapter:$startVerse-$endVerse"
        } else {
            "$bookName $chapter:$startVerse"
        }
}

/**
 * Parses Bible references out of free-form note text.
 *
 * Matches variations like:
 * - "john 2:3;", "John 2:3", "JOHN 2:3", "john2:3"
 * - "1 John 4:8", "1john4:8", "1 Cor 13:4-7", "Ps. 23:1-6"
 * - "Rom 8:28–30", "Song of Songs 2:4"
 *
 * Trailing punctuation such as `;`, `.`, `,`, `)` is excluded from `[startIndex, endIndex)`
 * so underlined links stay crisp. Chapter numbers are validated against [BibleBookCatalog]
 * and verse numbers must be >= 1 (e.g., rejects "Mark 12:00" or "John 99:1").
 */
object BibleReferenceParser {

    // Guard against matching super-short ambiguous 2-letter aliases like "so", "is", "he", "am", "in"
    // unless followed directly by chapter:verse with clear word boundaries.
    // Even with chapter:verse, exclude common English words that are 2-letter book aliases
    // ("is", "so", "he", "am", "go", "ex", "la", "or") when preceded by ordinary prose?
    // Wait: "He 2:3" vs "Heb 2:3" — requiring `:` (chapter:verse) already makes prose collisions
    // extremely rare, and we explicitly exclude the ambiguous 2-letter words "is", "am", "so", "he", "ro", "re"
    // from bare matching so prose like "time is 2:30" never turns into "Isaiah 2:30"!
    private val AMBIGUOUS_SHORT_ALIASES = setOf(
        "is", "am", "so", "he", "re", "ro", "ru", "co", "da", "es", "ex", "ga", "ge", "gn",
        "ho", "jb", "jd", "je", "jg", "jl", "jo", "jr", "la", "le", "lk", "lv", "mc", "mk",
        "ml", "mr", "mt", "na", "nb", "ne", "nm", "nu", "ob", "pm", "pp", "pr", "rm", "rv",
        "ti", "zc", "zp", "ac", "hb", "hg", "jn"
    )

    private val referenceRegex: Regex by lazy {
        val bookPattern = BibleBookCatalog.sortedAliasesLongestFirst
            .filter { alias ->
                val cleaned = alias.lowercase().replace(".", "").trim()
                cleaned !in AMBIGUOUS_SHORT_ALIASES
            }
            .joinToString("|") { alias ->
                Regex.escape(alias).replace("\\ ", "\\s+")
            }

        // Matches:
        //  (?<![A-Za-z0-9])  - not immediately preceded by letter/digit
        //  (bookPattern)     - canonical book name or alias (longest-first so "1 John" beats "John")
        //  \.?               - optional abbreviation period (e.g. "Gen." or "Ps.")
        //  \s*               - optional whitespace (supports BOTH "john 2:3" and "john2:3")
        //  (\d{1,3})         - chapter number
        //  \s*:\s*           - colon separator
        //  (\d{1,3})         - start verse
        //  (?:\s*[-–—]\s*(\d{1,3}))? - optional verse range (hyphen, en-dash, em-dash)
        //  (?![0-9])         - not followed by another digit
        Regex(
            pattern = """(?<![A-Za-z0-9])($bookPattern)\.?\s*(\d{1,3})\s*:\s*(\d{1,3})(?:\s*[-–—]\s*(\d{1,3}))?(?![0-9])""",
            option = RegexOption.IGNORE_CASE
        )
    }

    fun findAll(text: CharSequence): List<BibleReference> {
        if (text.length < 4 || !text.contains(':')) return emptyList()
        val results = mutableListOf<BibleReference>()

        for (match in referenceRegex.findAll(text)) {
            val rawBook = match.groupValues[1]
            val chapter = match.groupValues[2].toIntOrNull() ?: continue
            val startVerse = match.groupValues[3].toIntOrNull() ?: continue
            val rawEndVerse = match.groupValues[4].toIntOrNull()

            val book = BibleBookCatalog.findByAlias(rawBook) ?: continue
            if (chapter !in 1..book.chapterCount) continue
            // Reject ":00" (clock times like "Mark 12:00") and implausible verse numbers (> 176, Psalm 119 max)
            if (startVerse < 1 || startVerse > 176) continue
            // Reject leading zero two-digit minutes like "12:05" when startVerse raw text starts with '0'
            if (match.groupValues[3].startsWith("0")) continue

            val endVerse = when {
                rawEndVerse == null -> startVerse
                rawEndVerse in startVerse..176 -> rawEndVerse
                else -> startVerse
            }

            val startIdx = match.range.first
            val endIdx = match.range.last + 1

            // Avoid overlapping spans
            if (results.isNotEmpty() && startIdx < results.last().endIndex) continue

            results.add(
                BibleReference(
                    bookId = book.id,
                    bookName = book.name,
                    chapter = chapter,
                    startVerse = startVerse,
                    endVerse = endVerse,
                    startIndex = startIdx,
                    endIndex = endIdx,
                    rawText = text.subSequence(startIdx, endIdx).toString()
                )
            )
        }
        return results
    }

    /**
     * Parses a single standalone reference string (e.g. from search input like "matthew 3" or "john 2:3").
     */
    fun parseSingleOrChapter(query: String): BibleReference? {
        val exact = findAll(query).firstOrNull()
        if (exact != null) return exact

        val trimmed = query.trim()
        val chapterOnlyRegex = Regex("""^([1-3]?\s*[A-Za-z][A-Za-z\s.]+?)\s*(\d{1,3})$""")
        val m = chapterOnlyRegex.matchEntire(trimmed) ?: return null
        val book = BibleBookCatalog.findByAlias(m.groupValues[1]) ?: return null
        val chapter = m.groupValues[2].toIntOrNull() ?: return null
        if (chapter !in 1..book.chapterCount) return null
        return BibleReference(
            bookId = book.id,
            bookName = book.name,
            chapter = chapter,
            startVerse = 1,
            endVerse = 1,
            startIndex = 0,
            endIndex = trimmed.length,
            rawText = trimmed
        )
    }
}
