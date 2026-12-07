package com.incidentops.ai;

import java.util.*;

/** Tiny JSON parser used only by these tests so they need no libraries. */
final class MiniJson {
    private final String s; private int i;
    private MiniJson(String s) { this.s = s; }
    static Object parse(String text) { MiniJson p = new MiniJson(text); Object v = p.value(); p.ws(); if (p.i != text.length()) throw new IllegalArgumentException("trailing data"); return v; }
    @SuppressWarnings("unchecked") static Map<String, Object> object(String text) { return (Map<String, Object>) parse(text); }
    private void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
    private Object value() {
        ws(); char c = s.charAt(i);
        if (c == '{') { i++; Map<String, Object> m = new LinkedHashMap<>(); ws(); if (s.charAt(i) == '}') { i++; return m; }
            while (true) { ws(); String k = str(); ws(); i++; m.put(k, value()); ws(); if (s.charAt(i++) == '}') return m; } }
        if (c == '[') { i++; List<Object> l = new ArrayList<>(); ws(); if (s.charAt(i) == ']') { i++; return l; }
            while (true) { l.add(value()); ws(); if (s.charAt(i++) == ']') return l; } }
        if (c == '"') return str();
        int j = i; while (i < s.length() && ",]} \n".indexOf(s.charAt(i)) < 0) i++;
        String lit = s.substring(j, i); if (lit.equals("true")) return true; if (lit.equals("false")) return false; if (lit.equals("null")) return null;
        return Double.parseDouble(lit);
    }
    private String str() {
        i++; StringBuilder b = new StringBuilder();
        while (s.charAt(i) != '"') { char c = s.charAt(i++); if (c == '\\') { char n = s.charAt(i++); switch (n) { case 'n' -> b.append('\n'); case 'r' -> b.append('\r'); case 't' -> b.append('\t');
            case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; } default -> b.append(n); } } else b.append(c); }
        i++; return b.toString();
    }
}
