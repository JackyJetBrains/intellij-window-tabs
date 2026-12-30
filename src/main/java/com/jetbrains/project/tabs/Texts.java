package com.jetbrains.project.tabs;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/** The texts of the plugin in English and Chinese. No IDE classes (see TextsTest); {@link Language} picks the language. */
final class Texts {
  // no fallback to the system language: English on a Chinese system must stay English
  private static final ResourceBundle.Control NO_FALLBACK =
          ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

  private Texts() {}

  static ResourceBundle bundle(Locale locale) {
    return ResourceBundle.getBundle("messages.WindowTabs", locale, Texts.class.getClassLoader(), NO_FALLBACK);
  }

  static String get(Locale locale, String key, Object... args) {
    String text = bundle(locale).getString(key);
    return args.length == 0 ? text : new MessageFormat(text, locale).format(args);
  }
}
