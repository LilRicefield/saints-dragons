package com.leon.saintsdragons.server.ai.navigation.async;

import java.util.Arrays;

final class PathSearchHeap {
    private static final int ARITY = 4;
    private static final int MIN_CAPACITY = 64;

    private int[] heap;
    private int[] positions;
    private double[] primary;
    private double[] secondary;
    private int size;

    PathSearchHeap(int expectedNodes) {
        int capacity = Math.max(MIN_CAPACITY, expectedNodes);
        this.heap = new int[capacity];
        this.positions = new int[capacity];
        Arrays.fill(this.positions, -1);
        this.primary = new double[capacity];
        this.secondary = new double[capacity];
    }

    boolean isEmpty() {
        return this.size == 0;
    }

    void push(int id, double primaryKey, double secondaryKey) {
        ensureId(id);
        this.primary[id] = primaryKey;
        this.secondary[id] = secondaryKey;
        int at = this.positions[id];
        if (at < 0) {
            if (this.size == this.heap.length) {
                this.heap = Arrays.copyOf(this.heap, this.heap.length * 2);
            }
            at = this.size++;
            this.heap[at] = id;
            this.positions[id] = at;
            siftUp(at);
            return;
        }
        siftUp(at);
        siftDown(this.positions[id]);
    }

    int pop() {
        int top = this.heap[0];
        this.positions[top] = -1;
        int last = this.heap[--this.size];
        if (this.size > 0) {
            this.heap[0] = last;
            this.positions[last] = 0;
            siftDown(0);
        }
        return top;
    }

    private boolean before(int a, int b) {
        int order = Double.compare(this.primary[a], this.primary[b]);
        if (order == 0) {
            order = Double.compare(this.secondary[a], this.secondary[b]);
        }
        return order < 0;
    }

    private void siftUp(int at) {
        int id = this.heap[at];
        while (at > 0) {
            int parentAt = (at - 1) / ARITY;
            int parent = this.heap[parentAt];
            if (!before(id, parent)) {
                break;
            }
            this.heap[at] = parent;
            this.positions[parent] = at;
            at = parentAt;
        }
        this.heap[at] = id;
        this.positions[id] = at;
    }

    private void siftDown(int at) {
        int id = this.heap[at];
        while (true) {
            int first = at * ARITY + 1;
            if (first >= this.size) {
                break;
            }
            int best = first;
            int end = Math.min(first + ARITY, this.size);
            for (int child = first + 1; child < end; child++) {
                if (before(this.heap[child], this.heap[best])) {
                    best = child;
                }
            }
            int bestId = this.heap[best];
            if (!before(bestId, id)) {
                break;
            }
            this.heap[at] = bestId;
            this.positions[bestId] = at;
            at = best;
        }
        this.heap[at] = id;
        this.positions[id] = at;
    }

    private void ensureId(int id) {
        if (id < this.positions.length) {
            return;
        }
        int capacity = this.positions.length;
        while (capacity <= id) {
            capacity *= 2;
        }
        int previous = this.positions.length;
        this.positions = Arrays.copyOf(this.positions, capacity);
        Arrays.fill(this.positions, previous, capacity, -1);
        this.primary = Arrays.copyOf(this.primary, capacity);
        this.secondary = Arrays.copyOf(this.secondary, capacity);
    }
}
