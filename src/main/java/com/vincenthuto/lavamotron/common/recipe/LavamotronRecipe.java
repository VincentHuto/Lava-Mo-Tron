package com.vincenthuto.lavamotron.common.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public final class LavamotronRecipe extends AbstractCookingRecipe {
    public static final RecipeType<LavamotronRecipe> TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return "lavamotron:lavamotron";
        }
    };

    public LavamotronRecipe(
            String group,
            CookingBookCategory category,
            Ingredient ingredient,
            ItemStack result,
            float experience,
            int cookingTime) {
        super(TYPE, group, category, ingredient, result, experience, cookingTime);
    }

    public Ingredient ingredient() {
        return ingredient;
    }

    public ItemStack result() {
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public ItemStack getToastSymbol() {
        return Items.LAVA_BUCKET.getDefaultInstance();
    }

    public static final class Serializer implements RecipeSerializer<LavamotronRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        public static final MapCodec<LavamotronRecipe> CODEC = new RecipeMapCodec();
        public static final StreamCodec<RegistryFriendlyByteBuf, LavamotronRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::encode, Serializer::decode);

        private Serializer() {
        }

        @Override
        public MapCodec<LavamotronRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, LavamotronRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static void encode(RegistryFriendlyByteBuf buffer, LavamotronRecipe recipe) {
            buffer.writeUtf(recipe.group);
            buffer.writeEnum(recipe.category());
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.ingredient);
            ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
            buffer.writeFloat(recipe.experience);
            buffer.writeVarInt(recipe.cookingTime);
        }

        private static LavamotronRecipe decode(RegistryFriendlyByteBuf buffer) {
            return new LavamotronRecipe(
                    buffer.readUtf(),
                    buffer.readEnum(CookingBookCategory.class),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                    ItemStack.STREAM_CODEC.decode(buffer),
                    buffer.readFloat(),
                    buffer.readVarInt());
        }
    }

    private static final class RecipeMapCodec extends MapCodec<LavamotronRecipe> {
        private static final String GROUP = "group";
        private static final String CATEGORY = "category";
        private static final String INGREDIENT = "ingredient";
        private static final String RESULT = "result";
        private static final String COUNT = "count";
        private static final String EXPERIENCE = "experience";
        private static final String COOKING_TIME = "cookingtime";

        @Override
        public <T> DataResult<LavamotronRecipe> decode(DynamicOps<T> ops, MapLike<T> input) {
            DataResult<Ingredient> ingredient = required(ops, input, INGREDIENT, Ingredient.CODEC_NONEMPTY);
            DataResult<ItemStack> result = decodeResult(ops, input);
            DataResult<String> group = optional(ops, input, GROUP, Codec.STRING, "");
            DataResult<CookingBookCategory> category =
                    optional(ops, input, CATEGORY, CookingBookCategory.CODEC, CookingBookCategory.MISC);
            DataResult<Float> experience = optional(ops, input, EXPERIENCE, Codec.FLOAT, 0.0F);
            DataResult<Integer> cookingTime = optional(ops, input, COOKING_TIME, Codec.INT, 100)
                    .flatMap(value -> value > 0
                            ? DataResult.success(value)
                            : DataResult.error(() -> "cookingtime must be positive"));

            return group.flatMap(groupValue ->
                    category.flatMap(categoryValue ->
                            ingredient.flatMap(ingredientValue ->
                                    result.flatMap(resultValue ->
                                            experience.flatMap(experienceValue ->
                                                    cookingTime.map(cookingTimeValue -> new LavamotronRecipe(
                                                            groupValue,
                                                            categoryValue,
                                                            ingredientValue,
                                                            resultValue,
                                                            experienceValue,
                                                            cookingTimeValue)))))));
        }

        private static <T> DataResult<ItemStack> decodeResult(DynamicOps<T> ops, MapLike<T> input) {
            T value = input.get(RESULT);
            if (value == null) {
                return DataResult.error(() -> "Missing result");
            }

            var legacyId = ops.getStringValue(value).result();
            if (legacyId.isEmpty()) {
                return ItemStack.CODEC.parse(ops, value);
            }

            return ResourceLocation.CODEC.parse(ops, value).flatMap(id ->
                    BuiltInRegistries.ITEM.getOptional(id)
                            .map(item -> {
                                int count = optional(ops, input, COUNT, Codec.INT, 1)
                                        .result()
                                        .orElse(1);
                                return count > 0
                                        ? DataResult.success(new ItemStack(item, count))
                                        : DataResult.<ItemStack>error(() -> "count must be positive");
                            })
                            .orElseGet(() -> DataResult.error(() -> "Unknown result item " + id)));
        }

        private static <T, A> DataResult<A> required(
                DynamicOps<T> ops, MapLike<T> input, String name, Codec<A> codec) {
            T value = input.get(name);
            return value == null
                    ? DataResult.error(() -> "Missing " + name)
                    : codec.parse(ops, value);
        }

        private static <T, A> DataResult<A> optional(
                DynamicOps<T> ops, MapLike<T> input, String name, Codec<A> codec, A defaultValue) {
            T value = input.get(name);
            return value == null ? DataResult.success(defaultValue) : codec.parse(ops, value);
        }

        @Override
        public <T> RecordBuilder<T> encode(
                LavamotronRecipe recipe, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            prefix.add(GROUP, ops.createString(recipe.group));
            prefix.add(CATEGORY, CookingBookCategory.CODEC.encodeStart(ops, recipe.category()));
            prefix.add(INGREDIENT, Ingredient.CODEC.encodeStart(ops, recipe.ingredient));
            prefix.add(RESULT, ItemStack.CODEC.encodeStart(ops, recipe.result));
            prefix.add(EXPERIENCE, ops.createFloat(recipe.experience));
            prefix.add(COOKING_TIME, ops.createInt(recipe.cookingTime));
            return prefix;
        }

        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.of(GROUP, CATEGORY, INGREDIENT, RESULT, EXPERIENCE, COOKING_TIME)
                    .map(ops::createString);
        }
    }
}
