plugins {
    application
    alias(libs.plugins.javafx)
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.javafx.controls)
    implementation(libs.javafx.fxml)
    implementation(libs.javafx.graphics)
    implementation(libs.javafx.swing)
    implementation(libs.picocli)
    implementation(libs.logback.classic)
    implementation(libs.sshd.core)
    implementation(libs.sshd.common)
    implementation(libs.sshd.sftp) // Optional but good to have
    implementation(libs.winrm4j)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

javafx {
    version = libs.versions.javafx.get()
    modules("javafx.controls", "javafx.fxml", "javafx.graphics", "javafx.swing")
}

application {
    mainClass = "dev.antigravity.auditor.Main"
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}
