package com.mohitarora.dualclone.core.common

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Text that view models and domain code can emit without touching a Context. */
sealed interface UiText {
    data class Plain(val value: String) : UiText
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Plural(@PluralsRes val id: Int, val count: Int, val args: List<Any> = emptyList()) : UiText

    fun resolve(context: Context): String = when (this) {
        is Plain -> value
        is Res -> context.getString(id, *resolveArgs(context, args))
        is Plural -> context.resources.getQuantityString(id, count, *resolveArgs(context, args))
    }
}

// NOTE: An argument may itself be a UiText, such as a profile name inside a sentence, so it is resolved in the same language first.
private fun resolveArgs(context: Context, args: List<Any>): Array<Any> =
    args.map { if (it is UiText) it.resolve(context) else it }.toTypedArray()

/** One-shot events shown as a snackbar. Replaces the single-slot statusMessage field. */
data class UiEvent(val message: UiText, val actionLabel: UiText? = null, val actionId: String? = null)

class UiEventChannel {
    private val channel = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = channel.receiveAsFlow()
    fun send(event: UiEvent) {
        channel.trySend(event)
    }
}
