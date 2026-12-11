import java.util.List;

public interface SongCatalogClient {
    SongTrack searchTrackById(String trackId);
    List<SongTrack> searchTracksByQuery(String query);
    List<SongTrack> getCatalogTracks();
    boolean isAvailable();
}
