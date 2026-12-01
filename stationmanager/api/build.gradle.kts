plugins {
   pureKotlinModule
   serialization
   alias(libs.plugins.kotlinRpc)
}

dependencies {
   api(libs.kotlin.datetime)
   implementation(libs.kotlin.rpc)
   implementation(libs.kotlin.serialization)
   implementation(libs.kotlin.coroutines)
}
