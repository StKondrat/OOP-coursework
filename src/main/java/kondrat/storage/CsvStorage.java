package kondrat.storage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import kondrat.model.AggregatedRecord;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class CsvStorage implements RecordStorage {
    private static final List<String> HEADERS = List.of("source", "params", "fetchedAt", "values");
    private final Path path;
    private final ObjectMapper mapper;

    public CsvStorage(Path path, ObjectMapper mapper) {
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

        CSVFormat format = CSVFormat.RFC4180.builder()
                .setHeader(HEADERS.toArray(String[]::new))
                .get();
        StringWriter writer = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(writer, format)) {
            for (AggregatedRecord record : result) {
                printer.printRecord(
                        record.source(),
                        mapper.writeValueAsString(record.params()),
                        record.fetchedAt().toString(),
                        mapper.writeValueAsString(record.values())
                );
            }
        }
        Files.createDirectories(path.getParent());
        Files.writeString(path, writer.toString(), StandardCharsets.UTF_8);
    }

    @Override
    public List<AggregatedRecord> read() throws IOException {
        String csv = Files.readString(path, StandardCharsets.UTF_8);
        CSVFormat format = CSVFormat.RFC4180.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();
        List<AggregatedRecord> result = new ArrayList<>();
        try (CSVParser parser = format.parse(new StringReader(csv))) {
            if (!parser.getHeaderNames().equals(HEADERS)) {
                throw new IOException("Некорректные заголовки CSV-файла");
            }
            for (CSVRecord row : parser.getRecords()) {
                if (row.size() != HEADERS.size()) {
                    throw new IOException("CSV-запись должна содержать четыре поля");
                }
                Map<String, String> params = mapper.readValue(
                        row.get("params"), new TypeReference<Map<String, String>>() {}
                );
                Map<String, String> values = mapper.readValue(
                        row.get("values"), new TypeReference<Map<String, String>>() {}
                );
                if (params == null || values == null) {
                    throw new IOException("Поля params и values должны содержать JSON-объекты");
                }
                result.add(new AggregatedRecord(
                        row.get("source"), params, Instant.parse(row.get("fetchedAt")), values
                ));
            }
        } catch (UncheckedIOException exception) {
            throw new IOException("Не удалось прочитать CSV-файл", exception.getCause());
        } catch (DateTimeException | IllegalArgumentException exception) {
            throw new IOException("Некорректные данные CSV-файла", exception);
        }
        return List.copyOf(result);
    }
}
