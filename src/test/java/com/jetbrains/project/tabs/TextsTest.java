package com.jetbrains.project.tabs;

import java.util.Locale;

public final class TextsTest {
  public static void main(String[] args) {
    Locale.setDefault(Locale.SIMPLIFIED_CHINESE); // English must not fall back to the system language
    check(Texts.get(Locale.ENGLISH, "tab.close"), "Close Tab");
    check(Texts.get(Locale.CHINESE, "tab.close"), "关闭标签页");
    check(Texts.get(Locale.SIMPLIFIED_CHINESE, "tab.close"), "关闭标签页"); // the locale of the IDE's language pack
    check(Texts.get(Locale.JAPANESE, "tab.close"), "Close Tab");
    check(Texts.get(Locale.ENGLISH, "more.tooltip", 1), "1 more project");
    check(Texts.get(Locale.ENGLISH, "more.tooltip", 3), "3 more projects");
    check(Texts.get(Locale.CHINESE, "more.tooltip", 3), "还有 3 个项目");
    for (String key : Texts.bundle(Locale.ENGLISH).keySet()) {
      // the parent of the Chinese bundle is the English one, so a missing key shows as the same text
      if (Texts.get(Locale.CHINESE, key).equals(Texts.get(Locale.ENGLISH, key))) throw new AssertionError("not translated: " + key);
    }
    check(Texts.bundle(Locale.CHINESE).keySet(), Texts.bundle(Locale.ENGLISH).keySet());
    System.out.println("TextsTest OK");
  }

  private static void check(Object got, Object want) {
    if (!got.equals(want)) throw new AssertionError("got [" + got + "] want [" + want + "]");
  }
}
