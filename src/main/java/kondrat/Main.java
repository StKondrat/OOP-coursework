package kondrat;

import kondrat.cli.CliOptions;
import kondrat.cli.CliParser;
import kondrat.cli.Command;
import kondrat.model.AggregatedRecord;
import kondrat.service.Aggregator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        try (AppFactory factory = new AppFactory()) {
            CliParser parser = factory.createCliParser();
            CliOptions options = parser.parse(args);
            if (options.command() == Command.HELP) {
                System.out.print(parser.usage());
                return;
            }

            Aggregator aggregator = factory.createAggregator(options.file(), options.format());
            if (options.command() == Command.POLL) {
                int count = aggregator.poll(optiпше ons.requests(), options.mode());
                System.out.println("Записано новых записей: " + count);
                System.out.println("Файл: " + options.file());
            } else {
                List<AggregatedRecord> records = options.source() == null
                        ? aggregator.read()
                        : aggregator.read(options.source());
                for (AggregatedRecord record : records) {
                    System.out.println(record);
                }
                System.out.println("Всего записей: " + records.size());
            }
        } catch (IllegalArgumentException | IOException exception) {
            log.error("Ошибка: {}. Справка: help", exception.getMessage());
            System.exit(1);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.error("Получение данных прервано");
            System.exit(1);
        }
    }
}
