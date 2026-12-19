package com.nexaservices.common;

import java.util.List;
import java.util.Objects;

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
        Objects.requireNonNull(content, "content must not be null");
        if (page < 0) {
            throw new IllegalArgumentException("page must be zero or greater");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("size must be greater than zero");
        }
        if (totalElements < 0) {
            throw new IllegalArgumentException("totalElements must be zero or greater");
        }
        int totalPages = Math.toIntExact(totalElements / size + (totalElements % size == 0 ? 0 : 1));
        boolean first = page == 0;
        boolean last = totalPages == 0 || page >= totalPages - 1;

        return new PageResponse<>(
                List.copyOf(content),
                page,
                size,
                totalElements,
                totalPages,
                first,
                last
        );
    }
}
