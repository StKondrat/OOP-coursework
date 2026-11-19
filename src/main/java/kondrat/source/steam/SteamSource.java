package kondrat.source.steam;

import com.fasterxml.jackson.databind.ObjectMapper;
import kondrat.http.HttpTextClient;
import kondrat.model.AggregatedRecord;
import kondrat.source.ApiSource;

import java.io.IOException;
import java.net.URI;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class SteamSource implements ApiSource {
    private final HttpTextClient http;
    private final ObjectMapper mapper;

    public SteamSource(HttpTextClient http, ObjectMapper mapper) {
        this.http = http;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "steam";
    }

    @Override
    public List<AggregatedRecord> fetch(Map<String, String> params)
            throws IOException, InterruptedException {
        for (String key : params.keySet()) {
            if (!key.equals("appid") && !key.equals("count") && !key.equals("maxlength")) {
                throw new IllegalArgumentException("Неизвестный параметр Steam: " + key);
            }
        }

        int appid;
        int count;
        int maxlength;
        try {
            appid = Integer.parseInt(params.getOrDefault("appid", "570"));
            count = Integer.parseInt(params.getOrDefault("count", "5"));
            maxlength = Integer.parseInt(params.getOrDefault("maxlength", "300"));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("appid, count и maxlength должны быть целыми числами", exception);
        }
        if (appid <= 0 || count <= 0 || maxlength < 0) {
            throw new IllegalArgumentException("appid и count должны быть положительными, maxlength — неотрицательным");
        }

        URI uri = URI.create("https://api.steampowered.com/ISteamNews/GetNewsForApp/v2/"
                + "?appid=" + appid + "&count=" + count + "&maxlength=" + maxlength);
        String json = http.get(uri);
        SteamResponse response = mapper.readValue(json, SteamResponse.class);
        if (response == null || response.appnews() == null
                || response.appnews().appid() == null || response.appnews().appid() != appid
                || response.appnews().newsitems() == null) {
            throw new IOException("Некорректный ответ Steam");
        }

        Instant fetchedAt = Instant.now();
        Map<String, String> requestParams = Map.of(
                "appid", Integer.toString(appid),
                "count", Integer.toString(count),
                "maxlength", Integer.toString(maxlength)
        );
        List<AggregatedRecord> records = new ArrayList<>();
        for (SteamResponse.NewsItem news : response.appnews().newsitems()) {
            if (news == null || news.gid() == null || news.title() == null
                    || news.url() == null || news.date() == null) {
                throw new IOException("В ответе Steam отсутствуют обязательные поля новости");
            }
            String publishedAt;
            try {
                publishedAt = Instant.ofEpochSecond(news.date()).toString();
            } catch (DateTimeException exception) {
                throw new IOException("Некорректная дата новости Steam", exception);
            }
            Map<String, String> values = Map.of(
                    "appid", Integer.toString(appid),
                    "gid", news.gid(),
                    "title", news.title(),
                    "url", news.url(),
                    "author", Objects.toString(news.author(), ""),
                    "contents", Objects.toString(news.contents(), ""),
                    "date", publishedAt,
                    "feed", Objects.toString(news.feedname(), "")
            );
            records.add(new AggregatedRecord(name(), requestParams, fetchedAt, values));
        }
        return List.copyOf(records);
    }
}
