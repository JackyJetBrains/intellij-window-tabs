package com.jetbrains.project.tabs;

import java.util.ArrayList;
import java.util.List;

/** Which tabs stay in the strip, and how the others are laid out in the popup. No IDE classes (see OverflowTest). */
final class Overflow {
  private Overflow() {}

  /** Indexes of the tabs in the strip, in order: the first max; the current one takes the last place when it is not among
   *  them. A max of 0 or less shows every tab; current is -1 when unknown. */
  static List<Integer> visible(int size, int current, int max) {
    int n = max <= 0 ? size : Math.min(size, max);
    List<Integer> out = new ArrayList<>();
    for (int i = 0; i < n; i++) out.add(i);
    if (current >= n && current < size) out.set(n - 1, current);
    return out;
  }

  /** Splits items of the given widths into rows no wider than max; an item wider than that gets a row of its own. */
  static List<List<Integer>> rows(List<Integer> widths, int gap, int max) {
    List<List<Integer>> rows = new ArrayList<>();
    int used = 0;
    for (int i = 0; i < widths.size(); i++) {
      int w = widths.get(i);
      if (rows.isEmpty() || used + gap + w > max) {
        rows.add(new ArrayList<>());
        used = w;
      } else {
        used += gap + w;
      }
      rows.get(rows.size() - 1).add(i);
    }
    return rows;
  }
}
