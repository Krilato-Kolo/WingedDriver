package com.krilatokolo.wingeddriver.driving

import androidx.annotation.DrawableRes
import com.krilatokolo.wingeddriver.driving.ui.R

@DrawableRes
fun getFunctionIcon(functionPictureName: String?): Int {
   if (functionPictureName == null) {
      return 0
   }

   return when {
      functionPictureName.contains("beam") -> R.drawable.function_beam

      functionPictureName.contains("cockpit_light") ||
         functionPictureName.contains("coach_side_light") ||
         functionPictureName.contains("interior") -> R.drawable.function_light_cab

      functionPictureName.contains("gear") -> R.drawable.function_slow
      functionPictureName.contains("horn") -> R.drawable.function_horn
      functionPictureName.contains("curve") -> R.drawable.function_curve
      functionPictureName.contains("mute") -> R.drawable.function_mute
      functionPictureName.contains("couple") -> R.drawable.function_couple
      functionPictureName.contains("compressor") || functionPictureName.contains("power") ->
         R.drawable.function_compressor

      functionPictureName.contains("door") -> R.drawable.function_door_open
      functionPictureName.contains("warning") -> R.drawable.function_warning
      functionPictureName.contains("sidelight") -> R.drawable.function_sidelights

      // Generic, fallbacks
      functionPictureName.contains("light") -> R.drawable.function_light
      functionPictureName.contains("sound") ||
         functionPictureName.contains("louder") ||
         functionPictureName.contains("main") -> R.drawable.function_sound

      else -> 0
   }
}
