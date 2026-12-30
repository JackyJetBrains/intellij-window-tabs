package com.jetbrains.project.tabs;

import java.util.List;

public final class OverflowTest {
  public static void main(String[] args) {
    check(Overflow.visible(3, 1, 0), List.of(0, 1, 2));    // no limit
    check(Overflow.visible(3, 1, 3), List.of(0, 1, 2));    // exactly fits
    check(Overflow.visible(5, 1, 3), List.of(0, 1, 2));
    check(Overflow.visible(5, 4, 3), List.of(0, 1, 4));    // the current tab stays visible
    check(Overflow.visible(5, 4, 1), List.of(4));
    check(Overflow.visible(5, -1, 2), List.of(0, 1));      // current unknown
    check(Overflow.visible(0, -1, 2), List.of());
    check(Overflow.rows(List.of(), 2, 100), List.of());
    check(Overflow.rows(List.of(49, 49, 10), 2, 100), List.of(List.of(0, 1), List.of(2)));
    check(Overflow.rows(List.of(200, 10, 10), 2, 100), List.of(List.of(0), List.of(1, 2)));
    System.out.println("OverflowTest OK");
  }

  private static void check(Object got, Object want) {
    if (!got.equals(want)) throw new AssertionError("got " + got + " want " + want);
  }
}
