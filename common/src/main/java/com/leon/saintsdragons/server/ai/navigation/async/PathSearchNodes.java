package com.leon.saintsdragons.server.ai.navigation.async;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.Arrays;

final class PathSearchNodes {
    static final int NONE = -1;
    private static final int MIN_CAPACITY = 64;

    private final Long2IntOpenHashMap ids;
    private long[] keys;
    private double[] scores;
    private int[] parents;
    private boolean[] closed;
    private int size;

    PathSearchNodes(int expectedNodes) {
        int capacity = Math.max(MIN_CAPACITY, expectedNodes);
        this.ids = new Long2IntOpenHashMap(capacity);
        this.ids.defaultReturnValue(NONE);
        this.keys = new long[capacity];
        this.scores = new double[capacity];
        this.parents = new int[capacity];
        this.closed = new boolean[capacity];
    }

    int find(long key) {
        return this.ids.get(key);
    }

    int intern(long key) {
        int id = this.ids.get(key);
        if (id != NONE) {
            return id;
        }
        id = this.size++;
        if (id == this.keys.length) {
            int capacity = this.keys.length * 2;
            this.keys = Arrays.copyOf(this.keys, capacity);
            this.scores = Arrays.copyOf(this.scores, capacity);
            this.parents = Arrays.copyOf(this.parents, capacity);
            this.closed = Arrays.copyOf(this.closed, capacity);
        }
        this.ids.put(key, id);
        this.keys[id] = key;
        this.scores[id] = Double.POSITIVE_INFINITY;
        this.parents[id] = NONE;
        return id;
    }

    int size() {
        return this.size;
    }

    long key(int id) {
        return this.keys[id];
    }

    double score(int id) {
        return this.scores[id];
    }

    void setScore(int id, double score) {
        this.scores[id] = score;
    }

    int parent(int id) {
        return this.parents[id];
    }

    void setParent(int id, int parent) {
        this.parents[id] = parent;
    }

    void forget(int id) {
        this.scores[id] = Double.POSITIVE_INFINITY;
        this.parents[id] = NONE;
    }

    boolean isClosed(int id) {
        return this.closed[id];
    }

    boolean isClosedKey(long key) {
        int id = this.ids.get(key);
        return id != NONE && this.closed[id];
    }

    boolean close(int id) {
        if (this.closed[id]) {
            return false;
        }
        this.closed[id] = true;
        return true;
    }
}
