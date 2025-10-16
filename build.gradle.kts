plugins {
    application
    kotlin("jvm") version "2.2.20"
    id("com.google.protobuf") version "0.9.5"
}

//group = "io.github.gnush"
//version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(21)
}

kotlin.sourceSets.all {
    languageSettings.optIn("kotlin.RequiresOptIn")
}

val grpcVersion = "1.73.0"
val grpcKotlinVersion = "1.5.0"
val protobufVersion = "4.32.1"

dependencies {
    implementation("io.grpc:grpc-protobuf:$grpcVersion")
    implementation("com.google.protobuf:protobuf-kotlin:$protobufVersion")
    implementation("io.grpc:grpc-kotlin-stub:$grpcKotlinVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")

    runtimeOnly("io.grpc:grpc-netty-shaded:$grpcVersion")
}

val protobufGrpcPlugin = "grpc"
val protobufGrpcKotlinPlugin = "grpckt"

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:$protobufVersion"
    }

    plugins {
        create(protobufGrpcPlugin) {
            artifact = "io.grpc:protoc-gen-grpc-java:$grpcVersion"
        }
        create(protobufGrpcKotlinPlugin) {
            artifact = "io.grpc:protoc-gen-grpc-kotlin:$grpcKotlinVersion:jdk8@jar"
        }
    }

    generateProtoTasks {
        all().forEach {
            it.plugins {
                create(protobufGrpcPlugin)
                create(protobufGrpcKotlinPlugin)
            }
            it.builtins {
                create("kotlin")
            }
        }
    }
}

tasks.register<JavaExec>("Server") {
    dependsOn("classes")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("ping.ServerKt")
}

tasks.register<JavaExec>("Client") {
    dependsOn("classes")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("ping.ClientKt")
}

val serverStartScripts =
    tasks.register<CreateStartScripts>("serverStartScripts") {
        mainClass.set("ping.ServerKt")
        applicationName = "Server"
        outputDir = tasks.named<CreateStartScripts>("startScripts").get().outputDir
        classpath = tasks.named<CreateStartScripts>("startScripts").get().classpath
    }

val clientStartScripts =
    tasks.register<CreateStartScripts>("clientStartScripts") {
        mainClass.set("ping.ClientKt")
        applicationName = "Client"
        outputDir = tasks.named<CreateStartScripts>("startScripts").get().outputDir
        classpath = tasks.named<CreateStartScripts>("startScripts").get().classpath
    }

tasks.named("startScripts") {
    dependsOn(serverStartScripts)
    dependsOn(clientStartScripts)
}

//task("stage").dependsOn("installDist")
//
//tasks.replace("assemble").dependsOn(":installDist")