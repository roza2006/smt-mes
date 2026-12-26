package com.smtmes.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CamelCase {
    private CamelCase() {
    }

    public static Map<String, Object> map(Map<String, Object> source) {
        if (source == null) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        source.forEach((k, v) -> out.put(toCamel(k), v));
        return out;
    }

    public static List<Map<String, Object>> list(List<Map<String, Object>> source) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (source != null) {
            source.forEach(m -> out.add(map(m)));
        }
        return out;
    }

    private static String toCamel(String key) {
        if (key == null || !key.contains("_")) {
            return key;
        }
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : key.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else if (upper) {
                sb.append(Character.toUpperCase(c));
                upper = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
