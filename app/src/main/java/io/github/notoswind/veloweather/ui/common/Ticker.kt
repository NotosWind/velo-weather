package io.github.notoswind.veloweather.ui.common

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.minutes

/** Срабатывает сразу и потом раз в минуту, чтобы прошедшие часы уходили с экрана. */
fun everyMinute(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(1.minutes)
    }
}
