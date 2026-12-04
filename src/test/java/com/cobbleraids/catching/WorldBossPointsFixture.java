package com.cobbleraids.catching;

import com.cobbleraids.config.RecoveryWitness;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

/** Test-only access to the actual point-file writer and external recovery witness. */
public final class WorldBossPointsFixture {
    private final Path file, head;
    private final UUID installation;
    private RaidPlayerRecords store;
    private Map<UUID, RaidPlayerRecord> balances;
    public WorldBossPointsFixture(Path directory, UUID installation) throws Exception {
        Files.createDirectories(directory); file = directory.resolve("records.dat"); head = directory.resolve("points.head");
        this.installation = installation;
        if (!Files.exists(file)) {
            var data = new RaidPlayerRecords().save(new CompoundTag(), null);
            var recovery = new CompoundTag(); recovery.putInt("version", 1); recovery.putUUID("installation", installation);
            recovery.put("promises", new ListTag()); data.put("worldboss_recovery", recovery);
            store = RaidPlayerRecords.load(data, null);
            RecoveryWitness.write(head, RecoveryWitness.points(installation, Map.of()));
            store.verifyWorldBossWitness(head); write(store);
        }
        reload();
    }
    private void write(RaidPlayerRecords snapshot) throws Exception {
        var root = new CompoundTag(); root.put("data", snapshot.save(new CompoundTag(), null)); snapshot.commitRoot(file, root);
    }
    public void reload() throws Exception {
        store = RaidPlayerRecords.load(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompound("data"), null);
        store.verifyWorldBossWitness(head); balances = store.take();
    }
    public void settle(UUID event, Map<UUID, Integer> amounts) throws Exception {
        store.settleWorldBossCredits(installation, event, amounts, balances, snapshot -> {
            var root = new CompoundTag(); root.put("data", snapshot.save(new CompoundTag(), null)); snapshot.commitRoot(file, root);
        });
    }
    public int balance(UUID player) { return balances.getOrDefault(player, RaidPlayerRecord.EMPTY).raidPoints(); }
    public Map<UUID, String> proofs() {
        var result = new HashMap<UUID, String>();
        for (var entry : store.save(new CompoundTag(), null).getCompound("worldboss_recovery").getList("promises", 10)) {
            var row = (CompoundTag) entry; result.put(row.getUUID("payout"), row.getString("digest"));
        }
        return Map.copyOf(result);
    }
}
