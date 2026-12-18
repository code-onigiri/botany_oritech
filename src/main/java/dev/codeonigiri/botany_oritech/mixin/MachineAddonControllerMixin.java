package dev.codeonigiri.botany_oritech.mixin;

import dev.codeonigiri.botany_oritech.BotanyAddonController;
import org.spongepowered.asm.mixin.Mixin;
import rearth.oritech.block.base.entity.UpgradableMachineBlockEntity;

@Mixin(value = UpgradableMachineBlockEntity.class, remap = false)
abstract class MachineAddonControllerMixin implements BotanyAddonController {}
