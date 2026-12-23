package seunggabi.windowtabs;

import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.options.Configurable;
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

  private JSpinner maxChars;
  private JBCheckBox showIcon;
  private JBCheckBox showText;
  private JBCheckBox showNumber;
  private JBCheckBox onMac;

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

  /** The text cut to the setting, with an ellipsis; unchanged when the setting is 0 or the text is short enough. */
  static String cut(String text) {
    int max = maxChars();
    return max <= 0 || text.length() <= max ? text : text.substring(0, max) + "…";
  }

  @Override public String getDisplayName() {
    return "Project Window Tabs";
  }

  @Override public JComponent createComponent() {
    maxChars = new JSpinner(new SpinnerNumberModel(maxChars(), 0, 200, 1));
    showIcon = new JBCheckBox("Show project icon on tabs", showIcon());
    showText = new JBCheckBox("Show project text on tabs", showText());
    showNumber = new JBCheckBox("Show tab number before the text", showNumber());
    onMac = new JBCheckBox("Enable on macOS (local debugging)", Toggle.onMac());
    JPanel p = new JPanel(new BorderLayout());
    p.add(FormBuilder.createFormBuilder()
            .addLabeledComponent("Max tab text length:", maxChars)
            .addComponentToRightColumn(comment("0 shows the whole text; a cut tab shows it in the tooltip."))
            .addComponent(showIcon)
            .addComponent(showText)
            .addComponentToRightColumn(comment("Off, a tab is just its icon and shows the text in the tooltip."))
            .addComponent(showNumber)
            .addSeparator()
            .addComponent(onMac)
            .addComponentToRightColumn(comment("macOS has real window tabs, so the plugin is off there unless this is on. No effect elsewhere."))
            .getPanel(), BorderLayout.NORTH);
    return p;
  }

  private static JBLabel comment(String text) {
    JBLabel l = new JBLabel(text);
    l.setForeground(JBUI.CurrentTheme.ContextHelp.FOREGROUND);
    l.setFont(JBUI.Fonts.smallFont());
    return l;
  }

  @Override public boolean isModified() {
    return maxChars != null && ((Integer) maxChars.getValue() != maxChars() || showIcon.isSelected() != showIcon()
                                || showText.isSelected() != showText()
                                || showNumber.isSelected() != showNumber()
                                || onMac.isSelected() != Toggle.onMac());
  }

  @Override public void apply() {
    PropertiesComponent.getInstance().setValue(MAX_CHARS, (Integer) maxChars.getValue(), 0);
    PropertiesComponent.getInstance().setValue(SHOW_ICON, showIcon.isSelected(), true);
    PropertiesComponent.getInstance().setValue(SHOW_TEXT, showText.isSelected(), true);
    PropertiesComponent.getInstance().setValue(SHOW_NUMBER, showNumber.isSelected(), false);
    if (onMac.isSelected() != Toggle.onMac()) Toggle.setOnMac(onMac.isSelected());
  }

  @Override public void reset() {
    if (maxChars == null) return;
    maxChars.setValue(maxChars());
    showIcon.setSelected(showIcon());
    showText.setSelected(showText());
    showNumber.setSelected(showNumber());
    onMac.setSelected(Toggle.onMac());
  }

  @Override public void disposeUIResources() {
    maxChars = null;
    showIcon = null;
    showText = null;
    showNumber = null;
    onMac = null;
  }
}
