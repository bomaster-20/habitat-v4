import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val requestedVersionName: String =
    providers.gradleProperty("versionName").orNull?.takeIf { it.isNotBlank() } ?: "0.0.1-dev"
val requestedVersionCode: Int =
    providers.gradleProperty("versionCode").orNull?.toIntOrNull()?.takeIf { it > 0 } ?: 1

val releaseStorePath: String? = System.getenv("HABITAT_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val releaseStorePassword: String? = System.getenv("HABITAT_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
val releaseKeyAlias: String? = System.getenv("HABITAT_KEY_ALIAS")?.takeIf { it.isNotBlank() }
val releaseKeyPassword: String? = System.getenv("HABITAT_KEY_PASSWORD")?.takeIf { it.isNotBlank() }
val releaseStoreFile: File? = releaseStorePath?.let { File(it) }?.takeIf { it.exists() && it.isFile }
val hasReleaseSigning: Boolean =
    releaseStoreFile != null &&
        releaseStorePassword != null &&
        releaseKeyAlias != null &&
        releaseKeyPassword != null

val localDebugKeystore: File = file("${rootDir}/debug.keystore")

android {
    namespace = "com.habitat.companion.v4"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.habitat.companion.v4"
        minSdk = 26
        targetSdk = 36
        versionCode = requestedVersionCode
        versionName = requestedVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (localDebugKeystore.exists()) {
            create("debugConfig") {
                storeFile = localDebugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfigs.findByName("debugConfig")?.let { signingConfig = it }
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        create("minifiedDebug") {
            initWith(getByName("release"))
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            matchingFallbacks += listOf("release")
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.findByName("debugConfig")
                ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
        aidl = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
    arg("room.generateKotlin", "true")
}

composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_compiler_config.conf"))
}

tasks.register("habitatCheck") {
    group = "verification"
    description = "Enforces Habitat V4 architecture, line-cap, theme, motion, clock, permission, and hygiene laws."
    doLast {
        val srcRoot = file("src/main/java/com/habitat/companion/v4")
        val manifestFile = file("src/main/AndroidManifest.xml")
        val violations = mutableListOf<String>()
        val rawColorRegex = Regex("""\bColor\s*\(\s*0x|\bColor\.(Black|White)\b""")
        val motionAllocRegex = Regex("""\b(tween|spring)\s*\(|\bSpring\.""")
        val rawClockRegex = Regex("""\b(System\.currentTimeMillis|LocalDate\.now)\s*\(""")
        val parallelFileRegex = Regex("""(V2|New|Legacy|Overhaul|Temp)\.kt$""")
        val bannedApiRegex = Regex("""\b(PickVisualMedia|TakePicture|Shizuku|SYNC_DATA|SnackbarHost|SnackbarHostState|showSnackbar|getColumnIndexOrThrow)\b|projection\s*=\s*null""")
        val bareDeletedRegex = Regex(""""[^"]*\bdeleted\b[^"]*"""")
        val staleDbLabelRegex = Regex(""""[^"]*\bRoom v5\b[^"]*"""")
        val stringPrefixUndoRegex = Regex("""\.startsWith\s*\(\s*"Deleted""")
        val onDrawShapeAllocRegex = Regex("""\b(RoundedPolygon|Morph)\s*\(""")
        val silentCatchRegex = Regex("""catch\s*\([^)]*\)\s*\{\s*(emptyList\(\)|emptySet\(\)|null)?\s*\}""")
        val barePhase1WidgetRegex = Regex("""(?<!HabitatMorph)(?<!Habitat)\b(Icon|IconButton|Button|TextButton|FilterChip)\s*\(""")
        val androidImportRegex = Regex("""^import\s+android\.""")
        val featureImportRegex = Regex("""^import\s+com\.habitat\.companion\.v4\.feature\.([a-zA-Z0-9_]+)\.""")

        srcRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { f ->
            val rel = f.relativeTo(srcRoot).invariantSeparatorsPath
            val lines = f.readLines()
            val maxLines = when {
                rel == "app/AppNavHost.kt" -> 120
                rel.startsWith("feature/settings/studio/") -> 240
                else -> 300
            }
            if (lines.size > maxLines) {
                violations += "LINE_CAP: $rel has ${lines.size} lines (max $maxLines)"
            }
            if (parallelFileRegex.containsMatchIn(f.name)) {
                violations += "PARALLEL_FILE: $rel matches banned suffix"
            }
            val inPalette = rel == "core/design/theme/HabitatPalette.kt"
            val inMotion = rel.startsWith("core/design/motion/")
            val inDomain = rel.startsWith("core/domain/")
            val inData = rel.startsWith("core/data/")
            val inIntegration = rel.startsWith("integration/")
            val inPhase1Morph = rel.startsWith("feature/calendar/") || rel.startsWith("feature/tasks/")
            val isSystemClock = rel == "core/data/time/SystemHabitatClock.kt"
            val currentFeature = if (rel.startsWith("feature/")) rel.split("/").getOrNull(1) else null

            val blockCommentRegex = Regex("""/\*[\s\S]*?\*/""")
            val strippedText = blockCommentRegex.replace(lines.joinToString("\n")) { m -> "\n".repeat(m.value.count { it == '\n' }) }
            val strippedLines = strippedText.split("\n")
            var inDrawBlock = false
            var drawBraceDepth = 0
            strippedLines.forEachIndexed { idx, rawLine ->
                val line = rawLine.substringBefore("//")
                val trimmed = line.trim()
                if (!inDrawBlock && Regex("""\b(onDraw|drawBehind|drawWithContent)\s*\{""").containsMatchIn(line)) {
                    inDrawBlock = true
                    drawBraceDepth = 0
                }
                if (inDrawBlock) {
                    drawBraceDepth += line.count { it == '{' } - line.count { it == '}' }
                }
                if (trimmed.isNotEmpty()) {
                    if (!inPalette && rawColorRegex.containsMatchIn(line)) {
                        violations += "RAW_COLOR: $rel:${idx + 1}: $trimmed"
                    }
                    if (!inMotion && motionAllocRegex.containsMatchIn(line)) {
                        violations += "MOTION_SPEC_LEAK: $rel:${idx + 1}: $trimmed"
                    }
                    if ((inDomain || inData) && !isSystemClock && rawClockRegex.containsMatchIn(line)) {
                        violations += "RAW_CLOCK: $rel:${idx + 1}: $trimmed"
                    }
                    if (bannedApiRegex.containsMatchIn(line)) {
                        violations += "BANNED_API: $rel:${idx + 1}: $trimmed"
                    }
                    if (staleDbLabelRegex.containsMatchIn(line)) {
                        violations += "STALE_DB_LABEL: $rel:${idx + 1}: $trimmed"
                    }
                    if (stringPrefixUndoRegex.containsMatchIn(line)) {
                        violations += "STRING_PREFIX_UNDO: $rel:${idx + 1}: $trimmed"
                    }
                    if (f.name.startsWith("TasksOrg") && bareDeletedRegex.containsMatchIn(line)) {
                        violations += "TASKS_ORG_BARE_DELETED: $rel:${idx + 1}: $trimmed"
                    }
                    if (inDrawBlock && onDrawShapeAllocRegex.containsMatchIn(line)) {
                        violations += "ONDRAW_SHAPE_ALLOC: $rel:${idx + 1}: $trimmed"
                    }
                    if ((inIntegration || inData) && silentCatchRegex.containsMatchIn(line)) {
                        violations += "SILENT_CATCH: $rel:${idx + 1}: $trimmed"
                    }
                    if (inPhase1Morph && barePhase1WidgetRegex.containsMatchIn(line)) {
                        violations += "PHASE1_BARE_WIDGET: $rel:${idx + 1}: $trimmed"
                    }
                    if (inDomain && androidImportRegex.containsMatchIn(trimmed)) {
                        violations += "DOMAIN_ANDROID_IMPORT: $rel:${idx + 1}: $trimmed"
                    }
                    if (currentFeature != null) {
                        val m = featureImportRegex.find(trimmed)
                        if (m != null && m.groupValues[1] != currentFeature) {
                            violations += "CROSS_FEATURE_IMPORT: $rel:${idx + 1}: imports feature.${m.groupValues[1]}"
                        }
                    }
                }
                if (inDrawBlock && drawBraceDepth <= 0) {
                    inDrawBlock = false
                }
            }
        }

        if (manifestFile.exists()) {
            val manifestText = manifestFile.readText()
            val bannedPerms = listOf(
                "READ_MEDIA_IMAGES",
                "READ_MEDIA_VIDEO",
                "READ_EXTERNAL_STORAGE",
                "WRITE_EXTERNAL_STORAGE",
                "QUERY_ALL_PACKAGES",
            )
            bannedPerms.forEach { perm ->
                if (manifestText.contains(perm)) {
                    violations += "BANNED_PERMISSION: AndroidManifest.xml declares $perm"
                }
            }
            listOf(
                "android.permission.RECORD_AUDIO",
                "android.permission.READ_CALENDAR",
                "android.permission.WRITE_CALENDAR",
            ).forEach { req ->
                if (!manifestText.contains(req)) {
                    violations += "MISSING_PERMISSION: AndroidManifest.xml must declare $req"
                }
            }
        }

        // Anti-orphan check across Curbox, Gemini/AI, proof, tasks, and prefs packages
        val allMainKt = srcRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        val mainTexts = allMainKt.associateWith { it.readText() }
        val manifestTextAll = if (manifestFile.exists()) manifestFile.readText() else ""
        val declRegex = Regex("""(?m)^((?:internal\s+|sealed\s+|data\s+|abstract\s+|open\s+|enum\s+)*)(?:class|object|interface)\s+([A-Z][A-Za-z0-9_]+)""")
        listOf(
            "core/domain/curbox",
            "integration/curbox",
            "core/domain/ai",
            "core/domain/proof",
            "core/domain/tasks",
            "integration/ai",
            "core/data/prefs",
        ).forEach { sub ->
            val dir = File(srcRoot, sub)
            if (dir.exists()) {
                dir.listFiles()?.filter { it.isFile && it.extension == "kt" }?.forEach { cf ->
                    val ownText = mainTexts[cf].orEmpty()
                    val decls = declRegex.findAll(ownText).map { it.groupValues[1].contains("data ") to it.groupValues[2] }.distinctBy { it.second }.toList()
                    val usedList = decls.filter { (_, sym) ->
                        val refRegex = Regex("""\b$sym\b""")
                        mainTexts.any { (other, text) -> other != cf && refRegex.containsMatchIn(text) } || refRegex.containsMatchIn(manifestTextAll)
                    }.map { it.second }.toSet()
                    if (decls.isNotEmpty() && usedList.isEmpty()) {
                        violations += "ORPHAN: ${cf.relativeTo(srcRoot).invariantSeparatorsPath} has 0 non-test callers"
                    }
                    decls.forEach { (isData, sym) ->
                        val sameFileReturnOrField = usedList.isNotEmpty() && Regex("""\b$sym\b""").findAll(ownText).count() > 1
                        if (!isData && sym !in usedList && !sameFileReturnOrField) {
                            violations += "ORPHAN: ${cf.relativeTo(srcRoot).invariantSeparatorsPath} declares '$sym' with 0 non-test callers"
                        }
                    }
                }
            }
        }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "habitatCheck failed with ${violations.size} violation(s):\n" +
                    violations.take(60).joinToString("\n")
            )
        }
        println("habitatCheck PASSED: 0 violations across ${allMainKt.size} Kotlin files.")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.compose)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.reorderable)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
