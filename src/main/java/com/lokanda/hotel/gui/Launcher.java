package com.lokanda.hotel.gui;

/**
 * Plain entry point that starts {@link MainApp}.
 * Starting an Application subclass directly from the classpath (for example
 * with the IDE "Run" button) can fail with "JavaFX runtime components are
 * missing"; going through this class avoids that.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
