import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class Main extends JFrame {
    private final DormitoryService dorm = new DormitoryService(DormitoryStorage.load());
    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final List<Refreshable> views = new ArrayList<>();
    private final List<RoundButton> nav = new ArrayList<>();

    public Main() {
        super("Dormitory Manager");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 720); setMinimumSize(new Dimension(950, 620)); setLocationRelativeTo(null);
        setLayout(new BorderLayout()); getContentPane().setBackground(Color.WHITE);

        Runnable refresh = this::refreshAll;
        register("res", new ResidentsPage(dorm, refresh));
        register("room", new RoomsPage(dorm, refresh));
        register("pay", new PaymentsPage(dorm, refresh));
        register("occ", new OccupancyPage(dorm));
        register("assign", new AssignPage(dorm, refresh));
        cards.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));

        JPanel body = new JPanel(new BorderLayout(8, 0));
        body.setBackground(Color.WHITE); body.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        body.add(buildSidebar(), BorderLayout.WEST); body.add(cards, BorderLayout.CENTER);
        add(buildHeader(), BorderLayout.NORTH); add(body, BorderLayout.CENTER);

        refreshAll();
        nav.get(0).doClick();
    }

    private void register(String key, JPanel page) {
        cards.add(page, key);
        if (page instanceof Refreshable) views.add((Refreshable) page);
    }
    private void refreshAll() {
        for (Refreshable v : views) v.refresh();
        DormitoryStorage.save(dorm.getBackend());
    }

    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(Theme.HEADER);
        h.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, Color.BLACK),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        JLabel t = new JLabel("Dormitory Manager", SwingConstants.CENTER);
        t.setFont(new Font("SansSerif", Font.BOLD, 34));
        h.add(new Torch(), BorderLayout.WEST); h.add(t, BorderLayout.CENTER); h.add(new Torch(), BorderLayout.EAST);
        return h;
    }

    private JPanel buildSidebar() {
        JPanel s = new JPanel();
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS)); s.setBackground(Theme.GRAY);
        s.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Color.BLACK, 2),
                BorderFactory.createEmptyBorder(22, 18, 22, 18)));
        String[][] items = {{"Manage Residents", "res"}, {"Manage Room", "room"}, {"Manage Payments", "pay"},
                {"Occupancy", "occ"}, {"Assign Rooms", "assign"}};
        for (String[] it : items) {
            RoundButton b = new RoundButton(it[0], 220, 56);
            b.setAlignmentX(Component.CENTER_ALIGNMENT);
            b.addActionListener(e -> { layout.show(cards, it[1]); nav.forEach(o -> o.setActive(o == b)); });
            nav.add(b); s.add(b); s.add(Box.createVerticalStrut(20));
        }
        s.add(Box.createVerticalGlue());
        RoundButton exit = new RoundButton("Exit", 220, 56);
        exit.setAlignmentX(Component.CENTER_ALIGNMENT);
        exit.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Exit the program?", "Exit",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) System.exit(0);
        });
        s.add(exit);
        return s;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }

    // ===== Screens =====

    abstract static class TablePage extends JPanel implements Refreshable {
        protected final DormitoryService dorm;
        protected final Runnable onChange;
        protected final JTable table;
        protected final JPanel footer = new JPanel(new BorderLayout(0, 8));
        private final DefaultTableModel model;
        private final JPanel header = new JPanel(new BorderLayout(0, 8));
        private final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        private JTextField search;

        protected TablePage(DormitoryService dorm, Runnable onChange, String title, String... columns) {
            super(new BorderLayout(0, 10));
            this.dorm = dorm; this.onChange = onChange;
            model = new DefaultTableModel(columns, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            table = new JTable(model);
            Theme.styleTable(table);
            setBackground(Theme.GRAY); setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
            for (JPanel p : new JPanel[]{header, footer, toolbar, actions}) p.setOpaque(false);
            header.add(Theme.title(title), BorderLayout.NORTH);
            footer.add(actions, BorderLayout.SOUTH);
            add(header, BorderLayout.NORTH); add(new JScrollPane(table), BorderLayout.CENTER); add(footer, BorderLayout.SOUTH);
        }

        protected abstract List<Object[]> buildRows();

        protected void addToolbar(JComponent c) {
            if (toolbar.getParent() == null) header.add(toolbar, BorderLayout.CENTER);
            toolbar.add(c);
        }
        protected void enableSearch() {
            search = new JTextField(18);
            search.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { refresh(); }
                public void removeUpdate(DocumentEvent e) { refresh(); }
                public void changedUpdate(DocumentEvent e) { refresh(); }
            });
            JLabel l = new JLabel("Search:"); l.setFont(l.getFont().deriveFont(Font.BOLD));
            addToolbar(l); addToolbar(search);
        }
        protected void addButton(String text, ActionListener a) {
            RoundButton b = new RoundButton(text, 180, 40); b.addActionListener(a); actions.add(b);
        }

        protected String selectedKey() {
            int i = table.getSelectedRow();
            return i < 0 ? null : String.valueOf(table.getValueAt(i, 0));
        }
        protected void msg(String s) { JOptionPane.showMessageDialog(this, s); }

        @Override public void refresh() {
            String q = search == null ? "" : search.getText().trim().toLowerCase();
            model.setRowCount(0);
            for (Object[] row : buildRows()) {
                boolean hit = q.isEmpty();
                for (Object c : row) if (String.valueOf(c).toLowerCase().contains(q)) { hit = true; break; }
                if (hit) model.addRow(row);
            }
        }
    }

    static class ResidentsPage extends TablePage {
        public ResidentsPage(DormitoryService dorm, Runnable onChange) {
            super(dorm, onChange, "Residents", "ID", "Name", "Type", "Room No.", "Contact No.", "Payment Status");
            enableSearch();
            addButton("Add Resident", e -> addResident());
            addButton("Update Resident", e -> updateResident());
            addButton("Remove Resident", e -> removeResident());
        }

        @Override protected List<Object[]> buildRows() {
            List<Object[]> rows = new ArrayList<>();
            for (Resident r : dorm.getResidents())
                rows.add(new Object[]{r.getId(), r.getName(), DormitoryService.typeOf(r), DormitoryService.roomLabel(r), r.getContact(), dorm.getPaymentStatus(r)});
            return rows;
        }

        private Resident selected() {
            String id = selectedKey();
            if (id == null) { msg("Select a resident first."); return null; }
            return dorm.findResident(id);
        }
        private boolean askDetails(String title, JTextField name, JTextField contact, JCheckBox student) {
            Object[] form = {"Full name:", name, "Contact number:", contact, student};
            return JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
        }

        private void addResident() {
            JTextField name = new JTextField(), contact = new JTextField();
            JCheckBox student = new JCheckBox("Student", true);
            if (!askDetails("Add Resident", name, contact, student)) return;
            try { dorm.addResident(name.getText(), contact.getText(), student.isSelected()); onChange.run(); }
            catch (DormitoryException ex) { msg(ex.getMessage()); }
        }

        private void updateResident() {
            Resident r = selected(); if (r == null) return;
            JTextField name = new JTextField(r.getName()), contact = new JTextField(r.getContact());
            JCheckBox student = new JCheckBox("Student", r.isStudent());
            if (!askDetails("Update Resident " + r.getId(), name, contact, student)) return;
            try { dorm.updateResident(r, name.getText(), contact.getText(), student.isSelected()); onChange.run(); }
            catch (DormitoryException ex) { msg(ex.getMessage()); }
        }

        private void removeResident() {
            Resident r = selected(); if (r == null) return;
            if (JOptionPane.showConfirmDialog(this, "Remove " + r.getName() + "?", "Remove Resident",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) { dorm.removeResident(r); onChange.run(); }
        }
    }

    static class RoomsPage extends TablePage {
        public RoomsPage(DormitoryService dorm, Runnable onChange) {
            super(dorm, onChange, "Rooms", "Room No.", "Capacity (max 4)", "Occupants", "Vacant Beds", "Room Rate / Bed");
            enableSearch();
            addButton("Add Room", e -> addRoom());
            addButton("Update Room", e -> updateRoom());
            addButton("Remove Room", e -> removeRoom());
        }

        @Override protected List<Object[]> buildRows() {
            List<Object[]> rows = new ArrayList<>();
            for (Room m : dorm.getRooms())
                rows.add(new Object[]{m.getRoomNo(), m.getCapacity(), m.getOccupantCount(), m.getVacantBeds(), Theme.peso(m.getRate())});
            return rows;
        }

        private Room selected() {
            String no = selectedKey();
            if (no == null) { msg("Select a room first."); return null; }
            return dorm.findRoom(no);
        }

        private void addRoom() {
            JTextField no = new JTextField(), rate = new JTextField("1500");
            JComboBox<Integer> beds = new JComboBox<>(new Integer[]{2, 4});
            Object[] form = {"Room number:", no, "Beds (Double room = 2, Quadruple room = 4):", beds, "Rate per bed:", rate};
            if (JOptionPane.showConfirmDialog(this, form, "Add Room", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
            try {
                dorm.addRoom(no.getText(), (Integer) beds.getSelectedItem(), Double.parseDouble(rate.getText().replace(",", "").trim()));
                onChange.run();
            } catch (NumberFormatException ex) { msg("Enter a valid rate."); }
            catch (DormitoryException ex) { msg(ex.getMessage()); }
        }

        private void updateRoom() {
            Room m = selected(); if (m == null) return;
            JSpinner cap = new JSpinner(new SpinnerNumberModel(m.getCapacity(), 1, 4, 1));
            Object[] form = {"Capacity (1-4), currently " + m.getOccupantCount() + " occupied:", cap,
                    "(The room rate is fixed in the backend's Room class, so it cannot be edited here.)"};
            if (JOptionPane.showConfirmDialog(this, form, "Update Room " + m.getRoomNo(), JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
            try { dorm.updateRoom(m, (Integer) cap.getValue()); onChange.run(); }
            catch (DormitoryException ex) { msg(ex.getMessage()); }
        }

        private void removeRoom() {
            Room m = selected(); if (m == null) return;
            if (JOptionPane.showConfirmDialog(this, "Remove Room " + m.getRoomNo() + "?", "Remove Room",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try { dorm.removeRoom(m); onChange.run(); } catch (DormitoryException ex) { msg(ex.getMessage()); }
        }
    }

    static class PaymentsPage extends TablePage {
        public PaymentsPage(DormitoryService dorm, Runnable onChange) {
            super(dorm, onChange, "Payments", "Resident ID", "Name", "Rent Due", "Payment Status", "Amount Paid", "Date Paid", "Valid Until");
            enableSearch();
            addButton("Record Payment", e -> recordPayment());
            addButton("Mark as Paid", e -> markPaid());
            addButton("Mark as Unpaid", e -> markUnpaid());
            addButton("Payment History", e -> showHistory());
        }

        @Override protected List<Object[]> buildRows() {
            List<Object[]> rows = new ArrayList<>();
            for (Resident r : dorm.getResidents()) {
                Payment p = dorm.getLatestPayment(r);
                rows.add(new Object[]{r.getId(), r.getName(),
                        DormitoryService.hasRoom(r) ? Theme.peso(dorm.calculateRent(r)) : "-",
                        dorm.getPaymentStatus(r), p == null ? "-" : Theme.peso(p.getAmount()),
                        p == null ? "-" : p.getDatePaid().toString(), p == null ? "-" : p.getValidUntil().toString()});
            }
            return rows;
        }

        private Resident selected() {
            String id = selectedKey();
            if (id == null) { msg("Select a resident in the table first."); return null; }
            return dorm.findResident(id);
        }

        private void recordPayment() {
            Resident r = selected(); if (r == null) return;
            double rent = dorm.calculateRent(r);
            String note = !DormitoryService.hasRoom(r) ? "No room assigned - enter the amount manually."
                    : "Rent due: " + Theme.peso(rent) + (r.isStudent()
                        ? " (includes " + (int) Math.round(Room.STUDENT_DISCOUNT * 100) + "% student discount)" : "");
            JTextField amount = new JTextField(String.format("%.2f", rent));
            JSpinner months = new JSpinner(new SpinnerNumberModel(1, 1, 12, 1));
            Object[] form = {note, "Amount paid:", amount, "Months covered (validity period):", months};
            if (JOptionPane.showConfirmDialog(this, form, "Record Payment - " + r.getName(), JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
            try {
                dorm.recordPayment(r, Double.parseDouble(amount.getText().replace(",", "").trim()), (Integer) months.getValue());
                onChange.run();
            } catch (NumberFormatException ex) { msg("Enter a valid amount."); }
            catch (DormitoryException ex) { msg(ex.getMessage()); }
        }

        private void markPaid() {
            Resident r = selected(); if (r == null) return;
            if (!DormitoryService.hasRoom(r)) { msg(r.getName() + " has no room, so there is no rent to charge. Use Record Payment."); return; }
            try { dorm.recordPayment(r, dorm.calculateRent(r), 1); onChange.run(); }
            catch (DormitoryException ex) { msg(ex.getMessage()); }
        }

        private void markUnpaid() {
            Resident r = selected(); if (r == null) return;
            try { dorm.markUnpaid(r); onChange.run(); } catch (DormitoryException ex) { msg(ex.getMessage()); }
        }

        private void showHistory() {
            Resident r = selected(); if (r == null) return;
            List<Payment> history = dorm.getPaymentHistory(r);
            if (history.isEmpty()) { msg("No payments recorded for " + r.getName() + " yet."); return; }
            DefaultTableModel m = new DefaultTableModel(new String[]{"Payment ID", "Date Paid", "Amount", "Valid Until", "Status"}, 0) {
                @Override public boolean isCellEditable(int row, int col) { return false; }
            };
            for (Payment p : history)
                m.addRow(new Object[]{p.getPaymentId(), p.getDatePaid(), Theme.peso(p.getAmount()), p.getValidUntil(), DormitoryService.paymentState(p)});
            JTable t = new JTable(m); Theme.styleTable(t);
            JScrollPane sp = new JScrollPane(t); sp.setPreferredSize(new Dimension(560, 200));
            JOptionPane.showMessageDialog(this, sp, "Payment History - " + r.getName() + " (" + r.getId() + ")", JOptionPane.PLAIN_MESSAGE);
        }
    }

    static class OccupancyPage extends JPanel implements Refreshable {
        private final DormitoryService dorm;
        private final JPanel grid = new JPanel(new GridLayout(0, 4, 12, 12));
        private final JLabel summary = new JLabel();
        private final List<RoundButton> filterButtons = new ArrayList<>();
        private Predicate<Room> filter = m -> true;

        public OccupancyPage(DormitoryService dorm) {
            super(new BorderLayout(0, 10));
            this.dorm = dorm;
            setBackground(Theme.GRAY); setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
            grid.setOpaque(false);

            JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 6)); legend.setOpaque(false);
            for (OccupancyStatus s : OccupancyStatus.values())
                legend.add(new JLabel(s.getLabel(), new Dot(s.getColor(), "", 16), SwingConstants.LEFT));

            JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4)); filters.setOpaque(false);
            addFilter(filters, "All Rooms", m -> true);
            addFilter(filters, "Vacant (Free Bed)", Room::isVacant);
            addFilter(filters, "Empty Rooms", m -> m.getOccupantCount() == 0);
            addFilter(filters, "Occupied", Room::isOccupied);
            filterButtons.get(0).setActive(true);
            summary.setFont(summary.getFont().deriveFont(Font.BOLD, 14f));

            JPanel top = new JPanel(); top.setOpaque(false); top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            JLabel title = Theme.title("Occupancy");
            for (JComponent c : new JComponent[]{title, legend, filters, summary}) { c.setAlignmentX(Component.LEFT_ALIGNMENT); top.add(c); }

            JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false);
            wrap.add(grid, BorderLayout.NORTH);
            JScrollPane sp = new JScrollPane(wrap);
            sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            sp.setBorder(null); sp.getViewport().setBackground(Theme.GRAY); sp.getVerticalScrollBar().setUnitIncrement(16);
            add(top, BorderLayout.NORTH); add(sp, BorderLayout.CENTER);
        }

        private void addFilter(JPanel panel, String text, Predicate<Room> p) {
            RoundButton b = new RoundButton(text, 160, 36);
            b.addActionListener(e -> { filter = p; filterButtons.forEach(o -> o.setActive(o == b)); refresh(); });
            filterButtons.add(b); panel.add(b);
        }

        @Override public void refresh() {
            grid.removeAll();
            int vacant = 0, occupied = 0, freeBeds = 0;
            for (Room m : dorm.getRooms()) {
                if (m.getOccupantCount() == 0) vacant++; else occupied++;
                freeBeds += m.getVacantBeds();
                if (!filter.test(m)) continue;
                OccupancyStatus st = OccupancyStatus.of(m);
                int free = m.getVacantBeds();
                String text = st == OccupancyStatus.FULL ? "Full" : st == OccupancyStatus.EMPTY ? "No residents"
                        : free + " slot" + (free > 1 ? "s" : "") + " free";
                JLabel title = new JLabel("Room " + m.getRoomNo(),
                        new Dot(st.getColor(), st == OccupancyStatus.AVAILABLE ? "" + free : "", 30), SwingConstants.LEFT);
                title.setFont(new Font("SansSerif", Font.BOLD, 17)); title.setIconTextGap(12);
                JLabel info = new JLabel(text + "  |  " + m.getOccupantCount() + "/" + m.getCapacity());
                info.setForeground(Color.DARK_GRAY);
                JPanel card = new JPanel(new BorderLayout(0, 6));
                card.setBackground(Color.WHITE);
                card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Color.GRAY),
                        BorderFactory.createEmptyBorder(12, 12, 12, 12)));
                card.add(title, BorderLayout.NORTH); card.add(info, BorderLayout.CENTER);
                grid.add(card);
            }
            summary.setText("Total rooms: " + dorm.getRooms().size() + "   |   Vacant (empty): " + vacant
                    + "   |   Occupied: " + occupied + "   |   Free beds: " + freeBeds);
            grid.revalidate(); grid.repaint();
        }
    }

    static class AssignPage extends TablePage {

        private interface Operation { String run() throws DormitoryException; }

        private final JTextField resField = new JTextField(14), roomField = new JTextField(8);
        private final JLabel status = new JLabel("Ready", SwingConstants.CENTER);

        public AssignPage(DormitoryService dorm, Runnable onChange) {
            super(dorm, onChange, "Room Assignments, Transfer & Check-Out", "Resident ID", "Name", "Type", "Current Room");
            Font bold = new Font("SansSerif", Font.BOLD, 14);
            resField.setFont(bold); roomField.setFont(bold);
            JLabel l1 = new JLabel("Resident ID/Name:"), l2 = new JLabel("Target Room No.:");
            l1.setFont(bold); l2.setFont(bold);
            addToolbar(l1); addToolbar(resField); addToolbar(l2); addToolbar(roomField);

            status.setOpaque(true); status.setBackground(Theme.DARK); status.setForeground(Color.WHITE);
            status.setFont(bold); status.setPreferredSize(new Dimension(10, 36));
            footer.add(status, BorderLayout.NORTH);

            addButton("Assign Room", e -> perform(() -> {
                Resident r = resident(); Room m = room(); dorm.assign(r, m);
                return r.getName() + " (" + r.getId() + ") assigned to Room " + m.getRoomNo() + "."; }));
            addButton("Transfer Room", e -> perform(() -> {
                Resident r = resident(); Room m = room(); Room old = dorm.transfer(r, m);
                return r.getName() + " (" + r.getId() + ") moved from Room " + old.getRoomNo() + " to Room " + m.getRoomNo() + "."; }));
            addButton("Check Out Resident", e -> perform(() -> {
                Resident r = resident(); Room old = dorm.checkOut(r);
                return r.getName() + " (" + r.getId() + ") checked out of Room " + old.getRoomNo() + "."; }));
            addButton("Clear", e -> { resField.setText(""); roomField.setText(""); table.clearSelection(); setStatus(true, "Ready"); });

            table.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) resField.setText(selectedKey());
            });
        }

        @Override protected List<Object[]> buildRows() {
            List<Object[]> rows = new ArrayList<>();
            for (Resident r : dorm.getResidents()) rows.add(new Object[]{r.getId(), r.getName(), DormitoryService.typeOf(r), DormitoryService.roomLabel(r)});
            return rows;
        }

        private Resident resident() throws DormitoryException {
            Resident r = dorm.findResident(resField.getText());
            if (r == null) throw new DormitoryException("Resident not found (enter an exact ID or a unique name).");
            return r;
        }
        private Room room() throws DormitoryException {
            Room m = dorm.findRoom(roomField.getText());
            if (m == null) throw new DormitoryException("Room \"" + roomField.getText().trim() + "\" does not exist.");
            return m;
        }

        private void perform(Operation op) {
            try { String m = op.run(); onChange.run(); setStatus(true, m); }
            catch (DormitoryException ex) { setStatus(false, ex.getMessage()); }
        }
        private void setStatus(boolean ok, String m) {
            status.setText(m); status.setBackground(ok ? Theme.DARK : new Color(0xB71C1C));
        }
    }

    // ===== Reusable components =====

    static class RoundButton extends JButton {
        private boolean active;

        public RoundButton(String text, int w, int h) {
            super(text);
            setFont(new Font("SansSerif", Font.BOLD, 15)); setForeground(Color.BLACK);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setMargin(new Insets(0, 4, 0, 4));
            setRolloverEnabled(true); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Dimension d = new Dimension(w, h); setPreferredSize(d); setMaximumSize(d);
        }
        public void setActive(boolean a) { active = a; setForeground(a ? Color.WHITE : Color.BLACK); repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(active ? Theme.DARK : getModel().isRollover() ? Theme.GREEN.brighter() : Theme.GREEN);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(g0);
        }
    }

    static class Dot implements Icon {
        private final Color color; private final String text; private final int size;
        public Dot(Color color, String text, int size) { this.color = color; this.text = text; this.size = size; }
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
        @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color); g.fillOval(x, y, size, size);
            if (!text.isEmpty()) {
                g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, size * 5 / 9));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(text, x + (size - fm.stringWidth(text)) / 2, y + (size + fm.getAscent() - fm.getDescent()) / 2);
            }
            g.dispose();
        }
    }

    static class Torch extends JComponent {
        public Torch() { setPreferredSize(new Dimension(84, 84)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2;
            g.setColor(new Color(0x22B422));
            g.fillPolygon(new int[]{cx, w - 2, cx, 2}, new int[]{2, cy, h - 2, cy}, 4);
            g.setColor(Color.WHITE);
            g.fillPolygon(new int[]{cx, w - 14, cx, 14}, new int[]{14, cy, h - 14, cy}, 4);
            g.setColor(new Color(0x8B4513)); g.fillRoundRect(cx - 4, cy - 2, 8, 28, 4, 4);
            g.setColor(new Color(0xFF7A00)); g.fillOval(cx - 10, cy - 24, 20, 28);
            g.setColor(new Color(0xFFD23F)); g.fillOval(cx - 5, cy - 13, 10, 15);
            g.dispose();
        }
    }

    // ===== Colors and helpers =====

    static final class Theme {
        private Theme() {}
        public static final Color GREEN = new Color(0x1DB31D), DARK = new Color(0x0B5D3B), LIGHT = new Color(0xB3EBB8),
                GRAY = new Color(0xE2E2E2), HEADER = new Color(0xDEDEDE);

        public static String peso(double v) { return String.format("\u20B1%,.2f", v); }

        public static JLabel title(String s) {
            JLabel l = new JLabel(s); l.setFont(new Font("SansSerif", Font.BOLD, 22)); return l;
        }

        private static final DefaultTableCellRenderer CELL = new DefaultTableCellRenderer() {
            { setHorizontalAlignment(CENTER); }
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, f, r, c);
                Color fg = Color.BLACK; boolean bold = true;
                switch (String.valueOf(v)) {
                    case "Paid": fg = new Color(0x1B8A1B); break;
                    case "Unpaid": case "Voided": fg = new Color(0xD32F2F); break;
                    case "Valid": fg = new Color(0x1B8A1B); break;
                    case "Expired": fg = Color.GRAY; break;
                    case "Student": fg = new Color(0x1565C0); break;
                    case "Non-Student": fg = new Color(0xE67E00); break;
                    default: bold = false;
                }
                setForeground(fg);
                setFont(t.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN));
                setBackground(sel ? t.getSelectionBackground() : r % 2 == 0 ? Color.WHITE : new Color(0xF4F4F4));
                return this;
            }
        };

        public static void styleTable(JTable t) {
            t.setRowHeight(30); t.setFont(new Font("SansSerif", Font.PLAIN, 14));
            t.setSelectionBackground(LIGHT); t.setGridColor(new Color(0xCCCCCC));
            t.setDefaultRenderer(Object.class, CELL);
            t.getTableHeader().setReorderingAllowed(false);
            t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
                { setHorizontalAlignment(CENTER); setOpaque(true); }
                @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                    super.getTableCellRendererComponent(tb, v, s, f, r, c);
                    setBackground(DARK); setForeground(Color.WHITE);
                    setFont(tb.getFont().deriveFont(Font.BOLD, 14f));
                    setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));
                    return this;
                }
            });
        }
    }

    interface Refreshable { void refresh(); }

    enum OccupancyStatus {
        FULL(new Color(0xE02020), "Full"),
        AVAILABLE(new Color(0xFF9800), "Has free bed space (number = free slots)"),
        EMPTY(new Color(0x2ECC40), "No residents");

        private final Color color;
        private final String label;
        OccupancyStatus(Color color, String label) { this.color = color; this.label = label; }
        public Color getColor() { return color; }
        public String getLabel() { return label; }
        public static OccupancyStatus of(Room m) {
            return m.getOccupantCount() == 0 ? EMPTY : m.hasVacancy() ? AVAILABLE : FULL;
        }
    }
}
