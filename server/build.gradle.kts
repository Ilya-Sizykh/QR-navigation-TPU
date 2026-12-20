plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.pdfbox)
    implementation(libs.zxing.core)
    implementation(libs.gson)
}

application {
    mainClass.set("server.ServerKt")
}
