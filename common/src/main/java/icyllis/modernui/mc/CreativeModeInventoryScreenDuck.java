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

package icyllis.modernui.mc;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Duck interface for the creative mode item list smooth scrolling.
 */
public interface CreativeModeInventoryScreenDuck {

    boolean modernui$isSelectedTabScrollable();

    boolean modernui$isMouseInBounds();

    float modernui$getDrawOffset();

    void modernui$beginItemMask(GuiGraphics graphics);

    void modernui$endItemMask(GuiGraphics graphics);

    void modernui$beginItemScissor(GuiGraphics graphics);

    void modernui$endItemScissor(GuiGraphics graphics);
}
