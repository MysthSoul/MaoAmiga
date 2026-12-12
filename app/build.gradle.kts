plugins {
    id("com.android.application")
    // Lê o google-services.json (configuração do projeto Firebase)
    id("com.google.gms.google-services")
}

android {
    namespace = "pt.ubi.pdm.maoamiga"
    compileSdk = 35

    defaultConfig {
        applicationId = "pt.ubi.pdm.maoamiga"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    // Interface
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity:1.9.3")
    implementation("androidx.fragment:fragment:1.8.5")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("com.google.android.material:material:1.12.0")

    // Arquitetura (ViewModel + LiveData)
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata:2.8.7")

    // Base de dados local
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    // Impressão digital / desbloqueio do telemóvel
    implementation("androidx.biometric:biometric:1.1.0")

    // Localização e geofencing
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Mapa (OpenStreetMap): gratuito, não precisa de chave nem de conta
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    // Cuidador: contas (Auth) e dados partilhados (Firestore). O BoM escolhe versões compatíveis.
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // Tarefas periódicas em segundo plano (alertas do cuidador, sincronização do paciente)
    implementation("androidx.work:work-runtime:2.10.0")

    // QR: gerar a imagem (ZXing) e ler com a câmara (leitor do Google, não pede autorização de câmara)
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")

    // Testes
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
