# Driving the game client over MCP

How an AI agent of any provider reads and controls a running game client to verify server
content. The installation script is in [`AGENTS.md`](../AGENTS.md) ("Testing changes in a live
client"). This page is about **using** the client once it runs.

## 1. What it is

The [OpenRune-Developer-Tools](https://github.com/OpenRune/OpenRune-Developer-Tools) plugin runs an
MCP server inside the RuneLite/RSProx client:

| | |
|---|---|
| MCP endpoint | `http://127.0.0.1:7780/mcp` (streamable HTTP, JSON-RPC 2.0, MCP `2025-03-26`, server name `flux-client-mcp`) |
| Live dashboard | `http://127.0.0.1:7780/`: every call with arguments, results and screenshot thumbnails. The user watches here, so don't narrate each call. |
| Call log | `GET http://127.0.0.1:7780/log?after=<id>` returns the last 100 calls as JSON. |

The client reads and acts **only on what that client can see**. It knows nothing about server
code, gamevals or other players' state. Every id it returns is a raw numeric cache id.

## 2. Ground rules

- **The user logs in. Never type a username or password**, and never use `type_chat` or
  `enter_input` on a login screen.
- If `get_client_state` says something other than `"gameState":"LOGGED_IN"`, ask the user to log
  in and wait.
- If the endpoint does not answer, the client is not running, or was started without
  `--developer-mode`, or the plugin is off. Ask the user; don't try to launch the client yourself.
- Prefer data tools (`list_*`, `get_*`, `dump_interface`) over screenshots. Take a `screenshot`
  only when something has to be seen: a layout, or a visual glitch.
- After every action, wait with `wait_for` for its effect. Never poll with screenshots or repeated
  list calls.
- `::` commands are server cheats (`::item`, `::tele`, `::randomevent`, ...). They only work on an
  account with the right rights. Use them to set up a test, not to verify one.

## 3. Connecting

**With an MCP-capable client.** Register the HTTP server once. In Claude Code:

```powershell
claude mcp add --transport http openrune http://127.0.0.1:7780/mcp
```

Other clients: add an MCP server of type "streamable HTTP" with the URL above. The tools then
appear under the server's name, for example `mcp__openrune__get_dialogue`. The server's
`initialize` answer also carries short usage instructions.

**Without MCP support** (any agent that can run a shell command). The server is stateless: no
session header and no `initialize` call are needed. Every call is a single POST:

```bash
curl -s -X POST http://127.0.0.1:7780/mcp \
  -H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' \
  -d '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"get_client_state","arguments":{}}}'
```

The answer is in `result.content[0].text`. That is a JSON string, so parse it a second time:

```json
{"gameState":"LOGGED_IN","canvasWidth":765,"canvasHeight":531,"resized":true,
 "worldX":3206,"worldY":9378,"plane":0,"regionId":12946,"runEnergy":10000, ...}
```

Screenshots come back as an `image` content item (base64 PNG). `"method":"tools/list"` returns
every tool with its full input schema; read that if this page and the plugin ever disagree.

## 4. Ids and coordinates

- **World coordinates** are `x`, `y` and `plane`. The server calls these `x`, `z` and `level`.
  `walk_to {x: 3222, y: 3218}` means server tile `(3222, 3218, 0)`.
- **Item, NPC and object ids** are numeric. Server code uses gameval names, and the mapping
  `name=id` is in `.data/gamevals-binary/gamevals.dat` (searchable as text) and, for custom ids,
  in the modules' `gamevals.toml`. Example: `obj.crystal_key` is `989`.
- Most tools also accept a **name**: `npcName`, `itemName`, `nameFilter` (case-insensitive
  substring of the in-game name). Prefer the id when two things share a name.
- **Packed component id** = `interfaceId << 16 | childId`. For example, interface 620, child 4 is
  `40632324`. `list_interfaces` gives the visible interface ids; `dump_interface` gives each child
  with its packed id.
- **Inventory ids**: 93 is the inventory, 94 the worn equipment, 95 the bank. Server-made
  containers have their own id; find it with `list_inventories`.
- Var ids for `get_var` are numeric too. Look up `varbit.x` or `varp.x` in `.data/gamevals/varbit.rscm`
  or `varp.rscm`, or in the module's `gamevals.toml`.

## 5. Tools

`*` marks a required argument.

### Reading state

| Tool | Arguments | Use for |
|---|---|---|
| `get_client_state` | none | Login state, own tile and region, run energy, weight, camera, canvas size, whether a menu is open. **Call this first.** |
| `get_skills` | none | Level, boosted level and XP per skill, plus total level. The boosted Hitpoints level is the current HP. |
| `get_inventory` | `inventoryId*`, `includeEmpty` | Contents of a container. With `includeEmpty` the list index is the slot, which is the `childIndex` of the inventory grid (component `9764864`, interface 149 child 0). |
| `list_inventories` | none | All containers the client knows. |
| `list_npcs` | `nameFilter`, `maxDistance`, `maxResults` | NPCs nearby: id, index, combat level, actions, tile, animation, health. |
| `list_players` | `nameFilter`, `maxDistance`, `maxResults` | Players nearby; the local player has `isLocal`. |
| `list_objects` | `nameFilter`, `objectId`, `maxDistance`, `maxResults` | Scenery: id, actions, tile, orientation, size. |
| `list_ground_items` | `nameFilter`, `maxDistance`, `maxResults` | Items on the floor. |
| `list_projectiles` | none | Projectiles in flight right now. |
| `get_var` | `type*` (`varbit`/`varp`/`varcint`/`varcstr`), `id*` | The current value of one var. |
| `get_dialogue` | none | The open dialogue: speaker and text, numbered options, message box or input prompt. |

### History (what happened in the last N ms)

All of these take `sinceMs` and `limit`.

| Tool | Extra filters | Use for |
|---|---|---|
| `get_chat_history` | `type` (`GAMEMESSAGE`, `PUBLICCHAT`, ...), `nameFilter` | Game messages. NPC dialogue is not in here; use `get_dialogue`. |
| `get_var_history` | `type`, `id` | Which varbits or varps an action changed, with old and new values. |
| `get_script_history` | `scriptId` | Which clientscripts the server fired, with arguments. |
| `get_effect_history` | `kind` (`animation`/`graphic`), `actorName` | Animations and spotanims played. |
| `get_projectile_history` | `projectileId` | Projectiles launched. |

### Acting

| Tool | Arguments | Use for |
|---|---|---|
| `walk_to` | `x*`, `y*`, `plane` | Walk to a tile. The tile must be in the loaded scene, so for far places use a teleport or `::tele`. |
| `interact_npc` | `npcName` or `npcIndex`, `option` (default `Talk-to`) | An NPC option **from the cache definition**. |
| `get_npc_menu` + `click_menu_option` | `npcName`/`npcIndex`; then `option*`, `target` | NPC options the **server** added, or anything `interact_npc` cannot see. |
| `interact_object` | `nameFilter` or `objectId`, `option` | Use the nearest matching object: doors, ladders, trees, banks. |
| `interact_player` | `playerName*`, `option*` | Trade, follow and similar. |
| `item_action` | `itemName` or `itemId`, `option*` | An inventory item option (Drop, Eat, Wield, Use...). The inventory tab must be open. |
| `widget_action` | `componentId*`, `childIndex`, `option*` | Right-click option on any widget: spells, prayers, equipment, buttons. |
| `click_component` | `componentId*`, `childIndex`, `button` | Left-click a widget. |
| `pickup_item` | `itemId*`, `x*`, `y*`, `plane` | Take a ground item. |
| `continue_dialogue` | none | Press space, and return the next dialogue state. |
| `select_option` | `option*` (1-based number) | Choose a dialogue option, and return the next state. |
| `enter_input` | `text*` | Answer an amount or text prompt. |
| `type_chat` | `text*`, `send` | Type in the chatbox, for example `::item 4151`. |
| `press_key` | `key*` (one character, or `ENTER`, `ESCAPE`, `SPACE`, `TAB`, `BACKSPACE`, arrows, `F1`-`F12`) | Close an interface with `ESCAPE`, and similar. |
| `click`, `hover`, `drag` | canvas pixels or component ids | Low level. Only when nothing above fits. |
| `invoke_menu_action` | raw `param0*`, `param1*`, `type*`, `identifier*` | Last resort; take the values from a `get_npc_menu` entry. |

### Waiting

`wait_for {condition*, timeoutMs}`: checks every 100 ms and returns the moment the condition holds.
The default timeout is 10000, the maximum 60000. On a timeout it returns `met: false` with the
current state.

| `condition` | Extra arguments |
|---|---|
| `idle` | none; the player stopped moving and animating |
| `at_tile` | `x`, `y`, `range` (default 1) |
| `npc_dead` | `npcIndex` or `npcName` |
| `dialogue` | none; any dialogue opened |
| `interface_open`, `interface_closed` | `interfaceId` |
| `chat_message` | `textContains` |

### Interfaces

| Tool | Arguments | Use for |
|---|---|---|
| `list_interfaces` | none | Interface ids currently visible. |
| `dump_interface` | `interfaceId*`, `includeHidden` | Every component with bounds, text, sprite and item. Dump twice and diff to see a change. |
| `get_widget` | `componentId*`, `childIndex`, `depth` | One component and its children. |
| `get_widget_at` | `x*`, `y*` | Which widget is at a pixel; handy after a screenshot. |
| `set_widget` | `componentId*` plus `x`, `y`, `width`, `height`, `text`, `hidden`, `spriteId`, ... | Try a layout change client-side before editing the server. The next server update overwrites it. |
| `screenshot` | none, or `interfaceId`, `componentId`, or `x`/`y`/`width`/`height`, plus `padding` | A PNG of the canvas, or a tight crop. |

## 6. Recipes

**Check a new NPC dialogue**

```
interact_npc {npcName: "mac"}
wait_for {condition: "dialogue"}
get_dialogue                       -> speaker and text
continue_dialogue                  -> next page
select_option {option: 2}          -> take a branch
```

Walk every branch and report the tree. Close with `press_key {key: "ESCAPE"}` when done.

**Check that an action gives the right items**

```
get_inventory {inventoryId: 93}                    -> before
item_action {itemId: 2382, option: "Use"}
click_component {componentId: 9764864, childIndex: <slot of item 2383>}
wait_for {condition: "chat_message", textContains: "crystal key"}
get_inventory {inventoryId: 93}                    -> after; compare counts
```

**Check a gate or door**

```
interact_object {nameFilter: "gate", option: "Open"}
wait_for {condition: "idle"}
get_client_state                   -> did worldX/worldY change to the other side?
get_chat_history {sinceMs: 5000}   -> the refusal message, if any
```

**Check a boss fight**

```
interact_npc {npcName: "venenatis", option: "Attack"}
get_effect_history {sinceMs: 10000, actorName: "venenatis"}   -> its animations and gfx
get_projectile_history {sinceMs: 10000}
get_skills                                                    -> HP lost
wait_for {condition: "npc_dead", npcName: "venenatis", timeoutMs: 60000}
list_ground_items {maxDistance: 5}                            -> the drop
```

**Find which var a setting uses**

```
click_component {componentId: <the toggle>}
get_var_history {sinceMs: 3000}
```

**Check an interface layout**

```
list_interfaces
dump_interface {interfaceId: <id>}     -> compare bounds with a Jagex interface of the same shape
screenshot {interfaceId: <id>}
```

## 7. Pitfalls

- `interact_npc` only sees options from the NPC's cache definition. Options the server adds
  (`onOpNpcN` on an op the cache leaves empty, quick options) need `get_npc_menu` followed by
  `click_menu_option`.
- `item_action` fails when another side tab is open. Open the inventory tab first, for example with
  `press_key {key: "ESCAPE"}` or by clicking the inventory tab component.
- `walk_to` only reaches tiles in the loaded scene, about 50 tiles around you. Teleport for longer
  trips.
- Tool results describe the client's view. A wrong result can be a server bug or a client that has
  not been updated yet. After a cache rebuild the client must reload the cache, so ask the user to
  restart the client.
- History windows are short (seconds). Read them right after the action, with a `sinceMs` that
  covers it.
- `set_widget` changes only this client, until the next server update. It never fixes anything for
  real.
- When a call fails, read the error text: it usually says what was missing (hidden widget, no
  matching option, tile not loaded).
