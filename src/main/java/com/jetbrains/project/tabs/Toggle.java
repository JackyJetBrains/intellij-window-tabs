package com.jetbrains.project.tabs;

import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAwareToggleAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.util.system.OS;

/** Window → Stack Project Windows: keep every project window at the same place and size (on by default). */
public final class Toggle extends DumbAwareToggleAction {
  private static final String KEY = "windowtabs.stack";
  /** Local debugging only: run the plugin on macOS too, where it is otherwise off. */
  private static final String MAC_KEY = "windowtabs.mac";

  static void load() {
    Sync.on = PropertiesComponent.getInstance().getBoolean(KEY, true);
  }

  /** Whether the plugin does anything on this machine: always off on macOS unless enabled for debugging. */
  static boolean active() {
    return OS.CURRENT != OS.macOS || onMac();
  }

  static boolean onMac() {
    return PropertiesComponent.getInstance().getBoolean(MAC_KEY, false);
  }

  /** Turns the macOS debugging switch; on, the windows already open join the stack, as they never went through Join. */
  static void setOnMac(boolean on) {
    PropertiesComponent.getInstance().setValue(MAC_KEY, on, false);
    if (!on) return;
    for (Project p : ProjectManager.getInstance().getOpenProjects()) Join.join(p);
  }

  @Override public boolean isSelected(AnActionEvent e) {
    return Sync.on;
  }

  @Override public void setSelected(AnActionEvent e, boolean state) {
    Sync.on = state;
    PropertiesComponent.getInstance().setValue(KEY, state, true);
    if (state) Stack.restack(); // windows moved while it was off: line them up again behind the current one
  }

  @Override public void update(AnActionEvent e) {
    super.update(e);
    Language.name(this, e.getPresentation());
    e.getPresentation().setEnabledAndVisible(active());
  }

  @Override public ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.BGT;
  }

  /** Window → Enable on macOS (Local Debugging). Always shown: on macOS the plugin is off until this is on; elsewhere it has no effect. */
  public static final class OnMac extends DumbAwareToggleAction {
    @Override public boolean isSelected(AnActionEvent e) {
      return onMac();
    }

    @Override public void setSelected(AnActionEvent e, boolean state) {
      setOnMac(state);
    }

    @Override public void update(AnActionEvent e) {
      super.update(e);
      e.getPresentation().setEnabledAndVisible(OS.CURRENT == OS.macOS);
      Language.name(this, e.getPresentation());
    }

    @Override public ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.BGT;
    }
  }
}
