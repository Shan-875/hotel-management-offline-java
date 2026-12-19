package com.hotel.offline;

import com.hotel.common.DataStore;
import com.hotel.common.JsonUtil;
import com.hotel.common.Models.*;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;

/**
 * Offline Mode: Pure Java 8 Swing Desktop Application for Manual Entry.
 * Works 100% offline with local JSON persistence (offline-data/) and supports
 * two-way sync with the Online Java REST Backend Server.
 */
public class HotelOfflineApp extends JFrame {

    // Shared Hospitality Palette
    private static final Color FOREST = new Color(15, 36, 18);
    private static final Color FOREST_LIGHT = new Color(28, 61, 32);
    private static final Color CREAM = new Color(250, 247, 242);
    private static final Color CARD = Color.WHITE;
    private static final Color GOLD = new Color(185, 142, 59);
    private static final Color GOLD_SOFT = new Color(245, 236, 218);
    private static final Color BORDER = new Color(224, 218, 206);
    private static final Color TEXT = new Color(28, 36, 29);
    private static final Color MUTED = new Color(102, 112, 103);
    private static final Color AVAIL_BG = new Color(231, 246, 236);
    private static final Color AVAIL_FG = new Color(20, 108, 56);
    private static final Color OCC_BG = new Color(230, 239, 255);
    private static final Color OCC_FG = new Color(29, 78, 216);
    private static final Color MNT_BG = new Color(252, 232, 232);
    private static final Color MNT_FG = new Color(180, 35, 24);
    private static final Color GREEN_BTN = new Color(21, 128, 61);
    private static final Color RED_BTN = new Color(180, 35, 24);

    private static final Font SERIF_TITLE = new Font("Georgia", Font.BOLD, 22);
    private static final Font SERIF_SUB = new Font("Georgia", Font.BOLD, 16);
    private static final Font UI_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font UI_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font UI_SMALL = new Font("Segoe UI", Font.PLAIN, 11);

    private final DataStore store;
    private User currentUser;
    private JLabel headerSyncBadge;
    private JTabbedPane tabs;

    // Dashboard components
    private JPanel kpiPanel;
    private JPanel roomBoardPanel;

    // Bookings components
    private DefaultTableModel bookingsModel;
    private JTable bookingsTable;
    private JTextField bkSearchField;
    private JComboBox<String> bkStatusFilter;

    // Guests components
    private DefaultTableModel guestsModel;
    private JTable guestsTable;
    private JTextField guestSearchField;

    // Check-In / Check-Out components
    private DefaultTableModel arrivalsModel;
    private JTable arrivalsTable;
    private DefaultTableModel inHouseModel;
    private JTable inHouseTable;

    // Rooms components
    private DefaultTableModel roomsModel;
    private JTable roomsTable;

    // Sync components
    private JTextField syncUrlField;
    private JTextField syncEmailField;
    private JPasswordField syncPassField;
    private JLabel syncStatusLabel;
    private JTextArea syncLogArea;

    public HotelOfflineApp(Path dataDir) {
        this.store = new DataStore(dataDir, true);
        setTitle("GrandStay HMS — Offline Java Manual Entry");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1220, 780);
        setMinimumSize(new Dimension(1020, 660));
        setLocationRelativeTo(null);
        getContentPane().setBackground(CREAM);

        if (!showLoginDialog()) {
            System.exit(0);
        }

        buildMainUI();
        refreshAll();
    }

    private boolean showLoginDialog() {
        JDialog dlg = new JDialog(this, "GrandStay HMS — Offline Login", true);
        dlg.setSize(460, 390);
        dlg.setLocationRelativeTo(null);
        dlg.setResizable(false);
        dlg.getContentPane().setBackground(CREAM);
        dlg.setLayout(new BorderLayout());

        JPanel banner = new JPanel();
        banner.setBackground(FOREST);
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        banner.setBorder(new EmptyBorder(20, 26, 18, 26));
        JLabel title = new JLabel("GrandStay HMS");
        title.setFont(new Font("Georgia", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Offline Mode · Java Manual Entry Desktop App");
        sub.setFont(UI_SMALL);
        sub.setForeground(new Color(217, 191, 131));
        banner.add(title);
        banner.add(Box.createVerticalStrut(4));
        banner.add(sub);
        dlg.add(banner, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CREAM);
        form.setBorder(new EmptyBorder(22, 26, 12, 26));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 0, 5, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.gridx = 0;

        JTextField emailField = new JTextField("admin@grandstay.com");
        emailField.setFont(UI_FONT);
        emailField.setPreferredSize(new Dimension(200, 34));
        JPasswordField passField = new JPasswordField("Admin@123");
        passField.setFont(UI_FONT);
        passField.setPreferredSize(new Dimension(200, 34));
        JLabel errLabel = new JLabel(" ");
        errLabel.setForeground(RED_BTN);
        errLabel.setFont(UI_SMALL);

        gbc.gridy = 0; form.add(labelBold("Email Address"), gbc);
        gbc.gridy = 1; form.add(emailField, gbc);
        gbc.gridy = 2; form.add(labelBold("Password"), gbc);
        gbc.gridy = 3; form.add(passField, gbc);
        gbc.gridy = 4; form.add(errLabel, gbc);

        JLabel demoHint = new JLabel("<html><font color='#667067'>Works 100% offline. Demo: <b>admin@grandstay.com</b> / <b>Admin@123</b></font></html>");
        demoHint.setFont(UI_SMALL);
        gbc.gridy = 5; form.add(demoHint, gbc);
        dlg.add(form, BorderLayout.CENTER);

        final boolean[] ok = { false };
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        btns.setBackground(CREAM);
        btns.setBorder(new EmptyBorder(0, 18, 10, 18));
        JButton exitBtn = makeButton("Exit", new Color(235, 231, 222), TEXT);
        JButton loginBtn = makeButton("Sign In Offline", FOREST, Color.WHITE);
        exitBtn.addActionListener(e -> dlg.dispose());
        ActionListenerStub performLogin = () -> {
            User u = store.authenticate(emailField.getText(), new String(passField.getPassword()));
            if (u == null) {
                errLabel.setText("Invalid email or password.");
            } else {
                currentUser = u;
                ok[0] = true;
                dlg.dispose();
            }
        };
        loginBtn.addActionListener(e -> performLogin.run());
        passField.addActionListener(e -> performLogin.run());
        btns.add(exitBtn);
        btns.add(loginBtn);
        dlg.add(btns, BorderLayout.SOUTH);

        dlg.setVisible(true);
        return ok[0];
    }

    @FunctionalInterface
    private interface ActionListenerStub { void run(); }

    private void buildMainUI() {
        setLayout(new BorderLayout());

        // Top Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(FOREST);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("GrandStay HMS  ·  Offline Manual Entry");
        title.setFont(SERIF_TITLE);
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Local Java Desktop Store: " + store.getDataDir().toString());
        subtitle.setFont(UI_SMALL);
        subtitle.setForeground(new Color(200, 214, 198));
        left.add(title);
        left.add(subtitle);
        header.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);
        headerSyncBadge = new JLabel("  OFFLINE MODE · 0 pending  ");
        headerSyncBadge.setOpaque(true);
        headerSyncBadge.setBackground(GOLD);
        headerSyncBadge.setForeground(FOREST);
        headerSyncBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        headerSyncBadge.setBorder(new EmptyBorder(6, 10, 6, 10));

        JLabel userLbl = new JLabel(currentUser.name + " (" + currentUser.role + ")");
        userLbl.setForeground(new Color(235, 240, 232));
        userLbl.setFont(UI_FONT);

        JButton refreshBtn = makeButton("Refresh", FOREST_LIGHT, Color.WHITE);
        refreshBtn.addActionListener(e -> refreshAll());

        right.add(headerSyncBadge);
        right.add(userLbl);
        right.add(refreshBtn);
        header.add(right, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Tabs
        tabs = new JTabbedPane();
        tabs.setFont(UI_BOLD);
        tabs.setBackground(CREAM);
        tabs.setBorder(new EmptyBorder(10, 12, 12, 12));

        tabs.addTab("  Dashboard & Rooms  ", buildDashboardTab());
        tabs.addTab("  Room Bookings  ", buildBookingsTab());
        tabs.addTab("  Check-In / Check-Out  ", buildFrontDeskTab());
        tabs.addTab("  Guests  ", buildGuestsTab());
        tabs.addTab("  Rooms Master  ", buildRoomsTab());
        tabs.addTab("  Sync & CSV Export  ", buildSyncTab());

        add(tabs, BorderLayout.CENTER);
    }

    // ==================== TAB 1: DASHBOARD ====================
    private JPanel buildDashboardTab() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(12, 12, 12, 12));

        kpiPanel = new JPanel(new GridLayout(1, 6, 10, 10));
        kpiPanel.setOpaque(false);
        p.add(kpiPanel, BorderLayout.NORTH);

        JPanel boardCard = createCardPanel();
        boardCard.setLayout(new BorderLayout(10, 10));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel lbl = new JLabel("Live Room Status Board (Offline Local View)");
        lbl.setFont(SERIF_SUB);
        lbl.setForeground(FOREST);
        top.add(lbl, BorderLayout.WEST);

        JPanel quick = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quick.setOpaque(false);
        JButton walkIn = makeButton("+ Walk-In Check-In", GOLD, FOREST);
        walkIn.addActionListener(e -> openWalkInDialog());
        JButton newBk = makeButton("+ Manual Booking", FOREST, Color.WHITE);
        newBk.addActionListener(e -> openBookingDialog(null));
        quick.add(walkIn);
        quick.add(newBk);
        top.add(quick, BorderLayout.EAST);
        boardCard.add(top, BorderLayout.NORTH);

        roomBoardPanel = new JPanel(new GridLayout(0, 4, 10, 10));
        roomBoardPanel.setBackground(CARD);
        JScrollPane sp = new JScrollPane(roomBoardPanel);
        sp.setBorder(BorderFactory.createEmptyBorder());
        boardCard.add(sp, BorderLayout.CENTER);

        p.add(boardCard, BorderLayout.CENTER);
        return p;
    }

    private void refreshDashboard() {
        Map<String, Object> d = store.getDashboardSummary();
        kpiPanel.removeAll();
        kpiPanel.add(makeKpiCard("Total Rooms", String.valueOf(d.get("totalRooms")), FOREST));
        kpiPanel.add(makeKpiCard("Available", String.valueOf(d.get("availableRooms")), AVAIL_FG));
        kpiPanel.add(makeKpiCard("Occupied", String.valueOf(d.get("occupiedRooms")), OCC_FG));
        kpiPanel.add(makeKpiCard("Occupancy %", d.get("occupancyPct") + "%", GOLD));
        kpiPanel.add(makeKpiCard("Check-Ins Today", String.valueOf(d.get("checkInsToday")), FOREST));
        kpiPanel.add(makeKpiCard("Balance Due", "₹" + formatMoney(d.get("balanceDueNow")), RED_BTN));
        kpiPanel.revalidate();
        kpiPanel.repaint();

        int pending = store.getPendingSyncCount();
        headerSyncBadge.setText("  OFFLINE MODE · " + pending + " pending sync  ");

        roomBoardPanel.removeAll();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rms = (List<Map<String, Object>>) d.get("rooms");
        for (Map<String, Object> r : rms) {
            String status = String.valueOf(r.get("status"));
            Color bg = "AVAILABLE".equals(status) ? AVAIL_BG : ("OCCUPIED".equals(status) ? OCC_BG : MNT_BG);
            Color fg = "AVAILABLE".equals(status) ? AVAIL_FG : ("OCCUPIED".equals(status) ? OCC_FG : MNT_FG);

            JPanel tile = new JPanel();
            tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
            tile.setBackground(bg);
            tile.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(fg.brighter(), 1, true),
                new EmptyBorder(10, 12, 10, 12)
            ));

            JLabel num = new JLabel("Room " + r.get("number") + "  [" + status + "]");
            num.setFont(UI_BOLD);
            num.setForeground(fg);
            JLabel meta = new JLabel(r.get("type") + " · Floor " + r.get("floor") + " · ₹" + formatMoney(r.get("pricePerNight")) + "/N");
            meta.setFont(UI_SMALL);
            meta.setForeground(TEXT);
            tile.add(num);
            tile.add(Box.createVerticalStrut(3));
            tile.add(meta);

            Object cbObj = r.get("currentBooking");
            if (cbObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> cb = (Map<String, Object>) cbObj;
                JLabel guest = new JLabel("Guest: " + cb.get("guestName"));
                guest.setFont(new Font("Segoe UI", Font.BOLD, 11));
                guest.setForeground(FOREST);
                tile.add(Box.createVerticalStrut(4));
                tile.add(guest);
            }
            roomBoardPanel.add(tile);
        }
        roomBoardPanel.revalidate();
        roomBoardPanel.repaint();
    }

    // ==================== TAB 2: ROOM BOOKINGS ====================
    private JPanel buildBookingsTab() {
        JPanel p = createCardPanel();
        p.setLayout(new BorderLayout(10, 10));
        p.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        bkSearchField = new JTextField(18);
        bkSearchField.setFont(UI_FONT);
        bkStatusFilter = new JComboBox<String>(new String[]{"ALL", "CONFIRMED", "CHECKED_IN", "CHECKED_OUT", "CANCELLED"});
        bkStatusFilter.setFont(UI_FONT);
        JButton searchBtn = makeButton("Filter", FOREST_LIGHT, Color.WHITE);
        searchBtn.addActionListener(e -> refreshBookings());
        bkSearchField.addActionListener(e -> refreshBookings());
        bkStatusFilter.addActionListener(e -> refreshBookings());
        left.add(labelBold("Search:"));
        left.add(bkSearchField);
        left.add(labelBold("Status:"));
        left.add(bkStatusFilter);
        left.add(searchBtn);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton addBtn = makeButton("+ New Manual Booking", FOREST, Color.WHITE);
        JButton editBtn = makeButton("Edit", new Color(235, 231, 222), TEXT);
        JButton cancelBtn = makeButton("Cancel Booking", RED_BTN, Color.WHITE);
        addBtn.addActionListener(e -> openBookingDialog(null));
        editBtn.addActionListener(e -> {
            String id = selectedId(bookingsTable);
            if (id != null) openBookingDialog(store.findBookingById(id));
        });
        cancelBtn.addActionListener(e -> {
            String id = selectedId(bookingsTable);
            if (id == null) return;
            String reason = JOptionPane.showInputDialog(this, "Cancel reason for " + id + " (optional):");
            if (reason == null) return;
            try {
                store.cancelBooking(id, reason);
                refreshAll();
                showInfo("Booking " + id + " cancelled locally.");
            } catch (Exception ex) { showError(ex.getMessage()); }
        });
        right.add(addBtn);
        right.add(editBtn);
        right.add(cancelBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        p.add(toolbar, BorderLayout.NORTH);

        bookingsModel = new DefaultTableModel(
            new String[]{"Booking ID", "GRC", "Guest", "Room", "Check-In", "Check-Out", "Nights", "Source", "Total (₹)", "Paid (₹)", "Due (₹)", "Status", "Sync"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        bookingsTable = styledTable(bookingsModel);
        p.add(new JScrollPane(bookingsTable), BorderLayout.CENTER);
        return p;
    }

    private void refreshBookings() {
        bookingsModel.setRowCount(0);
        String sf = String.valueOf(bkStatusFilter.getSelectedItem());
        List<Map<String, Object>> list = store.listBookings(sf, bkSearchField.getText());
        for (Map<String, Object> b : list) {
            boolean dirty = Boolean.TRUE.equals(b.get("dirty"));
            bookingsModel.addRow(new Object[]{
                b.get("id"), b.get("grcNumber"), b.get("guestName"), "Room " + b.get("roomNumber"),
                b.get("checkInDate"), b.get("checkOutDate"), b.get("nights"), b.get("source"),
                formatMoney(b.get("totalAmount")), formatMoney(b.get("amountPaid")), formatMoney(b.get("balanceDue")),
                b.get("status"), dirty ? "Pending" : "Synced"
            });
        }
    }

    private void openBookingDialog(Booking existing) {
        JDialog dlg = new JDialog(this, existing == null ? "New Manual Booking Entry" : "Edit Booking " + existing.id, true);
        dlg.setSize(520, 560);
        dlg.setLocationRelativeTo(this);
        dlg.getContentPane().setBackground(CREAM);
        dlg.setLayout(new BorderLayout());

        List<Map<String, Object>> allGuests = store.listGuests("", "ALL", "ALL");
        if (allGuests.isEmpty()) {
            showError("Please add a guest first in the Guests tab.");
            return;
        }
        JComboBox<ComboItem> guestBox = new JComboBox<ComboItem>();
        for (Map<String, Object> g : allGuests) {
            ComboItem ci = new ComboItem(String.valueOf(g.get("id")), g.get("fullName") + " (" + g.get("phone") + ")");
            guestBox.addItem(ci);
            if (existing != null && existing.guestId.equals(ci.id)) guestBox.setSelectedItem(ci);
        }
        if (existing != null) guestBox.setEnabled(false);

        JTextField inDateField = new JTextField(existing != null ? existing.checkInDate : LocalDate.now().toString());
        JTextField outDateField = new JTextField(existing != null ? existing.checkOutDate : LocalDate.now().plusDays(1).toString());
        JComboBox<ComboItem> roomBox = new JComboBox<ComboItem>();
        List<Map<String, Object>> allRooms = store.listRooms();
        for (Map<String, Object> r : allRooms) {
            ComboItem ci = new ComboItem(String.valueOf(r.get("id")),
                "Room " + r.get("number") + " — " + r.get("type") + " (₹" + formatMoney(r.get("pricePerNight")) + "/N)",
                JsonUtil.asDouble(r, "pricePerNight", 2500));
            roomBox.addItem(ci);
            if (existing != null && existing.roomId.equals(ci.id)) roomBox.setSelectedItem(ci);
        }

        JTextField rateField = new JTextField(existing != null ? String.valueOf(existing.ratePerNight) : String.valueOf(((ComboItem) roomBox.getSelectedItem()).num));
        JTextField gstField = new JTextField(existing != null ? String.valueOf(existing.gstPercent) : "12");
        JTextField adultsField = new JTextField(String.valueOf(existing != null ? existing.adults : 2));
        JComboBox<String> mealBox = new JComboBox<String>(new String[]{"CP", "EP", "MAP", "AP"});
        if (existing != null) mealBox.setSelectedItem(existing.mealPlan);
        JComboBox<String> sourceBox = new JComboBox<String>(new String[]{"Offline Manual", "Walk-in", "Phone", "Online", "Email"});
        if (existing != null) sourceBox.setSelectedItem(existing.source);
        JTextField advField = new JTextField("0");
        JComboBox<String> advMethod = new JComboBox<String>(new String[]{"Cash", "UPI", "Card", "Bank Transfer"});
        JTextField notesField = new JTextField(existing != null ? existing.notes : "");

        roomBox.addActionListener(e -> {
            ComboItem sel = (ComboItem) roomBox.getSelectedItem();
            if (sel != null) rateField.setText(String.valueOf(sel.num));
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBackground(CREAM);
        form.setBorder(new EmptyBorder(16, 20, 10, 20));
        form.add(labelBold("Guest *")); form.add(guestBox);
        form.add(labelBold("Check-In (YYYY-MM-DD) *")); form.add(inDateField);
        form.add(labelBold("Check-Out (YYYY-MM-DD) *")); form.add(outDateField);
        form.add(labelBold("Room *")); form.add(roomBox);
        form.add(labelBold("Rate / Night (₹) *")); form.add(rateField);
        form.add(labelBold("GST %")); form.add(gstField);
        form.add(labelBold("Adults")); form.add(adultsField);
        form.add(labelBold("Meal Plan")); form.add(mealBox);
        form.add(labelBold("Source")); form.add(sourceBox);
        if (existing == null) {
            form.add(labelBold("Advance Paid (₹)")); form.add(advField);
            form.add(labelBold("Advance Mode")); form.add(advMethod);
        }
        form.add(labelBold("Notes")); form.add(notesField);
        dlg.add(form, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        btns.setBackground(CREAM);
        JButton cancel = makeButton("Cancel", new Color(235, 231, 222), TEXT);
        JButton save = makeButton(existing == null ? "Save Manual Booking" : "Update Booking", FOREST, Color.WHITE);
        cancel.addActionListener(e -> dlg.dispose());
        save.addActionListener(e -> {
            try {
                Booking b = new Booking();
                b.guestId = ((ComboItem) guestBox.getSelectedItem()).id;
                b.roomId = ((ComboItem) roomBox.getSelectedItem()).id;
                b.checkInDate = inDateField.getText().trim();
                b.checkOutDate = outDateField.getText().trim();
                b.ratePerNight = Double.parseDouble(rateField.getText().trim());
                b.gstPercent = Double.parseDouble(gstField.getText().trim());
                b.adults = Integer.parseInt(adultsField.getText().trim());
                b.mealPlan = String.valueOf(mealBox.getSelectedItem());
                b.source = String.valueOf(sourceBox.getSelectedItem());
                b.notes = notesField.getText().trim();
                if (existing == null) {
                    double adv = Double.parseDouble(advField.getText().trim());
                    store.createBooking(b, adv, String.valueOf(advMethod.getSelectedItem()));
                    showInfo("Offline manual booking saved! Marked for sync.");
                } else {
                    store.updateBooking(existing.id, b);
                    showInfo("Booking updated locally.");
                }
                dlg.dispose();
                refreshAll();
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);
        dlg.add(btns, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    // ==================== TAB 3: CHECK-IN / CHECK-OUT ====================
    private JPanel buildFrontDeskTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topBar.setOpaque(false);
        JButton walkIn = makeButton("+ Walk-In Manual Check-In", GOLD, FOREST);
        walkIn.addActionListener(e -> openWalkInDialog());
        topBar.add(walkIn);
        p.add(topBar, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.48);
        split.setBorder(null);

        // Arrivals
        JPanel arrCard = createCardPanel();
        arrCard.setLayout(new BorderLayout(8, 8));
        JPanel arrHead = new JPanel(new BorderLayout());
        arrHead.setOpaque(false);
        JLabel arrTitle = new JLabel("Pending Check-Ins (Confirmed Bookings)");
        arrTitle.setFont(SERIF_SUB);
        arrTitle.setForeground(FOREST);
        JButton checkInBtn = makeButton("Check In Selected", GREEN_BTN, Color.WHITE);
        checkInBtn.addActionListener(e -> {
            String id = selectedId(arrivalsTable);
            if (id != null) openCheckInDialog(id);
        });
        arrHead.add(arrTitle, BorderLayout.WEST);
        arrHead.add(checkInBtn, BorderLayout.EAST);
        arrCard.add(arrHead, BorderLayout.NORTH);

        arrivalsModel = new DefaultTableModel(
            new String[]{"Booking ID", "Guest", "Phone", "Room", "Check-In", "Check-Out", "Total (₹)", "Due (₹)"}, 0
        ) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        arrivalsTable = styledTable(arrivalsModel);
        arrCard.add(new JScrollPane(arrivalsTable), BorderLayout.CENTER);

        // In-House
        JPanel inCard = createCardPanel();
        inCard.setLayout(new BorderLayout(8, 8));
        JPanel inHead = new JPanel(new BorderLayout());
        inHead.setOpaque(false);
        JLabel inTitle = new JLabel("In-House Guests (Active Stays)");
        inTitle.setFont(SERIF_SUB);
        inTitle.setForeground(FOREST);
        JButton checkOutBtn = makeButton("Check Out & Print Receipt", GOLD, FOREST);
        checkOutBtn.addActionListener(e -> {
            String id = selectedId(inHouseTable);
            if (id != null) openCheckOutDialog(id);
        });
        inHead.add(inTitle, BorderLayout.WEST);
        inHead.add(checkOutBtn, BorderLayout.EAST);
        inCard.add(inHead, BorderLayout.NORTH);

        inHouseModel = new DefaultTableModel(
            new String[]{"Booking ID", "GRC", "Guest", "Room", "Check-In", "Check-Out", "Total (₹)", "Paid (₹)", "Balance Due (₹)"}, 0
        ) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        inHouseTable = styledTable(inHouseModel);
        inCard.add(new JScrollPane(inHouseTable), BorderLayout.CENTER);

        split.setTopComponent(arrCard);
        split.setBottomComponent(inCard);
        p.add(split, BorderLayout.CENTER);
        return p;
    }

    private void refreshFrontDesk() {
        arrivalsModel.setRowCount(0);
        for (Map<String, Object> b : store.listBookings("CONFIRMED", "")) {
            arrivalsModel.addRow(new Object[]{
                b.get("id"), b.get("guestName"), b.get("guestPhone"), "Room " + b.get("roomNumber"),
                b.get("checkInDate"), b.get("checkOutDate"), formatMoney(b.get("totalAmount")), formatMoney(b.get("balanceDue"))
            });
        }
        inHouseModel.setRowCount(0);
        for (Map<String, Object> b : store.listBookings("CHECKED_IN", "")) {
            inHouseModel.addRow(new Object[]{
                b.get("id"), b.get("grcNumber"), b.get("guestName"), "Room " + b.get("roomNumber"),
                b.get("checkInDate"), b.get("checkOutDate"), formatMoney(b.get("totalAmount")),
                formatMoney(b.get("amountPaid")), formatMoney(b.get("balanceDue"))
            });
        }
    }

    private void openCheckInDialog(String bookingId) {
        Booking b = store.findBookingById(bookingId);
        if (b == null) return;
        Guest g = store.findGuestById(b.guestId);
        JTextField idType = new JTextField(g != null && !g.idProofType.isEmpty() ? g.idProofType : "Aadhaar");
        JTextField idNum = new JTextField(g != null ? g.idProofNumber : "");
        JTextField payAmt = new JTextField("0");
        JComboBox<String> method = new JComboBox<String>(new String[]{"Cash", "UPI", "Card", "Bank Transfer"});
        JTextField notes = new JTextField("Offline desk check-in");

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.add(labelBold("Booking / Guest")); form.add(new JLabel(b.id + " · " + b.guestName + " (Room " + b.roomNumber + ")"));
        form.add(labelBold("ID Proof Type")); form.add(idType);
        form.add(labelBold("ID Proof Number")); form.add(idNum);
        form.add(labelBold("Check-In Payment (₹)")); form.add(payAmt);
        form.add(labelBold("Payment Method")); form.add(method);
        form.add(labelBold("Notes")); form.add(notes);

        int res = JOptionPane.showConfirmDialog(this, form, "Confirm Manual Check-In", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        try {
            Booking updated = store.checkIn(b.id, b.roomId, idType.getText().trim(), idNum.getText().trim(),
                Double.parseDouble(payAmt.getText().trim()), String.valueOf(method.getSelectedItem()), notes.getText().trim());
            refreshAll();
            showInfo("Checked in successfully!\nGRC Generated: " + updated.grcNumber + "\nRoom " + updated.roomNumber + " is now OCCUPIED.");
        } catch (Exception ex) { showError(ex.getMessage()); }
    }

    private void openWalkInDialog() {
        List<Map<String, Object>> avail = store.getAvailableRooms(LocalDate.now().toString(), LocalDate.now().plusDays(1).toString(), null, "ALL");
        if (avail.isEmpty()) {
            showError("No rooms available for walk-in check-in today.");
            return;
        }
        JTextField name = new JTextField();
        JTextField phone = new JTextField();
        JComboBox<String> idType = new JComboBox<String>(new String[]{"Aadhaar", "Passport", "Driving License", "Voter ID"});
        JTextField idNum = new JTextField();
        JComboBox<ComboItem> roomBox = new JComboBox<ComboItem>();
        for (Map<String, Object> r : avail) {
            roomBox.addItem(new ComboItem(String.valueOf(r.get("id")),
                "Room " + r.get("number") + " — " + r.get("type") + " (₹" + formatMoney(r.get("pricePerNight")) + "/N)",
                JsonUtil.asDouble(r, "pricePerNight", 2500)));
        }
        JTextField outDate = new JTextField(LocalDate.now().plusDays(1).toString());
        JTextField payAmt = new JTextField("0");
        JComboBox<String> method = new JComboBox<String>(new String[]{"Cash", "UPI", "Card", "Bank Transfer"});

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.add(labelBold("Guest Full Name *")); form.add(name);
        form.add(labelBold("Mobile Number *")); form.add(phone);
        form.add(labelBold("ID Proof Type")); form.add(idType);
        form.add(labelBold("ID Proof Number")); form.add(idNum);
        form.add(labelBold("Assign Room *")); form.add(roomBox);
        form.add(labelBold("Check-Out (YYYY-MM-DD) *")); form.add(outDate);
        form.add(labelBold("Payment Now (₹)")); form.add(payAmt);
        form.add(labelBold("Payment Method")); form.add(method);

        int res = JOptionPane.showConfirmDialog(this, form, "Walk-In Manual Check-In", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        try {
            Guest g = new Guest();
            g.fullName = name.getText().trim();
            g.phone = phone.getText().trim();
            g.guestType = "DOMESTIC";
            g.idProofType = String.valueOf(idType.getSelectedItem());
            g.idProofNumber = idNum.getText().trim();

            ComboItem selRoom = (ComboItem) roomBox.getSelectedItem();
            Booking b = new Booking();
            b.roomId = selRoom.id;
            b.checkInDate = LocalDate.now().toString();
            b.checkOutDate = outDate.getText().trim();
            b.ratePerNight = selRoom.num;
            b.gstPercent = 12;
            b.adults = 2;
            b.mealPlan = "CP";
            b.source = "Offline Manual";

            Booking done = store.walkInCheckIn(g, b, Double.parseDouble(payAmt.getText().trim()), String.valueOf(method.getSelectedItem()));
            refreshAll();
            showInfo("Walk-In Check-In Complete!\nRoom " + done.roomNumber + " · GRC: " + done.grcNumber);
        } catch (Exception ex) { showError(ex.getMessage()); }
    }

    private void openCheckOutDialog(String bookingId) {
        Booking b = store.findBookingById(bookingId);
        if (b == null) return;
        double due = Math.max(0, DataStore.round2(b.totalAmount - b.amountPaid));
        JTextField payAmt = new JTextField(String.valueOf(due));
        JComboBox<String> method = new JComboBox<String>(new String[]{"Cash", "UPI", "Card", "Bank Transfer"});
        JTextField notes = new JTextField("Keys returned, room verified");

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.add(labelBold("Guest / Room")); form.add(new JLabel(b.guestName + " — Room " + b.roomNumber));
        form.add(labelBold("Stay Total (incl. GST)")); form.add(new JLabel("₹" + formatMoney(b.totalAmount) + "  (Paid: ₹" + formatMoney(b.amountPaid) + ")"));
        form.add(labelBold("Balance Due")); form.add(new JLabel("₹" + formatMoney(due)));
        form.add(labelBold("Final Payment (₹)")); form.add(payAmt);
        form.add(labelBold("Payment Method")); form.add(method);
        form.add(labelBold("Notes")); form.add(notes);

        int res = JOptionPane.showConfirmDialog(this, form, "Check-Out Settlement — " + b.id, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        try {
            Booking done = store.checkOut(b.id, Double.parseDouble(payAmt.getText().trim()), String.valueOf(method.getSelectedItem()), notes.getText().trim());
            refreshAll();
            showReceiptPopup(done);
        } catch (Exception ex) { showError(ex.getMessage()); }
    }

    private void showReceiptPopup(Booking b) {
        String receipt =
            "==========================================\n" +
            "           GRANDSTAY HOTEL (OFFLINE)\n" +
            "         Guest Check-Out Receipt\n" +
            "==========================================\n" +
            "Booking ID : " + b.id + "\n" +
            "GRC No.    : " + (b.grcNumber.isEmpty() ? "—" : b.grcNumber) + "\n" +
            "Guest      : " + b.guestName + " (" + b.guestPhone + ")\n" +
            "Room       : " + b.roomNumber + " (" + b.roomType + ")\n" +
            "Dates      : " + b.checkInDate + " to " + b.checkOutDate + " (" + b.nights + "N)\n" +
            "------------------------------------------\n" +
            "Room Rent  : Rs. " + formatMoney(b.subtotal) + "\n" +
            "GST (" + b.gstPercent + "%): Rs. " + formatMoney(b.gstAmount) + "\n" +
            "TOTAL BILL : Rs. " + formatMoney(b.totalAmount) + "\n" +
            "PAID       : Rs. " + formatMoney(b.amountPaid) + "\n" +
            "BALANCE    : Rs. " + formatMoney(Math.max(0, b.totalAmount - b.amountPaid)) + "\n" +
            "------------------------------------------\n" +
            "Check-Out  : " + b.checkOutTime + "\n" +
            "Status     : CHECKED OUT (Saved Offline)\n" +
            "==========================================\n";
        JTextArea area = new JTextArea(receipt);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Receipt — " + b.id, JOptionPane.INFORMATION_MESSAGE);
    }

    // ==================== TAB 4: GUESTS ====================
    private JPanel buildGuestsTab() {
        JPanel p = createCardPanel();
        p.setLayout(new BorderLayout(10, 10));
        p.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        guestSearchField = new JTextField(20);
        JButton sBtn = makeButton("Search", FOREST_LIGHT, Color.WHITE);
        sBtn.addActionListener(e -> refreshGuests());
        guestSearchField.addActionListener(e -> refreshGuests());
        left.add(labelBold("Search Guest:"));
        left.add(guestSearchField);
        left.add(sBtn);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton addBtn = makeButton("+ Add Guest", FOREST, Color.WHITE);
        JButton editBtn = makeButton("Edit", new Color(235, 231, 222), TEXT);
        JButton delBtn = makeButton("Delete", RED_BTN, Color.WHITE);
        addBtn.addActionListener(e -> openGuestDialog(null));
        editBtn.addActionListener(e -> {
            String id = selectedId(guestsTable);
            if (id != null) openGuestDialog(store.findGuestById(id));
        });
        delBtn.addActionListener(e -> {
            String id = selectedId(guestsTable);
            if (id == null) return;
            try {
                if (JOptionPane.showConfirmDialog(this, "Delete guest " + id + "?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    store.deleteGuest(id);
                    refreshAll();
                }
            } catch (Exception ex) { showError(ex.getMessage()); }
        });
        right.add(addBtn); right.add(editBtn); right.add(delBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        p.add(toolbar, BorderLayout.NORTH);

        guestsModel = new DefaultTableModel(
            new String[]{"Guest ID", "GRC", "Full Name", "Phone", "Email", "Type", "ID Proof", "Address", "Stays", "Sync"}, 0
        ) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        guestsTable = styledTable(guestsModel);
        p.add(new JScrollPane(guestsTable), BorderLayout.CENTER);
        return p;
    }

    private void refreshGuests() {
        guestsModel.setRowCount(0);
        for (Map<String, Object> g : store.listGuests(guestSearchField.getText(), "ALL", "ALL")) {
            guestsModel.addRow(new Object[]{
                g.get("id"), g.get("grcNumber"), g.get("fullName"), g.get("phone"), g.get("email"),
                g.get("guestType"), g.get("idProofType") + " " + g.get("idProofNumber"),
                g.get("address"), g.get("stayCount"), Boolean.TRUE.equals(g.get("dirty")) ? "Pending" : "Synced"
            });
        }
    }

    private void openGuestDialog(Guest existing) {
        JTextField name = new JTextField(existing != null ? existing.fullName : "");
        JTextField phone = new JTextField(existing != null ? existing.phone : "");
        JTextField email = new JTextField(existing != null ? existing.email : "");
        JComboBox<String> type = new JComboBox<String>(new String[]{"DOMESTIC", "FOREIGN"});
        if (existing != null) type.setSelectedItem(existing.guestType);
        JComboBox<String> idType = new JComboBox<String>(new String[]{"Aadhaar", "Passport", "Driving License", "Voter ID"});
        if (existing != null && !existing.idProofType.isEmpty()) idType.setSelectedItem(existing.idProofType);
        JTextField idNum = new JTextField(existing != null ? existing.idProofNumber : "");
        JTextField addr = new JTextField(existing != null ? existing.address : "");
        JTextField nat = new JTextField(existing != null ? existing.nationality : "Indian");
        JTextField notes = new JTextField(existing != null ? existing.notes : "");

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.add(labelBold("Full Name *")); form.add(name);
        form.add(labelBold("Mobile")); form.add(phone);
        form.add(labelBold("Email")); form.add(email);
        form.add(labelBold("Guest Type")); form.add(type);
        form.add(labelBold("ID Proof Type")); form.add(idType);
        form.add(labelBold("ID Proof Number")); form.add(idNum);
        form.add(labelBold("Address / City")); form.add(addr);
        form.add(labelBold("Nationality")); form.add(nat);
        form.add(labelBold("Notes")); form.add(notes);

        int res = JOptionPane.showConfirmDialog(this, form, existing == null ? "Add Guest (Offline)" : "Edit Guest " + existing.id, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        try {
            Guest g = existing != null ? existing : new Guest();
            g.fullName = name.getText().trim();
            g.phone = phone.getText().trim();
            g.email = email.getText().trim();
            g.guestType = String.valueOf(type.getSelectedItem());
            g.idProofType = String.valueOf(idType.getSelectedItem());
            g.idProofNumber = idNum.getText().trim();
            g.address = addr.getText().trim();
            g.nationality = nat.getText().trim();
            g.notes = notes.getText().trim();
            store.saveGuest(g);
            refreshAll();
            showInfo("Guest saved offline.");
        } catch (Exception ex) { showError(ex.getMessage()); }
    }

    // ==================== TAB 5: ROOMS ====================
    private JPanel buildRoomsTab() {
        JPanel p = createCardPanel();
        p.setLayout(new BorderLayout(10, 10));
        p.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        JButton addBtn = makeButton("+ Add Room", FOREST, Color.WHITE);
        JButton editBtn = makeButton("Edit Room", new Color(235, 231, 222), TEXT);
        JButton delBtn = makeButton("Delete", RED_BTN, Color.WHITE);
        addBtn.addActionListener(e -> openRoomDialog(null));
        editBtn.addActionListener(e -> {
            String id = selectedId(roomsTable);
            if (id != null) openRoomDialog(store.findRoomById(id));
        });
        delBtn.addActionListener(e -> {
            String id = selectedId(roomsTable);
            if (id == null) return;
            try {
                if (JOptionPane.showConfirmDialog(this, "Delete room " + id + "?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    store.deleteRoom(id);
                    refreshAll();
                }
            } catch (Exception ex) { showError(ex.getMessage()); }
        });
        toolbar.add(addBtn); toolbar.add(editBtn); toolbar.add(delBtn);
        p.add(toolbar, BorderLayout.NORTH);

        roomsModel = new DefaultTableModel(
            new String[]{"Room ID", "Number", "Type", "Floor", "Rate / Night (₹)", "Capacity", "Status", "Notes", "Sync"}, 0
        ) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        roomsTable = styledTable(roomsModel);
        p.add(new JScrollPane(roomsTable), BorderLayout.CENTER);
        return p;
    }

    private void refreshRooms() {
        roomsModel.setRowCount(0);
        for (Map<String, Object> r : store.listRooms()) {
            roomsModel.addRow(new Object[]{
                r.get("id"), r.get("number"), r.get("type"), r.get("floor"),
                formatMoney(r.get("pricePerNight")), r.get("capacity"), r.get("status"),
                r.get("notes"), Boolean.TRUE.equals(r.get("dirty")) ? "Pending" : "Synced"
            });
        }
    }

    private void openRoomDialog(Room existing) {
        JTextField num = new JTextField(existing != null ? existing.number : "");
        JComboBox<String> type = new JComboBox<String>(new String[]{"Standard", "Deluxe", "Premium", "Suite"});
        if (existing != null) type.setSelectedItem(existing.type);
        JTextField floor = new JTextField(String.valueOf(existing != null ? existing.floor : 1));
        JTextField price = new JTextField(String.valueOf(existing != null ? existing.pricePerNight : 3500));
        JTextField cap = new JTextField(String.valueOf(existing != null ? existing.capacity : 2));
        JComboBox<String> status = new JComboBox<String>(new String[]{"AVAILABLE", "OCCUPIED", "MAINTENANCE"});
        if (existing != null) status.setSelectedItem(existing.status);
        JTextField notes = new JTextField(existing != null ? existing.notes : "");

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.add(labelBold("Room Number *")); form.add(num);
        form.add(labelBold("Type")); form.add(type);
        form.add(labelBold("Floor")); form.add(floor);
        form.add(labelBold("Rate / Night (₹) *")); form.add(price);
        form.add(labelBold("Capacity")); form.add(cap);
        form.add(labelBold("Status")); form.add(status);
        form.add(labelBold("Notes")); form.add(notes);

        int res = JOptionPane.showConfirmDialog(this, form, existing == null ? "Add Room" : "Edit Room " + existing.number, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        try {
            Room r = existing != null ? existing : new Room();
            r.number = num.getText().trim();
            r.type = String.valueOf(type.getSelectedItem());
            r.floor = Integer.parseInt(floor.getText().trim());
            r.pricePerNight = Double.parseDouble(price.getText().trim());
            r.capacity = Integer.parseInt(cap.getText().trim());
            r.status = String.valueOf(status.getSelectedItem());
            r.notes = notes.getText().trim();
            store.saveRoom(r);
            refreshAll();
            showInfo("Room saved offline.");
        } catch (Exception ex) { showError(ex.getMessage()); }
    }

    // ==================== TAB 6: SYNC & CSV EXPORT ====================
    private JPanel buildSyncTab() {
        JPanel p = createCardPanel();
        p.setLayout(new BorderLayout(12, 12));
        p.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel form = new JPanel(new GridLayout(0, 2, 12, 10));
        form.setOpaque(false);
        syncUrlField = new JTextField("http://localhost:8080");
        syncEmailField = new JTextField("admin@grandstay.com");
        syncPassField = new JPasswordField("Admin@123");
        syncStatusLabel = new JLabel("Pending offline records: " + store.getPendingSyncCount());
        syncStatusLabel.setFont(UI_BOLD);
        syncStatusLabel.setForeground(FOREST);

        form.add(labelBold("Online Backend Server URL")); form.add(syncUrlField);
        form.add(labelBold("Server Login Email")); form.add(syncEmailField);
        form.add(labelBold("Server Login Password")); form.add(syncPassField);
        form.add(labelBold("Local Sync Queue")); form.add(syncStatusLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        actions.setOpaque(false);
        JButton pingBtn = makeButton("Check Server Connection", FOREST_LIGHT, Color.WHITE);
        JButton syncBtn = makeButton("Push Offline Entries & Sync Now", GOLD, FOREST);
        JButton pullBtn = makeButton("Pull Latest From Online Server", FOREST, Color.WHITE);
        JButton csvBtn = makeButton("Export Offline CSV Backup", new Color(235, 231, 222), TEXT);

        pingBtn.addActionListener(e -> checkOnlineHealth());
        syncBtn.addActionListener(e -> performSync(true));
        pullBtn.addActionListener(e -> performSync(false));
        csvBtn.addActionListener(e -> {
            try {
                Path out = Paths.get("offline-exports").toAbsolutePath();
                store.exportCsvBundle(out);
                logSync("CSV backup exported to: " + out);
                showInfo("Exported rooms.csv, guests.csv & bookings.csv to:\n" + out);
            } catch (Exception ex) { showError(ex.getMessage()); }
        });

        actions.add(pingBtn); actions.add(syncBtn); actions.add(pullBtn); actions.add(csvBtn);

        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.setOpaque(false);
        north.add(form, BorderLayout.NORTH);
        north.add(actions, BorderLayout.CENTER);
        p.add(north, BorderLayout.NORTH);

        syncLogArea = new JTextArea();
        syncLogArea.setEditable(false);
        syncLogArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        syncLogArea.setBackground(CREAM);
        syncLogArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        syncLogArea.setText("Offline Java App ready.\nAll manual entries are saved locally in: " + store.getDataDir().toAbsolutePath() + "\nWhen the Online Server is running, click 'Push Offline Entries & Sync Now'.\n");
        p.add(new JScrollPane(syncLogArea), BorderLayout.CENTER);
        return p;
    }

    private void checkOnlineHealth() {
        String base = cleanUrl(syncUrlField.getText());
        try {
            String res = httpRequest(base + "/api/health", "GET", null, null);
            logSync("[ONLINE] Server reachable: " + res);
            showInfo("Online Backend Server is reachable!");
        } catch (Exception ex) {
            logSync("[OFFLINE] Cannot reach " + base + " — " + ex.getMessage());
            showError("Server unreachable. You can continue working 100% offline.");
        }
    }

    @SuppressWarnings("unchecked")
    private void performSync(boolean pushFirst) {
        String base = cleanUrl(syncUrlField.getText());
        try {
            Map<String, Object> loginPayload = new LinkedHashMap<String, Object>();
            loginPayload.put("email", syncEmailField.getText().trim());
            loginPayload.put("password", new String(syncPassField.getPassword()));
            String loginRes = httpRequest(base + "/api/auth/login", "POST", JsonUtil.stringify(loginPayload), null);
            Map<String, Object> loginMap = JsonUtil.parseObject(loginRes);
            String token = JsonUtil.asString(loginMap, "token", "");
            if (token.isEmpty()) throw new IOException("No token returned by server.");

            if (pushFirst) {
                Map<String, Object> dirtyPayload = store.exportSyncPayload(true);
                int pendingCount = store.getPendingSyncCount();
                logSync("Pushing " + pendingCount + " pending offline record(s) to " + base + "...");
                String pushRes = httpRequest(base + "/api/sync/push", "POST", JsonUtil.stringify(dirtyPayload), token);
                Map<String, Object> pushMap = JsonUtil.parseObject(pushRes);
                Object snap = pushMap.get("snapshot");
                if (snap instanceof Map) {
                    store.mergeSyncPayload((Map<String, Object>) snap, true);
                }
                store.markAllClean();
                logSync("[SYNC OK] Merged into server (rooms=" + pushMap.get("mergedRooms") +
                    ", guests=" + pushMap.get("mergedGuests") + ", bookings=" + pushMap.get("mergedBookings") +
                    ", payments=" + pushMap.get("mergedPayments") + "). Local queue cleared.");
                showInfo("Two-way sync completed successfully!");
            } else {
                String pullRes = httpRequest(base + "/api/sync/pull", "GET", null, token);
                Map<String, Object> snap = JsonUtil.parseObject(pullRes);
                Map<String, Object> res = store.mergeSyncPayload(snap, true);
                logSync("[PULL OK] Pulled latest records from server: " + res);
                showInfo("Latest data pulled from Online Backend!");
            }
            refreshAll();
        } catch (Exception ex) {
            logSync("[SYNC FAILED] " + ex.getMessage());
            showError("Sync failed: " + ex.getMessage());
        }
    }

    private String httpRequest(String urlStr, String method, String jsonBody, String bearerToken) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(4000);
        conn.setReadTimeout(8000);
        conn.setRequestProperty("Accept", "application/json");
        if (bearerToken != null && !bearerToken.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + bearerToken);
        }
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (OutputStreamWriter w = new OutputStreamWriter(conn.getOutputStream(), StandardCharsets.UTF_8)) {
                w.write(jsonBody);
            }
        }
        int code = conn.getResponseCode();
        InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String body = readStream(is);
        if (code >= 400) {
            throw new IOException("HTTP " + code + ": " + body);
        }
        return body;
    }

    private String readStream(InputStream is) throws IOException {
        if (is == null) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
            return sb.toString().trim();
        }
    }

    private String cleanUrl(String url) {
        String u = url.trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        return u;
    }

    private void logSync(String msg) {
        syncLogArea.append("[" + DataStore.nowTs() + "] " + msg + "\n");
        syncLogArea.setCaretPosition(syncLogArea.getDocument().getLength());
    }

    // ==================== REFRESH & HELPERS ====================
    private void refreshAll() {
        refreshDashboard();
        refreshBookings();
        refreshFrontDesk();
        refreshGuests();
        refreshRooms();
        if (syncStatusLabel != null) {
            syncStatusLabel.setText("Pending offline records: " + store.getPendingSyncCount());
        }
    }

    private String selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Please select a row in the table first.");
            return null;
        }
        return String.valueOf(table.getValueAt(row, 0));
    }

    private JPanel createCardPanel() {
        JPanel card = new JPanel();
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER, 1, true),
            new EmptyBorder(12, 14, 12, 14)
        ));
        return card;
    }

    private JPanel makeKpiCard(String label, String value, Color accent) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 4, 0, 0, accent),
            BorderFactory.createCompoundBorder(new LineBorder(BORDER, 1), new EmptyBorder(10, 12, 10, 12))
        ));
        JLabel l = new JLabel(label);
        l.setFont(UI_SMALL);
        l.setForeground(MUTED);
        JLabel v = new JLabel(value);
        v.setFont(new Font("Georgia", Font.BOLD, 22));
        v.setForeground(TEXT);
        p.add(l);
        p.add(Box.createVerticalStrut(4));
        p.add(v);
        return p;
    }

    private JTable styledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(28);
        t.setFont(UI_FONT);
        t.getTableHeader().setFont(UI_BOLD);
        t.getTableHeader().setBackground(GOLD_SOFT);
        t.getTableHeader().setForeground(FOREST);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setGridColor(BORDER);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 246, 241));
                    c.setForeground(TEXT);
                }
                setBorder(new EmptyBorder(0, 6, 0, 6));
                return c;
            }
        });
        return t;
    }

    private JButton makeButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(UI_BOLD);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(8, 14, 8, 14));
        return b;
    }

    private JLabel labelBold(String s) {
        JLabel l = new JLabel(s);
        l.setFont(UI_BOLD);
        l.setForeground(TEXT);
        return l;
    }

    private String formatMoney(Object o) {
        if (o == null) return "0";
        double d = (o instanceof Number) ? ((Number) o).doubleValue() : Double.parseDouble(String.valueOf(o));
        return String.format(Locale.US, "%,.2f", d).replaceAll("\\.00$", "");
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Notice", JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(this, msg, "GrandStay Offline HMS", JOptionPane.INFORMATION_MESSAGE);
    }

    private static final class ComboItem {
        final String id;
        final String label;
        final double num;

        ComboItem(String id, String label) { this(id, label, 0); }
        ComboItem(String id, String label, double num) {
            this.id = id;
            this.label = label;
            this.num = num;
        }
        @Override public String toString() { return label; }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}
            Path dataDir = Paths.get(".").toAbsolutePath().normalize().resolve("offline-data");
            new HotelOfflineApp(dataDir).setVisible(true);
        });
    }
}
