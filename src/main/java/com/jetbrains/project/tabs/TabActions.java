package com.jetbrains.project.tabs;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.wm.WindowManager;

import javax.swing.JFrame;
import java.util.List;
import java.util.Map;

/** The Window menu commands of macOS window tabs, for the stacked project windows. */
final class TabActions {
  private TabActions() {}

  private abstract static class Base extends DumbAwareAction {
    @Override public void actionPerformed(AnActionEvent e) {
      JFrame f = frame(e);
      if (f != null) run(f);
    }

    abstract void run(JFrame f);

    /** Whether the command does something for this window. */
    boolean enabled(JFrame f) {
      return !Stack.isDetached(f) && Stack.tabs().size() > 1;
    }

    @Override public void update(AnActionEvent e) {
      JFrame f = frame(e);
      Language.name(this, e.getPresentation());
      e.getPresentation().setVisible(Toggle.active());
      e.getPresentation().setEnabled( f != null && enabled(f));
    }

    @Override public ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.EDT;
    }

    private static JFrame frame(AnActionEvent e) {
      return e.getProject() == null ? null : WindowManager.getInstance().getFrame(e.getProject());
    }
  }

  public static final class Next extends Base {
    @Override void run(JFrame f) { Stack.step(f, 1); }
  }

  public static final class Previous extends Base {
    @Override void run(JFrame f) { Stack.step(f, -1); }
  }

  public static final class MoveToNewWindow extends Base {
    @Override void run(JFrame f) { Stack.detach(f); }
  }

  /** Shows the tab with the number of the action id (WindowTabs.Tab1 … Tab9), counted as the strip numbers them. One class
   *  for all nine ids in plugin.xml. */
  public static final class ShowTab extends Base {
    @Override void run(JFrame f) {
      List<JFrame> tabs = Stack.tabs().stream().map(Map.Entry::getKey).toList();
      int n = number(this);
      if (n >= 1 && n <= tabs.size() && tabs.get(n - 1) != f) Stack.show(tabs.get(n - 1), f);
    }

    @Override boolean enabled(JFrame f) {
      int n = number(this);
      return !Stack.isDetached(f) && n >= 1 && n <= Stack.tabs().size();
    }

    /** The tab number of a WindowTabs.Tab&lt;n&gt; action, or 0 for another action. */
    static int number(Object action) {
      String id = action instanceof AnAction a ? ActionManager.getInstance().getId(a) : null;
      if (id == null || !id.startsWith(PREFIX)) return 0;
      try {
        return Integer.parseInt(id.substring(PREFIX.length()));
      } catch (NumberFormatException e) {
        return 0;
      }
    }

    static final String PREFIX = "WindowTabs.Tab";
  }

  public static final class MergeAll extends Base {
    @Override void run(JFrame f) { Stack.mergeAll(); }

    @Override boolean enabled(JFrame f) { return Stack.anyDetached(); }
  }
}
