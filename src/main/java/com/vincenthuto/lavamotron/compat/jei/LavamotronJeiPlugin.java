package com.vincenthuto.lavamotron.compat.jei;

import com.vincenthuto.lavamotron.Lavamotron;
import com.vincenthuto.lavamotron.common.recipe.LavamotronRecipe;
import java.util.List;
import javax.annotation.Nonnull;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class LavamotronJeiPlugin implements IModPlugin {
    public static final RecipeType<LavamotronRecipe> RECIPE_TYPE =
            RecipeType.create(Lavamotron.MOD_ID, "lavamotron", LavamotronRecipe.class);

    @Nonnull
    @Override
    public ResourceLocation getPluginUid() {
        return Lavamotron.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new LavamotronRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(
                new ItemStack(Lavamotron.LAVAMOTRON_ITEM.get()), RECIPE_TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        List<LavamotronRecipe> recipes = Minecraft.getInstance().level.getRecipeManager()
                .getAllRecipesFor(LavamotronRecipe.TYPE)
                .stream()
                .map(RecipeHolder::value)
                .toList();
        registration.addRecipes(RECIPE_TYPE, recipes);
    }
}
