> [!WARNING]
> Automated reproduction by the Claude Code `repro` skill. Needs human verification.

**Reproduced** on `main` (25.5-SNAPSHOT). Not a regression: class name changes on root items schedule a button update since 24.3 (#5594).

**Root cause**: The class change runs while the menu bar is detached, so the button update (`$connector.generateItems()` without arguments) is queued before the item reset from the attach listener. Flow first moves the item elements into the new container. The argument-less call then re-renders the buttons from the previous items tree, and the web component moves those item elements back into its buttons. The following `generateItems(appId, nodeId)` finds the new container empty and sets `items` to `[]`. The next click works because the previous items tree is now empty, so nothing is moved, which explains the toggling.

https://github.com/vaadin/flow-components/blob/6746e08ba56c153e8b2494891a3c447e4bf8b93a/vaadin-menu-bar-flow-parent/vaadin-menu-bar-flow/src/main/resources/META-INF/frontend/vaadin-menu-bar/menubarConnector.ts#L73-L89

Reproduction: branch [`repro/6867`](https://github.com/vaadin/flow-components/tree/repro/6867), route `/repro-6867`.

<details>
<summary>Details</summary>

| Case (one round trip) | Result |
| --- | --- |
| detach, `removeClassName`, attach | empty every other click |
| detach, `addClassName`, attach | empty every other click |
| detach, attach | always correct |
| detach, attach, `removeClassName` | always correct |
| `removeClassName` only | always correct |

The server response is identical on each click. Only the execute order differs from a plain reattach: `generateItems()` runs before `generateItems("ROOT", <container>)`.

Item element parent, traced on the client:

```
click 1: generateItems()   DIV(container) -> VAADIN-MENU-BAR-BUTTON
         generateItems(21) container empty -> items 0
click 2: generateItems()   stays in DIV(container)
         generateItems(22) -> items 1
```

Not verified: theme and tooltip setters on root items call the same `updateButtons()` and probably trigger it too.

</details>
