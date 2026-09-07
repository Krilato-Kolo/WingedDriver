plugins {
   androidLibraryModule
   di
}

dependencies {
   api(projects.savedlocos.api)
   implementation(projects.common)
   implementation(projects.commonRetrofit)
   implementation(libs.dispatch)
   implementation(libs.kotlin.coroutines)
   implementation(libs.kotlinova.core)
   implementation(libs.okhttp)
   implementation(libs.retrofit)
}
