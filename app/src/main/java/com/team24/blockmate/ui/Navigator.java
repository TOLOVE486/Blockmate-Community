package com.team24.blockmate.ui;

/** Implemented by MainActivity so fragments can move between screens without knowing about each other. */
public interface Navigator {

    void show(Screen screen);
}
