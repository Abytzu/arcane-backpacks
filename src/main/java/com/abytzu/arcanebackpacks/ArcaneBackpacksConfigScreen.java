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

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Config screen — all text rendered via widgets to avoid DrawContext text layer issues.
 * @author Abytzu
 */
public class ArcaneBackpacksConfigScreen extends Screen {

    private static final int MIN_ROWS = 1, MAX_ROWS = 9;
    private static final int MIN_COLS = 1, MAX_COLS = 13;

    private static final BackpackType[] ORDER = {
        BackpackType.BASIC, BackpackType.IRON, BackpackType.COPPER,
        BackpackType.GOLD, BackpackType.SILVER, BackpackType.DIAMOND, BackpackType.OBSIDIAN
    };

    private final Screen parent;
    private CheckboxWidget allowBagInBag, keepOnDeath, canBurn;
    private ButtonWidget doneButton;
    private final Map<BackpackType, Row> rows = new EnumMap<>(BackpackType.class);

    private int left, tTop, tRight, tBottom;
    private int iconX, nameX, enX, r1X, r2X, r3X;

    public ArcaneBackpacksConfigScreen(Screen parent) {
        super(Text.translatable("arcanebackpacks.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        rows.clear();

        int cx = this.width / 2;
        left = cx - 250;
        int y = 30;

        allowBagInBag = cb(left, y, "arcanebackpacks.config.allow_bag_in_bag",
                ArcaneBackpacksConfig.get().allowBagInBag);  y += 20;
        keepOnDeath   = cb(left, y, "arcanebackpacks.config.keep_on_death",
                ArcaneBackpacksConfig.get().keepBackpacksOnDeath); y += 20;
        canBurn       = cb(left, y, "arcanebackpacks.config.can_burn",
                ArcaneBackpacksConfig.get().canBackpacksBurn); y += 26;

        iconX = left + 4;
        nameX = left + 26;
        enX   = left + 192;
        r1X   = left + 248;
        r2X   = r1X + 52;
        r3X   = r2X + 52;
        tRight  = r3X + 52;
        tTop    = y;

        // Header row labels as non-interactive buttons (guaranteed to render text)
        int hY = y + 1;
        addDrawableChild(lbl(nameX, hY, 60, "arcanebackpacks.config.column.tier"));
        addDrawableChild(lbl(enX,   hY, 40, "arcanebackpacks.config.column.enable"));
        addDrawableChild(lbl(r1X,   hY, 46, "arcanebackpacks.config.column.rows"));
        addDrawableChild(lbl(r2X,   hY, 46, "arcanebackpacks.config.column.columns"));
        addDrawableChild(lbl(r3X,   hY, 46, "arcanebackpacks.config.upgrade_slots"));
        y += 20;

        for (BackpackType t : ORDER) {
            int ry = y;
            CheckboxWidget en = CheckboxWidget.builder(Text.empty(), this.textRenderer)
                    .pos(enX + 3, ry + 2).checked(enabled(t)).build();
            addDrawableChild(en);
            // Tier name as non-interactive button label
            addDrawableChild(lbl(nameX, ry + 1, 130, tierKey(t)));
            TextFieldWidget f1 = tf(r1X, ry, rows(t),  2);
            TextFieldWidget f2 = tf(r2X, ry, cols(t),  2);
            TextFieldWidget f3 = tf(r3X, ry, ArcaneBackpacksConfig.getUpgradeSlots(t), 2);
            rows.put(t, new Row(en, f1, f2, f3, ry));
            y += 20;
        }

        tBottom = y + 2;
        doneButton = ButtonWidget.builder(Text.translatable("gui.done"), b -> save())
                .dimensions(cx - 55, Math.min(this.height - 24, y + 4), 110, 20).build();
        addDrawableChild(doneButton);
    }

    private ButtonWidget lbl(int x, int y, int w, String key) {
        return ButtonWidget.builder(Text.translatable(key).formatted(Formatting.YELLOW), b -> {})
                .dimensions(x, y, w, 16)
                .build();
    }

    private CheckboxWidget cb(int x, int y, String key, boolean v) {
        CheckboxWidget w = CheckboxWidget.builder(Text.translatable(key), this.textRenderer)
                .pos(x, y).checked(v).build();
        addDrawableChild(w);
        return w;
    }

    private TextFieldWidget tf(int x, int y, int val, int len) {
        TextFieldWidget f = new TextFieldWidget(this.textRenderer, x + 3, y + 3, 42, 16, Text.empty());
        f.setMaxLength(len);
        f.setText(Integer.toString(val));
        addSelectableChild(f);
        return f;
    }

    private void save() {
        ArcaneBackpacksConfig c = ArcaneBackpacksConfig.get();
        c.allowBagInBag        = allowBagInBag.isChecked();
        c.keepBackpacksOnDeath  = keepOnDeath.isChecked();
        c.canBackpacksBurn      = canBurn.isChecked();
        for (var e : rows.entrySet()) {
            BackpackType t = e.getKey(); Row r = e.getValue();
            setEnabled(t,      r.en.isChecked());
            setRows(t,         clamp(r.f1.getText(), MIN_ROWS, MAX_ROWS,    rows(t)));
            setCols(t,         clamp(r.f2.getText(), MIN_COLS, MAX_COLS,    cols(t)));
            setUpgSlots(t,     clamp(r.f3.getText(), 0, 7,    ArcaneBackpacksConfig.getUpgradeSlots(t)));
        }
        ArcaneBackpacksConfig.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        // Table fills
        g.fill(left, tTop,      tRight, tBottom,    0xFF0C0C1C);
        g.fill(left, tTop,      tRight, tTop + 20,  0xFF181832);
        g.fill(left, tTop + 19, tRight, tTop + 20,  0xFF4455CC);
        for (BackpackType t : ORDER) {
            Row r = rows.get(t);
            if (r == null) continue;
            g.fill(left + 1, r.y, tRight - 1, r.y + 20, 0xFF0F0F1E);
            g.fill(left + 1, r.y, left + 3,   r.y + 20, 0xFF000000 | tint(t));
            // Item icon
            g.drawItem(new ItemStack(t.getItem()), iconX, r.y + 2);
        }

        // Text fields (re-rendered here so they appear above row fills)
        for (Row r : rows.values()) {
            r.f1.render(g, mx, my, delta);
            r.f2.render(g, mx, my, delta);
            r.f3.render(g, mx, my, delta);
        }

        // All other widgets (labels, checkboxes, button) via super
        super.render(g, mx, my, delta);

        // Tooltip
        List<Text> tip = buildTip(mx, my);
        if (!tip.isEmpty()) g.drawTooltip(this.textRenderer, tip, mx, my);
    }

    private List<Text> buildTip(int mx, int my) {
        List<Text> tip = new ArrayList<>();
        for (BackpackType t : ORDER) {
            Row r = rows.get(t);
            if (r == null) continue;
            if (in(mx, my, iconX, r.y+2, 16, 16)) {
                tip.add(Text.translatable(tierKey(t)).formatted(Formatting.WHITE));
                tip.add(Text.translatable("arcanebackpacks.config.tooltip.current_size",
                        rows(t), cols(t)));
                break;
            }
        }
        return tip;
    }

    @Override public boolean shouldCloseOnEsc() { return true; }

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
