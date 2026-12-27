package pion.tech.composebase.core.util

import android.content.res.Resources
import pion.tech.composebase.R
import pion.tech.composebase.domain.model.AppError

/** The one place that turns an [AppError] into text for the user. */
fun AppError.toMessage(resources: Resources): String = when (this) {
    AppError.Network -> resources.getString(R.string.error_network)
    is AppError.Server -> resources.getString(R.string.error_server, code)
    AppError.Unknown -> resources.getString(R.string.error_unknown)
}
