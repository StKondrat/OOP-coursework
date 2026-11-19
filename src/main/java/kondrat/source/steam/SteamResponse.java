package kondrat.source.steam;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SteamResponse(AppNews appnews) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AppNews(Integer appid, List<NewsItem> newsitems) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NewsItem(
            String gid,
            String title,
            String url,
            String author,
            String contents,
            Long date,
            String feedname
    ) {}
}
