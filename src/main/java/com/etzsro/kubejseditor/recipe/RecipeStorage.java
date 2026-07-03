package com.etzsro.kubejseditor.recipe;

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
 * 双写策略：JS 给 KubeJS 执行，JSON 给模组回读展示
 */
public class RecipeStorage {

    private static final String JS_FILE = "_generated_recipes.js";
    private static final String JSON_FILE = "_generated_recipes.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<RecipeData>>(){}.getType();

    private static Path getJsFile() {
        return Minecraft.getInstance().gameDirectory.toPath()
            .resolve("kubejs/server_scripts").resolve(JS_FILE);
    }

    private static Path getJsonFile() {
        return Minecraft.getInstance().gameDirectory.toPath()
            .resolve("kubejs/server_scripts").resolve(JSON_FILE);
    }

    public static List<RecipeData> loadRecipes() {
        Path file = getJsonFile();
        if (!Files.exists(file)) return new ArrayList<>();
        try {
            List<RecipeData> list = GSON.fromJson(Files.readString(file), LIST_TYPE);
            return list != null ? list : new ArrayList<>();
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    public static void saveRecipes(List<RecipeData> recipes) {
        // 写 JSON（供模组读取）
        Path jsonFile = getJsonFile();
        try {
            Files.createDirectories(jsonFile.getParent());
            Files.writeString(jsonFile, GSON.toJson(recipes));
        } catch (IOException ignored) {}

        // 写 JS（供 KubeJS 执行）
        Path jsFile = getJsFile();
        try {
            Files.createDirectories(jsFile.getParent());
            StringBuilder sb = new StringBuilder();
            sb.append("// KubeJS Visual Editor 自动生成\n\n");
            sb.append("ServerEvents.recipes(event => {\n");
            for (RecipeData r : recipes) {
                sb.append("    ").append(generateJS(r)).append("\n");
            }
            sb.append("});\n");
            Files.writeString(jsFile, sb.toString());
        } catch (IOException ignored) {}
    }

    public static void addRecipe(RecipeData recipe) {
        List<RecipeData> all = loadRecipes();
        all.add(recipe);
        saveRecipes(all);
    }

    public static void addRecipes(List<RecipeData> newRecipes) {
        List<RecipeData> all = loadRecipes();
        all.addAll(newRecipes);
        saveRecipes(all);
    }

    public static void clearAll() {
        List<RecipeData> empty = new ArrayList<>();
        saveRecipes(empty);
    }

    private static String generateJS(RecipeData r) {
        StringBuilder sb = new StringBuilder();
        if (r.removeOutput != null && !r.removeOutput.isEmpty()) {
            sb.append("event.remove({output: '").append(r.removeOutput).append("'});\n    ");
        }
        sb.append(switch (r.type) {
            case "shaped" -> {
                String pat = r.pattern.stream().map(p -> "'" + p + "'")
                    .reduce((a, b) -> a + ", " + b).orElse("");
                String key = r.keys.entrySet().stream()
                    .map(e -> e.getKey() + ": '" + e.getValue() + "'")
                    .reduce((a, b) -> a + ", " + b).orElse("");
                yield "event.shaped(Item.of('" + r.output + "', " + r.outputCount
                    + "), [" + pat + "], {" + key + "});";
            }
            case "shapeless" -> {
                String ins = r.inputs.stream().map(i -> "'" + i + "'")
                    .reduce((a, b) -> a + ", " + b).orElse("");
                yield "event.shapeless(Item.of('" + r.output + "', " + r.outputCount
                    + "), [" + ins + "]);";
            }
            case "smelting" ->
                "event.smelting('" + r.output + "', '" + r.input + "').xp(" + r.xp + ");";
            case "blasting" ->
                "event.blasting('" + r.output + "', '" + r.input + "').xp(" + r.xp + ");";
            case "smoking" ->
                "event.smoking('" + r.output + "', '" + r.input + "').xp(" + r.xp + ");";
            case "stonecutting" ->
                "event.stonecutting(Item.of('" + r.output + "', " + r.outputCount
                    + "), '" + r.input + "');";
            case "smithing" ->
                "event.smithing(Item.of('" + r.output + "', " + r.outputCount
                    + "), '" + r.base + "', '" + r.addition + "');";
            default -> "";
        });
        return sb.toString();
    }
}
