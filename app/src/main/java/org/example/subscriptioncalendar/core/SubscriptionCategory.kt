package org.example.subscriptioncalendar.core

/**
 * The icon/category a renewal shows. [rawName] is the persisted
 * [Renewal.iconKey] string.
 */
enum class SubscriptionCategory(val rawName: String, val label: String) {
    MUSIC("music", "Music"),
    VIDEO("video", "Video"),
    GAMING("gaming", "Gaming"),
    READING("reading", "Reading"),
    FITNESS("fitness", "Fitness"),
    CLOUD_STORAGE("cloudStorage", "Cloud storage"),
    SOFTWARE("software", "Software"),
    WELLNESS("wellness", "Wellness"),
    LEARNING("learning", "Learning"),
    NEWS("news", "News"),
    DELIVERY("delivery", "Delivery"),
    INTERNET("internet", "Internet"),
    TRAVEL("travel", "Travel"),
    MEMBERSHIP("membership", "Membership"),
    HOME("home", "Home"),
    UNKNOWN("unknown", "Initial");

    /** The coarse [RenewalKind] this icon maps to for the summary breakdown. */
    val renewalKind: RenewalKind
        get() = when (this) {
            MUSIC -> RenewalKind.MUSIC
            VIDEO -> RenewalKind.FILM
            GAMING -> RenewalKind.GAMES
            READING, NEWS, LEARNING -> RenewalKind.BOOKS
            FITNESS, WELLNESS -> RenewalKind.FITNESS
            CLOUD_STORAGE, INTERNET -> RenewalKind.CLOUD
            SOFTWARE -> RenewalKind.TOOLS
            TRAVEL -> RenewalKind.TRAVEL
            HOME, DELIVERY -> RenewalKind.HOME
            MEMBERSHIP, UNKNOWN -> RenewalKind.MEMBERSHIP
        }

    companion object {
        fun fromRaw(value: String?): SubscriptionCategory? =
            value?.let { v -> entries.firstOrNull { it.rawName == v } }
    }
}

/**
 * Resolves the displayed icon for a renewal: the saved [Renewal.iconKey] when
 * it matches a known category, otherwise the icon derived from [Renewal.kind].
 */
val Renewal.savedIcon: SubscriptionCategory?
    get() = if (iconKey != null) {
        SubscriptionCategory.fromRaw(iconKey)
    } else {
        when (kind) {
            RenewalKind.MUSIC -> SubscriptionCategory.MUSIC
            RenewalKind.FILM -> SubscriptionCategory.VIDEO
            RenewalKind.BOOKS -> SubscriptionCategory.READING
            RenewalKind.FITNESS -> SubscriptionCategory.FITNESS
            RenewalKind.CLOUD -> SubscriptionCategory.CLOUD_STORAGE
            RenewalKind.TOOLS -> SubscriptionCategory.SOFTWARE
            RenewalKind.HOME -> SubscriptionCategory.HOME
            RenewalKind.GAMES -> SubscriptionCategory.GAMING
            RenewalKind.TRAVEL -> SubscriptionCategory.TRAVEL
            RenewalKind.MEMBERSHIP -> SubscriptionCategory.MEMBERSHIP
        }
    }

/**
 * The cleaned, lowercased service name used to pick sticker colors, tilt and
 * the fallback category. Resolution is deterministic and fully offline: a
 * merchant name never leaves the device to fetch an icon.
 */
class SubscriptionMerchant(label: String) {

    val name: String = clean(label)

    val isUsable: Boolean
        get() = name !in UNUSABLE &&
            name.any { it.isLetter() }

    /** Category inferred from keywords found in the cleaned merchant name. */
    val fallback: SubscriptionCategory
        get() {
            val words = name.split(NON_LETTER).filter { it.isNotEmpty() }.toSet()
            return when {
                words.intersect(FITNESS_WORDS).isNotEmpty() -> SubscriptionCategory.FITNESS
                words.intersect(SOFTWARE_WORDS).isNotEmpty() -> SubscriptionCategory.SOFTWARE
                words.intersect(CLOUD_WORDS).isNotEmpty() -> SubscriptionCategory.CLOUD_STORAGE
                words.intersect(MUSIC_WORDS).isNotEmpty() -> SubscriptionCategory.MUSIC
                words.intersect(GAMING_WORDS).isNotEmpty() -> SubscriptionCategory.GAMING
                words.intersect(VIDEO_WORDS).isNotEmpty() -> SubscriptionCategory.VIDEO
                words.intersect(NEWS_WORDS).isNotEmpty() -> SubscriptionCategory.NEWS
                words.intersect(LEARNING_WORDS).isNotEmpty() -> SubscriptionCategory.LEARNING
                words.intersect(WELLNESS_WORDS).isNotEmpty() -> SubscriptionCategory.WELLNESS
                words.intersect(READING_WORDS).isNotEmpty() -> SubscriptionCategory.READING
                words.intersect(DELIVERY_WORDS).isNotEmpty() -> SubscriptionCategory.DELIVERY
                words.intersect(INTERNET_WORDS).isNotEmpty() -> SubscriptionCategory.INTERNET
                words.contains("membership") -> SubscriptionCategory.MEMBERSHIP
                else -> SubscriptionCategory.UNKNOWN
            }
        }

    companion object {
        private val UNUSABLE = setOf(
            "", "unknown", "uncategorized", "payment", "purchase",
            "debit", "credit", "transfer", "n/a",
        )

        // Strip phone numbers, long digit runs and separators, then collapse
        // whitespace and lowercase.
        private val PHONE = Regex("""\b(?:1[ .\-]?)?\(?[0-9]{3}\)?[ .\-][0-9]{3}[ .\-][0-9]{4}\b""")
        private val DIGIT_RUN = Regex("""[0-9]{4,}""")
        private val WHITESPACE = Regex("""[\s
   ]+""")
        private val NON_LETTER = Regex("""[^\p{L}]+""")
        private val EDGE_CHARS = """ #*-/"""

        private val FITNESS_WORDS = setOf("gym", "fitness", "yoga", "pilates", "workout")
        private val SOFTWARE_WORDS = setOf("software", "productivity")
        private val CLOUD_WORDS = setOf("cloud", "icloud", "storage", "backup")
        private val MUSIC_WORDS = setOf("music", "audio", "podcast")
        private val GAMING_WORDS = setOf("game", "games", "gaming")
        private val VIDEO_WORDS = setOf("video", "streaming", "movies", "tv")
        private val NEWS_WORDS = setOf("news", "newspaper", "journalism")
        private val LEARNING_WORDS = setOf("education", "learning", "courses")
        private val WELLNESS_WORDS = setOf("wellness", "meditation")
        private val READING_WORDS = setOf("reading", "books", "audiobooks")
        private val DELIVERY_WORDS = setOf("delivery", "shipping")
        private val INTERNET_WORDS = setOf("broadband", "internet")

        private fun clean(value: String): String {
            if (value.isEmpty()) return ""
            return value.take(128)
                .replace(PHONE, " ")
                .replace(DIGIT_RUN, " ")
                .split(WHITESPACE)
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .trim { it.isWhitespace() || it in EDGE_CHARS }
                .lowercase()
        }
    }
}

/** Deterministic, offline icon resolution for a merchant name or renewal. */
class SubscriptionReview {
    fun icon(name: String): SubscriptionCategory = SubscriptionMerchant(name).fallback

    fun icon(plan: Renewal): SubscriptionCategory = plan.savedIcon ?: icon(plan.name)
}
