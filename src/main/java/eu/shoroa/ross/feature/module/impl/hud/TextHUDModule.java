package eu.shoroa.ross.feature.module.impl.hud;

import eu.shoroa.ross.feature.module.hud.HUDAnchor;
import eu.shoroa.ross.feature.module.hud.HUDModule;
import eu.shoroa.ross.feature.module.hud.HUDStyle;
import eu.shoroa.ross.feature.setting.ModeSetting;
import eu.shoroa.ross.feature.setting.SettingCategory;

public abstract class TextHUDModule extends HUDModule {

    private final TextHUDElement main;

    public TextHUDModule(String name, String description, String moduleIcon, String chipIcon) {
        super(name, description, moduleIcon);

        ModeSetting<HUDStyle> hudStyle = register(new ModeSetting<>("Style", "style", HUDStyle.SLOP), addCategory("Style", ".", "hud_style"));

        main = addElement(new TextHUDElement("main", chipIcon, hudStyle.getCurrent().getHUDProvider()) {
            @Override
            protected String value() {
                return TextHUDModule.this.value();
            }

            @Override
            protected String suffix() {
                return TextHUDModule.this.suffix();
            }
        });

        hudStyle.onChange(style -> main.setHudProvider(style.getHUDProvider()));
    }

    protected abstract String value();

    protected abstract String suffix();

    protected final TextHUDElement getMainElement() {
        return main;
    }

    protected final void setDefaultPosition(HUDAnchor anchor, double offsetX, double offsetY) {
        main.setPlacement(anchor, offsetX, offsetY);
    }
}
