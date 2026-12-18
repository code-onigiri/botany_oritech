package dev.codeonigiri.botany_oritech;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import rearth.oritech.api.energy.EnergyApi;
import rearth.oritech.init.BlockContent;
import velrondevs.botania.api.mana.spark.SparkAttachable;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.registry.BotaniaBlocks;
import velrondevs.botania.registry.BotaniaItems;
import velrondevs.botania.common.item.ManaSparkItem;

@GameTestHolder(BotanyOritech.ID)
@PrefixGameTestTemplate(false)
public final class ConversionGameTests {
    private static ConversionBlockEntity place(GameTestHelper test, BlockPos pos, Block block) {
        test.setBlock(pos, block);
        return (ConversionBlockEntity) test.getBlockEntity(pos);
    }

    private static void spark(GameTestHelper test, BlockPos pos) {
        test.assertTrue(ManaSparkItem.attachSpark(test.getLevel(), test.absolutePos(pos),
                new ItemStack(BotaniaItems.spark), ItemStack.EMPTY), "Spark placement failed at " + pos);
    }

    @GameTest(template = "test_room")
    public static void cycleOutput(GameTestHelper test) {
        var pos = new BlockPos(2, 2, 4);
        var infuser = place(test, pos, BotanyOritech.INFUSER.get());
        var player = test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        for (int mode = 1; mode <= 7; mode++) {
            test.useBlock(pos, player);
            test.assertTrue(infuser.outputMode() == mode % 7, "Wrong forward output");
        }
        player.setShiftKeyDown(true);
        for (int mode = 6; mode >= 0; mode--) {
            test.useBlock(pos, player);
            test.assertTrue(infuser.outputMode() == mode, "Wrong reverse output");
        }
        test.succeed();
    }

    @GameTest(template = "test_room")
    public static void conversionLimits(GameTestHelper test) {
        test.assertTrue(ConversionBlockEntity.batches(2500, 1000, 40000, 20000, 2000) == 2, "Two full batches");
        test.assertTrue(ConversionBlockEntity.batches(2500, 1000, 39999, 20000, 2000) == 1, "Output overflow");
        test.assertTrue(ConversionBlockEntity.batches(2500, 1000, 40000, 20000, 1000) == 1, "Tick limit exceeded");
        for (int back : new int[]{999, 1000, 1001}) {
            var rates = new ConversionConfig.Rates(1000, 20000, 20000, back, 1000, 20000, 10000, 200000);
            test.assertTrue(rates.valid() == (back < 1000), "Incorrect cycle validation: " + back);
        }
        test.succeed();
    }

    @GameTest(template = "test_room")
    public static void roundTrip(GameTestHelper test) {
        var pos = new BlockPos(3, 2, 3);
        var converter = place(test, pos, BotanyOritech.CONVERTER.get());
        var infuser = place(test, pos.east(), BotanyOritech.INFUSER.get());
        test.setBlock(pos.east(2), BotaniaBlocks.manaPool);
        var pool = (ManaPool) test.getBlockEntity(pos.east(2));
        infuser.setOutputMode(Direction.EAST.get3DDataValue() + 1);
        var input = EnergyApi.BLOCK.find(test.getLevel(), infuser.getBlockPos(), Direction.WEST);
        var output = EnergyApi.BLOCK.find(test.getLevel(), converter.getBlockPos(), Direction.EAST);
        test.assertTrue(input != null && output != null, "Oritech cannot find FE ports");
        test.assertTrue(input.insert(20000, true) == 20000 && infuser.energy() == 0, "Simulated FE insertion changed buffer");
        converter.receiveMana(999);
        test.runAfterDelay(3, () -> {
            test.assertTrue(pool.getCurrentMana() == 0 && converter.mana() == 999, "Converted incomplete input");
            converter.receiveMana(1);
        });
        test.succeedWhen(() -> {
            test.assertTrue(pool.getCurrentMana() == 800, "Expected 800 mana, got " + pool.getCurrentMana());
            test.assertTrue(converter.mana() == 0 && converter.energy() == 0 && infuser.energy() == 0 && infuser.mana() == 0,
                    "Round trip retained extra resources");
        });
    }

    @GameTest(template = "test_room")
    public static void energyPipe(GameTestHelper test) {
        var pos = new BlockPos(3, 2, 4);
        var converter = place(test, pos, BotanyOritech.CONVERTER.get());
        var infuser = place(test, pos.east(2), BotanyOritech.INFUSER.get());
        test.setBlock(pos.east(), BlockContent.ENERGY_PIPE);
        converter.receiveMana(2000);
        test.succeedWhen(() -> test.assertTrue(infuser.energy() == 40000 && converter.mana() == 0 && converter.energy() == 0,
                "Oritech cable failed to transfer two batches"));
    }

    @GameTest(template = "test_room")
    public static void fullPoolAndReload(GameTestHelper test) {
        var pos = new BlockPos(4, 2, 4);
        var infuser = place(test, pos, BotanyOritech.INFUSER.get());
        test.setBlock(pos.west(), BotaniaBlocks.manaPool);
        var pool = (ManaPool) test.getBlockEntity(pos.west());
        // Botania initializes pool capacity on its first server tick.
        int mode = Direction.WEST.get3DDataValue() + 1;
        infuser.setOutputMode(mode);
        var port = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, infuser.getBlockPos(), Direction.EAST);
        test.assertTrue(port != null, "Missing energy capability");
        test.assertTrue(port.receiveEnergy(19999, false) == 19999, "Split FE input rejected");
        var saved = infuser.saveWithFullMetadata(test.getLevel().registryAccess());
        test.getLevel().removeBlock(infuser.getBlockPos(), false);
        var restored = place(test, pos, BotanyOritech.INFUSER.get());
        test.assertTrue(restored.energy() == 0, "Broken machine retained energy");
        restored.loadWithComponents(saved, test.getLevel().registryAccess());
        test.assertTrue(restored.outputMode() == mode && restored.energy() == 19999, "Reload lost output or remainder");
        test.runAfterDelay(2, () -> {
            pool.receiveMana(pool.getMaxMana());
            test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, restored.getBlockPos(), null).receiveEnergy(1, false);
        });
        test.runAfterDelay(4, () -> {
            test.assertTrue(restored.energy() == 20000 && restored.mana() == 0, "Full pool consumed FE");
            pool.receiveMana(-800);
        });
        test.succeedWhen(() -> test.assertTrue(restored.energy() == 0 && restored.mana() == 0
                && pool.getCurrentMana() == pool.getMaxMana(), "Did not resume after freeing pool space"));
    }

    @GameTest(template = "test_room")
    public static void sparkOutput(GameTestHelper test) {
        var pos = new BlockPos(2, 2, 4);
        var infuser = place(test, pos, BotanyOritech.INFUSER.get());
        test.setBlock(pos.east(4), BotaniaBlocks.manaPool);
        var pool = (ManaPool) test.getBlockEntity(pos.east(4));
        spark(test, pos.east(4));
        var fe = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, infuser.getBlockPos(), null);
        fe.receiveEnergy(20000, false);
        test.runAfterDelay(4, () -> {
            test.assertTrue(infuser.energy() == 20000 && pool.getCurrentMana() == 0, "Disconnected Spark consumed FE");
            spark(test, pos);
        });
        test.succeedWhen(() -> {
            test.assertTrue(pool.getCurrentMana() == 800 && infuser.energy() == 0 && infuser.mana() == 0,
                    "Spark failed to deliver converted mana");
            test.assertTrue(infuser.getAttachedSpark().getOutgoingTransfers().contains(((SparkAttachable) pool).getAttachedSpark()),
                    "Infuser bypassed the Spark network");
        });
    }

    @GameTest(template = "test_room")
    public static void sparkRouting(GameTestHelper test) {
        var pos = new BlockPos(2, 2, 4);
        var infuser = place(test, pos, BotanyOritech.INFUSER.get());
        test.setBlock(pos.east(4), BotaniaBlocks.manaPool);
        var pool = (ManaPool) test.getBlockEntity(pos.east(4));
        spark(test, pos);
        spark(test, pos.east(4));
        var source = infuser.getAttachedSpark();
        var target = ((SparkAttachable) pool).getAttachedSpark();
        source.setNetwork(DyeColor.BLUE);
        infuser.receiveEnergy(40000, false);
        test.runAfterDelay(4, () -> {
            test.assertTrue(infuser.energy() == 40000 && pool.getCurrentMana() == 0, "Crossed Spark colors");
            pool.receiveMana(pool.getMaxMana() - 300);
            target.setNetwork(DyeColor.BLUE);
        });
        // Allow one complete Revived Spark batch after each network change.
        test.runAfterDelay(26, () -> {
            test.assertTrue(pool.isFull() && infuser.energy() == 20000 && infuser.mana() == 500,
                    "Partial delivery: pool " + pool.getCurrentMana() + "/" + pool.getMaxMana()
                            + ", Infuser " + infuser.energy() + " FE, " + infuser.mana() + " mana");
            infuser.setOutputMode(Direction.NORTH.get3DDataValue() + 1);
            pool.receiveMana(-1000);
        });
        test.runAfterDelay(48, () -> {
            test.assertTrue(infuser.mana() == 500 && infuser.energy() == 20000 && !source.getOutgoingTransfers().contains(target),
                    "Spark output continued after changing mode");
            infuser.setOutputMode(0);
        });
        test.succeedWhen(() -> test.assertTrue(pool.isFull() && infuser.energy() == 0 && infuser.mana() == 300,
                "Spark did not resume with the conserved remainder"));
    }

    @GameTest(template = "test_room")
    public static void sparkInput(GameTestHelper test) {
        var pos = new BlockPos(2, 2, 4);
        var converter = place(test, pos, BotanyOritech.CONVERTER.get());
        var sink = place(test, pos.west(), BotanyOritech.INFUSER.get());
        test.setBlock(pos.east(4), BotaniaBlocks.manaPool);
        var pool = (ManaPool) test.getBlockEntity(pos.east(4));
        test.runAfterDelay(2, () -> pool.receiveMana(1000));
        spark(test, pos.east(4));
        spark(test, pos);
        ((SparkAttachable) pool).getAttachedSpark().setNetwork(DyeColor.RED);
        converter.getAttachedSpark().setNetwork(DyeColor.RED);
        test.succeedWhen(() -> test.assertTrue(pool.getCurrentMana() == 0 && converter.mana() == 0 && sink.energy() == 20000,
                "Spark did not feed converter exactly once"));
    }
}
