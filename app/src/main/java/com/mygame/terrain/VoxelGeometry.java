package com.mygame.terrain;

import com.mygame.player.PlayerDimensions;

import com.jme3.math.Vector3f;

/**
 * Physical extents of the editable voxel shapes.
 */
public final class VoxelGeometry {
    public static final int WOOD_SLAB = 5;
    public static final int WOOD_RAMP = 7;
    public static final int PALE_PLANKS = 11;
    public static final int THATCH = 12;
    public static final int PALE_PLANK_SLAB = 13;
    public static final int THATCH_SLAB = 14;

    private VoxelGeometry() {
    }

    public static float height(int type) {
        return type == WOOD_SLAB || type == PALE_PLANK_SLAB || type == THATCH_SLAB ? VoxelScale.SIZE * .5f
                                                                                   : VoxelScale.SIZE;
    }

    public static boolean contains(int type, int x, int y, int z, Vector3f point) {
        if (type == 0) return false;
        float top = ramp(type) ? rampHeight(type, x, z, point.x, point.z) : height(type);
        return point.y >= VoxelScale.min(y) && point.y < VoxelScale.min(y) + top;
    }

    public static boolean intersects(int type, int x, int y, int z, Vector3f feet, float playerHeight) {
        if (type == 0) return false;
        float bx = VoxelScale.min(x), by = VoxelScale.min(y), bz = VoxelScale.min(z);
        if (!(feet.x + PlayerDimensions.RADIUS > bx && feet.x - PlayerDimensions.RADIUS < bx + VoxelScale.SIZE
                && feet.z + PlayerDimensions.RADIUS > bz
                && feet.z - PlayerDimensions.RADIUS < bz + VoxelScale.SIZE && feet.y + playerHeight > by))
            return false;
        float px = type == WOOD_RAMP + 1 ? feet.x - PlayerDimensions.RADIUS
                                         : feet.x + PlayerDimensions.RADIUS;
        float pz = type == WOOD_RAMP ? feet.z - PlayerDimensions.RADIUS : feet.z + PlayerDimensions.RADIUS;
        float top = ramp(type) ? rampHeight(type, x, z, px, pz) : height(type);
        return feet.y < by + top;
    }

    /**
     * Test the occupied portion of a voxel against an axis-aligned solid volume. Touching faces do not
     * overlap; ramps use their highest point within the overlap.
     */
    public static boolean intersectsBox(int type, int x, int y, int z, float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ) {
        if (type == 0) return false;
        float bx = VoxelScale.min(x), by = VoxelScale.min(y), bz = VoxelScale.min(z);
        float left = Math.max(bx, minX), right = Math.min(bx + VoxelScale.SIZE, maxX);
        float near = Math.max(bz, minZ), far = Math.min(bz + VoxelScale.SIZE, maxZ);
        if (left >= right || near >= far || maxY <= by) return false;
        float top = height(type);
        if (ramp(type)) {
            float px = type == WOOD_RAMP + 1 ? left : right;
            float pz = type == WOOD_RAMP ? near : far;
            top = rampHeight(type, x, z, px, pz);
        }
        return minY < by + top;
    }

    /**
     * Same conservative flying-enemy volume used by movement and placement.
     */
    public static boolean intersectsHornet(int type, int x, int y, int z, Vector3f center) {
        if (type == 0) return false;
        float radius = .38f, halfHeight = .32f;
        return x >= VoxelScale.cell(center.x - radius) && x <= VoxelScale.cell(center.x + radius)
                && y >= VoxelScale.cell(center.y - halfHeight) && y <= VoxelScale.cell(center.y + halfHeight)
                && z >= VoxelScale.cell(center.z - radius) && z <= VoxelScale.cell(center.z + radius)
                && center.y - halfHeight < VoxelScale.min(y) + height(type);
    }

    public static boolean ramp(int type) {
        return type >= WOOD_RAMP && type < WOOD_RAMP + 4;
    }

    public static boolean partial(int type) {
        return type == WOOD_SLAB || type == PALE_PLANK_SLAB || type == THATCH_SLAB || ramp(type);
    }

    public static float rampHeight(int type, int x, int z, float worldX, float worldZ) {
        float localX = Math.max(0, Math.min(VoxelScale.SIZE, worldX - VoxelScale.min(x)));
        float localZ = Math.max(0, Math.min(VoxelScale.SIZE, worldZ - VoxelScale.min(z)));
        switch (type - WOOD_RAMP) {
            case 0:
                return VoxelScale.SIZE - localZ;
            case 1:
                return VoxelScale.SIZE - localX;
            case 2:
                return localZ;
            case 3:
                return localX;
            default:
                throw new IllegalArgumentException("Not a ramp");
        }
    }
}
