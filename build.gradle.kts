tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}

plugins {
    id("java")
    application
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    implementation("com.google.code.gson:gson:2.14.0")
    implementation("org.xerial:sqlite-jdbc:3.55.0.0")
    implementation("org.slf4j:slf4j-nop:2.0.20")

    implementation("org.telegram:telegrambots-longpolling:7.9.0")
    implementation("org.telegram:telegrambots-client:7.9.0")
}

application {
    mainClass.set("bot.TelegramBotMain")
}

tasks.test {
    useJUnitPlatform()
}