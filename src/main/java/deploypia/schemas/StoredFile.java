package deploypia.schemas;

public final class StoredFile {
    public final String id, url, type, name, folder, createdAt;
    public final long size;
    public final Integer width, height;

    public StoredFile(String id, String url, long size, String type, String name, String folder, Integer width, Integer height, String createdAt) {
        this.id = id; this.url = url; this.size = size; this.type = type; this.name = name; this.folder = folder;
        this.width = width; this.height = height; this.createdAt = createdAt;
    }
}
