package com.example.core

object ZyvoraValidators {
    private val usernameRegex = Regex("^[a-z0-9_.]{3,30}$")
    private val dobRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    fun normalizeUsername(raw: String): String =
        raw.trim().lowercase().removePrefix("@")

    fun validateFullName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.length < 2 -> "Full name must be at least 2 characters."
            trimmed.length > 60 -> "Full name cannot exceed 60 characters."
            else -> null
        }
    }

    fun validateUsername(raw: String): String? {
        val normalized = normalizeUsername(raw)
        return when {
            normalized.length < 3 -> "Username must be at least 3 characters."
            normalized.length > 30 -> "Username cannot exceed 30 characters."
            !usernameRegex.matches(normalized) -> "Use only lowercase letters, numbers, underscores, or dots."
            else -> null
        }
    }

    fun validateBio(bio: String): String? =
        if (bio.trim().length > 200) "Bio cannot exceed 200 characters." else null

    fun validateWebsite(website: String): String? {
        val trimmed = website.trim()
        return when {
            trimmed.isEmpty() -> null
            trimmed.length > 200 -> "Website link cannot exceed 200 characters."
            !trimmed.startsWith("https://") && !trimmed.startsWith("http://") ->
                "Start links with https:// or http://"
            else -> null
        }
    }

    fun validateDateOfBirth(dob: String): String? {
        val trimmed = dob.trim()
        return if (trimmed.isEmpty() || dobRegex.matches(trimmed)) {
            null
        } else {
            "Use format YYYY-MM-DD."
        }
    }

    fun suggestUsernameFromDisplay(displayName: String?, email: String?): String {
        val base = when {
            !email.isNullOrBlank() -> email.substringBefore("@")
            !displayName.isNullOrBlank() -> displayName
            else -> "zyvora_user"
        }
        val cleaned = base.lowercase()
            .replace(Regex("[^a-z0-9_.]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.')
            .take(24)
        return if (cleaned.length >= 3) cleaned else "zyvora_user"
    }
}
