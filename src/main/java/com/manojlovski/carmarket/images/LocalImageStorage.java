package com.manojlovski.carmarket.images;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.stream.Stream;

// The images in a folder (app.images.folder, .local-images by default), served by this app at /images/...
// (see ImageStorageConfig). For running locally and for the tests, so they need no Cloudflare account.
// Not for production on Render, whose disk is wiped with every deploy.
public class LocalImageStorage implements ImageStorage {

    static final String URL_PATH = "/images/";

    private final Path root;

    public LocalImageStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.root);
        } catch (IOException e) {
            throw new UncheckedIOException("Couldn't create the images folder " + this.root, e);
        }
    }

    public Path root() {
        return root;
    }

    @Override
    public void put(String key, byte[] data, String contentType) {
        Path file = fileOf(key);
        try {
            Files.createDirectories(file.getParent());
            // Written next to it first, so a half-written file is never served
            Path partial = file.resolveSibling(file.getFileName() + ".partial");
            Files.write(partial, data);
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("Couldn't store the image " + key, e);
        }
    }

    @Override
    public void delete(Collection<String> keys) {
        for (String key : keys) {
            try {
                Files.deleteIfExists(fileOf(key));
            } catch (IOException e) {
                throw new UncheckedIOException("Couldn't delete the image " + key, e);
            }
        }
    }

    @Override
    public String url(String key) {
        return URL_PATH + key;
    }

    @Override
    public void forEach(Consumer<StoredImage> action) {
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(Files::isRegularFile)
                    .filter(file -> !file.getFileName().toString().endsWith(".partial"))
                    .forEach(file -> action.accept(new StoredImage(keyOf(file), lastModified(file))));
        } catch (IOException e) {
            throw new UncheckedIOException("Couldn't list the images in " + root, e);
        }
    }

    // The keys are made by ImageFiles, but a key that leads out of the folder is refused all the same
    private Path fileOf(String key) {
        Path file = root.resolve(key).normalize();
        if (!file.startsWith(root) || file.equals(root)) {
            throw new IllegalArgumentException("Not an image key: " + key);
        }
        return file;
    }

    private String keyOf(Path file) {
        return root.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
    }

    private static Instant lastModified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
