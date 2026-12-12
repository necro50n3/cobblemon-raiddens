package com.necro.raid.dens.common.util;

import kotlin.Pair;

public class SpiralUtils {
    public static Pair<Integer, Integer> spiral(int index, int startX, int startZ) {
        if (index == 0) return new Pair<>(startX, startZ);

        int k = (int) Math.ceil((Math.sqrt(index + 1) - 1) / 2);
        int side = 2 * k;
        int start = (2 * k - 1) * (2 * k - 1);
        int t = index - start;

        int x;
        int z;

        if (t < side) {
            x = k;
            z = -k + t;
        }
        else if (t < 2 * side) {
            x = k - (t - side);
            z = k;
        }
        else if (t < 3 * side) {
            x = -k;
            z = k - (t - 2 * side);
        }
        else {
            x = -k + (t - 3 * side);
            z = -k;
        }

        return new Pair<>(startX + x, startZ + z);
    }
}
