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

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Uses the row below the fractional scroll position, matching the Smooth Scrolling mod.
 */
@Mixin(ItemPickerMenu.class)
public abstract class MixinItemPickerMenu {

    @Shadow
    protected abstract int calculateRowCount();

    @Inject(method = "getRowIndexForScroll", at = @At("HEAD"), cancellable = true)
    private void modernui$getRowIndexForScroll(float scrollOffs, CallbackInfoReturnable<Integer> cir) {
        final int rowCount = calculateRowCount();
        final float value = scrollOffs * (float) rowCount;
        // floor instead of round
        int row = Math.max((int) ((double) value), 0);
        // The smooth offset can go slightly past 1 when the extra row is
        // prefetched. Clamp it so the last page never starts below the list.
        cir.setReturnValue(Math.min(row, Math.max(rowCount, 0)));
    }

    @Inject(method = "getScrollForRowIndex", at = @At("HEAD"), cancellable = true)
    private void modernui$getScrollForRowIndex(int row, CallbackInfoReturnable<Float> cir) {
        if (calculateRowCount() <= 0) {
            cir.setReturnValue(0.0f);
        }
    }
}
