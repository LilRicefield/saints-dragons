package com.leon.saintsdragons.client.renderer.membrane;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class MembraneDetail {
    static final int LEVELS = 3;
    private static final float LATTICE_TOLERANCE = 0.05f;
    private static final int MIN_MERGED_QUADS = 64;

    private MembraneDetail() {
    }

    static int[][] shapes(int[] topology, float[] positions) {
        int[][] shapes = new int[LEVELS][];
        Arrays.fill(shapes, topology);
        int[][] lattice = topology.length / 4 > MIN_MERGED_QUADS ? lattice(topology, positions) : null;
        if (lattice != null) {
            for (int level = 1; level < LEVELS; level++) {
                shapes[level] = merge(shapes[level - 1], lattice[0], lattice[1], 1 << level);
            }
        }
        return shapes;
    }

    static int[] vertices(int[] shape, int count) {
        boolean[] used = new boolean[count];
        int total = 0;
        for (int index : shape) {
            if (!used[index]) {
                used[index] = true;
                total++;
            }
        }
        int[] result = new int[total];
        int length = 0;
        for (int vertex = 0; vertex < count; vertex++) {
            if (used[vertex]) {
                result[length++] = vertex;
            }
        }
        return result;
    }

    private static int[][] lattice(int[] topology, float[] positions) {
        int first = 0;
        while (first < topology.length && topology[first + 2] == topology[first + 3]) {
            first += 4;
        }
        if (first == topology.length) {
            return null;
        }
        int origin = topology[first + 3];
        float[] across = step(positions, origin, topology[first]);
        float[] along = step(positions, origin, topology[first + 2]);
        float acrossLength = dot(across, across);
        float alongLength = dot(along, along);
        if (acrossLength < 1.0e-8f || alongLength < 1.0e-8f) {
            return null;
        }
        int count = positions.length / 3;
        int[] columns = new int[count];
        int[] rows = new int[count];
        for (int vertex = 0; vertex < count; vertex++) {
            float[] offset = step(positions, origin, vertex);
            int column = Math.round(dot(offset, across) / acrossLength);
            int row = Math.round(dot(offset, along) / alongLength);
            float x = offset[0] - column * across[0] - row * along[0];
            float y = offset[1] - column * across[1] - row * along[1];
            float z = offset[2] - column * across[2] - row * along[2];
            if (x * x + y * y + z * z > LATTICE_TOLERANCE * LATTICE_TOLERANCE) {
                return null;
            }
            columns[vertex] = column;
            rows[vertex] = row;
        }
        return new int[][]{columns, rows};
    }

    private static int[] merge(int[] quads, int[] columns, int[] rows, int span) {
        Map<Long, Integer> vertices = new HashMap<>();
        for (int vertex = 0; vertex < columns.length; vertex++) {
            vertices.put(key(columns[vertex], rows[vertex]), vertex);
        }
        Map<Long, List<Integer>> blocks = new LinkedHashMap<>();
        for (int offset = 0; offset < quads.length; offset += 4) {
            int column = Integer.MAX_VALUE;
            int row = Integer.MAX_VALUE;
            for (int corner = offset; corner < offset + 4; corner++) {
                column = Math.min(column, columns[quads[corner]]);
                row = Math.min(row, rows[quads[corner]]);
            }
            blocks.computeIfAbsent(key(Math.floorDiv(column, span), Math.floorDiv(row, span)), block -> new ArrayList<>()).add(offset);
        }
        int[] result = new int[quads.length];
        int length = 0;
        for (Map.Entry<Long, List<Integer>> block : blocks.entrySet()) {
            int column = (int) (block.getKey() >> 32) * span;
            int row = block.getKey().intValue() * span;
            Integer a = vertices.get(key(column + span, row));
            Integer b = vertices.get(key(column + span, row + span));
            Integer c = vertices.get(key(column, row + span));
            Integer d = vertices.get(key(column, row));
            if (a != null && b != null && c != null && d != null) {
                result[length++] = a;
                result[length++] = b;
                result[length++] = c;
                result[length++] = d;
            } else {
                for (int offset : block.getValue()) {
                    System.arraycopy(quads, offset, result, length, 4);
                    length += 4;
                }
            }
        }
        return Arrays.copyOf(result, length);
    }

    private static float[] step(float[] positions, int from, int to) {
        return new float[]{positions[to * 3] - positions[from * 3], positions[to * 3 + 1] - positions[from * 3 + 1],
                positions[to * 3 + 2] - positions[from * 3 + 2]};
    }

    private static float dot(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static long key(int column, int row) {
        return (long) column << 32 | row & 0xFFFFFFFFL;
    }
}
