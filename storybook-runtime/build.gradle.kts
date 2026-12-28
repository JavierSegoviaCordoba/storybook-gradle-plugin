hubdle {
    config {
        analysis()
        documentation { api() }
        explicitApi()
        publishing()
    }
    kotlin {
        multiplatform {
            features { //
                jvmVersion(JavaVersion.VERSION_17)
            }
            common()
            apple {
                ios {
                    iosArm64()
                    iosSimulatorArm64()
                }
                macos { //
                    macosArm64()
                }
            }
            jvm()
            js {
                browser()
                nodejs()
            }
            linux {
                linuxArm64()
                linuxX64()
            }
            mingw { //
                mingwX64()
            }
            wasm {
                js {
                    browser()
                    nodejs()
                }
            }
        }
    }
}
