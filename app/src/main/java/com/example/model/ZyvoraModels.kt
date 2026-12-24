package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val profileImage: String = "",
    val bio: String = "",
    val website: String = "",
    val gender: String = GenderOption.PREFER_NOT_TO_SAY.storageValue,
    val dateOfBirth: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val privateAccount: Boolean = false,
    val verified: Boolean = false,
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val profileImage: String = "",
    val bio: String = "",
    val website: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val privateAccount: Boolean = false,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsernameClaim(
    @DocumentId val username: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class GenderOption(val storageValue: String, val label: String) {
    PREFER_NOT_TO_SAY("prefer_not_to_say", "Prefer not to say"),
    FEMALE("female", "Female"),
    MALE("male", "Male"),
    NON_BINARY("non_binary", "Non-binary"),
    OTHER("other", "Other");

    companion object {
        fun fromStorage(raw: String?): GenderOption =
            entries.firstOrNull { it.storageValue == raw } ?: PREFER_NOT_TO_SAY
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PhaseStatus {
    COMPLETE,
    IN_PROGRESS,
    UPCOMING
}

data class PhaseMilestone(
    val number: Int,
    val title: String,
    val summary: String,
    val status: PhaseStatus
)

object ZyvoraRoadmap {
    val phases: List<PhaseMilestone> = listOf(
        PhaseMilestone(1, "Branding, Splash & Auth", "Custom identity, Google Sign-In, onboarding & Cloud Firestore profile.", PhaseStatus.COMPLETE),
        PhaseMilestone(2, "Home Feed & Follow Graph", "Followed posts feed, user profiles, follow/unfollow & privacy requests.", PhaseStatus.UPCOMING),
        PhaseMilestone(3, "Posts, Likes & Bookmarks", "Media creation, captions, hashtags, comments & saved posts.", PhaseStatus.UPCOMING),
        PhaseMilestone(4, "Stories & Explore", "24-hour disappearing stories, viewers list, search & trending grid.", PhaseStatus.UPCOMING),
        PhaseMilestone(5, "Reels Short Video", "Full-screen vertical swipe feed with playback & creator audio tags.", PhaseStatus.UPCOMING),
        PhaseMilestone(6, "Messaging & Notifications", "Real-time 1:1 chats, read receipts, typing status & alerts.", PhaseStatus.UPCOMING),
        PhaseMilestone(7, "Settings & Account Safety", "Blocking, reporting, moderation tools & creator analytics.", PhaseStatus.UPCOMING),
        PhaseMilestone(8, "Testing & Release Polish", "Performance tuning, accessibility audits & production launch.", PhaseStatus.UPCOMING),
    )
}
