package app.services;

import java.util.List;

/**
 * Wrapper for paginated search results
 */
public class SearchResult<T> {
    private final List<T> results;
    private final long totalCount;
    private final int page;
    private final int pageSize;
    
    public SearchResult(List<T> results, long totalCount, int page, int pageSize) {
        this.results = results;
        this.totalCount = totalCount;
        this.page = page;
        this.pageSize = pageSize;
    }
    
    public List<T> getResults() {
        return results;
    }
    
    public long getTotalCount() {
        return totalCount;
    }
    
    public int getPage() {
        return page;
    }
    
    public int getPageSize() {
        return pageSize;
    }
    
    public int getTotalPages() {
        return (int) Math.ceil((double) totalCount / pageSize);
    }
    
    public boolean hasNext() {
        return page < getTotalPages() - 1;
    }
    
    public boolean hasPrevious() {
        return page > 0;
    }
}
