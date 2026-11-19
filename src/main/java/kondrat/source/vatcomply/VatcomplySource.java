package kondrat.source.vatcomply;

import com.fasterxml.jackson.databind.ObjectMapper;
import kondrat.http.HttpTextClient;
import kondrat.model.AggregatedRecord;
import kondrat.source.ApiSource;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class VatcomplySource implements ApiSource {
    private final HttpTextClient http;
    private final ObjectMapper mapper;

    public VatcomplySource(HttpTextClient http, ObjectMapper mapper) {
        this.http = http;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "vatcomply";
    }

    @Override
    public List<AggregatedRecord> fetch(Map<String, String> params)
            throws IOException, InterruptedException {
        for (String key : params.keySet()) {
            if (!key.equals("base")) {
                throw new IllegalArgumentException("Неизвестный параметр VATcomply: " + key);
            }
        }

        String base = params.getOrDefault("base", "USD").toUpperCase(Locale.ROOT);
        if (!base.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("base должен содержать три латинские буквы");
        }

        URI uri = URI.create("https://api.vatcomply.com/rates?base=" + base);
        String json = http.get(uri);
        VatcomplyResponse response = mapper.readValue(json, VatcomplyResponse.class);

        if (response == null || response.date() == null || response.rates() == null
                || !base.equals(response.base())) {
            throw new IOException("Некорректный ответ VATcomply");
        }

        Instant fetchedAt = Instant.now();
        Map<String, String> requestParams = Map.of("base", base);
        List<AggregatedRecord> records = new ArrayList<>();

        for (var entry : response.rates().entrySet()) {
            if (entry.getValue() == null) {
                throw new IOException("В ответе VATcomply отсутствует курс " + entry.getKey());
            }
            Map<String, String> values = Map.of(
                    "date", response.date(),
                    "base", response.base(),
                    "currency", entry.getKey(),
                    "rate", entry.getValue().toPlainString()
            );
            records.add(new AggregatedRecord(name(), requestParams, fetchedAt, values));
        }

        return List.copyOf(records);
    }
}
