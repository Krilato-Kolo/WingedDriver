package com.krilatokolo.wingeddriver.locomotivepicker

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withCompositionLocal
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.krilatokolo.wingeddriver.driving.ui.R
import com.krilatokolo.wingeddriver.navigation.keys.base.LocomotivePickerScreenKey
import com.krilatokolo.wingeddriver.savedlocos.model.SavedLoco
import com.krilatokolo.wingeddriver.ui.components.ProgressErrorSuccessScaffold
import com.krilatokolo.wingeddriver.ui.debugging.PreviewTheme
import si.inova.kotlinova.navigation.instructions.goBack
import si.inova.kotlinova.navigation.navigator.Navigator
import si.inova.kotlinova.navigation.screens.InjectNavigationScreen
import si.inova.kotlinova.navigation.screens.Screen

@InjectNavigationScreen
class LocomotivePickerScreen(
   private val viewModel: LocomotivePickerViewModel,
   private val navigator: Navigator,
) : Screen<LocomotivePickerScreenKey>() {
   @Composable
   override fun Content(key: LocomotivePickerScreenKey) {
      var descriptionShown by remember { mutableStateOf<SavedLoco?>(null) }

      ProgressErrorSuccessScaffold(
         viewModel.uiState.collectAsStateWithLifecycle()::value
      ) { state ->
         LocomotivePickerScreenContent(
            state,
            viewModel::setFilter,
            {
               viewModel.selectLoco(it)
               navigator.goBack()
            },
            {
               viewModel.selectLoco(it)
               navigator.goBack()
            },
            { descriptionShown = it }
         )
      }

      if (descriptionShown != null) {
         AlertDialog(
            onDismissRequest = { descriptionShown = null },
            dismissButton = { TextButton(onClick = { descriptionShown = null }) { Text(stringResource(R.string.ok)) } },
            title = { Text(descriptionShown?.name.orEmpty()) },
            text = { Text(descriptionShown?.description.orEmpty()) },
            confirmButton = {},
         )
      }
   }
}

@Composable
private fun LocomotivePickerScreenContent(
   state: LocomotivePickerState,
   setFilter: (String) -> Unit,
   selectLoco: (String) -> Unit,
   selectLocoGw: (SavedLoco) -> Unit,
   showDescription: (SavedLoco) -> Unit,
) {
   Column(
      Modifier
         .fillMaxSize()
         .safeDrawingPadding()
         .padding(16.dp)
   ) {
      val textState = rememberTextFieldState()
      val focusRequester = remember { FocusRequester() }

      LaunchedEffect(textState.text) {
         setFilter(textState.text.toString())
      }

      TextField(
         textState,
         Modifier
            .focusRequester(focusRequester)
            .fillMaxWidth()
            .padding(bottom = 8.dp),
         keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
         onKeyboardAction = {
            selectLoco(textState.text.toString())
         },
      )

      LazyVerticalGrid(
         GridCells.Adaptive(170.dp),
         verticalArrangement = Arrangement.spacedBy(8.dp),
         horizontalArrangement = Arrangement.spacedBy(8.dp),
         modifier = Modifier.weight(1f)
      ) {
         items(state.locos) { loco ->
            Box(
               modifier = Modifier
                  .combinedClickable(
                     onClick = { selectLocoGw(loco) },
                     onLongClick = { showDescription(loco) },
                  )
                  .background(MaterialTheme.colorScheme.primary)
                  .padding(1.dp),
            ) {
               withCompositionLocal(LocalContentColor provides MaterialTheme.colorScheme.onPrimary) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                     if (loco.imageUrl != null) {
                        AsyncImage(
                           loco.imageUrl, contentDescription = null,
                           modifier = Modifier
                              .padding(bottom = 4.dp)
                              .fillMaxWidth()
                              .aspectRatio(IMAGE_ASPECT_RATIO)
                        )
                     } else {
                        Spacer(
                           Modifier
                              .padding(bottom = 4.dp)
                              .fillMaxWidth()
                              .aspectRatio(IMAGE_ASPECT_RATIO)
                        )
                     }

                     Text(loco.name)
                  }
               }
            }
         }
      }

      LaunchedEffect(Unit) {
         if (state.popupKeyboard) {
            focusRequester.requestFocus()
         }
      }
   }
}

private const val IMAGE_ASPECT_RATIO = 5f / 2f

@Preview
@Composable
private fun LocomotivePickerScreenPreview() {
   PreviewTheme {
      LocomotivePickerScreenContent(
         LocomotivePickerState(
            List(50) {
               SavedLoco(it + 100, name = (it + 100).toString(), imageUrl = it.takeIf { it % 5 != 0 }?.toString())
            },
            true
         ),
         {},
         {},
         {},
         {},
      )
   }
}
