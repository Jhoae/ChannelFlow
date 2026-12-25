package com.channelflow.room;

public record DirectPair(long low, long high) {

    public DirectPair {
        if (low >= high) {
            throw new IllegalArgumentException("A direct room requires two distinct accounts in ascending order");
        }
    }

    public static DirectPair of(long first, long second) {
        return new DirectPair(Math.min(first, second), Math.max(first, second));
    }
}
