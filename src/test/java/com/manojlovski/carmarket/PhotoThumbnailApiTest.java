package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarPhotoResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.OK;

class PhotoThumbnailApiTest extends IntegrationTest {

    @Test
    void aBigPhotoGetsASmallerJpegCopyAndTheOriginalStaysAsItWas() throws IOException {
        byte[] original = picture(1600, 1000, "jpg", true);
        CarPhotoResponse photo = addPhoto(original);
        assertThat(photo.thumbnailUrl()).as("made when the photo was uploaded").isNotEqualTo(photo.url()).endsWith("-small.jpg");

        ResponseEntity<byte[]> thumbnail = image(photo.thumbnailUrl());
        assertThat(thumbnail.getStatusCode()).isEqualTo(OK);
        assertThat(thumbnail.getHeaders().getContentType().toString()).isEqualTo("image/jpeg");
        assertThat(thumbnail.getHeaders().getCacheControl()).contains("immutable");
        BufferedImage small = ImageIO.read(new ByteArrayInputStream(thumbnail.getBody()));
        assertThat(small.getWidth()).isEqualTo(640);
        assertThat(small.getHeight()).isEqualTo(400);
        assertThat(thumbnail.getBody().length).as("much smaller than the photo").isLessThan(original.length / 2);

        assertThat(image(photo.url()).getBody()).isEqualTo(original);
    }

    @Test
    void aHugePictureIsReadAtAboutTheThumbnailsSize() throws IOException {
        // Every 3rd pixel is read (1667 x 1000), so the whole 5000 x 3000 picture is never in memory
        CarPhotoResponse photo = addPhoto(picture(5000, 3000, "png", false));

        BufferedImage small = ImageIO.read(new ByteArrayInputStream(image(photo.thumbnailUrl()).getBody()));
        assertThat(small.getWidth()).isEqualTo(640);
        assertThat(small.getHeight()).isEqualTo(384);
    }

    @Test
    void aPhotoThatIsSmallAlreadyIsUsedAsItIs() throws IOException {
        byte[] small = picture(300, 200, "png", false);
        CarPhotoResponse photo = addPhoto(small);

        assertThat(photo.thumbnailUrl()).isEqualTo(photo.url());
        ResponseEntity<byte[]> thumbnail = image(photo.thumbnailUrl());
        assertThat(thumbnail.getHeaders().getContentType().toString()).isEqualTo("image/png");
        assertThat(thumbnail.getBody()).isEqualTo(small);
    }

    @Test
    void aFileJavaCannotReadIsUsedAsItIs() {
        // JPEG's first bytes and nothing else, which is all the server checks when a photo is uploaded
        CarPhotoResponse photo = addPhoto(JPEG);

        assertThat(photo.thumbnailUrl()).isEqualTo(photo.url());
        assertThat(image(photo.thumbnailUrl()).getBody()).isEqualTo(JPEG);
    }

    @Test
    void aPictureWithTooManyPixelsIsNotOpened() throws IOException {
        // About 42 million pixels in a few KB: opening it as a picture would take far more memory than the file
        byte[] huge = picture(7000, 6000, "png", false, BufferedImage.TYPE_BYTE_GRAY);
        assertThat(huge.length).isLessThan(5 * 1024 * 1024);
        CarPhotoResponse photo = addPhoto(huge);

        assertThat(photo.thumbnailUrl()).isEqualTo(photo.url());
        assertThat(image(photo.thumbnailUrl()).getBody()).isEqualTo(huge);
    }

    // A car with a real photo uploaded after listing it with the 10-byte one; returns the new photo
    private CarPhotoResponse addPhoto(byte[] image) {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("1000.00"));
        ResponseEntity<CarResponse> car = uploadPhotos(seller, carId, image);
        assertThat(car.getStatusCode()).isEqualTo(OK);
        return car.getBody().getPhotos().getLast();
    }

    private static byte[] picture(int width, int height, String format, boolean noisy) throws IOException {
        return picture(width, height, format, noisy, BufferedImage.TYPE_INT_RGB);
    }

    // A picture of the size asked for. noisy ones have random speckles, so the file is not tiny.
    private static byte[] picture(int width, int height, String format, boolean noisy, int type) throws IOException {
        BufferedImage picture = new BufferedImage(width, height, type);
        Graphics2D graphics = picture.createGraphics();
        graphics.setColor(Color.ORANGE);
        graphics.fillRect(0, 0, width, height);
        graphics.setColor(Color.DARK_GRAY);
        graphics.fillRect(width / 4, height / 4, width / 2, height / 2);
        if (noisy) {
            Random random = new Random(42);
            for (int i = 0; i < width * height / 20; i++) {
                graphics.setColor(new Color(random.nextInt(0x1000000)));
                graphics.fillRect(random.nextInt(width), random.nextInt(height), 3, 3);
            }
        }
        graphics.dispose();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(picture, format, bytes);
        return bytes.toByteArray();
    }
}
