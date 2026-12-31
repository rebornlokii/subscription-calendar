package org.example.subscriptioncalendar.core

/**
 * Port of `SubscriptionCategory` in SubscriptionCategory.swift: the icon a
 * renewal shows. `rawName` matches the build 8 `iconKey` strings.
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

    /** The build 8 category this icon maps back to (Swift `renewalKind`). */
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

/** Keep the build 8 category for older calendars (Swift `savedIcon`). */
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
 * Port of `SubscriptionMerchant`: the cleaned, lowercased service name used
 * to pick sticker colors, tilt and the fallback category. Deterministic and
 * offline: a merchant name never leaves the device to fetch an icon.
 */
class SubscriptionMerchant(label: String) {

    val name: String = clean(label)

    val isUsable: Boolean
        get() = name !in UNUSABLE &&
            name.any { it.isLetter() }

    /** Keyword fallback, ported verbatim from `fallback`. */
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

        // Swift strips phone numbers, long digit runs and separators, then
        // collapses whitespace and lowercases.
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

/** Port of `SubscriptionReview`: deterministic, offline icon resolution. */
class SubscriptionReview {
    fun icon(name: String): SubscriptionCategory = SubscriptionMerchant(name).fallback

    fun icon(plan: Renewal): SubscriptionCategory = plan.savedIcon ?: icon(plan.name)
}
