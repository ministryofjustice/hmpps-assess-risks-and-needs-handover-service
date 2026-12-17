import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.springframework.boot.gradle.tasks.run.BootRun

plugins {
  id("uk.gov.justice.hmpps.gradle-spring-boot") version "11.1.4"
  kotlin("plugin.spring") version "2.5.0"
}

sourceSets {
  create("integrationTest") {
    compileClasspath += sourceSets["main"].output + sourceSets["test"].output
    runtimeClasspath += sourceSets["main"].output + sourceSets["test"].output
  }
}

configurations.named("integrationTestImplementation") {
  extendsFrom(configurations.testImplementation.get())
}

configurations {
  testImplementation { exclude(group = "org.junit.vintage") }
}

ext["tomcat.version"] = "11.0.29"

dependencies {
  implementation("uk.gov.justice.service.hmpps:hmpps-kotlin-spring-boot-starter:3.1.0")
  implementation("org.springframework.boot:spring-boot-starter-webflux")
  implementation("org.springframework.boot:spring-boot-starter-webclient")

  // Redis dependencies
  implementation("org.springframework.boot:spring-boot-starter-data-redis")
  implementation("org.springframework.boot:spring-boot-starter-session-data-redis")

  // Security/oauth2 dependencies
  implementation("org.springframework.boot:spring-boot-starter-security")
  implementation("org.springframework.boot:spring-boot-starter-oauth2-authorization-server")

  implementation("org.bouncycastle:bcprov-jdk18on:1.87")
  implementation("org.bouncycastle:bcpkix-jdk18on:1.87")

  // Force opentelemetry past the applicationinsights-agent's 1.62.0 pin — 1.65.0 fixes CVE-2026-54285
  implementation("io.opentelemetry:opentelemetry-api:1.68.0")
  implementation("io.opentelemetry:opentelemetry-common:1.68.0")
  implementation("io.opentelemetry:opentelemetry-context:1.68.0")

  // Audit
  implementation("uk.gov.justice.service.hmpps:hmpps-sqs-spring-boot-starter:7.6.0")

  // OpenAPI dependencies
  implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1")
  // Force the swagger-ui webjar past springdoc's 5.32.11 pin — 5.32.14 bundles the DOMPurify 3.4.13 XSS fix (CVE-2026-75838)
  implementation("org.webjars:swagger-ui:5.36.0")

  // MVC
  implementation("org.springframework.boot:spring-boot-starter-thymeleaf")
  implementation("nz.net.ultraq.thymeleaf:thymeleaf-layout-dialect:4.0.1")
  implementation("org.webjars.npm:govuk-frontend:6.6.0")
  implementation("org.webjars:webjars-locator-lite:1.1.5")

  // Test dependencies
  testImplementation(kotlin("test"))
  testImplementation("uk.gov.justice.service.hmpps:hmpps-kotlin-spring-boot-starter-test:3.1.0")
  testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
  testImplementation("net.datafaker:datafaker:3.0.0")
  testImplementation("com.ninja-squad:springmockk:4.0.2")
  testImplementation("org.wiremock:wiremock-standalone:3.13.2")
  testImplementation("io.jsonwebtoken:jjwt-impl:0.13.0")
  testImplementation("io.jsonwebtoken:jjwt-jackson:0.13.0")
  testImplementation("org.jetbrains.kotlin:kotlin-test-junit5:2.5.0")
}

kotlin {
  jvmToolchain(25)
}

tasks {
  withType<KotlinCompile> {
    compilerOptions {
      jvmTarget = JvmTarget.JVM_25
      freeCompilerArgs.addAll("-Xannotation-default-target=param-property")
    }
  }
  withType<BootRun> {
    jvmArgs = listOf(
      "-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005",
    )
  }

  test {
    exclude("**/integration/**")
    exclude("**/src/integrationTest/**")
  }
}

tasks.register<Test>("integrationTest") {
  description = "Runs integration tests."
  group = "verification"

  testClassesDirs = sourceSets["integrationTest"].output.classesDirs
  classpath = sourceSets["integrationTest"].runtimeClasspath

  // Optional: Force tests to run even if outputs haven't changed
  outputs.upToDateWhen { false }

  useJUnitPlatform {
    providers.environmentVariable("TEST_TAG").orNull?.let { includeTags(it) }
  }

  testLogging {
    showStandardStreams = true
    events("passed", "skipped", "failed")

    showExceptions = true
    showCauses = true
    showStackTraces = true
  }
}

tasks.named("integrationTest") {
  onlyIf {
    !gradle.startParameter.taskNames.any { it.contains("koverHtmlReport") }
  }
}
