package dev.codeonigiri.botany_oritech;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import vazkii.botania.api.recipe.ManaInfusionRecipe;
import vazkii.botania.api.recipe.RunicAltarRecipe;
import vazkii.botania.api.recipe.TerrestrialAgglomerationRecipe;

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
        var output = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BotanyOritech.ID, name));
        Recipe<?> recipe = level.getRecipeManager().getRecipes().stream()
                .filter(r -> r.getId().getNamespace().equals(BotanyOritech.ID) && kind.isInstance(r) && r.getResultItem(access).is(output))
                .findFirst().orElseThrow(() -> new AssertionError("Missing recipe for " + name));
        var ingredients = recipe.getIngredients();
        var inventory = new SimpleContainer(ingredients.size());
        boolean used = previous.isEmpty();
        for (int i = 0; i < ingredients.size(); i++) {
            var ingredient = ingredients.get(i);
            if (!used && ingredient.test(previous)) {
                inventory.setItem(i, previous);
                used = true;
            } else {
                test.assertTrue(ingredient.getItems().length > 0, "Unresolved ingredient in " + name);
                inventory.setItem(i, ingredient.getItems()[0].copy());
            }
        }
        test.assertTrue(used, "Missing previous tier in " + name);
        ItemStack result;
        if (recipe instanceof CraftingRecipe crafting) {
            var table = new TransientCraftingContainer(new CraftingMenu(0, test.makeMockPlayer().getInventory()), 3, 3);
            for (int i = 0; i < ingredients.size(); i++) table.setItem(i, inventory.getItem(i));
            test.assertTrue(crafting.matches(table, level), name);
            result = crafting.assemble(table, access);
        } else if (recipe instanceof ManaInfusionRecipe infusion) {
            test.assertTrue(infusion.matches(previous) && infusion.getManaToConsume() > 0, name);
            result = infusion.getRecipeOutput(access, previous);
        } else if (recipe instanceof RunicAltarRecipe altar) {
            test.assertTrue(altar.matches(inventory, level) && altar.getManaUsage() > 0, name);
            result = altar.assemble(inventory, access);
        } else {
            var plate = (TerrestrialAgglomerationRecipe) recipe;
            test.assertTrue(plate.matches(inventory, level) && plate.getMana() > 0, name);
            result = plate.assemble(inventory, access);
        }
        test.assertTrue(result.is(output) && result.getCount() == 1, "Wrong result for " + name);
        return result;
    }
}
