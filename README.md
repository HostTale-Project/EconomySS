# EconomySS - Economy Extension for SimpleScripting

A SimpleScripting extension that provides multi-provider economy integration for JavaScript mods. Supports VaultUnlocked, EliteEssentials, and other economy plugins.

## Features

✅ **Multi-Provider Support** - Automatically detects and integrates with economy plugins  
✅ **VaultUnlocked Integration** - First-class support for the VaultUnlocked API  
✅ **TypeScript Definitions** - Complete type definitions for the economy API  
✅ **Example Mod Included** - Player shops example demonstrating the economy API  
✅ **Event System** - Balance change notifications via extension event bus  
✅ **Clean JS API** - Simple, promise-like interface for JS mods

---

## Supported Economy Providers

EconomySS automatically detects and integrates with the following economy plugins (in priority order):

1. **VaultUnlocked** (recommended) - Universal economy API compatible with multiple economy plugins
2. **EliteEssentials** - Built-in economy system

### Using VaultUnlocked

VaultUnlocked is the recommended provider as it acts as a bridge to many economy plugins:

- EconTale
- TheEconomy
- DynastyEconomy
- Coins
- Maiconomy
- EcoTale
- EasyEcon

To use VaultUnlocked:

1. Install [VaultUnlocked](https://www.curseforge.com/hytale/mods/vaultunlocked) plugin
2. Install any VaultUnlocked-compatible economy plugin
3. Install EconomySS - it will automatically detect and use VaultUnlocked

**Note**: EconomySS automatically handles VaultUnlocked's threading requirements. All economy operations are executed on the main server thread transparently, so JavaScript mods can use a simple synchronous API.

---

## Installation

### Prerequisites

- **Hytale Server** with SimpleScripting plugin installed
- **Java 25 JDK** for building
- **Economy Provider** (VaultUnlocked + compatible economy plugin, or EliteEssentials)

### Build & Install

```bash
./gradlew build
```

Copy `build/libs/EconomySS-1.0.0.jar` to your server's plugins folder alongside SimpleScripting.

### Verify Installation

Check server logs for:
```
[SimpleScripting] Extension 'economy-ss' registered with priority 50
[EconomySS] Economy provider: VaultUnlocked
```

---

## For JavaScript Mod Developers

### Using the Economy API

The `economy` global is automatically available in all JS mods when EconomySS is installed:

```javascript
function onEnable() {
  // Check if economy is available
  if (!economy.isAvailable()) {
    log.warn("No economy provider found!");
    return;
  }
  
  log.info("Economy provider: " + economy.getName());
  
  commands.register({
    name: "balance",
    executor: (sender, args) => {
      const uuid = sender.getUuid();
      const balance = economy.balance(uuid);
      sender.sendMessage("§aYour balance: $" + balance.toFixed(2));
    }
  });
}
```

### API Methods

```typescript
interface EconomyApi {
  /** Check if an economy provider is available */
  isAvailable(): boolean;
  
  /** Get the name of the current economy provider */
  getName(): string;
  
  /** Get a player's balance */
  balance(playerUuid: string): number;
  
  /** Deposit money to a player's account */
  deposit(playerUuid: string, amount: number): boolean;
  
  /** Withdraw money from a player's account */
  withdraw(playerUuid: string, amount: number): boolean;
  
  /** Check if a player has at least the specified amount */
  has(playerUuid: string, amount: number): boolean;
}
```

### Complete Example: Shop System

See the bundled `player-shops` example mod for a complete implementation:

```javascript
// Simplified shop command
commands.register({
  name: "shop",
  executor: (sender, args) => {
    if (args.length === 0) {
      sender.sendMessage("§e/shop buy <item>");
      return;
    }
    
    const item = args[0];
    const price = shopPrices[item] || 100;
    
    if (economy.withdraw(sender.getUuid(), price)) {
      // Give item to player
      sender.sendMessage("§aPurchased " + item + " for $" + price);
    } else {
      sender.sendMessage("§cNot enough money! Need $" + price);
    }
  }
});
```

---

## Bundled Example Mod

EconomySS includes a **player-shops** example that demonstrates:

- Price configuration
- Purchase commands
- Balance checking
- Transaction feedback
- Database integration for shop data

The example is installed on first server run with `"enabled": false`. Enable it in `mods/SimpleScripting/mods-js/player-shops/mod.json` by setting `"enabled": true`.

---

## For Extension Developers

### How EconomySS Extends SimpleScripting

EconomySS demonstrates all extension capabilities:

#### 1. Extension Registration

```java
public class EconomyExtension implements SimpleScriptingExtension {
    
    @Override
    public String getExtensionId() {
        return "economy-ss";
    }
    
    @Override
    public int getPriority() {
        return 50;  // Core extension priority
    }
    
    @Override
    public void onRegister(ExtensionContext context) {
        // Register the economy API
        context.registerGlobalApi("economy", (modId, runtime, logger) -> 
            new EconomyApi(logger, context.getEventBus())
        );
    }
}
```

#### 2. TypeScript Definitions

```java
@Override
public String getTypeDefinitions() {
    try (InputStream in = getClass().getClassLoader()
            .getResourceAsStream("economy.d.ts")) {
        if (in == null) return null;
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
        return null;
    }
}
```

The `economy.d.ts` file is automatically merged with core types when JS mods run `/createmod` or `/updatetypes`.

#### 3. Example Mods

```java
@Override
public String[] getExampleModPaths() {
    return new String[] {"examples/player-shops"};
}
```

Example mods are installed on first run with complete type definitions (core + all extensions).

#### 4. Event System

```java
public class EconomyApi {
    private final ExtensionEventBus eventBus;
    
    public boolean deposit(String uuid, double amount) {
        boolean success = provider.deposit(uuid, amount);
        if (success) {
            eventBus.emit("economy:balance-changed", 
                new BalanceEvent(uuid, amount, "deposit"));
        }
        return success;
    }
}
```

JS mods can listen:
```javascript
extensions.on("economy:balance-changed", event => {
  log.info("Balance changed: " + event.type);
});
```

---

## Architecture

### Multi-Provider Support

EconomySS uses an adapter pattern to support multiple economy plugins:

```
EconomyApi (exposed to JS)
    ↓
EconomyProvider (interface)
    ↓
├── VaultUnlockedProvider
├── EliteEssentialsProvider
└── (future providers)
```

The active provider is auto-detected at runtime.

### Per-Mod Isolation

Each JS mod gets its own `EconomyApi` instance created by the factory:

```java
context.registerGlobalApi("economy", (modId, runtime, logger) -> 
    new EconomyApi(logger, eventBus)  // New instance per mod
);
```

This ensures mods can't interfere with each other's economy operations.

---

## Development

### Building

```bash
./gradlew build
```

### Testing Locally

1. Build SimpleScripting and EconomySS
2. Copy both JARs to server plugins
3. Install an economy provider (VaultUnlocked or EliteEssentials)
4. Check logs for successful registration

### Adding New Economy Providers

1. Implement `EconomyProvider` interface
2. Add detection logic in `EconomyProviderRegistry`
3. Update documentation

---

## License

MIT License - See LICENSE file for details

---

## Support

- [SimpleScripting Wiki](../hosttale-wiki/) - Full extension documentation
- [Report Issues](https://github.com/your-repo/issues)
- [Extension API Reference](../hosttale-wiki/src/content/docs/simplescripting/api/extensions.md)

---

## Contributing

Contributions are welcome! Please:

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Submit a pull request

---

## License

This template is released under the MIT License. You are free to use it for any purpose.

---

## Support

- **Issues:** [GitHub Issues](https://github.com/yourusername/hytale-plugin-template/issues)
- **Documentation:** [Hytale Modding Docs](https://github.com/yourusername/hytale-modding)
- **Community:** Join the Hytale modding community

---

## Credits

Created by the Hytale modding community.

Based on best practices from production Hytale plugins.

---

**Happy Modding! 🎮**
