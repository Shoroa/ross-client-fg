package eu.shoroa.ross.render.skia.image;

import eu.shoroa.fifo.resolve.FileResolver;
import eu.shoroa.fifo.src.Opened;
import eu.shoroa.fifo.src.Src;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;

/**
 * A Skija image loaded asynchronously from a fifo source.
 *
 * <p>fifo owns source I/O; Skija owns decoding and animation.</p>
 */
public class Image extends ImageSource {
    public enum State {
        NOT_STARTED, LOADING, LOADED, FAILED
    }

    private final Src source;
    private final String id;

    private volatile State state = State.NOT_STARTED;
    private volatile Throwable failure;

    protected Image(Src source, String id) {
        if (source == null) {
            throw new NullPointerException("source");
        }

        this.source = source;
        this.id = id == null ? source.name().orElse("image:" + System.identityHashCode(source)) : id;
    }

    public static Image from(Src source) {
        return new Image(source, source.name().orElse(null));
    }

    public static Image file(String path) {
        return from(Src.file(path));
    }

    public static Image resource(String path) {
        return from(Src.res(path));
    }

    public static Image url(String url) {
        return new Image(Src.url(url), url);
    }

    public static Image url(String url, FileResolver resolver) {
        return new Image(Src.url(url, resolver), url);
    }

    /** Creates an image from encoded bytes; Skija detects the image format. */
    public static Image encoded(String id, byte[] bytes) {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("An encoded image needs an id");
        }
        return new Image(new EncodedBytesSource(id, bytes), id);
    }

    @Override
    public void init() {
        synchronized (this) {
            if (state == State.LOADING || state == State.LOADED) {
                return;
            }

            state = State.LOADING;
            failure = null;
        }

        source.open().thenAcceptAsync(this::decode, Src.EXECUTOR).exceptionally(throwable -> {
            fail(unwrap(throwable));
            return null;
        });
    }

    private void decode(Opened opened) {
        try (Opened source = opened) {
            byte[] encoded = readAll(source.stream());
            decodeEncoded(encoded);
            state = State.LOADED;
        } catch (Throwable throwable) {
            fail(throwable);
        }
    }

    private static byte[] readAll(InputStream stream) throws IOException {
        byte[] chunk = new byte[16 * 1024];
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int count;

        while ((count = stream.read(chunk)) != -1) {
            output.write(chunk, 0, count);
        }

        return output.toByteArray();
    }

    private synchronized void fail(Throwable throwable) {
        failure = throwable;
        state = State.FAILED;

        System.err.println("Failed to load image " + id);
        throwable.printStackTrace();
    }

    private static Throwable unwrap(Throwable throwable) {
        return throwable instanceof CompletionException && throwable.getCause() != null
                ? throwable.getCause()
                : throwable;
    }

    public State getState() {
        return state;
    }

    public boolean isLoading() {
        return state == State.LOADING;
    }

    public boolean hasFailed() {
        return state == State.FAILED;
    }

    public Throwable getFailure() {
        return failure;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public synchronized void close() {
        if (state != State.FAILED) {
            state = State.NOT_STARTED;
        }
        super.close();
    }

    private static final class EncodedBytesSource implements Src {
        private final String id;
        private final byte[] bytes;

        private EncodedBytesSource(String id, byte[] bytes) {
            if (bytes == null) {
                throw new NullPointerException("bytes");
            }
            this.id = id;
            this.bytes = bytes.clone();
        }

        @Override
        public CompletionStage<Opened> open() {
            return CompletableFuture.completedFuture(new Opened(
                    new ByteArrayInputStream(bytes), OptionalLong.of(bytes.length),
                    Optional.of(id), Optional.empty()
            ));
        }

        @Override
        public OptionalLong size() {
            return OptionalLong.of(bytes.length);
        }

        @Override
        public Optional<String> name() {
            return Optional.of(id);
        }
    }
}
