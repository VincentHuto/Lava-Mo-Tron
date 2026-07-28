package com.vincenthuto.lavamotron;

import com.vincenthuto.lavamotron.common.block.LavamotronBlock;
import com.vincenthuto.lavamotron.common.block.LavamotronBlockEntity;
import com.vincenthuto.lavamotron.common.item.ThermalShardItem;
import com.vincenthuto.lavamotron.common.menu.LavamotronMenu;
import com.vincenthuto.lavamotron.common.network.LavamotronNetwork;
import com.vincenthuto.lavamotron.common.recipe.LavamotronRecipe;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Lavamotron.MOD_ID)
public final class Lavamotron {
    public static final String MOD_ID = "lavamotron";

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredHolder<Block, LavamotronBlock> LAVAMOTRON_BLOCK =
            BLOCKS.register("lavamotron", () -> new LavamotronBlock(
                    BlockBehaviour.Properties.of()
                            .requiresCorrectToolForDrops()
                            .strength(3.5F)
                            .lightLevel(litBlockEmission(13))));
    public static final DeferredHolder<Item, Item> LAVAMOTRON_ITEM =
            ITEMS.register("lavamotron", () -> new BlockItem(LAVAMOTRON_BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<Item, ThermalShardItem> THERMAL_SHARD =
            ITEMS.register("thermal_shard", ThermalShardItem::new);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LavamotronBlockEntity>> BLOCK_ENTITY =
            BLOCK_ENTITIES.register("lavamotron", () -> BlockEntityType.Builder
                    .of(LavamotronBlockEntity::new, LAVAMOTRON_BLOCK.get())
                    .build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<LavamotronMenu>> MENU =
            MENUS.register("lavamotron", () -> IMenuTypeExtension.create(LavamotronMenu::new));
    public static final DeferredHolder<RecipeType<?>, RecipeType<LavamotronRecipe>> RECIPE_TYPE =
            RECIPE_TYPES.register("lavamotron_recipe_type", () -> LavamotronRecipe.TYPE);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<LavamotronRecipe>> RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("lavamotron", () -> LavamotronRecipe.Serializer.INSTANCE);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATIVE_TAB =
            CREATIVE_TABS.register("lavamotrontab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("item_group.lavamotron.lavamotrontab"))
                    .icon(() -> new ItemStack(LAVAMOTRON_ITEM.get()))
                    .build());

    public Lavamotron(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::buildCreativeTab);
        modEventBus.addListener(this::registerCapabilities);
        LavamotronNetwork.register(modEventBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private void buildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CREATIVE_TAB.getKey()) {
            event.accept(LAVAMOTRON_ITEM.get());
            event.accept(THERMAL_SHARD.get());
        }
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                BLOCK_ENTITY.get(),
                LavamotronBlockEntity::getItemHandler);
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                BLOCK_ENTITY.get(),
                (blockEntity, side) -> blockEntity.getFluidHandler(side));
    }

    private static ToIntFunction<BlockState> litBlockEmission(int light) {
        return state -> state.getValue(BlockStateProperties.LIT) ? light : 0;
    }
}
