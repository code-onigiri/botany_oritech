package dev.codeonigiri.botany_oritech;

import com.electronwill.nightconfig.core.file.FileNotFoundAction;
import com.electronwill.nightconfig.toml.TomlParser;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import rearth.oritech.init.OritechStartupConfig;

// Backported 1.2.13.6 reads startup values during registration, before Forge
// loads COMMON configs. Forge rejects that in userdev. Never ship this hook.
@Mod.EventBusSubscriber(modid = "botany_oritech", bus = Mod.EventBusSubscriber.Bus.MOD)
final class OritechDevConfig {
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        var spec = OritechStartupConfig.STARTUP_SPEC;
        var path = FMLPaths.CONFIGDIR.get().resolve("oritech-startup.toml");
        var config = new TomlParser().parse(path, FileNotFoundAction.READ_NOTHING);
        spec.correct(config);
        spec.setConfig(config);
    }
}
