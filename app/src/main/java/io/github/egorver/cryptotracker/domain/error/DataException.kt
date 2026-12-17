package io.github.egorver.cryptotracker.domain.error

// Что пошло не так при загрузке, на языке домена. Репозиторий превращает IOException и HttpException
// в эти типы, поэтому ViewModel и UI не знают ни про Retrofit, ни про OkHttp.
sealed class DataException(cause: Throwable?) : Exception(cause) {
    class Network(cause: Throwable? = null) : DataException(cause)
    class Server(cause: Throwable? = null) : DataException(cause)
    // 429: у бесплатного CoinGecko жёсткий лимит запросов, и это самая частая ошибка. Повторять надо не сразу, а через минуту
    class RateLimited(cause: Throwable? = null) : DataException(cause)
}
