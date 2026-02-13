package com.hosttale.economyss.api;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import net.cfh.vault.VaultUnlockedServicesManager;
import net.milkbowl.vault2.economy.Economy;
import net.milkbowl.vault2.economy.EconomyResponse;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Economy provider for VaultUnlocked.
 * Uses the VaultUnlockedServicesManager API to access economy services.
 * All economy operations are executed on the main server thread to satisfy VaultUnlocked's threading requirements.
 * 
 * @see <a href="https://tne.gitbook.io/vaultunlocked/">VaultUnlocked Documentation</a>
 */
public class VaultUnlockedProvider extends BaseEconomyProvider {
    
    private Economy economy;
    private static final String PLUGIN_NAME = "EconomySS";
    
    public VaultUnlockedProvider(HytaleLogger logger) {
        super(logger);
    }
    
    @Override
    protected String getPluginIdentifier() {
        return "TheNewEconomy:VaultUnlocked";
    }
    
    @Override
    protected boolean isReady() {
        return economy != null;
    }
    
    @Override
    protected boolean initializeProvider() throws Exception {
        // Get the economy service from VaultUnlocked
        economy = VaultUnlockedServicesManager.get().economyObj();
        
        if (economy == null) {
            logger.atInfo().log("No economy service registered with VaultUnlocked yet");
            return false;
        }
        
        logger.atInfo().log("VaultUnlocked economy integration enabled");
        return true;
    }
    
    @Override
    protected boolean canRetryLater() {
        // VaultUnlocked services might not be registered immediately on startup
        // Allow retrying in case the economy plugin loads after us
        return economy == null;
    }
    
    @Override
    public String getName() {
        return "VaultUnlocked";
    }
    
    /**
     * Execute an economy operation on the WorldThread.
     * VaultUnlocked requires all economy operations to run on the WorldThread.
     * 
     * Uses World.execute() to ensure proper thread context (commands run on ForkJoinPool).
     */
    private <T> T executeOnMainThread(OperationCallback<T> callback, T defaultValue) {
        // Get the default world to execute on its WorldThread
        World world = Universe.get().getWorld("default");
        if (world == null) {
            logger.atSevere().log("Cannot execute economy operation: default world not available");
            return defaultValue;
        }
        
        CompletableFuture<T> future = new CompletableFuture<>();
        
        // Execute on the WorldThread using World.execute()
        world.execute(() -> {
            try {
                T result = callback.execute();
                future.complete(result);
            } catch (Throwable ex) {
                logger.atSevere().log("Error executing economy operation: " + ex.getMessage());
                future.completeExceptionally(ex);
            }
        });
        
        try {
            return future.get(10, TimeUnit.SECONDS); // Wait max 10 seconds
        } catch (Exception ex) {
            logger.atSevere().log("Failed to execute economy operation (timeout or interrupted): " + ex.getMessage());
            return defaultValue;
        }
    }
    
    @Override
    public double getBalance(String playerUuid) {
        return executeOperation("getBalance", playerUuid, () -> {
            return executeOnMainThread(() -> {
                UUID uuid = parseUuid(playerUuid);
                BigDecimal balance = economy.getBalance(PLUGIN_NAME, uuid);
                return balance != null ? balance.doubleValue() : 0.0;
            }, 0.0);
        }, 0.0);
    }
    
    @Override
    public boolean deposit(String playerUuid, double amount) {
        return executeOperation("deposit", playerUuid, () -> {
            return executeOnMainThread(() -> {
                UUID uuid = parseUuid(playerUuid);
                EconomyResponse response = economy.deposit(PLUGIN_NAME, uuid, BigDecimal.valueOf(amount));
                if (!response.transactionSuccess()) {
                    logger.atWarning().log("Deposit failed for %s: %s", playerUuid, response.errorMessage);
                    return false;
                }
                return true;
            }, false);
        }, false);
    }
    
    @Override
    public boolean withdraw(String playerUuid, double amount) {
        return executeOperation("withdraw", playerUuid, () -> {
            return executeOnMainThread(() -> {
                UUID uuid = parseUuid(playerUuid);
                EconomyResponse response = economy.withdraw(PLUGIN_NAME, uuid, BigDecimal.valueOf(amount));
                if (!response.transactionSuccess()) {
                    logger.atWarning().log("Withdraw failed for %s: %s", playerUuid, response.errorMessage);
                    return false;
                }
                return true;
            }, false);
        }, false);
    }
    
    @Override
    public boolean has(String playerUuid, double amount) {
        return executeOperation("has", playerUuid, () -> {
            return executeOnMainThread(() -> {
                UUID uuid = parseUuid(playerUuid);
                BigDecimal balance = economy.getBalance(PLUGIN_NAME, uuid);
                return balance != null && balance.doubleValue() >= amount;
            }, false);
        }, false);
    }
    
    @FunctionalInterface
    private interface OperationCallback<T> {
        T execute() throws Exception;
    }
}
