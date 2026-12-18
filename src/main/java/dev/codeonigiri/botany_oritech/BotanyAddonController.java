package dev.codeonigiri.botany_oritech;

import java.util.List;
import rearth.oritech.util.MachineAddonController;

// Keep the interface super call outside Mixin: 0.8.5 rewrites it to a class call.
public interface BotanyAddonController extends MachineAddonController {
    @Override
    default void gatherAddonStats(List<AddonBlock> addons) {
        MachineAddonController.super.gatherAddonStats(addons);
        // Oritech visits each position once, even when extenders form a loop.
        int count = 0;
        int weight = 0;
        for (AddonBlock addon : addons) {
            if (addon.addonBlock() instanceof BotanyAddonBlock botany) {
                weight += botany.tier();
                if (++count == 12) break;
            }
        }
        if (weight == 0) return;

        BaseAddonData original = getBaseAddonData();
        // Oritech uses speed as a duration multiplier and charges efficiency / speed per tick.
        float durationFactor = 1 + 0.05f * weight;
        float energyFactor = 1 + 0.01f * weight;
        setBaseAddonData(new BaseAddonData(
            original.speed() / durationFactor,
            original.efficiency() * energyFactor / durationFactor,
            original.energyBonusCapacity(),
            original.energyBonusTransfer(),
            original.extraChambers(),
            original.maxBurstTicks()
        ));
    }
}
