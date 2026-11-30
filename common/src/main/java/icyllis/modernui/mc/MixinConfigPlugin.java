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

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class MixinConfigPlugin implements IMixinConfigPlugin {

    private boolean mDisableListSmoothScrolling;
    private boolean mDisableChatSmoothScrolling;
    private boolean mDisableCreativeSmoothScrolling;
    private boolean mDisableHotbarSmoothScrolling;
    private boolean mDisableEnhancedTextField;

    @Override
    public void onLoad(String mixinPackage) {
        if (MuiPlatform.get().isClient()) {
            mDisableListSmoothScrolling = Boolean.parseBoolean(
                    ModernUIMod.getBootstrapProperty(ModernUIMod.BOOTSTRAP_DISABLE_LIST_SMOOTH_SCROLLING)
            );
            mDisableChatSmoothScrolling = Boolean.parseBoolean(
                    ModernUIMod.getBootstrapProperty(ModernUIMod.BOOTSTRAP_DISABLE_CHAT_SMOOTH_SCROLLING)
            );
            mDisableCreativeSmoothScrolling = Boolean.parseBoolean(
                    ModernUIMod.getBootstrapProperty(ModernUIMod.BOOTSTRAP_DISABLE_CREATIVE_SMOOTH_SCROLLING)
            );
            mDisableHotbarSmoothScrolling = Boolean.parseBoolean(
                    ModernUIMod.getBootstrapProperty(ModernUIMod.BOOTSTRAP_DISABLE_HOTBAR_SMOOTH_SCROLLING)
            );
            mDisableEnhancedTextField = Boolean.parseBoolean(
                    ModernUIMod.getBootstrapProperty(ModernUIMod.BOOTSTRAP_DISABLE_ENHANCED_TEXT_FIELD)
            );
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        /*if (ModernUIForge.isOptiFineLoaded() &&
                mixinClassName.equals("icyllis.modernui.mc.forge.mixin.AccessVideoSettings")) {
            return false;
        }*/
        if (mDisableListSmoothScrolling) {
            if (mixinClassName.equals("icyllis.modernui.mc.mixin.MixinScrollPanel") ||
                    mixinClassName.equals("icyllis.modernui.mc.mixin.MixinSelectionList")) {
                return false;
            }
        }
        if (mDisableChatSmoothScrolling) {
            if (mixinClassName.equals("icyllis.modernui.mc.mixin.MixinChatComponent")) {
                return false;
            }
        }
        if (mDisableCreativeSmoothScrolling) {
            if (mixinClassName.equals("icyllis.modernui.mc.mixin.MixinCreativeModeInventoryScreen") ||
                    mixinClassName.equals("icyllis.modernui.mc.mixin.MixinItemPickerMenu") ||
                    mixinClassName.equals("icyllis.modernui.mc.mixin.MixinAbstractContainerScreen") ||
                    mixinClassName.equals("icyllis.modernui.mc.mixin.MixinSlot")) {
                return false;
            }
        }
        if (mDisableHotbarSmoothScrolling) {
            if (mixinClassName.equals("icyllis.modernui.mc.mixin.MixinGui") ||
                    mixinClassName.equals("icyllis.modernui.mc.mixin.MixinMouseHandlerHotbar")) {
                return false;
            }
        }
        if (mDisableEnhancedTextField) {
            if (mixinClassName.equals("icyllis.modernui.mc.mixin.MixinEditBox") ||
                    mixinClassName.equals("icyllis.modernui.mc.mixin.MixinStringSplitter") ||
                    mixinClassName.equals("icyllis.modernui.mc.mixin.MixinTextFieldHelper")) {
                return false;
            }
        }
        if (true/*(mLevel & ModernUIForge.BOOTSTRAP_ENABLE_DEBUG_INJECTORS) == 0*/) {
            return !mixinClassName.endsWith("DBG");
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {

    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {

    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {

    }
}
