package kondrat.cli;

import kondrat.storage.FileFormat;
import kondrat.storage.WriteMode;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class CliParser {
    public CliOptions parse(String[] args) {
        if (args.length == 0 || args[0].equals("help")) {
            if (args.length > 1) {
                throw new IllegalArgumentException("Команда help не принимает параметры");
            }
            return new CliOptions(Command.HELP, null, null, null, List.of(), null);
        }
        Command command = switch (args[0]) {
            case "poll" -> Command.POLL;
            case "show" -> Command.SHOW;
            default -> throw new IllegalArgumentException("Неизвестная команда: " + args[0]);
        };

        Map<String, String> options = parseOptions(args);

        FileFormat format = parseFormat(options);
        Path file = Path.of(options.getOrDefault("file", "data." + format.name().toLowerCase(Locale.ROOT)));
        return command == Command.SHOW
                ? parseShow(options, format, file)
                : parsePoll(options, format, file);
    }

    private FileFormat parseFormat(Map<String, String> options) {
        try {
            return FileFormat.valueOf(required(options, "format").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Необходимо указать --format=json или --format=csv", exception);
        }
    }

    private CliOptions parseShow(Map<String, String> options, FileFormat format, Path file) {
        if (options.containsKey("sources") || options.containsKey("mode")) {
            throw new IllegalArgumentException("Команда show принимает только --format, --file и --source");
        }
        String source = options.get("source");
        if (source != null && source.isBlank()) {
            throw new IllegalArgumentException("Имя источника не должно быть пустым");
        }
        return new CliOptions(Command.SHOW, format, null, file, List.of(), source);
    }

    private CliOptions parsePoll(Map<String, String> options, FileFormat format, Path file) {
        if (options.containsKey("source")) {
            throw new IllegalArgumentException("Для команды poll используется --sources, а не --source");
        }
        WriteMode mode;
        try {
            mode = WriteMode.valueOf(required(options, "mode").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Необходимо указать --mode=create или --mode=append", exception);
        }
        List<String> sources = parseSources(required(options, "sources"));
        return new CliOptions(Command.POLL, format, mode, file, sources, null);
    }

    private Map<String, String> parseOptions(String[] args) {
        Map<String, String> options = new HashMap<>();
        Set<String> allowed = Set.of("sources", "format", "mode", "file", "source");
        for (int i = 1; i < args.length; i++) {
            String argument = args[i];
            int separator = argument.indexOf('=');
            if (!argument.startsWith("--") || separator <= 2 || separator == argument.length() - 1) {
                throw new IllegalArgumentException("Ожидается параметр --имя=значение: " + argument);
            }
            String name = argument.substring(2, separator);
            String value = argument.substring(separator + 1);
            if (!allowed.contains(name)) {
                throw new IllegalArgumentException("Неизвестный параметр: --" + name);
            }
            if (options.putIfAbsent(name, value) != null) {
                throw new IllegalArgumentException("Параметр повторяется: --" + name);
            }
        }
        return options;
    }

    private List<String> parseSources(String sources) {
        Set<String> names = new LinkedHashSet<>();
        for (String name : sources.split(",", -1)) {
            String source = name.strip();
            if (source.isEmpty() || !names.add(source)) {
                throw new IllegalArgumentException("Список --sources содержит пустое или повторяющееся имя");
            }
        }
        return List.copyOf(names);
    }

    private String required(Map<String, String> options, String name) {
        String value = options.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Обязательный параметр: --" + name);
        }
        return value;
    }

    public String usage() {
        return """
                Опрос API:
                  poll --sources=steam,itunes,vatcomply --format=json --mode=create
                Дозапись в файл CSV:
                  poll --sources=vatcomply --format=csv --mode=append --file=data.csv
                Просмотр файла без опроса API:
                  show --format=json --file=data.json
                Просмотр записей одного источника:
                  show --format=json --file=data.json --source=steam
                Справка: help
                Источники: steam, itunes, vatcomply.
                Источники используют параметры запросов по умолчанию.
                Без --file используется data.json или data.csv согласно формату.
                """;
    }
}
