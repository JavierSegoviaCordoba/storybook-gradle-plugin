import org.gradle.api.attributes.Usage
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins { id("org.jetbrains.kotlin.multiplatform") }

kotlin { jvm() }

// How a module of Android asks for its libraries
val android = configurations.resolvable("androidClasspath") {
    extendsFrom(configurations.getByName("commonMainImplementation"))
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(KotlinPlatformType.attribute, KotlinPlatformType.androidJvm)
    }
}

tasks.register("printAndroidClasspath") {
    val files: FileCollection = files(android)
    doLast { files.forEach { println("android: ${it.name}") } }
}
