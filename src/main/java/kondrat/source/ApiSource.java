package kondrat.source;

import kondrat.model.AggregatedRecord;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public interface ApiSource {
    String name();

    List<AggregatedRecord> fetch(Map<String, String> params) throws IOException, InterruptedException;
}
