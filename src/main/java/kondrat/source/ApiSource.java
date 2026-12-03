package kondrat.source;

import kondrat.model.AggregatedRecord;

import java.io.IOException;
import java.util.List;

public interface ApiSource {
    String name();

    List<AggregatedRecord> fetch() throws IOException, InterruptedException;
}
