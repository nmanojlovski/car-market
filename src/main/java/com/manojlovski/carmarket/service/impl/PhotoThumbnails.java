package com.manojlovski.carmarket.service.impl;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

// Small JPEG copies of photos, for the car lists: a card shows a photo about 400 pixels wide, while the photo
// itself is up to 1600 pixels and a few hundred KB.
@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PhotoThumbnails {

    // Longest side in pixels: twice the width of a card, so it stays sharp on screens with 2x pixels
    static final int MAX_SIDE = 640;
    static final float JPEG_QUALITY = 0.8f;
    // A small file can hold a huge picture (a plain PNG of 20,000 x 20,000 pixels is a few KB), and opening one
    // would need gigabytes of memory. Pictures with more pixels than this are not opened.
    static final long MAX_PIXELS = 40_000_000L;

    // Said instead of a thumbnail when the photo itself should be used
    public static final byte[] USE_ORIGINAL = new byte[0];

    // The JPEG, or USE_ORIGINAL when the photo is no bigger than a thumbnail would be, is too big to open, can't
    // be read (a type Java doesn't know, such as WebP), or the copy would not be any smaller. Never throws.
    public static byte[] create(byte[] original) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(original))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return USE_ORIGINAL;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (Math.max(width, height) <= MAX_SIDE || (long) width * height > MAX_PIXELS) {
                    return USE_ORIGINAL;
                }
                // Read only every n-th pixel of a big photo, which keeps at least twice the thumbnail's size for
                // a smooth result but never needs the whole picture in memory (6000 x 6000 pixels would be about
                // 140 MB, and several uploads at once could use up the server's memory)
                ImageReadParam parameters = reader.getDefaultReadParam();
                int step = Math.max(1, Math.max(width, height) / (2 * MAX_SIDE));
                parameters.setSourceSubsampling(step, step, 0, 0);
                BufferedImage picture = reader.read(0, parameters);
                byte[] thumbnail = toJpeg(scale(picture, picture.getWidth(), picture.getHeight()));
                return thumbnail.length < original.length ? thumbnail : USE_ORIGINAL;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            log.warn("No thumbnail for a photo, its own picture will be used: {}", e.toString());
            return USE_ORIGINAL;
        }
    }

    private static BufferedImage scale(BufferedImage source, int width, int height) {
        double factor = (double) MAX_SIDE / Math.max(width, height);
        int targetWidth = Math.max(1, (int) Math.round(width * factor));
        int targetHeight = Math.max(1, (int) Math.round(height * factor));
        // JPEG has no transparency: see-through parts of a PNG become white
        BufferedImage target = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, targetWidth, targetHeight);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private static byte[] toJpeg(BufferedImage image) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try {
            ImageWriteParam parameters = writer.getDefaultWriteParam();
            parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parameters.setCompressionQuality(JPEG_QUALITY);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (MemoryCacheImageOutputStream output = new MemoryCacheImageOutputStream(bytes)) {
                writer.setOutput(output);
                writer.write(null, new IIOImage(image, null, null), parameters);
            }
            return bytes.toByteArray();
        } finally {
            writer.dispose();
        }
    }
}
