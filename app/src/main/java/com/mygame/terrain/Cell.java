package com.mygame.terrain;

import com.jme3.math.Vector3f;

/**
 * Immutable voxel-grid coordinates shared by world and gameplay states.
 */
public final class Cell {
    public final int x, y, z;

    public Cell(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static Cell at(Vector3f v) {
        return new Cell(VoxelScale.cell(v.x), VoxelScale.cell(v.y), VoxelScale.cell(v.z));
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Cell)) return false;
        Cell c = (Cell) o;
        return x == c.x && y == c.y && z == c.z;
    }

    @Override
    public int hashCode() {
        return (x * 73856093) ^ (y * 19349663) ^ (z * 83492791);
    }
}
