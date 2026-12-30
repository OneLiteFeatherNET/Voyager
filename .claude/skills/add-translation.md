---
name: add-translation
description: Add a new player-facing message key to the game or setup server in both locales, with <arg:N> placeholders. Use whenever a string shown to a player is added or changed.
---
# Add Translation

Follows `docs/guides/how-to-add-a-translation.md` (ADR-0038). The rebuild ships `en_US` (required) and `de_DE`.

## Inputs required

- Product: game server (the `*Messages` class of the domain, such as `LobbyMessages`) or setup server (`SetupMessages`), both in `voyager/platform/src/main/java/net/elytrarace/voyager/platform/text/`
- Key name, English text, German text (informal "du"), and the number of runtime arguments

## Rules

- Placeholders are MiniMessage `<arg:N>`, zero-indexed. Never `{N}`: it renders as literal text.
- The German line has the same key, the same `<arg:N>` indices and the same `<c-*>`/`<m-*>` tags as the English line.
- Times keep `.` as the decimal separator.
- A key with a `.one` sibling needs `.one` and `.other` in every locale.
- No `Component.translatable`, `MiniMessage.deserialize` or `String` sent to a `CommandSender` outside `net.elytrarace.voyager.platform.text`.

## Steps

1. Add a key constant and a method to the matching `*Messages` class (game) or `SetupMessages` (setup). Use the constant, never a literal in the method body.
2. Add the line to the English file, then the German file:

| Product | English | German |
|---|---|---|
| Game server | `voyager/server/src/main/resources/voyager_en_US.properties` | `voyager/server/src/main/resources/voyager_de_DE.properties` |
| Setup server | `voyager/setup/src/main/resources/voyager_setup_en_US.properties` | `voyager/setup/src/main/resources/voyager_setup_de_DE.properties` |

3. Verify: `heavy ./gradlew :voyager:fitness:test --max-workers=2`. `MessageBundleParityTest` fails when a key is missing in either locale, is defined in one locale only, changes a placeholder or a tag, uses `{N}`, or lacks a plural form.

## Output

- One new line in each of the two `.properties` files
- A `*Messages` method that the call site uses
- A green `:voyager:fitness:test`
