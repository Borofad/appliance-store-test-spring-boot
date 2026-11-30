package com.epam.rd.autocode.assessment.appliances.dto.filter;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class ManufacturerFilter {

    private String query;
    private String name;
    private Boolean inUse;

    public void sanitize(int maxLength) {
        query = clamp(query, maxLength);
        name = clamp(name, maxLength);
    }

    public Map<String, String> toQueryParams() {
        Map<String, String> params = new LinkedHashMap<>();
        putIfPresent(params, "query", query);
        putIfPresent(params, "name", name);
        if (inUse != null) params.put("inUse", inUse.toString());
        return params;
    }

    private static String clamp(String value, int maxLength) {
        if (value == null) return null;
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private static void putIfPresent(Map<String, String> params, String key, String value) {
        if (value != null && !value.isBlank()) {
            params.put(key, value);
        }
    }
}