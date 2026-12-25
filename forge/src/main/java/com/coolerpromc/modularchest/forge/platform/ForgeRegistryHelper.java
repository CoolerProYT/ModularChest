package com.coolerpromc.modularchest.forge.platform;

import com.coolerpromc.modularchest.Constants;
import com.coolerpromc.modularchest.platform.service.IRegistryHelper;
import com.coolerpromc.modularchest.platform.util.BlockEntityTypeFactory;
import com.coolerpromc.modularchest.platform.util.CreativeTabOutput;
import com.coolerpromc.modularchest.platform.util.MenuFactory;
import com.coolerpromc.modularchest.platform.util.RegistryHandler;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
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
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jspecify.annotations.NonNull;

import java.util.Arrays;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class ForgeRegistryHelper implements IRegistryHelper {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, Constants.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Constants.MODID);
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
        RegistryObject<T> holder = BLOCKS.register(name, () -> func.apply(p));

        return new RegistryHandler.Blocks<>() {
            @Override
            public Holder<Block> holder() {
                return (Holder<Block>) (Holder<?>) holder.getHolder().orElseThrow();
            }

            @Override
            public ResourceKey<Block> key() {
                return (ResourceKey<Block>) (ResourceKey<?>) holder.getKey();
            }

            @Override
            public T get() {
                return holder.get();
            }

            @Override
            public @NonNull Item asItem() {
                return get().asItem();
            }
        };
    }

    @Override
    public <T extends Item> RegistryHandler.Items<T> registerItem(String name, Function<Item.Properties, T> func, Item.Properties p) {
        RegistryObject<T> holder = ITEMS.register(name, () -> func.apply(p));

        return new RegistryHandler.Items<>() {
            @Override
            public @NonNull Item asItem() {
                return get();
            }

            @Override
            public Holder<Item> holder() {
                return (Holder<Item>) (Holder<?>) holder.getHolder().orElseThrow();
            }

            @Override
            public ResourceKey<Item> key() {
                return (ResourceKey<Item>) (ResourceKey<?>) holder.getKey();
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
        RegistryObject<BlockEntityType<T>> holder = BLOCK_ENTITY_TYPES.register(name, () -> BlockEntityType.Builder.of(factory::create, Arrays.stream(blocks).map(Supplier::get).toArray(Block[]::new)).build(null));

        return new RegistryHandler.BlockEntities<>() {
            @Override
            public Holder<BlockEntityType<?>> holder() {
                return (Holder<BlockEntityType<?>>) (Holder<?>) holder.getHolder().orElseThrow();
            }

            @Override
            public ResourceKey<BlockEntityType<?>> key() {
                return (ResourceKey<BlockEntityType<?>>) (ResourceKey<?>) holder.getKey();
            }

            @Override
            public BlockEntityType<T> get() {
                return holder.get();
            }
        };
    }

    @Override
    public <T extends AbstractContainerMenu, D> RegistryHandler<MenuType<?>, MenuType<T>> registerMenuType(String name, MenuFactory<T, D> factory, Function<FriendlyByteBuf, D> data) {
        RegistryObject<MenuType<T>> holder = MENUS.register(name, () -> IForgeMenuType.create((id, inv, buf) -> factory.create(id, inv, data.apply(buf))));

        return new RegistryHandler<>() {
            @Override
            public Holder<MenuType<?>> holder() {
                return (Holder<MenuType<?>>) (Holder<?>) holder.getHolder().orElseThrow();
            }

            @Override
            public ResourceKey<MenuType<?>> key() {
                return (ResourceKey<MenuType<?>>) (ResourceKey<?>) holder.getKey();
            }

            @Override
            public MenuType<T> get() {
                return holder.get();
            }
        };
    }

    @Override
    public RegistryHandler<CreativeModeTab, CreativeModeTab> registerCreativeTab(String name, Component title, Supplier<ItemStack> icon, BiConsumer<CreativeTabOutput, CreativeModeTab.ItemDisplayParameters> entries) {
        RegistryObject<CreativeModeTab> holder = CREATIVE_TABS.register(name, () -> CreativeModeTab.builder().icon(icon).title(title).displayItems((params, output) -> entries.accept(output::accept, params)).build());

        return new RegistryHandler<>() {
            @Override
            public Holder<CreativeModeTab> holder() {
                return (Holder<CreativeModeTab>) (Holder<?>) holder.getHolder().orElseThrow();
            }

            @Override
            public ResourceKey<CreativeModeTab> key() {
                return (ResourceKey<CreativeModeTab>) (ResourceKey<?>) holder.getKey();
            }

            @Override
            public CreativeModeTab get() {
                return holder.get();
            }
        };
    }
}
