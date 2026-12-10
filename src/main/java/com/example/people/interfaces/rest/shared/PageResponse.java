package com.example.people.interfaces.rest.shared;

import com.example.people.application.shared.PageResult;
import java.util.List;
import java.util.function.Function;

/** Página na resposta da API (spec, formato de página). */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <R, T> PageResponse<T> from(PageResult<R> result, Function<? super R, ? extends T> mapper) {
        PageResult<T> mapped = result.map(mapper);
        return new PageResponse<>(mapped.content(), mapped.page(), mapped.size(), mapped.totalElements(),
                mapped.totalPages());
    }
}
