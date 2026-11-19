package kondrat.storage;

import kondrat.model.AggregatedRecord;

import java.io.IOException;
import java.util.List;

public interface RecordStorage {
    void write(List<AggregatedRecord> records, WriteMode mode) throws IOException;

    List<AggregatedRecord> read() throws IOException;
}
