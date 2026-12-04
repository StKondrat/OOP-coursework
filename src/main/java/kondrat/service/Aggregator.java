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

    public int poll(List<String> sourceNames, WriteMode mode)
            throws IOException, InterruptedException {
        if (sourceNames.isEmpty()) {
            throw new IllegalArgumentException("Необходимо выбрать хотя бы один источник");
        }
        for (String name : sourceNames) {
            if (!sources.containsKey(name)) {
                throw new IllegalArgumentException("Неизвестный источник: " + name);
            }
        }

        List<AggregatedRecord> records = new ArrayList<>();
        for (String name : sourceNames) {
            records.addAll(fetchWithLogging(name));
        }
        storage.write(records, mode);
        return records.size();
    }

    private List<AggregatedRecord> fetchWithLogging(String name)
            throws IOException, InterruptedException {
        ApiSource source = sources.get(name);
        log.info("[START] {}", name);
        String result = "ERROR";
        try {
            List<AggregatedRecord> fetched = source.fetch();
            result = "OK records=" + fetched.size();
            return fetched;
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
            log.info("[END] {} {}", name, result);
        }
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
