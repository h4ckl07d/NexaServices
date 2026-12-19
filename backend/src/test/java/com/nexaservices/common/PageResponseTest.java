package com.nexaservices.common;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageResponseTest {

    @Test
    void calculatesPageMetadataAndCopiesContent() {
        var source = new java.util.ArrayList<>(List.of("a", "b"));

        var page = PageResponse.of(source, 0, 2, 3);
        source.add("c");

        assertThat(page.content()).containsExactly("a", "b");
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isFalse();
    }

    @Test
    void emptyResultIsBothFirstAndLastPage() {
        var page = PageResponse.of(List.of(), 0, 20, 0);

        assertThat(page.totalPages()).isZero();
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isTrue();
    }

    @Test
    void rejectsInvalidPageSize() {
        assertThatThrownBy(() -> PageResponse.of(List.of(), 0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
