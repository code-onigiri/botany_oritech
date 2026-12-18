package dev.codeonigiri.botany_oritech;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.core.registries.BuiltInRegistries;
import rearth.oritech.block.base.block.MultiblockMachine;
import rearth.oritech.block.entity.processing.PoweredFurnaceBlockEntity;
import rearth.oritech.block.blocks.addons.MachineAddonBlock;
import rearth.oritech.block.entity.processing.AssemblerBlockEntity;
import rearth.oritech.init.BlockContent;

@GameTestHolder(BotanyOritech.ID)
@PrefixGameTestTemplate(false)
public final class AddonGameTests {
    private static Block addon(int tier) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(BotanyOritech.ID, "botany_addon_" + tier));
    }

    private static void attach(AssemblerBlockEntity machine, BlockPos root, int index, Block block) {
        Direction side = Direction.from2DDataValue(index % 4);
        BlockPos pos = root.above(1 + index / 4).relative(side);
        var state = block.defaultBlockState().setValue(MachineAddonBlock.FACE, AttachFace.WALL)
                .setValue(MachineAddonBlock.FACING, side);
        machine.getLevel().setBlockAndUpdate(pos, state);
    }

    private static void expect(GameTestHelper test, AssemblerBlockEntity machine, float duration, float fe) {
        test.assertTrue(Math.abs(machine.getSpeedMultiplier() - duration) < 0.0001f,
                "Wrong recipe duration: " + machine.getSpeedMultiplier() + " vs " + duration);
        test.assertTrue(Math.abs(machine.getDisplayedEnergyUsage() - fe) < 0.001f,
                "Wrong FE/t: " + machine.getDisplayedEnergyUsage() + " vs " + fe);
    }

    @GameTest(template = "test_room")
    public static void addonNetwork(GameTestHelper test) {
        var center = new BlockPos(5, 2, 5);
        test.setBlock(center, BlockContent.ASSEMBLER_BLOCK);
        var machine = (AssemblerBlockEntity) test.getBlockEntity(center);
        machine.setCoreQuality(5);
        machine.initAddons();
        float base = machine.getDisplayedEnergyUsage();
        test.assertTrue(base > 0, "Assembler must consume energy");
        expect(test, machine, 1, base);
        var root = machine.getOpenAddonSlots().get(0);
        var level = test.getLevel();
        for (int y = 0; y < 5; y++) level.setBlockAndUpdate(root.above(y), BlockContent.MACHINE_EXTENDER.defaultBlockState());
        attach(machine, root, 0, addon(1));
        machine.initAddons();
        expect(test, machine, 1 / 1.05f, base * 1.01f);
        for (int i = 0; i < 8; i++) attach(machine, root, i, addon(i < 4 ? 2 : 4));
        machine.initAddons();
        expect(test, machine, 1 / 2.20f, base * 1.24f);
        for (int i = 0; i < 12; i++) attach(machine, root, i, addon(4));
        machine.initAddons();
        expect(test, machine, 1 / 3.40f, base * 1.48f);
        attach(machine, root, 12, addon(4));
        machine.initAddons();
        expect(test, machine, 1 / 3.40f, base * 1.48f);
        var saved = machine.saveWithoutMetadata(level.registryAccess());
        machine.loadWithComponents(saved, level.registryAccess());
        expect(test, machine, 1 / 3.40f, base * 1.48f);
        machine.initAddons();
        expect(test, machine, 1 / 3.40f, base * 1.48f);
        for (int i = 0; i < 13; i++) level.removeBlock(root.above(1 + i / 4).relative(Direction.from2DDataValue(i % 4)), false);
        machine.initAddons();
        expect(test, machine, 1, base);
        attach(machine, root, 0, BlockContent.MACHINE_SPEED_ADDON);
        machine.initAddons();
        float normalDuration = machine.getSpeedMultiplier();
        float normalFe = machine.getDisplayedEnergyUsage();
        test.assertTrue(normalDuration < 1, "Ordinary speed addon not connected");
        attach(machine, root, 1, addon(3));
        machine.initAddons();
        expect(test, machine, normalDuration / 1.15f, normalFe * 1.03f);
        level.removeBlock(root.above().relative(Direction.from2DDataValue(1)), false);
        expect(test, machine, normalDuration, normalFe);
        // This corner can be reached through either of its adjacent extenders.
        machine.setCoreQuality(7);
        level.setBlockAndUpdate(root.above().north(), BlockContent.MACHINE_EXTENDER.defaultBlockState());
        level.setBlockAndUpdate(root.above().east(), BlockContent.MACHINE_EXTENDER.defaultBlockState());
        level.setBlockAndUpdate(root.above().north().east(), addon(2).defaultBlockState()
                .setValue(MachineAddonBlock.FACE, AttachFace.WALL).setValue(MachineAddonBlock.FACING, Direction.EAST));
        machine.initAddons();
        expect(test, machine, normalDuration / 1.10f, normalFe * 1.02f);
        test.succeed();
    }

    @GameTest(template = "test_room")
    public static void poweredFurnace(GameTestHelper test) {
        var pos = new BlockPos(5, 3, 5);
        test.setBlock(pos, BlockContent.POWERED_FURNACE_BLOCK.defaultBlockState().setValue(MultiblockMachine.ASSEMBLED, true));
        var furnace = (PoweredFurnaceBlockEntity) test.getBlockEntity(pos);
        float duration = furnace.getSpeedMultiplier();
        float fe = furnace.getDisplayedEnergyUsage();
        test.setBlock(pos.below(), addon(4).defaultBlockState().setValue(MachineAddonBlock.FACE, AttachFace.CEILING));
        furnace.initAddons();
        furnace.getDisplayedInventory().setItem(0, new ItemStack(Items.RAW_IRON));
        furnace.serverTick(test.getLevel(), furnace.getBlockPos(), furnace.getBlockState(), furnace);
        test.assertTrue(furnace.progress == 0, "Crafted without FE");
        int ticks = (int) Math.ceil(200 * duration / 1.2f);
        for (int i = 1; i <= ticks; i++) {
            furnace.setEnergyStored(1000);
            furnace.serverTick(test.getLevel(), furnace.getBlockPos(), furnace.getBlockState(), furnace);
            test.assertTrue(1000 - furnace.energyStorage.amount == (long) Math.ceil(fe * 1.04f), "Wrong actual FE/t");
            test.assertTrue(furnace.getDisplayedInventory().getItem(1).is(Items.IRON_INGOT) == (i == ticks), "Wrong smelting time");
        }
        test.succeed();
    }
}
