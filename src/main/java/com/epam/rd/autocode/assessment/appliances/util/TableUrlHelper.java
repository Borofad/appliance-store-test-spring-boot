package com.epam.rd.autocode.assessment.appliances.util;

import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/** Builds list-page sort and pagination URLs while preserving all active filter parameters. */
@Component("tableUrl")
public class TableUrlHelper {

    public String sort(String url, String field, String currentSortField, String currentSortDir,
                       int size, Map<String, String> filterParams) {
        String nextDir = field.equals(currentSortField) && "asc".equals(currentSortDir) ? "desc" : "asc";
        return build(url, 0, size, field, nextDir, filterParams);
    }

    public String page(String url, int page, int size, String sortField, String sortDir,
                       Map<String, String> filterParams) {
        return build(url, page, size, sortField, sortDir, filterParams);
    }

    private String build(String url, int page, int size, String sortField, String sortDir,
                         Map<String, String> filterParams) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(url)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sortField", sortField)
                .queryParam("sortDir", sortDir);
        if (filterParams != null) {
            filterParams.forEach((key, value) -> {
                if (value != null && !value.isBlank()) {
                    builder.queryParam(key, value);
                }
            });
        }
        return builder.encode().toUriString();
    }
}