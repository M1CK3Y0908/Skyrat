package com.mentalfrostbyte.jello.managers;

import com.mentalfrostbyte.jello.module.Module;
import com.mentalfrostbyte.jello.module.data.ModuleCategory;
import com.mentalfrostbyte.jello.module.impl.gui.jello.ActiveMods;
import com.mentalfrostbyte.jello.module.impl.gui.jello.BrainFreeze;
import com.mentalfrostbyte.jello.module.impl.gui.jello.Compass;
import com.mentalfrostbyte.jello.module.impl.gui.jello.Coords;
import com.mentalfrostbyte.jello.module.impl.gui.jello.KeyStrokes;
import com.mentalfrostbyte.jello.module.impl.gui.jello.Watermark;

import java.util.ArrayList;
import java.util.Comparator;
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
    private boolean initialized;

    public ModuleManager() {
        this.register(new KeyStrokes());
        this.register(new ActiveMods());
        this.register(new BrainFreeze());
        this.register(new Compass());
        this.register(new Coords());
        this.register(new Watermark());

        // Preserve the old manager's alphabetical module order; it determines
        // both ClickGui row order and category-panel order.
        this.modules.sort(Comparator.comparing(Module::getFormattedName));
        for (Module module : this.modules) {
            this.moduleMap.put(module.getClass(), module);
        }
        this.enableDefaults();
    }

    /**
     * Runs module initialization once the Client singleton is fully constructed.
     * The old manager initialized modules after registration; doing that inside
     * Client's field initializer would expose a null Client to module code.
     */
    public void initializeModules() {
        if (this.initialized) {
            return;
        }
        this.initialized = true;
        for (Module module : this.modules) {
            module.initialize();
        }
    }

    private void register(Module module) {
        this.modules.add(module);
    }

    private void enableDefaults() {
        // All retained visual modules are enabled in the visual-only default
        // profile: key display, active-mod list, BrainFreeze snow, compass,
        // coordinates and the SkyRat watermark.
        this.getModuleByClass(KeyStrokes.class).setEnabled(true);
        this.getModuleByClass(ActiveMods.class).setEnabled(true);
        this.getModuleByClass(BrainFreeze.class).setEnabled(true);
        this.getModuleByClass(Compass.class).setEnabled(true);
        this.getModuleByClass(Coords.class).setEnabled(true);
        this.getModuleByClass(Watermark.class).setEnabled(true);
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
        this.initialized = false;
    }
}
