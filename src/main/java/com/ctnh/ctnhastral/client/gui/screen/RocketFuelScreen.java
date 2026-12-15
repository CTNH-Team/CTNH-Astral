package com.ctnh.ctnhastral.client.gui.screen;

import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import com.ctnh.ctnhastral.common.menu.RocketFuelMenu;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

/**
 * 火箭燃料界面：左侧是燃料液位计，中间是「燃料容器 -> 火箭 / 火箭 -> 容器」的两个槽位。
 *
 * <p>
 * 不依赖 GUI 贴图，全部用 {@link GuiGraphics#fill} 画出面板、槽位边框与液位计，避免为一次性界面引入资源。
 * </p>
 */
public class RocketFuelScreen extends AbstractContainerScreen<RocketFuelMenu> {

    private static final int PANEL_BORDER = 0xFF12171A;
    private static final int PANEL_BACKGROUND = 0xFF2C3237;
    private static final int PANEL_HIGHLIGHT = 0xFF48555D;
    private static final int SLOT_BORDER = 0xFF8C959B;
    private static final int SLOT_FILL = 0xFF1B2024;
    private static final int GAUGE_FILL = 0xFF10161A;
    private static final int TEXT_PRIMARY = 0xFFE6EDF3;
    private static final int TEXT_MUTED = 0xFF9AA6AE;

    private static final int GAUGE_X = 14;
    private static final int GAUGE_Y = 18;
    private static final int GAUGE_WIDTH = 16;
    private static final int GAUGE_HEIGHT = 52;
    private static final int INPUT_X = 44;
    private static final int INPUT_Y = 20;
    private static final int OUTPUT_X = 108;
    private static final int OUTPUT_Y = 20;
    private static final int TEXT_CENTER_X = 104;

    @Key("gui.ctnhastral.rocket_fuel.amount")
    @EN("Fuel: %s / %s mB")
    @CN("燃料：%s / %s mB")
    public static Lang amount;

    @Key("gui.ctnhastral.rocket_fuel.hint")
    @EN("Fuel containers in, fuel out")
    @CN("放入燃料容器以加注或抽取")
    public static Lang hint;

    public RocketFuelScreen(RocketFuelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 72;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, PANEL_BORDER);
        graphics.fill(x, y, x + imageWidth, y + imageHeight, PANEL_BACKGROUND);
        graphics.fill(x, y, x + imageWidth, y + 2, PANEL_HIGHLIGHT);
        drawSlot(graphics, x + INPUT_X, y + INPUT_Y);
        drawSlot(graphics, x + OUTPUT_X, y + OUTPUT_Y);
        drawGauge(graphics, x + GAUGE_X, y + GAUGE_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_PRIMARY, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_MUTED, false);
        Component amountText = amount.translate(format(menu.getFuelAmount()), format(menu.getFuelCapacity()));
        graphics.drawCenteredString(font, amountText, TEXT_CENTER_X, 44, TEXT_PRIMARY);
        graphics.drawCenteredString(font, hint.translate(), TEXT_CENTER_X, 58, TEXT_MUTED);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, SLOT_BORDER);
        graphics.fill(x, y, x + 16, y + 16, SLOT_FILL);
    }

    private void drawGauge(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + GAUGE_WIDTH + 1, y + GAUGE_HEIGHT + 1, SLOT_BORDER);
        graphics.fill(x, y, x + GAUGE_WIDTH, y + GAUGE_HEIGHT, GAUGE_FILL);
        int capacity = Math.max(1, menu.getFuelCapacity());
        float ratio = Mth.clamp(menu.getFuelAmount() / (float) capacity, 0.0F, 1.0F);
        int innerHeight = GAUGE_HEIGHT - 2;
        int fluidHeight = Math.round(innerHeight * ratio);
        if (fluidHeight <= 0) {
            return;
        }
        int top = y + 1 + (innerHeight - fluidHeight);
        graphics.fill(x + 1, top, x + GAUGE_WIDTH - 1, y + GAUGE_HEIGHT - 1, rocketFuelColor());
    }

    public static int rocketFuelColor() {
        return 0xFF000000 | (GTMaterials.RocketFuel.getMaterialRGB() & 0xFFFFFF);
    }

    private static String format(int amount) {
        return String.format("%,d", amount);
    }
}
