package com.krilatokolo.wingeddriver.locomotivepicker

import androidx.compose.runtime.Stable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.krilatokolo.wingeddriver.common.normalizer.normalize
import com.krilatokolo.wingeddriver.driving.DrivingController
import com.krilatokolo.wingeddriver.navigation.keys.base.LocomotivePickerScreenKey
import com.krilatokolo.wingeddriver.savedlocos.SavedLocoRepository
import com.krilatokolo.wingeddriver.savedlocos.model.SavedLoco
import com.krilatokolo.wingeddriver.tools.showKeyboardPreference
import dev.zacsweers.metro.Inject
import dispatch.core.flowOnDefault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import si.inova.kotlinova.core.outcome.CoroutineResourceManager
import si.inova.kotlinova.core.outcome.Outcome
import si.inova.kotlinova.navigation.services.ContributesScopedService
import si.inova.kotlinova.navigation.services.SingleScreenViewModel

@Stable
@Inject
@ContributesScopedService
class LocomotivePickerViewModel(
   private val resources: CoroutineResourceManager,
   private val drivingController: DrivingController,
   private val savedLocoRepository: SavedLocoRepository,
   private val preferences: DataStore<Preferences>,
) : SingleScreenViewModel<LocomotivePickerScreenKey>(resources.scope) {
   private val _uiState = MutableStateFlow<Outcome<LocomotivePickerState>>(Outcome.Progress())
   val uiState: StateFlow<Outcome<LocomotivePickerState>>
      get() = _uiState

   private val filter by savedFlow { "" }

   override fun onServiceRegistered() {
      resources.launchResourceControlTask(_uiState) {
         val usedMapped = drivingController.locos.map { list ->
            list.map { SavedLoco(it, name = it.toString(), normalizedName = it.toString()) }
         }

         val flow =
            combine(
               savedLocoRepository.getSavedLocos(),
               usedMapped,
               filter,
               preferences.data
            ) { savedLocos, usedControllerLocos, filter, prefs ->
               val normalFilter = filter.lowercase().normalize()

               val locos = (savedLocos.data.orEmpty() + usedControllerLocos).filter {
                  it.normalizedName.contains(normalFilter, ignoreCase = true)
               }

               val popupKeyboard = prefs[showKeyboardPreference] ?: true

               Outcome.Success(LocomotivePickerState(locos, popupKeyboard))
            }
               .flowOnDefault()

         emitAll(flow)
      }
   }

   fun setFilter(filter: String) {
      this.filter.value = filter
   }

   fun selectLoco(text: String) {
      val number = text.toIntOrNull()
      val currentLocos = _uiState.value.data?.locos.orEmpty()

      if (number != null) {
         drivingController.changeLoco(number)
      } else if (currentLocos.size == 1) {
         selectLoco(currentLocos.first())
      }
   }

   fun selectLoco(loco: SavedLoco) {
      drivingController.changeLoco(loco.address, loco.backendId)
   }
}

data class LocomotivePickerState(
   val locos: List<SavedLoco>,
   val popupKeyboard: Boolean,
)
