package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.server.persistence

import com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla.computeSavedData
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.storage.LevelResource
import net.minecraft.world.level.storage.SavedDataStorage
import java.nio.file.Files
import java.nio.file.Path

/**
 * 嚴格載入 overworld 的持久化資料，只在確認檔案不存在時建立空資料。
 *
 * 原版會捕捉讀取及解碼例外，再呼叫建立函式。本入口在建立函式再次檢查檔案與解碼結果，
 * 避免原版把損毀或不支援的既有存檔當成新世界。
 *
 * @param S 持久化資料型別。
 * @param server 擁有 overworld 存檔管理器的伺服器。
 * @param id 存檔資料的識別碼，同時決定檔名與目錄。
 * @param decode 從既有 NBT 還原完整資料，不可自行退回空資料。
 * @param create 檔案確定不存在時建立的新資料。
 * @param encode 把資料寫成要保存的內容。
 * @return 原管理器快取或成功載入的資料。
 */
internal fun <S : SavedData> loadSavedDataStrict(
    server: MinecraftServer,
    id: Identifier,
    decode: (CompoundTag) -> S,
    create: () -> S,
    encode: (S) -> CompoundTag,
): S = loadSavedDataStrict(
    manager = server.overworld().dataStorage,
    dataFile = savedDataFile(server, id),
    id = id,
    encode = encode,
    decode = decode,
    create = create,
)

/**
 * 在原生管理器建立新資料前阻止讀取失敗被當成檔案不存在。
 *
 * 使用 notExists 而不是 exists 的反值：權限不足或無法判斷是否存在時也必須拒絕建立。
 * 原生管理器仍持有成功載入的資料，保存與快取行為不變。
 *
 * @param S 持久化資料型別。
 * @param manager 原生持久化管理器。
 * @param dataFile 此 key 對應的實際檔案。
 * @param id 存檔資料的識別碼。
 * @param decode 還原既有 NBT 的函式。
 * @param create 確認無既有檔案時建立資料的函式。
 * @param encode 把資料寫成要保存的內容。
 * @return 管理器持有的有效資料。
 */
internal fun <S : SavedData> loadSavedDataStrict(
    manager: SavedDataStorage,
    dataFile: Path,
    id: Identifier,
    decode: (CompoundTag) -> S,
    create: () -> S,
    encode: (S) -> CompoundTag,
): S {
    var decodeFailure: Exception? = null
    return manager.computeSavedData(
        id = id,
        decode = { nbt ->
            try {
                decode(nbt)
            } catch (failure: Exception) {
                decodeFailure = failure
                throw failure
            }
        },
        create = {
            decodeFailure?.let { throw it }
            check(Files.notExists(dataFile)) { "Existing saved state could not be read: $id" }
            create()
        },
        encode = encode,
    )
}

/**
 * 取得持久化資料相對於世界存檔目錄的檔案路徑，供提示玩家與記錄使用。
 *
 * @param key 存檔管理器的固定資料名稱。
 * @return 以 `/` 分隔的相對路徑，例如 `data/<key>.dat`。
 */
internal fun savedDataDisplayPath(key: String): String = SavedDataStoragePaths.DIRECTORY + "/" + key + SavedDataStoragePaths.EXTENSION

/** Minecraft overworld 持久化管理器使用的檔案位置。 */
private object SavedDataStoragePaths {
    /** 世界根目錄內的持久化資料目錄。 */
    const val DIRECTORY = "data"

    /** 原生管理器附加在資料名稱後的副檔名。 */
    const val EXTENSION = ".dat"
}

/**
 * 存檔資料對應的檔案位置。
 *
 * 26.3 的資料存在 `data/<namespace>/<path>.dat`。
 *
 * @param server 擁有 overworld 存檔管理器的伺服器。
 * @param id 存檔資料的識別碼。
 * @return 檔案路徑。
 */
internal fun savedDataFile(server: MinecraftServer, id: Identifier): Path = server.getWorldPath(LevelResource.DATA).resolve(id.namespace).resolve("${id.path}.dat")
