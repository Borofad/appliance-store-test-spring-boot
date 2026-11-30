package com.epam.rd.autocode.assessment.appliances.dto.filter;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class OrderFilter {

    /** Allowed values: PENDING, APPROVED, CANCELLED (case-insensitive). */
    private String status;
    private String clientName;
    private String employeeName;
    private String applianceName;

    public void sanitize(int maxLength) {
        status = clamp(status, 20);
        clientName = clamp(clientName, maxLength);
        employeeName = clamp(employeeName, maxLength);
        applianceName = clamp(applianceName, maxLength);
    }

    public Map<String, String> toQueryParams() {
        Map<String, String> params = new LinkedHashMap<>();
        putIfPresent(params, "status", status);
        putIfPresent(params, "clientName", clientName);
        putIfPresent(params, "employeeName", employeeName);
        putIfPresent(params, "applianceName", applianceName);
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