package com.hosttale.economyss.api;

import com.hosttale.simplescripting.extension.ExtensionEventBus;
import com.hypixel.hytale.logger.HytaleLogger;

import java.util.ArrayList;
import java.util.List;

/**
 * JS API facade for economy integration.
 * Supports multiple economy providers (VaultUnlocked, EliteEssentials, etc.).
 * Uses lazy initialization and provider priority to find an available economy system.
 */
public final class EconomyApi {

    private final HytaleLogger logger;
    private final ExtensionEventBus eventBus;
    private final List<EconomyProvider> providers;
    private EconomyProvider activeProvider;
    private boolean initialized = false;

    public EconomyApi(HytaleLogger logger, ExtensionEventBus eventBus) {
        this.logger = logger.getSubLogger("economy");
        this.eventBus = eventBus;
        this.providers = new ArrayList<>();
        
        // Register providers in priority order
        // VaultUnlocked first as it's the most standard API
        providers.add(new VaultUnlockedProvider(logger.getSubLogger("vaultunlocked")));
        providers.add(new EliteEssentialsProvider(logger.getSubLogger("eliteessentials")));
    }

    private synchronized EconomyProvider getProvider() {
        if (initialized) {
            return activeProvider;
        }
        
        initialized = true;
        
        // Try each provider in order until one is available
        for (EconomyProvider provider : providers) {
            if (provider.isAvailable()) {
                activeProvider = provider;
                logger.atInfo().log("Using economy provider: " + provider.getName());
                
                // Emit event that economy is available
                if (eventBus != null) {
                    eventBus.emit("economy:ready", provider.getName());
                }
                
                return activeProvider;
            }
        }
        
        logger.atInfo().log("No economy provider available");
        return null;
    }

    public boolean isAvailable() {
        return getProvider() != null;
    }

    /**
     * Get player's balance in default currency/world.
     */
    public double balance(String playerUuid) {
        EconomyProvider provider = getProvider();
        return provider != null ? provider.getBalance(playerUuid) : 0.0;
    }

    /**
     * Deposit amount to player's account.
     */
    public boolean deposit(String playerUuid, double amount) {
        EconomyProvider provider = getProvider();
        if (provider != null && provider.deposit(playerUuid, amount)) {
            // Emit balance change event
            if (eventBus != null) {
                eventBus.emit("economy:balance-changed", 
                    new BalanceChangeEvent(playerUuid, amount, "deposit"));
            }
            return true;
        }
        return false;
    }

    /**
     * Withdraw amount from player's account.
     */
    public boolean withdraw(String playerUuid, double amount) {
        EconomyProvider provider = getProvider();
        if (provider != null && provider.withdraw(playerUuid, amount)) {
            // Emit balance change event
            if (eventBus != null) {
                eventBus.emit("economy:balance-changed", 
                    new BalanceChangeEvent(playerUuid, -amount, "withdraw"));
            }
            return true;
        }
        return false;
    }

    /**
     * Check if player has sufficient balance.
     */
    public boolean has(String playerUuid, double amount) {
        EconomyProvider provider = getProvider();
        return provider != null && provider.has(playerUuid, amount);
    }

    /**
     * Get economy provider name.
     */
    public String getName() {
        EconomyProvider provider = getProvider();
        return provider != null ? provider.getName() : "None";
    }
    
    /**
     * Event payload for balance changes.
     */
    public static class BalanceChangeEvent {
        public final String playerUuid;
        public final double amount;
        public final String type;
        
        public BalanceChangeEvent(String playerUuid, double amount, String type) {
            this.playerUuid = playerUuid;
            this.amount = amount;
            this.type = type;
        }
    }
}
