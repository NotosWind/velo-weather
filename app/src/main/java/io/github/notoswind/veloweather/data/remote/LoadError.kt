package io.github.notoswind.veloweather.data.remote

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** Почему не удалось загрузить данные. */
enum class LoadError { NO_CONNECTION, SERVER }

/** Ожидаемые ошибки сети превращает в [LoadError]. Для остальных возвращает null: это ошибка в коде. */
fun Throwable.toLoadError(): LoadError? = when (this) {
    is IOException -> LoadError.NO_CONNECTION
    is HttpException, is SerializationException -> LoadError.SERVER
    else -> null
}
