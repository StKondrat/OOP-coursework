package kondrat.source.vatcomply;

import java.math.BigDecimal;
import java.util.Map;

public record VatcomplyResponse(
        String date,
        String base,
        Map<String, BigDecimal> rates
) {}
