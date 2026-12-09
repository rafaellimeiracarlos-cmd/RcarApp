plugins {
    alias(libs.plugins.android.application)
}

// RCarPremium: configuração de pré-publicação. Não coloque senhas ou keystores no projeto.
val playApplicationId = providers.gradleProperty("RCAR_APP_ID").orElse("com.example.rcarpremium").get()
val uploadStore = providers.environmentVariable("RCAR_UPLOAD_KEYSTORE").orNull
val uploadStorePassword = providers.environmentVariable("RCAR_UPLOAD_STORE_PASSWORD").orNull
val uploadKeyAlias = providers.environmentVariable("RCAR_UPLOAD_KEY_ALIAS").orNull
val uploadKeyPassword = providers.environmentVariable("RCAR_UPLOAD_KEY_PASSWORD").orNull
val signingIsConfigured = listOf(uploadStore, uploadStorePassword, uploadKeyAlias, uploadKeyPassword)
    .all { !it.isNullOrBlank() }

android {
    // Namespace mantido para preservar o código Kotlin sem mover todas as classes.
    namespace = "com.example.rcarpremium"
    compileSdk = 37

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    defaultConfig {
        // Sem RCAR_APP_ID preserva o ID de desenvolvimento. Defina o ID definitivo APENAS na publicação.
        applicationId = playApplicationId
        minSdk = 24
        targetSdk = 36 // Google Play: novos apps e atualizações desde 31/08/2026.
        versionCode = 42
        versionName = "3.5.30"
        // URLs oficiais só são incorporadas após a implantação HTTPS.
        val deletionUrl = System.getenv("RCAR_ACCOUNT_DELETION_URL").orEmpty()
        buildConfigField("String", "ACCOUNT_DELETION_URL", "\"$deletionUrl\"")
        val privacyUrl = System.getenv("RCAR_PRIVACY_POLICY_URL").orEmpty()
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"$privacyUrl\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (signingIsConfigured) {
            create("upload") {
                storeFile = file(uploadStore!!)
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            // Somente para testes offline: nunca publicar APK debug.
            buildConfigField("boolean", "ALLOW_LOCAL_ACCOUNTS", "true")
        }
        release {
            // A autenticação local não serve como verificação de autorização em produção.
            buildConfigField("boolean", "ALLOW_LOCAL_ACCOUNTS", "false")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (signingIsConfigured) signingConfig = signingConfigs.getByName("upload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Impede a criação ACIDENTAL de um AAB público com autenticação offline/dados sensíveis.
// O bloqueio será retirado em uma futura implementação de autenticação e autorização
// no backend (não basta fornecer uma variável para declarar isso como concluído).
val verifyPlayReleaseReadiness = tasks.register("verifyPlayReleaseReadiness") {
    group = "verification"
    description = "Verifica os bloqueios de segurança da publicação do RCarPremium"
    doLast {
        val missing = mutableListOf<String>()
        if (playApplicationId.startsWith("com.example.")) missing += "Defina RCAR_APP_ID único, sem 'com.example'"
        if (!signingIsConfigured) missing += "Configure as quatro variáveis RCAR_UPLOAD_* de assinatura"
        if (uploadStore != null && !file(uploadStore).isFile) missing += "O keystore de upload não foi encontrado"
        val api = System.getenv("RCAR_API_BASE_URL").orEmpty()
        if (!api.startsWith("https://")) missing += "Hospede o backend em HTTPS e defina RCAR_API_BASE_URL"
        val policyUrl = System.getenv("RCAR_PRIVACY_POLICY_URL").orEmpty()
        if (!policyUrl.startsWith("https://")) missing += "Publique e informe RCAR_PRIVACY_POLICY_URL"
        val deletionUrl = System.getenv("RCAR_ACCOUNT_DELETION_URL").orEmpty()
        if (!deletionUrl.startsWith("https://")) missing += "Publique e informe RCAR_ACCOUNT_DELETION_URL"
        missing += "INTEGRAÇÃO PENDENTE: migrar login, cadastro, sessão, pedidos e papéis CEO/DEV/RH para verificação no servidor"
        throw org.gradle.api.GradleException(
            "RCarPremium ainda não pode gerar release para Google Play:\n - ${missing.joinToString("\n - ")}\n" +
            "Use o build debug somente em testes. Consulte PUBLICACAO_CHECKLIST_v3.5.27.md."
        )
    }
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(verifyPlayReleaseReadiness)
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
