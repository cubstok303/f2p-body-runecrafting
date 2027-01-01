# F2P Body Tiara Runecrafting

A RuneLite plugin for free-to-play body tiara runecrafting with the skull sceptre and energy potions. It reminds you to restock energy potions and bone fragments before you run out, so you don't have to track stamina and sceptre charges yourself.

The plugin only shows information. It never clicks, moves items, uses items, or sends game input for you.

## Features

- **Status widget:** A draggable panel, bottom right by default, that shows the next action you need. It appears only while logged in.
- **Screen tint:** A whole-screen tint in a low color (stamina is low) or a critical color (stamina or sceptre charges are critical). Each color includes its opacity.
- **Inventory highlights:** Outlines around energy potions and bone fragments when they're useful.
- **Bank highlights:** Outlines around the items you need to withdraw, shown only while the bank is open.

## How the sceptre count is tracked

The plugin reads your skull sceptre's charges from game messages: when you divine it, teleport with it, or recharge it. Until one of those happens, the widget shows "Divine sceptre to read charges," and the screen and highlights stay off. The charge count is saved, so it's still known after you restart RuneLite.

The plugin doesn't track bone fragments or energy potions from the sceptre. It reads them from your inventory and your bank, and the bank counts update only when you open the bank.

## Widget lines

The widget shows at most one use or drink line and one withdraw line:

| Line | When it shows |
| --- | --- |
| Divine sceptre to read charges | The sceptre charge count is unknown |
| Use bones | You carry bone fragments and the sceptre isn't at its maximum |
| Drink N doses | You carry an energy potion and stamina is at or below 85. N is the number of doses needed to reach 100, limited to the doses you carry |
| Withdraw bones | The sceptre is at or below your threshold and you carry no bone fragments |
| Withdraw stamina | Stamina is at or below your threshold and you carry no energy potion |
| No bones in bank / No potions in bank / No 4 dose potions in bank | A withdraw line is showing, but the bank you last opened has none of that item |
| ALL STOCKED | Nothing needs doing |

## Settings

| Setting | Default | What it controls |
| --- | --- | --- |
| Stamina threshold | 40 | Withdraw stamina line, bank potion highlight, and the low tint |
| Stamina critical level | 22 | Stamina below this turns the screen the critical color |
| Sceptre threshold | 1 | Withdraw bones line, critical tint, and bank bone highlight. Choose 0 or 1 |
| Show partial potions | Off | Highlights any bank energy potion with enough doses for your stamina, not only 4-dose potions |
| Critical color | Red, 50% opacity | Screen tint when stamina or the sceptre is critical |
| Low color | Yellow, 50% opacity | Screen tint when stamina is low but not critical |
| Inventory highlight | Red | Outline color for items in your inventory |
| Bank highlight | Red | Outline color for items in your bank |

## Limitations

- The plugin can't know the sceptre's charge count until a divine, teleport, or recharge message appears. Dying while holding an imbued sceptre may destroy it, but the plugin keeps the last known count, so it may be out of date until the next message.
- The maximum charges are set from the full recharge message. Until that message is seen, the plugin assumes 10.
- Bank items are read only when the bank is open. Between visits, the plugin uses the counts from the last time you opened it.
- Stamina is read from your run energy, so the drink amounts assume 15 energy per dose.

## Feedback

Report issues or suggest changes on the project's GitHub issues page.