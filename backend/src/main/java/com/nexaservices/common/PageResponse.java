package com.nexaservices.common;

import java.util.List;

/**
 * Generic pagination response wrapper.
 * Used to return paginated lists with metadata.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static <T> PageResponse<T> of(
            List<T> content,
            int page,
            int size,
            long totalElements
    ) {
        int totalPages = (int) Math.ceil((double) totalElements / size);
        boolean first = page == 0;
        boolean last = page >= totalPages - 1;

        return new PageResponse<>(
                content,
                page,
                size,
                totalElements,
                totalPages,
                first,
                last
        );
    }
}
