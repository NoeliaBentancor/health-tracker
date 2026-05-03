plugins {
    id("java-conventions")
}

group = "com.healthtracker"
version = "1.0.0"

repositories {
    mavenCentral()
}

// Pure Java module — no Spring, no Kafka runtime deps.
// Consumers pull in their own serialization/deserialization.
