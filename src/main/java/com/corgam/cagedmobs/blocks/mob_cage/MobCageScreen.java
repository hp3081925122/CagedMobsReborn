package com.corgam.cagedmobsreborn.blocks.mob_cage;

import com.corgam.cagedmobsreborn.CagedMobsReborn;
import com.corgam.cagedmobsreborn.helpers.EntityRendererHelper;
import com.corgam.cagedmobsreborn.network.CageFilterActionPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MobCageScreen extends AbstractContainerScreen<MobCageContainer> {

    private static final Identifier GUI = Identifier.fromNamespaceAndPath(CagedMobsReborn.MOD_ID, "textures/gui/mob_cage.png");
    private static final Identifier UPGRADE_SLOT_OUTLINE = Identifier.fromNamespaceAndPath(CagedMobsReborn.MOD_ID, "textures/gui/upgrade_slot.png");
    private static final Identifier ENVIRONMENT_SLOT_OUTLINE = Identifier.fromNamespaceAndPath(CagedMobsReborn.MOD_ID, "textures/gui/environment_slot.png");
    private static final Identifier FILTER_PANEL = Identifier.fromNamespaceAndPath(CagedMobsReborn.MOD_ID, "textures/gui/filter_panel.png");
    private static final Identifier FILTER_WIDGETS = Identifier.fromNamespaceAndPath(CagedMobsReborn.MOD_ID, "textures/gui/filter_widgets.png");

    // 主界面过滤开关按钮（位于环境槽正下方，与右侧第三个升级槽对称）
    private static final int TOGGLE_BTN_X = 25;
    private static final int TOGGLE_BTN_Y = 64;
    private static final int TOGGLE_BTN_SIZE = 18;

    // 侧边过滤面板尺寸与控件布局
    private static final int PANEL_GAP_X = 2;
    private static final int PANEL_WIDTH = 68;
    private static final int PANEL_HEIGHT = 124;
    private static final int MODE_BTN_X = 7;
    private static final int MATCH_BTN_X = 26;
    private static final int CLEAR_BTN_X = 45;
    private static final int CTRL_BTN_Y = 7;
    private static final int CTRL_BTN_SIZE = 16;
    private static final int FILTER_SLOTS_X = 7;
    private static final int FILTER_SLOTS_Y = 27;
    private static final int FILTER_COLS = 3;
    private static final int SLOT_STEP = 18;

    private static float rotation = 0.0f;
    private static double yaw = 0;

    private boolean filterOpen = false;

    public MobCageScreen(MobCageContainer pMenu, Inventory pPlayerInventory, Component pTitle) {
        super(pMenu, pPlayerInventory, pTitle, 176, 183);
        this.inventoryLabelY = this.imageHeight - 93;
    }

    @Nullable
    private MobCageBlockEntity getCageBlockEntity() {
        BlockEntity blockEntity = this.menu.player.level().getBlockEntity(this.menu.pos);
        return blockEntity instanceof MobCageBlockEntity cage ? cage : null;
    }

    public boolean isFilterPanelOpen() {
        return this.filterOpen;
    }

    public Rect2i getFilterPanelArea() {
        return new Rect2i(this.getPanelLeft(), this.getPanelTop(), PANEL_WIDTH, PANEL_HEIGHT);
    }

    public List<Rect2i> getFilterSlotAreas() {
        List<Rect2i> areas = new ArrayList<>(MobCageBlockEntity.FILTER_SLOT_COUNT);
        int panelLeft = this.getPanelLeft();
        int panelTop = this.getPanelTop();
        for (int i = 0; i < MobCageBlockEntity.FILTER_SLOT_COUNT; i++) {
            int col = i % FILTER_COLS;
            int row = i / FILTER_COLS;
            areas.add(new Rect2i(panelLeft + FILTER_SLOTS_X + col * SLOT_STEP + 1, panelTop + FILTER_SLOTS_Y + row * SLOT_STEP + 1, 16, 16));
        }
        return areas;
    }

    // 供 JEI 幽灵物品拖拽回调使用
    public void applyGhostFilterItem(int slotIndex, ItemStack stack) {
        if (slotIndex < 0 || slotIndex >= MobCageBlockEntity.FILTER_SLOT_COUNT) {
            return;
        }
        ItemStack copy = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        ClientPacketDistributor.sendToServer(new CageFilterActionPayload(this.menu.pos, CageFilterActionPayload.ACTION_SET_SLOT, slotIndex, copy));
    }

    private int getPanelLeft() {
        return this.leftPos + this.imageWidth + PANEL_GAP_X;
    }

    private int getPanelTop() {
        return this.topPos;
    }

    private boolean isInsideRect(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private boolean isInsideFilterPanel(double mouseX, double mouseY) {
        return this.filterOpen && this.isInsideRect(mouseX, mouseY, this.getPanelLeft(), this.getPanelTop(), PANEL_WIDTH, PANEL_HEIGHT);
    }

    private int getHoveredFilterSlot(double mouseX, double mouseY) {
        if (!this.filterOpen) {
            return -1;
        }
        int panelLeft = this.getPanelLeft();
        int panelTop = this.getPanelTop();
        for (int i = 0; i < MobCageBlockEntity.FILTER_SLOT_COUNT; i++) {
            int col = i % FILTER_COLS;
            int row = i / FILTER_COLS;
            int x = panelLeft + FILTER_SLOTS_X + col * SLOT_STEP + 1;
            int y = panelTop + FILTER_SLOTS_Y + row * SLOT_STEP + 1;
            if (this.isInsideRect(mouseX, mouseY, x, y, 16, 16)) {
                return i;
            }
        }
        return -1;
    }

    private void playClickSound() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        MobCageBlockEntity cageBE = this.getCageBlockEntity();
        if (cageBE != null && cageBE.getEntity().isPresent()) {
            Optional<Entity> entity;
            if (cageBE.getColor() != -1) {
                CompoundTag nbt = new CompoundTag();
                nbt.putInt("Color", cageBE.getColor());
                entity = EntityRendererHelper.createEntity(this.menu.player.level(), cageBE.getEntity().get().getEntityType(), nbt);
            } else {
                entity = EntityRendererHelper.createEntity(this.menu.player.level(), cageBE.getEntity().get().getEntityType(), null);
            }
            if (entity.isPresent()) {
                rotation = (rotation + 0.5F) % 360.0F;
                EntityRendererHelper.renderEntity(graphics, this.leftPos + 62, this.topPos + 17, this.leftPos + 114, this.topPos + 87, rotation, entity.get());
                yaw = (yaw + 1.5D) % 720.0D;
            }
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        MobCageBlockEntity cageBE = this.getCageBlockEntity();
        if (this.isInsideRect(mouseX, mouseY, this.leftPos + TOGGLE_BTN_X, this.topPos + TOGGLE_BTN_Y, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE)) {
            graphics.setTooltipForNextFrame(Component.translatable("gui.cagedmobsreborn.filter.toggle"), mouseX, mouseY);
            return;
        }
        if (!this.filterOpen || cageBE == null) {
            return;
        }
        int panelLeft = this.getPanelLeft();
        int panelTop = this.getPanelTop();
        if (this.isInsideRect(mouseX, mouseY, panelLeft + MODE_BTN_X, panelTop + CTRL_BTN_Y, CTRL_BTN_SIZE, CTRL_BTN_SIZE)) {
            String key = cageBE.isFilterWhitelist() ? "gui.cagedmobsreborn.filter.mode.whitelist" : "gui.cagedmobsreborn.filter.mode.blacklist";
            graphics.setTooltipForNextFrame(Component.translatable(key), mouseX, mouseY);
            return;
        }
        if (this.isInsideRect(mouseX, mouseY, panelLeft + MATCH_BTN_X, panelTop + CTRL_BTN_Y, CTRL_BTN_SIZE, CTRL_BTN_SIZE)) {
            String key = cageBE.isFilterMatchData() ? "gui.cagedmobsreborn.filter.match_data.on" : "gui.cagedmobsreborn.filter.match_data.off";
            graphics.setTooltipForNextFrame(Component.translatable(key), mouseX, mouseY);
            return;
        }
        if (this.isInsideRect(mouseX, mouseY, panelLeft + CLEAR_BTN_X, panelTop + CTRL_BTN_Y, CTRL_BTN_SIZE, CTRL_BTN_SIZE)) {
            graphics.setTooltipForNextFrame(Component.translatable("gui.cagedmobsreborn.filter.clear"), mouseX, mouseY);
            return;
        }
        int hoveredFilter = this.getHoveredFilterSlot(mouseX, mouseY);
        if (hoveredFilter != -1) {
            ItemStack stack = cageBE.getFilterItem(hoveredFilter);
            if (!stack.isEmpty()) {
                graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int leftPos = this.leftPos;
        int topPos = this.topPos;
        graphics.blit(RenderPipelines.GUI_TEXTURED, GUI, leftPos, topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
        // 绘制环境槽空槽轮廓
        Slot envSlot = this.menu.getEnvironmentSlot();
        if (!envSlot.hasItem()) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, ENVIRONMENT_SLOT_OUTLINE, leftPos + envSlot.x, topPos + envSlot.y, 0.0F, 0.0F, 16, 16, 16, 16);
        }
        // 绘制升级槽空槽轮廓
        int i = 1;
        for (Slot slot : this.menu.getUpgradeSlots()) {
            if (!slot.hasItem()) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, UPGRADE_SLOT_OUTLINE, leftPos + slot.x, topPos + slot.y, 0.0F, 0.0F, 16, 16, 16, 16);
                i++;
            }
        }
        MobCageBlockEntity cageBE = this.getCageBlockEntity();
        // 绘制过滤开关按钮与漏斗图标
        int toggleX = leftPos + TOGGLE_BTN_X;
        int toggleY = topPos + TOGGLE_BTN_Y;
        boolean hoverToggle = this.isInsideRect(mouseX, mouseY, toggleX, toggleY, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE);
        int toggleU = this.filterOpen ? 36 : (hoverToggle ? 18 : 0);
        graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, toggleX, toggleY, toggleU, 0.0F, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE, 128, 64);
        graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, toggleX + 3, toggleY + 3, 0.0F, 36.0F, 12, 12, 128, 64);
        if (cageBE != null && cageBE.hasActiveFilter()) {
            int dotU = cageBE.isFilterWhitelist() ? 0 : 8;
            graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, toggleX + 12, toggleY + 1, dotU, 52.0F, 5, 5, 128, 64);
        }

        // 绘制展开的侧边过滤面板
        if (this.filterOpen && cageBE != null) {
            int panelLeft = this.getPanelLeft();
            int panelTop = this.getPanelTop();
            graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_PANEL, panelLeft, panelTop, 0.0F, 0.0F, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);

            int modeX = panelLeft + MODE_BTN_X;
            int ctrlY = panelTop + CTRL_BTN_Y;
            boolean hoverMode = this.isInsideRect(mouseX, mouseY, modeX, ctrlY, CTRL_BTN_SIZE, CTRL_BTN_SIZE);
            graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, modeX, ctrlY, hoverMode ? 16.0F : 0.0F, 18.0F, CTRL_BTN_SIZE, CTRL_BTN_SIZE, 128, 64);
            graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, modeX + 2, ctrlY + 2, cageBE.isFilterWhitelist() ? 32.0F : 16.0F, 36.0F, 12, 12, 128, 64);

            int matchX = panelLeft + MATCH_BTN_X;
            boolean hoverMatch = this.isInsideRect(mouseX, mouseY, matchX, ctrlY, CTRL_BTN_SIZE, CTRL_BTN_SIZE);
            graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, matchX, ctrlY, hoverMatch ? 16.0F : 0.0F, 18.0F, CTRL_BTN_SIZE, CTRL_BTN_SIZE, 128, 64);
            graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, matchX + 2, ctrlY + 2, cageBE.isFilterMatchData() ? 48.0F : 64.0F, 36.0F, 12, 12, 128, 64);

            int clearX = panelLeft + CLEAR_BTN_X;
            boolean hoverClear = this.isInsideRect(mouseX, mouseY, clearX, ctrlY, CTRL_BTN_SIZE, CTRL_BTN_SIZE);
            graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, clearX, ctrlY, hoverClear ? 16.0F : 0.0F, 18.0F, CTRL_BTN_SIZE, CTRL_BTN_SIZE, 128, 64);
            graphics.blit(RenderPipelines.GUI_TEXTURED, FILTER_WIDGETS, clearX + 2, ctrlY + 2, 80.0F, 36.0F, 12, 12, 128, 64);

            // 绘制 15 个幽灵槽物品与悬停高亮
            int hoveredSlot = this.getHoveredFilterSlot(mouseX, mouseY);
            for (int slotIndex = 0; slotIndex < MobCageBlockEntity.FILTER_SLOT_COUNT; slotIndex++) {
                int col = slotIndex % FILTER_COLS;
                int row = slotIndex / FILTER_COLS;
                int itemX = panelLeft + FILTER_SLOTS_X + col * SLOT_STEP + 1;
                int itemY = panelTop + FILTER_SLOTS_Y + row * SLOT_STEP + 1;
                ItemStack stack = cageBE.getFilterItem(slotIndex);
                if (!stack.isEmpty()) {
                    graphics.fakeItem(stack, itemX, itemY);
                }
                if (slotIndex == hoveredSlot) {
                    graphics.fill(itemX, itemY, itemX + 16, itemY + 16, 0x80FFFFFF);
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        // 切换过滤侧面板开关
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.isInsideRect(mouseX, mouseY, this.leftPos + TOGGLE_BTN_X, this.topPos + TOGGLE_BTN_Y, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE)) {
            this.filterOpen = !this.filterOpen;
            this.playClickSound();
            return true;
        }
        // 处理侧边过滤面板内点击
        if (this.isInsideFilterPanel(mouseX, mouseY)) {
            MobCageBlockEntity cageBE = this.getCageBlockEntity();
            if (cageBE != null) {
                int panelLeft = this.getPanelLeft();
                int panelTop = this.getPanelTop();
                if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                    if (this.isInsideRect(mouseX, mouseY, panelLeft + MODE_BTN_X, panelTop + CTRL_BTN_Y, CTRL_BTN_SIZE, CTRL_BTN_SIZE)) {
                        ClientPacketDistributor.sendToServer(new CageFilterActionPayload(this.menu.pos, CageFilterActionPayload.ACTION_TOGGLE_WHITELIST, -1, ItemStack.EMPTY));
                        this.playClickSound();
                        return true;
                    }
                    if (this.isInsideRect(mouseX, mouseY, panelLeft + MATCH_BTN_X, panelTop + CTRL_BTN_Y, CTRL_BTN_SIZE, CTRL_BTN_SIZE)) {
                        ClientPacketDistributor.sendToServer(new CageFilterActionPayload(this.menu.pos, CageFilterActionPayload.ACTION_TOGGLE_MATCH_DATA, -1, ItemStack.EMPTY));
                        this.playClickSound();
                        return true;
                    }
                    if (this.isInsideRect(mouseX, mouseY, panelLeft + CLEAR_BTN_X, panelTop + CTRL_BTN_Y, CTRL_BTN_SIZE, CTRL_BTN_SIZE)) {
                        ClientPacketDistributor.sendToServer(new CageFilterActionPayload(this.menu.pos, CageFilterActionPayload.ACTION_CLEAR_ALL, -1, ItemStack.EMPTY));
                        this.playClickSound();
                        return true;
                    }
                }
                int slotIndex = this.getHoveredFilterSlot(mouseX, mouseY);
                if (slotIndex != -1) {
                    ItemStack carried = this.menu.getCarried();
                    if (button == InputConstants.MOUSE_BUTTON_LEFT && !carried.isEmpty()) {
                        this.applyGhostFilterItem(slotIndex, carried);
                        this.playClickSound();
                    } else if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT || button == InputConstants.MOUSE_BUTTON_MIDDLE) {
                        if (!cageBE.getFilterItem(slotIndex).isEmpty()) {
                            this.applyGhostFilterItem(slotIndex, ItemStack.EMPTY);
                            this.playClickSound();
                        }
                    }
                    return true;
                }
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int xo, int yo) {
        if (this.isInsideFilterPanel(mx, my)) {
            return false;
        }
        return super.hasClickedOutside(mx, my, xo, yo);
    }
}
