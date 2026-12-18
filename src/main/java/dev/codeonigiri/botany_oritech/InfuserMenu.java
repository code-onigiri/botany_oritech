package dev.codeonigiri.botany_oritech;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

final class InfuserMenu extends AbstractContainerMenu {
    private final ConversionBlockEntity machine;
    // Vanilla menu properties are signed shorts on the wire.
    private final SimpleContainerData data = new SimpleContainerData(5);

    InfuserMenu(int id, ConversionBlockEntity machine) {
        super(BotanyOritech.INFUSER_MENU.get(), id);
        this.machine = machine;
        addDataSlots(data);
        if (machine != null) sync();
    }

    private void sync() {
        data.set(0, machine.outputMode());
        data.set(1, machine.mana() & 0xffff);
        data.set(2, machine.mana() >>> 16);
        data.set(3, machine.energy() & 0xffff);
        data.set(4, machine.energy() >>> 16);
    }

    @Override
    public void broadcastChanges() {
        if (machine != null) sync();
        super.broadcastChanges();
    }

    int mode() { return data.get(0); }
    int mana() { return (data.get(1) & 0xffff) | data.get(2) << 16; }
    int energy() { return (data.get(3) & 0xffff) | data.get(4) << 16; }

    @Override
    public boolean clickMenuButton(Player player, int mode) {
        if (machine == null || mode < 0 || mode > 6 || !stillValid(player)) return false;
        machine.setOutputMode(mode);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return machine == null || (!machine.isRemoved() && player.level() == machine.getLevel()
                && player.distanceToSqr(machine.getBlockPos().getCenter()) <= 64);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
