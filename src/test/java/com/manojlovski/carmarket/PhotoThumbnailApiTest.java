package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.model.CarPhoto;
import com.manojlovski.carmarket.repository.CarPhotoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;

class PhotoThumbnailApiTest extends IntegrationTest {

    @Autowired
    private CarPhotoRepository carPhotoRepository;

    @Test
    void aBigPhotoGetsASmallerJpegCopyAndTheOriginalStaysAsItWas() throws IOException {
        byte[] original = image(1600, 1000, "jpg", true);
        String photoId = addPhoto(original);

        ResponseEntity<byte[]> thumbnail = rest.getForEntity("/api/photos/" + photoId + "/thumbnail", byte[].class);
        assertThat(thumbnail.getStatusCode()).isEqualTo(OK);
        assertThat(thumbnail.getHeaders().getContentType().toString()).isEqualTo("image/jpeg");
        assertThat(thumbnail.getHeaders().getCacheControl()).contains("immutable");
        BufferedImage small = ImageIO.read(new ByteArrayInputStream(thumbnail.getBody()));
        assertThat(small.getWidth()).isEqualTo(640);
        assertThat(small.getHeight()).isEqualTo(400);
        assertThat(thumbnail.getBody().length).as("much smaller than the photo").isLessThan(original.length / 2);

        assertThat(rest.getForObject("/api/photos/" + photoId, byte[].class)).isEqualTo(original);
        // Made when the photo was uploaded
        assertThat(carPhotoRepository.findById(photoId).orElseThrow().getThumbnail()).isNotEmpty();
    }

    @Test
    void aHugePictureIsReadAtAboutTheThumbnailsSize() throws IOException {
        // Every 3rd pixel is read (1667 x 1000), so the whole 5000 x 3000 picture is never in memory
        String photoId = addPhoto(image(5000, 3000, "png", false));

        BufferedImage small = ImageIO.read(new ByteArrayInputStream(
                rest.getForObject("/api/photos/" + photoId + "/thumbnail", byte[].class)));
        assertThat(small.getWidth()).isEqualTo(640);
        assertThat(small.getHeight()).isEqualTo(384);
    }

    @Test
    void aPhotoThatIsSmallAlreadyIsUsedAsItIs() throws IOException {
        byte[] small = image(300, 200, "png", false);
        String photoId = addPhoto(small);

        ResponseEntity<byte[]> thumbnail = rest.getForEntity("/api/photos/" + photoId + "/thumbnail", byte[].class);
        assertThat(thumbnail.getStatusCode()).isEqualTo(OK);
        assertThat(thumbnail.getHeaders().getContentType().toString()).isEqualTo("image/png");
        assertThat(thumbnail.getBody()).isEqualTo(small);
    }

    @Test
    void aFileJavaCannotReadIsUsedAsItIs() {
        // JPEG's first bytes and nothing else, which is all the server checks when a photo is uploaded
        String photoId = addPhoto(JPEG);

        ResponseEntity<byte[]> thumbnail = rest.getForEntity("/api/photos/" + photoId + "/thumbnail", byte[].class);
        assertThat(thumbnail.getStatusCode()).isEqualTo(OK);
        assertThat(thumbnail.getBody()).isEqualTo(JPEG);
    }

    @Test
    void aPictureWithTooManyPixelsIsNotOpened() throws IOException {
        // About 42 million pixels in a few KB: opening it as a picture would take far more memory than the file
        byte[] huge = image(7000, 6000, "png", false, BufferedImage.TYPE_BYTE_GRAY);
        assertThat(huge.length).isLessThan(5 * 1024 * 1024);
        String photoId = addPhoto(huge);

        ResponseEntity<byte[]> thumbnail = rest.getForEntity("/api/photos/" + photoId + "/thumbnail", byte[].class);
        assertThat(thumbnail.getStatusCode()).isEqualTo(OK);
        assertThat(thumbnail.getBody()).isEqualTo(huge);
    }

    @Test
    void aPhotoFromBeforeThumbnailsExistedGetsItsCopyWhenFirstAsked() throws IOException {
        String photoId = addPhoto(image(1600, 1000, "jpg", true));
        CarPhoto photo = carPhotoRepository.findById(photoId).orElseThrow();
        photo.setThumbnail(null);
        carPhotoRepository.save(photo);

        ResponseEntity<byte[]> thumbnail = rest.getForEntity("/api/photos/" + photoId + "/thumbnail", byte[].class);
        assertThat(thumbnail.getStatusCode()).isEqualTo(OK);
        assertThat(ImageIO.read(new ByteArrayInputStream(thumbnail.getBody())).getWidth()).isEqualTo(640);
        assertThat(carPhotoRepository.findById(photoId).orElseThrow().getThumbnail()).isEqualTo(thumbnail.getBody());
    }

    @Test
    void thereIsNoThumbnailOfAPhotoThatDoesNotExist() {
        assertThat(rest.getForEntity("/api/photos/no-such-photo/thumbnail", String.class).getStatusCode())
                .isEqualTo(NOT_FOUND);
    }

    // A car with a real photo uploaded after listing it with the 10-byte one; returns the new photo's id
    private String addPhoto(byte[] image) {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("1000.00"));
        ResponseEntity<CarResponse> car = uploadPhotos(seller, carId, image);
        assertThat(car.getStatusCode()).isEqualTo(OK);
        return car.getBody().getPhotoIds().getLast();
    }

    private static byte[] image(int width, int height, String format, boolean noisy) throws IOException {
        return image(width, height, format, noisy, BufferedImage.TYPE_INT_RGB);
    }

    // A picture of the size asked for. noisy ones have random speckles, so the file is not tiny.
    private static byte[] image(int width, int height, String format, boolean noisy, int type) throws IOException {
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
