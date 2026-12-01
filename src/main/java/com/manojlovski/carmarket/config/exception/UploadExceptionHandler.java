package com.manojlovski.carmarket.config.exception;

import com.manojlovski.carmarket.service.impl.CarPhotoServiceImpl;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.io.IOException;

@RestControllerAdvice
public class UploadExceptionHandler {

    // Spring rejects a file over spring.servlet.multipart.max-file-size before our code runs. Answer with the
    // same kind of error as everything else (413 and a message), instead of a 500.
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public void handleTooLarge(HttpServletResponse response) throws IOException {
        response.sendError(HttpStatus.PAYLOAD_TOO_LARGE.value(),
                "Each photo can be at most " + CarPhotoServiceImpl.MAX_PHOTO_MEGABYTES + " MB");
    }
}
