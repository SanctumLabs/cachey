import io.gitlab.arturbosch.detekt.Detekt

// Detekt Linting
val analysisDir = file(projectDir)
val configFile = file("$rootDir/conf/linting/detekt.yml")

val kotlinFiles = "**/*.kt"
val kotlinScriptFiles = "**/*.kts"
val resourceFiles = "**/resources/**"
val buildFiles = "**/build/**"

tasks.register<Detekt>("detektFormat") {
    group = "Linting"
    description = "Formats whole project."
    parallel = true
    disableDefaultRuleSets = true
    buildUponDefaultConfig = true
    autoCorrect = true
    setSource(analysisDir)
    include(kotlinFiles)
    exclude(resourceFiles)
    exclude(buildFiles)
    config.setFrom(listOf(configFile))
    reports {
        xml.required.set(false)
        html.required.set(false)
        txt.required.set(false)
    }
}

val detektAll = tasks.register<Detekt>("detektAll") {
    group = "Linting"
    description = "Runs the whole project at once."
    parallel = true
    buildUponDefaultConfig = true
    setSource(analysisDir)
    include(kotlinFiles)
    exclude(resourceFiles)
    exclude(buildFiles)
    config.setFrom(listOf(configFile))
    reports {
        xml.required.set(false)
        html.required.set(false)
        txt.required.set(false)
    }
}

// We install the hook at the first occasion
afterEvaluate {
    // We install the hook at the first occasion
    tasks["check"].dependsOn.add(detektAll)
}
