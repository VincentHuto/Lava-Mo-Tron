package com.vincenthuto.lavamotron.gametest;

import com.vincenthuto.lavamotron.Lavamotron;
import com.vincenthuto.lavamotron.common.block.LavamotronBlockEntity;
import com.vincenthuto.lavamotron.common.recipe.LavamotronRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Lavamotron.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LavamotronGameTests {
    private LavamotronGameTests() {
    }

    @GameTest(template = "empty")
    public static void registrationsRecipesAndTankLoad(GameTestHelper helper) {
        int recipeCount = helper.getLevel()
                .getRecipeManager()
                .getAllRecipesFor(LavamotronRecipe.TYPE)
                .size();
        helper.assertValueEqual(recipeCount, 4, "Lavamotron recipe count");

        BlockPos machinePos = new BlockPos(1, 1, 1);
        helper.setBlock(machinePos, Lavamotron.LAVAMOTRON_BLOCK.get());
        LavamotronBlockEntity machine = helper.getBlockEntity(machinePos);
        helper.assertTrue(machine != null, "Lavamotron block entity was not created");

        int filled = machine.getFluidHandler(null)
                .fill(new FluidStack(Fluids.LAVA, 1_000), IFluidHandler.FluidAction.EXECUTE);
        helper.assertValueEqual(filled, 1_000, "accepted lava amount");
        helper.assertValueEqual(machine.getTank().getFluidAmount(), 1_000, "stored lava amount");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 450)
    public static void solidModeCompletesRecipe(GameTestHelper helper) {
        LavamotronBlockEntity machine = placeMachine(helper);
        machine.setItem(LavamotronBlockEntity.SLOT_INPUT, new ItemStack(Items.OBSIDIAN));
        machine.setItem(LavamotronBlockEntity.SLOT_FUEL, new ItemStack(Items.COAL));

        helper.runAfterDelay(410, () -> {
            ItemStack output = machine.getItem(LavamotronBlockEntity.SLOT_PRODUCT);
            helper.assertTrue(output.is(Lavamotron.THERMAL_SHARD.get()), "solid output was not a thermal shard");
            helper.assertValueEqual(output.getCount(), 4, "solid output count");
            helper.assertTrue(
                    machine.getItem(LavamotronBlockEntity.SLOT_INPUT).isEmpty(),
                    "solid recipe input was not consumed");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 450)
    public static void liquidModeCompletesRecipe(GameTestHelper helper) {
        LavamotronBlockEntity machine = placeMachine(helper);
        machine.toggleLiquidMode();
        machine.setItem(LavamotronBlockEntity.SLOT_INPUT, new ItemStack(Items.OBSIDIAN));
        machine.setItem(LavamotronBlockEntity.SLOT_FUEL, new ItemStack(Items.COAL));

        helper.runAfterDelay(410, () -> {
            helper.assertValueEqual(machine.getTank().getFluidAmount(), 1_000, "liquid output amount");
            helper.assertTrue(
                    machine.getItem(LavamotronBlockEntity.SLOT_PRODUCT).isEmpty(),
                    "liquid mode produced an item");
            helper.assertTrue(
                    machine.getItem(LavamotronBlockEntity.SLOT_INPUT).isEmpty(),
                    "liquid recipe input was not consumed");
            helper.succeed();
        });
    }

    private static LavamotronBlockEntity placeMachine(GameTestHelper helper) {
        BlockPos machinePos = new BlockPos(1, 1, 1);
        helper.setBlock(machinePos, Lavamotron.LAVAMOTRON_BLOCK.get());
        LavamotronBlockEntity machine = helper.getBlockEntity(machinePos);
        helper.assertTrue(machine != null, "Lavamotron block entity was not created");
        return machine;
    }
}
