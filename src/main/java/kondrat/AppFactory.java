package kondrat;

import com.fasterxml.jackson.databind.ObjectMapper;
import kondrat.cli.CliParser;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import kondrat.http.HttpTextClient;
import kondrat.http.JdkHttpTextClient;
import kondrat.source.ApiSource;
import kondrat.source.steam.SteamSource;
import kondrat.source.itunes.ItunesSource;
import kondrat.service.Aggregator;
import kondrat.source.vatcomply.VatcomplySource;
import kondrat.storage.JsonStorage;
import kondrat.storage.CsvStorage;
import kondrat.storage.FileFormat;
import kondrat.storage.RecordStorage;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public class AppFactory implements AutoCloseable {
    private final HttpClient client;
    private final ObjectMapper mapper;

    public AppFactory() {
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public CliParser createCliParser() {
        return new CliParser();
    }

    private ApiSource createVatcomplySource() {
        HttpTextClient http = new JdkHttpTextClient(client);
        return new VatcomplySource(http, mapper);
    }

    private ApiSource createItunesSource() {
        HttpTextClient http = new JdkHttpTextClient(client);
        return new ItunesSource(http, mapper);
    }

    private ApiSource createSteamSource() {
        HttpTextClient http = new JdkHttpTextClient(client);
        return new SteamSource(http, mapper);
    }

    private RecordStorage createStorage(Path path, FileFormat format) {
        return switch (format) {
            case JSON -> new JsonStorage(path, mapper);
            case CSV -> new CsvStorage(path, mapper);
        };
    }

    public Aggregator createAggregator(Path path, FileFormat format) {
        return new Aggregator(
                List.of(createVatcomplySource(), createItunesSource(), createSteamSource()),
                createStorage(path, format)
        );
    }

    @Override
    public void close() {
        client.close();
    }
}
