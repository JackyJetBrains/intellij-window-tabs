package jetbrains.project.tabs;

import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBLabel;
import com.intellij.util.ui.FormBuilder;
import com.intellij.util.ui.JBUI;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;

/** Settings → Tools → Project Window Tabs. */
public final class Settings implements Configurable {
  /** Longest tab text, in characters; 0 shows the whole text. */
  private static final String MAX_CHARS = "windowtabs.maxChars";
  /** Whether each tab shows the project's icon before its text. */
  private static final String SHOW_ICON = "windowtabs.showIcon";
  /** Whether each tab shows its text; off, a tab is just its icon (with the text as tooltip). */
  private static final String SHOW_TEXT = "windowtabs.showText";
  /** Whether the tab text starts with the tab's number (off by default). */
  private static final String SHOW_NUMBER = "windowtabs.showNumber";
  /** Whether each tab has a close button at its right end (on by default). */
  private static final String SHOW_CLOSE = "windowtabs.showClose";

  /** Tab order: most recently used first; off (the default), by name. */
  private static final String RECENT_FIRST = "windowtabs.recentFirst";
  /** Most tabs in the strip, the others go to the "…" popup; 0 shows them all. */
  private static final String MAX_TABS = "windowtabs.maxTabs";

  /** The settings page; its content is built again when the language changes. */
  private JPanel page;
  private ComboBox<String> language;
  private ComboBox<String> order;
  private JSpinner maxTabs;
  private JSpinner maxChars;
  private JBCheckBox showIcon;
  private JBCheckBox showText;
  private JBCheckBox showNumber;
  private JBCheckBox showClose;
  private JBCheckBox onMac;

  static boolean recentFirst() {
    return PropertiesComponent.getInstance().getBoolean(RECENT_FIRST, false);
  }

  static int maxTabs() {
    return PropertiesComponent.getInstance().getInt(MAX_TABS, 0);
  }

  static int maxChars() {
    return PropertiesComponent.getInstance().getInt(MAX_CHARS, 0);
  }

  static boolean showIcon() {
    return PropertiesComponent.getInstance().getBoolean(SHOW_ICON, true);
  }

  static boolean showText() {
    return PropertiesComponent.getInstance().getBoolean(SHOW_TEXT, true);
  }

  static boolean showNumber() {
    return PropertiesComponent.getInstance().getBoolean(SHOW_NUMBER, false);
  }

  static boolean showClose() {
    return PropertiesComponent.getInstance().getBoolean(SHOW_CLOSE, true);
  }

  /** The text cut to the setting, with an ellipsis; unchanged when the setting is 0 or the text is short enough. */
  static String cut(String text) {
    int max = maxChars();
    return max <= 0 || text.length() <= max ? text : text.substring(0, max) + "…";
  }

  @Override public String getDisplayName() {
    return "Project Window Tabs";
  }

  @Override public JComponent createComponent() {
    page = new JPanel(new BorderLayout());
    fill();
    return page;
  }

  /** Builds the page in the current language, with the saved settings. */
  private void fill() {
    // the languages by their own names, so that they can be found whatever the current one is; in the order of Language
    language = new ComboBox<>(new String[]{Language.text("settings.language.ide"), "English", "中文"});
    language.setSelectedIndex(Language.chosen().ordinal());
    order = new ComboBox<>(new String[]{Language.text("settings.order.name"), Language.text("settings.order.recent")});
    order.setSelectedIndex(recentFirst() ? 1 : 0);
    maxTabs = new JSpinner(new SpinnerNumberModel(maxTabs(), 0, 100, 1));
    maxChars = new JSpinner(new SpinnerNumberModel(maxChars(), 0, 200, 1));
    showIcon = new JBCheckBox(Language.text("settings.showIcon"), showIcon());
    showText = new JBCheckBox(Language.text("settings.showText"), showText());
    showNumber = new JBCheckBox(Language.text("settings.showNumber"), showNumber());
    showClose = new JBCheckBox(Language.text("settings.showClose"), showClose());
    onMac = new JBCheckBox(Language.text("settings.onMac"), Toggle.onMac());
    page.removeAll();
    page.add(FormBuilder.createFormBuilder()
            .addLabeledComponent(Language.text("settings.language"), language)
            .addLabeledComponent(Language.text("settings.order"), order)
            .addComponentToRightColumn(comment(Language.text("settings.order.comment")))
            .addLabeledComponent(Language.text("settings.maxTabs"), maxTabs)
            .addComponentToRightColumn(comment(Language.text("settings.maxTabs.comment")))
            .addLabeledComponent(Language.text("settings.maxChars"), maxChars)
            .addComponentToRightColumn(comment(Language.text("settings.maxChars.comment")))
            .addComponent(showIcon)
            .addComponent(showText)
            .addComponentToRightColumn(comment(Language.text("settings.showText.comment")))
            .addComponent(showNumber)
            .addComponent(showClose)
            .addSeparator()
            .addComponent(onMac)
            .addComponentToRightColumn(comment(Language.text("settings.onMac.comment")))
            .getPanel(), BorderLayout.NORTH);
    page.revalidate();
    page.repaint();
  }

  private static JBLabel comment(String text) {
    JBLabel l = new JBLabel(text);
    l.setForeground(JBUI.CurrentTheme.ContextHelp.FOREGROUND);
    l.setFont(JBUI.Fonts.smallFont());
    return l;
  }

  @Override public boolean isModified() {
    return maxChars != null && (language.getSelectedIndex() != Language.chosen().ordinal()
                                || (order.getSelectedIndex() == 1) != recentFirst()
                                || (Integer) maxTabs.getValue() != maxTabs()
                                || (Integer) maxChars.getValue() != maxChars()
                                || showIcon.isSelected() != showIcon()
                                || showText.isSelected() != showText()
                                || showNumber.isSelected() != showNumber()
                                || showClose.isSelected() != showClose()
                                || onMac.isSelected() != Toggle.onMac());
  }

  @Override public void apply() {
    Language chosen = Language.values()[language.getSelectedIndex()];
    boolean translate = chosen != Language.chosen();
    Language.choose(chosen);
    PropertiesComponent.getInstance().setValue(RECENT_FIRST, order.getSelectedIndex() == 1, false);
    PropertiesComponent.getInstance().setValue(MAX_TABS, (Integer) maxTabs.getValue(), 0);
    PropertiesComponent.getInstance().setValue(MAX_CHARS, (Integer) maxChars.getValue(), 0);
    PropertiesComponent.getInstance().setValue(SHOW_ICON, showIcon.isSelected(), true);
    PropertiesComponent.getInstance().setValue(SHOW_TEXT, showText.isSelected(), true);
    PropertiesComponent.getInstance().setValue(SHOW_NUMBER, showNumber.isSelected(), false);
    PropertiesComponent.getInstance().setValue(SHOW_CLOSE, showClose.isSelected(), true);
    TabStrip.refreshAll();
    if (onMac.isSelected() != Toggle.onMac()) Toggle.setOnMac(onMac.isSelected());
    if (translate) fill();
  }

  @Override public void reset() {
    if (maxChars == null) return;
    language.setSelectedIndex(Language.chosen().ordinal());
    order.setSelectedIndex(recentFirst() ? 1 : 0);
    maxTabs.setValue(maxTabs());
    maxChars.setValue(maxChars());
    showIcon.setSelected(showIcon());
    showText.setSelected(showText());
    showNumber.setSelected(showNumber());
    showClose.setSelected(showClose());
    onMac.setSelected(Toggle.onMac());
  }

  @Override public void disposeUIResources() {
    page = null;
    language = null;
    order = null;
    maxTabs = null;
    maxChars = null;
    showIcon = null;
    showText = null;
    showNumber = null;
    showClose = null;
    onMac = null;
  }
}
