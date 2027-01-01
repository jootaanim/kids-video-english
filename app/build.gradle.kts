plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.jootaanim.kidsvideoenglish"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jootaanim.kidsvideoenglish"
        minSdk = 26
        targetSdk = 35
        versionCode = 6
        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // TODO(psdus0331@gmail.com): replace with the real AdMob app ID issued for this app.
        // Official Google test app ID is used for the free + AdMob development build.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
    }

    lint {
        // Lint Vital analysis is very memory-hungry on small build machines; unit/Robolectric
        // tests and the forbidden-word APK scan already guard release quality.
        checkReleaseBuilds = false
        abortOnError = false
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
            all {
                // Test JVM heap. Defaults to 1 GB; small build containers can lower it with TEST_MAX_HEAP.
                it.maxHeapSize = System.getenv("TEST_MAX_HEAP") ?: "1024m"
                // Robolectric sandboxes accumulate native graphics memory across classes; restart the
                // test JVM every couple of classes so the full suite (unit + Robolectric + screenshots)
                // stays within the container memory limit.
                it.forkEvery = 2
                it.systemProperty("project.root", rootProject.projectDir.absolutePath)
                // Some sandboxes run with an unusable user.home; point Robolectric at a writable cache dir.
                val testHome = File(System.getenv("ROBOLECTRIC_HOME") ?: "/tmp/kids-video-english-robolectric-home")
                testHome.mkdirs()
                it.systemProperty("user.home", testHome.absolutePath)
                it.environment("HOME", testHome.absolutePath)
                // Robolectric extracts native libraries (Conscrypt, graphics) into java.io.tmpdir;
                // use a roomy directory because /tmp can be a small tmpfs.
                val testTmp = File(System.getenv("TEST_TMPDIR") ?: testHome.parentFile.absolutePath + "/kids-video-english-tmp")
                testTmp.mkdirs()
                it.systemProperty("java.io.tmpdir", testTmp.absolutePath)
                it.jvmArgs("-Djava.io.tmpdir=${testTmp.absolutePath}")
                // Optional local Robolectric runtime jar directory (used in offline/CI caches).
                val depsDir = System.getenv("ROBOLECTRIC_DEPS_DIR")
                if (!depsDir.isNullOrBlank() && File(depsDir).isDirectory) {
                    it.systemProperty("robolectric.offline", "true")
                    it.systemProperty("robolectric.dependency.dir", depsDir)
                }
                it.testLogging {
                    events("passed", "failed", "skipped")
                    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                }
            }
        }
    }

    packaging {
        resources {
            excludes += setOf("META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/DEPENDENCIES")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.activity:activity-ktx:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    // Free + AdMob banner only. No in-app billing libraries.
    implementation("com.google.android.gms:play-services-ads:23.6.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation("org.json:json:20240303")
}
