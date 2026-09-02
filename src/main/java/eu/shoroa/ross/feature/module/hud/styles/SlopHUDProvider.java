package eu.shoroa.ross.feature.module.hud.styles;

import eu.shoroa.ross.feature.gui.clickgui.stella.StellaTheme;
import eu.shoroa.ross.feature.module.hud.HUDElement;
import eu.shoroa.ross.feature.module.hud.HUDProvider;
import eu.shoroa.ross.feature.module.impl.hud.TextHUDElement;
import eu.shoroa.ross.render.ui.Align;
import eu.shoroa.ross.render.ui.Fonts;
import eu.shoroa.ross.render.ui.UI;
import eu.shoroa.ross.type.Size;
import io.github.humbleui.skija.FilterBlurMode;
import io.github.humbleui.skija.MaskFilter;
import io.github.humbleui.skija.Paint;

public final class SlopHUDProvider implements HUDProvider {
    private static final float HEIGHT = 42f;
    private static final float PAD = 6f;
    private static final float CHIP = HEIGHT - PAD * 2f;
    private static final float VALUE_SIZE = 20f;
    private static final float SUFFIX_SIZE = 13f;
    private static final float RADIUS = 10f;

    @Override
    public void renderTextElement(TextHUDElement element) {
        StellaTheme t = StellaTheme.get();

        float x = element.getBounds().x;
        float y = element.getBounds().y;

        String value = element.getValue();
        String suffix = element.getSuffix();

        float chipX = x + PAD + CHIP / 2f;
        float textX = x + CHIP + PAD + 9f;

        background(element);
        icon(chipX, y + element.getBounds().height / 2f, CHIP, element.getChipIcon());

        try (Paint p = new Paint()) {
            p.setColor(t.foreground);
            UI.drawText(value, textX, y + HEIGHT / 2f, Fonts.GoogleFlex.weight(650).roundness(25), VALUE_SIZE, Align.CENTER_LEFT, p);

            if (!suffix.isEmpty()) {
                float valueWidth = UI.getTextBounds(value, Fonts.GoogleFlex.weight(650).roundness(25), VALUE_SIZE).width;

                p.setColor(t.foregroundContrast);
                UI.drawText(suffix, textX + valueWidth + 5f, y + HEIGHT / 2f + 2.5f, Fonts.GoogleFlex.weight(500), SUFFIX_SIZE, Align.CENTER_LEFT, p);
            }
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

    @Override
    public void background(float x, float y, float width, float height) {
        StellaTheme t = StellaTheme.get();

        try (Paint p = new Paint()) {
            p.setColor(t.shadow);
            p.setMaskFilter(MaskFilter.makeBlur(FilterBlurMode.NORMAL, 5f));
            UI.drawRRect(x, y + 5f, width, height, RADIUS, p);

            p.setMaskFilter(null);
            p.setColor(t.surface);
            UI.drawRRect(x, y, width, height, RADIUS, p);

            p.setStroke(true);
            p.setStrokeWidth(1.5f);
            p.setColor(t.outline);
            UI.drawRRect(x, y, width, height, RADIUS, p);

            p.setStroke(false);
        }
    }

    @Override
    public void rect(float x, float y, float width, float height, HUDElement element) {
        // NO-OP
    }

    @Override
    public void text(float x, float y, String text, HUDElement element) {
        // NO-OP
    }

    @Override
    public void icon(float x, float y, float size, String icon) {
        StellaTheme t = StellaTheme.get();

        float r = RADIUS * 0.7f;

        try (Paint p = new Paint()) {
            p.setColor(t.accent);
            UI.drawRRect(x - size / 2, y - size / 2, size, size, r, p);
            p.setColor(t.foregroundContrast);
            UI.drawText(icon, x, y, Fonts.MaterialIcons.weight(400).fill(true), size * 0.6f, Align.CENTER, p);
        }
    }
}
