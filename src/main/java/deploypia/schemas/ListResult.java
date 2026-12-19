package deploypia.schemas;

import java.util.List;

public final class ListResult {
    public final List<StoredFile> items;
    public final long total, limit, offset;

    public ListResult(List<StoredFile> items, long total, long limit, long offset) {
        this.items = items; this.total = total; this.limit = limit; this.offset = offset;
    }
}
