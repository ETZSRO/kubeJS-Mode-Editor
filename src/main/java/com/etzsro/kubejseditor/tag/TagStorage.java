package com.etzsro.kubejseditor.tag;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 标签数据存储 — 双写 JS + JSON
 */
public class TagStorage {

    private static final String JS_FILE = "_generated_tags.js";
    private static final String JSON_FILE = "_generated_tags.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<TagEntry>>(){}.getType();

    private static Path getJsFile() {
        return Minecraft.getInstance().gameDirectory.toPath()
            .resolve("kubejs/server_scripts").resolve(JS_FILE);
    }

    private static Path getJsonFile() {
        return Minecraft.getInstance().gameDirectory.toPath()
            .resolve("kubejs/server_scripts").resolve(JSON_FILE);
    }

    public static List<TagEntry> loadAll() {
        Path f = getJsonFile();
        if (!Files.exists(f)) return new ArrayList<>();
        try { List<TagEntry> list = GSON.fromJson(Files.readString(f), LIST_TYPE);
            return list != null ? list : new ArrayList<>(); }
        catch (IOException e) { return new ArrayList<>(); }
    }

    public static void saveAll(List<TagEntry> entries) {
        // JSON
        Path jf = getJsonFile();
        try { Files.createDirectories(jf.getParent()); Files.writeString(jf, GSON.toJson(entries)); }
        catch (IOException ignored) {}
        // JS
        Path js = getJsFile();
        try {
            StringBuilder sb = new StringBuilder("ServerEvents.tags('item', event => {\n");
            for (TagEntry e : entries) {
                if (e.remove) {
                    sb.append("    event.remove('").append(e.tagId).append("', '").append(e.itemId).append("');\n");
                } else {
                    sb.append("    event.add('").append(e.tagId).append("', '").append(e.itemId).append("');\n");
                }
            }
            sb.append("});\n");
            Files.writeString(js, sb.toString());
        } catch (IOException ignored) {}
    }

    public static void addTag(String tagId, String itemId) {
        List<TagEntry> all = loadAll();
        // 去重
        for (TagEntry e : all) if (e.tagId.equals(tagId) && e.itemId.equals(itemId)) return;
        all.add(new TagEntry(tagId, itemId));
        saveAll(all);
    }

    public static void removeTag(String tagId, String itemId) {
        List<TagEntry> all = loadAll();
        all.removeIf(e -> e.tagId.equals(tagId) && e.itemId.equals(itemId));
        saveAll(all);
    }

    public static void clearAll() {
        saveAll(new ArrayList<>());
    }

    public static class TagEntry {
        public String tagId;
        public String itemId;
        public boolean remove;
        public TagEntry() {}
        public TagEntry(String t, String i) { this.tagId = t; this.itemId = i; this.remove = false; }
        public TagEntry(String t, String i, boolean r) { this.tagId = t; this.itemId = i; this.remove = r; }
    }
}
