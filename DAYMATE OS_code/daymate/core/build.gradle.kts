plugins {
    kotlin("jvm") version "1.9.23"
}

group = "com.daymate"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("stdlib"))
}

tasks.register<JavaExec>("daymateCoreTests") {
    group = "verification"
    description = "Runs the dependency-free DAYMATE Core Kotlin behavioural test runner."
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.daymate.core.tests.CoreTestRunner")
}

tasks.named("check") {
    dependsOn("daymateCoreTests")
}
