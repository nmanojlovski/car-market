package com.manojlovski.carmarket.config.exception;

import com.manojlovski.carmarket.service.impl.CarPhotoServiceImpl;
import com.manojlovski.carmarket.service.impl.CustomerServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.tomcat.util.http.fileupload.impl.FileSizeLimitExceededException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.io.IOException;

@RestControllerAdvice
public class UploadExceptionHandler {

    private final DataSize maxRequestSize;

    public UploadExceptionHandler(@Value("${spring.servlet.multipart.max-request-size}") DataSize maxRequestSize) {
        this.maxRequestSize = maxRequestSize;
    }

    // Spring rejects an upload over spring.servlet.multipart.max-file-size or max-request-size before our code
    // runs. Answer with the same kind of error as everything else (413 and a message), instead of a 500.
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public void handleTooLarge(MaxUploadSizeExceededException exception, HttpServletRequest request,
                               HttpServletResponse response) throws IOException {
        response.sendError(HttpStatus.PAYLOAD_TOO_LARGE.value(), message(exception, request.getRequestURI()));
    }

    // Which limit was hit: a company logo has its own, and for car photos Tomcat names it in the cause, either
    // one file being too large or the whole upload
    String message(MaxUploadSizeExceededException exception, String path) {
        if (path != null && path.endsWith("/logo")) {
            return CustomerServiceImpl.LOGO_TOO_LARGE;
        }
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof FileSizeLimitExceededException) {
                return "Each photo can be at most " + CarPhotoServiceImpl.MAX_PHOTO_MEGABYTES + " MB";
            }
        }
        return "All photos together can be at most " + maxRequestSize.toMegabytes() + " MB";
    }
}
