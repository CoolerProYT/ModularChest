package com.coolerpromc.modularchest.fabric.platform;

import com.coolerpromc.modularchest.Constants;
import com.coolerpromc.modularchest.platform.service.IRegistryHelper;
import com.coolerpromc.modularchest.platform.util.BlockEntityTypeFactory;
import com.coolerpromc.modularchest.platform.util.CreativeTabOutput;
import com.coolerpromc.modularchest.platform.util.MenuFactory;
import com.coolerpromc.modularchest.platform.util.RegistryHandler;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.Arrays;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class FabricRegistryHelper implements IRegistryHelper {
    @Override
    public <T extends Block> RegistryHandler.Blocks<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> func, BlockBehaviour.Properties p) {
        ResourceKey<Block> key = IRegistryHelper.blockKey(name);
        T value = Registry.register(BuiltInRegistries.BLOCK, key, func.apply(p));
        Holder<Block> holder = BuiltInRegistries.BLOCK.wrapAsHolder(value);

        return new RegistryHandler.Blocks<>() {
            @Override
            public Item asItem() {
                return get().asItem();
            }

            @Override
            public Holder<Block> holder() {
                return holder;
            }

            @Override
            public T get() {
                return value;
            }
        };
    }

    @Override
    public <T extends Item> RegistryHandler.Items<T> registerItem(String name, Function<Item.Properties, T> func, Item.Properties p) {
        ResourceKey<Item> key = IRegistryHelper.itemKey(name);
        T value = Registry.register(BuiltInRegistries.ITEM, key, func.apply(p));
        Holder<Item> holder = BuiltInRegistries.ITEM.wrapAsHolder(value);

        return new RegistryHandler.Items<>() {
            @Override
            public Item asItem() {
                return get();
            }

            @Override
            public Holder<Item> holder() {
                return holder;
            }

            @Override
            public T get() {
                return value;
            }
        };
    }

    @Override
    public <T extends BlockEntity> RegistryHandler.BlockEntities<T> registerBlockEntityType(String name, BlockEntityTypeFactory<T> factory, Supplier<? extends Block>... blocks) {
        BlockEntityType<T> value = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Constants.id(name), BlockEntityType.Builder.of(factory::create, Arrays.stream(blocks).map(Supplier::get).toArray(Block[]::new)).build(null));
        Holder<BlockEntityType<?>> holder = BuiltInRegistries.BLOCK_ENTITY_TYPE.wrapAsHolder(value);

        return new RegistryHandler.BlockEntities<>() {
            @Override
            public Holder<BlockEntityType<?>> holder() {
                return holder;
            }

            @Override
            public BlockEntityType<T> get() {
                return value;
            }
        };
    }

    @Override
    public <T extends AbstractContainerMenu, D> RegistryHandler<MenuType<?>, MenuType<T>> registerMenuType(String name, MenuFactory<T, D> factory, StreamCodec<? super RegistryFriendlyByteBuf, D> data) {
        MenuType<T> value = Registry.register(BuiltInRegistries.MENU, Constants.id(name), new ExtendedScreenHandlerType<>(factory::create, data));
        Holder<MenuType<?>> holder = BuiltInRegistries.MENU.wrapAsHolder(value);

        return new RegistryHandler<>() {
            @Override
            public Holder<MenuType<?>> holder() {
                return holder;
            }

            @Override
            public MenuType<T> get() {
                return value;
            }
        };
    }

    @Override
    public RegistryHandler<CreativeModeTab, CreativeModeTab> registerCreativeTab(String name, Component title, Supplier<ItemStack> icon, BiConsumer<CreativeTabOutput, CreativeModeTab.ItemDisplayParameters> entries) {
        CreativeModeTab value = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Constants.id(name), FabricItemGroup.builder().icon(icon).title(title).displayItems((parameters, output) -> entries.accept(output::accept, parameters)).build());
        Holder<CreativeModeTab> holder = BuiltInRegistries.CREATIVE_MODE_TAB.wrapAsHolder(value);

        return new RegistryHandler<>() {
            @Override
            public Holder<CreativeModeTab> holder() {
                return holder;
            }

            @Override
            public CreativeModeTab get() {
                return value;
            }
        };
    }
}
