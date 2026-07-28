package com.vincenthuto.lavamotron.compat.jei;

import com.vincenthuto.lavamotron.Lavamotron;
import com.vincenthuto.lavamotron.common.recipe.LavamotronRecipe;
import java.util.Arrays;
import javax.annotation.Nonnull;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class LavamotronRecipeCategory implements IRecipeCategory<LavamotronRecipe> {
    private final IDrawable background;
    private final IDrawable overlay;
    private final IDrawable icon;
    private final IDrawableAnimated flame;
    private final IGuiHelper guiHelper;

    public LavamotronRecipeCategory(IGuiHelper guiHelper) {
        this.guiHelper = guiHelper;
        background = guiHelper.createBlankDrawable(150, 110);
        overlay = guiHelper.createDrawable(
                Lavamotron.id("textures/container/lavamotron_gui_overlay.png"),
                0,
                0,
                150,
                110);
        icon = guiHelper.createDrawableIngredient(
                VanillaTypes.ITEM_STACK, new ItemStack(Lavamotron.LAVAMOTRON_ITEM.get()));
        IDrawableStatic staticFlame = guiHelper.createDrawable(
                Lavamotron.id("textures/container/lavamotron_gui.png"), 176, 0, 14, 13);
        flame = guiHelper.createAnimatedDrawable(
                staticFlame, 200, IDrawableAnimated.StartDirection.TOP, true);
    }

    @Override
    public void draw(
            LavamotronRecipe recipe,
            IRecipeSlotsView recipeSlotsView,
            GuiGraphics graphics,
            double mouseX,
            double mouseY) {
        overlay.draw(graphics);
        flame.draw(graphics, 57, 37);
        animatedArrow(recipe).draw(graphics, 80, 34);

        if (recipe.getExperience() > 0) {
            Component experience = Component.translatable(
                    "gui.jei.category.smelting.experience", recipe.getExperience());
            graphics.drawString(
                    Minecraft.getInstance().font,
                    experience,
                    background.getWidth() - Minecraft.getInstance().font.width(experience),
                    2,
                    0xFF808080,
                    false);
        }
        if (recipe.getCookingTime() > 0) {
            Component time = Component.translatable(
                    "gui.jei.category.smelting.time.seconds", recipe.getCookingTime() / 20);
            graphics.drawString(
                    Minecraft.getInstance().font,
                    time,
                    background.getWidth() - Minecraft.getInstance().font.width(time),
                    62,
                    0xFF808080,
                    false);
        }
    }

    private IDrawableAnimated animatedArrow(LavamotronRecipe recipe) {
        return guiHelper.drawableBuilder(
                        Lavamotron.id("textures/container/lavamotron_gui.png"), 176, 14, 24, 16)
                .buildAnimated(
                        Math.max(1, recipe.getCookingTime()),
                        IDrawableAnimated.StartDirection.LEFT,
                        false);
    }

    @Nonnull
    @Override
    @SuppressWarnings("removal")
    public IDrawable getBackground() {
        return background;
    }

    @Nonnull
    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public RecipeType<LavamotronRecipe> getRecipeType() {
        return LavamotronJeiPlugin.RECIPE_TYPE;
    }

    @Nonnull
    @Override
    public Component getTitle() {
        return Component.translatable("block.lavamotron.lavamotron");
    }

    @Override
    public void setRecipe(
            IRecipeLayoutBuilder builder, LavamotronRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 56, 17)
                .addIngredients(
                        VanillaTypes.ITEM_STACK,
                        Arrays.asList(recipe.ingredient().getItems()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 116, 35)
                .addIngredient(VanillaTypes.ITEM_STACK, recipe.result());
    }
}
