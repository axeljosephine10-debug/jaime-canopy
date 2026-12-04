package com.mygame;

import com.jme3.app.SimpleApplication;
import com.jme3.light.PointLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.math.Quaternion;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Sphere;
import com.jme3.shadow.PointLightShadowRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Owns decorative lanterns and their local, gently animated lights.
 */
final class LanternLighting {
    private static final float LIGHT_RADIUS = 7f;
    private static final float SHADOW_DISTANCE = 12f;
    private final SimpleApplication app;
    private PointLightShadowRenderer shadowRenderer;
    private final Node lanterns = new Node("lanterns");
    private final List<PointLight> lights = new ArrayList<>();
    private final ColorRGBA flickerColor = new ColorRGBA();
    private float time;
    private boolean marketEnabled, expansionEnabled, observatoryEnabled;
    private final Predicate<Vector3f> newFixtureClear;
    private final DynamicLanternPhysics.Voxels voxels;
    private DynamicLanternPhysics physics;
    private final boolean[] detached = new boolean[9], lost = new boolean[9];
    private final List<Vector3f> anchors = new ArrayList<>();
    private final List<SaveData.Lantern> pending = new ArrayList<>();

    LanternLighting(SimpleApplication app, PointLightShadowRenderer shadowRenderer) {
        this(app, shadowRenderer, point -> true, (x, y, z) -> 0);
    }

    LanternLighting(SimpleApplication app, PointLightShadowRenderer shadowRenderer,
            Predicate<Vector3f> newFixtureClear, DynamicLanternPhysics.Voxels voxels) {
        this.app = app;
        this.shadowRenderer = shadowRenderer;
        this.newFixtureClear = newFixtureClear;
        this.voxels = voxels;
    }

    /**
     * Rebinds the closest lantern when graphics settings replace shadow maps.
     *
     * @param replacement
     *            newly configured point shadow renderer
     */
    void replaceShadowRenderer(PointLightShadowRenderer replacement) {
        PointLight active = shadowRenderer.getLight();
        shadowRenderer.setLight(null);
        shadowRenderer = replacement;
        shadowRenderer.setLight(active);
    }

    /**
     * Called on the render thread with the detached model loaded by the worker.
     */
    void install(Spatial prototype, Predicate<Vector3f> support) {
        // The glTF glass texture is RGB and otherwise imports as fully opaque despite BLEND mode.
        prototype.depthFirstTraversal(spatial -> {
            if (!(spatial instanceof Geometry)) return;
            Geometry geometry = (Geometry) spatial;
            Material source = geometry.getMaterial();
            if (!"wooden_lantern_01_glass".equals(source.getName())) return;
            Material glass = source.clone();
            glass.setColor("BaseColor", new ColorRGBA(.95f, .94f, .88f, .22f));
            glass.getAdditionalRenderState().setBlendMode(com.jme3.material.RenderState.BlendMode.Alpha);
            glass.getAdditionalRenderState().setDepthWrite(false);
            geometry.setMaterial(glass);
            geometry.setQueueBucket(RenderQueue.Bucket.Transparent);
        });
        Material flame = new Material(app.getAssetManager(), "Common/MatDefs/Light/PBRLighting.j3md");
        flame.setColor("BaseColor", new ColorRGBA(1f, .32f, .035f, 1f));
        flame.setColor("Emissive", new ColorRGBA(1f, .28f, .025f, 1f));
        flame.setFloat("EmissivePower", 1.5f);
        flame.setFloat("EmissiveIntensity", 1f);
        flame.setFloat("Metallic", 0f);
        flame.setFloat("Roughness", .8f);
        float[][] positions = { { 10.5f, 14f, 1.3f }, { 26.4f, 14f, 2.7f }, { -20.6f, 14f, -21.3f },
                { 4.4f, 14f, 26.7f }, { 52.4f, 14f, 27.7f }, { 12.25f, 14f, -27.25f }, { 86f, 14f, 2.7f },
                { 6.25f, 14f, 71.25f }, { -68.25f, 24f, 4.75f } };
        for (float[] position : positions) {
            Node fixture = new Node("lantern fixture");
            Spatial model = prototype.clone(false);
            model.setLocalScale(1.5f);
            model.setShadowMode(RenderQueue.ShadowMode.Off);
            fixture.attachChild(model);
            Geometry glow = new Geometry("lantern glow", new Sphere(10, 12, .075f));
            glow.setMaterial(flame);
            glow.setLocalTranslation(0, .30f, 0);
            glow.setShadowMode(RenderQueue.ShadowMode.Off);
            fixture.attachChild(glow);
            fixture.setLocalTranslation(position[0], position[1], position[2]);
            anchors.add(fixture.getLocalTranslation().clone());
            fixture.setCullHint(Spatial.CullHint.Always);
            lanterns.attachChild(fixture);
            PointLight light = new PointLight(new Vector3f(position[0], position[1] + .42f, position[2]),
                    LIGHT_RADIUS);
            light.setColor(new ColorRGBA(2.2f, 1.05f, .34f, 1f));
            lights.add(light);
            app.getRootNode().addLight(light);
        }
        app.getRootNode().attachChild(lanterns);
        refresh(support, false);
        applyPending();
    }

    void setMarketEnabled(boolean enabled) {
        marketEnabled = enabled;
    }

    void setExpansionEnabled(boolean enabled) {
        expansionEnabled = enabled;
    }

    void setObservatoryEnabled(boolean enabled) {
        observatoryEnabled = enabled;
    }

    /**
     * Keep each fixture and its light attached to the voxel beneath it.
     */
    void refresh(Predicate<Vector3f> support) {
        refresh(support, true);
    }

    void refreshForLoad(Predicate<Vector3f> support) {
        refresh(support, false);
    }

    private boolean eligible(int i) {
        return i < 5 || (i == 5 && marketEnabled) || (i >= 6 && i < 8 && expansionEnabled)
                || (i == 8 && observatoryEnabled);
    }

    private void refresh(Predicate<Vector3f> support, boolean releaseUnsupported) {
        for (int i = 0; i < lights.size(); i++) {
            Spatial fixture = lanterns.getChild(i);
            if (detached[i]) {
                boolean show = eligible(i) && !lost[i];
                fixture.setCullHint(show ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
                lights.get(i).setEnabled(show);
                continue;
            }
            boolean hasSupport = support.test(anchors.get(i).add(0, -.02f, 0));
            boolean clear = i != 8 || newFixtureClear.test(anchors.get(i));
            if (releaseUnsupported && eligible(i) && !hasSupport
                    && fixture.getLocalCullHint() != Spatial.CullHint.Always) {
                detach(i, new Vector3f(), new Vector3f());
                continue;
            }
            boolean show = eligible(i) && hasSupport && clear;
            fixture.setCullHint(show ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
            lights.get(i).setEnabled(show);
        }
    }

    void voxelChanged(int x, int y, int z) {
        if (physics != null) physics.terrainChanged(x, y, z);
    }

    /**
     * A stable identifier for a lantern intersected by a swept banana.
     */
    static final class Hit {
        final int index;

        Hit(int index) {
            this.index = index;
        }
    }

    Hit hit(Vector3f point) {
        for (int i = 0; i < lights.size(); i++) {
            Spatial fixture = lanterns.getChild(i);
            if (fixture.getLocalCullHint() == Spatial.CullHint.Always) continue;
            if (fixture.getLocalTranslation().distanceSquared(point) > 1f) continue;
            Vector3f local = fixture.getLocalRotation().inverse()
                    .mult(point.subtract(fixture.getLocalTranslation()));
            if (Math.abs(local.x) <= .2f && Math.abs(local.z) <= .2f && local.y >= 0f && local.y <= .62f)
                return new Hit(i);
        }
        return null;
    }

    Node hitNode(Hit hit) {
        return (Node) lanterns.getChild(hit.index);
    }

    void strike(Hit hit, Vector3f contact, Vector3f bananaVelocity) {
        int i = hit.index;
        if (!detached[i]) detach(i, new Vector3f(), new Vector3f());
        if (lost[i]) return;
        Vector3f impulse = bananaVelocity.mult(.18f);
        // A little upward lift makes a banana hit readable and can knock a lamp over an edge.
        impulse.y = Math.max(.35f, impulse.y);
        physics.impulse(i, impulse, contact);
    }

    private void detach(int i, Vector3f linear, Vector3f angular) {
        if (physics == null) physics = new DynamicLanternPhysics(voxels);
        Spatial fixture = lanterns.getChild(i);
        Quaternion rotation = fixture.getLocalRotation().clone();
        Vector3f center = fixture.getLocalTranslation().add(rotation.mult(new Vector3f(0, .29f, 0)));
        physics.add(i, center, rotation, linear, angular);
        detached[i] = true;
        lost[i] = false;
        fixture.setCullHint(Spatial.CullHint.Inherit);
        lights.get(i).setEnabled(true);
    }

    /**
     * Return independent data even if the lantern models have not loaded yet.
     */
    List<SaveData.Lantern> snapshot() {
        List<SaveData.Lantern> result = new ArrayList<>();
        if (lights.isEmpty()) {
            result.addAll(pending);
            return result;
        }
        for (int i = 0; i < detached.length; i++) if (detached[i]) {
            if (lost[i]) result.add(new SaveData.Lantern(i, true, null, null, null, null));
            else {
                PhysicsRigidBody body = physics.body(i);
                result.add(new SaveData.Lantern(i, false, body.getPhysicsLocation(),
                        body.getPhysicsRotation(), body.getLinearVelocity(), body.getAngularVelocity()));
            }
        }
        return result;
    }

    void restore(List<SaveData.Lantern> states) {
        if (physics != null) physics.clear();
        java.util.Arrays.fill(detached, false);
        java.util.Arrays.fill(lost, false);
        pending.clear();
        pending.addAll(states);
        if (!lights.isEmpty()) applyPending();
    }

    private void applyPending() {
        if (pending.isEmpty()) return;
        for (SaveData.Lantern state : pending) {
            int i = state.id;
            detached[i] = true;
            lost[i] = state.lost;
            Spatial fixture = lanterns.getChild(i);
            fixture.setCullHint(state.lost ? Spatial.CullHint.Always : Spatial.CullHint.Inherit);
            lights.get(i).setEnabled(!state.lost);
            if (!state.lost) {
                if (physics == null) physics = new DynamicLanternPhysics(voxels);
                physics.add(i, state.center, state.rotation, state.linear, state.angular);
                syncFixture(i, state.center, state.rotation);
            }
        }
        pending.clear();
    }

    void reset() {
        if (physics != null) physics.clear();
        java.util.Arrays.fill(detached, false);
        java.util.Arrays.fill(lost, false);
        pending.clear();
        for (int i = 0; i < lights.size(); i++) {
            Spatial fixture = lanterns.getChild(i);
            fixture.setLocalTranslation(anchors.get(i));
            fixture.setLocalRotation(Quaternion.IDENTITY);
            fixture.setCullHint(Spatial.CullHint.Always);
            lights.get(i).setEnabled(false);
            lights.get(i).setPosition(anchors.get(i).add(0, .42f, 0));
        }
    }

    private void syncFixture(int i, Vector3f center, Quaternion rotation) {
        Spatial fixture = lanterns.getChild(i);
        fixture.setLocalRotation(rotation);
        fixture.setLocalTranslation(center.subtract(rotation.mult(new Vector3f(0, .29f, 0))));
        lights.get(i).setPosition(fixture.getLocalTranslation().add(rotation.mult(new Vector3f(0, .42f, 0))));
    }

    /**
     * Animate brightness and shadow only the closest lantern when the player is nearby.
     */
    void update(float dt, Vector3f cameraPosition, Vector3f playerFeet) {
        if (physics != null) {
            physics.update(dt, playerFeet);
            for (int i = 0; i < detached.length; i++) if (detached[i] && !lost[i]) {
                PhysicsRigidBody body = physics.body(i);
                Vector3f center = body.getPhysicsLocation();
                if (center.y < -15f) {
                    lost[i] = true;
                    physics.remove(i);
                    lanterns.getChild(i).setCullHint(Spatial.CullHint.Always);
                    lights.get(i).setEnabled(false);
                } else syncFixture(i, center, body.getPhysicsRotation());
            }
        }
        time += dt;
        for (int i = 0; i < lights.size(); i++) {
            PointLight light = lights.get(i);
            float flicker = .93f + .07f * (float) Math.sin(time * 4.2f + i * 1.7f);
            if (light.isEnabled())
                light.setColor(flickerColor.set(2.2f * flicker, 1.05f * flicker, .34f * flicker, 1f));
        }
        PointLight nearest = closestShadowLight(lights, cameraPosition, SHADOW_DISTANCE);
        if (shadowRenderer.getLight() != nearest) shadowRenderer.setLight(nearest);
    }

    /**
     * Select one nearby light; a distant player should not render any point shadows.
     */
    static PointLight closestShadowLight(List<PointLight> candidates, Vector3f position, float maxDistance) {
        PointLight nearest = null;
        float best = maxDistance * maxDistance;
        for (PointLight light : candidates) {
            if (!light.isEnabled()) continue;
            float distance = light.getPosition().distanceSquared(position);
            if (distance < best) {
                best = distance;
                nearest = light;
            }
        }
        return nearest;
    }

    /**
     * Release scene, lights and shadow reference.
     */
    void cleanup() {
        shadowRenderer.setLight(null);
        if (physics != null) physics.cleanup();
        for (PointLight light : lights) app.getRootNode().removeLight(light);
        lights.clear();
        lanterns.removeFromParent();
    }
}
