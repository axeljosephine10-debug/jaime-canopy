package com.mygame;

import com.jme3.asset.AssetManager;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;

/**
 * HDR sky reflections with a soft, uniform diffuse fill for shaded branches.
 */
final class AmbientSkyProbe extends EnvironmentProbeControl {
    private final float diffuseFill;
    private final float diffuseScale;

    AmbientSkyProbe(AssetManager assets, int resolution) {
        this(assets, resolution, 1f);
    }

    AmbientSkyProbe(AssetManager assets, int resolution, float diffuseFill) {
        this(assets, resolution, diffuseFill, 1f);
    }

    AmbientSkyProbe(AssetManager assets, int resolution, float diffuseFill, float diffuseScale) {
        super(assets, resolution);
        this.diffuseFill = diffuseFill;
        this.diffuseScale = diffuseScale;
        setSphericalHarmonicsFastPathEnabled(false);
    }

    @Override
    public void setShCoeffs(Vector3f[] coefficients) {
        if (coefficients == null) {
            super.setShCoeffs(null);
            return;
        }
        Vector3f[] adjusted = new Vector3f[coefficients.length];
        for (int i = 0; i < coefficients.length; i++) {
            adjusted[i] = coefficients[i].mult(diffuseScale);
        }
        // All diffuse harmonics share the scale; only the zeroth gets uniform fill.
        // The sky's specular cubemap remains unchanged.
        if (adjusted.length > 0) adjusted[0].addLocal(diffuseFill, diffuseFill, diffuseFill);
        super.setShCoeffs(adjusted);
    }
}
