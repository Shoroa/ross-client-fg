package eu.shoroa.ross.feature.module.hud;

import eu.shoroa.ross.feature.module.hud.styles.BlurHUDProvider;
import eu.shoroa.ross.feature.module.hud.styles.SlopHUDProvider;
import eu.shoroa.ross.feature.module.hud.styles.NoOpHUDProvider;
import eu.shoroa.ross.feature.setting.ModeEnum;

public enum HUDStyle implements ModeEnum {
    SLOP("Slop", new SlopHUDProvider()),
    BLUR("Blur", new BlurHUDProvider()),
    TEXT("Text", new NoOpHUDProvider()),
    OUTLINE("Outline", new NoOpHUDProvider()),
    ROSS("Ross", new NoOpHUDProvider()),
    MINIMAL("Minimal", new NoOpHUDProvider()),
    GLASS("Glass", new NoOpHUDProvider());

    private final String name;
    private final HUDProvider hud;

    HUDStyle(String name, HUDProvider hud) {
        this.name = name;
        this.hud = hud;
    }

    @Override
    public String displayName() {
        return name;
    }

    public HUDProvider getHUDProvider() {
        return hud;
    }
}
