package eu.shoroa.ross.feature.module.impl.hud;

import eu.shoroa.nori.Nori;
import eu.shoroa.nori.parse.Node;
import eu.shoroa.ross.event.EventTick;
import eu.shoroa.ross.event.Hud;
import eu.shoroa.ross.event.api.Subscribe;
import eu.shoroa.ross.feature.module.hud.HUDAnchor;
import eu.shoroa.ross.feature.module.hud.HUDElement;
import eu.shoroa.ross.feature.module.hud.HUDModule;
import eu.shoroa.ross.feature.setting.BooleanSetting;
import eu.shoroa.ross.feature.setting.SettingCategory;
import eu.shoroa.ross.render.skia.font.MaterialIcons;
import eu.shoroa.ross.render.skia.image.Image;
import eu.shoroa.ross.render.skia.image.GelbooruResolver;
import eu.shoroa.ross.render.ui.Align;
import eu.shoroa.ross.render.ui.Fonts;
import eu.shoroa.ross.render.ui.UI;
import eu.shoroa.ross.type.Size;
import eu.shoroa.ross.type.Tuple;
import eu.shoroa.ross.utils.io.Res;
import eu.shoroa.ross.utils.player.ChatUtil;
import io.github.humbleui.skija.Paint;
import org.jetbrains.annotations.ApiStatus;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static eu.shoroa.ross.Client.mc;

public class ModuleHUDSplash extends HUDModule {
    private final Nori nori = new Nori();
    private final File imagesFolder;
    private final WatchService watchService;

    private final Map<String, Image> remoteImageCache = new HashMap<>();

    private final Map<String, Tuple<BooleanSetting, HUDElement>> elementMap = new HashMap<>();
    private final SettingCategory setCat = addCategory("Elements", "HUD Elements toggles", "elements");

    {
        try {
            watchService = FileSystems.getDefault().newWatchService();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public ModuleHUDSplash() {
        super("HUD Splash", "A splash screen for the HUD", "\ue3f4");

        nori.addReference("static", BehaviourType.STATIC);

        imagesFolder = new File(mc.mcDataDir, "ross/images");

        if (!imagesFolder.exists() && !imagesFolder.mkdirs()) {
            throw new RuntimeException("Failed to create image directory: " + imagesFolder);
        }

        Path path = imagesFolder.toPath();

        try {
            path.register(watchService, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_DELETE, StandardWatchEventKinds.ENTRY_MODIFY);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        populateElements();

        getElements().forEach(element -> {
            String settingId = settingId(element);

            BooleanSetting setting = new BooleanSetting("Enabled: " + settingId, settingId, false);

            setting.onChange(element::setEnabled);
            element.setEnabled(setting.get());

            register(setting, setCat);
            elementMap.put(settingId, new Tuple<>(setting, element));
        });
    }

    private void populateElements() {
        File[] files = imagesFolder.listFiles();

        if (files == null) {
            return;
        }

        for (File file : files) {
            if (!file.isFile() || !file.getName().endsWith(".nori")) {
                continue;
            }

            String content = Res.readFile(file.getAbsolutePath());
            Node<?> root = nori.parse(content);

            if (root.get("behaviour") == null || root.get("source") == null) {
                ChatUtil.error("Invalid image config: " + file.getName());
                continue;
            }

            BehaviourType behaviour = (BehaviourType) root.get("behaviour").getRef(BehaviourType.STATIC);

            Node.Array sources = (Node.Array) root.get("source");
            List<SourceItem> srcs = new ArrayList<>();

            for (Node<?> src : sources.value.nodes) {
                if (src.get("file") == null || src.get("width") == null || src.get("height") == null) {

                    ChatUtil.error("Invalid source in image config: " + file.getName());
                    continue;
                }

                String sourceFile = src.get("file").getString().toString();
                float width = src.get("width").getFloat();
                float height = src.get("height").getFloat();

                boolean remote = isRemote(sourceFile);

                Image image = createSource(sourceFile);

                srcs.add(new SourceItem(image, width, height, remote));
            }

            if (srcs.isEmpty()) {
                ChatUtil.error("No valid image sources in: " + file.getName());
                continue;
            }

            ImageItem item = new ImageItem(behaviour, srcs, file.getName());

            if (sources.getDefault() != null) {
                Node<?> def = sources.getDefault();

                int indexOfDefault = sources.value.nodes.indexOf(def);

                if (indexOfDefault >= 0 && indexOfDefault < srcs.size()) {
                    item.currentIndex = indexOfDefault;
                }
            }

            addElement(new Element(item));

            if (mc.thePlayer != null && mc.theWorld != null) {
                ChatUtil.info("Loaded image: " + file.getName());
            }
        }
    }

    private Image createSource(String sourceFile) {
        if (isRemote(sourceFile)) {
            Image cached = remoteImageCache.get(sourceFile);

            if (cached != null) {
                return cached;
            }

            Image image = Image.url(sourceFile, new GelbooruResolver());

            image.init();

            remoteImageCache.put(sourceFile, image);

            return image;
        }

        Path imagePath = Paths.get(sourceFile);

        if (!imagePath.isAbsolute()) {
            imagePath = imagesFolder.toPath().resolve(imagePath);
        }

        Image image = Image.file(imagePath.toString());
        image.init();

        return image;
    }

    private static boolean isRemote(String source) {
        return source.startsWith("http://") || source.startsWith("https://");
    }

    @Subscribe
    @ApiStatus.Internal
    public void onTick(EventTick ev) {
        WatchKey key = watchService.poll();

        if (key == null) {
            return;
        }

        boolean dirty = false;

        for (WatchEvent<?> event : key.pollEvents()) {
            WatchEvent.Kind<?> kind = event.kind();

            if (kind == StandardWatchEventKinds.ENTRY_CREATE || kind == StandardWatchEventKinds.ENTRY_DELETE || kind == StandardWatchEventKinds.ENTRY_MODIFY) {

                dirty = true;
            }
        }

        if (!key.reset()) {
            return;
        }

        if (dirty) {
            Map<String, Tuple<BooleanSetting, HUDElement>> oldElementMap = new HashMap<>(elementMap);

            elementMap.clear();

            clearElements();
            populateElements();

            for (HUDElement element : getElements()) {
                String settingId = settingId(element);

                Tuple<BooleanSetting, HUDElement> tuple = oldElementMap.get(settingId);

                BooleanSetting setting;

                if (tuple == null) {
                    setting = new BooleanSetting("Enabled: " + settingId, settingId, false);

                    register(setting, setCat);
                } else {
                    element.setPlacement(tuple.second.getAnchor(), tuple.second.getOffsetX(), tuple.second.getOffsetY());

                    setting = tuple.first;
                }

                setting.onChange(element::setEnabled);
                element.setEnabled(setting.get());

                elementMap.put(settingId, new Tuple<>(setting, element));
            }
        }
    }

    private static String settingId(HUDElement element) {
        String id = element.getId();

        return id.endsWith(".nori") ? id.substring(0, id.length() - "nori".length()) : id;
    }

    private enum BehaviourType {
        STATIC
    }

    private static class SourceItem {
        private final Image image;
        private final float widthRatio;
        private final float heightRatio;
        private final boolean remote;

        private SourceItem(Image image, float widthRatio, float heightRatio, boolean remote) {
            this.image = image;
            this.widthRatio = widthRatio;
            this.heightRatio = heightRatio;
            this.remote = remote;
        }
    }

    private static class ImageItem {
        private final BehaviourType behaviour;
        private final List<SourceItem> source;
        private final String name;

        private int currentIndex = 0;

        private ImageItem(BehaviourType behaviour, List<SourceItem> source, String name) {
            this.behaviour = behaviour;
            this.source = source;
            this.name = name;
        }
    }

    private class Element extends HUDElement {
        private final ImageItem imageItem;
        private final Image currentSource;

        private float currentWidth;
        private float currentHeight;

        protected Element(ImageItem imageItem) {
            super("hud_" + imageItem.name.replaceAll("\\.", "_"));

            this.imageItem = imageItem;

            SourceItem source = imageItem.source.get(imageItem.currentIndex);

            currentSource = source.image;

            currentWidth = currentSource.getWidth() * source.widthRatio;

            currentHeight = currentSource.getHeight() * source.heightRatio;

            setPlacement(HUDAnchor.LEFT_TOP, 10, 10);
        }

        @Override
        public void render(Hud.Layer layer) {
            if (currentSource == null) {
                return;
            }

            if (!layer.is(Hud.Layer.NAME_SKIA_BOTTOM)) {
                return;
            }

            currentSource.tick();

            renderSource(currentSource);
        }

        private void renderSource(Image image) {
            switch (image.getState()) {
                case LOADED:
                    UI.drawImage(image, getBounds().x, getBounds().y, getBounds().width, getBounds().height, 0, 1.0f);
                    break;

                case LOADING:
                    drawPlaceholder(0xFF220000, 0xFFFFFFFF, MaterialIcons.DOWNLOADING, true, 242);
                    break;

                case FAILED:
                    drawPlaceholder(0xFF000000, 0xFFFFFFFF, MaterialIcons.ERROR, false, 200);
                    break;

                case NOT_STARTED:
                    drawPlaceholder(0xFF222222, 0xFFAAAAAA, MaterialIcons.PAUSE, true, 200);
                    break;
            }
        }

        private void drawPlaceholder(int backgroundColor, int iconColor, String icon, boolean filled, int size) {
            try (Paint p = new Paint()) {
                p.setColor(backgroundColor);

                UI.drawRect(getBounds().x, getBounds().y, getBounds().width, getBounds().height, p);

                p.setColor(iconColor);

                float cx = getBounds().x + getBounds().width / 2f;

                float cy = getBounds().y + getBounds().height / 2f;

                UI.drawText(icon, cx, cy, filled ? Fonts.MaterialIcons.fill(true) : Fonts.MaterialIcons, size, Align.CENTER, p);
            }
        }

        @Override
        public Size getSize() {
            if (currentSource.getState() == Image.State.LOADED) {
                SourceItem source = imageItem.source.get(imageItem.currentIndex);

                currentWidth = currentSource.getWidth() * source.widthRatio;

                currentHeight = currentSource.getHeight() * source.heightRatio;

                return new Size(currentWidth, currentHeight);
            }

            return new Size(100, 100);
        }

        @Override
        public void onRemove() {
            for (SourceItem source : imageItem.source) {
                if (!source.remote) {
                    source.image.close();
                }
            }
        }
    }
}
