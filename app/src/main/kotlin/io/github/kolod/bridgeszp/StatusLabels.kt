package io.github.kolod.bridgeszp

import android.content.Context
import androidx.annotation.StringRes

/** The status in the user's language; the server's own text when the id is unknown. */
fun statusLabel(context: Context, statusId: Int, status: String): String =
    statusLabelRes(TrafficRules.kindOf(statusId, status))?.let(context::getString)
        ?: status.ifBlank { context.getString(R.string.status_unknown) }

@StringRes
fun statusLabelRes(kind: StatusKind): Int? = when (kind) {
    StatusKind.CLOSED -> R.string.status_closed
    StatusKind.RESTRICTED -> R.string.status_restricted
    StatusKind.OPEN -> R.string.status_open
    StatusKind.UNKNOWN -> null
}
