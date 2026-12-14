package com.gestcontroller.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.springframework.boot.gradle.plugin.SpringBootPlugin

class SpringBootServicePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.plugins.apply("java")
        project.plugins.apply("org.springframework.boot")
        project.plugins.apply("io.spring.dependency-management")

        project.extensions.configure(JavaPluginExtension::class.java) {
            toolchain {
                languageVersion.set(JavaLanguageVersion.of(21))
            }
        }

        project.dependencies.apply {
            add("implementation", "org.springframework.boot:spring-boot-starter-web")
            add("implementation", "org.springframework.boot:spring-boot-starter-actuator")
            add("implementation", "org.springframework.boot:spring-boot-starter-validation")
            add("implementation", "org.springframework.boot:spring-boot-starter-oauth2-resource-server")
            add("implementation", "org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0")
            add("implementation", "io.github.resilience4j:resilience4j-spring-boot3:2.2.0")

            add("testImplementation", "org.springframework.boot:spring-boot-starter-test")
            add("testImplementation", "org.testcontainers:junit-jupiter")
            add("testRuntimeOnly", "org.junit.platform:junit-platform-launcher")
        }

        project.tasks.withType(org.gradle.api.tasks.testing.Test::class.java) {
            useJUnitPlatform {
                val includeTags = System.getProperty("includeTags")
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    .orEmpty()
                if (includeTags.isNotEmpty()) {
                    includeTags(*includeTags.toTypedArray())
                }
            }
        }
    }
}
