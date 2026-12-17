package io.github.egorver.cryptotracker.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.egorver.cryptotracker.R
import io.github.egorver.cryptotracker.domain.error.DataException

// ViewModel отдаёт тип ошибки, а текст выбирает UI: так ViewModel не зависит от строк и локализации.
enum class LoadError(@StringRes val messageRes: Int) {
    NETWORK(R.string.error_network),
    SERVER(R.string.error_server),
    RATE_LIMITED(R.string.error_rate_limited),
    NOT_FOUND(R.string.error_not_found),
    NO_DATA(R.string.error_no_data)
}

@Composable
fun LoadError.message(): String = stringResource(messageRes)

fun DataException.toLoadError(): LoadError = when (this) {
    is DataException.Network -> LoadError.NETWORK
    is DataException.Server -> LoadError.SERVER
    is DataException.RateLimited -> LoadError.RATE_LIMITED
}
