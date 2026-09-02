package eu.shoroa.ross.render.ui;

import eu.shoroa.ross.render.skia.image.GLImage;
import eu.shoroa.ross.render.skia.image.Image;

import java.util.HashMap;
import java.util.Map;

public class Images {
    private static final Map<String, Image> sourceImages = new HashMap<String, Image>();
    private static final Map<String, GLImage> glImages = new HashMap<String, GLImage>();

    public static final Image WATERMARK_WEEDHACK = createResourceImage("/assets/rossclient/images/watermark/weedhack.png");
    public static final Image HALFTONE_CIRCLE = createResourceImage("/assets/rossclient/images/halftone_circle.png");
    public static final Image HALFTONE_RECT = createResourceImage("/assets/rossclient/images/halftone_rect.png");
    public static final Image TOPOLOGY = createResourceImage("/assets/rossclient/images/topology.png");
    public static final Image BACKGROUND_1 = createResourceImage("/assets/rossclient/images/bg1.jpg");
    public static final Image BACKGROUND_2 = createResourceImage("/assets/rossclient/images/bg2.jpg");

    public static Image createResourceImage(String path) {
        Image image = Image.resource(path);
        sourceImages.put(path, image);
        return image;
    }

    public static Image createFileImage(String path) {
        Image image = Image.file(path);
        sourceImages.put(path, image);
        return image;
    }

    public static Image createRemoteImage(String url) {
        Image image = Image.url(url);
        sourceImages.put(url, image);
        return image;
    }

    public static GLImage createGLImage(String key, int texture, int width, int height, boolean mipmaps) {
        GLImage image = new GLImage(texture, width, height, mipmaps);
        glImages.put(key, image);
        return image;
    }

    public static GLImage createGLImage(String key, int texture, boolean mipmaps) {
        GLImage image = new GLImage(texture, mipmaps);
        glImages.put(key, image);
        return image;
    }

    public static void load() {
        for (Image image : sourceImages.values()) {
            image.init();
        }
    }

    public static void preloadRemote() {
        for (Image image : sourceImages.values()) {
            image.init();
        }
    }

    public static void initGL() {
        for (GLImage image : glImages.values()) {
            image.init();
        }
    }

    public static void close() {
        for (Image image : sourceImages.values()) {
            image.close();
        }
        for (GLImage image : glImages.values()) {
            image.close();
        }
    }
}
