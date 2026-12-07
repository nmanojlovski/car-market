package com.manojlovski.carmarket.images;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// What R2ImageStorage sends, checked against a stand-in for R2 on this computer: the S3 requests R2 expects,
// with no checksum headers R2 might not take
class R2ImageStorageTest {

    private record Request(String method, String path, String query, Map<String, List<String>> headers, byte[] body) {
    }

    private HttpServer server;
    private final List<Request> requests = new ArrayList<>();
    private R2ImageStorage storage;

    @BeforeEach
    void startFakeR2() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] body = exchange.getRequestBody().readAllBytes();
            requests.add(new Request(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                    exchange.getRequestURI().getQuery(), Map.copyOf(exchange.getRequestHeaders()), body));
            byte[] answer = new byte[0];
            if ("GET".equals(exchange.getRequestMethod())) {
                answer = """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <ListBucketResult xmlns="http://s3.amazonaws.com/doc/2006-03-01/">
                          <Name>photos</Name><KeyCount>1</KeyCount><IsTruncated>false</IsTruncated>
                          <Contents><Key>cars/c1/p1.jpg</Key><LastModified>2026-11-30T10:15:00.000Z</LastModified><Size>10</Size></Contents>
                        </ListBucketResult>
                        """.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/xml");
            }
            int status = "DELETE".equals(exchange.getRequestMethod()) ? 204 : 200;
            exchange.sendResponseHeaders(status, answer.length == 0 ? -1 : answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
        storage = new R2ImageStorage("http://127.0.0.1:" + server.getAddress().getPort(), "key-id", "secret",
                "photos", "https://photos.example/");
    }

    @AfterEach
    void stopFakeR2() {
        server.stop(0);
    }

    @Test
    void storesAFileWithItsTypeAndCacheTime() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};
        storage.put("cars/c1/p1.jpg", jpeg, "image/jpeg");

        Request put = requests.getFirst();
        assertThat(put.method()).isEqualTo("PUT");
        assertThat(put.path()).isEqualTo("/photos/cars/c1/p1.jpg");
        assertThat(put.headers().get("Content-type")).containsExactly("image/jpeg");
        assertThat(put.headers().get("Cache-control")).containsExactly(R2ImageStorage.CACHE_CONTROL);
        assertThat(put.headers().get("Authorization").getFirst()).startsWith("AWS4-HMAC-SHA256 Credential=key-id/");
        assertThat(put.headers().keySet()).noneMatch(name -> name.toLowerCase().startsWith("x-amz-checksum"));
        assertThat(put.body()).isEqualTo(jpeg);
    }

    @Test
    void deletesEachFile() {
        storage.delete(List.of("cars/c1/p1.jpg", "cars/c1/p1-small.jpg"));

        assertThat(requests).extracting(Request::method).containsExactly("DELETE", "DELETE");
        assertThat(requests).extracting(Request::path).containsExactly("/photos/cars/c1/p1.jpg", "/photos/cars/c1/p1-small.jpg");
    }

    @Test
    void listsTheStoredFiles() {
        List<ImageStorage.StoredImage> images = new ArrayList<>();
        storage.forEach(images::add);

        assertThat(requests.getFirst().query()).contains("list-type=2");
        assertThat(images).containsExactly(
                new ImageStorage.StoredImage("cars/c1/p1.jpg", Instant.parse("2026-11-30T10:15:00Z")));
    }

    @Test
    void browsersLoadFilesFromThePublicAddress() {
        assertThat(storage.url("cars/c1/p1.jpg")).isEqualTo("https://photos.example/cars/c1/p1.jpg");
    }
}
