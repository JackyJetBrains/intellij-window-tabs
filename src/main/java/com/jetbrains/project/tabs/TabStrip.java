package com.jetbrains.project.tabs;

import com.intellij.icons.AllIcons;
import com.intellij.ide.impl.ProjectUtil;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.actionSystem.ex.CustomComponentAction;
import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.keymap.KeymapUtil;
import com.intellij.openapi.project.DumbAware;
import com.intellij.ide.RecentProjectsManagerBase;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.wm.WindowManager;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.ui.popup.JBPopupListener;
import com.intellij.openapi.ui.popup.LightweightWindowEvent;
import com.intellij.ui.JBColor;
import com.intellij.ui.PopupHandler;
import com.intellij.ui.ScrollPaneFactory;
import com.intellij.ui.components.panels.HorizontalLayout;
import com.intellij.ui.components.panels.VerticalLayout;
import com.intellij.ui.scale.JBUIScale;
import com.intellij.util.ui.JBUI;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

  /** The strips on screen, one per project window. */
  private static final Set<Strip> strips = new HashSet<>();

  /** Shows a new tab order or setting in every window now, not at the next timer tick. */
  static void refreshAll() {
    for (Strip s : List.copyOf(strips)) s.refresh();
  }

  static final class Strip extends JPanel {
    private final Timer timer = new Timer(1000, e -> refresh()); // titles change without toolbar updates (⏳ → ✓)
    /** What the strip shows now: windows, labels and settings; it is rebuilt only when this changes. */
    private List<Object> shown = List.of();
    /** The open popup with the tabs over the limit, or null. */
    private JBPopup popup;
    private long popupClosed;

    Strip() {
      super(new FlowLayout(FlowLayout.LEFT, JBUIScale.scale(2), 0));
      setOpaque(false);
    }

    @Override public void addNotify() {
      super.addNotify();
      timer.start();
      strips.add(this);
      refresh();
    }

    @Override public void removeNotify() {
      timer.stop();
      strips.remove(this);
      super.removeNotify();
    }

    void refresh() {
      Window own = SwingUtilities.getWindowAncestor(this);
      // a window moved out of the stack is a window of its own: no tabs
      List<Map.Entry<JFrame, Project>> tabs = own instanceof JFrame f && Stack.isDetached(f) ? List.of() : Stack.tabs();
      List<String> labels = new ArrayList<>();
      int current = -1;
      for (int i = 0; i < tabs.size(); i++) {
        Map.Entry<JFrame, Project> t = tabs.get(i);
        if (t.getKey() == own) current = i;
        labels.add(Label.of(t.getValue().getName(), t.getKey().getTitle()));
      }
      // the Home button: in IntelliJ IDEA only, and not in the window of the home project itself
      boolean home = isIdea() && !isHome(own);
      int max = Settings.maxTabs();
      List<Object> next = new ArrayList<>(labels);
      for (Map.Entry<JFrame, Project> t : tabs) next.add(t.getKey()); // two projects can have the same label
      for (int i = 1; i <= Math.min(tabs.size(), 9); i++) next.add(shortcut(i)); // the keymap can change
      next.addAll(List.of(current, max, Settings.maxChars(), Settings.showIcon(), Settings.showText(), Settings.showNumber(), Settings.showClose(),
                          Language.chosen(), home));
      if (next.equals(shown)) return;
      shown = next;
      removeAll();
      if (home) add(home(own));
      if (tabs.size() > 1) {
        List<Integer> visible = Overflow.visible(tabs.size(), current, max);
        for (int i : visible) add(tab(i + 1, tabs.get(i), labels.get(i), own, i == current ? CURRENT : OTHER));
        if (visible.size() < tabs.size()) add(more(tabs, labels, visible, own));
      }
      add(exit());
      revalidate();
      repaint();
    }

    /** The folder of the "IntelliJ IDEA Home" button: IdeaProjects/IdeaHome in the user's home folder. */
    private static final Path HOME = Path.of(System.getProperty("user.home"), "IdeaProjects", "IdeaHome");

    /** The "IntelliJ IDEA Home" button, in IntelliJ IDEA only: shows the IdeaHome project, opening it when it is not open. */
    private JComponent home(Window own) {
      PillButton b = button(AllIcons.Nodes.HomeFolder, Language.text("home.tooltip", HOME));
      b.addActionListener(a -> {
        for (Project p : ProjectManager.getInstance().getOpenProjects()) {
          if (!isHome(p)) continue;
          JFrame f = WindowManager.getInstance().getFrame(p);
          // already open: its tab, or its own window when it was moved out of the stack
          if (f != null && f != own) Stack.show(f, own instanceof JFrame from && !Stack.isDetached(f) ? from : null);
          return;
        }
        try {
          Files.createDirectories(HOME); // the first time there is no such folder yet
        } catch (IOException e) {
          return;
        }
        ProjectUtil.openOrImport(HOME, null, true);
      });
      return b;
    }

    /** Whether the IDE is IntelliJ IDEA (Ultimate, Community or Edu), by the product code of its build number.
     *  Not PlatformUtils.isIntelliJ(), which is internal API. */
    private static boolean isIdea() {
      String code = ApplicationInfo.getInstance().getBuild().getProductCode();
      return "IU".equals(code) || "IC".equals(code) || "IE".equals(code);
    }

    /** Whether the project is the home project: by its folder, not its name. */
    private static boolean isHome(Project p) {
      String base = p.getBasePath();
      try {
        return base != null && Path.of(base).equals(HOME);
      } catch (RuntimeException e) { // not a path of this file system
        return false;
      }
    }

    /** Whether the window shows the home project. */
    private static boolean isHome(Window w) {
      for (Project p : ProjectManager.getInstance().getOpenProjects()) {
        if (isHome(p) && WindowManager.getInstance().getFrame(p) == w) return true;
      }
      return false;
    }

    /** The exit button: runs the IDE's own Exit action, so it asks and saves as File → Exit does. */
    private JComponent exit() {
      PillButton b = button(AllIcons.Actions.Exit, Language.text("exit.tooltip"));
      b.addActionListener(a -> {
        AnAction exit = ActionManager.getInstance().getAction("Exit");
        if (exit != null) ActionManager.getInstance().tryToExecute(exit, null, this, ActionPlaces.MAIN_TOOLBAR, true);
      });
      return b;
    }

    /** A button of the strip that is not a tab: just an icon, with its name as the tooltip. */
    private static PillButton button(Icon icon, String toolTip) {
      PillButton b = new PillButton(null);
      b.setIcon(icon);
      b.setToolTipText(toolTip);
      b.setColorState(OTHER);
      b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      return b;
    }

    /** The "…" button: opens a popup with the tabs over the limit, or closes it when it is open. */
    private JComponent more(List<Map.Entry<JFrame, Project>> tabs, List<String> labels, List<Integer> visible, Window own) {
      PillButton b = new PillButton("…");
      b.setToolTipText(Language.text("more.tooltip", tabs.size() - visible.size()));
      b.setColorState(OTHER);
      b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      boolean[] closing = {false};
      b.addMouseListener(new MouseAdapter() {
        // pressing outside the popup, so on this button too, has just closed it: the release must not open it again
        @Override public void mousePressed(MouseEvent e) {
          closing[0] = popup != null || System.currentTimeMillis() - popupClosed < 200;
        }
      });
      b.addActionListener(a -> {
        if (popup != null) popup.cancel();
        else if (!closing[0]) showMore(b, tabs, labels, visible, own);
      });
      return b;
    }

    /** A non-modal floating popup with the other tabs in as many rows as they need; choosing one closes it. */
    private void showMore(JComponent button, List<Map.Entry<JFrame, Project>> tabs, List<String> labels, List<Integer> visible, Window own) {
      List<JComponent> items = new ArrayList<>();
      List<Integer> widths = new ArrayList<>();
      for (int i = 0; i < tabs.size(); i++) {
        if (visible.contains(i)) continue;
        JComponent item = tab(i + 1, tabs.get(i), labels.get(i), own, IN_POPUP);
        items.add(item);
        widths.add(item.getPreferredSize().width);
      }
      int gap = JBUIScale.scale(4);
      int maxWidth = Math.min(JBUIScale.scale(700), own == null ? Integer.MAX_VALUE : own.getWidth() * 2 / 3);
      JPanel content = new JPanel(new VerticalLayout(gap));
      content.setOpaque(false);
      content.setBorder(JBUI.Borders.empty(8));
      for (List<Integer> row : Overflow.rows(widths, gap, maxWidth)) {
        JPanel line = new JPanel(new HorizontalLayout(gap));
        line.setOpaque(false);
        for (int i : row) line.add(items.get(i));
        content.add(line);
      }
      JScrollPane scroll = ScrollPaneFactory.createScrollPane(content, true);
      Dimension size = content.getPreferredSize();
      int maxHeight = own == null ? size.height : Math.max(JBUIScale.scale(100), own.getHeight() * 2 / 3);
      if (size.height > maxHeight) {
        scroll.setPreferredSize(new Dimension(size.width + scroll.getVerticalScrollBar().getPreferredSize().width, maxHeight));
      }
      popup = JBPopupFactory.getInstance().createComponentPopupBuilder(scroll, null)
              .setTitle(Language.text("more.title", items.size()))
              .setModalContext(false)
              .setMovable(true)
              .setRequestFocus(true) // so Esc closes it
              .setCancelOnClickOutside(true)
              .createPopup();
      popup.addListener(new JBPopupListener() {
        @Override public void onClosed(LightweightWindowEvent e) {
          popup = null;
          popupClosed = System.currentTimeMillis();
        }
      });
      popup.showUnderneathOf(button);
    }

    /** Runs a tab command; from the popup, once it is closed and has given the focus back to this window. */
    private void run(Runnable command) {
      if (popup == null) {
        command.run();
      } else {
        popup.setFinalRunnable(command);
        popup.closeOk(null);
      }
    }

    private JComponent tab(int n, Map.Entry<JFrame, Project> tab, String full, Window own, PillButton.ColorState colors) {
      JFrame target = tab.getKey();
      Icon icon = Settings.showIcon() ? icon(tab.getValue()) : null;
      // icon only when asked and there is an icon; a tab with nothing to show falls back to its text
      boolean textShown = Settings.showText() || icon == null;
      String shown = textShown ? Settings.cut(full) : "";
      PillButton l = new PillButton(!textShown ? null : Settings.showNumber() ? n + "  " + shown : shown);
      // the whole text on hover when it was cut or hidden, and the tab's Ctrl+Alt+<n> shortcut
      String key = shortcut(n);
      if (!key.isEmpty()) l.setToolTipText(full + " (" + key + ")");
      else if (!shown.equals(full)) l.setToolTipText(full);
      l.setIcon(icon);
      l.setColorState(colors);
      if (Settings.showClose()) l.setOnClose(() -> run(() -> Stack.close(target)), Language.text("tab.close"));
      if (target != own) {
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addActionListener(a -> run(() -> Stack.show(target, own instanceof JFrame f ? f : null)));
      }
      // A PopupHandler, not a plain mouse listener: the toolbar adds its own popup handler (the "Customize Toolbar…" menu)
      // to every component in it that has none, and that menu would open on top of this one.
      l.addMouseListener(new PopupHandler() {
        @Override public void invokePopup(Component comp, int x, int y) {
          JPopupMenu m = new JPopupMenu();
          JMenuItem out = new JMenuItem(Language.text("action.detach"));
          out.addActionListener(a -> Stack.detach(target));
          JMenuItem close = new JMenuItem(Language.text("tab.close"));
          close.addActionListener(a -> Stack.close(target));
          m.add(out);
          m.add(close);
          // on the strip, not the tab: the popup closes first, and a refresh can replace the tab
          Point at = SwingUtilities.convertPoint(comp, x, y, Strip.this);
          run(() -> { if (isShowing()) m.show(Strip.this, at.x, at.y); });
        }
      });
      l.addMouseListener(new MouseAdapter() {
        @Override public void mouseReleased(MouseEvent e) {
          // on release rather than click, so a middle-click that moves a pixel still closes
          if (SwingUtilities.isMiddleMouseButton(e) && l.contains(e.getPoint())) run(() -> Stack.close(target));
        }
      });
      return l;
    }

    /** The text of the first keyboard shortcut of "Show Project Tab n" in the current keymap; empty when there is none. */
    private static String shortcut(int n) {
      if (n < 1 || n > 9) return "";
      AnAction a = ActionManager.getInstance().getAction(TabActions.ShowTab.PREFIX + n);
      return a == null ? "" : KeymapUtil.getFirstKeyboardShortcutText(a);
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

    /** The tabs in the "…" popup: as the other tabs, in the colors of a popup rather than the toolbar's. */
    private static final PillButton.ColorState IN_POPUP = new PillButton.ColorState() {
      @Override public Color foreground() { return JBUI.CurrentTheme.Label.foreground(); }
      @Override public Color background() { return null; }
      @Override public Color borderColor() { return null; }
      @Override public Color hoverForeground() { return JBUI.CurrentTheme.Label.foreground(); }
      @Override public Color hoverBackground() { return null; }
      @Override public Color hoverBorderColor() { return PillButton.BLUE.borderColor(); }
    };
  }
}
