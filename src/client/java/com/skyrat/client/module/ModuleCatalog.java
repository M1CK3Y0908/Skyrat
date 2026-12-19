package com.skyrat.client.module;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The complete Jello-mode module catalog captured from SigmaClient. The order
 * of modules and category panels mirrors ClickGuiScreen: modules are sorted by
 * name, and each panel lists the modules of its category in that order.
 */
public final class ModuleCatalog {
	private static final Logger LOGGER = LoggerFactory.getLogger("skyrat");
	private static final String CATALOG_PATH = "/assets/skyrat/ui/module_catalog.json";
	private static ModuleCatalog instance;

	public final List<SkyRatModule> modules;
	public final List<String> categoryOrder;
	private final Map<String, List<SkyRatModule>> modulesByCategory = new LinkedHashMap<>();
	private final Map<String, SkyRatModule> modulesByName = new HashMap<>();

	private ModuleCatalog(List<SkyRatModule> modules, List<String> categoryOrder) {
		this.modules = Collections.unmodifiableList(modules);
		this.categoryOrder = Collections.unmodifiableList(categoryOrder);
		for (String category : categoryOrder) {
			this.modulesByCategory.put(category, new ArrayList<>());
		}
		for (SkyRatModule module : modules) {
			this.modulesByCategory.computeIfAbsent(module.category, key -> new ArrayList<>()).add(module);
			this.modulesByName.put(module.name, module);
		}
	}

	public static ModuleCatalog get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	public List<SkyRatModule> modulesFor(String category) {
		return modulesByCategory.getOrDefault(category, List.of());
	}

	public SkyRatModule moduleByName(String name) {
		return modulesByName.get(name);
	}

	private static ModuleCatalog load() {
		List<SkyRatModule> modules = new ArrayList<>();
		List<String> categoryOrder = new ArrayList<>();
		try (InputStream stream = ModuleCatalog.class.getResourceAsStream(CATALOG_PATH)) {
			if (stream == null) {
				LOGGER.error("SkyRat module catalog is missing at {}", CATALOG_PATH);
				return new ModuleCatalog(modules, categoryOrder);
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
			if (root.has("categoryOrder")) {
				JsonArray categories = root.getAsJsonArray("categoryOrder");
				for (JsonElement element : categories) {
					categoryOrder.add(element.getAsString());
				}
			}
			if (root.has("modules")) {
				for (JsonElement element : root.getAsJsonArray("modules")) {
					if (element.isJsonObject()) {
						modules.add(SkyRatModule.fromJson(element.getAsJsonObject()));
					}
				}
			}
			LOGGER.info("Loaded SkyRat module catalog: {} modules, {} categories", modules.size(), categoryOrder.size());
		} catch (Exception exception) {
			LOGGER.error("Failed to load SkyRat module catalog", exception);
		}
		return new ModuleCatalog(modules, categoryOrder);
	}
}
