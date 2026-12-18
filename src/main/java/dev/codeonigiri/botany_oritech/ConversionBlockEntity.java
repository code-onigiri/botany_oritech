package dev.codeonigiri.botany_oritech;

import dev.codeonigiri.botany_oritech.ConversionConfig.Rates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import vazkii.botania.api.BotaniaForgeCapabilities;
import vazkii.botania.api.mana.ManaPool;
import vazkii.botania.api.mana.ManaReceiver;
import vazkii.botania.api.mana.spark.ManaSpark;
import vazkii.botania.api.mana.spark.SparkAttachable;
import vazkii.botania.api.mana.spark.SparkHelper;
import vazkii.botania.api.mana.spark.SparkUpgradeType;

public final class ConversionBlockEntity extends BlockEntity implements ManaReceiver, SparkAttachable, IEnergyStorage {
    private final boolean converter;
    private int mana;
    private int energy;
    private int outputMode;
    private LazyOptional<IEnergyStorage> port = LazyOptional.of(() -> this);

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
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("ManaBuffer", mana);
        tag.putInt("EnergyBuffer", energy);
        tag.putInt("OutputMode", outputMode);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // A reduced configured capacity must not delete previously stored resources.
        mana = Math.max(0, tag.getInt("ManaBuffer"));
        energy = Math.max(0, tag.getInt("EnergyBuffer"));
        outputMode = Math.max(0, Math.min(6, tag.getInt("OutputMode")));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ForgeCapabilities.ENERGY || capability == BotaniaForgeCapabilities.MANA_RECEIVER
                || capability == BotaniaForgeCapabilities.SPARK_ATTACHABLE && (side == null || side == Direction.UP)) {
            return port.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void invalidateCaps() { super.invalidateCaps(); port.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); port = LazyOptional.of(() -> this); }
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
                if (machine.connectSparks()) machine.infuse(rates);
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

    private boolean connectSparks() {
        var spark = getAttachedSpark();
        if (spark == null || spark.getUpgrade() == SparkUpgradeType.ISOLATED) return false;
        var origin = spark.entity();
        boolean connected = false;
        for (var other : SparkHelper.getSparksAround(level, origin.getX(), origin.getY(), origin.getZ(), spark.getNetwork())) {
            if (other == spark || other.getUpgrade() != SparkUpgradeType.NONE
                    || !(other.getAttachedManaReceiver() instanceof ManaPool pool)) continue;
            if (converter) {
                other.registerTransfer(spark);
            } else if (!pool.isFull() && pool.getCurrentMana() < pool.getMaxMana()) {
                spark.registerTransfer(other);
                connected |= spark.getOutgoingTransfers().contains(other);
            }
        }
        return connected;
    }

    private void pushEnergy(Rates rates) {
        int batches = batches(mana, rates.manaIn(), rates.feBuffer() - energy, rates.feOut(), rates.manaRate());
        for (var side : Direction.Plane.HORIZONTAL) {
            var pos = worldPosition.relative(side);
            if (!level.hasChunkAt(pos)) continue;
            var neighbor = level.getBlockEntity(pos);
            if (neighbor == null) continue;
            var sink = neighbor.getCapability(ForgeCapabilities.ENERGY, side.getOpposite()).resolve().orElse(null);
            if (sink == null || !sink.canReceive()) continue;
            if (batches > 0 && sink.receiveEnergy(energy + batches * rates.feOut(), true) > energy) {
                mana -= batches * rates.manaIn();
                energy += batches * rates.feOut();
                batches = 0;
                setChanged();
            }
            if (energy > 0) {
                int sent = sink.receiveEnergy(energy, false);
                if (sent > 0) {
                    energy -= sent;
                    setChanged();
                }
            }
            if (energy == 0 && batches == 0) break;
        }
    }

    private void infuse(Rates rates) {
        int batches = batches(energy, rates.feIn(), rates.manaBuffer() - mana, rates.manaOut(), rates.feRate());
        if (batches == 0) return;
        energy -= batches * rates.feIn();
        mana += batches * rates.manaOut();
        setChanged();
    }

    private void fillPool(Rates rates, ManaPool pool) {
        int space = pool.getMaxMana() - pool.getCurrentMana();
        if (space <= 0) return;
        if (space > mana) infuse(rates);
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
