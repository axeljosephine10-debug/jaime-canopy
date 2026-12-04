package com.mygame.terrain;

/**
 * Shared conversion between metres and the editable half-metre voxel grid.
 */
public final class VoxelScale {
    public static final float SIZE = .5f;
    public static final int PER_METRE = 2;

    private VoxelScale() {
    }

    public static int cell(float position) {
        return (int) Math.floor(position / SIZE);
    }

    public static float min(int cell) {
        return cell * SIZE;
    }

    public static float center(int cell) {
        return (cell + .5f) * SIZE;
    }
}
