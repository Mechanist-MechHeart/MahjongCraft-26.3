package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.vanilla

import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.Identifier
import net.minecraft.util.datafix.DataFixTypes
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType
import net.minecraft.world.level.storage.SavedDataStorage

/**
 * 取得存在世界中的資料。
 *
 * - 管理器已經載入過就直接回傳，否則讀取檔案，檔案不存在時建立新的資料。
 * - 26.3 的存檔資料一律用 codec 序列化，這裡把既有的 `CompoundTag` 讀寫包成 codec，
 *   資料類別不必另外實作 codec。
 *
 * @param S 資料型別。
 * @param id 資料的識別碼，同時決定檔名與目錄。
 * @param decode 從讀到的內容還原資料。
 * @param create 沒有檔案時建立新的資料。
 * @param encode 把資料寫成要保存的內容。
 * @return 管理器持有的資料。
 */
@Suppress("TYPE_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
fun <S : SavedData> SavedDataStorage.computeSavedData(
    id: Identifier,
    decode: (CompoundTag) -> S,
    create: () -> S,
    encode: (S) -> CompoundTag,
): S = computeIfAbsent(
    SavedDataType(
        id,
        create,
        CompoundTag.CODEC.xmap({ nbt -> decode(nbt) }, { data -> encode(data) }),
        DataFixTypes.LEVEL,
    ),
)

/**
 * 把舊版的存檔名稱（`<命名空間>_<路徑>`）換成 26.3 使用的資料識別碼。
 *
 * @param key 舊版的存檔名稱。
 * @return 對應的資料識別碼。
 */
fun savedDataId(key: String): Identifier {
    val separator = key.indexOf('_')
    return if (separator <= 0) {
        Identifier.fromNamespaceAndPath("minecraft", key)
    } else {
        Identifier.fromNamespaceAndPath(key.substring(0, separator), key.substring(separator + 1))
    }
}

/**
 * 覆寫世界中的資料。
 *
 * @param S 資料型別。
 * @param id 資料的識別碼。
 * @param data 要存回去的資料。
 * @param encode 把資料寫成要保存的內容。
 */
fun <S : SavedData> SavedDataStorage.storeSavedData(
    id: Identifier,
    data: S,
    encode: (S) -> CompoundTag,
) {
    set(
        SavedDataType(
            id,
            { data },
            CompoundTag.CODEC.xmap({ nbt -> data }, { value -> encode(value) }),
            DataFixTypes.LEVEL,
        ),
        data,
    )
}
