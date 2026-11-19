package kondrat.source.itunes;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ItunesResponse(Integer resultCount, List<Track> results) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Track(
            Long trackId,
            String trackName,
            String artistName,
            String collectionName,
            String releaseDate,
            String trackViewUrl
    ) {}
}
