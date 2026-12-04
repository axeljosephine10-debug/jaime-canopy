package com.mygame;

import com.jme3.math.Vector3f;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * Versioned, bounded gameplay snapshots. Files are replaced only after a complete write.
 */
final class SaveStore {
    private static final int MAGIC = 0x4d4b4352, VERSION = 9, MAX_FILE = 8 * 1024 * 1024;
    private static final int MAX_EDITS = 250000, MAX_ACTORS = 1000;

    private SaveStore() {
    }

    static final class InvalidCurrentSave extends IOException {
        InvalidCurrentSave(IOException cause) {
            super("Current manual save cannot be validated", cause);
        }
    }

    static Path defaultPath() {
        String override = System.getProperty("jaimecanopy.saveDir");
        if (override != null && !override.isEmpty()) return Path.of(override).resolve("world.save");
        String xdg = System.getenv("XDG_DATA_HOME");
        Path base = xdg != null && !xdg.isEmpty() && Path.of(xdg).isAbsolute() ? Path.of(xdg) : Path
                .of(System.getProperty("user.home"), ".local", "share");
        return base.resolve("jaimecanopy").resolve("saves").resolve("world.save");
    }

    static Path previousManualPath() {
        return defaultPath().resolveSibling("previous-world.save");
    }

    static Path autosavePath() {
        return defaultPath().resolveSibling("autosave.save");
    }

    /**
     * Find the most recently modified expansion backup, with deterministic tie breaking.
     */
    static Path latestExpansionBackup() throws IOException {
        return latestExpansionBackup(defaultPath().toAbsolutePath().getParent());
    }

    static Path latestExpansionBackup(Path directory) throws IOException {
        Path latest = null;
        java.nio.file.attribute.FileTime latestTime = null;
        try (java.nio.file.DirectoryStream<Path> files = Files.newDirectoryStream(directory,
                "pre-expansion-*.save")) {
            for (Path candidate : files) {
                if (!Files.isRegularFile(candidate, java.nio.file.LinkOption.NOFOLLOW_LINKS)) continue;
                java.nio.file.attribute.FileTime modified;
                try {
                    modified = Files.getLastModifiedTime(candidate, java.nio.file.LinkOption.NOFOLLOW_LINKS);
                } catch (java.nio.file.NoSuchFileException removed) {
                    continue;
                }
                int timeOrder = latestTime == null ? 1 : modified.compareTo(latestTime);
                if (timeOrder > 0 || (timeOrder == 0 && candidate.getFileName().toString()
                        .compareTo(latest.getFileName().toString()) > 0)) {
                    latest = candidate;
                    latestTime = modified;
                }
            }
        } catch (java.nio.file.NoSuchFileException missing) {
            return null;
        } catch (java.nio.file.DirectoryIteratorException iterationFailure) {
            throw iterationFailure.getCause();
        }
        return latest;
    }

    /**
     * Preserve an independent snapshot before a player-requested world expansion.
     */
    static Path writeExpansionBackup(SaveData data) throws IOException {
        Path parent = defaultPath().toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, ".pre-expansion-", ".tmp");
        String temporaryName = temporary.getFileName().toString();
        String backupName = temporaryName.substring(1, temporaryName.length() - 4) + ".save";
        Path backup = parent.resolve(backupName);
        try {
            write(temporary, data);
            // No REPLACE_EXISTING: an unrelated file must never be overwritten.
            Files.move(temporary, backup);
            return backup;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    static void write(Path path, SaveData data) throws IOException {
        byte[] payload = encode(data);
        writePayload(path, payload);
    }

    /**
     * Protect the last valid manual snapshot before replacing it.
     */
    static void writeManual(Path path, Path previous, SaveData data) throws IOException {
        byte[] payload = encode(data);
        if (Files.exists(path)) {
            try {
                read(path);
            } catch (IOException invalidCurrent) {
                // Preserve both the current file and any previous backup.
                throw new InvalidCurrentSave(invalidCurrent);
            }
            Path parent = previous.toAbsolutePath().getParent();
            Files.createDirectories(parent);
            Path temporary = Files.createTempFile(parent, ".jaimecanopy-backup-", ".tmp");
            try {
                Files.copy(path, temporary, StandardCopyOption.REPLACE_EXISTING);
                try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                    channel.force(true);
                }
                replace(temporary, previous);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
        writePayload(path, payload);
    }

    private static void writePayload(Path path, byte[] payload) throws IOException {
        CRC32 crc = new CRC32();
        crc.update(payload);
        Path parent = path.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, ".jaimecanopy-", ".tmp");
        try {
            try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(temporary))) {
                out.writeInt(MAGIC);
                out.writeInt(VERSION);
                out.writeInt(payload.length);
                out.write(payload);
                out.writeLong(crc.getValue());
            }
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            replace(temporary, path);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void replace(Path temporary, Path destination) throws IOException {
        try {
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    static SaveData read(Path path) throws IOException {
        long length = Files.size(path);
        if (length < 20 || length > MAX_FILE) throw new IOException("Invalid save size");
        try (DataInputStream in = new DataInputStream(Files.newInputStream(path))) {
            if (in.readInt() != MAGIC) throw new IOException("Unsupported save format");
            int version = in.readInt();
            if (version < 1 || version > VERSION) throw new IOException("Unsupported save format");
            int payloadSize = in.readInt();
            if (payloadSize < 0 || payloadSize != length - 20) throw new IOException("Invalid save length");
            byte[] payload = new byte[payloadSize];
            in.readFully(payload);
            long expected = in.readLong();
            CRC32 crc = new CRC32();
            crc.update(payload);
            if (expected != crc.getValue()) throw new IOException("Save checksum mismatch");
            return decode(payload, version);
        }
    }

    private static byte[] encode(SaveData data) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            vector(out, data.position);
            vector(out, data.direction);
            out.writeInt(data.health);
            out.writeInt(data.bananas);
            out.writeInt(data.logs);
            out.writeInt(data.leaves);
            out.writeInt(data.planks);
            out.writeInt(data.selected);
            out.writeInt(data.kills);
            out.writeBoolean(data.slabSelected);
            out.writeBoolean(data.rampSelected);
            out.writeByte(data.rampFacing);
            out.writeBoolean(data.ended);
            out.writeInt(data.edits.size());
            for (SaveData.Edit edit : data.edits) {
                out.writeInt(edit.x);
                out.writeInt(edit.y);
                out.writeInt(edit.z);
                out.writeByte(edit.type);
            }
            out.writeInt(data.pickups.size());
            for (Vector3f pickup : data.pickups) vector(out, pickup);
            out.writeInt(data.enemies.size());
            for (SaveData.Enemy enemy : data.enemies) {
                vector(out, enemy.position);
                vector(out, enemy.home);
                out.writeInt(enemy.health);
            }
            out.writeInt(data.worldVersion);
            out.writeInt(data.regrowingPickups.size());
            for (SaveData.RegrowingPickup pickup : data.regrowingPickups) {
                vector(out, pickup.position);
                out.writeFloat(pickup.seconds);
            }
            out.writeInt(data.plantAnchors.size());
            for (SaveData.PlantAnchor anchor : data.plantAnchors) {
                vector(out, anchor.position);
                vector(out, anchor.offset);
            }
            out.writeInt(data.paleLogs);
            out.writeInt(data.warmLeaves);
            out.writeInt(data.palePlanks);
            out.writeInt(data.thatch);
            out.writeBoolean(data.victoryContinued);
            out.writeInt(data.lanterns.size());
            for (SaveData.Lantern lantern : data.lanterns) {
                if (lantern.id < 0 || lantern.id > 8) throw new IOException("Invalid lantern id");
                out.writeByte(lantern.id);
                out.writeBoolean(lantern.lost);
                if (!lantern.lost) {
                    vector(out, lantern.center);
                    if (lantern.rotation == null) throw new IOException("Missing lantern rotation");
                    out.writeFloat(lantern.rotation.getX());
                    out.writeFloat(lantern.rotation.getY());
                    out.writeFloat(lantern.rotation.getZ());
                    out.writeFloat(lantern.rotation.getW());
                    vector(out, lantern.linear);
                    vector(out, lantern.angular);
                }
            }
        }
        byte[] payload = bytes.toByteArray();
        if (payload.length > MAX_FILE - 20) throw new IOException("Save is too large");
        // Validate snapshots on write too, so no invalid snapshot replaces a valid save.
        decode(payload, VERSION);
        return payload;
    }

    private static SaveData decode(byte[] payload, int version) throws IOException {
        SaveData data = new SaveData();
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
            data.position = vector(in);
            data.direction = vector(in);
            if (data.direction.lengthSquared() < .5f || data.direction.lengthSquared() > 1.5f)
                throw new IOException("Invalid camera direction");
            data.health = bounded(in.readInt(), 0, 100);
            data.bananas = bounded(in.readInt(), 0, 1000000);
            data.logs = bounded(in.readInt(), 0, 1000000);
            data.leaves = bounded(in.readInt(), 0, 1000000);
            data.planks = bounded(in.readInt(), 0, 1000000);
            data.selected = bounded(in.readInt(), 1, version >= 7 ? 8 : version >= 6 ? 6 : 4);
            data.kills = bounded(in.readInt(), 0, 1000);
            data.slabSelected = in.readBoolean();
            if (version >= 2) {
                data.rampSelected = in.readBoolean();
                data.rampFacing = bounded(in.readUnsignedByte(), 0, 3);
                if (data.slabSelected && data.rampSelected) throw new IOException("Invalid selected shape");
            }
            data.ended = in.readBoolean();
            int edits = bounded(in.readInt(), 0, MAX_EDITS);
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < edits; i++) {
                int x = bounded(in.readInt(), -20000, 20000), y = bounded(in.readInt(), -20000, 20000),
                        z = bounded(in.readInt(), -20000, 20000),
                        type = bounded(in.readUnsignedByte(), 0, version >= 7 ? 14 : version >= 2 ? 10 : 6);
                if (!seen.add(x + ":" + y + ":" + z)) throw new IOException("Duplicate voxel edit");
                data.edits.add(new SaveData.Edit(x, y, z, type));
            }
            int pickups = bounded(in.readInt(), 0, MAX_ACTORS);
            for (int i = 0; i < pickups; i++) data.pickups.add(vector(in));
            int enemies = bounded(in.readInt(), 0, MAX_ACTORS);
            for (int i = 0; i < enemies; i++)
                data.enemies.add(new SaveData.Enemy(vector(in), vector(in), bounded(in.readInt(), 1, 3)));
            data.worldVersion = version >= 3 ? bounded(in.readInt(), 1, SaveData.CURRENT_WORLD_VERSION) : 1;
            data.legacyPickups = version < 4;
            if (version >= 4) {
                int regrowing = bounded(in.readInt(), 0, MAX_ACTORS - pickups);
                for (int i = 0; i < regrowing; i++) {
                    Vector3f position = vector(in);
                    float seconds = in.readFloat();
                    if (!Float.isFinite(seconds) || seconds <= 0 || seconds > SaveData.BANANA_REGROW_SECONDS)
                        throw new IOException("Invalid banana regrowth time");
                    data.regrowingPickups.add(new SaveData.RegrowingPickup(position, seconds));
                }
            }
            if (version >= 5) {
                int anchors = bounded(in.readInt(), 0, MAX_ACTORS);
                Set<Vector3f> seenAnchors = new HashSet<>();
                for (int i = 0; i < anchors; i++) {
                    Vector3f position = vector(in), offset = vector(in);
                    if (!seenAnchors.add(position) || offset.y != 0 || offset.lengthSquared() > 2.25f)
                        throw new IOException("Invalid banana plant anchor");
                    data.plantAnchors.add(new SaveData.PlantAnchor(position, offset));
                }
            }
            if (version >= 6) {
                data.paleLogs = bounded(in.readInt(), 0, 1000000);
                data.warmLeaves = bounded(in.readInt(), 0, 1000000);
            }
            if (version >= 7) {
                data.palePlanks = bounded(in.readInt(), 0, 1000000);
                data.thatch = bounded(in.readInt(), 0, 1000000);
            }
            if (version >= 8) {
                data.victoryContinued = in.readBoolean();
                if (data.victoryContinued && (!data.enemies.isEmpty() || (data.ended && data.health > 0)))
                    throw new IOException("Invalid continued victory state");
            }
            if (version >= 9) {
                int count = bounded(in.readInt(), 0, 9);
                Set<Integer> ids = new HashSet<>();
                for (int i = 0; i < count; i++) {
                    int id = bounded(in.readUnsignedByte(), 0, 8);
                    if (!ids.add(id) || (id == 5 && data.worldVersion < 6)
                            || ((id == 6 || id == 7) && data.worldVersion < 10)
                            || (id == 8 && data.worldVersion < 11))
                        throw new IOException("Invalid lantern id");
                    boolean lost = in.readBoolean();
                    if (lost) data.lanterns.add(new SaveData.Lantern(id, true, null, null, null, null));
                    else {
                        Vector3f center = vector(in);
                        com.jme3.math.Quaternion rotation = new com.jme3.math.Quaternion(in.readFloat(),
                                in.readFloat(), in.readFloat(), in.readFloat());
                        float norm = rotation.norm();
                        if (!Float.isFinite(norm) || norm < .9f || norm > 1.1f)
                            throw new IOException("Invalid lantern rotation");
                        Vector3f linear = vector(in), angular = vector(in);
                        data.lanterns.add(new SaveData.Lantern(id, false, center, rotation, linear, angular));
                    }
                }
            }
            if (in.available() != 0) throw new IOException("Unexpected save data");
        }
        return data;
    }

    private static int bounded(int value, int min, int max) throws IOException {
        if (value < min || value > max) throw new IOException("Save value out of range");
        return value;
    }

    private static void vector(DataOutputStream out, Vector3f value) throws IOException {
        if (value == null) throw new IOException("Missing vector");
        out.writeFloat(value.x);
        out.writeFloat(value.y);
        out.writeFloat(value.z);
    }

    private static Vector3f vector(DataInputStream in) throws IOException {
        Vector3f value = new Vector3f(in.readFloat(), in.readFloat(), in.readFloat());
        if (!Float.isFinite(value.x) || !Float.isFinite(value.y) || !Float.isFinite(value.z)
                || Math.abs(value.x) > 10000 || Math.abs(value.y) > 10000 || Math.abs(value.z) > 10000)
            throw new IOException("Invalid position");
        return value;
    }
}
