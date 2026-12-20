package com.mentalfrostbyte.jello.managers;

import com.mentalfrostbyte.jello.module.Module;
import com.mentalfrostbyte.jello.module.data.ModuleCategory;
import com.mentalfrostbyte.jello.module.impl.gui.jello.KeyStrokes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Visual-only module registry. The original Sigma manager registered every
 * combat, movement, world and player module. In this migration only retained
 * visual modules are registered; all non-visual behaviour is intentionally
 * absent.
 */
public class ModuleManager {
    private final Map<Class<? extends Module>, Module> moduleMap = new LinkedHashMap<>();
    private final List<Module> modules = new ArrayList<>();

    public ModuleManager() {
        this.register(new KeyStrokes());
        this.enableDefaults();
    }

    private void register(Module module) {
        this.modules.add(module);
        this.moduleMap.put(module.getClass(), module);
    }

    private void enableDefaults() {
        // The HUD key display is part of the requested visual client and is
        // enabled on startup, mirroring the old Jello default configuration.
        this.getModuleByClass(KeyStrokes.class).setEnabled(true);
    }

    public Map<Class<? extends Module>, Module> getModuleMap() {
        return this.moduleMap;
    }

    public List<Module> getModules() {
        return this.modules;
    }

    public List<Module> getModulesByCategory(ModuleCategory category) {
        List<Module> result = new ArrayList<>();
        for (Module module : this.modules) {
            if (module.getCategoryBasedOnMode().equals(category)) {
                result.add(module);
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T getModuleByClass(Class<T> clazz) {
        Module module = this.moduleMap.get(clazz);
        return module != null ? (T) module : null;
    }

    public void reset() {
        for (Module module : this.modules) {
            module.setEnabled(false);
        }
        this.modules.clear();
        this.moduleMap.clear();
    }
}
