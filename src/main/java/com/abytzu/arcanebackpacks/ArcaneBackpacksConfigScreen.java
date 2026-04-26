package com.abytzu.arcanebackpacks;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.*;

/**
 * Tabbed config screen with Backpack and Preview tabs.
 * Style inspired by ShulkerBoxTooltip.
 * @author Abytzu
 */
public class ArcaneBackpacksConfigScreen extends Screen {

    private static final int MIN_ROWS = 1, MAX_ROWS = 9;
    private static final int MIN_COLS = 1, MAX_COLS = 13;
    private static final BackpackType[] ORDER = {
        BackpackType.BASIC, BackpackType.IRON, BackpackType.COPPER,
        BackpackType.GOLD, BackpackType.SILVER, BackpackType.DIAMOND, BackpackType.OBSIDIAN
    };

    // Tab indices
    private static final int TAB_BACKPACK = 0;
    private static final int TAB_PREVIEW  = 1;
    private int activeTab = TAB_BACKPACK;

    private final Screen parent;

    // Tab buttons
    private ButtonWidget tabBackpack, tabPreview;

    // Backpack tab widgets
    private CheckboxWidget allowBagInBag, keepOnDeath, canBurn;
    private final Map<BackpackType, Row> rows = new EnumMap<>(BackpackType.class);

    // Preview tab widgets
    private CheckboxWidget previewEnabled, previewAlwaysOn, previewCompact;
    private TextFieldWidget previewRowSizeField;

    // Per-tab widget lists for visibility toggling
    private final java.util.List<net.minecraft.client.gui.Drawable> backpackTabWidgets = new java.util.ArrayList<>();
    private final java.util.List<net.minecraft.client.gui.Drawable> previewTabWidgets  = new java.util.ArrayList<>();

    // Shared
    private ButtonWidget doneButton;

    // Panel layout
    private int px, py, pw, ph; // panel x/y/w/h
    private int tTop, tRight, tBottom, iconX, nameX, enX, r1X, r2X, r3X;

    public ArcaneBackpacksConfigScreen(Screen parent) {
        super(Text.translatable("arcanebackpacks.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        rows.clear();

        int cx = this.width / 2;
        pw = 520; ph = this.height - 60;
        px = cx - pw / 2;
        py = 30;

        // ── Tab buttons ──────────────────────────────────────────────────
        int tabW = 100, tabH = 20;
        tabBackpack = ButtonWidget.builder(
            Text.translatable("arcanebackpacks.config.tab.backpack"), b -> switchTab(TAB_BACKPACK))
            .dimensions(px, py - tabH, tabW, tabH).build();
        tabPreview = ButtonWidget.builder(
            Text.translatable("arcanebackpacks.config.tab.preview"), b -> switchTab(TAB_PREVIEW))
            .dimensions(px + tabW + 2, py - tabH, tabW, tabH).build();
        addDrawableChild(tabBackpack);
        addDrawableChild(tabPreview);

        // ── Done button ───────────────────────────────────────────────────
        doneButton = ButtonWidget.builder(Text.translatable("gui.done"), b -> save())
            .dimensions(cx - 55, py + ph + 4, 110, 20).build();
        addDrawableChild(doneButton);

        buildBackpackTab();
        buildPreviewTab();
        updateTabVisibility();
    }

    // ── Tab: Backpack ─────────────────────────────────────────────────────
    private void buildBackpackTab() {
        int left = px + 8;
        int y = py + 10;

        // Global settings section
        addDrawableChild(sectionLabel(left, y, "arcanebackpacks.config.section.general", TAB_BACKPACK)); y += 18;
        allowBagInBag = cbTab(left + 4, y, "arcanebackpacks.config.allow_bag_in_bag",
            ArcaneBackpacksConfig.get().allowBagInBag, TAB_BACKPACK); y += 20;
        keepOnDeath   = cbTab(left + 4, y, "arcanebackpacks.config.keep_on_death",
            ArcaneBackpacksConfig.get().keepBackpacksOnDeath, TAB_BACKPACK); y += 20;
        canBurn       = cbTab(left + 4, y, "arcanebackpacks.config.can_burn",
            ArcaneBackpacksConfig.get().canBackpacksBurn, TAB_BACKPACK); y += 24;

        // Tier table section
        addDrawableChild(sectionLabel(left, y, "arcanebackpacks.config.section.tiers", TAB_BACKPACK)); y += 18;

        iconX = left + 4;
        nameX = left + 26;
        enX   = left + 192;
        r1X   = left + 248;
        r2X   = r1X + 52;
        r3X   = r2X + 52;
        tRight = r3X + 52;
        tTop = y;

        int hY = y + 1;
        addDrawableChild(tabLbl(nameX, hY, 60, "arcanebackpacks.config.column.tier",    TAB_BACKPACK));
        addDrawableChild(tabLbl(enX,   hY, 40, "arcanebackpacks.config.column.enable",  TAB_BACKPACK));
        addDrawableChild(tabLbl(r1X,   hY, 46, "arcanebackpacks.config.column.rows",    TAB_BACKPACK));
        addDrawableChild(tabLbl(r2X,   hY, 46, "arcanebackpacks.config.column.columns", TAB_BACKPACK));
        addDrawableChild(tabLbl(r3X,   hY, 46, "arcanebackpacks.config.upgrade_slots",  TAB_BACKPACK));
        y += 20;

        for (BackpackType t : ORDER) {
            int ry = y;
            CheckboxWidget en = CheckboxWidget.builder(Text.empty(), this.textRenderer)
                .pos(enX + 3, ry + 2).checked(enabled(t)).build();
            addDrawableChild(en);
            addDrawableChild(tabLbl(nameX, ry + 1, 130, tierKey(t), TAB_BACKPACK));
            TextFieldWidget f1 = tfTab(r1X, ry, rows(t), 2, TAB_BACKPACK);
            TextFieldWidget f2 = tfTab(r2X, ry, cols(t), 2, TAB_BACKPACK);
            TextFieldWidget f3 = tfTab(r3X, ry, ArcaneBackpacksConfig.getUpgradeSlots(t), 2, TAB_BACKPACK);
            rows.put(t, new Row(en, f1, f2, f3, ry));
            y += 20;
        }
        tBottom = y + 2;
    }

    // ── Tab: Preview ──────────────────────────────────────────────────────
    private void buildPreviewTab() {
        int left = px + 8;
        int y = py + 10;

        addDrawableChild(sectionLabel(left, y, "arcanebackpacks.config.section.preview", TAB_PREVIEW)); y += 18;

        previewEnabled  = cbTab(left + 4, y, "arcanebackpacks.config.preview_enabled",
            ArcaneBackpacksConfig.get().previewEnabled,   TAB_PREVIEW); y += 22;
        previewAlwaysOn = cbTab(left + 4, y, "arcanebackpacks.config.preview_always_on",
            ArcaneBackpacksConfig.get().previewAlwaysOn,  TAB_PREVIEW); y += 22;
        previewCompact  = cbTab(left + 4, y, "arcanebackpacks.config.preview_compact",
            ArcaneBackpacksConfig.get().previewCompact,   TAB_PREVIEW); y += 26;

        // Max row size
        addDrawableChild(tabLbl(left + 4, y + 2, 170, "arcanebackpacks.config.preview_row_size", TAB_PREVIEW));
        previewRowSizeField = new TextFieldWidget(this.textRenderer, left + 180, y, 40, 20, Text.empty());
        previewRowSizeField.setMaxLength(2);
        previewRowSizeField.setText(String.valueOf(ArcaneBackpacksConfig.get().previewMaxRowSize));
        previewRowSizeField.visible = (activeTab == TAB_PREVIEW);
        addSelectableChild(previewRowSizeField);
        addDrawableChild(previewRowSizeField);
        previewTabWidgets.add(previewRowSizeField);
    }

    // ── Widget helpers ────────────────────────────────────────────────────

    /** Section header label (bright white, left-aligned). */
    private ButtonWidget sectionLabel(int x, int y, String key, int tab) {
        ButtonWidget b = ButtonWidget.builder(
            Text.translatable(key).formatted(Formatting.WHITE, Formatting.BOLD), w -> {})
            .dimensions(x, y, 300, 14).build();
        b.active = false;
        b.visible = (activeTab == tab);
        if (tab == TAB_BACKPACK) backpackTabWidgets.add(b);
        else previewTabWidgets.add(b);
        return b;
    }

    /** Yellow label for a specific tab. */
    private ButtonWidget tabLbl(int x, int y, int w, String key, int tab) {
        ButtonWidget b = ButtonWidget.builder(
            Text.translatable(key).formatted(Formatting.YELLOW), w2 -> {})
            .dimensions(x, y, w, 16).build();
        b.active = false;
        b.visible = (activeTab == tab);
        if (tab == TAB_BACKPACK) backpackTabWidgets.add(b);
        else previewTabWidgets.add(b);
        return b;
    }

    /** Checkbox for a specific tab. */
    private CheckboxWidget cbTab(int x, int y, String key, boolean v, int tab) {
        CheckboxWidget w = CheckboxWidget.builder(Text.translatable(key), this.textRenderer)
            .pos(x, y).checked(v).build();
        w.visible = (activeTab == tab);
        addDrawableChild(w);
        if (tab == TAB_BACKPACK) backpackTabWidgets.add(w);
        else previewTabWidgets.add(w);
        return w;
    }

    /** Text field for a specific tab. */
    private TextFieldWidget tfTab(int x, int y, int val, int len, int tab) {
        TextFieldWidget f = new TextFieldWidget(this.textRenderer, x + 3, y + 3, 42, 16, Text.empty());
        f.setMaxLength(len);
        f.setText(Integer.toString(val));
        f.visible = (activeTab == tab);
        addSelectableChild(f);
        if (tab == TAB_BACKPACK) backpackTabWidgets.add(f);
        else previewTabWidgets.add(f);
        return f;
    }

    // ── Tab switching ─────────────────────────────────────────────────────
    private void switchTab(int tab) {
        activeTab = tab;
        updateTabVisibility();
    }

    private void updateTabVisibility() {
        // Highlight active tab
        tabBackpack.active = (activeTab != TAB_BACKPACK);
        tabPreview.active  = (activeTab != TAB_PREVIEW);

        boolean bp = (activeTab == TAB_BACKPACK);
        boolean pv = (activeTab == TAB_PREVIEW);
        for (var w : backpackTabWidgets) {
            if (w instanceof net.minecraft.client.gui.widget.ClickableWidget cw) cw.visible = bp;
        }
        for (var w : previewTabWidgets) {
            if (w instanceof net.minecraft.client.gui.widget.ClickableWidget cw) cw.visible = pv;
        }
        // Also toggle tier table checkboxes (added separately)
        for (Row r : rows.values()) { r.en.visible = bp; }
    }

    // ── Save ──────────────────────────────────────────────────────────────
    private void save() {
        ArcaneBackpacksConfig c = ArcaneBackpacksConfig.get();
        c.allowBagInBag        = allowBagInBag.isChecked();
        c.keepBackpacksOnDeath  = keepOnDeath.isChecked();
        c.canBackpacksBurn      = canBurn.isChecked();
        c.previewEnabled        = previewEnabled.isChecked();
        c.previewAlwaysOn       = previewAlwaysOn.isChecked();
        c.previewCompact        = previewCompact.isChecked();
        c.previewMaxRowSize     = clamp(previewRowSizeField.getText(), 1, 9, c.previewMaxRowSize);
        for (var e : rows.entrySet()) {
            BackpackType t = e.getKey(); Row r = e.getValue();
            setEnabled(t,  r.en.isChecked());
            setRows(t,     clamp(r.f1.getText(), MIN_ROWS, MAX_ROWS, rows(t)));
            setCols(t,     clamp(r.f2.getText(), MIN_COLS, MAX_COLS, cols(t)));
            setUpgSlots(t, clamp(r.f3.getText(), 0, 7, ArcaneBackpacksConfig.getUpgradeSlots(t)));
        }
        ArcaneBackpacksConfig.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    // ── Render ────────────────────────────────────────────────────────────
    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        // Panel background
        g.fill(px, py, px + pw, py + ph, 0xF0101018);
        // Panel border
        g.fill(px,          py,          px + pw, py + 1,      0xFF4455BB);
        g.fill(px,          py + ph - 1, px + pw, py + ph,     0xFF4455BB);
        g.fill(px,          py,          px + 1,  py + ph,     0xFF4455BB);
        g.fill(px + pw - 1, py,          px + pw, py + ph,     0xFF4455BB);

        // Title bar
        g.fill(px, py, px + pw, py + 18, 0xFF1A1A3A);
        g.fill(px, py + 17, px + pw, py + 18, 0xFF4455BB);

        if (activeTab == TAB_BACKPACK) {
            // Tier table background
            if (tTop > 0) {
                g.fill(px + 8, tTop, tRight, tBottom, 0xFF0C0C1C);
                g.fill(px + 8, tTop, tRight, tTop + 20, 0xFF181832);
                g.fill(px + 8, tTop + 19, tRight, tTop + 20, 0xFF4455CC);
                for (BackpackType t : ORDER) {
                    Row r = rows.get(t);
                    if (r == null) continue;
                    g.fill(px + 9, r.y, tRight - 1, r.y + 20, 0xFF0F0F1E);
                    g.fill(px + 9, r.y, px + 11, r.y + 20, 0xFF000000 | tint(t));
                    g.drawItem(new ItemStack(t.getItem()), iconX, r.y + 2);
                }
            }
            // Re-render text fields on top
            for (Row r : rows.values()) {
                if (!r.f1.visible) continue;
                r.f1.render(g, mx, my, delta);
                r.f2.render(g, mx, my, delta);
                r.f3.render(g, mx, my, delta);
            }
        }

        if (activeTab == TAB_PREVIEW && previewRowSizeField != null && previewRowSizeField.visible) {
            previewRowSizeField.render(g, mx, my, delta);
        }

        super.render(g, mx, my, delta);

        // Tooltip on tier icons
        List<Text> tip = new ArrayList<>();
        if (activeTab == TAB_BACKPACK) {
            for (BackpackType t : ORDER) {
                Row r = rows.get(t);
                if (r == null || !r.f1.visible) continue;
                if (in(mx, my, iconX, r.y + 2, 16, 16)) {
                    tip.add(Text.translatable(tierKey(t)).formatted(Formatting.WHITE));
                    tip.add(Text.translatable("arcanebackpacks.config.tooltip.current_size", rows(t), cols(t)));
                    break;
                }
            }
        }
        if (!tip.isEmpty()) g.drawTooltip(this.textRenderer, tip, mx, my);
    }

    @Override public boolean shouldCloseOnEsc() { return true; }

    // ── Helpers ───────────────────────────────────────────────────────────
    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x+w && my >= y && my < y+h;
    }
    private static int clamp(String s, int lo, int hi, int fb) {
        try { return Math.max(lo, Math.min(hi, Integer.parseInt(s.trim()))); }
        catch (Exception e) { return Math.max(lo, Math.min(hi, fb)); }
    }

    private static boolean enabled(BackpackType t){ArcaneBackpacksConfig c=ArcaneBackpacksConfig.get();
        return switch(t){case BASIC->c.basicEnable;case IRON->c.ironEnable;case COPPER->c.copperEnable;
            case GOLD->c.goldEnable;case SILVER->c.silverEnable;case DIAMOND->c.diamondEnable;default->c.obsidianEnable;};}
    private static int rows(BackpackType t){ArcaneBackpacksConfig c=ArcaneBackpacksConfig.get();
        return switch(t){case BASIC->c.basicRows;case IRON->c.ironRows;case COPPER->c.copperRows;
            case GOLD->c.goldRows;case SILVER->c.silverRows;case DIAMOND->c.diamondRows;default->c.obsidianRows;};}
    private static int cols(BackpackType t){ArcaneBackpacksConfig c=ArcaneBackpacksConfig.get();
        return switch(t){case BASIC->c.basicColumns;case IRON->c.ironColumns;case COPPER->c.copperColumns;
            case GOLD->c.goldColumns;case SILVER->c.silverColumns;case DIAMOND->c.diamondColumns;default->c.obsidianColumns;};}
    private static void setEnabled(BackpackType t,boolean v){ArcaneBackpacksConfig c=ArcaneBackpacksConfig.get();
        switch(t){case BASIC->c.basicEnable=v;case IRON->c.ironEnable=v;case COPPER->c.copperEnable=v;
            case GOLD->c.goldEnable=v;case SILVER->c.silverEnable=v;case DIAMOND->c.diamondEnable=v;default->c.obsidianEnable=v;}}
    private static void setRows(BackpackType t,int v){ArcaneBackpacksConfig c=ArcaneBackpacksConfig.get();
        switch(t){case BASIC->c.basicRows=v;case IRON->c.ironRows=v;case COPPER->c.copperRows=v;
            case GOLD->c.goldRows=v;case SILVER->c.silverRows=v;case DIAMOND->c.diamondRows=v;default->c.obsidianRows=v;}}
    private static void setCols(BackpackType t,int v){ArcaneBackpacksConfig c=ArcaneBackpacksConfig.get();
        switch(t){case BASIC->c.basicColumns=v;case IRON->c.ironColumns=v;case COPPER->c.copperColumns=v;
            case GOLD->c.goldColumns=v;case SILVER->c.silverColumns=v;case DIAMOND->c.diamondColumns=v;default->c.obsidianColumns=v;}}
    private static void setUpgSlots(BackpackType t,int v){ArcaneBackpacksConfig c=ArcaneBackpacksConfig.get();
        switch(t){case BASIC->c.basicUpgradeSlots=v;case IRON->c.ironUpgradeSlots=v;case COPPER->c.copperUpgradeSlots=v;
            case GOLD->c.goldUpgradeSlots=v;case SILVER->c.silverUpgradeSlots=v;case DIAMOND->c.diamondUpgradeSlots=v;default->c.obsidianUpgradeSlots=v;}}
    private static String tierKey(BackpackType t){return switch(t){
        case BASIC->"arcanebackpacks.config.tier.basic";case IRON->"arcanebackpacks.config.tier.iron";
        case COPPER->"arcanebackpacks.config.tier.copper";case GOLD->"arcanebackpacks.config.tier.gold";
        case SILVER->"arcanebackpacks.config.tier.silver";case DIAMOND->"arcanebackpacks.config.tier.diamond";
        default->"arcanebackpacks.config.tier.obsidian";};}
    private static int tint(BackpackType t){return switch(t){
        case BASIC->0xB57D54;case IRON->0xD2D2D2;case COPPER->0xD88B57;
        case GOLD->0xF6D452;case SILVER->0xBFC9D4;case DIAMOND->0x77D4FF;default->0x8D6BFF;};}

    private record Row(CheckboxWidget en, TextFieldWidget f1, TextFieldWidget f2,
                       TextFieldWidget f3, int y) {}
}
