package com.krilatokolo.stationmanager.phoneconnection

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
sealed interface TrainClock {
   @Serializable
   data object Realtime : TrainClock

   @Serializable
   data class FastPaused(val time: LocalTime) : TrainClock

   @Serializable
   data class FastRunning(val startTime: Instant, val speed: Int) : TrainClock
}
