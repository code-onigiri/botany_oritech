package dev.codeonigiri.botany_oritech;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = BotanyOritech.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class InfuserScreen extends AbstractContainerScreen<InfuserMenu> {
    private final Button[] outputs = new Button[7];

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(BotanyOritech.INFUSER_MENU.get(), InfuserScreen::new));
    }

    private InfuserScreen(InfuserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 198;
        imageHeight = 138;
    }

    @Override
    protected void init() {
        super.init();
        for (int mode = 0; mode < outputs.length; mode++) {
            int id = mode;
            String name = id == 0 ? "spark" : Direction.from3DDataValue(id - 1).getName();
            int x = id == 0 ? 10 : 10 + (id - 1) % 3 * 60;
            int y = id == 0 ? 62 : 84 + (id - 1) / 3 * 22;
            outputs[id] = addRenderableWidget(Button.builder(Component.translatable("gui.botany_oritech." + name),
                    button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(leftPos + x, topPos + y, id == 0 ? 178 : 58, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        for (int i = 0; i < outputs.length; i++) outputs[i].active = i != menu.mode();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff172331);
        graphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xff74d7c4);
        graphics.hLine(leftPos + 10, leftPos + imageWidth - 11, topPos + 39, 0xff426176);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, 9, 0xffffff);
        graphics.drawCenteredString(font, Component.translatable("gui.botany_oritech.stored", menu.mana(), menu.energy()),
                imageWidth / 2, 24, 0x9eeaff);
        graphics.drawCenteredString(font, Component.translatable("gui.botany_oritech.output", outputs[menu.mode()].getMessage()),
                imageWidth / 2, 47, 0x92f5cb);
    }
}
