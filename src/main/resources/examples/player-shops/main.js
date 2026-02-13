// Player Shops - Buy/sell items with economy integration

var ITEMS_PER_PAGE = 10;

function onEnable() {
    db.execute('CREATE TABLE IF NOT EXISTS shop_prices (item_id TEXT PRIMARY KEY, buy_price REAL, sell_price REAL)');
    
    var count = db.query('SELECT COUNT(*) as cnt FROM shop_prices')[0].cnt;
    if (count === 0) {
        addDefaultPrices();
    }
    
    commands.register('shop', function(context) {
        var player = context.sender();
        var args = context.args();
        
        if (args.length === 0) {
            context.reply(ui.color('=== Shop Commands ===', '#FFD700'));
            context.reply('/shop list [page] - Browse items');
            context.reply('/shop info <item> - Item prices');
            context.reply('/shop buy <item> <qty> - Purchase');
            context.reply('/shop sell <item> <qty> - Sell');
            return;
        }
        
        var sub = String(args[0]).toLowerCase();
        
        if (sub === 'list') {
            var page = args.length > 1 ? parseInt(args[1]) : 1;
            listShopItems(context, page);
        } else if (sub === 'buy') {
            if (args.length < 3) {
                context.reply(ui.color('Usage: /shop buy <item> <quantity>', '#FF0000'));
                return;
            }
            buyItem(player, context, args[1], parseInt(args[2]));
        } else if (sub === 'sell') {
            if (args.length < 3) {
                context.reply(ui.color('Usage: /shop sell <item> <quantity>', '#FF0000'));
                return;
            }
            sellItem(player, context, args[1], parseInt(args[2]));
        } else if (sub === 'info') {
            if (args.length < 2) {
                context.reply(ui.color('Usage: /shop info <item>', '#FF0000'));
                return;
            }
            showItemInfo(context, args[1]);
        } else {
            context.reply(ui.color('Unknown command. Use /shop for help', '#FF0000'));
        }
    });
    
    console.info('Player Shops enabled - /shop');
}

function listShopItems(context, page) {
    var allItems = db.query('SELECT item_id, buy_price, sell_price FROM shop_prices ORDER BY item_id');
    
    if (allItems.length === 0) {
        context.reply(ui.color('Shop is empty!', '#FF0000'));
        return;
    }
    
    var totalPages = Math.ceil(allItems.length / ITEMS_PER_PAGE);
    page = Math.max(1, Math.min(page, totalPages));
    
    var startIdx = (page - 1) * ITEMS_PER_PAGE;
    var endIdx = Math.min(startIdx + ITEMS_PER_PAGE, allItems.length);
    
    context.reply(ui.color('=== Server Shop (Page ' + page + '/' + totalPages + ') ===', '#FFD700'));
    
    for (var i = startIdx; i < endIdx; i++) {
        var item = allItems[i];
        var buyText = item.buy_price > 0 ? 'Buy $' + item.buy_price : '';
        var sellText = item.sell_price > 0 ? 'Sell $' + item.sell_price : '';
        var prices = [buyText, sellText].filter(function(s) { return s; }).join(' | ');
        context.reply(ui.join(ui.color(item.item_id + ': ', '#00FFFF'), prices));
    }
    
    if (page < totalPages) {
        context.reply(ui.color('[Next: /shop list ' + (page + 1) + ']', '#808080'));
    }
}

function showItemInfo(context, itemId) {
    var data = db.queryOne('SELECT * FROM shop_prices WHERE item_id = ?', [itemId]);
    
    if (!data) {
        context.reply(ui.color('Item "' + itemId + '" not found!', '#FF0000'));
        return;
    }
    
    context.reply(ui.color('=== ' + itemId + ' ===', '#FFD700'));
    if (data.buy_price > 0) {
        context.reply(ui.color('Buy: $' + data.buy_price, '#00FF00'));
    } else {
        context.reply(ui.color('Cannot be purchased', '#808080'));
    }
    
    if (data.sell_price > 0) {
        context.reply(ui.color('Sell: $' + data.sell_price, '#FFFF00'));
    } else {
        context.reply(ui.color('Cannot be sold', '#808080'));
    }
}

function buyItem(player, context, itemId, quantity) {
    if (!economy.isAvailable()) {
        context.reply(ui.color('Economy system not available!', '#FF0000'));
        return;
    }
    
    if (quantity <= 0 || isNaN(quantity)) {
        context.reply(ui.color('Invalid quantity!', '#FF0000'));
        return;
    }
    
    var data = db.queryOne('SELECT buy_price FROM shop_prices WHERE item_id = ?', [itemId]);
    
    if (!data || data.buy_price <= 0) {
        context.reply(ui.color('Item cannot be purchased!', '#FF0000'));
        return;
    }
    
    var totalCost = data.buy_price * quantity;
    var uuid = player.getId();
    
    if (!economy.has(uuid, totalCost)) {
        var balance = economy.balance(uuid);
        context.reply(ui.color('Need $' + totalCost + ', have $' + balance, '#FF0000'));
        return;
    }
    
    var inv = player.getInventory();
    if (!inv) {
        context.reply(ui.color('Error accessing inventory!', '#FF0000'));
        return;
    }
    
    var stack = inventory.createStack(itemId, quantity);
    if (!inv.canAddItems([stack])) {
        context.reply(ui.color('Not enough inventory space!', '#FF0000'));
        return;
    }
    
    if (economy.withdraw(uuid, totalCost)) {
        inv.addItems([stack]);
        context.reply(ui.color('Purchased ' + quantity + 'x ' + itemId + ' for $' + totalCost, '#00FF00'));
        context.reply(ui.color('Balance: $' + economy.balance(uuid), '#00FFFF'));
    } else {
        context.reply(ui.color('Transaction failed - please try again', '#FF0000'));
        console.error('[Shop] Withdraw failed: $' + totalCost + ' from ' + uuid);
    }
}

function sellItem(player, context, itemId, quantity) {
    if (!economy.isAvailable()) {
        context.reply(ui.color('Economy system not available!', '#FF0000'));
        return;
    }
    
    if (quantity <= 0 || isNaN(quantity)) {
        context.reply(ui.color('Invalid quantity!', '#FF0000'));
        return;
    }
    
    var data = db.queryOne('SELECT sell_price FROM shop_prices WHERE item_id = ?', [itemId]);
    if (!data || data.sell_price <= 0) {
        context.reply(ui.color('Item cannot be sold!', '#FF0000'));
        return;
    }
    
    var inv = player.getInventory();
    if (!inv) {
        context.reply(ui.color('Error accessing inventory!', '#FF0000'));
        return;
    }
    
    var hasQuantity = inv.getQuantity(itemId);
    if (hasQuantity < quantity) {
        context.reply(ui.color('You only have ' + hasQuantity + 'x ' + itemId, '#FF0000'));
        return;
    }
    
    var stack = inventory.createStack(itemId, quantity);
    var removeResult = inv.removeItem(stack);
    
    if (removeResult.success) {
        var totalEarned = data.sell_price * quantity;
        var uuid = player.getId();
        economy.deposit(uuid, totalEarned);
        context.reply(ui.color('Sold ' + quantity + 'x ' + itemId + ' for $' + totalEarned, '#00FF00'));
        context.reply(ui.color('Balance: $' + economy.balance(uuid), '#00FFFF'));
    } else {
        context.reply(ui.color('Failed to remove items!', '#FF0000'));
    }
}

function addDefaultPrices() {
    var defaults = [
        ['Wood_Beech_Trunk', 5, 3],
        ['Rock_Stone_Cobble_Half', 3, 2],
        ['Rock_Gem_Emerald', 20, 15],
        ['Rock_Gem_Ruby', 50, 40],
        ['Rock_Gem_Diamond', 100, 80],
        ['Rock_Gem_Topaz', 8, 5],
        ['Food_Bread', 10, 6],
        ['Tool_Pickaxe_Wood', 15, 10],
        ['Tool_Pickaxe_Copper', 30, 20]
    ];
    
    for (var i = 0; i < defaults.length; i++) {
        db.execute('INSERT INTO shop_prices VALUES (?, ?, ?)', defaults[i]);
    }
}

function onDisable() {
    console.info('Player Shops disabled');
}
