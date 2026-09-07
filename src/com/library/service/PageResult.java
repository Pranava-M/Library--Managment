package com.library.service;

import java.util.List;

/** One page of results plus the totals needed to render a pager. */
public class PageResult<T> {

    private final List<T> items;
    private final int page;
    private final int pageSize;
    private final int totalItems;

    public PageResult(List<T> items, int page, int pageSize, int totalItems) {
        this.items = items;
        this.page = page;
        this.pageSize = pageSize;
        this.totalItems = totalItems;
    }

    public List<T> items() { return items; }
    public int page() { return page; }
    public int pageSize() { return pageSize; }
    public int totalItems() { return totalItems; }

    public int totalPages() { return Math.max(1, (int) Math.ceil(totalItems / (double) pageSize)); }
    public boolean hasPrevious() { return page > 1; }
    public boolean hasNext() { return page < totalPages(); }
    public boolean isEmpty() { return items.isEmpty(); }

    public int firstIndex() { return totalItems == 0 ? 0 : (page - 1) * pageSize + 1; }
    public int lastIndex() { return Math.min(totalItems, page * pageSize); }
}
