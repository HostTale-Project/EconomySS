package com.hosttale.economyss.api;

import com.hypixel.hytale.logger.HytaleLogger;

import java.util.UUID;

/**
 * Economy provider for EconomyAPI plugin.
 * Uses reflection to access the com.economy.api.EconomyAPI singleton.
 */
public class EconomyApiProvider extends BaseEconomyProvider {
    
    private Class<?> economyApiClass;
    private Object apiInstance;
    
    public EconomyApiProvider(HytaleLogger logger) {
        super(logger);
    }
    
    @Override
    protected String getPluginIdentifier() {
        return "Economy:EconomySystem";
    }
    
    @Override
    protected boolean isReady() {
        return economyApiClass != null && apiInstance != null;
    }
    
    @Override
    protected boolean initializeProvider() throws Exception {
        // Load the EconomyAPI class
        economyApiClass = Class.forName("com.economy.api.EconomyAPI");
        
        // Get singleton instance
        apiInstance = economyApiClass.getMethod("getInstance").invoke(null);
        
        if (apiInstance == null) {
            logger.atInfo().log("EconomyAPI instance not available");
            economyApiClass = null;
            return false;
        }
        
        logger.atInfo().log("EconomyAPI integration enabled");
        return true;
    }
    
    @Override
    public String getName() {
        return "EconomyAPI";
    }
    
    @Override
    public double getBalance(String playerUuid) {
        return executeOperation("getBalance", playerUuid, () -> {
            UUID uuid = parseUuid(playerUuid);
            Object result = economyApiClass.getMethod("getBalance", UUID.class).invoke(apiInstance, uuid);
            return result instanceof Double ? (Double) result : 0.0;
        }, 0.0);
    }
    
    @Override
    public boolean deposit(String playerUuid, double amount) {
        return executeOperation("deposit", playerUuid, () -> {
            UUID uuid = parseUuid(playerUuid);
            economyApiClass.getMethod("addBalance", UUID.class, double.class).invoke(apiInstance, uuid, amount);
            return true;
        }, false);
    }
    
    @Override
    public boolean withdraw(String playerUuid, double amount) {
        return executeOperation("withdraw", playerUuid, () -> {
            UUID uuid = parseUuid(playerUuid);
            Object result = economyApiClass.getMethod("removeBalance", UUID.class, double.class).invoke(apiInstance, uuid, amount);
            return Boolean.TRUE.equals(result);
        }, false);
    }
    
    @Override
    public boolean has(String playerUuid, double amount) {
        return executeOperation("has", playerUuid, () -> {
            UUID uuid = parseUuid(playerUuid);
            Object result = economyApiClass.getMethod("hasBalance", UUID.class, double.class).invoke(apiInstance, uuid, amount);
            return Boolean.TRUE.equals(result);
        }, false);
    }
}
