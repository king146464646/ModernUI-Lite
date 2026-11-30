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
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Detects hotbar slot wraps caused by the mouse wheel, so the selector can
 * take the short path across the hotbar edge instead of sliding over all slots.
 */
@Mixin(MouseHandler.class)
public abstract class MixinMouseHandlerHotbar {

    @Unique
    private int modernui$hotbarOldSelected = -1;

    @Inject(method = "onScroll", at = @At("HEAD"))
    private void modernui$captureHotbarSelection(long window, double xOffset, double yOffset,
                                                 CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        this.modernui$hotbarOldSelected = minecraft.player != null
                ? minecraft.player.getInventory().selected
                : -1;
    }

    @Inject(method = "onScroll", at = @At("RETURN"))
    private void modernui$applyHotbarRollover(long window, double xOffset, double yOffset,
                                              CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        final int oldSelected = this.modernui$hotbarOldSelected;
        this.modernui$hotbarOldSelected = -1;
        if (minecraft.player == null || oldSelected < 0) {
            return;
        }

        final int newSelected = minecraft.player.getInventory().selected;
        if (newSelected != oldSelected) {
            HotbarSmoothState.onScroll(oldSelected, newSelected, yOffset);
        }
    }
}
