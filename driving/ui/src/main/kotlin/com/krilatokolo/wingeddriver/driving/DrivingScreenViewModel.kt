package com.krilatokolo.wingeddriver.driving

import androidx.compose.runtime.Stable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.krilatokolo.stationmanager.phoneconnection.MobileConnection
import com.krilatokolo.stationmanager.phoneconnection.TrainClock
import com.krilatokolo.wingeddriver.common.ActivityStartedRepository
import com.krilatokolo.wingeddriver.navigation.keys.DrivingScreenKey
import com.krilatokolo.wingeddriver.savedlocos.SavedLocoRepository
import com.krilatokolo.wingeddriver.savedlocos.model.SavedLoco
import com.krilatokolo.wingeddriver.tools.invertDirectionPreference
import com.krilatokolo.wingeddriver.wifi.LocalWifiConnection
import dev.zacsweers.metro.Inject
import dispatch.core.withDefault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import si.inova.kotlinova.core.flow.collectInto
import si.inova.kotlinova.core.outcome.CauseException
import si.inova.kotlinova.core.outcome.CoroutineResourceManager
import si.inova.kotlinova.core.outcome.Outcome
import si.inova.kotlinova.core.reporting.ErrorReporter
import si.inova.kotlinova.navigation.services.ContributesScopedService
import si.inova.kotlinova.navigation.services.SingleScreenViewModel
import kotlin.coroutines.cancellation.CancellationException

@Stable
@Inject
@ContributesScopedService
class DrivingScreenViewModel(
   private val resources: CoroutineResourceManager,
   private val drivingController: DrivingController,
   private val activityStartedRepository: ActivityStartedRepository,
   private val preferenceStore: DataStore<Preferences>,
   private val localWifiConnection: LocalWifiConnection,
   private val savedLocoRepository: SavedLocoRepository,
   private val errorReporter: ErrorReporter,
   private val mobileConnection: MobileConnection,
) : SingleScreenViewModel<DrivingScreenKey>(resources.scope) {
   private val _uiState = MutableStateFlow<DrivingState>(DrivingState())
   val uiState: StateFlow<DrivingState>
      get() = _uiState

   val errors = MutableStateFlow<Outcome<Unit>>(Outcome.Success(Unit))

   private var invertDirection: Boolean = false

   override fun onServiceRegistered() {
      launchAndCollectErrors {
         withDefault {
            activityStartedRepository.activityStarted.collect {
               if (it) {
                  drivingController.connect()
               } else {
                  drivingController.disconnect()
               }
            }
         }
      }

      launchAndCollectErrors {
         val locoFlow = drivingController.activeLoco.flatMapLatest { activeLoco ->
            val savedLoco = activeLoco?.backendId?.let { id ->
               savedLocoRepository.getLoco(id).map { it.data }
            } ?: flowOf(null)

            savedLoco.map { activeLoco to it }
         }

         val flow = combine(
            preferenceStore.data,
            drivingController.trackState,
            locoFlow,
            mobileConnection.getClock(),
         ) { preferences, trackState, (activeLoco, savedLoco), clock ->
            invertDirection = preferences.get(invertDirectionPreference) == true
            if (activeLoco != null) {
               DrivingState(
                  savedLoco?.withDefaultFunctionsIfNecessary() ?: SavedLoco(
                     activeLoco.id,
                     createDefaultFunctions(),
                     name = activeLoco.id.toString()
                  ),
                  activeLoco.speed,
                  activeLoco.maxSpeed,
                  activeLoco.forward.possiblyInvert(),
                  trackState.connected,
                  trackState.powerOn,
                  activeLoco.activeFunctions,
                  clock,
               )
            } else {
               DrivingState(connected = trackState.connected, trackPoweredOn = trackState.powerOn, clock = clock)
            }
         }

         flow.collectInto(_uiState)
      }
   }

   fun setSpeed(newSpeed: Float) {
      drivingController.changeSpeed(newSpeed)
   }

   fun emergencyStop() {
      drivingController.emergencyStop()
   }

   fun setDirection(forward: Boolean) {
      drivingController.changeDirection(forward.possiblyInvert())
   }

   fun toggleTrackPower(poweredOn: Boolean) {
      drivingController.toggleTrackPower(poweredOn)
   }

   fun toggleLocoFunction(function: Int, on: Boolean) {
      drivingController.toggleLocoFunction(function, on)
   }

   override fun onServiceUnregistered() {
      drivingController.disconnect()
      localWifiConnection.disconnect()
      super.onServiceUnregistered()
   }

   private fun Boolean.possiblyInvert(): Boolean {
      return if (invertDirection) {
         !this
      } else {
         this
      }
   }

   /**
    * Launch a coroutine and report any exceptions that happen in that scope to the [reportService]
    */
   private fun launchAndCollectErrors(
      block: suspend () -> Unit,
   ) {
      coroutineScope.launch {
         try {
            block()
         } catch (e: CancellationException) {
            throw e
         } catch (e: CauseException) {
            if (!e.isProgrammersFault) {
               errors.value = Outcome.Error(e)
            }
            errorReporter.report(e)
         } catch (e: Throwable) {
            errorReporter.report(e)
         }
      }
   }
}

internal fun createDefaultFunctions(): List<SavedLoco.Function> {
   return List(TOTAL_DEFAULT_LOCO_FUNCTIONS) { index ->
      SavedLoco.Function(index, "F$index")
   }
}

private fun List<SavedLoco.Function>.isBlankFunctionList(): Boolean {
   return isEmpty() || (size == 1 && first().let { it.functionName == "Function 1" && it.functionImage == "" })
}

private fun SavedLoco.withDefaultFunctionsIfNecessary(): SavedLoco {
   return if (functions.isBlankFunctionList()) copy(functions = createDefaultFunctions()) else this
}

data class DrivingState(
   val activeLoco: SavedLoco? = null,
   val speed: Float = 0f,
   val maxSpeed: Int = 0,
   val forward: Boolean = true,
   val connected: Boolean = false,
   val trackPoweredOn: Boolean = true,
   val activeFunctions: List<Int> = emptyList(),
   val clock: TrainClock = TrainClock.FastPaused(LocalTime(0, 0)),
)

private const val TOTAL_DEFAULT_LOCO_FUNCTIONS = 28
