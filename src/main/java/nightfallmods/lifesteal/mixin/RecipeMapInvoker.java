package nightfallmods.lifesteal.mixin;

import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

/** 26.3 moved recipes to a datapack registry, so {@link RecipeMap#create} only reads that
 *  registry. Config recipes are merged by rebuilding the map directly. */
@Mixin(RecipeMap.class)
public interface RecipeMapInvoker {

    @Invoker("<init>")
    static RecipeMap lifesteal$create(Multimap<RecipeType<?>, RecipeHolder<?>> byType,
                                      Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey) {
        throw new AssertionError();
    }
}
