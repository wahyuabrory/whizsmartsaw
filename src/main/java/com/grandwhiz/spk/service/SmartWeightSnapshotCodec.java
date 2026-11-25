package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.CriterionWeightRow;
import com.grandwhiz.spk.util.DataAccessException;
import java.util.ArrayList;
import java.util.List;

/**
 * Encoder/decoder JSON ringan tanpa dependensi eksternal untuk snapshot bobot SMART
 * agar hasil perhitungan periode historis dapat direkonstruksi tepat sesuai kondisi saat dihitung.
 */
public final class SmartWeightSnapshotCodec {

    private SmartWeightSnapshotCodec() {
    }

    public static String encode(List<CriterionWeightRow> weights) {
        if (weights == null || weights.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < weights.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            CriterionWeightRow row = weights.get(i);
            Criterion c = row.getCriterion();
            sb.append('{')
                    .append("\"criterionId\":").append(c.getId()).append(',')
                    .append("\"code\":\"").append(escapeJson(c.getCode())).append("\",")
                    .append("\"name\":\"").append(escapeJson(c.getName())).append("\",")
                    .append("\"type\":\"").append(c.getType().getCode()).append("\",")
                    .append("\"rawWeight\":").append(row.getRawWeight()).append(',')
                    .append("\"normalizedWeight\":").append(row.getNormalizedWeight())
                    .append('}');
        }
        sb.append(']');
        return sb.toString();
    }

    public static List<Criterion> decode(String json) {
        if (json == null || json.isBlank()) {
            throw new DataAccessException("Snapshot bobot SMART kosong");
        }
        Parser parser = new Parser(json.trim());
        return parser.parseArray();
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        return sb.toString();
    }

    private static final class Parser {
        private final String src;
        private int pos;

        Parser(String src) {
            this.src = src;
        }

        List<Criterion> parseArray() {
            List<Criterion> list = new ArrayList<>();
            skipWs();
            expect('[');
            skipWs();
            if (peek() == ']') {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseCriterionObject());
                skipWs();
                if (peek() == ',') {
                    pos++;
                    skipWs();
                } else if (peek() == ']') {
                    pos++;
                    break;
                } else {
                    throw new DataAccessException("Format JSON snapshot bobot SMART tidak valid di posisi " + pos);
                }
            }
            return list;
        }

        private Criterion parseCriterionObject() {
            skipWs();
            expect('{');
            Criterion criterion = new Criterion();
            criterion.setActive(true);
            skipWs();
            if (peek() == '}') {
                pos++;
                return criterion;
            }
            while (true) {
                String key = parseString();
                skipWs();
                expect(':');
                skipWs();
                switch (key) {
                    case "criterionId" -> criterion.setId(Long.parseLong(parseNumberToken()));
                    case "code" -> criterion.setCode(parseString());
                    case "name" -> criterion.setName(parseString());
                    case "type" -> criterion.setType(CriterionType.fromCode(parseString()));
                    case "rawWeight" -> criterion.setRawWeight(Double.parseDouble(parseNumberToken()));
                    case "normalizedWeight" -> criterion.setNormalizedWeight(Double.parseDouble(parseNumberToken()));
                    default -> skipValue();
                }
                skipWs();
                if (peek() == ',') {
                    pos++;
                    skipWs();
                } else if (peek() == '}') {
                    pos++;
                    break;
                } else {
                    throw new DataAccessException("Format objek snapshot bobot SMART tidak valid di posisi " + pos);
                }
            }
            return criterion;
        }

        private String parseString() {
            skipWs();
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < src.length()) {
                char ch = src.charAt(pos++);
                if (ch == '"') {
                    return sb.toString();
                }
                if (ch == '\\') {
                    if (pos >= src.length()) {
                        throw new DataAccessException("Escape JSON terpotong");
                    }
                    char esc = src.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > src.length()) {
                                throw new DataAccessException("Unicode escape JSON tidak lengkap");
                            }
                            sb.append((char) Integer.parseInt(src.substring(pos, pos + 4), 16));
                            pos += 4;
                        }
                        default -> throw new DataAccessException("Karakter escape JSON tidak valid: \\" + esc);
                    }
                } else {
                    sb.append(ch);
                }
            }
            throw new DataAccessException("String JSON tidak tertutup");
        }

        private String parseNumberToken() {
            skipWs();
            int start = pos;
            while (pos < src.length()) {
                char ch = src.charAt(pos);
                if ((ch >= '0' && ch <= '9') || ch == '-' || ch == '+' || ch == '.' || ch == 'e' || ch == 'E') {
                    pos++;
                } else {
                    break;
                }
            }
            if (start == pos) {
                throw new DataAccessException("Angka JSON diharapkan di posisi " + pos);
            }
            return src.substring(start, pos);
        }

        private void skipValue() {
            skipWs();
            char ch = peek();
            if (ch == '"') {
                parseString();
            } else if (ch == '{') {
                pos++;
                int depth = 1;
                while (pos < src.length() && depth > 0) {
                    char c = src.charAt(pos++);
                    if (c == '"') {
                        pos--;
                        parseString();
                    } else if (c == '{') {
                        depth++;
                    } else if (c == '}') {
                        depth--;
                    }
                }
            } else if (ch == '[') {
                pos++;
                int depth = 1;
                while (pos < src.length() && depth > 0) {
                    char c = src.charAt(pos++);
                    if (c == '"') {
                        pos--;
                        parseString();
                    } else if (c == '[') {
                        depth++;
                    } else if (c == ']') {
                        depth--;
                    }
                }
            } else {
                while (pos < src.length()) {
                    char c = src.charAt(pos);
                    if (c == ',' || c == '}' || c == ']' || Character.isWhitespace(c)) {
                        break;
                    }
                    pos++;
                }
            }
        }

        private void expect(char expected) {
            if (pos >= src.length() || src.charAt(pos) != expected) {
                throw new DataAccessException("Diharapkan '" + expected + "' pada JSON di posisi " + pos);
            }
            pos++;
        }

        private char peek() {
            if (pos >= src.length()) {
                throw new DataAccessException("Akhir JSON tak terduga");
            }
            return src.charAt(pos);
        }

        private void skipWs() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
                pos++;
            }
        }
    }
}
