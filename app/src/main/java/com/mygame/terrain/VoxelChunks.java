package com.mygame.terrain;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Node;
import com.rvandoosselaer.blocks.Block;
import com.rvandoosselaer.blocks.BlocksConfig;
import com.rvandoosselaer.blocks.Chunk;
import com.rvandoosselaer.blocks.ShapeIds;
import com.rvandoosselaer.blocks.shapes.Cube;
import com.simsilica.mathd.Vec3i;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Owns the render representation of the editable world on the render thread.
 */
public final class VoxelChunks {
    private static final int SIZE = 16;
    private final boolean bevelEnabled = Boolean
            .parseBoolean(System.getProperty("jaimecanopy.bevel", "true"));
    private final Map<Vec3i, Chunk> chunks = new HashMap<>();
    private final Map<Vec3i, Integer> partialCounts = new HashMap<>();
    private final Block[] types = new Block[14];
    private final Node root;
    private final FoliageDetails foliageDetails, warmFoliageDetails;
    private final AssetManager assets;
    private final boolean tropicalEnabled;
    private FoliageDetails tropicalFoliageDetails;
    private final CanopyVines canopyVines;

    /**
     * Configure Blocks with the game's own materials, without its bundled themes.
     */
    VoxelChunks(AssetManager assets, Node root, Material[] materials) {
        this(assets, root, materials, materials[0]);
    }

    VoxelChunks(AssetManager assets, Node root, Material[] materials, Material vineMaterial) {
        this.root = root;
        this.assets = assets;
        tropicalEnabled = Boolean.parseBoolean(System.getProperty("jaimecanopy.tropicalLeaves", "true"));
        canopyVines = new CanopyVines(vineMaterial);
        foliageDetails = new FoliageDetails(assets);
        warmFoliageDetails = new FoliageDetails(assets, true);
        BlocksConfig.initialize(assets, false);
        BlocksConfig config = BlocksConfig.getInstance();
        config.setChunkSize(new Vec3i(SIZE, SIZE, SIZE));
        config.setBlockScale(VoxelScale.SIZE);
        config.getShapeRegistry().register(ShapeIds.CUBE, new Cube());
        for (int i = 0; i < 4; i++) {
            String name = "jaimecanopy-" + i;
            config.getTypeRegistry().register(name, materials[i]);
            types[i] = Block.create(name, name);
        }
        config.getShapeRegistry().register("jaimecanopy-half-slab",
                new com.rvandoosselaer.blocks.shapes.Slab(0f, .5f));
        config.getTypeRegistry().register("jaimecanopy-4", materials[0]);
        types[4] = Block.create("wood-half-slab", "jaimecanopy-4");
        types[4].setShape("jaimecanopy-half-slab");
        config.getTypeRegistry().register("jaimecanopy-5",
                materials.length > 4 ? materials[4] : materials[0]);
        types[5] = Block.create("wood-planks", "jaimecanopy-5");
        com.rvandoosselaer.blocks.Direction[] directions = { com.rvandoosselaer.blocks.Direction.SOUTH,
                com.rvandoosselaer.blocks.Direction.EAST, com.rvandoosselaer.blocks.Direction.NORTH,
                com.rvandoosselaer.blocks.Direction.WEST };
        for (int i = 0; i < directions.length; i++) {
            String shape = "jaimecanopy-ramp-" + i;
            String type = "jaimecanopy-" + (6 + i);
            config.getShapeRegistry().register(shape,
                    new com.rvandoosselaer.blocks.shapes.Wedge(directions[i], false));
            config.getTypeRegistry().register(type, materials[0]);
            types[6 + i] = Block.create("wood-ramp-" + i, type);
            types[6 + i].setShape(shape);
        }
        for (int i = 0; i < 2; i++) {
            int index = 10 + i;
            String name = "jaimecanopy-" + index;
            config.getTypeRegistry().register(name,
                    materials.length > 5 + i ? materials[5 + i] : materials[0]);
            types[index] = Block.create(name, name);
        }
        for (int i = 0; i < 2; i++) {
            int index = 12 + i;
            String name = "jaimecanopy-" + index;
            config.getTypeRegistry().register(name,
                    materials.length > 5 + i ? materials[5 + i] : materials[0]);
            types[index] = Block.create(name, name);
            types[index].setShape("jaimecanopy-half-slab");
        }
    }

    /**
     * Remove the prior round's meshes and chunks.
     */
    void clear() {
        root.detachAllChildren();
        chunks.clear();
        partialCounts.clear();
    }

    /**
     * Update a block in storage; call rebuildAll after bulk generation.
     */
    public void set(int x, int y, int z, int type) {
        Vec3i key = chunkKey(x, y, z);
        Chunk chunk = chunks.get(key);
        if (chunk == null && type != 0) {
            chunk = Chunk.createAt(key);
            chunk.setChunkResolver(location -> Optional.ofNullable(chunks.get(location)));
            chunks.put(key, chunk);
        }
        if (chunk != null) {
            int lx = Math.floorMod(x, SIZE), ly = Math.floorMod(y, SIZE), lz = Math.floorMod(z, SIZE);
            Block previous = chunk.getBlock(lx, ly, lz);
            boolean wasPartial = partial(previous), isPartial = VoxelGeometry.partial(type);
            if (wasPartial != isPartial) {
                int count = partialCounts.getOrDefault(key, 0) + (isPartial ? 1 : -1);
                if (count == 0) partialCounts.remove(key);
                else partialCounts.put(key, count);
            }
            if (type == 0) chunk.removeBlock(lx, ly, lz);
            else chunk.addBlock(lx, ly, lz, types[type - 1]);
        }
    }

    private boolean partial(Block block) {
        if (block == null) return false;
        if (block == types[4]) return true;
        for (int i = 6; i < 10; i++) if (block == types[i]) return true;
        if (block == types[12] || block == types[13]) return true;
        return false;
    }

    private boolean partialNearby(Vec3i key) {
        for (int x = -1; x <= 1; x++)
            for (int y = -1; y <= 1; y++)
                for (int z = -1; z <= 1; z++)
                    if (partialCounts.containsKey(new Vec3i(key.x + x, key.y + y, key.z + z))) return true;
        return false;
    }

    /**
     * Create initial meshes after all neighbours have been populated.
     */
    public void rebuildAll() {
        for (Vec3i key : chunks.keySet()) rebuild(key);
    }

    /**
     * Rebuild the edited chunk and adjacent chunks whose boundary face changed.
     */
    public void rebuildAround(int x, int y, int z) {
        Vec3i c = chunkKey(x, y, z);
        // Hanging vines can depend on clearance up to four cells below their source.
        // The immediate upper neighbour is already rebuilt for a top-boundary edit.
        if (Math.floorMod(y, SIZE) >= SIZE - 4 && Math.floorMod(y, SIZE) != SIZE - 1)
            rebuild(new Vec3i(c.x, c.y + 1, c.z));
        if (bevelEnabled) {
            int[] dx = boundaryOffsets(x), dy = boundaryOffsets(y), dz = boundaryOffsets(z);
            for (int a : dx) for (int b : dy) for (int d : dz) rebuild(new Vec3i(c.x + a, c.y + b, c.z + d));
            return;
        }
        rebuild(c);
        if (Math.floorMod(x, SIZE) == 0) rebuild(new Vec3i(c.x - 1, c.y, c.z));
        if (Math.floorMod(x, SIZE) == SIZE - 1) rebuild(new Vec3i(c.x + 1, c.y, c.z));
        if (Math.floorMod(y, SIZE) == 0) rebuild(new Vec3i(c.x, c.y - 1, c.z));
        if (Math.floorMod(y, SIZE) == SIZE - 1) rebuild(new Vec3i(c.x, c.y + 1, c.z));
        if (Math.floorMod(z, SIZE) == 0) rebuild(new Vec3i(c.x, c.y, c.z - 1));
        if (Math.floorMod(z, SIZE) == SIZE - 1) rebuild(new Vec3i(c.x, c.y, c.z + 1));
    }

    private static int[] boundaryOffsets(int coordinate) {
        int local = Math.floorMod(coordinate, SIZE);
        return local == 0 ? new int[] { 0, -1 } : local == SIZE - 1 ? new int[] { 0, 1 } : new int[] { 0 };
    }

    private void rebuild(Vec3i key) {
        Chunk chunk = chunks.get(key);
        if (chunk == null) return;
        if (chunk.getNode() != null) chunk.getNode().removeFromParent();
        chunk.update();
        if (!chunk.isEmpty()) {
            Node meshNode = chunk.createNode(BlocksConfig.getInstance().getChunkMeshGenerator());
            if (bevelEnabled) {
                int ox = key.x * SIZE, oy = key.y * SIZE, oz = key.z * SIZE;
                WoodBevel.apply(meshNode, ox, oy, oz, SIZE, (x, y, z) -> {
                    int lx = x - ox, ly = y - oy, lz = z - oz;
                    Block block = lx >= 0 && lx < SIZE && ly >= 0 && ly < SIZE && lz >= 0 && lz < SIZE ? chunk
                            .getBlock(lx, ly, lz) : blockAt(x, y, z);
                    if (block == null) return 0;
                    for (int i = 0; i < types.length; i++) if (block == types[i]) return i + 1;
                    return 0;
                }, partialNearby(key));
            }
            projectSurfaceCoordinates(meshNode);
            // A leaf detail requires an exposed leaf voxel; if Blocks generated no
            // visible surface for that material, no decorative mesh can be needed.
            if (meshNode.getChild("jaimecanopy-2") != null) {
                FoliageDetails selected = foliageDetails;
                if (tropicalEnabled && tropicalRegion(key)) {
                    if (tropicalFoliageDetails == null)
                        tropicalFoliageDetails = new FoliageDetails(assets, false, true);
                    selected = tropicalFoliageDetails;
                }
                com.jme3.scene.Geometry detail = foliageDetail(key, chunk, types[2], selected);
                if (detail != null) meshNode.attachChild(detail);
            }
            if (meshNode.getChild("jaimecanopy-3") != null) {
                com.jme3.scene.Geometry warmDetail = foliageDetail(key, chunk, types[3], warmFoliageDetails);
                if (warmDetail != null) meshNode.attachChild(warmDetail);
            }
            if (meshNode.getChild("jaimecanopy-2") != null || meshNode.getChild("jaimecanopy-3") != null) {
                com.jme3.scene.Geometry vines = canopyVines.build(key.x * SIZE, key.y * SIZE, key.z * SIZE,
                        SIZE, new FoliageDetails.Surface() {
                            @Override
                            public boolean leaf(int x, int y, int z) {
                                Block block = chunk.getBlock(x - key.x * SIZE, y - key.y * SIZE,
                                        z - key.z * SIZE);
                                return block == types[2] || block == types[3];
                            }

                            @Override
                            public boolean empty(int x, int y, int z) {
                                return blockAt(x, y, z) == null;
                            }
                        });
                if (vines != null) meshNode.attachChild(vines);
            }
            root.attachChild(meshNode);
        } else chunk.setNode(null);
    }

    /**
     * Keep each roughly 24-metre region coherent across chunk heights and rebuilds.
     */
    private static boolean tropicalRegion(Vec3i key) {
        int x = Math.floorDiv(key.x, 3), z = Math.floorDiv(key.z, 3);
        return Math.floorMod(x * 7349 ^ z * 9176, 3) == 0;
    }

    private com.jme3.scene.Geometry foliageDetail(Vec3i key, Chunk chunk, Block leafType,
            FoliageDetails details) {
        return details.build(key.x * SIZE, key.y * SIZE, key.z * SIZE, SIZE, new FoliageDetails.Surface() {
            @Override
            public boolean leaf(int x, int y, int z) {
                return chunk.getBlock(x - key.x * SIZE, y - key.y * SIZE, z - key.z * SIZE) == leafType;
            }

            @Override
            public boolean empty(int x, int y, int z) {
                int lx = x - key.x * SIZE, ly = y - key.y * SIZE, lz = z - key.z * SIZE;
                if (lx >= 0 && lx < SIZE && ly >= 0 && ly < SIZE && lz >= 0 && lz < SIZE)
                    return chunk.getBlock(lx, ly, lz) == null;
                return blockAt(x, y, z) == null;
            }
        });
    }

    /**
     * Project textures in world coordinates so neighbouring blocks share the same texture scale.
     */
    private void projectSurfaceCoordinates(Node node) {
        com.jme3.math.Vector3f offset = node.getLocalTranslation();
        for (com.jme3.scene.Spatial spatial : node.getChildren()) {
            if (!(spatial instanceof com.jme3.scene.Geometry)) continue;
            boolean foliage = spatial.getName().equals("jaimecanopy-2")
                    || spatial.getName().equals("jaimecanopy-3");
            float tileSize = spatial.getName().equals("jaimecanopy-11")
                    || spatial.getName().equals("jaimecanopy-13") ? 1.4f : foliage ? 2f : 3f;
            com.jme3.scene.Geometry geometry = (com.jme3.scene.Geometry) spatial;
            com.jme3.scene.Mesh mesh = geometry.getMesh();
            boolean needsTangents = geometry.getMaterial().getTextureParam("NormalMap") != null;
            java.nio.FloatBuffer positions = mesh.getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Position);
            java.nio.FloatBuffer normals = mesh.getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Normal);
            java.nio.FloatBuffer uv = com.jme3.util.BufferUtils.createFloatBuffer(mesh.getVertexCount() * 2);
            java.nio.FloatBuffer tangent = needsTangents ? com.jme3.util.BufferUtils
                    .createFloatBuffer(mesh.getVertexCount() * 4) : null;
            for (int i = 0; i < mesh.getVertexCount(); i++) {
                float x = positions.get(i * 3) + offset.x;
                float y = positions.get(i * 3 + 1) + offset.y;
                float z = positions.get(i * 3 + 2) + offset.z;
                float nx = normals.get(i * 3);
                float ny = normals.get(i * 3 + 1);
                float nz = normals.get(i * 3 + 2);
                if (Math.abs(ny) > .5f) {
                    uv.put(x / tileSize).put(z / tileSize);
                    if (tangent != null && Math.abs(nx) > .01f) {
                        float inv = 1f / (float) Math.sqrt(nx * nx + ny * ny);
                        tangent.put(ny * inv).put(-nx * inv).put(0).put(-Math.signum(ny));
                    } else if (tangent != null) {
                        tangent.put(1).put(0).put(0).put(-Math.signum(ny));
                    }
                } else if (Math.abs(nx) > .5f) {
                    uv.put(z / tileSize).put(y / tileSize);
                    if (tangent != null) {
                        float inv = 1f / (float) Math.sqrt(nx * nx + nz * nz);
                        tangent.put(-nz * Math.signum(nx) * inv).put(0).put(Math.abs(nx) * inv)
                                .put(-Math.signum(nx));
                    }
                } else {
                    uv.put(x / tileSize).put(y / tileSize);
                    if (tangent != null) {
                        float inv = 1f / (float) Math.sqrt(nx * nx + nz * nz);
                        tangent.put(Math.abs(nz) * inv).put(0).put(-nx * Math.signum(nz) * inv)
                                .put(Math.signum(nz));
                    }
                }

            }
            uv.flip();
            mesh.clearBuffer(com.jme3.scene.VertexBuffer.Type.TexCoord);
            mesh.setBuffer(com.jme3.scene.VertexBuffer.Type.TexCoord, 2, uv);
            mesh.clearBuffer(com.jme3.scene.VertexBuffer.Type.Tangent);
            if (tangent != null) {
                tangent.flip();
                mesh.setBuffer(com.jme3.scene.VertexBuffer.Type.Tangent, 4, tangent);
            }
        }
    }

    private Block blockAt(int x, int y, int z) {
        Chunk chunk = chunks.get(chunkKey(x, y, z));
        return chunk == null ? null : chunk.getBlock(Math.floorMod(x, SIZE), Math.floorMod(y, SIZE),
                Math.floorMod(z, SIZE));
    }

    private Vec3i chunkKey(int x, int y, int z) {
        return new Vec3i(Math.floorDiv(x, SIZE), Math.floorDiv(y, SIZE), Math.floorDiv(z, SIZE));
    }
}
