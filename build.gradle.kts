import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    `java-library`
    `maven-publish`
    signing
    alias(libs.plugins.openapi.generator)
    alias(libs.plugins.spotless)
    jacoco
}

group = "com.meetmarigold.createsend"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
    withJavadocJar()
    withSourcesJar()
}

repositories {
    mavenCentral()
}

val generatedSrcDir = layout.buildDirectory.dir("generated/openapi/src/main/java")

openApiGenerate {
    generatorName.set("java")
    inputSpec.set("$rootDir/createsend-openapi-v3.4.yaml")
    outputDir.set(layout.buildDirectory.dir("generated/openapi").get().asFile.path)
    apiPackage.set("com.createsend.api")
    modelPackage.set("com.createsend.api.model")
    invokerPackage.set("com.createsend.api.invoker")
    configOptions.set(
        mapOf(
            "library" to "native",
            "dateLibrary" to "java8",
            "openApiNullable" to "false",
            "hideGenerationTimestamp" to "true",
            "serializationLibrary" to "jackson",
        )
    )
}

sourceSets["main"].java.srcDir(generatedSrcDir)

tasks.compileJava {
    dependsOn("openApiGenerate")
}

tasks.named("sourcesJar") {
    dependsOn("openApiGenerate")
}

tasks.javadoc {
    dependsOn("openApiGenerate")
    (options as StandardJavadocDocletOptions).apply {
        // Javadoc expects doclint as a single option token (e.g. -Xdoclint:all,-missing).
        addStringOption("Xdoclint:all,-missing", "-quiet")
        encoding = "UTF-8"
        isFailOnError = false
    }
}

dependencies {
    implementation(libs.jackson.databind)
    implementation(libs.jackson.annotations)
    implementation(libs.jackson.datatype.jsr310)
    implementation(libs.slf4j.api)
    // Required for @javax.annotation.Generated and @javax.annotation.Nullable used by openapi-generator (removed from JDK 9+)
    implementation(libs.javax.annotation.api)
    implementation(libs.jsr305)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testImplementation(libs.wiremock)
    testRuntimeOnly(libs.slf4j.simple)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = TestExceptionFormat.FULL
    }
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.jacocoTestCoverageVerification {
    violationRules {
        rule {
            limit {
                minimum = "0.70".toBigDecimal()
            }
        }
    }
}

spotless {
    java {
        googleJavaFormat("1.22.0")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
        // Don't apply to generated code
        targetExclude("build/**")
    }
    kotlinGradle {
        ktlint("1.2.1")
        trimTrailingWhitespace()
        endWithNewline()
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            groupId = project.group.toString()
            artifactId = "campaignmonitor-java-sdk"
            version = project.version.toString()

            pom {
                name.set("Campaign Monitor Java SDK")
                description.set(
                    "Unofficial Java SDK for the Campaign Monitor API, " +
                        "generated from the OpenAPI 3.4 specification."
                )
                url.set("https://github.com/meetmarigold/campaignmonitor-java-sdk")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("meetmarigold")
                        name.set("Marigold Engineering")
                        email.set("engineering@meetmarigold.com")
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com/meetmarigold/campaignmonitor-java-sdk.git")
                    developerConnection.set(
                        "scm:git:ssh://github.com/meetmarigold/campaignmonitor-java-sdk.git"
                    )
                    url.set("https://github.com/meetmarigold/campaignmonitor-java-sdk")
                }
            }
        }
    }

    repositories {
        maven {
            name = "SonatypeCentral"
            // Sonatype Central Portal (successor to OSSRH, sunset 2025)
            url = uri(
                if (version.toString().endsWith("-SNAPSHOT"))
                    "https://central.sonatype.com/repository/maven-snapshots/"
                else
                    "https://central.sonatype.com/api/v1/publisher/upload"
            )
            credentials {
                username = System.getenv("SONATYPE_USERNAME") ?: ""
                password = System.getenv("SONATYPE_TOKEN") ?: ""
            }
        }
    }
}

signing {
    val signingKey: String? = System.getenv("GPG_SIGNING_KEY")
    val signingPassphrase: String? = System.getenv("GPG_SIGNING_PASSPHRASE")
    if (signingKey != null && signingPassphrase != null) {
        useInMemoryPgpKeys(signingKey, signingPassphrase)
        sign(publishing.publications["maven"])
    }
}
