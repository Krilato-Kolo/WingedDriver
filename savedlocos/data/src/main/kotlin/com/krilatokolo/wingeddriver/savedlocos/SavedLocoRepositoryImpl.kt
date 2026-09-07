package com.krilatokolo.wingeddriver.savedlocos

import android.content.Context
import com.krilatokolo.wingeddriver.common.normalizer.normalize
import com.krilatokolo.wingeddriver.network.services.BaseServiceFactory
import com.krilatokolo.wingeddriver.savedlocos.model.SavedLoco
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types.newParameterizedType
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.SingleIn
import dispatch.core.IOCoroutineScope
import dispatch.core.withIO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.buffer
import okio.sink
import okio.source
import si.inova.kotlinova.core.outcome.Outcome
import si.inova.kotlinova.core.outcome.mapData
import si.inova.kotlinova.core.reporting.ErrorReporter
import java.io.File

@ContributesBinding(AppScope::class)
@Inject
@SingleIn(AppScope::class)
class SavedLocoRepositoryImpl(
   private val savedLocoService: SavedLocosService,
   @BaseServiceFactory.BaseUrl
   private val backendUrl: String,
   private val context: Context,
   private val errorReporter: ErrorReporter,
   moshi: Provider<Moshi>,
   startupScope: IOCoroutineScope,
) : SavedLocoRepository {
   private val locoCache = MutableStateFlow<Outcome<List<SavedLoco>>>(Outcome.Progress())
   private val adapter by lazy { moshi().adapter<List<SavedLoco>>(newParameterizedType(List::class.java, SavedLoco::class.java)) }

   init {
      startupScope.launch {
         val file = getSavedFile()
         if (!file.exists()) {
            return@launch
         }

         val data = try {
            file.source().buffer().use { source -> adapter.fromJson(source) }
         } catch (e: Exception) {
            errorReporter.report(e)
            null
         }

         locoCache.update { if (it.data.isNullOrEmpty()) Outcome.Progress(data) else it }
      }
   }

   override fun getSavedLocos(): Flow<Outcome<List<SavedLoco>>> {
      return locoCache.onStart {
         refreshLocos()
      }
   }

   override fun getLoco(id: String): Flow<Outcome<SavedLoco?>> {
      return locoCache.map { outcome ->
         outcome.mapData { list ->
            list.firstOrNull { it.backendId == id }
         }
      }
   }

   private suspend fun refreshLocos() {
      try {
         val oldValue = locoCache.value
         val newData = savedLocoService.getLocos().map { loco ->

            loco.copy(
               imageUrl = "${backendUrl}trains/${loco.backendId!!}/image",
               normalizedName = loco.name.lowercase().normalize(),
               functions = loco.functions.distinctBy { it.functionNumber }
            )
         }
         locoCache.value = Outcome.Success(
            newData
         )

         if (oldValue.data != newData) {
            withIO {
               try {
                  getSavedFile().sink().buffer().use { sink -> adapter.toJson(sink, newData) }
               } catch (e: Exception) {
                  errorReporter.report(e)
               }
            }
         }
      } catch (e: Exception) {
         @Suppress("PrintStackTrace") // I'm lazy, just print it for now
         e.printStackTrace()
      }
   }

   private fun getSavedFile(): File {
      return File(context.cacheDir, "locos.json")
   }
}
