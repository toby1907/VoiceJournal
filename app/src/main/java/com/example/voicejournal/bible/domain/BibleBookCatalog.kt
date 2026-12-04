package com.example.voicejournal.bible.domain

enum class BibleTestament(val label: String) {
    OLD("Old Testament"),
    NEW("New Testament")
}

data class BibleBook(
    val id: Int, // Canonical 1..66 (1 = Genesis .. 66 = Revelation)
    val name: String,
    val testament: BibleTestament,
    val chapterCount: Int,
    val aliases: List<String>
) {
    val testamentBookNumber: Int
        get() = if (testament == BibleTestament.OLD) id else id - 39
}

object BibleBookCatalog {

    val books: List<BibleBook> = listOf(
        // Old Testament (1..39)
        BibleBook(1, "Genesis", BibleTestament.OLD, 50, listOf("Genesis", "Gen", "Ge", "Gn")),
        BibleBook(2, "Exodus", BibleTestament.OLD, 40, listOf("Exodus", "Exod", "Exo", "Ex")),
        BibleBook(3, "Leviticus", BibleTestament.OLD, 27, listOf("Leviticus", "Lev", "Le", "Lv")),
        BibleBook(4, "Numbers", BibleTestament.OLD, 36, listOf("Numbers", "Num", "Nu", "Nm", "Nb")),
        BibleBook(5, "Deuteronomy", BibleTestament.OLD, 34, listOf("Deuteronomy", "Deut", "Deu", "Dt")),
        BibleBook(6, "Joshua", BibleTestament.OLD, 24, listOf("Joshua", "Josh", "Jos", "Jsh")),
        BibleBook(7, "Judges", BibleTestament.OLD, 21, listOf("Judges", "Judg", "Jdg", "Jg", "Jdgs")),
        BibleBook(8, "Ruth", BibleTestament.OLD, 4, listOf("Ruth", "Rth", "Ru")),
        BibleBook(9, "1 Samuel", BibleTestament.OLD, 31, listOf("1 Samuel", "1Samuel", "1 Sam", "1Sam", "1 Sa", "1Sa", "I Samuel", "I Sam", "First Samuel")),
        BibleBook(10, "2 Samuel", BibleTestament.OLD, 24, listOf("2 Samuel", "2Samuel", "2 Sam", "2Sam", "2 Sa", "2Sa", "II Samuel", "II Sam", "Second Samuel")),
        BibleBook(11, "1 Kings", BibleTestament.OLD, 22, listOf("1 Kings", "1Kings", "1 Kgs", "1Kgs", "1 Ki", "1Ki", "I Kings", "I Kgs", "First Kings")),
        BibleBook(12, "2 Kings", BibleTestament.OLD, 25, listOf("2 Kings", "2Kings", "2 Kgs", "2Kgs", "2 Ki", "2Ki", "II Kings", "II Kgs", "Second Kings")),
        BibleBook(13, "1 Chronicles", BibleTestament.OLD, 29, listOf("1 Chronicles", "1Chronicles", "1 Chron", "1Chron", "1 Chr", "1Chr", "1 Ch", "1Ch", "I Chronicles", "I Chr")),
        BibleBook(14, "2 Chronicles", BibleTestament.OLD, 36, listOf("2 Chronicles", "2Chronicles", "2 Chron", "2Chron", "2 Chr", "2Chr", "2 Ch", "2Ch", "II Chronicles", "II Chr")),
        BibleBook(15, "Ezra", BibleTestament.OLD, 10, listOf("Ezra", "Ezr", "Ez")),
        BibleBook(16, "Nehemiah", BibleTestament.OLD, 13, listOf("Nehemiah", "Neh", "Ne")),
        BibleBook(17, "Esther", BibleTestament.OLD, 10, listOf("Esther", "Esth", "Est", "Es")),
        BibleBook(18, "Job", BibleTestament.OLD, 42, listOf("Job", "Jb")),
        BibleBook(19, "Psalms", BibleTestament.OLD, 150, listOf("Psalms", "Psalm", "Pslm", "Psa", "Psm", "Pss", "Ps")),
        BibleBook(20, "Proverbs", BibleTestament.OLD, 31, listOf("Proverbs", "Proverb", "Prov", "Pro", "Prv", "Pr")),
        BibleBook(21, "Ecclesiastes", BibleTestament.OLD, 12, listOf("Ecclesiastes", "Eccles", "Eccle", "Eccl", "Ecc", "Qoh")),
        BibleBook(22, "Song of Solomon", BibleTestament.OLD, 8, listOf("Song of Solomon", "Song of Songs", "Song", "SOS", "So", "Cant", "Canticles")),
        BibleBook(23, "Isaiah", BibleTestament.OLD, 66, listOf("Isaiah", "Isa", "Is")),
        BibleBook(24, "Jeremiah", BibleTestament.OLD, 52, listOf("Jeremiah", "Jer", "Je", "Jr")),
        BibleBook(25, "Lamentations", BibleTestament.OLD, 5, listOf("Lamentations", "Lam", "La")),
        BibleBook(26, "Ezekiel", BibleTestament.OLD, 48, listOf("Ezekiel", "Ezek", "Eze", "Ezk")),
        BibleBook(27, "Daniel", BibleTestament.OLD, 12, listOf("Daniel", "Dan", "Da", "Dn")),
        BibleBook(28, "Hosea", BibleTestament.OLD, 14, listOf("Hosea", "Hos", "Ho")),
        BibleBook(29, "Joel", BibleTestament.OLD, 3, listOf("Joel", "Joe", "Jl")),
        BibleBook(30, "Amos", BibleTestament.OLD, 9, listOf("Amos", "Amo", "Am")),
        BibleBook(31, "Obadiah", BibleTestament.OLD, 1, listOf("Obadiah", "Obad", "Ob")),
        BibleBook(32, "Jonah", BibleTestament.OLD, 4, listOf("Jonah", "Jon", "Jnh")),
        BibleBook(33, "Micah", BibleTestament.OLD, 7, listOf("Micah", "Mic", "Mc")),
        BibleBook(34, "Nahum", BibleTestament.OLD, 3, listOf("Nahum", "Nah", "Na")),
        BibleBook(35, "Habakkuk", BibleTestament.OLD, 3, listOf("Habakkuk", "Hab", "Hb")),
        BibleBook(36, "Zephaniah", BibleTestament.OLD, 3, listOf("Zephaniah", "Zeph", "Zep", "Zp")),
        BibleBook(37, "Haggai", BibleTestament.OLD, 2, listOf("Haggai", "Hag", "Hg")),
        BibleBook(38, "Zechariah", BibleTestament.OLD, 14, listOf("Zechariah", "Zech", "Zec", "Zc")),
        BibleBook(39, "Malachi", BibleTestament.OLD, 4, listOf("Malachi", "Mal", "Ml")),

        // New Testament (40..66)
        BibleBook(40, "Matthew", BibleTestament.NEW, 28, listOf("Matthew", "Matt", "Mat", "Mt")),
        BibleBook(41, "Mark", BibleTestament.NEW, 16, listOf("Mark", "Mrk", "Mar", "Mk", "Mr")),
        BibleBook(42, "Luke", BibleTestament.NEW, 24, listOf("Luke", "Luk", "Lk")),
        BibleBook(43, "John", BibleTestament.NEW, 21, listOf("John", "Joh", "Jhn", "Jn")),
        BibleBook(44, "Acts", BibleTestament.NEW, 28, listOf("Acts", "Act", "Ac")),
        BibleBook(45, "Romans", BibleTestament.NEW, 16, listOf("Romans", "Rom", "Ro", "Rm")),
        BibleBook(46, "1 Corinthians", BibleTestament.NEW, 16, listOf("1 Corinthians", "1Corinthians", "1 Cor", "1Cor", "1 Co", "1Co", "I Corinthians", "I Cor", "First Corinthians")),
        BibleBook(47, "2 Corinthians", BibleTestament.NEW, 13, listOf("2 Corinthians", "2Corinthians", "2 Cor", "2Cor", "2 Co", "2Co", "II Corinthians", "II Cor", "Second Corinthians")),
        BibleBook(48, "Galatians", BibleTestament.NEW, 6, listOf("Galatians", "Gal", "Ga")),
        BibleBook(49, "Ephesians", BibleTestament.NEW, 6, listOf("Ephesians", "Eph", "Ephes")),
        BibleBook(50, "Philippians", BibleTestament.NEW, 4, listOf("Philippians", "Phil", "Php", "Pp")),
        BibleBook(51, "Colossians", BibleTestament.NEW, 4, listOf("Colossians", "Col", "Co")),
        BibleBook(52, "1 Thessalonians", BibleTestament.NEW, 5, listOf("1 Thessalonians", "1Thessalonians", "1 Thess", "1Thess", "1 Thes", "1Thes", "1 Th", "1Th", "I Thessalonians", "I Thess")),
        BibleBook(53, "2 Thessalonians", BibleTestament.NEW, 3, listOf("2 Thessalonians", "2Thessalonians", "2 Thess", "2Thess", "2 Thes", "2Thes", "2 Th", "2Th", "II Thessalonians", "II Thess")),
        BibleBook(54, "1 Timothy", BibleTestament.NEW, 6, listOf("1 Timothy", "1Timothy", "1 Tim", "1Tim", "1 Ti", "1Ti", "I Timothy", "I Tim")),
        BibleBook(55, "2 Timothy", BibleTestament.NEW, 4, listOf("2 Timothy", "2Timothy", "2 Tim", "2Tim", "2 Ti", "2Ti", "II Timothy", "II Tim")),
        BibleBook(56, "Titus", BibleTestament.NEW, 3, listOf("Titus", "Tit", "Ti")),
        BibleBook(57, "Philemon", BibleTestament.NEW, 1, listOf("Philemon", "Philem", "Phm", "Pm")),
        BibleBook(58, "Hebrews", BibleTestament.NEW, 13, listOf("Hebrews", "Heb", "He")),
        BibleBook(59, "James", BibleTestament.NEW, 5, listOf("James", "Jas", "Jm")),
        BibleBook(60, "1 Peter", BibleTestament.NEW, 5, listOf("1 Peter", "1Peter", "1 Pet", "1Pet", "1 Pe", "1Pe", "1 Pt", "1Pt", "I Peter", "I Pet")),
        BibleBook(61, "2 Peter", BibleTestament.NEW, 3, listOf("2 Peter", "2Peter", "2 Pet", "2Pet", "2 Pe", "2Pe", "2 Pt", "2Pt", "II Peter", "II Pet")),
        BibleBook(62, "1 John", BibleTestament.NEW, 5, listOf("1 John", "1John", "1 Jhn", "1Jhn", "1 Jn", "1Jn", "1 Jo", "1Jo", "I John", "I Jn")),
        BibleBook(63, "2 John", BibleTestament.NEW, 1, listOf("2 John", "2John", "2 Jhn", "2Jhn", "2 Jn", "2Jn", "2 Jo", "2Jo", "II John", "II Jn")),
        BibleBook(64, "3 John", BibleTestament.NEW, 1, listOf("3 John", "3John", "3 Jhn", "3Jhn", "3 Jn", "3Jn", "3 Jo", "3Jo", "III John", "III Jn")),
        BibleBook(65, "Jude", BibleTestament.NEW, 1, listOf("Jude", "Jud", "Jd")),
        BibleBook(66, "Revelation", BibleTestament.NEW, 22, listOf("Revelation", "Revelations", "Rev", "Re", "Rv"))
    )

    val oldTestamentBooks: List<BibleBook> = books.filter { it.testament == BibleTestament.OLD }
    val newTestamentBooks: List<BibleBook> = books.filter { it.testament == BibleTestament.NEW }

    private val byId: Map<Int, BibleBook> = books.associateBy { it.id }

    private val byNormalizedAlias: Map<String, BibleBook> = buildMap {
        for (book in books) {
            put(normalizeAlias(book.name), book)
            for (alias in book.aliases) {
                put(normalizeAlias(alias), book)
            }
        }
    }

    internal val sortedAliasesLongestFirst: List<String> = books
        .flatMap { it.aliases }
        .distinctBy { it.lowercase() }
        .sortedByDescending { it.length }

    fun getById(id: Int): BibleBook? = byId[id]

    fun findByAlias(rawBookName: String): BibleBook? {
        return byNormalizedAlias[normalizeAlias(rawBookName)]
    }

    fun searchBooks(query: String, testament: BibleTestament? = null): List<BibleBook> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val normalized = trimmed.lowercase()
        val pool = when (testament) {
            BibleTestament.OLD -> oldTestamentBooks
            BibleTestament.NEW -> newTestamentBooks
            null -> books
        }
        return pool.filter { book ->
            book.name.lowercase().contains(normalized) ||
                book.aliases.any { it.lowercase().contains(normalized) }
        }
    }

    fun nextChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {
        val book = getById(bookId) ?: return null
        if (chapter < book.chapterCount) return bookId to (chapter + 1)
        val nextBook = getById(bookId + 1) ?: return null
        return nextBook.id to 1
    }

    fun previousChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {
        if (chapter > 1) return bookId to (chapter - 1)
        val prevBook = getById(bookId - 1) ?: return null
        return prevBook.id to prevBook.chapterCount
    }

    private fun normalizeAlias(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace(".", "")
            .replace(Regex("\\s+"), " ")
    }
}
