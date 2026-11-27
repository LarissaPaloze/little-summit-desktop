package br.com.littlesummit.desktop.util;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Conversões de JsonNode para objetos e leitura de números digitados nos formulários.
 */
public final class JsonUtil {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private JsonUtil() { }

    public static <T> List<T> toList(JsonNode array, Class<T> type) {
        List<T> list = new ArrayList<>();
        if (array != null && array.isArray()) {
            for (JsonNode n : array) list.add(MAPPER.convertValue(n, type));
        }
        return list;
    }

    public static List<JsonNode> toNodes(JsonNode array) {
        List<JsonNode> list = new ArrayList<>();
        if (array != null && array.isArray()) array.forEach(list::add);
        return list;
    }

    /** Aceita "1,5" ou "1.5". Lança NumberFormatException se inválido. */
    public static BigDecimal parseDecimal(String text) {
        return new BigDecimal(text.trim().replace(",", "."));
    }

    public static String format(BigDecimal value) {
        return value == null ? "-" : value.stripTrailingZeros().toPlainString();
    }
}
