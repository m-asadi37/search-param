package org.example.searchparam;

/**
 * Pagination information.
 * <p>
 * Page is zero-based.
 */
public interface Pagination {
    int page();
    int size();
    default int offset() {
        return Math.multiplyExact(page(), size());
    }
}