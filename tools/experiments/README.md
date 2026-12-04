# Voxel bevel research checks

The game now builds the tested exterior bevel in `app/src/main/java/com/mygame/WoodBevel.java`, and point targeting uses `BevelOccupancy.java`. The following standalone audits exercise the shipped classes. Compile them into an isolated folder and put the distribution libraries first on the runtime classpath:

```sh
mkdir -p /tmp/jaimecanopy-bevel-check
javac -cp 'platform-desktop/build/install/platform-desktop/lib/*' -d /tmp/jaimecanopy-bevel-check tools/experiments/BevelSegments.java tools/experiments/BevelChunkShapesSegments.java tools/experiments/BevelAllShapesSegments.java tools/experiments/BevelIntegratedEditAudit.java
java -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-bevel-check' com.mygame.BevelSegments
java -Dbevel.base=15 -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-bevel-check' com.mygame.BevelChunkShapesSegments
java -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-bevel-check' com.mygame.BevelIntegratedEditAudit
```

The segment audits split triangle edges at collinear T-junctions before counting incidence. Mixed slabs and ramps already have open/non-manifold edges in the underlying Blocks mesh, so compare those cases to `-Dbevel.baseline=true` rather than expecting a closed mesh. The visual surface and point targeting follow the bevel, but the player and hornets use conservative full-voxel collision volumes; this can stop a body slightly outside a beveled corner. The audits do not replace interactive playtesting or broad hardware profiling.
