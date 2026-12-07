package com.manojlovski.carmarket.images;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

// What OpenAiImageCheck sends and how it reads the answer, against a stand-in for OpenAI on this computer
class OpenAiImageCheckTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};

    private HttpServer server;
    private volatile int status = 200;
    private volatile String answer;
    private volatile String sentBody;
    private volatile String sentAuthorization;
    private OpenAiImageCheck check;

    @BeforeEach
    void startFakeOpenAi() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/moderations", exchange -> {
            sentBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            sentAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        check = new OpenAiImageCheck("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/moderations",
                "test-key", 0.8, 0.4);
    }

    @AfterEach
    void stopFakeOpenAi() {
        server.stop(0);
    }

    @Test
    void sendsThePictureAsADataUrl() {
        answer = scores(0.01, 0.02);
        check.check(JPEG, "image/jpeg");

        assertThat(sentAuthorization).isEqualTo("Bearer test-key");
        assertThat(sentBody).contains("\"model\":\"omni-moderation-latest\"")
                .contains("\"type\":\"image_url\"")
                .contains("data:image/jpeg;base64," + Base64.getEncoder().encodeToString(JPEG));
    }

    @Test
    void theWorstScoreDecides() {
        answer = scores(0.01, 0.02);
        assertThat(check.check(JPEG, "image/jpeg")).isEqualTo(ImageCheck.Result.FINE);

        answer = scores(0.55, 0.02);
        assertThat(check.check(JPEG, "image/jpeg"))
                .isEqualTo(new ImageCheck.Result(ImageCheck.Verdict.DOUBTFUL, "sexual 0.55"));

        answer = scores(0.1, 0.93);
        assertThat(check.check(JPEG, "image/jpeg"))
                .isEqualTo(new ImageCheck.Result(ImageCheck.Verdict.REFUSED, "violence/graphic 0.93"));
    }

    @Test
    void noAnswerMeansNotChecked() {
        status = 500;
        answer = "{\"error\":{\"message\":\"down\"}}";
        assertThat(check.check(JPEG, "image/jpeg").verdict()).isEqualTo(ImageCheck.Verdict.NOT_CHECKED);

        status = 200;
        answer = "{\"results\":[]}";
        assertThat(check.check(JPEG, "image/jpeg").verdict()).isEqualTo(ImageCheck.Verdict.NOT_CHECKED);
    }

    // An answer as OpenAI gives it, with the text-only categories there too (they aren't used for pictures)
    private static String scores(double sexual, double graphic) {
        return """
                {"id":"modr-1","model":"omni-moderation-latest","results":[{"flagged":false,
                 "categories":{},
                 "category_scores":{"sexual":%s,"sexual/minors":0.0,"harassment":0.9,"violence":0.01,
                  "violence/graphic":%s,"self-harm":0.0,"self-harm/intent":0.0,"self-harm/instructions":0.0}}]}
                """.formatted(sexual, graphic);
    }
}
