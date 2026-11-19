package kondrat.http;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class JdkHttpTextClient implements HttpTextClient {
    private final HttpClient client;

    public JdkHttpTextClient(HttpClient client) {
        this.client = client;
    }

    @Override
    public String get(URI uri) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );

        int status = response.statusCode();

        if (status < 200 || status >= 300) {
            throw new IOException("API вернул HTTP-код " + status);
        }

        return response.body();
    }
}