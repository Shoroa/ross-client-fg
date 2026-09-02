package eu.shoroa.ross.feature.module.hud.styles;

import eu.shoroa.ross.feature.module.hud.HUDElement;
import eu.shoroa.ross.feature.module.hud.HUDProvider;
import eu.shoroa.ross.feature.module.impl.hud.TextHUDElement;
import eu.shoroa.ross.render.ui.Fonts;
import eu.shoroa.ross.render.ui.UI;
import eu.shoroa.ross.type.Size;

public class NoOpHUDProvider implements HUDProvider {
    private static final float HEIGHT = 42f;
    private static final float PAD = 6f;
    private static final float CHIP = HEIGHT - PAD * 2f;
    private static final float VALUE_SIZE = 20f;
    private static final float SUFFIX_SIZE = 13f;
    private static final float RADIUS = 10f;

    @Override
    public void renderTextElement(TextHUDElement element) {

    }

    @Override
    public void background(float x, float y, float width, float height) {

    }

    @Override
    public void rect(float x, float y, float width, float height, HUDElement element) {

    }

    @Override
    public void text(float x, float y, String text, HUDElement element) {

    }

    @Override
    public void icon(float x, float y, float size, String icon) {

    }

    @Override
    public Size getTextElementSize(TextHUDElement element) {
        String value = element.getValue();
        String suffix = element.getSuffix();

        float width = PAD + CHIP + 9f + UI.getTextBounds(value, Fonts.GoogleFlex.weight(650).roundness(25), VALUE_SIZE).width;

        if (!suffix.isEmpty()) {
            width += 5f + UI.getTextBounds(suffix, Fonts.GoogleFlex.weight(500), SUFFIX_SIZE).width;
        }

        return new Size(width + 11f, HEIGHT);
    }
}
