Project as tabs on Windows and Linux, like merged window tabs on macOS
([IJPL-43733](https://youtrack.jetbrains.com/issue/IJPL-43733)).
This is fork of [Project Window Tabs](https://plugins.jetbrains.com/plugin/37117-project-window-tabs).

- Supports full screen mode.
- Every project window sits at the same place and size. Move, resize, maximize or minimize one, and the others follow.
- A tab strip in the main toolbar lists the open projects; click a tab to bring that project to the front in place.
- Close a project with the × on its tab or a middle-click; right-click a tab for *Move Tab to New Window* and *Close Tab*.
- An exit button at the end of the strip runs the IDE's Exit action.
- In IntelliJ IDEA, an **IntelliJ IDEA Home** button at the start of the strip opens the `IdeaProjects/IdeaHome` project in your home folder (created on first use), or switches to it when it is already open; the button is hidden in the window of that project.
- Available in English and Chinese.

### Actions

In the **Window** menu:

- **Stack Project Windows**: turns the stacking on or off; the tab strip keeps working when it is off.
- **Show Next Project Tab** / **Show Previous Project Tab** (Ctrl+Alt+Shift+] / Ctrl+Alt+Shift+[): steps through the projects by name, whatever the tab order.
- **Move Tab to New Window**: takes the project window out of the stack, so it keeps its own place and size.
- **Merge All Project Windows**: puts every project window back into the stack.

By shortcut only:

- **Show Project Tab 1…9** (Ctrl+Alt+1…9): shows the tab with that number. Hover a tab to see its shortcut.

All shortcuts can be changed in *Settings → Keymap → Plugins*.

### Settings

In *Settings → Tools → Project as Tabs*:

- **Language**: follow the IDE (default), English or Chinese.
- **Tab order**: by name with release branches last (default), or most recently used first.
- **Max number of tabs**: projects over the limit open from a `…` button; 0 (default) shows them all.
- **Max tab text length**: longer text is cut and shown in full in the tooltip; 0 (default) shows the whole text.
- **Show project icon on tabs** (on by default).
- **Show project text on tabs** (on by default): when off, a tab is just its icon, with the text in the tooltip.
- **Show tab number before the text** (off by default).
- **Show close button on tabs** (on by default).
- **Enable on macOS (local debugging)** (off by default): no effect on other systems.

### Notes

- Does nothing on macOS by default, which has real window tabs (Window → Merge All Project Windows).
- Each project is still its own window, so the taskbar shows one entry per project.