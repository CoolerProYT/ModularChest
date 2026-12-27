package com.coolerpromc.modularchest.neoforge.platform;

import com.coolerpromc.modularchest.Constants;
import com.coolerpromc.modularchest.platform.service.IRegistryHelper;
import com.coolerpromc.modularchest.platform.util.BlockEntityTypeFactory;
import com.coolerpromc.modularchest.platform.util.CreativeTabOutput;
import com.coolerpromc.modularchest.platform.util.MenuFactory;
import com.coolerpromc.modularchest.platform.util.RegistryHandler;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.NonNull;

import java.util.Arrays;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class NeoForgeRegistryHelper implements IRegistryHelper {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Constants.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Constants.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Constants.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Constants.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Constants.MODID);

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        BLOCK_ENTITY_TYPES.register(eventBus);
        MENUS.register(eventBus);
        CREATIVE_TABS.register(eventBus);
    }

    @Override
    public <T extends Block> RegistryHandler.Blocks<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> func, BlockBehaviour.Properties p) {
        DeferredBlock<T> holder = BLOCKS.registerBlock(name, func, () -> p);

        return new RegistryHandler.Blocks<>() {
            @Override
            public Holder<Block> holder() {
                return holder.getDelegate();
            }

            @Override
            public ResourceKey<Block> key() {
                return holder.unwrapKey().orElseThrow();
            }

            @Override
            public T get() {
                return holder.get();
            }

            @Override
            public @NonNull Item asItem() {
                return holder.asItem();
            }
        };
    }

    @Override
    public <T extends Item> RegistryHandler.Items<T> registerItem(String name, Function<Item.Properties, T> func, Item.Properties p) {
        DeferredItem<T> holder = ITEMS.registerItem(name, func, () -> p);

        return new RegistryHandler.Items<>() {
            @Override
            public @NonNull Item asItem() {
                return get();
            }

            @Override
            public Holder<Item> holder() {
                return holder.getDelegate();
            }

            @Override
            public ResourceKey<Item> key() {
                return holder.unwrapKey().orElseThrow();
            }

            @Override
            public T get() {
                return holder.get();
            }
        };
    }

    @SafeVarargs
    @Override
    public final <T extends BlockEntity> RegistryHandler.BlockEntities<T> registerBlockEntityType(String name, BlockEntityTypeFactory<T> factory, Supplier<? extends Block>... blocks) {
        DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> holder = BLOCK_ENTITY_TYPES.register(name, () -> new BlockEntityType<>(factory::create, Arrays.stream(blocks).map(Supplier::get).toArray(Block[]::new)));

        return new RegistryHandler.BlockEntities<>() {
            @Override
            public Holder<BlockEntityType<?>> holder() {
                return holder.getDelegate();
            }

            @Override
            public ResourceKey<BlockEntityType<?>> key() {
                return holder.unwrapKey().orElseThrow();
            }

            @Override
            public BlockEntityType<T> get() {
                return holder.get();
            }
        };
    }

    @Override
    public <T extends AbstractContainerMenu, D> RegistryHandler<MenuType<?>, MenuType<T>> registerMenuType(String name, MenuFactory<T, D> factory, StreamCodec<? super RegistryFriendlyByteBuf, D> data) {
        DeferredHolder<MenuType<?>, MenuType<T>> holder = MENUS.register(name, () -> IMenuTypeExtension.create((id, inv, buf) -> factory.create(id, inv, data.decode(buf))));

        return new RegistryHandler<>() {
            @Override
            public Holder<MenuType<?>> holder() {
                return holder.getDelegate();
            }

            @Override
            public ResourceKey<MenuType<?>> key() {
                return holder.unwrapKey().orElseThrow();
            }

            @Override
            public MenuType<T> get() {
                return holder.get();
            }
        };
    }

    @Override
    public RegistryHandler<CreativeModeTab, CreativeModeTab> registerCreativeTab(String name, Component title, Supplier<ItemStack> icon, BiConsumer<CreativeTabOutput, CreativeModeTab.ItemDisplayParameters> entries) {
        DeferredHolder<CreativeModeTab, CreativeModeTab> holder = CREATIVE_TABS.register(name, () -> CreativeModeTab.builder().icon(icon).title(title).displayItems((params, output) -> entries.accept(output::accept, params)).build());

        return new RegistryHandler<>() {
            @Override
            public Holder<CreativeModeTab> holder() {
                return holder;
            }

            @Override
            public ResourceKey<CreativeModeTab> key() {
                return holder.unwrapKey().orElseThrow();
            }

            @Override
            public CreativeModeTab get() {
                return holder.get();
            }
        };
    }
}
