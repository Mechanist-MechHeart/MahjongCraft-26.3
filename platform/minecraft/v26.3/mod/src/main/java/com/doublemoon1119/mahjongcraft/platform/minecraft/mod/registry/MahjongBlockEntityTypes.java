package com.doublemoon1119.mahjongcraft.platform.minecraft.mod.registry;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * 建立 MahjongCraft 的方塊實體型別。
 *
 * <p>26.3 移除了舊版建構器，方塊實體型別直接以建立函式與可放置的方塊集合建構。
 */
public final class MahjongBlockEntityTypes {
    private MahjongBlockEntityTypes() {
    }

    /**
     * 建立方塊實體型別。
     *
     * @param factory 建立方塊實體的函式
     * @param blocks 可以帶有這個方塊實體的方塊
     * @param <T> 方塊實體型別
     * @return 新的方塊實體型別
     */
    public static <T extends BlockEntity> BlockEntityType<T> create(
        BlockEntityType.BlockEntitySupplier<? extends T> factory,
        Block... blocks
    ) {
        return new BlockEntityType<>(factory, Set.of(blocks));
    }
}
