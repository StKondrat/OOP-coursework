package kondrat.cli;

import kondrat.storage.FileFormat;
import kondrat.storage.WriteMode;

import java.nio.file.Path;
import java.util.Map;

public record CliOptions(
        Command command,
        FileFormat format,
        WriteMode mode,
        Path file,
        Map<String, Map<String, String>> requests,
        String source
) {}
