package com.krilatokolo.wingeddriver.driving.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.krilatokolo.stationmanager.phoneconnection.TrainClock
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun TrainClock.ClockDisplay(modifier: Modifier = Modifier, fontSize: TextUnit = 24.sp) {
   var currentClockState by remember { mutableStateOf("") }
   var paused by remember { mutableStateOf(false) }
   LaunchedEffect(this) {
      when (this@ClockDisplay) {
         is TrainClock.FastPaused -> {
            currentClockState = time.formatTime()
            paused = true
         }

         is TrainClock.FastRunning -> {
            paused = false
            while (currentCoroutineContext().isActive) {
               val now = Clock.System.now()
               val timeToNext = MS_IN_SECOND - (now.toEpochMilliseconds() % MS_IN_SECOND)
               val time = LocalTime.fromMillisecondOfDay((now - startTime).inWholeMilliseconds.toInt() * speed)
               currentClockState = time.formatTime()
               delay(timeToNext.milliseconds)
            }
         }

         TrainClock.Realtime -> {
            paused = false
            while (currentCoroutineContext().isActive) {
               val now = Clock.System.now()
               currentClockState = now.toLocalDateTime(TimeZone.currentSystemDefault()).time.formatTime()
               val timeToNext = MS_IN_SECOND - (now.toEpochMilliseconds() % MS_IN_SECOND)
               delay(timeToNext.milliseconds)
            }
         }
      }
   }

   Text(
      currentClockState,
      modifier,
      fontSize = fontSize,
      color = if (paused) MaterialTheme.colorScheme.tertiary else Color.Unspecified
   )
}

private fun LocalTime?.formatTime(): String {
   return this?.format(TIME_FORMAT) ?: "              "
}

internal val TIME_FORMAT = LocalTime.Format {
   hour(); char(':'); minute(); char(':'); second()
}

private const val MS_IN_SECOND = 1000
