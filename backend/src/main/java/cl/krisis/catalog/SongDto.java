package cl.krisis.catalog;

public record SongDto(String id, String title, String artist, String album, String genre,
                      String coverUrl, String audioSource, int durationSeconds) {}
