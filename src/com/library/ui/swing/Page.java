package com.library.ui.swing;

import com.library.AppContext;
import com.library.model.Session;

import javax.swing.*;
import java.awt.*;

/** Base class for every screen hosted by the main window. */
public abstract class Page extends JPanel {

    protected final AppContext ctx;
    protected final MainWindow window;

    protected Page(AppContext ctx, MainWindow window) {
        this.ctx = ctx;
        this.window = window;
        setOpaque(false);
        setLayout(new BorderLayout(Theme.GAP, Theme.GAP));
        setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 8));
    }

    /** Title shown in the top bar. */
    public abstract String title();

    /** Supporting line under the title. */
    public abstract String subtitle();

    /** Rebuilds the content. Called whenever the page becomes visible. */
    public abstract void refresh();

    protected Session session() { return ctx.auth().current(); }

    protected String actorId() {
        Session s = session();
        return s == null ? "system" : s.getMember().getId();
    }
}
