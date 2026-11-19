package kondrat.model;

import java.time.Instant;
import java.util.Map;

public record AggregatedRecord(
        String source,
        Map<String, String> params,
        Instant fetchedAt,
        Map<String, String> values
) {}