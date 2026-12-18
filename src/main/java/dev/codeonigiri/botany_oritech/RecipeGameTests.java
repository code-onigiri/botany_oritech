package dev.codeonigiri.botany_oritech;

import java.util.ArrayList;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import velrondevs.botania.api.recipe.ManaInfusionRecipe;
import velrondevs.botania.api.recipe.RunicAltarRecipe;
import velrondevs.botania.api.recipe.TerrestrialAgglomerationRecipe;

@GameTestHolder(BotanyOritech.ID)
@PrefixGameTestTemplate(false)
public final class RecipeGameTests {
    @GameTest(template = "test_room")
    public static void craftingProgression(GameTestHelper test) {
        var blank = craft(test, "uninfused_botany_addon", CraftingRecipe.class, ItemStack.EMPTY);
        var first = craft(test, "botany_addon_1", ManaInfusionRecipe.class, blank);
        var second = craft(test, "botany_addon_2", RunicAltarRecipe.class, first);
        var third = craft(test, "botany_addon_3", RunicAltarRecipe.class, second);
        craft(test, "botany_addon_4", TerrestrialAgglomerationRecipe.class, third);
        var converter = craft(test, "mana_converter", RunicAltarRecipe.class, ItemStack.EMPTY);
        craft(test, "mana_infuser", TerrestrialAgglomerationRecipe.class, converter);
        test.succeed();
    }

    private static ItemStack craft(GameTestHelper test, String name, Class<?> kind, ItemStack previous) {
        var level = test.getLevel();
        var access = level.registryAccess();
        var id = ResourceLocation.fromNamespaceAndPath(BotanyOritech.ID, name);
        var output = BuiltInRegistries.ITEM.get(id);
        var holder = level.getRecipeManager().getRecipes().stream()
                .filter(r -> r.id().getNamespace().equals(BotanyOritech.ID)
                        && kind.isInstance(r.value()) && r.value().getResultItem(access).is(output))
                .findFirst().orElseThrow(() -> new AssertionError("Missing recipe for " + name));
        Recipe<?> recipe = holder.value();
        var ingredients = recipe.getIngredients();
        int width = 3;
        int height = (ingredients.size() + width - 1) / width;
        var stacks = new ArrayList<ItemStack>(width * height);
        boolean used = previous.isEmpty();
        for (int i = 0; i < width * height; i++) {
            if (i >= ingredients.size()) {
                stacks.add(ItemStack.EMPTY);
                continue;
            }
            var ingredient = ingredients.get(i);
            if (!used && ingredient.test(previous)) {
                stacks.add(previous);
                used = true;
            } else {
                var options = ingredient.getItems();
                test.assertTrue(options.length > 0, "Unresolved ingredient in " + name);
                stacks.add(options[0].copy());
            }
        }
        test.assertTrue(used, "Missing previous tier in " + name);
        var input = CraftingInput.of(width, height, stacks);
        ItemStack result;
        if (recipe instanceof CraftingRecipe crafting) {
            test.assertTrue(crafting.matches(input, level), name);
            result = crafting.assemble(input, access);
        } else if (recipe instanceof ManaInfusionRecipe infusion) {
            test.assertTrue(infusion.matches(previous) && infusion.getManaToConsume() > 0, name);
            result = infusion.getRecipeOutput(access, previous);
        } else if (recipe instanceof RunicAltarRecipe altar) {
            test.assertTrue(altar.matches(input, level) && altar.getManaUsage() > 0, name);
            result = altar.assemble(input, access);
        } else {
            var plate = (TerrestrialAgglomerationRecipe) recipe;
            test.assertTrue(plate.matches(input, level) && plate.getMana() > 0, name);
            result = plate.assemble(input, access);
        }
        test.assertTrue(result.is(output) && result.getCount() == 1, "Wrong result for " + name);
        return result;
    }
}
