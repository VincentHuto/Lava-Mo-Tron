package com.vincenthuto.lavamotron.common.menu;

import com.vincenthuto.lavamotron.Lavamotron;
import com.vincenthuto.lavamotron.common.block.LavamotronBlockEntity;
import com.vincenthuto.lavamotron.common.item.ThermalShardItem;
import com.vincenthuto.lavamotron.common.recipe.LavamotronRecipe;
import java.util.Objects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;

public final class LavamotronMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOT_COUNT = LavamotronBlockEntity.SLOT_COUNT;
    private static final int PLAYER_INVENTORY_START = MACHINE_SLOT_COUNT;
    private static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    private static final int HOTBAR_END = PLAYER_INVENTORY_END + 9;

    private final LavamotronBlockEntity blockEntity;
    private final ContainerData data;

    public LavamotronMenu(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
        this(containerId, inventory, getBlockEntity(inventory, buffer), new SimpleContainerData(
                LavamotronBlockEntity.DATA_COUNT));
    }

    public LavamotronMenu(
            int containerId,
            Inventory inventory,
            LavamotronBlockEntity blockEntity,
            ContainerData data) {
        super(Lavamotron.MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = data;

        addSlot(new Slot(blockEntity, LavamotronBlockEntity.SLOT_INPUT, 56, 17));
        addSlot(new FuelSlot(blockEntity, LavamotronBlockEntity.SLOT_FUEL, 56, 53));
        addSlot(new OutputSlot(blockEntity, LavamotronBlockEntity.SLOT_PRODUCT, 116, 35, true));
        addSlot(new FluidInputSlot(blockEntity, LavamotronBlockEntity.SLOT_FLUID_INPUT, 134, 63));
        addSlot(new OutputSlot(blockEntity, LavamotronBlockEntity.SLOT_FLUID_OUTPUT, 152, 63, false));

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
        addDataSlots(data);
    }

    private static LavamotronBlockEntity getBlockEntity(Inventory inventory, FriendlyByteBuf buffer) {
        Objects.requireNonNull(buffer, "menu data");
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(buffer.readBlockPos());
        if (blockEntity instanceof LavamotronBlockEntity lavamotron) {
            return lavamotron;
        }
        throw new IllegalStateException("Missing Lavamotron block entity: " + blockEntity);
    }

    public LavamotronBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public boolean isLit() {
        return data.get(0) > 0;
    }

    public int getLitProgress() {
        int duration = data.get(1);
        return duration <= 0 ? 0 : data.get(0) * 13 / duration;
    }

    public int getCookingProgress() {
        int total = data.get(3);
        return total <= 0 ? 0 : data.get(2) * 24 / total;
    }

    public int getTankAmount() {
        return data.get(4);
    }

    public boolean isLiquidMode() {
        return data.get(5) != 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack moving = slot.getItem();
        ItemStack original = moving.copy();
        if (index < MACHINE_SLOT_COUNT) {
            if (!moveItemStackTo(moving, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (isRecipeInput(moving)) {
            if (!moveItemStackTo(
                    moving,
                    LavamotronBlockEntity.SLOT_INPUT,
                    LavamotronBlockEntity.SLOT_INPUT + 1,
                    false)) {
                return ItemStack.EMPTY;
            }
        } else if (moving.getBurnTime(LavamotronRecipe.TYPE) > 0) {
            if (!moveItemStackTo(
                    moving,
                    LavamotronBlockEntity.SLOT_FUEL,
                    LavamotronBlockEntity.SLOT_FUEL + 1,
                    false)) {
                return ItemStack.EMPTY;
            }
        } else if (isFluidInput(moving)) {
            if (!moveItemStackTo(
                    moving,
                    LavamotronBlockEntity.SLOT_FLUID_INPUT,
                    LavamotronBlockEntity.SLOT_FLUID_INPUT + 1,
                    false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < PLAYER_INVENTORY_END) {
            if (!moveItemStackTo(moving, PLAYER_INVENTORY_END, HOTBAR_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(moving, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
            return ItemStack.EMPTY;
        }

        if (moving.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (moving.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, moving);
        return original;
    }

    private boolean isRecipeInput(ItemStack stack) {
        return blockEntity.getLevel().getRecipeManager()
                .getRecipeFor(LavamotronRecipe.TYPE, new SingleRecipeInput(stack), blockEntity.getLevel())
                .isPresent();
    }

    private static boolean isFluidInput(ItemStack stack) {
        return stack.getItem() instanceof ThermalShardItem
                || stack.getCapability(Capabilities.FluidHandler.ITEM) != null;
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity.stillValid(player);
    }

    private static final class FuelSlot extends Slot {
        private FuelSlot(LavamotronBlockEntity container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getBurnTime(LavamotronRecipe.TYPE) > 0;
        }
    }

    private static final class FluidInputSlot extends Slot {
        private FluidInputSlot(LavamotronBlockEntity container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isFluidInput(stack);
        }
    }

    private final class OutputSlot extends Slot {
        private final boolean awardsRecipes;

        private OutputSlot(
                LavamotronBlockEntity container, int slot, int x, int y, boolean awardsRecipes) {
            super(container, slot, x, y);
            this.awardsRecipes = awardsRecipes;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (awardsRecipes && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                blockEntity.awardUsedRecipesAndPopExperience(serverPlayer);
            }
            super.onTake(player, stack);
        }
    }
}
