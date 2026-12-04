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
    public List<AggregatedRecord> fetch()
            throws IOException, InterruptedException {
        String term = "Ноггано";
        String country = "RU";
        int limit = 5;

        ItunesResponse response = loadResponse(term, country, limit);
        Map<String, String> requestParams = Map.of(
                "term", term, "country", country, "limit", Integer.toString(limit)
        );
        return toRecords(response, requestParams);
    }

    private ItunesResponse loadResponse(String term, String country, int limit)
            throws IOException, InterruptedException {
        String encodedTerm = URLEncoder.encode(term, StandardCharsets.UTF_8);
        URI uri = URI.create("https://itunes.apple.com/search?term=" + encodedTerm
                + "&entity=song&country=" + country + "&limit=" + limit);
        String json = http.get(uri);
        ItunesResponse response = mapper.readValue(json, ItunesResponse.class);
        if (response == null || response.resultCount() == null
                || response.resultCount() < 0 || response.results() == null) {
            throw new IOException("Некорректный ответ iTunes");
        }
        return response;
    }

    private List<AggregatedRecord> toRecords(ItunesResponse response, Map<String, String> requestParams)
            throws IOException {
        Instant fetchedAt = Instant.now();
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
