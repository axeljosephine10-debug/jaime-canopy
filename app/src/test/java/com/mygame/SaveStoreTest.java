package com.mygame;

import com.mygame.terrain.VoxelGeometry;

import static org.junit.jupiter.api.Assertions.*;

import com.jme3.math.Vector3f;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SaveStoreTest {
    @TempDir
    Path dir;

    private SaveData example() {
        SaveData data = new SaveData();
        data.position = new Vector3f(2, 15, -3);
        data.direction = new Vector3f(0, 0, 1);
        data.health = 75;
        data.bananas = 6;
        data.logs = 2;
        data.leaves = 1;
        data.planks = 3;
        data.paleLogs = 7;
        data.warmLeaves = 9;
        data.selected = 2;
        data.kills = 4;
        data.slabSelected = true;
        data.edits.add(new SaveData.Edit(-5, 28, 4, 0));
        data.edits.add(new SaveData.Edit(3, 29, -1, 5));
        data.edits.add(new SaveData.Edit(3, 29, -2, VoxelGeometry.WOOD_RAMP + 2));
        data.pickups.add(new Vector3f(1, 2, 3));
        data.plantAnchors.add(new SaveData.PlantAnchor(new Vector3f(1, 2, 3), new Vector3f(.25f, 0, -.75f)));
        data.regrowingPickups.add(new SaveData.RegrowingPickup(new Vector3f(5, 6, 7), 12.5f));
        data.enemies.add(new SaveData.Enemy(new Vector3f(4, 5, 6), new Vector3f(7, 8, 9), 2));
        return data;
    }

    @Test
    void latestExpansionBackupUsesModificationTimeAndStableTieBreak() throws Exception {
        assertNull(SaveStore.latestExpansionBackup(dir.resolve("missing")));
        assertNull(SaveStore.latestExpansionBackup(dir));
        Path older = dir.resolve("pre-expansion-z.save");
        Path newer = dir.resolve("pre-expansion-a.save");
        Files.write(older, new byte[] { 1 });
        Files.write(newer, new byte[] { 2 });
        Files.write(dir.resolve(".pre-expansion-hidden.tmp"), new byte[] { 3 });
        Files.write(dir.resolve("world.save"), new byte[] { 4 });
        Files.createDirectory(dir.resolve("pre-expansion-directory.save"));
        Files.createSymbolicLink(dir.resolve("pre-expansion-link.save"), newer.getFileName());
        Files.setLastModifiedTime(older, java.nio.file.attribute.FileTime.fromMillis(1000));
        Files.setLastModifiedTime(newer, java.nio.file.attribute.FileTime.fromMillis(2000));
        assertEquals(newer, SaveStore.latestExpansionBackup(dir));
        Files.setLastModifiedTime(older, java.nio.file.attribute.FileTime.fromMillis(2000));
        assertEquals(older, SaveStore.latestExpansionBackup(dir));
        assertArrayEquals(new byte[] { 1 }, Files.readAllBytes(older));
        assertArrayEquals(new byte[] { 2 }, Files.readAllBytes(newer));
    }

    @Test
    void roundTripPreservesWorldPlayerAndActors() throws Exception {
        Path path = dir.resolve("saves/world.save");
        SaveStore.write(path, example());
        SaveData saved = SaveStore.read(path);
        assertEquals(new Vector3f(2, 15, -3), saved.position);
        assertEquals(SaveData.CURRENT_WORLD_VERSION, saved.worldVersion);
        assertEquals(75, saved.health);
        assertEquals(3, saved.planks);
        assertEquals(7, saved.paleLogs);
        assertEquals(9, saved.warmLeaves);
        assertTrue(saved.slabSelected);
        assertEquals(3, saved.edits.size());
        assertEquals(5, saved.edits.get(1).type);
        assertEquals(VoxelGeometry.WOOD_RAMP + 2, saved.edits.get(2).type);
        assertEquals(new Vector3f(1, 2, 3), saved.pickups.get(0));
        assertEquals(new Vector3f(1, 2, 3), saved.plantAnchors.get(0).position);
        assertEquals(new Vector3f(.25f, 0, -.75f), saved.plantAnchors.get(0).offset);
        assertEquals(new Vector3f(5, 6, 7), saved.regrowingPickups.get(0).position);
        assertEquals(12.5f, saved.regrowingPickups.get(0).seconds);
        assertEquals(new Vector3f(7, 8, 9), saved.enemies.get(0).home);
        assertEquals(2, saved.enemies.get(0).health);
    }

    @Test
    void manualSavePreservesPreviousValidSnapshotAndRejectsInvalidReplacement() throws Exception {
        Path current = dir.resolve("world.save");
        Path previous = dir.resolve("previous-world.save");
        SaveData first = example();
        SaveStore.writeManual(current, previous, first);
        assertFalse(Files.exists(previous));
        byte[] firstBytes = Files.readAllBytes(current);
        SaveData second = example();
        second.bananas = 17;
        SaveStore.writeManual(current, previous, second);
        assertArrayEquals(firstBytes, Files.readAllBytes(previous));
        assertEquals(17, SaveStore.read(current).bananas);
        SaveData invalid = example();
        invalid.health = -1;
        assertThrows(IOException.class, () -> SaveStore.writeManual(current, previous, invalid));
        assertEquals(17, SaveStore.read(current).bananas);
        assertArrayEquals(firstBytes, Files.readAllBytes(previous));
        SaveData third = example();
        third.bananas = 22;
        SaveStore.writeManual(current, previous, third);
        assertEquals(17, SaveStore.read(previous).bananas);
        assertEquals(22, SaveStore.read(current).bananas);
    }

    @Test
    void corruptCurrentNeverReplacesValidBackupAndBackupFailureKeepsCurrent() throws Exception {
        Path current = dir.resolve("world.save");
        Path previous = dir.resolve("previous-world.save");
        SaveData original = example();
        SaveStore.writeManual(current, previous, original);
        SaveData next = example();
        next.bananas = 14;
        SaveStore.writeManual(current, previous, next);
        byte[] backup = Files.readAllBytes(previous);
        Files.write(current, new byte[] { 1, 2, 3 });
        assertThrows(SaveStore.InvalidCurrentSave.class,
                () -> SaveStore.writeManual(current, previous, example()));
        assertArrayEquals(new byte[] { 1, 2, 3 }, Files.readAllBytes(current));
        assertArrayEquals(backup, Files.readAllBytes(previous));
        SaveStore.write(current, example());
        byte[] validCurrent = Files.readAllBytes(current);
        Path blockedParent = dir.resolve("not-a-directory");
        Files.write(blockedParent, new byte[] { 1 });
        assertThrows(IOException.class,
                () -> SaveStore.writeManual(current, blockedParent.resolve("previous.save"), next));
        assertArrayEquals(validCurrent, Files.readAllBytes(current));
    }

    @Test
    void versionFivePreservesOldSlotsAndDefaultsNewMaterialCounts() throws Exception {
        Path current = dir.resolve("current.save");
        SaveStore.write(current, example());
        byte[] source = Files.readAllBytes(current);
        java.nio.ByteBuffer old = java.nio.ByteBuffer.allocate(source.length - 21);
        old.putInt(0x4d4b4352).putInt(5).putInt(source.length - 41);
        old.put(source, 12, source.length - 41);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(old.array(), 12, source.length - 41);
        old.putLong(crc.getValue());
        Path path = dir.resolve("version-five.save");
        Files.write(path, old.array());
        SaveData saved = SaveStore.read(path);
        assertEquals(2, saved.selected);
        assertEquals(2, saved.logs);
        assertEquals(1, saved.leaves);
        assertEquals(0, saved.paleLogs);
        assertEquals(0, saved.warmLeaves);
        assertEquals(2, saved.enemies.get(0).health);
    }

    @Test
    void newMaterialSlotsAndAmountsRoundTrip() throws Exception {
        SaveData data = example();
        data.selected = 8;
        data.palePlanks = 5;
        data.thatch = 11;
        data.edits.add(new SaveData.Edit(10, 12, 14, VoxelGeometry.PALE_PLANKS));
        data.edits.add(new SaveData.Edit(11, 12, 14, VoxelGeometry.THATCH));
        data.edits.add(new SaveData.Edit(12, 12, 14, VoxelGeometry.PALE_PLANK_SLAB));
        data.edits.add(new SaveData.Edit(13, 12, 14, VoxelGeometry.THATCH_SLAB));
        Path path = dir.resolve("materials.save");
        SaveStore.write(path, data);
        SaveData restored = SaveStore.read(path);
        assertEquals(8, restored.selected);
        assertEquals(7, restored.paleLogs);
        assertEquals(9, restored.warmLeaves);
        assertEquals(5, restored.palePlanks);
        assertEquals(11, restored.thatch);
        assertEquals(VoxelGeometry.PALE_PLANKS, restored.edits.get(3).type);
        assertEquals(VoxelGeometry.THATCH, restored.edits.get(4).type);
        assertEquals(VoxelGeometry.PALE_PLANK_SLAB, restored.edits.get(5).type);
        assertEquals(VoxelGeometry.THATCH_SLAB, restored.edits.get(6).type);
    }

    @Test
    void versionSixKeepsItsInventoryAndDefaultsNewRecipes() throws Exception {
        Path current = dir.resolve("current-v7.save");
        SaveStore.write(current, example());
        byte[] source = Files.readAllBytes(current);
        java.nio.ByteBuffer old = java.nio.ByteBuffer.allocate(source.length - 13);
        old.putInt(0x4d4b4352).putInt(6).putInt(source.length - 33);
        old.put(source, 12, source.length - 33);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(old.array(), 12, source.length - 33);
        old.putLong(crc.getValue());
        Path path = dir.resolve("version-six.save");
        Files.write(path, old.array());
        SaveData saved = SaveStore.read(path);
        assertEquals(7, saved.paleLogs);
        assertEquals(9, saved.warmLeaves);
        assertEquals(0, saved.palePlanks);
        assertEquals(0, saved.thatch);
    }

    @Test
    void continuedVictoryRoundTripsAndOldVersionDefaultsToUncontinued() throws Exception {
        SaveData data = example();
        data.enemies.clear();
        data.victoryContinued = true;
        Path current = dir.resolve("continued.save");
        SaveStore.write(current, data);
        assertTrue(SaveStore.read(current).victoryContinued);
        byte[] source = Files.readAllBytes(current);
        java.nio.ByteBuffer old = java.nio.ByteBuffer.allocate(source.length - 5);
        int payload = source.length - 25;
        old.putInt(0x4d4b4352).putInt(7).putInt(payload);
        old.put(source, 12, payload);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(old.array(), 12, payload);
        old.putLong(crc.getValue());
        Path legacy = dir.resolve("legacy-seven.save");
        Files.write(legacy, old.array());
        SaveData restored = SaveStore.read(legacy);
        assertFalse(restored.victoryContinued);
        assertEquals(data.worldVersion, restored.worldVersion);
        assertEquals(data.bananas, restored.bananas);
        assertEquals(data.edits.size(), restored.edits.size());
    }

    @Test
    void postVictoryDefeatCanBeSavedAndRestored() throws Exception {
        SaveData data = example();
        data.enemies.clear();
        data.victoryContinued = true;
        data.ended = true;
        data.health = 0;
        Path path = dir.resolve("post-victory-defeat.save");
        SaveStore.write(path, data);
        SaveData restored = SaveStore.read(path);
        assertTrue(restored.ended);
        assertTrue(restored.victoryContinued);
        assertEquals(0, restored.health);
    }

    @Test
    void continuedVictoryRejectsLivingEnemiesOrAnUnacknowledgedResult() {
        SaveData withEnemy = example();
        withEnemy.victoryContinued = true;
        assertThrows(IOException.class, () -> SaveStore.write(dir.resolve("enemy.save"), withEnemy));
        SaveData invalidResult = example();
        invalidResult.enemies.clear();
        invalidResult.victoryContinued = true;
        invalidResult.ended = true;
        assertThrows(IOException.class, () -> SaveStore.write(dir.resolve("result.save"), invalidResult));
    }

    @Test
    void corruptionIsRejectedAndInvalidWritePreservesPreviousSave() throws Exception {
        Path path = dir.resolve("world.save");
        SaveStore.write(path, example());
        byte[] original = Files.readAllBytes(path);
        SaveData invalid = example();
        invalid.health = -5;
        assertThrows(IOException.class, () -> SaveStore.write(path, invalid));
        assertArrayEquals(original, Files.readAllBytes(path));
        original[15] ^= 0x7f;
        Files.write(path, original);
        assertThrows(IOException.class, () -> SaveStore.read(path));
    }

    @Test
    void duplicateEditsAndNonFinitePositionsAreRejected() {
        SaveData duplicate = example();
        duplicate.edits.add(new SaveData.Edit(-5, 28, 4, 1));
        assertThrows(IOException.class, () -> SaveStore.write(dir.resolve("world.save"), duplicate));
        SaveData invalidAnchor = example();
        invalidAnchor.plantAnchors
                .add(new SaveData.PlantAnchor(new Vector3f(4, 5, 6), new Vector3f(5, 0, 0)));
        assertThrows(IOException.class, () -> SaveStore.write(dir.resolve("world.save"), invalidAnchor));
        SaveData nan = example();
        nan.position.x = Float.NaN;
        assertThrows(IOException.class, () -> SaveStore.write(dir.resolve("world.save"), nan));
        SaveData invalidTimer = example();
        invalidTimer.regrowingPickups.add(new SaveData.RegrowingPickup(new Vector3f(), Float.NaN));
        assertThrows(IOException.class, () -> SaveStore.write(dir.resolve("world.save"), invalidTimer));
    }

    @Test
    void readsPreviousVersionSave() throws Exception {
        Path fixture = Path.of(getClass().getResource("/save-v1-fixture.bin").toURI());
        SaveData data = SaveStore.read(fixture);
        assertEquals(1, data.worldVersion);
        assertTrue(data.legacyPickups);
        assertEquals(17, data.bananas);
        assertTrue(data.slabSelected);
        assertFalse(data.rampSelected);
        assertEquals(0, data.rampFacing);
        assertTrue(data.edits.stream().anyMatch(edit -> edit.type == VoxelGeometry.WOOD_SLAB));
    }

    @Test
    void versionTwoSavesRetainTheirOriginalGeneratorAfterResaving() throws Exception {
        Path fixture = Path.of(getClass().getResource("/save-v2-fixture.bin").toURI());
        SaveData data = SaveStore.read(fixture);
        assertEquals(1, data.worldVersion);
        assertTrue(data.rampSelected);
        assertEquals(2, data.rampFacing);
        Path rewritten = dir.resolve("rewritten.save");
        SaveStore.write(rewritten, data);
        assertEquals(1, SaveStore.read(rewritten).worldVersion);
    }

    @Test
    void previousGeneratorVersionIsPreservedByTheCurrentFormat() throws Exception {
        SaveData data = example();
        data.worldVersion = 2;
        Path path = dir.resolve("previous-generator.save");
        SaveStore.write(path, data);
        assertEquals(2, SaveStore.read(path).worldVersion);
    }

    @Test
    void versionThreeSavesAreMarkedForPickupMigration() throws Exception {
        Path fixture = Path.of(getClass().getResource("/save-v3-fixture.bin").toURI());
        SaveData data = SaveStore.read(fixture);
        assertEquals(3, data.worldVersion);
        assertTrue(data.legacyPickups);
        assertTrue(data.regrowingPickups.isEmpty());
    }

    @Test
    void detachedAndLostLanternsRoundTripAndInvalidStatesAreRejected() throws Exception {
        SaveData data = example();
        data.lanterns.add(new SaveData.Lantern(0, false, new Vector3f(3, 5, -2),
                new com.jme3.math.Quaternion(), new Vector3f(1, -2, 0), new Vector3f(0, 1, 0)));
        data.lanterns.add(new SaveData.Lantern(8, true, null, null, null, null));
        Path path = dir.resolve("lanterns.save");
        SaveStore.write(path, data);
        SaveData restored = SaveStore.read(path);
        assertEquals(2, restored.lanterns.size());
        assertEquals(new Vector3f(3, 5, -2), restored.lanterns.get(0).center);
        assertEquals(new Vector3f(1, -2, 0), restored.lanterns.get(0).linear);
        assertTrue(restored.lanterns.get(1).lost);
        data.lanterns.add(new SaveData.Lantern(8, true, null, null, null, null));
        assertThrows(IOException.class, () -> SaveStore.write(path, data));
        data.lanterns.remove(2);
        data.worldVersion = 10;
        assertThrows(IOException.class, () -> SaveStore.write(path, data));
    }

    @Test
    void versionEightWithoutLanternDataStillLoads() throws Exception {
        Path current = dir.resolve("current-nine.save");
        SaveStore.write(current, example());
        byte[] source = Files.readAllBytes(current);
        int payload = source.length - 24;
        java.nio.ByteBuffer old = java.nio.ByteBuffer.allocate(source.length - 4);
        old.putInt(0x4d4b4352).putInt(8).putInt(payload);
        old.put(source, 12, payload);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(old.array(), 12, payload);
        old.putLong(crc.getValue());
        Path legacy = dir.resolve("version-eight.save");
        Files.write(legacy, old.array());
        SaveData restored = SaveStore.read(legacy);
        assertTrue(restored.lanterns.isEmpty());
        assertEquals(example().position, restored.position);
        assertEquals(example().worldVersion, restored.worldVersion);
    }
}
