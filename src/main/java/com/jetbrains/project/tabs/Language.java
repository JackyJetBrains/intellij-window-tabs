package com.jetbrains.project.tabs;

import com.intellij.DynamicBundle;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.Presentation;

import java.util.Locale;
import java.util.Map;

/** The language of the plugin's own texts: the IDE's, or the one chosen in the settings. */
enum Language {
  IDE, ENGLISH, CHINESE;

  private static final String KEY = "windowtabs.language";
  /** Action ids of plugin.xml and their text keys. The tab strip is not here: its text is the plugin's name. */
  private static final Map<String, String> ACTIONS = Map.of(
          "WindowTabs.Stack", "action.stack",
          "WindowTabs.OnMac", "action.onMac",
          "WindowTabs.Next", "action.next",
          "WindowTabs.Previous", "action.previous",
          "WindowTabs.MoveToNewWindow", "action.detach",
          "WindowTabs.MergeAll", "action.mergeAll");

  /** The setting; an unknown stored value counts as following the IDE. */
  static Language chosen() {
    String name = PropertiesComponent.getInstance().getValue(KEY, IDE.name());
    for (Language l : values()) {
      if (l.name().equals(name)) return l;
    }
    return IDE;
  }

  static void choose(Language l) {
    PropertiesComponent.getInstance().setValue(KEY, l.name(), IDE.name());
  }

  static Locale locale() {
    return switch (chosen()) {
      case IDE -> DynamicBundle.getLocale();
      case ENGLISH -> Locale.ENGLISH;
      case CHINESE -> Locale.CHINESE;
    };
  }

  static String text(String key, Object... args) {
    return Texts.get(locale(), key, args);
  }

  /** Names the actions for the places that never update them, such as Keymap and Find Action. The texts are looked up on
   *  each use, so once is enough. */
  static void nameActions() {
    ACTIONS.forEach((id, key) -> {
      AnAction a = ActionManager.getInstance().getAction(id);
      if (a == null) return;
      Presentation p = a.getTemplatePresentation();
      p.setText(() -> text(key));
      if (described(key)) p.setDescription(() -> text(key + ".description"));
    });
    for (int n = 1; n <= 9; n++) {
      AnAction a = ActionManager.getInstance().getAction(TabActions.ShowTab.PREFIX + n);
      if (a == null) continue;
      int number = n;
      a.getTemplatePresentation().setText(() -> text("action.tab", number));
    }
  }

  /** Names the action in its update(), so an open menu or toolbar follows a changed setting. */
  static void name(AnAction action, Presentation p) {
    int tab = TabActions.ShowTab.number(action);
    if (tab > 0) {
      p.setText(text("action.tab", tab));
      return;
    }
    String key = ACTIONS.get(ActionManager.getInstance().getId(action));
    if (key == null) return;
    p.setText(text(key));
    if (described(key)) p.setDescription(text(key + ".description"));
  }

  private static boolean described(String key) {
    return Texts.bundle(Locale.ENGLISH).containsKey(key + ".description");
  }
}
