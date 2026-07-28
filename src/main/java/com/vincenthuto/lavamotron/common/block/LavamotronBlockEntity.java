package com.vincenthuto.lavamotron.common.block;

import com.google.common.collect.Lists;
import com.vincenthuto.lavamotron.Lavamotron;
import com.vincenthuto.lavamotron.common.item.ThermalShardItem;
import com.vincenthuto.lavamotron.common.machine.LavamotronProcessRules;
import com.vincenthuto.lavamotron.common.menu.LavamotronMenu;
import com.vincenthuto.lavamotron.common.recipe.LavamotronRecipe;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.EnumMap;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.RecipeCraftingHolder;
import net.minecraft.world.inventory.StackedContentsCompatible;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

public final class LavamotronBlockEntity extends net.minecraft.world.level.block.entity.BaseContainerBlockEntity
        implements WorldlyContainer, RecipeCraftingHolder, StackedContentsCompatible {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_PRODUCT = 2;
    public static final int SLOT_FLUID_INPUT = 3;
    public static final int SLOT_FLUID_OUTPUT = 4;
    public static final int SLOT_COUNT = 5;
    public static final int TANK_CAPACITY = 10_000;
    public static final int DATA_COUNT = 6;

    private static final int[] TOP_SLOTS = {SLOT_INPUT};
    private static final int[] SIDE_SLOTS = {SLOT_FUEL, SLOT_FLUID_INPUT};
    private static final int[] BOTTOM_SLOTS = {SLOT_PRODUCT, SLOT_FLUID_OUTPUT};

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final FluidTank tank = new FluidTank(
            TANK_CAPACITY, stack -> stack.getFluid().isSame(Fluids.LAVA)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private final EnumMap<Direction, IItemHandler> sidedHandlers = new EnumMap<>(Direction.class);
    private final IItemHandler unsidedHandler = new SidedInvWrapper(this, null);
    private final RecipeManager.CachedCheck<SingleRecipeInput, LavamotronRecipe> quickCheck =
            RecipeManager.createCheck(LavamotronRecipe.TYPE);
    private final Object2IntOpenHashMap<ResourceLocation> recipesUsed = new Object2IntOpenHashMap<>();

    private int litTime;
    private int litDuration;
    private int cookingProgress;
    private int cookingTotalTime;
    private boolean liquidMode;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> litTime;
                case 1 -> litDuration;
                case 2 -> cookingProgress;
                case 3 -> cookingTotalTime;
                case 4 -> tank.getFluidAmount();
                case 5 -> liquidMode ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> litTime = value;
                case 1 -> litDuration = value;
                case 2 -> cookingProgress = value;
                case 3 -> cookingTotalTime = value;
                case 4 -> tank.setFluid(value <= 0
                        ? FluidStack.EMPTY
                        : new FluidStack(Fluids.LAVA, Math.min(value, TANK_CAPACITY)));
                case 5 -> liquidMode = value != 0;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public LavamotronBlockEntity(BlockPos pos, BlockState state) {
        super(Lavamotron.BLOCK_ENTITY.get(), pos, state);
        for (Direction direction : Direction.values()) {
            sidedHandlers.put(direction, new SidedInvWrapper(this, direction));
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LavamotronBlockEntity blockEntity) {
        boolean wasLit = blockEntity.isLit();
        boolean changed = blockEntity.processFluidInput();

        if (blockEntity.litTime > 0) {
            blockEntity.litTime--;
        }

        ItemStack input = blockEntity.items.get(SLOT_INPUT);
        RecipeHolder<LavamotronRecipe> recipe = input.isEmpty()
                ? null
                : blockEntity.quickCheck.getRecipeFor(new SingleRecipeInput(input), level).orElse(null);
        boolean canComplete = blockEntity.canComplete(recipe);

        if (!blockEntity.isLit() && canComplete) {
            changed |= blockEntity.consumeFuel();
        }

        if (blockEntity.isLit() && canComplete && recipe != null) {
            if (blockEntity.cookingTotalTime <= 0) {
                blockEntity.cookingTotalTime = recipe.value().getCookingTime();
            }
            blockEntity.cookingProgress++;
            changed = true;
            if (blockEntity.cookingProgress >= blockEntity.cookingTotalTime) {
                blockEntity.cookingProgress = 0;
                blockEntity.cookingTotalTime = recipe.value().getCookingTime();
                blockEntity.completeRecipe(recipe);
            }
        } else if (blockEntity.cookingProgress > 0) {
            int cooled = Mth.clamp(blockEntity.cookingProgress - 2, 0, blockEntity.cookingTotalTime);
            changed |= cooled != blockEntity.cookingProgress;
            blockEntity.cookingProgress = cooled;
        }

        if (wasLit != blockEntity.isLit()) {
            state = state.setValue(LavamotronBlock.LIT, blockEntity.isLit());
            level.setBlock(pos, state, Block.UPDATE_ALL);
            changed = true;
        }

        if (changed) {
            blockEntity.sendUpdates();
        }
    }

    private boolean consumeFuel() {
        ItemStack fuel = items.get(SLOT_FUEL);
        int burnTime = fuel.getBurnTime(LavamotronRecipe.TYPE);
        if (burnTime <= 0) {
            return false;
        }

        ItemStack remainder = fuel.getCraftingRemainingItem();
        fuel.shrink(1);
        if (fuel.isEmpty() && !remainder.isEmpty()) {
            items.set(SLOT_FUEL, remainder);
        } else if (!remainder.isEmpty() && level != null) {
            net.minecraft.world.Containers.dropItemStack(
                    level,
                    worldPosition.getX() + 0.5D,
                    worldPosition.getY() + 1.0D,
                    worldPosition.getZ() + 0.5D,
                    remainder);
        }
        litTime = burnTime;
        litDuration = burnTime;
        return true;
    }

    private boolean canComplete(@Nullable RecipeHolder<LavamotronRecipe> recipe) {
        if (recipe == null || items.get(SLOT_INPUT).isEmpty()) {
            return false;
        }
        if (liquidMode) {
            return LavamotronProcessRules.canCompleteLiquid(tank.getFluidAmount(), tank.getCapacity());
        }

        ItemStack result = recipe.value().assemble(
                new SingleRecipeInput(items.get(SLOT_INPUT)), level.registryAccess());
        ItemStack output = items.get(SLOT_PRODUCT);
        boolean matches = output.isEmpty() || ItemStack.isSameItemSameComponents(output, result);
        int limit = Math.min(getMaxStackSize(), result.getMaxStackSize());
        return LavamotronProcessRules.canCompleteSolid(matches, output.getCount(), result.getCount(), limit);
    }

    private void completeRecipe(RecipeHolder<LavamotronRecipe> recipe) {
        if (!canComplete(recipe)) {
            return;
        }
        if (liquidMode) {
            tank.fill(
                    new FluidStack(Fluids.LAVA, LavamotronProcessRules.LAVA_PER_CYCLE),
                    IFluidHandler.FluidAction.EXECUTE);
        } else {
            ItemStack result = recipe.value().assemble(
                    new SingleRecipeInput(items.get(SLOT_INPUT)), level.registryAccess());
            ItemStack output = items.get(SLOT_PRODUCT);
            if (output.isEmpty()) {
                items.set(SLOT_PRODUCT, result.copy());
            } else {
                output.grow(result.getCount());
            }
        }
        items.get(SLOT_INPUT).shrink(1);
        setRecipeUsed(recipe);
    }

    private boolean processFluidInput() {
        ItemStack input = items.get(SLOT_FLUID_INPUT);
        if (input.isEmpty()) {
            return false;
        }

        if (input.getItem() instanceof ThermalShardItem
                && LavamotronProcessRules.canCompleteLiquid(tank.getFluidAmount(), tank.getCapacity())) {
            input.shrink(1);
            tank.fill(
                    new FluidStack(Fluids.LAVA, LavamotronProcessRules.LAVA_PER_CYCLE),
                    IFluidHandler.FluidAction.EXECUTE);
            return true;
        }

        FluidActionResult simulatedFill =
                FluidUtil.tryFillContainer(input, tank, LavamotronProcessRules.LAVA_PER_CYCLE, null, false);
        if (simulatedFill.isSuccess() && canMergeFluidOutput(simulatedFill.getResult())) {
            FluidActionResult actual =
                    FluidUtil.tryFillContainer(input, tank, LavamotronProcessRules.LAVA_PER_CYCLE, null, true);
            consumeFluidContainer(actual.getResult());
            return true;
        }

        FluidActionResult simulatedEmpty =
                FluidUtil.tryEmptyContainer(input, tank, LavamotronProcessRules.LAVA_PER_CYCLE, null, false);
        if (simulatedEmpty.isSuccess() && canMergeFluidOutput(simulatedEmpty.getResult())) {
            FluidActionResult actual =
                    FluidUtil.tryEmptyContainer(input, tank, LavamotronProcessRules.LAVA_PER_CYCLE, null, true);
            consumeFluidContainer(actual.getResult());
            return true;
        }
        return false;
    }

    private boolean canMergeFluidOutput(ItemStack result) {
        if (result.isEmpty()) {
            return true;
        }
        ItemStack output = items.get(SLOT_FLUID_OUTPUT);
        return output.isEmpty()
                || ItemStack.isSameItemSameComponents(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void consumeFluidContainer(ItemStack result) {
        items.get(SLOT_FLUID_INPUT).shrink(1);
        if (result.isEmpty()) {
            return;
        }
        ItemStack output = items.get(SLOT_FLUID_OUTPUT);
        if (output.isEmpty()) {
            items.set(SLOT_FLUID_OUTPUT, result);
        } else {
            output.grow(result.getCount());
        }
    }

    public FluidTank getTank() {
        return tank;
    }

    public boolean isLiquidMode() {
        return liquidMode;
    }

    public void toggleLiquidMode() {
        liquidMode = !liquidMode;
        cookingProgress = 0;
        sendUpdates();
    }

    public boolean isLit() {
        return litTime > 0;
    }

    public ContainerData getData() {
        return data;
    }

    public IItemHandler getItemHandler(@Nullable Direction side) {
        return side == null ? unsidedHandler : sidedHandlers.get(side);
    }

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return side == null || side.getAxis().isHorizontal() ? tank : null;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.UP) {
            return TOP_SLOTS;
        }
        if (side == Direction.DOWN) {
            return BOTTOM_SLOTS;
        }
        return SIDE_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && (slot == SLOT_PRODUCT || slot == SLOT_FLUID_OUTPUT);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_INPUT -> true;
            case SLOT_FUEL -> stack.getBurnTime(LavamotronRecipe.TYPE) > 0;
            case SLOT_FLUID_INPUT -> stack.getItem() instanceof ThermalShardItem
                    || stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM) != null;
            default -> false;
        };
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected net.minecraft.network.chat.Component getDefaultName() {
        return net.minecraft.network.chat.Component.translatable("container.lavamotron");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new LavamotronMenu(containerId, inventory, this, data);
    }

    @Override
    public void fillStackedContents(StackedContents contents) {
        for (ItemStack stack : items) {
            contents.accountStack(stack);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        if (tag.contains("Tank")) {
            tank.readFromNBT(registries, tag.getCompound("Tank"));
        } else {
            tank.readFromNBT(registries, tag);
        }
        litTime = tag.getInt("BurnTime");
        litDuration = tag.getInt("BurnDuration");
        cookingProgress = tag.getInt("CookTime");
        cookingTotalTime = tag.getInt("CookTimeTotal");
        liquidMode = tag.getBoolean("LiquidMode");
        recipesUsed.clear();
        CompoundTag used = tag.getCompound("RecipesUsed");
        for (String key : used.getAllKeys()) {
            recipesUsed.put(ResourceLocation.parse(key), used.getInt(key));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("BurnTime", litTime);
        tag.putInt("BurnDuration", litDuration);
        tag.putInt("CookTime", cookingProgress);
        tag.putInt("CookTimeTotal", cookingTotalTime);
        tag.putBoolean("LiquidMode", liquidMode);
        CompoundTag used = new CompoundTag();
        recipesUsed.forEach((id, count) -> used.putInt(id.toString(), count));
        tag.put("RecipesUsed", used);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(tag, registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void sendUpdates() {
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void setRecipeUsed(@Nullable RecipeHolder<?> recipe) {
        if (recipe != null) {
            recipesUsed.addTo(recipe.id(), 1);
        }
    }

    @Nullable
    @Override
    public RecipeHolder<?> getRecipeUsed() {
        return null;
    }

    public void awardUsedRecipesAndPopExperience(ServerPlayer player) {
        List<RecipeHolder<?>> recipes = getRecipesToAwardAndPopExperience(player.serverLevel(), player.position());
        player.awardRecipes(recipes);
        recipesUsed.clear();
    }

    public void popExperience(ServerLevel level, Vec3 position) {
        getRecipesToAwardAndPopExperience(level, position);
        recipesUsed.clear();
    }

    private List<RecipeHolder<?>> getRecipesToAwardAndPopExperience(ServerLevel level, Vec3 position) {
        List<RecipeHolder<?>> recipes = Lists.newArrayList();
        for (Entry<ResourceLocation> entry : recipesUsed.object2IntEntrySet()) {
            level.getRecipeManager().byKey(entry.getKey()).ifPresent(holder -> {
                if (holder.value() instanceof LavamotronRecipe recipe) {
                    recipes.add(holder);
                    createExperience(level, position, entry.getIntValue(), recipe.getExperience());
                }
            });
        }
        return recipes;
    }

    private static void createExperience(ServerLevel level, Vec3 position, int uses, float experience) {
        int amount = Mth.floor(uses * experience);
        float fraction = Mth.frac(uses * experience);
        if (fraction != 0.0F && Math.random() < fraction) {
            amount++;
        }
        ExperienceOrb.award(level, position, amount);
    }
}
