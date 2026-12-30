import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    java
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

// Rebuild modules keep the voyager- prefix their artifacts had before the modules moved under voyager/, so the
// archive name is derived from the project path: :voyager:server -> voyager-server. Tooling under tools/ also applies
// this convention and keeps the default archive name, so only the :voyager:* projects are renamed here.
if (project.path.startsWith(":voyager:")) {
    base {
        archivesName.set("voyager-" + project.path.substringAfterLast(':'))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
    options.encoding = "UTF-8"
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

dependencies {
    compileOnly(libs.findLibrary("jetbrains-annotations").orElseThrow())
    testImplementation(platform(libs.findLibrary("junit-bom").orElseThrow()))
    testImplementation(libs.findLibrary("junit-jupiter").orElseThrow())
    testImplementation(libs.findLibrary("assertj").orElseThrow())
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
