package com.vincenthuto.lavamotron.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.vincenthuto.hutoslib.client.render.FluidInfoArea;
import com.vincenthuto.hutoslib.client.screen.HLButtonTextured;
import com.vincenthuto.lavamotron.Lavamotron;
import com.vincenthuto.lavamotron.common.block.LavamotronBlockEntity;
import com.vincenthuto.lavamotron.common.menu.LavamotronMenu;
import com.vincenthuto.lavamotron.common.network.ToggleMachineModePayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.network.PacketDistributor;

public final class LavamotronScreen extends AbstractContainerScreen<LavamotronMenu> {
    private static final ResourceLocation TEXTURE =
            Lavamotron.id("textures/container/lavamotron_gui.png");

    private final FluidTank displayTank = new FluidTank(LavamotronBlockEntity.TANK_CAPACITY);
    private FluidInfoArea fluidArea;
    private HLButtonTextured modeButton;

    public LavamotronScreen(LavamotronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        modeButton = addRenderableWidget(new HLButtonTextured(
                TEXTURE,
                100,
                leftPos + 124,
                topPos + 62,
                8,
                18,
                176,
                31,
                button -> PacketDistributor.sendToServer(new ToggleMachineModePayload())));
        fluidArea = new FluidInfoArea(
                displayTank,
                new Rect2i(leftPos + 145, topPos + 10, 20, 45),
                176,
                30,
                20,
                51,
                TEXTURE);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int amount = menu.getTankAmount();
        displayTank.setFluid(amount > 0
                ? new FluidStack(Fluids.LAVA, amount)
                : FluidStack.EMPTY);
        modeButton.u = menu.isLiquidMode() ? 184 : 176;
        modeButton.v = 31;
        modeButton.newV = 31;

        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (fluidArea.isMouseOver(mouseX, mouseY)) {
            List<Component> tooltip = new ArrayList<>();
            fluidArea.fillTooltip(mouseX, mouseY, tooltip);
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        } else if (modeButton.isMouseOver(mouseX, mouseY)) {
            String key = menu.isLiquidMode()
                    ? "lavamotron.gui.mode.switch_to_solid"
                    : "lavamotron.gui.mode.switch_to_liquid";
            graphics.renderTooltip(font, Component.translatable(key), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (menu.isLit()) {
            int flameHeight = menu.getLitProgress();
            graphics.blit(
                    TEXTURE,
                    leftPos + 56,
                    topPos + 48 - flameHeight,
                    176,
                    12 - flameHeight,
                    14,
                    flameHeight + 1);
        }

        int progress = menu.getCookingProgress();
        if (progress > 0) {
            graphics.blit(TEXTURE, leftPos + 79, topPos + 34, 176, 14, progress + 1, 16);
        }
        fluidArea.render(graphics, mouseX, mouseY, partialTick);
    }
}
