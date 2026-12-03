package kondrat.cli;

import kondrat.storage.FileFormat;
import kondrat.storage.WriteMode;

import java.nio.file.Path;
import java.util.List;

public record CliOptions(
        Command command,
        FileFormat format,
        WriteMode mode,
        Path file,
        List<String> sources,
        String source
) {}
