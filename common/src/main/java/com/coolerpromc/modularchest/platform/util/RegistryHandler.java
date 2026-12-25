package com.coolerpromc.modularchest.platform.util;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

public interface RegistryHandler<R, T extends R> extends Supplier<T> {
    Holder<R> holder();
    default ResourceKey<R> key(){
        return holder().unwrapKey().orElse(null);
    }
    default ResourceLocation id(){
        return key().location();
    }

    interface Items<I extends Item> extends RegistryHandler<Item, I>, ItemLike {
        default ItemStack toStack() {
            return get().getDefaultInstance();
        }
    }
    interface Blocks<B extends Block> extends RegistryHandler<Block, B>, ItemLike {
        default ItemStack toStack() {
            return asItem().getDefaultInstance();
        }
    }
    interface BlockEntities<E extends BlockEntity> extends RegistryHandler<BlockEntityType<?>, BlockEntityType<E>> {}
}
