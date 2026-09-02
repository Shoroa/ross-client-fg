package eu.shoroa.ross.feature.module.impl.hud;

import eu.shoroa.ross.event.Hud;
import eu.shoroa.ross.feature.gui.clickgui.stella.StellaTheme;
import eu.shoroa.ross.feature.module.hud.HUDElement;
import eu.shoroa.ross.feature.module.hud.HUDProvider;
import eu.shoroa.ross.feature.setting.SettingCategory;
import eu.shoroa.ross.render.skia.font.MaterialIcons;
import eu.shoroa.ross.render.ui.Align;
import eu.shoroa.ross.render.ui.Fonts;
import eu.shoroa.ross.render.ui.UI;
import eu.shoroa.ross.type.Size;
import io.github.humbleui.skija.Paint;

public abstract class TextHUDElement extends HUDElement {
    private final String chipIcon;
    private HUDProvider hudProvider;

    protected TextHUDElement(String id, String chipIcon, HUDProvider hudProvider) {
        super(id);
        this.chipIcon = chipIcon;
        this.hudProvider = hudProvider;
    }

    protected TextHUDElement(String id, MaterialIcons chipIcon, HUDProvider hudProvider) {
        this(id, chipIcon.toString(), hudProvider);
    }

    protected abstract String value();

    protected abstract String suffix();

    public final String getValue() {
        return value();
    }

    public final String getSuffix() {
        return suffix();
    }

    public final String getChipIcon() {
        return chipIcon;
    }

    @Override
    public void render(Hud.Layer layer) {
        if (!layer.is(Hud.Layer.NAME_SKIA_BOTTOM)) {
            return;
        }

        hudProvider.renderTextElement(this);
    }

    @Override
    public Size getSize() {
        return hudProvider.getTextElementSize(this);
    }

    public void setHudProvider(HUDProvider hudProvider) {
        this.hudProvider = hudProvider;
    }
}
