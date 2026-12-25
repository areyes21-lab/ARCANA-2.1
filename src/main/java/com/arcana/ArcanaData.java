package com.arcana;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Progreso de todos los jugadores; vive en el servidor, dentro del mundo. */
public class ArcanaData extends SavedData {
    public static final int MAX_LEVEL = 50;

    public static final class Profile {
        public Grimoire grimoire;
        public int level = 1;
        public int xp;

        public int xpToNext() { return 50 + level * 25; }

        public int unlockedSpells() { return Math.min(5, 1 + level / 10); }
    }

    private final Map<UUID, Profile> profiles = new HashMap<>();

    public static ArcanaData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(ArcanaData::load, ArcanaData::new, Arcana.ID);
    }

    public Profile find(UUID id) { return profiles.get(id); }

    public Profile assign(UUID id, Grimoire grimoire) {
        Profile p = new Profile();
        p.grimoire = grimoire;
        profiles.put(id, p);
        setDirty();
        return p;
    }

    /** Devuelve los niveles ganados. */
    public int addXp(Profile p, int amount) {
        int before = p.level;
        p.xp += amount;
        while (p.level < MAX_LEVEL && p.xp >= p.xpToNext()) {
            p.xp -= p.xpToNext();
            p.level++;
        }
        if (p.level == MAX_LEVEL) p.xp = 0;
        setDirty();
        return p.level - before;
    }

    private static ArcanaData load(CompoundTag tag) {
        ArcanaData data = new ArcanaData();
        CompoundTag all = tag.getCompound("players");
        for (String key : all.getAllKeys()) {
            CompoundTag t = all.getCompound(key);
            Profile p = new Profile();
            p.grimoire = Grimoire.valueOf(t.getString("grimoire"));
            p.level = t.getInt("level");
            p.xp = t.getInt("xp");
            data.profiles.put(UUID.fromString(key), p);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag all = new CompoundTag();
        profiles.forEach((id, p) -> {
            CompoundTag t = new CompoundTag();
            t.putString("grimoire", p.grimoire.name());
            t.putInt("level", p.level);
            t.putInt("xp", p.xp);
            all.put(id.toString(), t);
        });
        tag.put("players", all);
        return tag;
    }
}
