package com.mcphonetacz.client.app;

import com.mcphonetacz.client.data.GunCatalog;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.api.client.app.RequiredMod;
import com.november.mcphone.api.client.ui.IPhonePage;

import java.util.List;

/**
 * "Gun Terminal" on the MCphone home screen.
 *
 * <p>Read-only for the index pages, and the only writer is the attachment swap, which the
 * server re-validates; nothing here touches gun NBT directly.
 */
public final class GunIndexApp implements IPhoneApp {

    public static final ResourceLocation ID = new ResourceLocation("mcphone_tacz", "guns");
    private static final ResourceLocation ICON =
            new ResourceLocation("mcphone_tacz", "textures/app/tacz.png");

    private GunIndexPage page;

    public GunIndexApp() {
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("mcphone_tacz.app.guns");
    }

    @Override
    public ResourceLocation getIconTexture() {
        return ICON;
    }

    @Override
    public IPhonePage openPage() {
        if (page == null) {
            page = new GunIndexPage();
        }
        return page;
    }

    @Override
    public void onPress() {
        // openPage() handles the press; the interface still requires this.
    }

    @Override
    public boolean opensInsidePhone() {
        return true;
    }

    /**
     * Sold in the phone store for one gun smith table -- the same table you would otherwise
     * walk to. Installing the App is what pays for the convenience, not per use.
     */
    @Override
    public boolean isPreinstalled() {
        return false;
    }

    /** Hidden from the store unless TaCZ is present; the page keeps a fallback message anyway. */
    @Override
    public List<RequiredMod> requiredMods() {
        return List.of(new RequiredMod("tacz", "Timeless and Classics Zero"));
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public String getAuthor() {
        return "Little Code Sauce";
    }

    @Override
    public String getDescription() {
        String key = "mcphone_tacz.app.guns.desc";
        return I18n.exists(key) ? I18n.get(key) : "";
    }
}
