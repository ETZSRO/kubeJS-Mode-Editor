package com.etzsro.kubejseditor.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 配方数据结构，对应 JSON 格式
 */
public class RecipeData {
    public String type;
    public String output;
    public int outputCount = 1;
    public String removeOutput; // 要移除的原版配方输出（编辑现有配方时）
    
    // shaped 专用
    public List<String> pattern;  // ["AAA", "BBB", " C "]
    public Map<String, String> keys; // {"A": "minecraft:iron", ...}
    
    // shapeless 专用
    public List<String> inputs;   // ["minecraft:stick", "minecraft:stick", ...]
    
    // 熔炉/高炉/烟熏炉 专用
    public String input;
    public int time = 200;
    public float xp = 0.0f;

    // 锻造台 专用
    public String base;       // 基底
    public String addition;   // 锻造材料
    
    public RecipeData() {}
    
    public static RecipeData shaped(String output, int count, List<String> pattern, Map<String, String> keys) {
        RecipeData r = new RecipeData();
        r.type = "shaped";
        r.output = output;
        r.outputCount = count;
        r.pattern = new ArrayList<>(pattern);
        r.keys = new LinkedHashMap<>(keys);
        return r;
    }
    
    public static RecipeData shapeless(String output, int count, List<String> inputs) {
        RecipeData r = new RecipeData();
        r.type = "shapeless";
        r.output = output;
        r.outputCount = count;
        r.inputs = new ArrayList<>(inputs);
        return r;
    }
    
    public static RecipeData furnace(String type, String input, String output, int count, int time, float xp) {
        RecipeData r = new RecipeData();
        r.type = type;
        r.input = input;
        r.output = output;
        r.outputCount = count;
        r.time = time;
        r.xp = xp;
        return r;
    }
    
    public static RecipeData stonecutting(String input, String output, int count) {
        RecipeData r = new RecipeData();
        r.type = "stonecutting";
        r.input = input;
        r.output = output;
        r.outputCount = count;
        return r;
    }

    public static RecipeData smithing(String base, String addition, String output, int count) {
        RecipeData r = new RecipeData();
        r.type = "smithing";
        r.base = base;
        r.addition = addition;
        r.output = output;
        r.outputCount = count;
        return r;
    }
}
