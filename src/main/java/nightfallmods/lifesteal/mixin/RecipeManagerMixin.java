package nightfallmods.lifesteal.mixin;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import nightfallmods.lifesteal.Lifesteal;
import nightfallmods.lifesteal.config.CustomRecipeLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.LinkedHashMap;
import java.util.Map;

@Mixin(RecipeManager.class)
public class RecipeManagerMixin {

    @Redirect(method = "<init>",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/crafting/RecipeMap;create(Lnet/minecraft/core/HolderLookup;)Lnet/minecraft/world/item/crafting/RecipeMap;"))
    private RecipeMap lifesteal$injectConfigRecipes(HolderLookup<Recipe<?>> lookup, HolderLookup.Provider registries) {
        RecipeMap loaded = RecipeMap.create(lookup);

        Map<String, JsonObject> configured = CustomRecipeLoader.loadConfigured();
        if (configured.isEmpty()) return loaded;

        Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = new LinkedHashMap<>();
        for (RecipeHolder<?> holder : loaded.values()) byKey.put(holder.id(), holder);

        RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
        int added = 0;

        for (Map.Entry<String, JsonObject> entry : configured.entrySet()) {
            Identifier id = Identifier.tryParse(entry.getKey());
            if (id == null) {
                Lifesteal.LOGGER.error("[Recipes] Invalid recipe id '{}' — skipped.", entry.getKey());
                continue;
            }
            ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, id);
            var parsed = Recipe.DIRECT_CODEC.parse(ops, entry.getValue());
            if (parsed.isError()) {
                Lifesteal.LOGGER.error("[Recipes] Failed to parse recipe {} — skipped. ({})",
                        id, parsed.error().orElseThrow().message());
                continue;
            }
            byKey.put(key, new RecipeHolder<>(key, parsed.getOrThrow()));
            added++;
        }

        if (added == 0) return loaded;

        ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> byType = ImmutableMultimap.builder();
        for (RecipeHolder<?> holder : byKey.values()) byType.put(holder.value().getType(), holder);

        Lifesteal.LOGGER.info("[Recipes] Loaded {} custom recipe(s) from config.", added);
        return RecipeMapInvoker.lifesteal$create(byType.build(), Map.copyOf(byKey));
    }
}
