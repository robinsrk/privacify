plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val isProBuild = gradle.startParameter.taskNames.any { task ->
	task.contains("Pro", ignoreCase = true)
}

android {
    namespace = "dev.robin.privacify"
    compileSdk = 36
    
    defaultConfig {
        applicationId = "dev.robin.privacify"
        minSdk = 26
        targetSdk = 34
        versionCode = 30
        versionName = "3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Keep rules for the Xposed bridge, which lives in the pro module.
            val proRules = File(project.rootDir.parentFile, "privacify_pro/app/proguard-rules.pro")
            if (isProBuild && proRules.exists()) {
                proguardFile(proRules)
            }
        }
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    
    kotlinOptions {
        jvmTarget = "1.8"
    }
    
    buildFeatures {
        compose = true
    }
    
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

	sourceSets {
		if (isProBuild) {
			val proDir = File(project.rootDir.parentFile, "privacify_pro/app/src/main")
			if (!proDir.exists()) {
				throw GradleException("Pro module not found at $proDir. The privacify_pro/ directory is required for pro builds.")
			}
			getByName("main") {
				java.srcDirs(File(proDir, "java"))
				// META-INF/xposed/* must land at the APK root so LSPosed/Vector
				// recognises the Pro APK as an Xposed module.
				val proResources = File(proDir, "resources")
				if (proResources.exists()) {
					resources.srcDirs(proResources)
				}
			}
			getByName("debug").manifest.srcFile(File(proDir, "AndroidManifest.xml"))
			getByName("release").manifest.srcFile(File(proDir, "AndroidManifest.xml"))
		}
	}
}

tasks.register("assembleProDebug") {
	dependsOn("assembleDebug")
	description = "Assembles a debug build with Pro features (root/Shizuku hardware controls)"
	group = "build"
}

tasks.register("assembleProRelease") {
	dependsOn("assembleRelease")
	description = "Assembles a release build with Pro features (root/Shizuku hardware controls)"
	group = "build"
}

tasks.register("installProDebug") {
	dependsOn("installDebug")
	description = "Builds and installs debug APK with Pro features"
	group = "install"
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.shizuku)
    implementation(libs.shizuku.provider)
    
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // The Xposed bridge lives in the pro module; the API is provided by the
    // framework at runtime, so it is compile-only and never packaged.
    if (isProBuild) {
        compileOnly(libs.libxposed.api)
    }
}
