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

import icyllis.modernui.mc.HotbarSmoothState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Smoothly moves the hotbar selection frame when the selected slot changes.
 * The items themselves stay in place, matching the default mode of the
 * Smooth Scrolling mod for Minecraft 26.3.
 * <p>
 * When the selection wraps around the first or last slot, the frame is drawn
 * twice and clipped to the hotbar so it leaves one side and enters the other.
 */
@Mixin(Gui.class)
public abstract class MixinGui {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Redirect(method = "renderItemHotbar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void modernui$renderSmoothHotbarSelection(GuiGraphics graphics, ResourceLocation sprite,
                                                      int x, int y, int width, int height) {
        if (width != 24 || height != 23) {
            graphics.blitSprite(sprite, x, y, width, height);
            return;
        }

        Player player = this.minecraft.player;
        if (player == null) {
            HotbarSmoothState.reset();
            graphics.blitSprite(sprite, x, y, width, height);
            return;
        }

        final int selected = player.getInventory().selected;
        final float smoothPos = HotbarSmoothState.update(selected,
                this.minecraft.getTimer().getGameTimeDeltaTicks());
        final int roundedPos = Math.round(smoothPos);
        // x is the vanilla selector position: hotbarStart - 1 + selected * 20.
        final int hotbarStart = x - selected * HotbarSmoothState.SLOT_WIDTH;
        final boolean wrapped = roundedPos > HotbarSmoothState.SLOT_WIDTH * 8;

        if (wrapped) {
            graphics.enableScissor(graphics.guiWidth() / 2 - 92, y,
                    graphics.guiWidth() / 2 + 92, y + height + 1);
            graphics.blitSprite(sprite,
                    hotbarStart + roundedPos
                            - (HotbarSmoothState.SLOT_COUNT * HotbarSmoothState.SLOT_WIDTH
                            + HotbarSmoothState.ROLLOVER_SPACE),
                    y, width, height);
        }

        graphics.blitSprite(sprite, hotbarStart + roundedPos, y, width, height);

        if (wrapped) {
            graphics.disableScissor();
        }
    }
}
