package kondrat.source.itunes;

import com.fasterxml.jackson.databind.ObjectMapper;
import kondrat.http.HttpTextClient;
import kondrat.model.AggregatedRecord;
import kondrat.source.ApiSource;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ItunesSource implements ApiSource {
    private final HttpTextClient http;
    private final ObjectMapper mapper;

    public ItunesSource(HttpTextClient http, ObjectMapper mapper) {
        this.http = http;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "itunes";
    }

    @Override
    public List<AggregatedRecord> fetch(Map<String, String> params)
            throws IOException, InterruptedException {
        for (String key : params.keySet()) {
            if (!key.equals("term") && !key.equals("limit") && !key.equals("country")) {
                throw new IllegalArgumentException("Неизвестный параметр iTunes: " + key);
            }
        }

        String term = params.getOrDefault("term", "Metallica").strip();
        if (term.isBlank()) {
            throw new IllegalArgumentException("Поисковая фраза iTunes не должна быть пустой");
        }
        String country = params.getOrDefault("country", "US").toUpperCase(Locale.ROOT);
        if (!country.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("country должен содержать две латинские буквы");
        }
        int limit;
        try {
            limit = Integer.parseInt(params.getOrDefault("limit", "5"));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("limit должен быть целым числом от 1 до 200", exception);
        }
        if (limit < 1 || limit > 200) {
            throw new IllegalArgumentException("limit должен быть от 1 до 200");
        }

        String encodedTerm = URLEncoder.encode(term, StandardCharsets.UTF_8);
        URI uri = URI.create("https://itunes.apple.com/search?term=" + encodedTerm
                + "&entity=song&country=" + country + "&limit=" + limit);
        String json = http.get(uri);
        ItunesResponse response = mapper.readValue(json, ItunesResponse.class);
        if (response == null || response.resultCount() == null
                || response.resultCount() < 0 || response.results() == null) {
            throw new IOException("Некорректный ответ iTunes");
        }

        Instant fetchedAt = Instant.now();
        Map<String, String> requestParams = Map.of(
                "term", term, "country", country, "limit", Integer.toString(limit)
        );
        List<AggregatedRecord> records = new ArrayList<>();
        for (ItunesResponse.Track track : response.results()) {
            if (track == null || track.trackId() == null
                    || track.trackName() == null || track.artistName() == null) {
                throw new IOException("В ответе iTunes отсутствуют обязательные поля трека");
            }
            Map<String, String> values = Map.of(
                    "trackId", track.trackId().toString(),
                    "title", track.trackName(),
                    "artist", track.artistName(),
                    "album", Objects.toString(track.collectionName(), ""),
                    "releaseDate", Objects.toString(track.releaseDate(), ""),
                    "url", Objects.toString(track.trackViewUrl(), "")
            );
            records.add(new AggregatedRecord(name(), requestParams, fetchedAt, values));
        }
        return List.copyOf(records);
    }
}
