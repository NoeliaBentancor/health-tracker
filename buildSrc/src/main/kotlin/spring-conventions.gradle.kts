plugins {
    id("java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

group = "com.healthtracker"
version = "1.0.0"

configurations {
    compileOnly {
        extendsFrom(configurations.annotationProcessor.get())
    }
}

repositories {
    mavenCentral()
}

// Virtual threads — requires no code change; Spring handles the rest
tasks.withType<org.springframework.boot.gradle.tasks.run.BootRun> {
    systemProperty("spring.threads.virtual.enabled", "true")
}
