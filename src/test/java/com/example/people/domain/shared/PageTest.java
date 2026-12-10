package com.example.people.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PageTest {

    @Test
    void totalPagesRoundsUp() {
        assertThat(new Page<>(List.of("a"), 0, 20, 41).totalPages()).isEqualTo(3);
        assertThat(new Page<>(List.of("a"), 0, 20, 40).totalPages()).isEqualTo(2);
    }

    @Test
    void emptyPageKeepsRequest() {
        Page<String> empty = Page.empty(new PageRequest(2, 10));

        assertThat(empty.content()).isEmpty();
        assertThat(empty.page()).isEqualTo(2);
        assertThat(empty.size()).isEqualTo(10);
        assertThat(empty.totalElements()).isZero();
        assertThat(empty.totalPages()).isZero();
    }

    @Test
    void mapKeepsPagination() {
        Page<Integer> mapped = new Page<>(List.of("a", "bb"), 1, 2, 5).map(String::length);

        assertThat(mapped).isEqualTo(new Page<>(List.of(1, 2), 1, 2, 5));
    }
}
