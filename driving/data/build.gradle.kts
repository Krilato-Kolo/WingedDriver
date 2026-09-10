plugins {
   androidLibraryModule
   di
}

dependencies {
   api(projects.driving.api)
   api(projects.wifi.api)

   implementation(projects.common)
   implementation(libs.androidx.core)
   implementation(libs.dispatch)
   implementation(libs.kotlinova.core)
   implementation(libs.kotlin.coroutines)

   testImplementation(testFixtures(projects.common))
}
