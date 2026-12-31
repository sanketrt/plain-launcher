package com.sanketrt.plain;

import java.util.List;

final class Slots {
    static final int MAX = 8;

    static void put(List<String> left, List<String> right, int side, int at, String key) {
        List<String> to = side == 0 ? left : right;
        List<String> from = left.contains(key) ? left : right.contains(key) ? right : null;
        if (at < to.size()) {
            String old = to.get(at);
            if (from != null) from.set(from.indexOf(key), old);
            to.set(at, key);
            return;
        }
        if (from != to && to.size() >= MAX) return;
        if (from != null) from.remove(key);
        to.add(key);
    }
}
