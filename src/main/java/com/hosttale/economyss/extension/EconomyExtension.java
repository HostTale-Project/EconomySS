package com.hosttale.economyss.extension;

import com.hosttale.economyss.api.EconomyApi;
import com.hosttale.simplescripting.extension.ExtensionContext;
import com.hosttale.simplescripting.extension.SimpleScriptingExtension;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Extension that adds economy API to SimpleScripting.
 * Demonstrates how external plugins can extend the JS environment.
 */
public class EconomyExtension implements SimpleScriptingExtension {
    
    @Override
    public String getExtensionId() {
        return "economy-ss";
    }
    
    @Override
    public int getPriority() {
        return 50; // Load before most extensions
    }
    
    @Override
    public void onRegister(ExtensionContext context) {
        // Register global "economy" API
        context.registerGlobalApi("economy", (modId, runtime, logger) -> 
            new EconomyApi(logger, context.getEventBus())
        );
        
        context.getLogger().atInfo().log("Economy extension registered - economy API available to JS mods");
        context.getLogger().atInfo().log("JS mods can now listen to economy events:");
        context.getLogger().atInfo().log("  - economy:ready (payload: provider name)");
        context.getLogger().atInfo().log("  - economy:balance-changed (payload: {playerUuid, amount, type})");
    }
    
    @Override
    public void onDisable() {
        // No cleanup needed - extension registry handles unregistration
    }
    
    @Override
    public String getTypeDefinitions() {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("economy.d.ts")) {
            if (in == null) {
                return null;
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
    
    @Override
    public String[] getExampleModPaths() {
        return new String[]{"examples/player-shops"};
    }
}

