package kondrat.storage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import kondrat.model.AggregatedRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class JsonStorage implements RecordStorage {
    private final Path path;
    private final ObjectMapper mapper;

    public JsonStorage(Path path, ObjectMapper mapper) {
        this.path = path.toAbsolutePath();
        this.mapper = mapper;
    }

    @Override
    public void write(List<AggregatedRecord> records, WriteMode mode) throws IOException {
        Objects.requireNonNull(mode, "Режим записи обязателен");
        List<AggregatedRecord> result = new ArrayList<>();
        if (mode == WriteMode.APPEND && Files.exists(path) && Files.size(path) > 0) {
            result.addAll(read());
        }
        result.addAll(records);
        String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
        Files.createDirectories(path.getParent());
        Files.writeString(path, json, StandardCharsets.UTF_8);
    }

    @Override
    public List<AggregatedRecord> read() throws IOException {
        String json = Files.readString(path, StandardCharsets.UTF_8);
        List<AggregatedRecord> records = mapper.readValue(json, new TypeReference<List<AggregatedRecord>>() {});
        if (records == null || records.contains(null)) {
            throw new IOException("JSON-файл должен содержать массив записей");
        }
        return List.copyOf(records);
    }
}
