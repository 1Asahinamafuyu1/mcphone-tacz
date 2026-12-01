package com.mcphonetacz.client.app;

import com.mcphonetacz.client.data.ClientState;
import com.mcphonetacz.client.data.GunCatalog;
import com.mcphonetacz.client.data.GunEntry;
import com.mcphonetacz.client.data.GunStats;
import com.mcphonetacz.client.data.PackEntry;
import com.mcphonetacz.client.data.TaczInventory;
import com.mcphonetacz.client.ui.PhoneUi;
import com.mcphonetacz.client.ui.ScrollBar;
import com.mcphonetacz.net.Net;
import com.november.mcphone.api.client.ui.IPhonePage;
import com.november.mcphone.api.client.ui.PhoneCanvas;
import com.november.mcphone.api.client.ui.PhoneStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.mcphonetacz.client.ui.PhoneUi.clamp;
import static com.mcphonetacz.client.ui.PhoneUi.fit;
import static com.mcphonetacz.client.ui.PhoneUi.hit;
import static com.mcphonetacz.client.ui.PhoneUi.tr;

/**
 * The App's pages: a menu, the gun list, the packs, one gun's sheet, and the four
 * inventory/server pages (ammo, attachments, armory, stats).
 *
 * <p>Everything is drawn inside the phone's content rect through {@link PhoneCanvas},
 * so the status bar, navigation bar and back button stay the phone's own.
 *
 * <p>Layout budget: the content rect is about 120x176 with a 9px font, so a row is
 * 13px and two columns are 58px each. Long names are clipped, never wrapped — a
 * wrapped row would push the hit box and the drawn text apart.
 */
public final class GunIndexPage implements IPhonePage {

    private static final int ROW_H = 13;
    private static final int GAP = 2;
    private static final int BUTTON_W = 26;

    private enum View { MENU, LIST, PACKS, DETAIL, AMMO, MOD, GUN, CHOICES, ARMORY, STATS }

    private int ox, oy, cw, ch;

    private int listTop;
    private int listHeight;
    private int rowsPerPage = 1;
    private int searchY;
    private int refreshX;
    private int packsButtonX;

    private int scroll;
    private int maxScroll;
    private int detailScroll;
    private int detailMaxScroll;

    private View view = View.MENU;
    private GunEntry detail;
    private String packFilter;

    private String modType;
    private String modTitle = "";
    private int sheetTick;
    private List<TaczInventory.GunPick> picks = List.of();
    private TaczInventory.GunPick chosen;
    private GunStats.Sheet sheet;
    private int gunPrefixRows;

    private boolean editing;
    private final ScrollBar scrollBar = new ScrollBar();
    private final StringBuilder query = new StringBuilder();
    private List<GunEntry> visible = List.of();
    private String filterKey;

    public GunIndexPage() {
    }

    // lifecycle

    @Override
    public void onOpen() {
        editing = false;
        query.setLength(0);
        filterKey = null;
        scroll = 0;
        detailScroll = 0;
        view = View.MENU;
        detail = null;
        chosen = null;
        sheet = null;
        picks = List.of();
        GunCatalog.reload();
        filter();
    }

    @Override
    public void onClose() {
        editing = false;
    }

    private void filter() {
        String search = query.toString().trim().toLowerCase(Locale.ROOT);
        String key = (packFilter == null ? "*" : packFilter) + "|" + search;
        if (key.equals(filterKey)) {
            return;
        }
        filterKey = key;
        if (packFilter == null && search.isEmpty()) {
            visible = GunCatalog.entries();
            return;
        }
        List<GunEntry> out = new ArrayList<>();
        for (GunEntry gun : GunCatalog.entries()) {
            if (packFilter != null && !packFilter.equals(gun.namespace())) {
                continue;
            }
            if (search.isEmpty()
                    || gun.name().toLowerCase(Locale.ROOT).contains(search)
                    || gun.id().toLowerCase(Locale.ROOT).contains(search)
                    || gun.ammo().toLowerCase(Locale.ROOT).contains(search)) {
                out.add(gun);
            }
        }
        visible = out;
    }

    private static Player player() {
        return Minecraft.getInstance().player;
    }

    // rendering

    @Override
    public void render(PhoneCanvas c) {
        ox = c.x();
        oy = c.y();
        cw = c.width();
        ch = c.height();

        PhoneStyle style = c.style();
        c.graphics().fill(ox, oy, ox + cw, oy + ch, style.screenBackground());

        filter();
        switch (view) {
            case LIST -> renderList(c);
            case PACKS -> renderPacks(c);
            case DETAIL -> renderDetail(c);
            case AMMO -> renderAmmo(c);
            case MOD -> renderMod(c);
            case GUN -> renderGun(c);
            case CHOICES -> renderChoices(c);
            case ARMORY -> renderArmory(c);
            case STATS -> renderStats(c);
            default -> renderMenu(c);
        }
        drawScrollBar(c);
    }

    /** One bar for whichever list is on screen; the geometry comes from the last render pass. */
    private void drawScrollBar(PhoneCanvas c) {
        int barTop = listTop;
        int barHeight = listHeight;
        int barRows = rowsPerPage;
        int barMax = maxScroll;
        int barScroll = scroll;
        if (view == View.DETAIL) {
            barTop = oy;
            barHeight = Math.max(0, ch - ROW_H - GAP);
            barRows = Math.max(1, barHeight / ROW_H);
            barMax = detailMaxScroll;
            barScroll = detailScroll;
        }
        scrollBar.layout(ox + cw - 3, barTop, barHeight, barRows, barMax);
        scrollBar.render(c, barScroll);
    }

    private void applyScroll(int value) {
        if (view == View.DETAIL) {
            detailScroll = clamp(value, 0, detailMaxScroll);
        } else {
            scroll = clamp(value, 0, maxScroll);
        }
    }

    private void renderMenu(PhoneCanvas c) {
        PhoneStyle style = c.style();
        listHeight = 0;
        maxScroll = 0;
        int y = oy;
        PhoneUi.text(c, tr("mcphone_tacz.app.guns"), ox, y, cw, style.titleColor());
        y += ROW_H + GAP;

        Player p = player();
        String guns = String.format(Locale.ROOT, tr("mcphone_tacz.guns.count"), GunCatalog.entries().size());
        String ammo = p == null || !GunCatalog.taczLoaded() ? "-"
                : Integer.toString(TaczInventory.ammo(p).size());
        String[][] rows = {
                {"mcphone_tacz.menu.index", guns},
                {"mcphone_tacz.menu.ammo", ammo},
                {"mcphone_tacz.menu.mod", ""},
                {"mcphone_tacz.menu.armory", ""},
                {"mcphone_tacz.menu.stats", ""},
        };
        for (int i = 0; i < rows.length; i++) {
            boolean hover = c.hovered(ox, y, cw, ROW_H);
            c.graphics().fill(ox, y, ox + cw, y + ROW_H, hover ? style.buttonHoverColor() : style.buttonColor());
            PhoneUi.columns(c, ox + 2, y, cw - 4, tr(rows[i][0]), rows[i][1],
                    style.bodyColor(), style.subtleColor());
            y += ROW_H + GAP;
        }
    }

    private void renderList(PhoneCanvas c) {
        PhoneStyle style = c.style();
        GuiGraphics g = c.graphics();

        int y = oy;
        PhoneUi.text(c, tr("mcphone_tacz.app.guns"), ox, y, cw - BUTTON_W - 2, style.titleColor());
        packsButtonX = ox + cw - BUTTON_W;
        PhoneUi.button(c, packsButtonX, y, BUTTON_W, ROW_H, tr("mcphone_tacz.guns.packs"), packFilter != null);
        y += ROW_H + GAP;

        searchY = y;
        refreshX = ox + cw - BUTTON_W;
        int boxColor = editing ? style.buttonHoverColor() : style.buttonColor();
        g.fill(ox, y, refreshX - GAP, y + ROW_H, boxColor);
        boolean empty = query.length() == 0;
        PhoneUi.text(c, empty ? tr("mcphone_tacz.guns.search") : query.toString(), ox + 2, y,
                refreshX - GAP - ox - 4, empty ? style.subtleColor() : style.bodyColor());
        PhoneUi.button(c, refreshX, y, BUTTON_W, ROW_H, tr("mcphone_tacz.guns.refresh"), false);
        y += ROW_H + GAP;

        if (!GunCatalog.taczLoaded()) {
            hint(c, y, "mcphone_tacz.guns.no_mod", "mcphone_tacz.guns.no_mod_hint");
            return;
        }
        if (GunCatalog.failure() != null) {
            hint(c, y, "mcphone_tacz.guns.failed", null);
            return;
        }
        if (visible.isEmpty()) {
            hint(c, y, "mcphone_tacz.guns.empty", null);
            return;
        }

        listTop = y;
        listHeight = Math.max(0, oy + ch - listTop);
        rowsPerPage = Math.max(1, listHeight / ROW_H);
        maxScroll = Math.max(0, visible.size() - rowsPerPage);
        scroll = clamp(scroll, 0, maxScroll);

        final int top = listTop;
        final int rows = rowsPerPage;
        final GuiGraphics graphics = g;
        c.clipped(ox, listTop, cw, listHeight, () -> {
            for (int i = 0; i < rows; i++) {
                int index = scroll + i;
                if (index >= visible.size()) {
                    break;
                }
                GunEntry gun = visible.get(index);
                int rowY = top + i * ROW_H;
                drawRow(c, graphics, rowY, gun.name(), gun.ammo(), c.hovered(ox, rowY, cw, ROW_H - 1));
            }
        });
    }

    private void renderPacks(PhoneCanvas c) {
        PhoneStyle style = c.style();
        GuiGraphics g = c.graphics();
        List<PackEntry> packs = GunCatalog.packs();

        int y = oy;
        PhoneUi.text(c, tr("mcphone_tacz.guns.packs"), ox, y, cw, style.titleColor());
        y += ROW_H + GAP;
        int top = y;
        listTop = top;

        int rows = 1 + packs.size();
        int height = Math.max(0, oy + ch - top - ROW_H - GAP);
        listHeight = height;
        rowsPerPage = Math.max(1, height / ROW_H);
        int max = Math.max(0, rows - rowsPerPage);
        maxScroll = max;
        scroll = clamp(scroll, 0, max);

        final int areaTop = top;
        final int perPage = Math.max(1, height / ROW_H);
        final GuiGraphics graphics = g;
        c.clipped(ox, top, cw, height, () -> {
            for (int i = 0; i < perPage; i++) {
                int index = scroll + i;
                if (index >= rows) {
                    break;
                }
                int rowY = areaTop + i * ROW_H;
                boolean selected = index == 0 ? packFilter == null
                        : packFilter != null && packFilter.equals(packs.get(index - 1).namespace());
                String label;
                String right;
                if (index == 0) {
                    label = tr("mcphone_tacz.guns.pack_all");
                    right = Integer.toString(GunCatalog.entries().size());
                } else {
                    PackEntry pack = packs.get(index - 1);
                    label = pack.name();
                    right = (pack.version().isEmpty() ? "" : "v" + pack.version() + " ") + pack.count();
                }
                if (selected || c.hovered(ox, rowY, cw, ROW_H - 1)) {
                    graphics.fill(ox, rowY, ox + cw, rowY + ROW_H - 1,
                            selected ? style.accentColor() : style.buttonHoverColor());
                }
                int color = selected ? style.screenBackground() : style.bodyColor();
                String shown = fit(c, right, cw / 2);
                int rightWidth = c.font().width(shown);
                graphics.drawString(c.font(), shown, ox + cw - 5 - rightWidth, rowY + 2,
                        selected ? style.screenBackground() : style.subtleColor(), false);
                graphics.drawString(c.font(), fit(c, label, cw - 7 - rightWidth), ox + 1, rowY + 2, color, false);
            }
        });

        int footerY = oy + ch - ROW_H;
        PhoneUi.button(c, ox, footerY, cw, ROW_H, tr("mcphone_tacz.guns.back"), false);
    }

    private void renderDetail(PhoneCanvas c) {
        PhoneStyle style = c.style();
        GuiGraphics g = c.graphics();
        GunEntry gun = detail;

        int contentRows = 10 + Math.max(1, gun.slots().size());
        detailMaxScroll = Math.max(0, contentRows * ROW_H + GAP - ch);
        detailScroll = clamp(detailScroll, 0, detailMaxScroll);

        int footerY = oy + ch - ROW_H;
        int start = oy - detailScroll;

        final GuiGraphics graphics = g;
        c.clipped(ox, oy, cw, Math.max(0, ch - ROW_H - GAP), () -> {
            int row = start;
            PhoneUi.text(c, gun.name(), ox, row, cw, style.titleColor());
            row += ROW_H;
            PhoneUi.text(c, gun.id(), ox, row, cw, style.subtleColor());
            row += ROW_H;
            PhoneUi.pair(c, ox, row, cw, tr("mcphone_tacz.guns.stat.type"), gun.type());
            row += ROW_H;
            pairHalf(c, row, gun, "mcphone_tacz.guns.stat.damage", gun.damage(),
                    "mcphone_tacz.guns.stat.rpm", gun.fireRate());
            row += ROW_H;
            pairHalf(c, row, gun, "mcphone_tacz.guns.stat.mag", gun.magazine(),
                    "mcphone_tacz.guns.stat.speed", gun.bulletSpeed());
            row += ROW_H;
            pairHalf(c, row, gun, "mcphone_tacz.guns.stat.ammo", gun.ammo(),
                    "mcphone_tacz.guns.stat.feed", gun.feedType());
            row += ROW_H;
            PhoneUi.pair(c, ox, row, cw, tr("mcphone_tacz.guns.stat.mode"), gun.fireModes());
            row += ROW_H;
            String pack = gun.packVersion().isEmpty() ? gun.packName() : gun.packName() + " " + gun.packVersion();
            PhoneUi.pair(c, ox, row, cw, tr("mcphone_tacz.guns.stat.pack"), pack);
            row += ROW_H;

            graphics.fill(ox, row + 5, ox + cw, row + 6, style.subtleColor());
            row += ROW_H;
            PhoneUi.text(c, tr("mcphone_tacz.guns.attachments"), ox, row, cw, style.accentColor());
            row += ROW_H;
            if (gun.slots().isEmpty()) {
                PhoneUi.text(c, tr("mcphone_tacz.guns.no_attachments"), ox + 2, row, cw - 2, style.subtleColor());
            } else {
                for (String slot : gun.slots()) {
                    PhoneUi.text(c, "- " + slot, ox + 2, row, cw - 2, style.bodyColor());
                    row += ROW_H;
                }
            }
        });

        PhoneUi.button(c, ox, footerY, cw, ROW_H, tr("mcphone_tacz.guns.back"), false);
    }

    private void renderAmmo(PhoneCanvas c) {
        PhoneStyle style = c.style();
        PhoneCanvas canvas = c;
        Player p = player();

        int y = oy;
        PhoneUi.text(canvas, tr("mcphone_tacz.menu.ammo"), ox, y, cw, style.titleColor());
        y += ROW_H + GAP;
        int top = y;
        int height = Math.max(0, oy + ch - top - ROW_H - GAP);

        List<String> lines = new ArrayList<>();
        if (p == null) {
            lines.add(tr("mcphone_tacz.guns.no_mod"));
        } else if (!GunCatalog.taczLoaded()) {
            lines.add(tr("mcphone_tacz.guns.no_mod"));
        } else {
            for (TaczInventory.GunLine gun : TaczInventory.guns(p)) {
                lines.add(gun.name() + "|" + gun.loaded());
            }
            lines.add("--");
            for (TaczInventory.AmmoLine ammo : TaczInventory.ammo(p)) {
                lines.add(ammo.ammo() + "|" + ammo.count());
            }
        }

        drawLines(c, top, height, lines);
        int footerY = oy + ch - ROW_H;
        PhoneUi.button(canvas, ox, footerY, cw, ROW_H, tr("mcphone_tacz.guns.back"),
                c.hovered(ox, footerY, cw, ROW_H));
    }

    private void renderMod(PhoneCanvas c) {
        PhoneStyle style = c.style();
        int y = oy;
        PhoneUi.text(c, tr("mcphone_tacz.menu.mod"), ox, y, cw - BUTTON_W - 2, style.titleColor());
        PhoneUi.button(c, ox + cw - BUTTON_W, y, BUTTON_W, ROW_H, tr("mcphone_tacz.mod.rescan"), false);
        y += ROW_H + GAP;
        int top = y;
        int height = Math.max(0, oy + ch - top - ROW_H - GAP);
        listTop = top;
        listHeight = height;

        if (!GunCatalog.taczLoaded()) {
            hint(c, top, "mcphone_tacz.guns.no_mod", null);
            return;
        }
        if (picks.isEmpty()) {
            hint(c, top, "mcphone_tacz.mod.no_guns", "mcphone_tacz.mod.no_guns_hint");
            return;
        }

        rowsPerPage = Math.max(1, height / ROW_H);
        maxScroll = Math.max(0, picks.size() - rowsPerPage);
        scroll = clamp(scroll, 0, maxScroll);

        final int areaTop = top;
        final int rows = rowsPerPage;
        final List<TaczInventory.GunPick> list = picks;
        c.clipped(ox, top, cw, height, () -> {
            for (int i = 0; i < rows; i++) {
                int index = scroll + i;
                if (index >= list.size()) {
                    break;
                }
                TaczInventory.GunPick pick = list.get(index);
                int rowY = areaTop + i * ROW_H;
                drawRow(c, c.graphics(), rowY, pick.name(), pick.loaded() == 0 ? "" : String.valueOf(pick.loaded()),
                        c.hovered(ox, rowY, cw, ROW_H - 1));
            }
        });

        int footerY = oy + ch - ROW_H;
        PhoneUi.button(c, ox, footerY, cw, ROW_H, tr("mcphone_tacz.guns.back"), false);
    }

    /** One gun: its real numbers, then its slots. Tapping a slot opens the candidates. */
    private void renderGun(PhoneCanvas c) {
        PhoneStyle style = c.style();
        int y = oy;
        PhoneUi.text(c, tr("mcphone_tacz.menu.mod"), ox, y, cw, style.titleColor());
        y += ROW_H + GAP;
        int top = y;
        int footerY = oy + ch - ROW_H;
        int height = Math.max(0, footerY - GAP - top);
        listTop = top;
        listHeight = height;

        if (chosen == null) {
            hint(c, top, "mcphone_tacz.mod.none", null);
            return;
        }
        ItemStack gunStack = gunStack(chosen);
        // The equipment also changes while the page is open (a reload, another mod's effect),
        // so the sheet is rebuilt on a slow tick instead of once per open.
        if (sheet == null || ++sheetTick % 20 == 0) {
            sheet = GunStats.sheet(gunStack, chosen.id());
        }
        List<TaczInventory.SlotLine> slots = TaczInventory.slots(gunStack);
        List<GunStats.Row> rows = sheet == null ? List.of() : sheet.rows();
        List<GunStats.Attr> attrs = sheet == null ? List.of() : sheet.attributes();

        // Rows: name, loaded, stats..., separator, [attribute title, attributes..., separator],
        // attachment title, slots...
        int statsStart = 2;
        int sep1 = statsStart + rows.size();
        int attrTitle = attrs.isEmpty() ? -1 : sep1 + 1;
        int attrsStart = attrs.isEmpty() ? -1 : attrTitle + 1;
        int sep2 = attrs.isEmpty() ? -1 : attrsStart + attrs.size();
        int slotsTitle = (attrs.isEmpty() ? sep1 : sep2) + 1;
        int prefix = slotsTitle + 1;
        gunPrefixRows = prefix;
        int total = prefix + Math.max(1, slots.size());

        rowsPerPage = Math.max(1, height / ROW_H);
        maxScroll = Math.max(0, total - rowsPerPage);
        scroll = clamp(scroll, 0, maxScroll);

        final int areaTop = top;
        final int perPage = rowsPerPage;
        final List<TaczInventory.SlotLine> slotList = slots;
        final List<GunStats.Row> statRows = rows;
        final List<GunStats.Attr> attrRows = attrs;
        final int sepA = sep1;
        final int attrTitleRow = attrTitle;
        final int attrsStartRow = attrsStart;
        final int sepB = sep2;
        final int slotsTitleRow = slotsTitle;
        c.clipped(ox, top, cw, height, () -> {
            for (int i = 0; i < perPage; i++) {
                int row = scroll + i;
                if (row >= total) {
                    break;
                }
                int rowY = areaTop + i * ROW_H;
                if (row == 0) {
                    PhoneUi.text(c, chosen.name(), ox, rowY, cw, style.titleColor());
                } else if (row == 1) {
                    PhoneUi.text(c, tr("mcphone_tacz.mod.loaded") + " " + chosen.loaded()
                            + (chosen.backpack() ? "  [" + tr("mcphone_tacz.mod.backpack") + "]" : ""),
                            ox + 1, rowY, cw - 2, style.subtleColor());
                } else if (row >= statsStart && row < sepA) {
                    GunStats.Row stat = statRows.get(row - statsStart);
                    String value = stat.base().equals(stat.actual()) || stat.base().equals("-")
                            ? stat.actual()
                            : stat.base() + " -> " + stat.actual();
                    int valueWidth = PhoneUi.right(c, value, ox + cw - 5, rowY, cw - 30, style.bodyColor());
                    PhoneUi.text(c, stat.label(), ox + 1, rowY, cw - 7 - valueWidth, style.subtleColor());
                } else if (row == sepA || row == sepB) {
                    c.graphics().fill(ox, rowY + 5, ox + cw, rowY + 6, style.subtleColor());
                } else if (row == attrTitleRow) {
                    PhoneUi.text(c, tr("mcphone_tacz.mod.attributes"), ox, rowY, cw, style.accentColor());
                } else if (row >= attrsStartRow && row < attrsStartRow + attrRows.size()) {
                    GunStats.Attr attr = attrRows.get(row - attrsStartRow);
                    int valueWidth = PhoneUi.right(c, attr.value(), ox + cw - 5, rowY, cw - 10, style.bodyColor());
                    PhoneUi.text(c, attr.name(), ox + 1, rowY, cw - 7 - valueWidth, style.subtleColor());
                } else if (row == slotsTitleRow) {
                    PhoneUi.text(c, tr("mcphone_tacz.guns.attachments"), ox, rowY, cw, style.accentColor());
                } else {
                    int slotIndex = row - prefix;
                    if (slotIndex >= slotList.size()) {
                        PhoneUi.text(c, tr("mcphone_tacz.guns.no_attachments"), ox + 2, rowY, cw - 2,
                                style.subtleColor());
                    } else {
                        TaczInventory.SlotLine slot = slotList.get(slotIndex);
                        String slotValue = slot.attachmentId().isEmpty()
                                ? tr("mcphone_tacz.mod.empty") : slot.attachmentName();
                        drawRow(c, c.graphics(), rowY, slot.label(), slotValue,
                                c.hovered(ox, rowY, cw, ROW_H - 1));
                    }
                }
            }
        });

        PhoneUi.button(c, ox, footerY, cw, ROW_H, tr("mcphone_tacz.guns.back"), false);
    }

    private ItemStack gunStack(TaczInventory.GunPick pick) {
        Player p = player();
        if (p == null || pick == null) {
            return ItemStack.EMPTY;
        }
        ItemStack holder = p.getInventory().getItem(pick.holder());
        return pick.inner() < 0 ? holder : com.mcphonetacz.compat.BackpackAccess.slot(holder, pick.inner());
    }

    private void renderChoices(PhoneCanvas c) {
        PhoneStyle style = c.style();
        Player p = player();
        int y = oy;
        PhoneUi.text(c, modTitle, ox, y, cw, style.titleColor());
        y += ROW_H + GAP;
        int top = y;
        int height = Math.max(0, oy + ch - top - ROW_H - GAP);

        List<TaczInventory.AttachmentChoice> choices = p == null || !GunCatalog.taczLoaded()
                ? List.of() : TaczInventory.choices(p, modType);
        int rows = 1 + choices.size();
        rowsPerPage = Math.max(1, height / ROW_H);
        listTop = top;
        listHeight = height;
        maxScroll = Math.max(0, rows - rowsPerPage);
        scroll = clamp(scroll, 0, maxScroll);

        final int areaTop = top;
        final int perPage = rowsPerPage;
        final List<TaczInventory.AttachmentChoice> list = choices;
        c.clipped(ox, top, cw, height, () -> {
            for (int i = 0; i < perPage; i++) {
                int index = scroll + i;
                if (index >= rows) {
                    break;
                }
                int rowY = areaTop + i * ROW_H;
                String label = index == 0 ? tr("mcphone_tacz.mod.remove") : list.get(index - 1).name();
                String right = index == 0 ? "" : "x" + list.get(index - 1).count();
                drawRow(c, c.graphics(), rowY, label, right, c.hovered(ox, rowY, cw, ROW_H - 1));
            }
        });

        int footerY = oy + ch - ROW_H;
        PhoneUi.button(c, ox, footerY, cw, ROW_H, tr("mcphone_tacz.guns.back"), false);
    }

    private void renderArmory(PhoneCanvas c) {
        PhoneStyle style = c.style();
        int y = oy;
        PhoneUi.text(c, tr("mcphone_tacz.menu.armory"), ox, y, cw - BUTTON_W - 2, style.titleColor());
        PhoneUi.button(c, ox + cw - BUTTON_W, y, BUTTON_W, ROW_H,
                tr("mcphone_tacz.armory.scan"), false);
        y += ROW_H + GAP;
        int top = y;
        int height = Math.max(0, oy + ch - top - ROW_H - GAP);

        List<String> lines = ClientState.armory();
        if (lines.isEmpty()) {
            lines = List.of(ClientState.armoryPending()
                    ? tr("mcphone_tacz.armory.scanning")
                    : tr("mcphone_tacz.armory.hint"));
        }
        drawLines(c, top, height, new ArrayList<>(lines));

        int footerY = oy + ch - ROW_H;
        PhoneUi.button(c, ox, footerY, cw, ROW_H, tr("mcphone_tacz.guns.back"), false);
    }

    private void renderStats(PhoneCanvas c) {
        PhoneStyle style = c.style();
        int y = oy;
        PhoneUi.text(c, tr("mcphone_tacz.menu.stats"), ox, y, cw - BUTTON_W - 2, style.titleColor());
        PhoneUi.button(c, ox + cw - BUTTON_W, y, BUTTON_W, ROW_H,
                tr("mcphone_tacz.stats.refresh"), false);
        y += ROW_H + GAP;
        int top = y;
        int height = Math.max(0, oy + ch - top - ROW_H - GAP);

        List<String> lines = new ArrayList<>();
        if (ClientState.statsPending() && ClientState.statGuns().isEmpty()) {
            lines.add(tr("mcphone_tacz.stats.loading"));
        } else {
            lines.add(tr("mcphone_tacz.stats.shots") + "|" + ClientState.shots());
            lines.add(tr("mcphone_tacz.stats.hits") + "|" + ClientState.hits());
            lines.add(tr("mcphone_tacz.stats.headshots") + "|" + ClientState.headshots());
            lines.add(tr("mcphone_tacz.stats.kills") + "|" + ClientState.kills());
            lines.add(tr("mcphone_tacz.stats.damage") + "|" + ClientState.damage());
            lines.add("--");
            if (ClientState.statGuns().isEmpty()) {
                lines.add(tr("mcphone_tacz.stats.no_kills"));
            } else {
                lines.addAll(ClientState.statGuns());
            }
        }
        drawLines(c, top, height, lines);

        int footerY = oy + ch - ROW_H;
        PhoneUi.button(c, ox, footerY, cw, ROW_H, tr("mcphone_tacz.guns.back"), false);
    }

    // input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (scrollBar.hit(mx, my)) {
            scrollBar.beginDrag();
            applyScroll(scrollBar.scrollFor(my));
            return true;
        }
        return switch (view) {
            case LIST -> clickList(mx, my);
            case PACKS -> clickPacks(mx, my);
            case DETAIL -> clickDetail(mx, my);
            case AMMO -> clickSimple(mx, my, View.MENU);
            case MOD -> clickMod(mx, my);
            case GUN -> clickGun(mx, my);
            case CHOICES -> clickChoices(mx, my);
            case ARMORY -> clickArmory(mx, my);
            case STATS -> clickStats(mx, my);
            default -> clickMenu(mx, my);
        };
    }

    private boolean clickMenu(double mx, double my) {
        int y = oy + ROW_H + GAP;
        if (hit(mx, my, ox, y, cw, ROW_H)) {
            view = View.LIST;
            scroll = 0;
            return true;
        }
        y += ROW_H + GAP;
        if (hit(mx, my, ox, y, cw, ROW_H)) {
            view = View.AMMO;
            scroll = 0;
            return true;
        }
        y += ROW_H + GAP;
        if (hit(mx, my, ox, y, cw, ROW_H)) {
            openMod();
            return true;
        }
        y += ROW_H + GAP;
        if (hit(mx, my, ox, y, cw, ROW_H)) {
            openArmory();
            return true;
        }
        y += ROW_H + GAP;
        if (hit(mx, my, ox, y, cw, ROW_H)) {
            openStats();
            return true;
        }
        return true;
    }

    private boolean clickList(double mx, double my) {
        if (hit(mx, my, packsButtonX, oy, BUTTON_W, ROW_H)) {
            editing = false;
            scroll = 0;
            view = View.PACKS;
            return true;
        }
        if (hit(mx, my, refreshX, searchY, BUTTON_W, ROW_H)) {
            GunCatalog.reload();
            filterKey = null;
            filter();
            scroll = 0;
            return true;
        }
        if (hit(mx, my, ox, searchY, refreshX - GAP - ox, ROW_H)) {
            editing = !editing;
            return true;
        }
        if (my >= listTop && my < listTop + listHeight) {
            int index = scroll + (int) ((my - listTop) / ROW_H);
            if (index >= 0 && index < visible.size()) {
                detail = visible.get(index);
                detailScroll = 0;
                editing = false;
                view = View.DETAIL;
            }
        }
        return true;
    }

    private boolean clickPacks(double mx, double my) {
        if (hit(mx, my, ox, oy + ch - ROW_H, cw, ROW_H)) {
            view = View.LIST;
            return true;
        }
        if (my >= listTop && my < listTop + listHeight) {
            int index = scroll + (int) ((my - listTop) / ROW_H);
            List<PackEntry> packs = GunCatalog.packs();
            if (index == 0) {
                packFilter = null;
                filterKey = null;
                filter();
                scroll = 0;
                view = View.LIST;
            } else if (index > 0 && index <= packs.size()) {
                packFilter = packs.get(index - 1).namespace();
                filterKey = null;
                filter();
                scroll = 0;
                view = View.LIST;
            }
        }
        return true;
    }

    private boolean clickDetail(double mx, double my) {
        if (hit(mx, my, ox, oy + ch - ROW_H, cw, ROW_H)) {
            view = View.LIST;
            detail = null;
            detailScroll = 0;
        }
        return true;
    }

    private boolean clickSimple(double mx, double my, View back) {
        if (hit(mx, my, ox, oy + ch - ROW_H, cw, ROW_H)) {
            view = back;
        }
        return true;
    }

    private boolean clickMod(double mx, double my) {
        if (hit(mx, my, ox, oy + ch - ROW_H, cw, ROW_H)) {
            view = View.MENU;
            return true;
        }
        if (hit(mx, my, ox + cw - BUTTON_W, oy, BUTTON_W, ROW_H)) {
            openMod();
            return true;
        }
        if (my >= listTop && my < listTop + listHeight) {
            int index = scroll + (int) ((my - listTop) / ROW_H);
            if (index >= 0 && index < picks.size()) {
                chosen = picks.get(index);
                sheet = GunStats.sheet(gunStack(chosen), chosen.id());
                scroll = 0;
                view = View.GUN;
            }
        }
        return true;
    }

    private boolean clickGun(double mx, double my) {
        if (hit(mx, my, ox, oy + ch - ROW_H, cw, ROW_H)) {
            view = View.MOD;
            return true;
        }
        if (chosen == null || my < listTop || my >= listTop + listHeight) {
            return true;
        }
        int row = scroll + (int) ((my - listTop) / ROW_H);
        int slotIndex = row - gunPrefixRows;
        List<TaczInventory.SlotLine> slots = TaczInventory.slots(gunStack(chosen));
        if (slotIndex >= 0 && slotIndex < slots.size()) {
            modType = slots.get(slotIndex).type();
            modTitle = slots.get(slotIndex).label();
            scroll = 0;
            view = View.CHOICES;
        }
        return true;
    }

    private boolean clickChoices(double mx, double my) {
        if (hit(mx, my, ox, oy + ch - ROW_H, cw, ROW_H)) {
            view = View.GUN;
            return true;
        }
        Player p = player();
        if (p == null || !GunCatalog.taczLoaded() || modType == null) {
            return true;
        }
        List<TaczInventory.AttachmentChoice> choices = TaczInventory.choices(p, modType);
        if (my >= listTop && my < listTop + listHeight) {
            int index = scroll + (int) ((my - listTop) / ROW_H);
            if (index == 0) {
                send(modType, "");
                view = View.GUN;
                scroll = 0;
            } else if (index > 0 && index <= choices.size()) {
                send(modType, choices.get(index - 1).id());
                view = View.GUN;
                scroll = 0;
            }
        }
        return true;
    }

    private void send(String type, String attachmentId) {
        if (chosen != null) {
            Net.toServer(new Net.C2SModifyAttachment(chosen.holder(), chosen.inner(), type, attachmentId));
        }
    }

    private boolean clickArmory(double mx, double my) {
        if (hit(mx, my, ox, oy + ch - ROW_H, cw, ROW_H)) {
            view = View.MENU;
            return true;
        }
        if (hit(mx, my, ox + cw - BUTTON_W, oy, BUTTON_W, ROW_H)) {
            ClientState.requestArmory();
            Net.toServer(new Net.C2SArmoryScan());
            scroll = 0;
        }
        return true;
    }

    private boolean clickStats(double mx, double my) {
        if (hit(mx, my, ox, oy + ch - ROW_H, cw, ROW_H)) {
            view = View.MENU;
            return true;
        }
        if (hit(mx, my, ox + cw - BUTTON_W, oy, BUTTON_W, ROW_H)) {
            ClientState.requestStats();
            Net.toServer(new Net.C2SStatsRequest());
            scroll = 0;
        }
        return true;
    }

    private void openMod() {
        scroll = 0;
        modType = null;
        Player p = player();
        picks = GunCatalog.taczLoaded() && p != null ? TaczInventory.pickable(p) : List.of();
        view = View.MOD;
    }

    private void openArmory() {
        ClientState.requestArmory();
        Net.toServer(new Net.C2SArmoryScan());
        view = View.ARMORY;
        scroll = 0;
    }

    private void openStats() {
        ClientState.requestStats();
        Net.toServer(new Net.C2SStatsRequest());
        view = View.STATS;
        scroll = 0;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dragX, double dragY) {
        if (scrollBar.dragging()) {
            applyScroll(scrollBar.scrollFor(my));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        scrollBar.endDrag();
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int step = (int) Math.signum(delta);
        if (view == View.DETAIL) {
            detailScroll = clamp(detailScroll - step * ROW_H, 0, detailMaxScroll);
        } else if (view == View.LIST || view == View.PACKS) {
            scroll = clamp(scroll - step, 0, maxScroll);
        } else {
            scroll = clamp(scroll - step, 0, maxScroll);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double deltaX, double deltaY) {
        return mouseScrolled(mx, my, deltaY == 0 ? deltaX : deltaY);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!editing || codePoint < 32 || query.length() >= 24) {
            return false;
        }
        query.append(codePoint);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!editing) {
            return false;
        }
        switch (keyCode) {
            case 259 -> {
                if (query.length() > 0) {
                    query.deleteCharAt(query.length() - 1);
                }
                return true;
            }
            case 257, 335 -> {
                editing = false;
                return true;
            }
            case 256 -> {
                editing = false;
                query.setLength(0);
                filterKey = null;
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public boolean capturesKeyboard() {
        return editing;
    }

    @Override
    public boolean onBack() {
        if (editing) {
            editing = false;
            return true;
        }
        switch (view) {
            case MENU -> {
                return false;
            }
            case DETAIL, PACKS -> {
                view = View.LIST;
                detail = null;
                return true;
            }
            case CHOICES -> {
                view = View.GUN;
                return true;
            }
            case GUN -> {
                view = View.MOD;
                return true;
            }
            case LIST, AMMO, MOD, ARMORY, STATS -> {
                view = View.MENU;
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // drawing helpers

    private void pairHalf(PhoneCanvas c, int y, GunEntry gun,
                          String leftKey, String leftValue, String rightKey, String rightValue) {
        int half = (cw - GAP) / 2;
        PhoneUi.pair(c, ox, y, half, tr(leftKey), leftValue);
        PhoneUi.pair(c, ox + half + GAP, y, cw - half - GAP, tr(rightKey), rightValue);
    }

    private void drawRow(PhoneCanvas c, GuiGraphics g, int y, String left, String right, boolean hover) {
        PhoneStyle style = c.style();
        if (hover) {
            g.fill(ox, y, ox + cw, y + ROW_H - 1, style.buttonHoverColor());
        }
        // The value keeps its full text; the label gives up width instead. List rows cap the
        // value at a third of the width so gun names still get most of the row.
        int rightWidth = 0;
        if (right != null && !right.isEmpty()) {
            String shown = fit(c, right, cw / 3);
            rightWidth = c.font().width(shown);
            g.drawString(c.font(), shown, ox + cw - 5 - rightWidth, y + 2, style.subtleColor(), false);
        }
        g.drawString(c.font(), fit(c, left, cw - 7 - rightWidth), ox + 1, y + 2, style.bodyColor(), false);
    }

    /** Lines use {@code "label|value"} or {@code "--"} as a separator. */
    private void drawLines(PhoneCanvas c, int top, int height, List<String> lines) {
        PhoneStyle style = c.style();
        listTop = top;
        listHeight = height;
        rowsPerPage = Math.max(1, height / ROW_H);
        maxScroll = Math.max(0, lines.size() - rowsPerPage);
        scroll = clamp(scroll, 0, maxScroll);
        final int areaTop = top;
        final int rows = rowsPerPage;
        final List<String> list = lines;
        c.clipped(ox, top, cw, height, () -> {
            for (int i = 0; i < rows; i++) {
                int index = scroll + i;
                if (index >= list.size()) {
                    break;
                }
                String line = list.get(index);
                int rowY = areaTop + i * ROW_H;
                if (line.equals("--")) {
                    c.graphics().fill(ox, rowY + 5, ox + cw, rowY + 6, style.subtleColor());
                    continue;
                }
                int split = line.indexOf('|');
                if (split < 0) {
                    PhoneUi.text(c, line, ox + 1, rowY, cw - 2, style.bodyColor());
                } else {
                    String label = line.substring(0, split);
                    String value = line.substring(split + 1);
                    int valueWidth = PhoneUi.right(c, value, ox + cw - 5, rowY, cw / 2, style.subtleColor());
                    PhoneUi.text(c, label, ox + 1, rowY, cw - 7 - valueWidth, style.bodyColor());
                }
            }
        });
    }

    private void hint(PhoneCanvas c, int y, String key, String subKey) {
        PhoneStyle style = c.style();
        // Nothing to scroll: hide the bar from the previous list.
        listHeight = 0;
        maxScroll = 0;
        PhoneUi.text(c, tr(key), ox + 2, y, cw - 4, style.subtleColor());
        if (subKey != null) {
            PhoneUi.text(c, tr(subKey), ox + 2, y + ROW_H, cw - 4, style.subtleColor());
        }
    }
}
