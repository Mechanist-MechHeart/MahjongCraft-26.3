import com.doublemoon1119.mahjongcraft.buildlogic.MinecraftModPackagingExtension
import com.doublemoon1119.mahjongcraft.buildlogic.includeResourcesOf
import com.doublemoon1119.mahjongcraft.buildlogic.includeSharedVersionSources
import com.doublemoon1119.mahjongcraft.buildlogic.includeSourcesOf
import com.doublemoon1119.mahjongcraft.buildlogic.modrinth

plugins {
    alias(libs.plugins.mahjongcraft.minecraft.loader)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.fabric.loom.nonremap)
    alias(libs.plugins.koin.compiler)
}

configure<MinecraftModPackagingExtension> {
    dependencyRequirements.put("minecraft", mc263.versions.require.fabric.minecraft)
    dependencyRequirements.put("fabricLoader", mc263.versions.require.fabric.loader)
    dependencyRequirements.put("fabricApi", mc263.versions.require.fabric.api)
    dependencyRequirements.put("fabricLanguageKotlin", mc263.versions.require.fabric.language.kotlin)
}

// 提供未重新映射的本體伺服端與完整執行依賴，供同版本的其他開發用 mod 啟動。
configurations.create("namedRuntimeElements") {
    isCanBeResolved = false
    isCanBeConsumed = true
    extendsFrom(configurations.implementation.get(), configurations.runtimeOnly.get())
    outgoing.artifact(tasks.named("jar"))
}

repositories {
    modrinth()
    maven("https://maven.fabricmc.net/")
    mavenCentral()
}

// mod 與 fabric 兩個模組都帶著 access widener，打包時以 fabric 的那份為準。
tasks.withType<ProcessResources>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

loom {
    accessWidenerPath = file("src/main/resources/mahjongcraft.accesswidener")

    runs {
        named("client") {
            runDirectory.set(layout.projectDirectory.dir("run/client"))
        }
        named("server") {
            runDirectory.set(layout.projectDirectory.dir("run/server"))
        }
    }
}

// 一起編譯跨版本共用的 platform/minecraft/fabric；這裡只放 26.3 的 Fabric 專屬部分。
includeSharedVersionSources()

// 材質、模型與翻譯放在跨版本、跨載入器共用的 :minecraft_common，與本模組的資源一起打包。
includeResourcesOf(":minecraft_common", "src/jvmMain")
includeSourcesOf(":minecraft_v26.3_mod")

// mod 模組的 access transformer 只給 Forge 與 mod 模組自己編譯用；Fabric 啟用自己的 access widener。
tasks.processResources {
    exclude("META-INF/accesstransformer.cfg")
}

dependencies {
    minecraft(mc263.minecraft)
    // LWJGL 由 Minecraft 執行時提供，僅編譯期需要。
    compileOnly("org.lwjgl:lwjgl:3.4.3")
    compileOnly("org.lwjgl:lwjgl-glfw:3.4.3")
    implementation(mc263.fabric.loader)
    implementation(mc263.fabric.api)
    implementation(mc263.fabric.language.kotlin)

    minecraftModLibraries.addTo("implementation")
    minecraftModLibraries.addTo("include", excludeRuntimeProvided = true)

    // ModMenu 整合只對 ModMenu 的 API 編譯；玩家有安裝 ModMenu 時才會載入整合的進入點。
    compileOnly(mc263.mod.menu)

    testImplementation(kotlin("test"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(project(":mahjong-ai"))
    testImplementation(project(":testing:testing-mahjong-logic"))
    testImplementation(project(":testing:testing-mahjong-flow"))
}
