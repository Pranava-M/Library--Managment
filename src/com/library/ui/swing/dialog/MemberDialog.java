package com.library.ui.swing.dialog;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.Member;
import com.library.model.MemberType;
import com.library.model.Permission;
import com.library.model.Role;
import com.library.ui.swing.component.Btn;
import com.library.ui.swing.component.PasswordField;
import com.library.ui.swing.component.InputField;
import com.library.ui.swing.component.Ui;
import com.library.util.Dates;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/** Register a new member or edit an existing one. */
public class MemberDialog extends BaseDialog {

    private final AppContext ctx;
    private final Member original;
    private boolean saved;

    private final InputField firstName = new InputField("First name", 16);
    private final InputField lastName = new InputField("Last name", 16);
    private final InputField email = new InputField("name@domain.edu", 16);
    private final InputField phone = new InputField("+91 ...", 16);
    private final InputField address = new InputField("Address", 16);
    private final InputField dob = new InputField("yyyy-MM-dd", 16);
    private final InputField expiry = new InputField("yyyy-MM-dd", 16);
    private final JComboBox<String> typeBox = new JComboBox<>();
    private final JComboBox<String> roleBox = new JComboBox<>();
    private final PasswordField password = new PasswordField("Initial password", 16);
    private final JCheckBox active = Ui.checkbox("Account is active");

    public MemberDialog(Window owner, AppContext ctx, Member member) {
        super(owner, member == null ? "Register a member" : "Edit member",
                member == null ? "Create a borrowing account" : member.getFullName(), 620, 560);
        this.ctx = ctx;
        this.original = member;

        for (MemberType t : MemberType.values()) {
            typeBox.addItem(t.label() + "  \u00b7  " + t.maxBooks() + " books, " + t.loanDays() + " days");
        }
        for (Role r : Role.values()) roleBox.addItem(r.label());
        Ui.styleCombo(typeBox);
        Ui.styleCombo(roleBox);
        roleBox.setEnabled(ctx.auth().current().can(Permission.MANAGE_SETTINGS));

        addField("FIRST NAME", firstName);
        addField("LAST NAME", lastName);
        addField("EMAIL (used to sign in)", email);
        addField("PHONE", phone);
        addField("MEMBER CATEGORY", typeBox);
        addField("ROLE", roleBox);
        addField("DATE OF BIRTH", dob);
        addField("MEMBERSHIP EXPIRES", expiry);
        addWide(Ui.field("ADDRESS", address));
        if (member == null) addWide(Ui.field("INITIAL PASSWORD (blank uses welcome123)", password));
        addWide(active);
        addFiller();

        if (member != null) populate(member);
        else {
            active.setSelected(true);
            expiry.setText(Dates.today().plusYears(1).toString());
        }

        addCancel("Cancel");
        Btn save = Btn.primary(member == null ? "Register member" : "Save changes", "check");
        save.addActionListener(e -> save());
        addAction(save);
        getRootPane().setDefaultButton(save);
    }

    public boolean isSaved() { return saved; }

    private void populate(Member m) {
        firstName.setText(m.getFirstName());
        lastName.setText(m.getLastName());
        email.setText(m.getEmail());
        phone.setText(m.getPhone());
        address.setText(m.getAddress());
        dob.setText(m.getDateOfBirth() == null ? "" : m.getDateOfBirth().toString());
        expiry.setText(m.getMembershipExpiry() == null ? "" : m.getMembershipExpiry().toString());
        typeBox.setSelectedIndex(m.getType().ordinal());
        roleBox.setSelectedIndex(m.getRole().ordinal());
        active.setSelected(m.isActive());
    }

    private void save() {
        clearError();
        try {
            Member m = original == null ? new Member() : original;
            m.setFirstName(firstName.getText().trim());
            m.setLastName(lastName.getText().trim());
            m.setEmail(email.getText().trim());
            m.setPhone(phone.getText().trim());
            m.setAddress(address.getText().trim());
            if (!dob.getText().isBlank()) m.setDateOfBirth(LocalDate.parse(dob.getText().trim()));
            if (!expiry.getText().isBlank()) m.setMembershipExpiry(LocalDate.parse(expiry.getText().trim()));
            m.setType(MemberType.values()[typeBox.getSelectedIndex()]);
            m.setRole(Role.values()[roleBox.getSelectedIndex()]);
            m.setActive(active.isSelected());

            String actor = ctx.auth().current().getMember().getId();
            if (original == null) {
                ctx.memberService().register(m, new String(password.getPassword()), actor);
            } else {
                ctx.memberService().update(m, actor);
            }
            saved = true;
            dispose();
        } catch (LibraryException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Dates must be written as yyyy-MM-dd.");
        }
    }
}
