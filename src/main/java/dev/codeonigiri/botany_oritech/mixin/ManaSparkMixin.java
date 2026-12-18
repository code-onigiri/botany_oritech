package dev.codeonigiri.botany_oritech.mixin;

import dev.codeonigiri.botany_oritech.ConversionBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import vazkii.botania.api.mana.spark.SparkUpgradeType;
import vazkii.botania.common.entity.ManaSparkEntity;

@Mixin(value = ManaSparkEntity.class, remap = false)
abstract class ManaSparkMixin {
    // Permit ordinary pool targets for an unaugmented Infuser Spark. Only the
    // route filter sees RECESSIVE; the entity never gains or drops an augment.
    @Redirect(method = "filterTransfers", require = 1, at = @At(value = "INVOKE",
            target = "Lvazkii/botania/common/entity/ManaSparkEntity;getUpgrade()Lvazkii/botania/api/mana/spark/SparkUpgradeType;"))
    private SparkUpgradeType botany$infuserOutput(ManaSparkEntity spark) {
        var upgrade = spark.getUpgrade();
        if (upgrade == SparkUpgradeType.NONE && !spark.getOutgoingTransfers().isEmpty()
                && spark.getAttachedTile() instanceof ConversionBlockEntity machine && machine.isSparkOutput()) {
            return SparkUpgradeType.RECESSIVE;
        }
        return upgrade;
    }
}
