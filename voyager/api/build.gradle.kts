plugins {
    id("voyager.java-conventions")
    `java-library`
}

dependencies {
    // Catalogue identifiers are Adventure keys (ADR-0040). Only the key package is used here, and the ArchUnit rule in
    // voyager/fitness keeps it that way. The version is the one the platform resolves through adventure-api.
    api("net.kyori:adventure-key:5.2.0")
}
