package com.easyenderchestmenu.common.client;

import com.easyenderchestmenu.common.EasyEnderchestMenuCommon;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Persists Pocket Shulker keybind assignments to {@code config/pocket-shulker.json}.
 */
public final class PocketShulkerConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String CONFIG_FILE_NAME = "pocket-shulker.json";
	private static final String QOL_SECTION_KEY = "qol";

	private PocketShulkerConfig() {
	}

	public static Path getConfigPath() {
		Minecraft mc = Minecraft.getInstance();
		Path gameDir = mc != null && mc.gameDirectory != null
			? mc.gameDirectory.toPath()
			: Path.of(".");
		return gameDir.resolve("config").resolve(CONFIG_FILE_NAME);
	}

	public static void load() {
		ModKeyMappings.resetAll();
		ModQolOptions.resetAll();
		Path configPath = getConfigPath();
		if (!Files.exists(configPath)) {
			return;
		}

		try (BufferedReader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
			JsonElement rootElement = JsonParser.parseReader(reader);
			if (!rootElement.isJsonObject()) {
				EasyEnderchestMenuCommon.LOGGER.warn("Ignoring malformed config at {} (expected JSON object)", configPath);
				return;
			}
			JsonObject root = rootElement.getAsJsonObject();
			for (ModKeyMappings.KeyBind keyBind : ModKeyMappings.ALL) {
				JsonElement entry = root.get(keyBind.getId());
				if (entry == null) {
					continue;
				}
				if (entry.isJsonObject()) {
					JsonObject obj = entry.getAsJsonObject();
					JsonElement enabledElem = obj.get("enabled");
					if (enabledElem != null && enabledElem.isJsonPrimitive() && enabledElem.getAsJsonPrimitive().isBoolean()) {
						keyBind.setEnabled(enabledElem.getAsBoolean());
					} else {
						keyBind.setEnabled(true);
					}
					JsonElement keysElem = obj.get("keys");
					if (keysElem != null && keysElem.isJsonArray()) {
						List<InputConstants.Key> parsedKeys = new ArrayList<>();
						boolean invalidKey = false;
						for (JsonElement keyElem : keysElem.getAsJsonArray()) {
							if (!keyElem.isJsonPrimitive() || !keyElem.getAsJsonPrimitive().isString()) {
								invalidKey = true;
								continue;
							}
							String keyName = keyElem.getAsString();
							try {
								parsedKeys.add(InputConstants.getKey(keyName));
							} catch (Exception e) {
								invalidKey = true;
								EasyEnderchestMenuCommon.LOGGER.warn(
									"Invalid key '{}' for '{}' in {}, ignoring key",
									keyName,
									keyBind.getId(),
									configPath
								);
							}
						}
						if (!invalidKey || !parsedKeys.isEmpty()) {
							keyBind.setKeys(parsedKeys);
						}
					}
				} else if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
					// Legacy single-string format
					keyBind.setEnabled(true);
					String keyName = entry.getAsString();
					try {
						keyBind.setKey(InputConstants.getKey(keyName));
					} catch (Exception e) {
						EasyEnderchestMenuCommon.LOGGER.warn(
							"Invalid key '{}' for '{}' in {}, using default",
							keyName,
							keyBind.getId(),
							configPath
						);
					}
				}
			}
			JsonElement qolElement = root.get(QOL_SECTION_KEY);
			if (qolElement != null && qolElement.isJsonObject()) {
				JsonObject qolObj = qolElement.getAsJsonObject();
				for (ModQolOptions.QolOption option : ModQolOptions.ALL) {
					JsonElement optElem = qolObj.get(option.getId());
					if (optElem != null && optElem.isJsonPrimitive() && optElem.getAsJsonPrimitive().isBoolean()) {
						option.setEnabled(optElem.getAsBoolean());
					}
				}
			}
		} catch (IOException | JsonParseException | IllegalStateException e) {
			EasyEnderchestMenuCommon.LOGGER.warn("Failed to read config from {}, using defaults", configPath, e);
		}
	}

	public static void save() {
		Path configPath = getConfigPath();
		try {
			Path parent = configPath.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			JsonObject root = new JsonObject();
			JsonObject qolObj = new JsonObject();
			for (ModQolOptions.QolOption option : ModQolOptions.ALL) {
				qolObj.addProperty(option.getId(), option.isEnabled());
			}
			root.add(QOL_SECTION_KEY, qolObj);
			for (ModKeyMappings.KeyBind keyBind : ModKeyMappings.ALL) {
				JsonObject entry = new JsonObject();
				entry.addProperty("enabled", keyBind.isEnabled());
				JsonArray keysArray = new JsonArray();
				for (InputConstants.Key key : keyBind.getKeys()) {
					keysArray.add(key.getName());
				}
				entry.add("keys", keysArray);
				root.add(keyBind.getId(), entry);
			}
			try (BufferedWriter writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8)) {
				GSON.toJson(root, writer);
			}
		} catch (IOException e) {
			EasyEnderchestMenuCommon.LOGGER.warn("Failed to save config to {}", configPath, e);
		}
	}
}
