package com.allenmod.allen.util;

import com.allenmod.allen.AllenMod;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.random.Random;

/**
 * Banco de falas do Allen (data/allen/lines/pt_br.json).
 * Cada chave tem várias variações; uma tag opcional no começo, como {happy}, define a emoção da fala.
 * Placeholders: {player}, {item}.
 */
public final class AllenLines {
	private static final Map<String, List<String>> LINES = new HashMap<>();
	private static final Map<String, Integer> LAST = new HashMap<>();

	private AllenLines() {}

	public static void load() {
		LINES.clear();
		try (InputStream in = AllenLines.class.getResourceAsStream("/data/allen/lines/pt_br.json")) {
			if (in == null) {
				AllenMod.LOGGER.error("Arquivo de falas do Allen não encontrado!");
				return;
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : root.entrySet()) {
				if (e.getKey().startsWith("_")) continue; // comentários
				JsonArray arr = e.getValue().getAsJsonArray();
				List<String> list = new ArrayList<>();
				for (JsonElement el : arr) list.add(el.getAsString());
				LINES.put(e.getKey(), list);
			}
			AllenMod.LOGGER.info("Allen: {} grupos de falas carregados.", LINES.size());
		} catch (IOException | RuntimeException ex) {
			AllenMod.LOGGER.error("Erro lendo falas do Allen", ex);
		}
	}

	public static boolean has(String key) {
		List<String> l = LINES.get(key);
		return l != null && !l.isEmpty();
	}

	/** Escolhe uma variação sem repetir a anterior. */
	public static String pick(String key, Random random) {
		List<String> list = LINES.get(key);
		if (list == null || list.isEmpty()) return null;
		int idx = random.nextInt(list.size());
		Integer last = LAST.get(key);
		if (list.size() > 1 && last != null && last == idx) {
			idx = (idx + 1 + random.nextInt(list.size() - 1)) % list.size();
		}
		LAST.put(key, idx);
		return list.get(idx);
	}
}
