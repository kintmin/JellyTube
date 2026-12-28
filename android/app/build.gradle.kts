import com.android.build.api.artifact.ArtifactTransformationRequest
import com.android.build.api.artifact.SingleArtifact
import com.kintmin.buildSrc.AppConfiguration
import com.kintmin.buildSrc.AppEdition
import com.kintmin.buildSrc.BenchmarkSeedContract
import com.kintmin.buildSrc.DeepLinkConstantsSource
import com.kintmin.buildSrc.ManifestPlaceholdersKey
import com.kintmin.buildSrc.PropertyName
import com.kintmin.buildSrc.SigningConfigName
import com.kintmin.buildSrc.StoreEditionConfiguration
import com.kintmin.buildSrc.releaseAppName
import com.kintmin.buildSrc.verifyManifestClassesSurvived
import com.kintmin.buildSrc.verifyWildcardKeepsAreReviewed
import org.gradle.process.ExecOperations
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File
import javax.inject.Inject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.sentry.android)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.aboutlibraries)
}

val appEdition = AppEdition.parse(providers.gradleProperty(AppEdition.PROPERTY).orNull)
val isStoreEdition = appEdition == AppEdition.STORE
val editionApplicationId =
    if (isStoreEdition) StoreEditionConfiguration.APPLICATION_ID else AppConfiguration.APPLICATION_ID
val editionReleaseAppName = appEdition.releaseAppName()
val editionDebugAppName =
    if (isStoreEdition) StoreEditionConfiguration.DEBUG_APP_NAME else AppConfiguration.DEBUG_APP_NAME

android {
    namespace = "com.kintmin.jellytube"
    compileSdk = AppConfiguration.COMPILE_SDK
    ndkVersion = AppConfiguration.NDK_VERSION

    defaultConfig {
        applicationId = editionApplicationId
        minSdk = AppConfiguration.MIN_SDK
        targetSdk = AppConfiguration.TARGET_SDK
        versionCode = AppConfiguration.VERSION_CODE
        versionName = AppConfiguration.VERSION_NAME
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 시드 입구의 계약. 구현은 benchmarkRelease 소스셋에만 있고, 부르는 쪽은 :android:benchmark 다.
        buildConfigField("String", "SEED_EXTRA_TRACK_COUNT", "\"${BenchmarkSeedContract.EXTRA_TRACK_COUNT}\"")
        buildConfigField("String", "SEED_STATUS_DONE", "\"${BenchmarkSeedContract.STATUS_DONE}\"")
        buildConfigField("String", "SEED_TRACK_TITLE_PREFIX", "\"${BenchmarkSeedContract.TRACK_TITLE_PREFIX}\"")

        // intent-filter 의 스킴·호스트는 DeepLinkConstants 에서 읽어 넣는다. 복제하면 한쪽만 바뀐다.
        manifestPlaceholders[ManifestPlaceholdersKey.DEEP_LINK_SCHEME] =
            DeepLinkConstantsSource.read(rootDir, "SCHEME")
        manifestPlaceholders[ManifestPlaceholdersKey.DEEP_LINK_HOST] =
            DeepLinkConstantsSource.read(rootDir, "HOST")
        val launcherIcon = if (isStoreEdition) "ic_launcher_store" else "ic_launcher"
        manifestPlaceholders[ManifestPlaceholdersKey.APP_ICON] = "@mipmap/$launcherIcon"
        manifestPlaceholders[ManifestPlaceholdersKey.APP_ROUND_ICON] = "@mipmap/${launcherIcon}_round"
    }

    signingConfigs {
        // 어느 PC 에서 빌드해도 개발용 앱을 지우지 않고 덮어 설치할 수 있게 debug 키를 저장소에 둔다.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // 릴리스 키는 저장소 밖에 있다. 없는 클론에서도 나머지 빌드는 되고 release 는 서명 없이 나온다.
        val releaseStoreFile = findProperty(PropertyName.STORE_FILE)?.toString()
        if (releaseStoreFile != null) {
            create(SigningConfigName.RELEASE) {
                storeFile = file(releaseStoreFile)
                storePassword = findProperty(PropertyName.STORE_PASSWORD).toString()
                keyAlias = findProperty(PropertyName.KEY_ALIAS).toString()
                keyPassword = findProperty(PropertyName.KEY_PASSWORD).toString()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            manifestPlaceholders[ManifestPlaceholdersKey.APP_LABEL] = editionReleaseAppName
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName(SigningConfigName.RELEASE)
        }
        debug {
            ndk { abiFilters += listOf("x86_64") }
            isMinifyEnabled = false
            isShrinkResources = false
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            manifestPlaceholders[ManifestPlaceholdersKey.APP_LABEL] = editionDebugAppName
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

/**
 * 산출 APK 파일명을 "<JellyTube|Soundgrain>_<versionName>_<versionCode>_<variant>_<시각>.apk" 로 바꾼다.
 * GitHub Release 가 자산 이름에서 영숫자·`.`·`-`·`_` 외의 문자를 `.` 로 바꾸므로 괄호를 쓰지 않는다.
 *
 * AGP 9 부터 variant.outputs 의 outputFileName 을 직접 고치던 internal API(VariantOutputImpl)가
 * 사라져서, 공개 API 인 Artifacts transform 으로 APK 를 복사하며 이름을 붙인다.
 */
abstract class RenameApkTask : DefaultTask() {

    @get:InputFiles
    abstract val apkFolder: DirectoryProperty

    @get:OutputDirectory
    abstract val outFolder: DirectoryProperty

    @get:Input
    abstract val variantName: Property<String>

    @get:Input
    abstract val filePrefix: Property<String>

    @get:Internal
    abstract val transformationRequest: Property<ArtifactTransformationRequest<RenameApkTask>>

    @TaskAction
    fun taskAction() {
        val time = Instant.now().atZone(ZoneId.systemDefault()).toLocalDateTime()
        val timeString = DateTimeFormatter.ofPattern("yyyy.MM.dd_HH.mm.ss").format(time)
        transformationRequest.get().submit(this) { builtArtifact ->
            val target = File(
                outFolder.get().asFile,
                "${filePrefix.get()}_${AppConfiguration.VERSION_NAME}_${AppConfiguration.VERSION_CODE}_${variantName.get()}_$timeString.apk"
            )
            File(builtArtifact.outputFile).copyTo(target, overwrite = true)
            target
        }
    }
}

/** Rust crate 를 cargo-ndk 로 빌드해 `<abi>/lib*.so` 모양으로 내놓는다. */
abstract class CargoNdkTask @Inject constructor(
    private val execOperations: ExecOperations,
) : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val crateSources: ConfigurableFileCollection

    @get:Internal
    abstract val crateDir: DirectoryProperty

    @get:Input
    abstract val abis: ListProperty<String>

    @get:Input
    abstract val platform: Property<Int>

    @get:Internal
    abstract val ndkDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun build() {
        val out = outputDir.get().asFile
        out.deleteRecursively()
        // IDE 가 띄운 Gradle 은 셸의 PATH 를 물려받지 않아 rustup 이 깐 cargo 를 못 찾는다.
        val cargoBin = File(System.getenv("CARGO_HOME") ?: "${System.getProperty("user.home")}/.cargo", "bin")
        val cargo = listOf("cargo", "cargo.exe").map { File(cargoBin, it) }.firstOrNull { it.isFile }?.absolutePath ?: "cargo"
        execOperations.exec {
            workingDir = crateDir.get().asFile
            environment("ANDROID_NDK_HOME", ndkDir.get().asFile.absolutePath)
            environment("PATH", cargoBin.absolutePath + File.pathSeparator + System.getenv("PATH"))
            commandLine(
                listOf(cargo, "ndk") +
                    abis.get().flatMap { listOf("-t", it) } +
                    listOf("--platform", platform.get().toString(), "-o", out.absolutePath, "build", "--release"),
            )
        }
    }
}

val rustCrates = mapOf(
    "Effect" to rootProject.layout.projectDirectory.dir("shared/presentation/native/effect"),
    "Pitch" to rootProject.layout.projectDirectory.dir("shared/data/native/pitch"),
)
fun registerCargoNdk(name: String, crate: Directory, abiList: List<String>) = tasks.register<CargoNdkTask>(name) {
    crateSources.from(crate.dir("src"), crate.file("Cargo.toml"), crate.file("Cargo.lock"))
    crateDir.set(crate)
    abis.set(abiList)
    platform.set(AppConfiguration.MIN_SDK)
    ndkDir.set(androidComponents.sdkComponents.ndkDirectory)
    outputDir.set(layout.buildDirectory.dir("rustJniLibs/$name"))
}
val releaseAbis = android.defaultConfig.ndk.abiFilters.toList()
val debugAbis = releaseAbis + android.buildTypes.getByName("debug").ndk.abiFilters
val cargoNdkRelease = rustCrates.map { (name, crate) -> registerCargoNdk("cargoNdk${name}Release", crate, releaseAbis) }
val cargoNdkDebug = rustCrates.map { (name, crate) -> registerCargoNdk("cargoNdk${name}Debug", crate, debugAbis) }

androidComponents {
    onVariants { variant ->
        val cargoNdkTasks = if (variant.buildType == "debug") cargoNdkDebug else cargoNdkRelease
        cargoNdkTasks.forEach { variant.sources.jniLibs?.addGeneratedSourceDirectory(it, CargoNdkTask::outputDir) }
    }
    onVariants { variant ->
        val renameApk = tasks.register<RenameApkTask>(
            "rename${variant.name.replaceFirstChar(Char::uppercaseChar)}Apk"
        ) {
            variantName.set(variant.name)
            filePrefix.set(if (isStoreEdition) "Soundgrain" else "JellyTube")
        }
        val request = variant.artifacts.use(renameApk)
            .wiredWithDirectories(RenameApkTask::apkFolder, RenameApkTask::outFolder)
            .toTransformMany(SingleArtifact.APK)
        renameApk.configure { transformationRequest.set(request) }
    }
    // baselineprofile 플러그인이 release 를 본떠 만드는 빌드 타입이다.
    onVariants { variant ->
        if (variant.buildType in setOf("benchmarkRelease", "nonMinifiedRelease")) {
            variant.applicationId.set(editionApplicationId + AppConfiguration.PERF_APPLICATION_ID_SUFFIX)
            variant.manifestPlaceholders.put(ManifestPlaceholdersKey.APP_LABEL, AppConfiguration.PERF_APP_NAME)
            // 출시하지 않는 앱이라 릴리스 키가 없는 PC 에서도 기기에 깔 수 있게 debug 키로 서명한다.
            variant.signingConfig.setConfig(android.signingConfigs.getByName("debug"))
        }
    }

    // 스토어 버전의 아이콘과, 덜어낸 기능의 권한·컴포넌트를 지우는 매니페스트.
    if (isStoreEdition) {
        onVariants { variant ->
            variant.sources.res?.addStaticSourceDirectory("src/store/res")
            variant.sources.manifests.addStaticManifestFile("src/store/AndroidManifest.xml")
        }
    }

    // 플러그인이 만든 빌드 타입은 DSL 소스셋이 없어 `src/<타입>/AndroidManifest.xml` 이 병합되지
    // 않는다. Kotlin 은 관례로 컴파일되므로 manifest 만 조용히 빠져, 시드 입구가 APK 에서 사라진다.
    onVariants(selector().withBuildType("benchmarkRelease")) { variant ->
        variant.sources.manifests.addStaticManifestFile("src/benchmarkRelease/AndroidManifest.xml")
    }

    onVariants(selector().withBuildType("release")) { variant ->
        val suffix = variant.name.replaceFirstChar(Char::uppercaseChar)
        val minifyTask = "minify${suffix}WithR8"
        val mergedManifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
        // R8 산출물. AGP 의 공개 artifact 가 아니라 관례적 경로라, 없으면 통과가 아니라 실패다.
        // 같은 폴더에 다른 태스크도 쓰므로 폴더가 아니라 파일만 잡는다.
        val usageFile = layout.buildDirectory.file("outputs/mapping/${variant.name}/usage.txt")
        val configurationFile = layout.buildDirectory.file("outputs/mapping/${variant.name}/configuration.txt")
        val reviewedKeeps = layout.projectDirectory.file("r8-wildcard-keeps.txt")
        val reportDir = layout.buildDirectory.dir("reports/r8-keep-rules/${variant.name}")
        val appNamespace = android.namespace.toString()

        val verify = tasks.register("verify${suffix}KeepRules") {
            group = "verification"
            description = "매니페스트가 이름으로 부르는 클래스가 R8 에 지워졌는지, 그리고 멤버를 지키지 않는 와일드카드 keep 규칙이 새로 들어왔는지 본다."
            dependsOn(minifyTask)
            inputs.file(mergedManifest)
            inputs.file(reviewedKeeps)
            inputs.files(usageFile, configurationFile)
            outputs.dir(reportDir)
            doLast {
                verifyManifestClassesSurvived(
                    manifest = mergedManifest.get().asFile,
                    usage = usageFile.get().asFile,
                    report = File(reportDir.get().asFile, "manifest-classes.txt"),
                    appNamespace = appNamespace,
                )
                verifyWildcardKeepsAreReviewed(
                    configuration = configurationFile.get().asFile,
                    reviewed = reviewedKeeps.asFile,
                    report = File(reportDir.get().asFile, "wildcard-keeps.txt"),
                )
            }
        }
        // matching 으로 걸면 AGP 가 태스크 이름을 바꾸는 날 finalizer 가 조용히 사라져, 릴리스 빌드가
        // 검사 없이 지나간다. named 는 그때 설정 단계에서 바로 터진다.
        afterEvaluate { tasks.named(minifyTask) { finalizedBy(verify) } }
    }
}

sentry {
    org.set(AppConfiguration.SENTRY_ORG)
    projectName.set(AppConfiguration.SENTRY_PROJECT)
    // 토큰이 없는 클론에서도 release 빌드가 되도록, 그때는 mapping 을 올리지 않는다.
    val sentryAuthToken = findProperty(PropertyName.SENTRY_AUTH_TOKEN)?.toString()
    authToken.set(sentryAuthToken)
    autoUploadProguardMapping.set(sentryAuthToken != null)
    // SDK 는 shared:data 가 KMP SDK 로 가져온다. 플러그인이 또 넣으면 버전이 갈린다.
    autoInstallation { enabled.set(false) }
    tracingInstrumentation { enabled.set(false) }
}

dependencies {
    implementation(project(":shared:presentation"))
    implementation(project(":shared:log"))
    implementation(project(":shared:domain"))
    implementation(project(":shared:data"))
    implementation(project(":shared:file-share"))

    implementation(libs.koin.android)
    implementation(libs.koin.workmanager)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.datetime)

    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.exoplayer)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":android:benchmark"))
    // androidx compose BOM 을 같이 두면 androidx.compose.ui 버전이 CMP 포크와 충돌한다.
    // compose·navigation 은 선언하지 않는다.

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.koin.test)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}

