package dev.codeonigiri.botany_oritech;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@Mod.EventBusSubscriber(modid = BotanyOritech.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ConversionConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.IntValue MANA_IN = positive("manaPerConversion", 1000);
    private static final ForgeConfigSpec.IntValue FE_OUT = positive("fePerConversion", 20000);
    private static final ForgeConfigSpec.IntValue FE_IN = positive("infuserFePerConversion", 20000);
    private static final ForgeConfigSpec.IntValue MANA_OUT = positive("infuserManaPerConversion", 800);
    private static final ForgeConfigSpec.IntValue MANA_RATE = positive("maxManaPerTick", 1000);
    private static final ForgeConfigSpec.IntValue FE_RATE = positive("maxFePerTick", 20000);
    private static final ForgeConfigSpec.IntValue MANA_BUFFER = positive("manaBuffer", 10000);
    private static final ForgeConfigSpec.IntValue FE_BUFFER = positive("feBuffer", 200000);
    static final ForgeConfigSpec SPEC = BUILDER.build();

    private static ForgeConfigSpec.IntValue positive(String key, int value) {
        return BUILDER.defineInRange("conversion." + key, value, 1, Integer.MAX_VALUE);
    }

    // Publish a single snapshot: Forge may reload the file off the server thread.
    record Rates(int manaIn, int feOut, int feIn, int manaOut, int manaRate, int feRate, int manaBuffer, int feBuffer) {
        boolean valid() {
            return (long) feOut * manaOut < (long) manaIn * feIn
                    && manaRate >= manaIn && feRate >= feIn
                    && manaBuffer >= Math.max(manaIn, manaOut) && feBuffer >= Math.max(feIn, feOut);
        }
    }

    static volatile Rates rates = new Rates(MANA_IN.getDefault(), FE_OUT.getDefault(), FE_IN.getDefault(), MANA_OUT.getDefault(),
            MANA_RATE.getDefault(), FE_RATE.getDefault(), MANA_BUFFER.getDefault(), FE_BUFFER.getDefault());

    @SubscribeEvent
    public static void validate(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC || event instanceof ModConfigEvent.Unloading) return;
        var next = new Rates(MANA_IN.get(), FE_OUT.get(), FE_IN.get(), MANA_OUT.get(), MANA_RATE.get(), FE_RATE.get(),
                MANA_BUFFER.get(), FE_BUFFER.get());
        if (!next.valid()) {
            LogUtils.getLogger().error("Botany Oritech conversions disabled: round trip must lose mana, and buffers and tick limits must fit one operation: {}", next);
        }
        rates = next;
    }
}
