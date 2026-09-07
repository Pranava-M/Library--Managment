package com.library.ui.swing.dialog;

import com.library.ui.swing.Theme;
import com.library.ui.swing.component.Btn;
import com.library.ui.swing.component.Ui;

import javax.swing.*;
import java.awt.*;

/** Shared frame for the modal dialogs: title bar, scrollable body and a footer. */
public abstract class BaseDialog extends JDialog {

    protected final JPanel form = new JPanel(new GridBagLayout());
    private final JLabel errorLabel = Ui.label(" ", Theme.small(), Theme.DANGER);
    private final JPanel footerActions = Ui.rowRight(8);
    private int gridRow;

    protected BaseDialog(Window owner, String title, String subtitle, int width, int height) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setSize(width, height);
        setLocationRelativeTo(owner);
        setResizable(true);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Theme.bg());
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JPanel head = Ui.transparent(null);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel h = Ui.label(title, Theme.h1(), Theme.text());
        JLabel s = Ui.muted(subtitle);
        h.setAlignmentX(Component.LEFT_ALIGNMENT);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(h);
        head.add(Box.createRigidArea(new Dimension(0, 3)));
        head.add(s);
        head.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));

        form.setOpaque(false);

        JPanel footer = Ui.transparent(new BorderLayout());
        footer.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        footer.add(errorLabel, BorderLayout.WEST);
        footer.add(footerActions, BorderLayout.EAST);

        root.add(head, BorderLayout.NORTH);
        root.add(Ui.scroll(form), BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
    }

    /** Adds a labelled input spanning the given number of the two available columns. */
    protected void addField(String caption, JComponent input, int span) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = span == 2 ? 0 : gridRow % 2;
        c.gridy = gridRow / 2;
        c.gridwidth = span;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, c.gridx == 0 ? 0 : 6, 12, c.gridx == 0 && span == 1 ? 6 : 0);
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(Ui.field(caption, input), c);
        gridRow += span;
    }

    protected void addField(String caption, JComponent input) { addField(caption, input, 1); }

    protected void addWide(JComponent component) {
        GridBagConstraints c = new GridBagConstraints();
        if (gridRow % 2 != 0) gridRow++;
        c.gridx = 0;
        c.gridy = gridRow / 2;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(component, c);
        gridRow += 2;
    }

    protected void addFiller() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = gridRow / 2 + 1;
        c.gridwidth = 2;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        form.add(Ui.transparent(new BorderLayout()), c);
    }

    protected Btn addAction(Btn button) {
        footerActions.add(button);
        return button;
    }

    protected void addCancel(String label) {
        Btn cancel = Btn.secondary(label, null);
        cancel.addActionListener(e -> dispose());
        footerActions.add(cancel);
    }

    protected void showError(String message) { errorLabel.setText(message); }

    protected void clearError() { errorLabel.setText(" "); }
}
