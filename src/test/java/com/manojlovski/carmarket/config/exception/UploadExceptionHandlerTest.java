package com.manojlovski.carmarket.config.exception;

import org.apache.tomcat.util.http.fileupload.impl.FileSizeLimitExceededException;
import org.apache.tomcat.util.http.fileupload.impl.SizeLimitExceededException;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.assertj.core.api.Assertions.assertThat;

class UploadExceptionHandlerTest {

    private final UploadExceptionHandler handler = new UploadExceptionHandler(DataSize.ofMegabytes(55));

    @Test
    void namesTheLimitThatWasHit() {
        assertThat(handler.message(tooLarge(new FileSizeLimitExceededException("one file too large", 6_000_000, 5_242_880)),
                "/api/cars"))
                .isEqualTo("Each photo can be at most 5 MB");
        assertThat(handler.message(tooLarge(new SizeLimitExceededException("upload too large", 60_000_000, 57_671_680)),
                "/api/cars/abc/photos"))
                .isEqualTo("All photos together can be at most 55 MB");
    }

    @Test
    void aLogoIsToldTheLogosLimit() {
        assertThat(handler.message(tooLarge(new FileSizeLimitExceededException("one file too large", 6_000_000, 5_242_880)),
                "/api/customers/abc/logo"))
                .isEqualTo("The logo can be at most 2 MB");
    }

    // How Spring wraps what Tomcat throws when an upload is over a limit
    private static MaxUploadSizeExceededException tooLarge(Exception fromTomcat) {
        return new MaxUploadSizeExceededException(-1, new IllegalStateException(fromTomcat));
    }
}
