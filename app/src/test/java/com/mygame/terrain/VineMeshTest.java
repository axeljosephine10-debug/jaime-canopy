package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.*;

import com.jme3.math.Vector3f;
import com.jme3.scene.VertexBuffer;
import java.nio.FloatBuffer;
import org.junit.jupiter.api.Test;

class VineMeshTest {
    private Vector3f center(FloatBuffer positions, int ring) {
        Vector3f result = new Vector3f();
        for (int j = 0; j < 8; j++) {
            int i = (ring * 9 + j) * 3;
            result.addLocal(positions.get(i), positions.get(i + 1), positions.get(i + 2));
        }
        return result.divideLocal(8f);
    }

    @Test
    void endsFollowAnchorsAndSlackBendsTheMiddle() {
        VineMesh mesh = new VineMesh();
        Vector3f start = new Vector3f(1, 4, 2), end = new Vector3f(9, 4, 2);
        mesh.update(start, end, 10);
        FloatBuffer positions = mesh.getFloatBuffer(VertexBuffer.Type.Position);
        assertTrue(center(positions, 0).distance(start) < .0001f);
        assertTrue(center(positions, 20).distance(end) < .0001f);
        assertTrue(center(positions, 10).y < 3.5f);
        mesh.update(start, end, 8);
        assertSame(positions, mesh.getFloatBuffer(VertexBuffer.Type.Position));
        assertEquals(4f, center(positions, 10).y, .0001f);
    }

    @Test
    void verticalAndDegenerateTethersHaveFiniteVerticesAndNormals() {
        VineMesh mesh = new VineMesh();
        for (Vector3f end : new Vector3f[] { new Vector3f(0, 5, 0), new Vector3f() }) {
            mesh.update(new Vector3f(), end, 0);
            for (VertexBuffer.Type type : new VertexBuffer.Type[] { VertexBuffer.Type.Position,
                    VertexBuffer.Type.Normal, VertexBuffer.Type.Tangent }) {
                FloatBuffer data = mesh.getFloatBuffer(type);
                for (int i = 0; i < data.limit(); i++) assertTrue(Float.isFinite(data.get(i)));
            }
        }
    }
}
