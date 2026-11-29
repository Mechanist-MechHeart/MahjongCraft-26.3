import com.doublemoon1119.mahjongcraft.buildlogic.includeSharedVersionSources

// Minecraft 26.3 中與載入器無關的程式與資源，由 Fabric 模組一起編譯；這個模組自己只對原版 Minecraft 編譯，
// 確認其中的程式不依賴任何載入器。
//
// 26.1 起 Minecraft 不再混淆：Fabric 使用非 re-map 的 Loom，直接以官方名稱編譯，不需要 mappings。

plugins {
    alias(libs.plugins.mahjongcraft.minecraft.mod)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.fabric.loom.nonremap)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.mahjongcraft.public.api.abi)
}

// 一起編譯跨版本共用的 platform/minecraft/mod。
includeSharedVersionSources()

publicApiAbi {
    includedNames.addAll(
        "com.doublemoon1119.mahjongcraft.platform.minecraft.mod.api.event.**",
        "com.doublemoon1119.mahjongcraft.platform.minecraft.mod.api.character.**",
        "com.doublemoon1119.mahjongcraft.platform.minecraft.mod.api.seating.**",
        "com.doublemoon1119.mahjongcraft.platform.minecraft.mod.api.registration.**",
        "com.doublemoon1119.mahjongcraft.platform.minecraft.mod.api.table.**",
        "com.doublemoon1119.mahjongcraft.platform.minecraft.mod.api.tableprop.**",
        "com.doublemoon1119.mahjongcraft.platform.minecraft.mod.extension.NativeMahjongExtension",
        "com.doublemoon1119.mahjongcraft.platform.minecraft.mod.extension.NativeMahjongClientExtension",
    )
}

loom {
    accessWidenerPath = file("src/main/resources/mahjongcraft.accesswidener")
}

repositories {
    maven("https://maven.fabricmc.net/")
    mavenCentral()
}

dependencies {
    minecraft(mc263.minecraft)
    // 本體附帶的專案模組與函式庫，與載入器模組相同的共用清單。
    minecraftModLibraries.addTo("implementation")
    implementation(libs.kotlinx.coroutines)
    implementation(libs.kotlinx.serialization.json)
    // 共用的 mixin 只對註解編譯；各載入器在執行時提供 Mixin 與 MixinExtras。
    // LWJGL 由 Minecraft 執行時提供，僅編譯期需要（GLFW 等）。
    compileOnly("org.lwjgl:lwjgl:3.4.3")
    compileOnly("org.lwjgl:lwjgl-glfw:3.4.3")
    compileOnly(mc263.mixin)
    compileOnly(mc263.mixinextras.common)

    testImplementation(kotlin("test"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(project(":testing:testing-mahjong-logic"))
    testImplementation(project(":testing:testing-mahjong-flow"))
}
