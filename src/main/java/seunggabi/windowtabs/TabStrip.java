package seunggabi.windowtabs;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.actionSystem.ex.CustomComponentAction;
import com.intellij.openapi.project.DumbAware;
import com.intellij.ide.RecentProjectsManagerBase;
import com.intellij.openapi.project.Project;
import com.intellij.ui.JBColor;
import com.intellij.util.ui.JBUI;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Main toolbar strip with one tab per project window; clicking a tab shows that window in place of this one. */
public final class TabStrip extends AnAction implements CustomComponentAction, DumbAware {
  @Override public ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.EDT;
  }

  @Override public void update(AnActionEvent e) {
    e.getPresentation().setEnabledAndVisible(Toggle.active() && e.isFromActionToolbar());
  }

  @Override public void actionPerformed(AnActionEvent e) {}

  @Override public JComponent createCustomComponent(Presentation presentation, String place) {
    return new Strip();
  }

  @Override public void updateCustomComponent(JComponent component, Presentation presentation) {
    ((Strip) component).refresh();
  }

  static final class Strip extends JPanel {
    private final Timer timer = new Timer(1000, e -> refresh()); // titles change without toolbar updates (⏳ → ✓)
    private List<String> shown = List.of();
    private int shownMax = -1;
    private boolean shownIcon;
    private boolean shownText;
    private boolean shownNumber;

    Strip() {
      super(new FlowLayout(FlowLayout.LEFT, JBUI.scale(2), 0));
      setOpaque(false);
    }

    @Override public void addNotify() {
      super.addNotify();
      timer.start();
      refresh();
    }

    @Override public void removeNotify() {
      timer.stop();
      super.removeNotify();
    }

    void refresh() {
      Window own = SwingUtilities.getWindowAncestor(this);
      // a window moved out of the stack is a window of its own: no tabs
      List<Map.Entry<JFrame, Project>> tabs = own instanceof JFrame f && Stack.isDetached(f) ? List.of() : Stack.tabs();
      List<String> next = new ArrayList<>();
      for (Map.Entry<JFrame, Project> t : tabs) {
        next.add((t.getKey() == own ? "*" : "") + Label.of(t.getValue().getName(), t.getKey().getTitle()));
      }
      int max = Settings.maxChars();
      boolean icon = Settings.showIcon(), text = Settings.showText(), number = Settings.showNumber();
      if (next.equals(shown) && max == shownMax && icon == shownIcon && text == shownText && number == shownNumber) return;
      shown = next;
      shownMax = max;
      shownIcon = icon;
      shownText = text;
      shownNumber = number;
      removeAll();
      if (tabs.size() > 1) {
        for (int i = 0; i < tabs.size(); i++) add(tab(i + 1, tabs.get(i), next.get(i), own));
      }
      revalidate();
      repaint();
    }

    private JComponent tab(int n, Map.Entry<JFrame, Project> tab, String text, Window own) {
      JFrame target = tab.getKey();
      boolean current = target == own;
      String full = current ? text.substring(1) : text;
      Icon icon = Settings.showIcon() ? icon(tab.getValue()) : null;
      // icon only when asked and there is an icon; a tab with nothing to show falls back to its text
      boolean textShown = Settings.showText() || icon == null;
      String shown = textShown ? Settings.cut(full) : "";
      PillButton l = new PillButton(!textShown ? null : Settings.showNumber() ? n + "  " + shown : shown);
      if (!shown.equals(full)) l.setToolTipText(full); // the whole text on hover when it was cut or hidden
      l.setIcon(icon);
      l.setColorState(current ? CURRENT : OTHER);
      if (!current) {
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addActionListener(a -> Stack.show(target, own instanceof JFrame f ? f : null));
      }
      l.addMouseListener(new MouseAdapter() {
        @Override public void mousePressed(MouseEvent e) { popup(e); }

        @Override public void mouseReleased(MouseEvent e) {
          popup(e);
          // on release rather than click, so a middle-click that moves a pixel still closes
          if (SwingUtilities.isMiddleMouseButton(e) && l.contains(e.getPoint())) Stack.close(target);
        }

        private void popup(MouseEvent e) {
          if (!e.isPopupTrigger()) return;
          JPopupMenu m = new JPopupMenu();
          JMenuItem out = new JMenuItem("Move Tab to New Window");
          out.addActionListener(a -> Stack.detach(target));
          JMenuItem close = new JMenuItem("Close Tab");
          close.addActionListener(a -> Stack.close(target));
          m.add(out);
          m.add(close);
          m.show(e.getComponent(), e.getX(), e.getY());
        }
      });
      return l;
    }

    /** The project's icon as the IDE shows it in the Welcome screen and the title bar: the custom one, or the generated
     *  two-letter square in the project's color. Null when the project has no path (default project). */
    private static Icon icon(Project p) {
      String path = p.getBasePath();
      if (path == null) return null;
      try {
        return RecentProjectsManagerBase.getInstanceEx().getProjectIcon(Path.of(path), true);
      } catch (RuntimeException e) {
        return null;
      }
    }

    /** Tab text: the main toolbar's text color, white where the theme sets none. */
    private static final JBColor TEXT = JBColor.namedColor("MainToolbar.foreground",
            JBUI.CurrentTheme.Label.foreground());

    /** The current tab: the platform pill's blue border, regular text, no fill, same on hover. */
    private static final PillButton.ColorState CURRENT = new PillButton.ColorState() {
      @Override public Color foreground() { return TEXT; }
      @Override public Color background() { return null; }
      @Override public Color borderColor() { return PillButton.BLUE.borderColor(); }
      @Override public Color hoverForeground() { return TEXT; }
      @Override public Color hoverBackground() { return null; }
      @Override public Color hoverBorderColor() { return PillButton.BLUE.borderColor(); }
    };

    /** The other tabs: dimmed text, nothing else; on hover the text turns white with a white border. */
    private static final PillButton.ColorState OTHER = new PillButton.ColorState() {
      @Override public Color foreground() { return JBUI.CurrentTheme.Label.disabledForeground(true); }
      @Override public Color background() { return null; }
      @Override public Color borderColor() { return null; }
      @Override public Color hoverForeground() { return TEXT; }
      @Override public Color hoverBackground() { return null; }
      @Override public Color hoverBorderColor() { return TEXT; }
    };
  }
}
