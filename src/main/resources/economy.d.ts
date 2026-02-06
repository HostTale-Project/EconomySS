// Type definitions for EconomySS Extension
// Economy API for JavaScript mods

/**
 * Economy API - provided by EconomySS extension.
 * Requires EconomySS plugin to be installed.
 */
interface EconomyApi {
  /**
   * Check if economy system is available.
   * Returns false if no economy provider plugin is installed.
   */
  isAvailable(): boolean;

  /**
   * Get player's balance.
   * @param playerUuid Player UUID
   * @returns Balance amount, or 0.0 if not available
   */
  balance(playerUuid: string): number;

  /**
   * Deposit amount to player's account.
   * Emits economy:balance-changed event on success.
   * @param playerUuid Player UUID
   * @param amount Amount to deposit
   * @returns true if successful
   */
  deposit(playerUuid: string, amount: number): boolean;

  /**
   * Withdraw amount from player's account.
   * Emits economy:balance-changed event on success.
   * @param playerUuid Player UUID
   * @param amount Amount to withdraw
   * @returns true if successful
   */
  withdraw(playerUuid: string, amount: number): boolean;

  /**
   * Check if player has sufficient balance.
   * @param playerUuid Player UUID
   * @param amount Amount to check
   * @returns true if player has at least this amount
   */
  has(playerUuid: string, amount: number): boolean;

  /**
   * Get the name of the active economy provider.
   * @returns Provider name (e.g., "EconomyAPI", "EliteEssentials") or "None"
   */
  getName(): string;
}

/** Economy API - provided by EconomySS extension (requires EconomySS plugin) */
declare const economy: EconomyApi;
