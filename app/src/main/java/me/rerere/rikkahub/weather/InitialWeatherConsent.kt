package me.rerere.rikkahub.weather

/** Consent is explicit, short-lived, one-shot, and never replaces a selected place. */
internal fun isInitialWeatherLocationAllowed(consentedAt: Long, now: Long, permission: Boolean, alreadySelected: Boolean): Boolean =
    permission && !alreadySelected && consentedAt >= 0L && consentedAt <= now && now - consentedAt <= 30 * 60 * 1000L
