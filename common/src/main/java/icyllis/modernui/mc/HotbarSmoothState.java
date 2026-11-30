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

/**
 * Shared state for the smooth hotbar selector.
 * <p>
 * The selector position is stored as pixels to the right of the hotbar start.
 * When the selection wraps around the first or last slot, {@link #sRollover}
 * is adjusted so the selector takes the short path across the hotbar edge
 * instead of sliding across all nine slots.
 */
public final class HotbarSmoothState {

    public static final int SLOT_WIDTH = 20;
    public static final int SLOT_COUNT = 9;
    public static final int ROLLOVER_SPACE = 4;

    private static final float SMOOTHNESS = 0.2f;

    private static float sSmoothPos = Float.NaN;
    private static int sRollover = 0;
    private static int sLastSelected = -1;

    private HotbarSmoothState() {
    }

    /**
     * Called after the vanilla scroll handler has changed the selected slot.
     * Only a wrap caused by scrolling gets the short rollover path.
     */
    public static void onScroll(int oldSelected, int newSelected, double yOffset) {
        if (yOffset > 0) {
            // Scrolling left: 0 -> 8 wraps to the previous lap.
            if (newSelected > oldSelected) {
                sRollover++;
            }
        } else if (yOffset < 0) {
            // Scrolling right: 8 -> 0 wraps to the next lap.
            if (newSelected < oldSelected) {
                sRollover--;
            }
        }
    }

    /**
     * Advances the selector animation and returns its current position.
     */
    public static float update(int selected, float frameTime) {
        final int target = (selected - sRollover * SLOT_COUNT) * SLOT_WIDTH
                - sRollover * ROLLOVER_SPACE;

        if (Float.isNaN(sSmoothPos) || sLastSelected < 0) {
            sSmoothPos = target;
        } else {
            sSmoothPos = (sSmoothPos - target) * (float) Math.pow(SMOOTHNESS, frameTime) + target;
            if (Math.abs(sSmoothPos - target) < 0.01f) {
                sSmoothPos = target;
            }
        }

        final int lap = SLOT_COUNT * SLOT_WIDTH + ROLLOVER_SPACE;
        if (sSmoothPos < 0) {
            sSmoothPos += lap;
            sRollover--;
        } else if (sSmoothPos > ROLLOVER_SPACE * 2 + SLOT_WIDTH * SLOT_COUNT) {
            sSmoothPos -= lap;
            sRollover++;
        }

        sLastSelected = selected;
        return sSmoothPos;
    }

    public static void reset() {
        sSmoothPos = Float.NaN;
        sRollover = 0;
        sLastSelected = -1;
    }
}
