package me.rerere.rikkahub.ui.pages.chat

import me.rerere.rikkahub.R

/** Shared by the menu's visible explanations and the actual action callbacks. */
internal enum class ChatFeatureBlock(val hintRes: Int) {
    NeedsNormalChat(R.string.chat_feature_normal_chat_required),
    NeedsSavedChat(R.string.chat_feature_saved_chat_required),
    NeedsModel(R.string.chat_feature_model_required),
    Busy(R.string.chat_feature_voice_busy),
}

internal data class ChatFeatureAccess(
    val scheduleBlock: ChatFeatureBlock?,
    val voiceBlock: ChatFeatureBlock?,
)

internal fun chatFeatureAccess(
    normalChat: Boolean,
    hasUserMessage: Boolean,
    modelConfigured: Boolean,
    initialized: Boolean,
    busy: Boolean,
): ChatFeatureAccess = ChatFeatureAccess(
    scheduleBlock = when {
        !normalChat -> ChatFeatureBlock.NeedsNormalChat
        !hasUserMessage || !initialized -> ChatFeatureBlock.NeedsSavedChat
        else -> null
    },
    voiceBlock = when {
        !modelConfigured -> ChatFeatureBlock.NeedsModel
        !initialized || busy -> ChatFeatureBlock.Busy
        else -> null
    },
)
