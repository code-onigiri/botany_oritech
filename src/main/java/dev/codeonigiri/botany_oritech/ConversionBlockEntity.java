package dev.codeonigiri.botany_oritech;

import dev.codeonigiri.botany_oritech.ConversionConfig.Rates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import rearth.oritech.api.energy.EnergyApi;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.api.mana.spark.ManaSpark;
import velrondevs.botania.api.mana.spark.SparkAttachable;
import velrondevs.botania.api.mana.spark.SparkHelper;
import velrondevs.botania.api.mana.spark.SparkUpgradeType;

public final class ConversionBlockEntity extends BlockEntity implements ManaReceiver, SparkAttachable, IEnergyStorage {
    private final boolean converter;
    private int mana;
    private int energy;
    private int outputMode;

    ConversionBlockEntity(BlockPos pos, BlockState state) {
        super(BotanyOritech.CONVERSION_ENTITY.get(), pos, state);
        converter = state.is(BotanyOritech.CONVERTER.get());
    }

    int outputMode() { return outputMode; }
    int mana() { return mana; }
    int energy() { return energy; }

    public boolean isSparkOutput() { return !converter && outputMode == 0; }

    void setOutputMode(int mode) {
        if (mode == outputMode) return;
        outputMode = mode;
        var spark = getAttachedSpark();
        if (spark != null) spark.updateTransfers();
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("ManaBuffer", mana);
        tag.putInt("EnergyBuffer", energy);
        tag.putInt("OutputMode", outputMode);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // A reduced configured capacity must not delete previously stored resources.
        mana = Math.max(0, tag.getInt("ManaBuffer"));
        energy = Math.max(0, tag.getInt("EnergyBuffer"));
        outputMode = Math.max(0, Math.min(6, tag.getInt("OutputMode")));
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, BotanyOritech.CONVERSION_ENTITY.get(),
                (machine, side) -> machine);
        event.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER, BotanyOritech.CONVERSION_ENTITY.get(),
                (machine, side) -> machine);
        event.registerBlockEntity(BotaniaCapabilities.SPARK_ATTACHABLE, BotanyOritech.CONVERSION_ENTITY.get(),
                (machine, side) -> side == null || side == Direction.UP ? machine : null);
    }

    @Override public boolean canExtract() { return converter; }
    @Override public boolean canReceive() { return !converter; }
    @Override public int getEnergyStored() { return energy; }
    @Override public int getMaxEnergyStored() { return ConversionConfig.rates.feBuffer(); }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        if (converter || isRemoved()) return 0;
        int accepted = Math.max(0, Math.min(amount, getMaxEnergyStored() - energy));
        if (!simulate && accepted > 0) {
            energy += accepted;
            setChanged();
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        if (!converter || isRemoved()) return 0;
        int extracted = Math.max(0, Math.min(amount, energy));
        if (!simulate && extracted > 0) {
            energy -= extracted;
            setChanged();
        }
        return extracted;
    }

    @Override public Level getManaReceiverLevel() { return level; }
    @Override public BlockPos getManaReceiverPos() { return worldPosition; }
    @Override public int getCurrentMana() { return converter || isSparkOutput() ? mana : 0; }
    @Override public boolean canReceiveManaFromBursts() { return converter; }
    @Override public boolean canAttachSpark(ItemStack stack) { return true; }
    @Override public boolean isFull() { return getAvailableSpaceForMana() == 0; }
    @Override public boolean areIncomingTranfersDone() { return isFull(); }

    @Override
    public int getAvailableSpaceForMana() {
        var rates = ConversionConfig.rates;
        return converter && rates.valid() && rates.feBuffer() - energy >= rates.feOut()
                ? Math.max(0, rates.manaBuffer() - mana) : 0;
    }

    @Override
    public void receiveMana(int amount) {
        // Botania also debits the source through this method when a Spark sends mana.
        int delta = Math.max(-mana, Math.min(amount, getAvailableSpaceForMana()));
        if (delta != 0) {
            mana += delta;
            setChanged();
        }
    }

    @Override
    public ManaSpark getAttachedSpark() {
        if (level == null) return null;
        var sparks = level.getEntitiesOfClass(Entity.class, new AABB(worldPosition.above()),
                entity -> entity instanceof ManaSpark spark && spark.getAttachPos().equals(worldPosition));
        return sparks.size() == 1 ? (ManaSpark) sparks.get(0) : null;
    }

    static void tick(Level level, BlockPos pos, BlockState state, ConversionBlockEntity machine) {
        var rates = ConversionConfig.rates;
        if (!rates.valid()) return;
        if (machine.converter) {
            if (machine.energy > 0 || machine.mana >= rates.manaIn()) machine.pushEnergy(rates);
            if (!machine.isFull() && level.getGameTime() % 10 == 0) machine.connectSparks();
        } else if (machine.mana > 0 || machine.energy >= rates.feIn()) {
            if (machine.isSparkOutput()) {
                machine.infuse(rates, machine.connectSparks());
            } else {
                ManaPool target = machine.adjacentPool();
                if (target != null && !target.isFull()) machine.fillPool(rates, target);
            }
        }
    }

    private ManaPool adjacentPool() {
        var target = worldPosition.relative(Direction.from3DDataValue(outputMode - 1));
        return level.hasChunkAt(target) && level.getBlockEntity(target) instanceof ManaPool pool ? pool : null;
    }

    private long connectSparks() {
        var spark = getAttachedSpark();
        if (spark == null || spark.getUpgrade() == SparkUpgradeType.ISOLATED) return 0;
        var origin = spark.entity();
        long space = 0;
        for (var other : SparkHelper.getSparksAround(level, origin.getX(), origin.getY(), origin.getZ(), spark.getNetwork())) {
            if (other == spark || other.getUpgrade() != SparkUpgradeType.NONE
                    || !(other.getAttachedManaReceiver() instanceof ManaPool pool)) continue;
            if (converter) {
                other.registerTransfer(spark);
            } else if (!pool.isFull() && pool.getCurrentMana() < pool.getMaxMana()) {
                spark.registerTransfer(other);
                if (spark.getOutgoingTransfers().contains(other)) space += pool.getMaxMana() - pool.getCurrentMana();
            }
        }
        return space;
    }

    private void pushEnergy(Rates rates) {
        int batches = batches(mana, rates.manaIn(), rates.feBuffer() - energy, rates.feOut(), rates.manaRate());
        for (var side : Direction.Plane.HORIZONTAL) {
            var pos = worldPosition.relative(side);
            if (!level.hasChunkAt(pos)) continue;
            var neighbor = level.getBlockEntity(pos);
            if (neighbor == null) continue;
            var sink = EnergyApi.BLOCK.find(level, pos, side.getOpposite());
            if (sink == null || !sink.supportsInsertion()) continue;
            if (batches > 0 && sink.insert(energy + batches * rates.feOut(), true) > energy) {
                mana -= batches * rates.manaIn();
                energy += batches * rates.feOut();
                batches = 0;
                setChanged();
            }
            if (energy > 0) {
                int sent = (int) sink.insert(energy, false);
                if (sent > 0) {
                    energy -= sent;
                    setChanged();
                }
            }
            if (energy == 0 && batches == 0) break;
        }
    }

    private void infuse(Rates rates, long space) {
        // Revived can wait 20 ticks between transfers. Count buffered mana against pending demand.
        if (space <= mana) return;
        int available = batches(energy, rates.feIn(), rates.manaBuffer() - mana, rates.manaOut(), rates.feRate());
        int batches = (int) Math.min(available, Math.ceilDiv(space - mana, rates.manaOut()));
        if (batches == 0) return;
        energy -= batches * rates.feIn();
        mana += batches * rates.manaOut();
        setChanged();
    }

    private void fillPool(Rates rates, ManaPool pool) {
        int space = pool.getMaxMana() - pool.getCurrentMana();
        if (space <= 0) return;
        infuse(rates, space);
        int sent = Math.min(mana, space);
        if (sent > 0) {
            pool.receiveMana(sent);
            mana -= sent;
            setChanged();
        }
    }

    static int batches(int input, int cost, int space, int output, int limit) {
        return Math.min(Math.min(input, limit) / cost, Math.max(0, space) / output);
    }
}
