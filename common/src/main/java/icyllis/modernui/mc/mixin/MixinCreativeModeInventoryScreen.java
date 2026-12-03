/*
 * Modern UI.
 * Copyright (C) 2019-2024 BloCamLimb. All rights reserved.
 *
 * Modern UI is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * Modern UI is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with Modern UI. If not, see <https://www.gnu.org/licenses/>.
 */

package icyllis.modernui.mc.mixin;

import icyllis.modernui.mc.CreativeModeInventoryScreenDuck;
import icyllis.modernui.mc.CreativeModeInventoryScrollState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Port of the creative mode item list smooth scrolling from the Smooth Scrolling mod
 * for Minecraft 26.3. The smoothness, speed and rendering behavior are kept identical.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class MixinCreativeModeInventoryScreen
        extends AbstractContainerScreen<ItemPickerMenu>
        implements CreativeModeInventoryScreenDuck {

    @Shadow
    private static CreativeModeTab selectedTab;

    @Shadow
    private float scrollOffs;

    @Unique
    private boolean modernui$mouseInBounds = true;

    // offsets from which row to pull items from and populate slots, it also counter-affects drawOffset
    @Unique
    private int modernui$rowOffset = 0;

    // counted in proportion
    @Unique
    private float modernui$smoothScrollOffs = 0.0f;

    @Unique
    private int modernui$renderMouseX;

    @Unique
    private int modernui$renderMouseY;

    public MixinCreativeModeInventoryScreen(ItemPickerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void modernui$pushRenderingState(GuiGraphics graphics, int mouseX, int mouseY,
                                             float partialTick, CallbackInfo ci) {
        CreativeModeInventoryScrollState.rendering = this;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void modernui$popRenderingState(GuiGraphics graphics, int mouseX, int mouseY,
                                            float partialTick, CallbackInfo ci) {
        CreativeModeInventoryScrollState.rendering = null;
    }

    @Inject(method = "renderLabels", at = @At("HEAD"))
    private void modernui$drawOffsetHighlight(GuiGraphics graphics, int mouseX, int mouseY,
                                              CallbackInfo ci) {
        if (!selectedTab.canScroll()) {
            return;
        }
        Slot slot = this.hoveredSlot;
        if (slot == null || slot.index >= 45) {
            return;
        }
        // renderLabels is called after the slot loop and before the tooltip, so the
        // highlight stays below the tooltip. The pose is already translated by
        // (leftPos, topPos) here, so only the scrolling offset needs to be applied.
        // Clip the highlight to the item area so the partially visible first and
        // last rows are cut off in the same way as the items.
        graphics.pose().pushPose();
        graphics.pose().translate(0.0f, modernui$getDrawOffset(), 0.0f);
        modernui$beginItemScissor(graphics);
        AbstractContainerScreen.renderSlotHighlight(graphics, slot.x, slot.y, 0);
        modernui$endItemScissor(graphics);
        graphics.pose().popPose();
    }

    @Redirect(method = "renderBg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void modernui$renderSmoothScroller(GuiGraphics graphics, ResourceLocation sprite,
                                               int x, int y, int width, int height) {
        if (selectedTab.canScroll() && width == 12 && height == 15) {
            final int top = this.topPos + 18;
            y = top + (int) (95.0f * modernui$smoothScrollOffs);
        }
        graphics.blitSprite(sprite, x, y, width, height);
    }

    @Inject(method = "renderBg", at = @At("HEAD"))
    private void modernui$captureRenderMouse(GuiGraphics graphics, float partialTick,
                                             int mouseX, int mouseY, CallbackInfo ci) {
        modernui$renderMouseX = mouseX;
        modernui$renderMouseY = mouseY;
        // renderBg is always called from AbstractContainerScreen.render,
        // this is a fallback in case the render HEAD injection is skipped.
        CreativeModeInventoryScrollState.rendering = this;
    }

    @Redirect(method = "renderBg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private void modernui$renderSmoothBackground(GuiGraphics graphics, ResourceLocation texture,
                                                 int x, int y, int u, int v, int width, int height) {
        if (!selectedTab.canScroll()) {
            graphics.blit(texture, x, y, u, v, width, height);
            return;
        }

        if (!Float.isFinite(scrollOffs)) {
            scrollOffs = 0.0f;
        }
        if (!Float.isFinite(modernui$smoothScrollOffs)) {
            modernui$smoothScrollOffs = scrollOffs;
        }

        final int ix = x + 8;
        final int iy = y + 17;
        final int iu = u + 8;
        final int iv = v + 17;
        final int iwidth = 162;
        final int iheight = 90;

        // Draw the background in four parts, leaving the item area for the
        // vertically offset background below. This keeps transparent backgrounds working.
        graphics.enableScissor(-10000, -10000, 10000, iy + 1);
        graphics.blit(texture, x, y, u, v, width, height);
        graphics.disableScissor();
        graphics.enableScissor(-10000, iy + iheight - 1, 10000, 10000);
        graphics.blit(texture, x, y, u, v, width, height);
        graphics.disableScissor();
        graphics.enableScissor(-10000, iy + 1, ix, iy + iheight - 1);
        graphics.blit(texture, x, y, u, v, width, height);
        graphics.disableScissor();
        graphics.enableScissor(ix + iwidth, iy + 1, 10000, iy + iheight - 1);
        graphics.blit(texture, x, y, u, v, width, height);
        graphics.disableScissor();

        final float frameTime = Minecraft.getInstance().getTimer().getGameTimeDeltaTicks();
        modernui$smoothScrollOffs = (modernui$smoothScrollOffs - scrollOffs) *
                (float) Math.pow(0.5, frameTime) + scrollOffs;
        // Snap to the target so pausing or losing window focus cannot leave the
        // list between two rows. Otherwise the extra row below would stay visible.
        if (Math.abs(modernui$smoothScrollOffs - scrollOffs) < 1.0e-4f) {
            modernui$smoothScrollOffs = scrollOffs;
        }

        final float rowCount = modernui$calculateRowCount();
        if (rowCount > 0) {
            // Do not prefetch a row past the last page.
            if (modernui$smoothScrollOffs > 0.0f &&
                    modernui$smoothScrollOffs + 1.0f / rowCount < 1.0f &&
                    modernui$renderMouseY - y > 60) {
                modernui$rowOffset = 1;
            } else {
                modernui$rowOffset = 0;
            }
        } else {
            modernui$rowOffset = 0;
        }

        final int currRow = (int) (modernui$smoothScrollOffs * modernui$calculateRowCount());
        modernui$scrollToRow(currRow, modernui$rowOffset);

        modernui$mouseInBounds = modernui$renderMouseX >= ix && modernui$renderMouseX < ix + iwidth &&
                modernui$renderMouseY >= iy && modernui$renderMouseY < iy + iheight;

        final float yOffset = -(modernui$scrollOffsToPixels(modernui$smoothScrollOffs) % (18 * 5));

        graphics.enableScissor(ix, iy + 1, ix + iwidth, iy + iheight - 1);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0f, yOffset, 0.0f);
        graphics.blit(texture, ix, iy, iu, iv, iwidth, iheight);
        graphics.pose().translate(0.0f, 18 * 5, 0.0f);
        graphics.blit(texture, ix, iy, iu, iv, iwidth, iheight);
        graphics.pose().popPose();

        // Draw the row that is partially revealed at the top or bottom.
        graphics.pose().pushPose();
        graphics.pose().translate(0.0f, modernui$getDrawOffset(), 0.0f);
        final int fromIndex = (currRow + 5 - modernui$rowOffset * 5) * 9;
        for (int i = fromIndex; i >= 0 && i < menu.items.size() && i < fromIndex + 9; i++) {
            ItemStack item = menu.items.get(i);
            final int itemX = x + 9 + i % 9 * 18;
            final int itemY = y + 6 * 18 - modernui$rowOffset * 6 * 18;
            graphics.renderItem(item, itemX, itemY);
            graphics.renderItemDecorations(Minecraft.getInstance().font, item, itemX, itemY);
        }
        graphics.pose().popPose();

        graphics.disableScissor();
    }

    @Inject(method = "selectTab", at = @At("HEAD"))
    private void modernui$resetSmoothScroll(CreativeModeTab tab, CallbackInfo ci) {
        modernui$smoothScrollOffs = 0.0f;
        modernui$rowOffset = 0;
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void modernui$mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (!selectedTab.canScroll() || !menu.canScroll()) {
            return;
        }
        final int rowCount = modernui$calculateRowCount();
        if (rowCount <= 0) {
            return;
        }

        // Let the vanilla implementation update the target first, then replace it
        // with the pixel-based 30 px per notch value used by the mod.
        final float prevScroll = scrollOffs;
        scrollOffs = Mth.clamp(scrollOffs - (float) (scrollY / (double) rowCount), 0.0f, 1.0f);
        menu.scrollTo(scrollOffs);

        float pixels = prevScroll * rowCount * 18.0f - 30.0f * (float) scrollY;
        scrollOffs = Mth.clamp(pixels / 18.0f / rowCount, 0.0f, 1.0f);
        cir.setReturnValue(true);
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (selectedTab.canScroll() && slot.index < 45) {
            modernui$beginItemMask(graphics);
            super.renderSlot(graphics, slot);
            modernui$endItemMask(graphics);
        } else {
            super.renderSlot(graphics, slot);
        }
    }

    @Override
    public boolean modernui$isSelectedTabScrollable() {
        return selectedTab.canScroll();
    }

    @Override
    public boolean modernui$isMouseInBounds() {
        return modernui$mouseInBounds;
    }

    @Override
    public float modernui$getDrawOffset() {
        if (!selectedTab.canScroll()) {
            return 0.0f;
        }
        return -modernui$scrollOffsToPixels(modernui$smoothScrollOffs) % 18.0f + 18.0f * modernui$rowOffset;
    }

    @Override
    public void modernui$beginItemMask(GuiGraphics graphics) {
        modernui$beginItemScissor(graphics);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0f, modernui$getDrawOffset(), 0.0f);
    }

    @Override
    public void modernui$endItemMask(GuiGraphics graphics) {
        graphics.pose().popPose();
        modernui$endItemScissor(graphics);
    }

    @Override
    public void modernui$beginItemScissor(GuiGraphics graphics) {
        graphics.enableScissor(leftPos + 8, topPos + 18, leftPos + 170, topPos + 106);
    }

    @Override
    public void modernui$endItemScissor(GuiGraphics graphics) {
        graphics.disableScissor();
    }

    @Unique
    private float modernui$scrollOffsToPixels(float scrollOffs) {
        return scrollOffs * modernui$calculateRowCount() * 18.0f;
    }

    @Unique
    private void modernui$scrollToRow(int visualRow, int rowOffset) {
        final int rowCount = Math.max(modernui$calculateRowCount(), 0);
        final int topRow = Mth.clamp(visualRow, 0, rowCount);
        final int slotRow = Mth.clamp(topRow + rowOffset, 0, rowCount);
        if (rowCount > 0) {
            // Keep scrollTo observable for mods that hook it, then overwrite
            // the slots with integer row indexing below.
            menu.scrollTo((topRow + 0.5f) / rowCount);
        }
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 9; c++) {
                final Slot slot = menu.slots.get(c + r * 9);
                final int index = c + (r + slotRow) * 9;
                final ItemStack stack = index >= 0 && index < menu.items.size()
                        ? menu.items.get(index) : ItemStack.EMPTY;
                slot.container.setItem(slot.getContainerSlot(), stack);
            }
        }
    }

    @Unique
    private int modernui$calculateRowCount() {
        return Math.max(Mth.positiveCeilDiv(menu.items.size(), 9) - 5, 0);
    }
}
