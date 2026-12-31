plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.xingyun.studytracker.core.database"
    compileSdk = 35

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

// Export the Room schema as JSON into core/database/schemas (committed).
// With a schema snapshot per version, a future migration test can open the
// old schema, run the migration, and compare it with the new one.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    // api, not implementation: StudyDatabase exposes RoomDatabase as its
    // supertype, so every consumer of this module (currently :app, through
    // :core:data) needs Room on its compile classpath to resolve the type.
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
