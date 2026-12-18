package dev.codeonigiri.botany_oritech;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import rearth.oritech.block.blocks.addons.MachineAddonBlock;
import rearth.oritech.block.entity.addons.AddonBlockEntity;
import rearth.oritech.util.MachineAddonController;

public final class BotanyAddonBlock extends MachineAddonBlock {
    private final int tier;

    public BotanyAddonBlock(int tier) {
        super(BlockBehaviour.Properties.of().strength(1.0f).noOcclusion(),
            AddonSettings.getDefaultSettings().withBoundingShape(MACHINE_SPEED_ADDON_SHAPE));
        if (tier < 1 || tier > 4) throw new IllegalArgumentException("Botany Addon tier must be 1-4");
        this.tier = tier;
    }

    static AddonBlockEntity createEntity(BlockPos pos, BlockState state) {
        return new AddonBlockEntity(BotanyOritech.ADDON_ENTITY.get(), pos, state);
    }

    @Override
    public AddonBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return createEntity(pos, state);
    }

    public int tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.botany_oritech.botany_addon_speed", tier * 5).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.botany_oritech.botany_addon_energy", tier).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide && state.getBlock() != newState.getBlock()
            && state.getValue(ADDON_USED)
            && level.getBlockEntity(pos) instanceof AddonBlockEntity addon) {
            BlockPos controllerPos = addon.getControllerPos();
            if (controllerPos != null && level.getBlockEntity(controllerPos) instanceof MachineAddonController controller
                && controller.getConnectedAddons().contains(pos)) {
                controller.initAddons(pos);
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
