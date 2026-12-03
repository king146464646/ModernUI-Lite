/*
 * Modern UI.
 * Copyright (C) 2025 BloCamLimb. All rights reserved.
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

package icyllis.modernui.mc.ui;

import icyllis.modernui.ModernUI;
import icyllis.modernui.R;
import icyllis.modernui.annotation.NonNull;
import icyllis.modernui.core.Context;
import icyllis.modernui.core.Core;
import icyllis.modernui.graphics.text.FontFamily;
import icyllis.modernui.mc.Config;
import icyllis.modernui.mc.ModernUIClient;
import icyllis.modernui.view.ContextMenu;
import icyllis.modernui.view.Gravity;
import icyllis.modernui.view.MenuItem;
import icyllis.modernui.view.View;
import icyllis.modernui.view.ViewGroup;
import icyllis.modernui.widget.AdapterView;
import icyllis.modernui.widget.ArrayAdapter;
import icyllis.modernui.widget.Button;
import icyllis.modernui.widget.EditText;
import icyllis.modernui.widget.LinearLayout;
import icyllis.modernui.widget.Spinner;
import icyllis.modernui.widget.TextView;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.File;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static icyllis.modernui.view.ViewGroup.LayoutParams.*;

public class PreferredFontAccordion implements
        View.OnFocusChangeListener, AdapterView.OnItemSelectedListener,
        View.OnCreateContextMenuListener, MenuItem.OnMenuItemClickListener {

    private static final int MODE_DEFAULT = 0;
    private static final int MODE_SYSTEM = 1;
    private static final int MODE_CUSTOM = 2;

    final ViewGroup mParent;
    final Runnable mOnChanged;
    final Runnable mOnFontChanged;

    LinearLayout mContent;
    EditText mInput;
    Spinner mModeSpinner;
    Spinner mSpinner;
    Button mBrowseButton;
    ArrayAdapter<FontFamilyItem> mAdapter;
    List<FontFamilyItem> mSystemFonts;

    int mMode = MODE_DEFAULT;
    boolean mUpdatingSelection;

    public PreferredFontAccordion(ViewGroup parent, Runnable onChanged, Runnable onFontChanged) {
        mParent = parent;
        mOnChanged = onChanged;
        mOnFontChanged = onFontChanged;
    }

    public void open() {
        if (mContent == null) {
            addContent();
        }
    }

    public ViewGroup getContent() {
        open();
        return mContent;
    }

    private void addContent() {
        var context = mParent.getContext();
        mContent = new LinearLayout(context);
        mContent.setOrientation(LinearLayout.VERTICAL);
        {
            var layout = createRowLayout(context, "modernui.center.font.chooseFont");
            layout.setOnCreateContextMenuListener(this);

            var modeSpinner = mModeSpinner = new Spinner(context);
            modeSpinner.setMinimumWidth(modeSpinner.dp(90));
            modeSpinner.setAdapter(new ArrayAdapter<>(context, new String[]{
                    I18n.get("modernui.center.font.mode.default"),
                    I18n.get("modernui.center.font.mode.system"),
                    I18n.get("modernui.center.font.mode.custom")
            }));
            modeSpinner.setOnItemSelectedListener(this);

            var params = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
            params.gravity = Gravity.CENTER_VERTICAL;
            params.setMargins(0, 0, modeSpinner.dp(6), 0);
            layout.addView(modeSpinner, params);

            var spinner = mSpinner = new Spinner(context);
            spinner.setMinimumWidth(spinner.dp(180));
            spinner.setOnItemSelectedListener(this);

            params = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
            params.gravity = Gravity.CENTER_VERTICAL;
            layout.addView(spinner, params);

            var button = mBrowseButton = new Button(context, null, R.attr.buttonOutlinedStyle);
            button.setText(I18n.get("gui.modernui.browseFiles"));
            button.setTextSize(14);
            button.setVisibility(View.GONE);
            button.setOnClickListener(this::openFontFile);

            params = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
            params.gravity = Gravity.CENTER_VERTICAL;
            layout.addView(button, params);

            mContent.addView(layout);
        }
        {
            var layout = createRowLayout(context, "gui.modernui.configValue");
            layout.setOnCreateContextMenuListener(this);
            var input = mInput = new EditText(context, null, R.attr.editTextOutlinedStyle);
            input.setText(toDisplayValue(Config.CLIENT.mFirstFontFamily.get()));
            input.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);
            input.setMinimumWidth(input.dp(100));
            input.setOnFocusChangeListener(this);
            input.setSingleLine();

            var params = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
            params.gravity = Gravity.CENTER_VERTICAL;
            layout.addView(input, params);
            mContent.addView(layout);
        }

        mMode = detectMode();
        mUpdatingSelection = true;
        mModeSpinner.setSelection(mMode, false);
        mUpdatingSelection = false;
        updateFontSpinner();

        CompletableFuture.supplyAsync(() -> FontFamily.getSystemFontMap()
                        .values()
                        .stream()
                        .filter(family -> !ModernUIClient.VANILLA_FONT_FAMILY.equals(family.getFamilyName()))
                        .map(family -> new FontFamilyItem(family.getFamilyName(),
                                family.getFamilyName(ModernUI.getSelectedLocale())))
                        .sorted()
                        .collect(Collectors.toList()))
                .thenAcceptAsync(values -> {
                    mSystemFonts = values;
                    if (mMode == MODE_SYSTEM) {
                        updateFontSpinner();
                        applyModeValue();
                    }
                }, Core.getUiThreadExecutor());

        var params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.setMargins(0, mContent.dp(6), 0, 0);
        mParent.addView(mContent, params);
    }

    private static LinearLayout createRowLayout(Context context, String name) {
        var layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setHorizontalGravity(Gravity.START);

        final int dp6 = layout.dp(6);
        {
            var title = new TextView(context);
            title.setText(I18n.get(name));
            title.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            title.setTextSize(14);

            var params = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, 1);
            params.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
            layout.addView(title, params);
        }

        var params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.gravity = Gravity.CENTER;
        params.setMargins(dp6, 0, dp6, 0);
        layout.setLayoutParams(params);

        layout.setMinimumHeight(layout.dp(44));

        return layout;
    }

    @Override
    public void onFocusChange(View v, boolean hasFocus) {
        if (v == mInput) {
            if (!hasFocus) {
                EditText input = (EditText) v;
                String newValue = toConfigValue(input.getText().toString());
                if (!isValidFontValue(newValue)) {
                    input.setText(toDisplayValue(Config.CLIENT.mFirstFontFamily.get()));
                    return;
                }
                if (applyNewValue(input.getContext(), newValue, mOnFontChanged)) {
                    refreshMode();
                }
            }
        }
    }

    @Override
    public void onItemSelected(@NonNull AdapterView<?> parent, View view, int position, long id) {
        if (mUpdatingSelection) {
            return;
        }
        if (parent == mModeSpinner) {
            if (position == mMode) {
                return;
            }
            if (position == MODE_CUSTOM) {
                mUpdatingSelection = true;
                mModeSpinner.setSelection(mMode, false);
                mUpdatingSelection = false;
                openFontFile(mModeSpinner);
                return;
            }
            mMode = position;
            updateFontSpinner();
            applyModeValue();
        } else if (parent == mSpinner && mMode == MODE_SYSTEM && mAdapter != null &&
                position >= 0 && position < mAdapter.getCount()) {
            String newValue = mAdapter.getItem(position).rootName;
            if (applyNewValue(mSpinner.getContext(), newValue, mOnFontChanged)) {
                mInput.setText(toDisplayValue(newValue));
            }
        }
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        boolean canReset = !Objects.equals(Config.CLIENT.mFirstFontFamily.get(),
                Config.CLIENT.mFirstFontFamily.getDefault());
        PreferencesFragment.addResetToDefaultMenuItem(menu)
                .setEnabled(canReset)
                .setOnMenuItemClickListener(this);
    }

    @Override
    public boolean onMenuItemClick(MenuItem item) {
        if (item.getItemId() == PreferencesFragment.ID_RESET_TO_DEFAULT) {
            String newValue = Config.CLIENT.mFirstFontFamily.getDefault();
            if (applyNewValue(mInput.getContext(), newValue, mOnFontChanged)) {
                mInput.setText(toDisplayValue(newValue));
                refreshMode();
            }
            return true;
        }
        return false;
    }

    private void refreshMode() {
        if (mModeSpinner == null) {
            return;
        }
        mMode = detectMode();
        mUpdatingSelection = true;
        mModeSpinner.setSelection(mMode, false);
        mUpdatingSelection = false;
        updateFontSpinner();
    }

    private void updateFontSpinner() {
        if (mSpinner == null) {
            return;
        }
        final Context context = mSpinner.getContext();
        final String value = Config.CLIENT.mFirstFontFamily.get();
        final boolean custom = mMode == MODE_CUSTOM;
        mSpinner.setVisibility(custom ? View.GONE : View.VISIBLE);
        mBrowseButton.setVisibility(custom ? View.VISIBLE : View.GONE);
        mUpdatingSelection = true;
        switch (mMode) {
            case MODE_DEFAULT -> {
                mAdapter = null;
                mSpinner.setAdapter(new ArrayAdapter<>(context, List.of(
                        new FontFamilyItem(ModernUIClient.VANILLA_FONT_FAMILY,
                                I18n.get("modernui.center.font.defaultFont")))));
                mSpinner.setSelection(0, false);
                setFontSpinnerEnabled(false);
            }
            case MODE_SYSTEM -> {
                if (mSystemFonts == null || mSystemFonts.isEmpty()) {
                    mAdapter = null;
                    mSpinner.setAdapter(new ArrayAdapter<>(context, List.of(
                            new FontFamilyItem(value, value))));
                    mSpinner.setSelection(0, false);
                    setFontSpinnerEnabled(false);
                } else {
                    mAdapter = new ArrayAdapter<>(context, mSystemFonts);
                    mSpinner.setAdapter(mAdapter);
                    int index = findSystemFontIndex(value);
                    mSpinner.setSelection(index < 0 ? 0 : index, false);
                    setFontSpinnerEnabled(true);
                }
            }
            case MODE_CUSTOM -> mAdapter = null;
        }
        mUpdatingSelection = false;
    }

    private void applyModeValue() {
        switch (mMode) {
            case MODE_DEFAULT -> {
                String value = Config.CLIENT.mFirstFontFamily.getDefault();
                if (applyNewValue(mInput.getContext(), value, mOnFontChanged)) {
                    mInput.setText(toDisplayValue(value));
                }
            }
            case MODE_SYSTEM -> {
                if (mSystemFonts == null || mSystemFonts.isEmpty()) {
                    return;
                }
                int index = findSystemFontIndex(Config.CLIENT.mFirstFontFamily.get());
                if (index < 0) {
                    index = 0;
                }
                String value = mSystemFonts.get(index).rootName;
                if (applyNewValue(mInput.getContext(), value, mOnFontChanged)) {
                    mInput.setText(toDisplayValue(value));
                }
            }
        }
    }

    private void setFontSpinnerEnabled(boolean enabled) {
        ThemeControl.setViewAndChildrenEnabled(mSpinner, enabled);
    }

    private int findSystemFontIndex(String value) {
        if (mSystemFonts == null) {
            return -1;
        }
        for (int i = 0; i < mSystemFonts.size(); i++) {
            if (mSystemFonts.get(i).rootName.equalsIgnoreCase(value)) {
                return i;
            }
        }
        FontFamily family = FontFamily.getSystemFontWithAlias(value);
        if (family != null) {
            String familyName = family.getFamilyName();
            for (int i = 0; i < mSystemFonts.size(); i++) {
                if (mSystemFonts.get(i).rootName.equalsIgnoreCase(familyName)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void openFontFile(View anchor) {
        CompletableFuture.runAsync(() -> {
            String path;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(4);
                stack.nUTF8("*.ttf", true);
                filters.put(stack.getPointerAddress());
                stack.nUTF8("*.otf", true);
                filters.put(stack.getPointerAddress());
                stack.nUTF8("*.ttc", true);
                filters.put(stack.getPointerAddress());
                stack.nUTF8("*.otc", true);
                filters.put(stack.getPointerAddress());
                filters.rewind();
                path = TinyFileDialogs.tinyfd_openFileDialog(null, null,
                        filters, "TrueType/OpenType Fonts (*.ttf;*.otf;*.ttc;*.otc)", false);
            }
            if (path != null) {
                anchor.post(() -> {
                    applyNewValue(anchor.getContext(), path, mOnFontChanged);
                    mInput.setText(toDisplayValue(path));
                    mMode = MODE_CUSTOM;
                    mUpdatingSelection = true;
                    mModeSpinner.setSelection(MODE_CUSTOM, false);
                    mUpdatingSelection = false;
                    updateFontSpinner();
                });
            }
        });
    }

    private static int detectMode() {
        String value = Config.CLIENT.mFirstFontFamily.get();
        if (value == null || value.isEmpty() || ModernUIClient.VANILLA_FONT_FAMILY.equals(value)) {
            return MODE_DEFAULT;
        }
        if (isSystemFont(value)) {
            return MODE_SYSTEM;
        }
        return MODE_CUSTOM;
    }

    private static boolean isSystemFont(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        if (FontFamily.getSystemFontWithAlias(value) != null) {
            return true;
        }
        for (FontFamily family : FontFamily.getSystemFontMap().values()) {
            if (family.getFamilyName().equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isValidFontValue(String value) {
        if (value.isEmpty()) {
            return false;
        }
        if (ModernUIClient.VANILLA_FONT_FAMILY.equals(value)) {
            return true;
        }
        File file = new File(value.replaceAll("\\\\", "/"));
        if (file.isFile()) {
            return true;
        }
        return isSystemFont(value);
    }

    private static String toDisplayValue(String configValue) {
        if (ModernUIClient.VANILLA_FONT_FAMILY.equals(configValue)) {
            return I18n.get("modernui.center.font.defaultFont");
        }
        return configValue;
    }

    private static String toConfigValue(String text) {
        String stripped = text.strip();
        if (stripped.isEmpty()) {
            return "";
        }
        if (stripped.equals(ModernUIClient.VANILLA_FONT_FAMILY) ||
                stripped.equals(I18n.get("modernui.center.font.defaultFont"))) {
            return ModernUIClient.VANILLA_FONT_FAMILY;
        }
        return stripped;
    }

    private boolean applyNewValue(Context context, @NonNull String newValue,
                                  Runnable onFontChanged) {
        if (!newValue.equals(Config.CLIENT.mFirstFontFamily.get())) {
            Config.CLIENT.mFirstFontFamily.set(newValue);
            mOnChanged.run();
            PreferencesFragment.reloadDefaultTypeface(context, onFontChanged);
            return true;
        }
        return false;
    }

    public record FontFamilyItem(String rootName, String localeName)
            implements Comparable<FontFamilyItem> {

        @Override
        public String toString() {
            return localeName;
        }

        @Override
        public int compareTo(@NonNull FontFamilyItem o) {
            return localeName.compareTo(o.localeName);
        }
    }
}
