package kondrat.cli;

import kondrat.storage.FileFormat;
import kondrat.storage.WriteMode;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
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
            return new CliOptions(Command.HELP, null, null, null, Map.of(), null);
        }
        Command command = switch (args[0]) {
            case "poll" -> Command.POLL;
            case "show" -> Command.SHOW;
            default -> throw new IllegalArgumentException("Неизвестная команда: " + args[0]);
        };

        Map<String, String> options = new LinkedHashMap<>();
        List<String> parameters = new ArrayList<>();
        Set<String> allowed = Set.of("sources", "format", "mode", "file", "source", "param");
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
            if (name.equals("param")) {
                parameters.add(value);
            } else if (options.putIfAbsent(name, value) != null) {
                throw new IllegalArgumentException("Параметр повторяется: --" + name);
            }
        }

        FileFormat format;
        try {
            format = FileFormat.valueOf(required(options, "format").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Необходимо указать --format=json или --format=csv", exception);
        }
        Path file = Path.of(options.getOrDefault("file", "data." + format.name().toLowerCase(Locale.ROOT)));
        if (command == Command.SHOW) {
            if (options.containsKey("sources") || options.containsKey("mode") || !parameters.isEmpty()) {
                throw new IllegalArgumentException("Команда show принимает только --format, --file и --source");
            }
            String source = options.get("source");
            if (source != null && source.isBlank()) {
                throw new IllegalArgumentException("Имя источника не должно быть пустым");
            }
            return new CliOptions(command, format, null, file, Map.of(), source);
        }

        if (options.containsKey("source")) {
            throw new IllegalArgumentException("Для команды poll используется --sources, а не --source");
        }
        WriteMode mode;
        try {
            mode = WriteMode.valueOf(required(options, "mode").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Необходимо указать --mode=create или --mode=append", exception);
        }
        Map<String, Map<String, String>> requests = parseRequests(required(options, "sources"), parameters);
        return new CliOptions(command, format, mode, file, requests, null);
    }

    private Map<String, Map<String, String>> parseRequests(String sources, List<String> parameters) {
        Map<String, Map<String, String>> requests = new LinkedHashMap<>();
        for (String name : sources.split(",", -1)) {
            String source = name.strip();
            if (source.isEmpty() || requests.putIfAbsent(source, new LinkedHashMap<>()) != null) {
                throw new IllegalArgumentException("Список --sources содержит пустое или повторяющееся имя");
            }
        }
        for (String parameter : parameters) {
            int separator = parameter.indexOf('=');
            int dot = parameter.indexOf('.');
            if (dot <= 0 || separator <= dot + 1) {
                throw new IllegalArgumentException("Ожидается --param=источник.параметр=значение");
            }
            String source = parameter.substring(0, dot);
            String key = parameter.substring(dot + 1, separator);
            String value = parameter.substring(separator + 1);
            Map<String, String> sourceParams = requests.get(source);
            if (sourceParams == null) {
                throw new IllegalArgumentException("Параметры переданы для невыбранного источника: " + source);
            }
            if (sourceParams.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Повторяющийся параметр: " + source + "." + key);
            }
        }
        requests.replaceAll((_, params) -> Map.copyOf(params));
        return Collections.unmodifiableMap(requests);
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
                Параметры API и путь к файлу:
                  poll --sources=vatcomply --format=csv --mode=append --file=data.csv --param=vatcomply.base=EUR
                Просмотр файла без опроса API:
                  show --format=json --file=data.json
                Просмотр записей одного источника:
                  show --format=json --file=data.json --source=steam
                Параметр с пробелами передаётся одним аргументом:
                  poll --sources=itunes --format=json --mode=create "--param=itunes.term=Pink Floyd"
                Справка: help
                Источники: steam, itunes, vatcomply.
                Параметры: steam.appid/count/maxlength; itunes.term/country/limit; vatcomply.base.
                Без --file используется data.json или data.csv согласно формату.
                """;
    }
}
