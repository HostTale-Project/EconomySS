package com.hosttale.economyss.api;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.server.core.plugin.PluginManager;

import java.util.UUID;

/**
 * Abstract base class for economy providers.
 * Provides common functionality for plugin detection, UUID handling, and error logging.
 */
public abstract class BaseEconomyProvider implements EconomyProvider {
    
    protected final HytaleLogger logger;
    protected boolean initialized = false;
    
    protected BaseEconomyProvider(HytaleLogger logger) {
        this.logger = logger;
    }
    
    /**
     * Get the plugin identifier string (e.g., "TheNewEconomy:VaultUnlocked").
     */
    protected abstract String getPluginIdentifier();
    
    /**
     * Attempt to initialize the provider after plugin is found.
     * @return true if initialization successful
     */
    protected abstract boolean initializeProvider() throws Exception;
    
    /**
     * Check if provider is currently ready.
     */
    protected abstract boolean isReady();
    
    @Override
    public final boolean isAvailable() {
        if (isReady()) {
            return true;
        }
        
        if (initialized) {
            return false; // Already tried and failed permanently
        }
        
        try {
            PluginManager pm = PluginManager.get();
            if (pm == null) {
                logger.atInfo().log("PluginManager not available");
                initialized = true;  // Hard failure
                return false;
            }
            
            PluginIdentifier pluginId = PluginIdentifier.fromString(getPluginIdentifier());
            if (pm.getPlugin(pluginId) == null) {
                logger.atInfo().log(getName() + " plugin not found");
                initialized = true;  // Hard failure
                return false;
            }
            
            logger.atInfo().log(getName() + " plugin found, attempting to initialize");
            boolean success = initializeProvider();
            
            // Only mark as permanently failed if it's not a temporary "service not ready" situation
            if (!success && !canRetryLater()) {
                initialized = true;
            }
            
            return success;
            
        } catch (ClassNotFoundException e) {
            logger.atInfo().log(getName() + " classes not found");
            initialized = true;  // Hard failure
        } catch (Exception e) {
            logger.atWarning().log("Failed to initialize " + getName() + " economy: " + e.getClass().getName() + " - " + e.getMessage());
            initialized = true;  // Hard failure
        }
        
        return false;
    }
    
    /**
     * Override this if the provider can retry initialization later.
     * Return true if the failure was temporary (e.g., service not registered yet).
     */
    protected boolean canRetryLater() {
        return false;
    }
    
    /**
     * Parse UUID string with proper error handling.
     */
    protected UUID parseUuid(String playerUuid) throws IllegalArgumentException {
        return UUID.fromString(playerUuid);
    }
    
    /**
     * Execute an economy operation with standardized error handling.
     */
    protected <T> T executeOperation(String operation, String playerUuid, OperationCallback<T> callback, T defaultValue) {
        if (!isReady()) {
            return defaultValue;
        }
        
        try {
            return callback.execute();
        } catch (IllegalArgumentException e) {
            logger.atSevere().log("Invalid UUID for " + operation + ": " + playerUuid);
            return defaultValue;
        } catch (Exception e) {
            logger.atSevere().log("Error during " + operation + " for " + playerUuid + ": " + e.getMessage());
            return defaultValue;
        }
    }
    
    @FunctionalInterface
    protected interface OperationCallback<T> {
        T execute() throws Exception;
    }
}
