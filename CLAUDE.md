# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

IntelliJ Platform plugin "Project as Tabs" (`jetbrains.project.tabs`): on Windows and Linux it stacks every project window at the same place, size and state, and puts a tab strip in the main toolbar, imitating macOS merged window tabs. On macOS it does nothing.

## Build

Gradle with the IntelliJ Platform Gradle Plugin 2.x. The toolchain is Java 25 because IntelliJ 2026.3 (build 263) ships Java 25 class files (`class file has wrong version 69.0` means the toolchain is too old). The default `java` on this machine may be an EA build Gradle cannot run on; set `JAVA_HOME` to a stable JDK (e.g. `~/Library/Java/JavaVirtualMachines/jbr-21.0.11/Contents/Home`) — the toolchain for compiling is picked separately. The first build downloads IntelliJ 2026.3 (`platformVersion` in `gradle.properties`) into `~/.intellijPlatform/ides` (set in `~/.gradle/gradle.properties`).

```bash
./gradlew buildPlugin   # build/distributions/window-tabs-<version>.zip
./gradlew test          # runs labelTest, overflowTest and textsTest; the only checks CI runs
./gradlew syncCheck     # opens real windows, checks they follow each other
./gradlew dragCheck     # drags a real window: moves the mouse for a few seconds
./gradlew stackDemo     # two plain windows stacked by Sync, to try by hand
./gradlew runIde        # sandbox IDE with the plugin
```

The checks in `src/test/java` are plain `main()` programs, not JUnit; each is its own `JavaExec` task in `build.gradle.kts` (`registerCheck`). A new check needs a new task there. They run with only the plugin classes on the classpath, so they may use only the IDE-free classes (`Sync`, `Label`, `Overflow`, `Texts`).

## Versioning and release

- The version lives in `gradle.properties` (`pluginVersion`); `since-build` is `pluginSinceBuild`. Both are patched into `plugin.xml`, which has no `<version>` or `<idea-version>` of its own. No `until-build`.
- The plugin description is in `description.md` and the change notes are in `CHANGELOG.md` (newest first, one `## <version>` section each). `build.gradle.kts` renders both to HTML and patches them into `plugin.xml`, which has neither of its own. CI uses the first section of `CHANGELOG.md` as the GitHub release notes.
- On push to `main`, `.github/workflows/release.yml` tags `v<version>` and creates a GitHub release when that version is not released yet, then runs `publishPlugin` if the repo variable `MARKETPLACE_PLUGIN_ID` is set. Bumping `pluginVersion` is the release trigger.

## Architecture

All in `jetbrains.project.tabs`, all EDT-only static state, no services.

- `Join` (`postStartupActivity`): on each project open (skipped on macOS) loads the toggle and adds the project's frame to `Stack`, retrying every 250 ms for up to 10 s because the frame can be missing right after opening.
- `Stack`: the registry of project frames (`JFrame → Project`), the frames detached via "Move Tab to New Window", and tab order (`Settings.recentFirst()`: most recently used first; else by name, branches matching `release[/-]…` last, as Agent Tabs orders them; next/previous always step by name). A use counts 300 ms after the last window activation, because Windows also activates the windows `Sync` changes. Branches are read from `.git/HEAD` on a pooled thread at most every 5 s, never on the EDT. It holds every tab operation (show, step, detach, mergeAll, close, restack).
- `Sync`: plain AWT, no IDE classes (so the checks and `StackDemo` can run it outside the IDE). Only the window the user handles leads: bounds follow from the active, normal window; state changes follow from the active window or a restore from the taskbar. `pending` records state changes `Sync` itself requested so their echo events are ignored; the "one state change → one pending entry" rule in `copy` matters because Windows sends one event per change. `Sync.on` is the global stacking switch.
- `TabStrip`: toolbar `CustomComponentAction`; each window's strip refreshes on a 1 s timer because window titles change without toolbar updates. Tab text comes from `Label.of(projectName, frameTitle)`, which picks up the agent state and branch Agent Tabs appends after the last ` — ` in the title. Left click shows, middle click closes, right click offers detach/close; with `Settings.showClose()` each tab has a close button at its right end (`PillButton.setOnClose`). Tabs over `Settings.maxTabs()` go to a `…` button that opens a wrapped `JBPopup`; which tabs stay and how the rows wrap is in `Overflow`. Commands from the popup run after it closes (`Strip.run`), so its focus return does not bring the old window back. Around the tabs, and also when there is only one project, the strip has two icon buttons: in IntelliJ IDEA (product code `IU`, `IC` or `IE`; `PlatformUtils` is internal API) "IntelliJ IDEA Home" first, which shows or opens the project in `~/IdeaProjects/IdeaHome` (creating the folder) and is hidden in that project's own window (matched by path, not name), and an exit button last, which runs the IDE's `Exit` action.
- `Language` / `Texts`: every user-visible text comes from `messages/WindowTabs.properties` (English) and `WindowTabs_zh.properties`, looked up by `Language.text(key)` in the IDE's language or the one set in `Settings`. Action texts in `plugin.xml` are only the fallback: `Language.nameActions()` and each action's `update()` replace them, so a new action goes into `Language.ACTIONS` and both files. `textsTest` fails on an untranslated key.
- `TabActions`: Window-menu commands (next/previous tab, move tab to new window, merge all), registered in `plugin.xml`. `ShowTab` is one class behind the nine ids `WindowTabs.Tab1…9` (Ctrl+Alt+<n>, not in a menu); it reads its number from its own action id, and `Language` names those ids with `action.tab`.
- `Toggle`: Window → Stack Project Windows; persists `Sync.on` in `PropertiesComponent` (`windowtabs.stack`) and restacks when turned back on.

`plugin.xml` declares `require-restart="true"`: installing or removing the plugin needs an IDE restart.
