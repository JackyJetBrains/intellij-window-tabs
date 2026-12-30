package com.jetbrains.project.tabs;

import com.intellij.icons.AllIcons;
import com.intellij.ide.ui.UISettings;
import com.intellij.util.system.OS;
import com.intellij.ui.JBColor;
import com.intellij.ui.scale.JBUIScale;
import com.intellij.util.ui.JBFont;
import com.intellij.util.ui.JBInsets;
import com.intellij.util.ui.JBUI;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * A pill-shaped button: rounded text with a thin border, filled on hover.
 * Java port of the platform's {@code com.intellij.ui.components.PillButton}, which is internal API; the drawing helpers
 * it used from {@code DrawUtil} and {@code DarculaNewUIUtil} (internal as well) are inlined at the bottom.
 */
public class PillButton extends JComponent {
  private static final JBInsets TEXT_GAPS = JBUI.insets(4, 16, 3, 16);
  private static final int DEFAULT_FONT_SIZE = 13;
  private static final float BORDER_SIZE = 1.5f;
  /** Space between the icon and the text (not in the platform class, which has no icon). */
  private static final int ICON_GAP = 6;
  /** Space between the text and the close button, and right of the close button (not in the platform class). */
  private static final int CLOSE_GAP = 4;
  private static final int CLOSE_RIGHT = 8;
  /** MacUIUtil.USE_QUARTZ, which is not exported to plugins. */
  private static final boolean USE_QUARTZ = OS.CURRENT == OS.macOS && Boolean.getBoolean("apple.awt.graphics.UseQuartz");

  private static final Color DISABLED_FOREGROUND = JBUI.CurrentTheme.Label.disabledForeground();
  private static final Color DISABLED_BORDER_COLOR = JBUI.CurrentTheme.Button.disabledOutlineColor();

  public static final ColorState BLUE = new ColorState() {
    @Override public Color foreground() { return JBColor.namedColor("PillButton.blueForeground", new JBColor(0x2F5EB9, 0x71A1FE)); }
    @Override public Color background() { return JBColor.namedColor("PillButton.blueBackground"); } // default transparent
    @Override public Color borderColor() { return JBColor.namedColor("PillButton.blueBorderColor", new JBColor(0x538AF9, 0x538AF9)); }
    @Override public Color hoverForeground() { return JBColor.namedColor("PillButton.blueHoverForeground", new JBColor(0x2F5EB9, 0x71A1FE)); }
    @Override public Color hoverBackground() { return JBColor.namedColor("PillButton.blueHoverBackground", new JBColor(0xE3EBFE, 0x233558)); }
    @Override public Color hoverBorderColor() { return JBColor.namedColor("PillButton.blueHoverBorderColor", new JBColor(0x538AF9, 0x538AF9)); }
  };

  /** The colors of the button; any of them may be null for "not painted". */
  public interface ColorState {
    Color foreground();
    Color background();
    Color borderColor();
    Color hoverForeground();
    Color hoverBackground();
    Color hoverBorderColor();
  }

  private String text;
  /** Painted before the text, vertically centered; an addition to the platform class. */
  private Icon icon;
  /** Texts the button reserves width for in addition to {@link #text}, so that switching between them doesn't change the width. */
  private List<String> prototypeTexts = List.of();
  private boolean hovered;
  /** Run by a left click on the close button at the right end; null for no close button. An addition to the platform class. */
  private Runnable onClose;
  private String closeToolTip;
  private boolean closeHovered;
  private boolean mouseDown;
  private ColorState colorState = BLUE;

  public PillButton() {
    this(null);
  }

  public PillButton(String text) {
    this.text = text;
    setOpaque(false);
    setFont(JBFont.regular());
    updateUI();

    addMouseListener(new MouseAdapter() {
      @Override public void mouseEntered(MouseEvent e) {
        hovered = true;
        repaint();
      }

      @Override public void mouseExited(MouseEvent e) {
        hovered = false;
        closeHovered = false;
        mouseDown = false;
        repaint();
      }

      @Override public void mousePressed(MouseEvent e) {
        mouseDown = true;
      }

      @Override public void mouseReleased(MouseEvent e) {
        if (mouseDown) {
          mouseDown = false;
          if (isEnabled() && SwingUtilities.isLeftMouseButton(e) && onClose != null && inClose(e.getX(), e.getY())) {
            onClose.run();
          } else if (isEnabled() && SwingUtilities.isLeftMouseButton(e)) {
            fireActionPerformed(new ActionEvent(PillButton.this, ActionEvent.ACTION_PERFORMED, null, e.getWhen(), e.getModifiersEx()));
          }
        }
      }
    });
    addMouseMotionListener(new MouseMotionAdapter() {
      @Override public void mouseMoved(MouseEvent e) {
        boolean over = onClose != null && inClose(e.getX(), e.getY());
        if (over != closeHovered) {
          closeHovered = over;
          repaint();
        }
      }
    });
  }

  /** Shows a close button at the right end that runs {@code onClose} on a left click; null removes it. */
  public void setOnClose(Runnable onClose, String toolTip) {
    boolean changed = (this.onClose == null) != (onClose == null);
    this.onClose = onClose;
    this.closeToolTip = toolTip;
    if (onClose != null) ToolTipManager.sharedInstance().registerComponent(this);
    if (changed) {
      revalidate();
      repaint();
    }
  }

  @Override public String getToolTipText(MouseEvent e) {
    return onClose != null && closeToolTip != null && inClose(e.getX(), e.getY()) ? closeToolTip : super.getToolTipText(e);
  }

  private static Icon closeIcon(boolean hovered) {
    return hovered ? AllIcons.Actions.CloseHovered : AllIcons.Actions.Close;
  }

  /** Left edge of the close button. */
  private int closeX() {
    return getWidth() - JBUIScale.scale(CLOSE_RIGHT) - closeIcon(false).getIconWidth();
  }

  /** Whether the point is on the close button: its icon and the gap around it, the full height. */
  private boolean inClose(int x, int y) {
    return x >= closeX() - JBUIScale.scale(CLOSE_GAP) && x < getWidth() && y >= 0 && y < getHeight();
  }

  public String getText() {
    return text;
  }

  public void setText(String text) {
    if (!java.util.Objects.equals(this.text, text)) {
      this.text = text;
      revalidate();
      repaint();
    }
  }

  public Icon getIcon() {
    return icon;
  }

  public void setIcon(Icon icon) {
    if (this.icon != icon) {
      this.icon = icon;
      revalidate();
      repaint();
    }
  }

  public List<String> getPrototypeTexts() {
    return prototypeTexts;
  }

  public void setPrototypeTexts(List<String> prototypeTexts) {
    if (!this.prototypeTexts.equals(prototypeTexts)) {
      this.prototypeTexts = List.copyOf(prototypeTexts);
      revalidate();
      repaint();
    }
  }

  /** Config colors with theme values. */
  public void setColorState(ColorState colorState) {
    if (colorState != this.colorState) {
      this.colorState = colorState;
      repaint();
    }
  }

  @Override public void updateUI() {
    super.updateUI();
    // Makes getFontMetrics() use the same text hints as painting, so the preferred size matches the painted text
    UISettings.setupComponentAntialiasing(this);
    UISettings.setupFractionalMetrics(this);
  }

  @Override public void setEnabled(boolean enabled) {
    super.setEnabled(enabled);
    if (!enabled) {
      // Disabled components don't receive mouseExited
      hovered = false;
      closeHovered = false;
      mouseDown = false;
    }
  }

  /** The listeners are notified on a left mouse click, the same way {@link javax.swing.AbstractButton} does it. */
  public void addActionListener(ActionListener l) {
    listenerList.add(ActionListener.class, l);
  }

  public void removeActionListener(ActionListener l) {
    listenerList.remove(ActionListener.class, l);
  }

  private void fireActionPerformed(ActionEvent event) {
    for (ActionListener l : listenerList.getListeners(ActionListener.class)) l.actionPerformed(event);
  }

  @Override protected void paintComponent(Graphics g) {
    Rectangle rect = new Rectangle(0, 0, getWidth(), getHeight());
    float arc = getHeight();

    Graphics2D g2 = (Graphics2D) g.create();
    try {
      setupRenderingHints(g2);
      UISettings.setupAntialiasing(g2);

      Color borderColor = !isEnabled() ? DISABLED_BORDER_COLOR : hovered ? colorState.hoverBorderColor() : colorState.borderColor();
      Color background = !isEnabled() ? null : hovered ? colorState.hoverBackground() : colorState.background();
      if (borderColor == null || borderColor.getAlpha() == 0 || borderColor.equals(background)) {
        // Don't paint border separately
        if (background != null) fillRoundedRectangle(g2, rect, background, arc);
      } else {
        if (background != null) fillInsideComponentBorder(g2, rect, background, arc);
        drawRoundedRectangle(g2, rect, borderColor, arc, JBUIScale.scale(BORDER_SIZE));
      }

      Insets insets = JBUI.insets(TEXT_GAPS.getUnscaled());
      int iconWidth = icon == null ? 0 : icon.getIconWidth() + JBUIScale.scale(ICON_GAP);
      int textWidth = text == null ? 0 : getFontMetrics(getFont()).stringWidth(text);
      // the close button takes the right end; icon and text share the rest
      int contentWidth = onClose == null ? rect.width : closeX() - JBUIScale.scale(CLOSE_GAP) + insets.right;
      if (onClose != null) {
        Icon close = closeIcon(closeHovered);
        close.paintIcon(this, g2, closeX(), (rect.height - close.getIconHeight()) / 2);
      }
      // icon and text as one block, centered when the button is wider than the text asks for
      int x = Math.max(insets.left, (contentWidth - iconWidth - textWidth) / 2);
      if (icon != null) {
        icon.paintIcon(this, g2, x, (rect.height - icon.getIconHeight()) / 2);
        x += iconWidth;
      }
      if (text != null) {
        FontMetrics fm = getFontMetrics(getFont());
        int offset = (rect.height - insets.top - insets.bottom - fm.getHeight()) / 2;

        g2.setColor(!isEnabled() ? DISABLED_FOREGROUND : hovered ? colorState.hoverForeground() : colorState.foreground());
        g2.setFont(getFont());
        g2.drawString(text, x, insets.top + offset + fm.getAscent());
      }
    } finally {
      g2.dispose();
    }
  }

  @Override public Dimension getMinimumSize() {
    return getPreferredSize();
  }

  @Override public Dimension getPreferredSize() {
    Dimension d = getTextDimension();
    Insets insets = JBUI.insets(TEXT_GAPS.getUnscaled());
    int w = d.width, h = d.height;
    if (icon != null) {
      w += icon.getIconWidth() + JBUIScale.scale(ICON_GAP);
      h = Math.max(h, icon.getIconHeight());
    }
    int right = insets.right;
    if (onClose != null) {
      Icon close = closeIcon(false);
      // the close button replaces the right gap with its own, smaller one
      right = JBUIScale.scale(CLOSE_GAP) + close.getIconWidth() + JBUIScale.scale(CLOSE_RIGHT);
      h = Math.max(h, close.getIconHeight());
    }
    return new Dimension(w + insets.left + right, h + insets.top + insets.bottom);
  }

  private Dimension getTextDimension() {
    if (getFont() == null) return new Dimension(0, JBUIScale.scale(DEFAULT_FONT_SIZE));
    FontMetrics fm = getFontMetrics(getFont());
    int width = 0;
    for (String s : prototypeTexts) width = Math.max(width, fm.stringWidth(s));
    if (text != null) width = Math.max(width, fm.stringWidth(text));
    return new Dimension(width, fm.getHeight());
  }

  // --- inlined from com.intellij.ui.DrawUtil and com.intellij.ide.ui.laf.darcula.DarculaNewUIUtil (both internal) ---

  private static void setupRenderingHints(Graphics2D g) {
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                       USE_QUARTZ ? RenderingHints.VALUE_STROKE_PURE : RenderingHints.VALUE_STROKE_NORMALIZE);
  }

  private static void fillRoundedRectangle(Graphics g, Rectangle rect, Color color, float arc) {
    if (rect.width <= 0 || rect.height <= 0) return;
    Graphics2D g2 = (Graphics2D) g.create();
    try {
      setupRenderingHints(g2);
      Path2D.Float border = new Path2D.Float(Path2D.WIND_EVEN_ODD);
      border.append(new RoundRectangle2D.Float(0f, 0f, rect.width, rect.height, arc, arc), false);
      g2.translate(rect.x, rect.y);
      g2.setColor(color);
      g2.fill(border);
    } finally {
      g2.dispose();
    }
  }

  /**
   * Fills the part of the component inside the border. The rectangle is a little smaller than {@code rect}, so the
   * background doesn't protrude outside the line border near the rounded corners.
   */
  private static void fillInsideComponentBorder(Graphics g, Rectangle rect, Color color, float arc) {
    if (rect.width <= 0 || rect.height <= 0) return;
    Graphics2D g2 = (Graphics2D) g.create();
    try {
      setupRenderingHints(g2);
      Path2D.Float border = new Path2D.Float(Path2D.WIND_EVEN_ODD);
      border.append(new RoundRectangle2D.Float(0.5f, 0.5f, rect.width - 1f, rect.height - 1f, arc, arc), false);
      g2.translate(rect.x, rect.y);
      g2.setColor(color);
      g2.fill(border);
    } finally {
      g2.dispose();
    }
  }

  private static void drawRoundedRectangle(Graphics g, Rectangle rect, Color color, float arc, float thick) {
    Graphics2D g2 = (Graphics2D) g.create();
    try {
      setupRenderingHints(g2);
      g2.setColor(color);
      Path2D.Float border = new Path2D.Float(Path2D.WIND_EVEN_ODD);
      border.append(new RoundRectangle2D.Float(0f, 0f, rect.width, rect.height, arc, arc), false);
      float innerArc = Math.max(arc - thick * 2, 0f);
      border.append(new RoundRectangle2D.Float(thick, thick, rect.width - thick * 2, rect.height - thick * 2, innerArc, innerArc), false);
      g2.translate(rect.x, rect.y);
      g2.fill(border);
    } finally {
      g2.dispose();
    }
  }
}
