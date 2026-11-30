package com.epam.rd.autocode.assessment.appliances.dto.filter;

import com.epam.rd.autocode.assessment.appliances.model.Category;
import com.epam.rd.autocode.assessment.appliances.model.PowerType;
import lombok.Data;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class ApplianceFilter {

    private String query;
    private String name;
    private String model;
    private String manufacturerName;
    private Category category;
    private PowerType powerType;
    private Integer minPower;
    private Integer maxPower;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    public void sanitize(int maxLength) {
        query = clamp(query, maxLength);
        name = clamp(name, maxLength);
        model = clamp(model, maxLength);
        manufacturerName = clamp(manufacturerName, maxLength);

        if (minPower != null && minPower < 0) minPower = 0;
        if (maxPower != null && maxPower < 0) maxPower = 0;
        if (minPrice != null && minPrice.signum() < 0) minPrice = BigDecimal.ZERO;
        if (maxPrice != null && maxPrice.signum() < 0) maxPrice = BigDecimal.ZERO;

        if (minPower != null && maxPower != null && minPower > maxPower) {
            Integer tmp = minPower;
            minPower = maxPower;
            maxPower = tmp;
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            BigDecimal tmp = minPrice;
            minPrice = maxPrice;
            maxPrice = tmp;
        }
    }

    public Map<String, String> toQueryParams() {
        Map<String, String> params = new LinkedHashMap<>();
        putIfPresent(params, "query", query);
        putIfPresent(params, "name", name);
        putIfPresent(params, "model", model);
        putIfPresent(params, "manufacturerName", manufacturerName);
        if (category != null) params.put("category", category.name());
        if (powerType != null) params.put("powerType", powerType.name());
        if (minPower != null) params.put("minPower", minPower.toString());
        if (maxPower != null) params.put("maxPower", maxPower.toString());
        if (minPrice != null) params.put("minPrice", minPrice.toPlainString());
        if (maxPrice != null) params.put("maxPrice", maxPrice.toPlainString());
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