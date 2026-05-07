package com.ppt.api.dto.response;

import java.util.List;

/**
 * 分页结果包装 DTO
 */
public class PagedResponse<T> {

    private long total;
    private int page;
    private int size;
    private List<T> items;

    public static <T> PagedResponse<T> of(long total, int page, int size, List<T> items) {
        PagedResponse<T> r = new PagedResponse<>();
        r.total = total;
        r.page = page;
        r.size = size;
        r.items = items;
        return r;
    }

    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
    public List<T> getItems() { return items; }
    public void setItems(List<T> items) { this.items = items; }
}
