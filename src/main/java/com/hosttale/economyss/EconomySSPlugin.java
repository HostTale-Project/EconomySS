package com.hosttale.economyss;

import com.hosttale.economyss.extension.EconomyExtension;
import com.hosttale.simplescripting.SimpleScriptingPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.plugin.PluginManager;

import javax.annotation.Nonnull;

/**
 * EconomySS - Economy extension for SimpleScripting.
 * Provides economy API to JavaScript mods via the extension system.
 */
public class EconomySSPlugin extends JavaPlugin {
    
    private EconomyExtension extension;
    
    public EconomySSPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }
    
    @Override
    protected void setup() {
        getLogger().atInfo().log("Setting up EconomySS");
        
        // Find SimpleScripting plugin
        PluginManager pluginManager = PluginManager.get();
        if (pluginManager == null) {
            getLogger().atWarning().log("PluginManager not available - extension disabled");
            return;
        }
        
        JavaPlugin ssPlugin = null;
        try {
            // Try to find SimpleScripting plugin by name
            // This assumes SimpleScripting is already loaded
            var plugins = pluginManager.getPlugins();
            for (var plugin : plugins) {
                if (plugin instanceof SimpleScriptingPlugin) {
                    ssPlugin = (SimpleScriptingPlugin) plugin;
                    break;
                }
            }
        } catch (Exception e) {
            getLogger().atSevere().log("Error finding SimpleScripting: " + e.getMessage());
        }
        
        if (ssPlugin instanceof SimpleScriptingPlugin simpleScripting) {
            extension = new EconomyExtension();
            simpleScripting.getExtensionRegistry().registerExtension(extension);
            getLogger().atInfo().log("Registered with SimpleScripting extension system");
        } else {
            getLogger().atWarning().log("SimpleScripting not found - economy extension disabled");
            getLogger().atWarning().log("Ensure SimpleScripting is installed and loads before EconomySS");
        }
    }
    
    @Override
    protected void shutdown() {
        getLogger().atInfo().log("Shutting down EconomySS");
    }
}
