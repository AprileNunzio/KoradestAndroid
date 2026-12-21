plugins {
    alias(libs.plugins.koradest.kotlin.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(projects.core.model)
    api(projects.core.ai.api)
    api(libs.kotlinx.serialization.json)
    implementation(libs.javax.inject)
    testImplementation(libs.junit)
}

val generateLawIndex by tasks.registering {
    val lawsDir = layout.projectDirectory.dir("src/main/resources/laws")
    val outFile = layout.buildDirectory.file("generated/lawIndex/laws/index.txt")
    inputs.dir(lawsDir)
    outputs.file(outFile)
    doLast {
        val base = lawsDir.asFile
        val entries = base.walkTopDown()
            .filter { it.isFile && it.extension == "json" }
            .map { "laws/" + it.relativeTo(base).invariantSeparatorsPath }
            .sorted()
            .toList()
        val target = outFile.get().asFile
        target.parentFile.mkdirs()
        target.writeText(entries.joinToString("\n"))
    }
}

sourceSets.named("main") {
    resources.srcDir(layout.buildDirectory.dir("generated/lawIndex"))
}

tasks.named("processResources") {
    dependsOn(generateLawIndex)
}
