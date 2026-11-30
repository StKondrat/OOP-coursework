package kondrat.service;

import kondrat.model.AggregatedRecord;
import kondrat.source.ApiSource;
import kondrat.storage.RecordStorage;
import kondrat.storage.WriteMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Aggregator {
    private static final Logger log = LoggerFactory.getLogger(Aggregator.class);
    private final Map<String, ApiSource> sources;
    private final RecordStorage storage;

    public Aggregator(List<ApiSource> sources, RecordStorage storage) {
        Map<String, ApiSource> registry = new HashMap<>();
        for (ApiSource source : sources) {
            if (registry.putIfAbsent(source.name(), source) != null) {
                throw new IllegalArgumentException("Повторяющийся источник: " + source.name());
            }
        }
        this.sources = Map.copyOf(registry);
        this.storage = storage;
    }

    public int poll(Map<String, Map<String, String>> requests, WriteMode mode)
            throws IOException, InterruptedException {
        if (requests.isEmpty()) {
            throw new IllegalArgumentException("Необходимо выбрать хотя бы один источник");
        }
        for (String name : requests.keySet()) {
            if (!sources.containsKey(name)) {
                throw new IllegalArgumentException("Неизвестный источник: " + name);
            }
        }

        List<AggregatedRecord> records = new ArrayList<>();
        for (var request : requests.entrySet()) {
            ApiSource source = sources.get(request.getKey());
            log.info("[START] {} params={}", source.name(), request.getValue());
            String result = "ERROR";
            try {
                List<AggregatedRecord> fetched = source.fetch(request.getValue());
                records.addAll(fetched);
                result = "OK records=" + fetched.size();
            } catch (InterruptedException exception) {
                result = "INTERRUPTED";
                throw exception;
            } catch (HttpTimeoutException exception) {
                result = "TIMEOUT message=" + exception.getMessage();
                throw exception;
            } catch (IOException | IllegalArgumentException exception) {
                result = "ERROR type=" + exception.getClass().getSimpleName()
                        + " message=" + exception.getMessage();
                throw exception;
            } finally {
                log.info("[END] {} params={} {}", source.name(), request.getValue(), result);
            }
        }
        storage.write(records, mode);
        return records.size();
    }

    public List<AggregatedRecord> read() throws IOException {
        return storage.read();
    }

    public List<AggregatedRecord> read(String source) throws IOException {
        return storage.read().stream()
                .filter(record -> record.source().equals(source))
                .toList();
    }
}
