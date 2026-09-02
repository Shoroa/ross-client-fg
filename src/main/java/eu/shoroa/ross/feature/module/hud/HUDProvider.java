package eu.shoroa.ross.feature.module.hud;

import eu.shoroa.ross.feature.module.impl.hud.TextHUDElement;
import eu.shoroa.ross.type.Size;

public interface HUDProvider {

    void renderTextElement(TextHUDElement element);

    default void background(HUDElement element) {
        background(element.getBounds().x, element.getBounds().y, element.getBounds().width, element.getBounds().height);
    }

    void background(float x, float y, float width, float height);
    void rect(float x, float y, float width, float height, HUDElement element);
    void text(float x, float y, String text, HUDElement element);
    void icon(float x, float y, float size, String icon);

    Size getTextElementSize(TextHUDElement element);
}
