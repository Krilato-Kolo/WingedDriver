package com.krilatokolo.wingeddriver.ui.errors

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.krilatokolo.wingeddriver.common.exceptions.RawPrintException
import com.krilatokolo.wingeddriver.common.exceptions.Z21AppConflictException
import com.krilatokolo.wingeddriver.ui.R
import si.inova.kotlinova.core.exceptions.NoNetworkException
import si.inova.kotlinova.core.outcome.CauseException

@Composable
fun CauseException.commonUserFriendlyMessage(
   hasExistingData: Boolean = false,
): String {
   return when (this) {
      is NoNetworkException -> {
         stringResource(
            if (hasExistingData) {
               R.string.error_no_network_with_existing_data
            } else {
               R.string.error_no_network
            }
         )
      }

      is RawPrintException -> this.message ?: stringResource(
         if (hasExistingData) {
            R.string.error_no_network_with_existing_data
         } else {
            R.string.error_no_network
         }
      )

      is Z21AppConflictException -> stringResource(R.string.error_z21_conflict)

      else -> {
         stringResource(R.string.error_unknown)
      }
   }
}
