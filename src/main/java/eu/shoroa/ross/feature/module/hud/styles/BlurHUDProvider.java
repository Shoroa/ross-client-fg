package eu.shoroa.ross.feature.module.hud.styles;

import eu.shoroa.ross.feature.module.hud.HUDElement;
import eu.shoroa.ross.feature.module.hud.HUDProvider;
import eu.shoroa.ross.feature.module.impl.hud.TextHUDElement;
import eu.shoroa.ross.render.filters.Filter;
import eu.shoroa.ross.render.ui.Align;
import eu.shoroa.ross.render.ui.Fonts;
import eu.shoroa.ross.render.ui.UI;
import eu.shoroa.ross.type.Rect;
import eu.shoroa.ross.type.Size;
import io.github.humbleui.skija.FilterBlurMode;
import io.github.humbleui.skija.MaskFilter;
import io.github.humbleui.skija.Paint;

import static eu.shoroa.ross.Client.mc;

public class BlurHUDProvider implements HUDProvider {
    private static final float HEIGHT = 42f;
    private static final float PAD = 6f;
    private static final float CHIP = HEIGHT - PAD * 2f;
    private static final float VALUE_SIZE = 20f;
    private static final float SUFFIX_SIZE = 16f;
    private static final float RADIUS = 10f;

    @Override
    public void renderTextElement(TextHUDElement element) {
        Rect bounds = element.getBounds();
        String value = element.getValue();
        String suffix = element.getSuffix();

        float chipX = bounds.x + PAD + CHIP / 2f;
        float textX = bounds.x + CHIP + PAD + 9f;

        background(element);
        icon(chipX, bounds.y + bounds.height / 2f, CHIP, element.getChipIcon());

        try (Paint p = new Paint()) {
            p.setColor(0xDFFFFFFF);
            UI.drawText(value, textX, bounds.y + bounds.height / 2f, Fonts.GoogleFlex.weight(650).roundness(25), VALUE_SIZE, Align.CENTER_LEFT, p);

            if (!suffix.isEmpty()) {
                float valueWidth = UI.getTextBounds(value, Fonts.GoogleFlex.weight(650).roundness(25), VALUE_SIZE).width;

                p.setColor(0xCCFFFFFF);
                UI.drawText(suffix, textX + valueWidth + 5f, bounds.y + bounds.height / 2f + 2.5f, Fonts.GoogleFlex.weight(500), SUFFIX_SIZE, Align.CENTER_LEFT, p);
            }
        }
    }

    @Override
    public void background(float x, float y, float width, float height) {
        try (Paint p = new Paint()) {
            p.setColor(0x66000000);
            p.setMaskFilter(MaskFilter.makeBlur(FilterBlurMode.NORMAL, 8f));
            UI.drawRRect(x, y, width, height, RADIUS, p);
        }

        UI.drawFilter(Filter.kawase(), mc.getFramebuffer().framebufferTexture, x, y, width, height, RADIUS);
        try (Paint p = new Paint()) {
            p.setColor(0x10000000);
            UI.drawRRect(x, y, width, height, RADIUS, p);
        }
    }

    @Override
    public void rect(float x, float y, float width, float height, HUDElement element) {

    }

    @Override
    public void text(float x, float y, String text, HUDElement element) {

    }

    @Override
    public void icon(float x, float y, float size, String icon) {
        try (Paint p = new Paint()) {
            p.setColor(0xDFFFFFFF);
            UI.drawText(icon, x, y, Fonts.MaterialIcons.weight(400).fill(false), CHIP, Align.CENTER, p);
        }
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
