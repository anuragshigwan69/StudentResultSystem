import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Student Result Processing System
 * --------------------------------
 * A Swing based desktop application that:
 *   1. Accepts roll number, name and marks through text fields
 *   2. Calculates total, percentage, CGPA, grade and result
 *   3. Ranks students against their classmates
 *   4. Stores all records in a CSV file (students.csv) using file handling
 *   5. Exports individual or combined report cards as text files
 *
 * Compile : javac -encoding UTF-8 StudentResultSystem.java
 * Run     : java StudentResultSystem
 */
public class StudentResultSystem extends JFrame {

    // ------------------------------------------------------------------
    // Configuration (edit subject names here to match your syllabus)
    // ------------------------------------------------------------------
    private static final String[] SUBJECTS = {
        "Advanced Java Programming",
        "Mobile Application Development",
        "Software Testing",
        "Web Based Application Development",
        "Emerging Trends in Computer Engineering"
    };
    private static final String[] CODES = {"AJP", "MAD", "STE", "WBP", "ETI"};
    private static final int MAX_MARKS = 100;
    private static final int PASS_MARKS = 40;
    private static final String DATA_FILE = "students.csv";
    private static final String COURSE_LINE = "Diploma in Computer Engineering - Semester VI";
    private static final String PREVIEW_HINT = "Select a student from the table to view the report card.";

    // Table column positions
    private static final int COL_ROLL       = 0;
    private static final int COL_NAME       = 1;
    private static final int COL_FIRST_MARK = 2;
    private static final int COL_TOTAL      = COL_FIRST_MARK + SUBJECTS.length;
    private static final int COL_PERCENT    = COL_TOTAL + 1;
    private static final int COL_CGPA       = COL_TOTAL + 2;
    private static final int COL_GRADE      = COL_TOTAL + 3;
    private static final int COL_RANK       = COL_TOTAL + 4;
    private static final int COL_RESULT     = COL_TOTAL + 5;

    // ------------------------------------------------------------------
    // Colour palette
    // ------------------------------------------------------------------
    private static final Color HEADER_FROM = new Color(0x1E, 0x1B, 0x4B);
    private static final Color HEADER_TO   = new Color(0x43, 0x38, 0xCA);
    private static final Color ACCENT      = new Color(0x4F, 0x46, 0xE5);
    private static final Color ACCENT_SOFT = new Color(0xEE, 0xF2, 0xFF);
    private static final Color SUCCESS     = new Color(0x16, 0xA3, 0x4A);
    private static final Color SUCCESS_DK  = new Color(0x16, 0x65, 0x34);
    private static final Color SUCCESS_BG  = new Color(0xDC, 0xFC, 0xE7);
    private static final Color DANGER      = new Color(0xDC, 0x26, 0x26);
    private static final Color DANGER_DK   = new Color(0x99, 0x1B, 0x1B);
    private static final Color DANGER_BG   = new Color(0xFE, 0xE2, 0xE2);
    private static final Color BG          = new Color(0xF3, 0xF4, 0xF8);
    private static final Color CARD        = Color.WHITE;
    private static final Color FIELD_BG    = new Color(0xF8, 0xFA, 0xFC);
    private static final Color BORDER_C    = new Color(0xE2, 0xE8, 0xF0);
    private static final Color ROW_ALT     = new Color(0xF8, 0xFA, 0xFC);
    private static final Color SELECTION   = new Color(0xE0, 0xE7, 0xFF);
    private static final Color TEXT_DARK   = new Color(0x0F, 0x17, 0x2A);
    private static final Color TEXT_LABEL  = new Color(0x33, 0x41, 0x55);
    private static final Color TEXT_MUTED  = new Color(0x64, 0x74, 0x8B);
    private static final Color SOFT_GREY   = new Color(0xF1, 0xF5, 0xF9);

    // ------------------------------------------------------------------
    // Fonts (falls back automatically if Segoe UI / Consolas are missing)
    // ------------------------------------------------------------------
    private static final String UI_FAMILY = pickFamily(Font.SANS_SERIF,
            "Segoe UI", "SF Pro Text", "Helvetica Neue", "Inter", "Ubuntu", "Noto Sans", "DejaVu Sans");
    private static final String MONO_FAMILY = pickFamily(Font.MONOSPACED,
            "Consolas", "Menlo", "DejaVu Sans Mono", "Liberation Mono");

    private static final Font FONT_BASE    = new Font(UI_FAMILY, Font.PLAIN, 13);
    private static final Font FONT_BOLD    = new Font(UI_FAMILY, Font.BOLD, 13);
    private static final Font FONT_LABEL   = new Font(UI_FAMILY, Font.BOLD, 12);
    private static final Font FONT_SMALL   = new Font(UI_FAMILY, Font.PLAIN, 12);
    private static final Font FONT_CAPTION = new Font(UI_FAMILY, Font.BOLD, 11);
    private static final Font FONT_TITLE   = new Font(UI_FAMILY, Font.BOLD, 22);
    private static final Font FONT_H2      = new Font(UI_FAMILY, Font.BOLD, 15);
    private static final Font FONT_STAT    = new Font(UI_FAMILY, Font.BOLD, 24);
    private static final Font FONT_MONO    = new Font(MONO_FAMILY, Font.PLAIN, 12);

    private static final DecimalFormat DF = new DecimalFormat("0.00");

    private static String pickFamily(String fallback, String... candidates) {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String c : candidates) {
            if (available.contains(c)) return c;
        }
        return fallback;
    }

    // ------------------------------------------------------------------
    // Data model
    // ------------------------------------------------------------------
    private static class Student {
        int roll;
        String name;
        int[] marks = new int[SUBJECTS.length];

        // Derived values
        int total;
        double percentage;
        double cgpa;
        String grade;
        boolean pass;
        int rank;

        void calculate() {
            total = 0;
            pass = true;
            for (int m : marks) {
                total += m;
                if (m < PASS_MARKS) pass = false;
            }
            percentage = total * 100.0 / (MAX_MARKS * SUBJECTS.length);
            cgpa = Math.min(10.0, percentage / 9.5);
            grade = gradeFor(percentage, pass);
        }

        static String gradeFor(double pct, boolean passed) {
            if (!passed) return "F";
            if (pct >= 90) return "O";
            if (pct >= 80) return "A+";
            if (pct >= 70) return "A";
            if (pct >= 60) return "B+";
            if (pct >= 50) return "B";
            return "C";
        }
    }

    private final List<Student> students = new ArrayList<>();

    // ------------------------------------------------------------------
    // UI components
    // ------------------------------------------------------------------
    private RoundedField txtRoll, txtName, txtSearch;
    private final RoundedField[] txtMarks = new RoundedField[SUBJECTS.length];
    private DefaultTableModel tableModel;
    private JTable table;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextArea previewArea;
    private JLabel lblStatus;
    private final JLabel[] statValue = new JLabel[5];
    private final JLabel[] statSub = new JLabel[5];

    // ==================================================================
    // Construction
    // ==================================================================
    public StudentResultSystem() {
        super("Student Result Processing System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1340, screen.width - 40), Math.min(820, screen.height - 60));
        setMinimumSize(new Dimension(Math.min(1120, screen.width - 40), Math.min(660, screen.height - 60)));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        loadFromFile();
        refreshAll();
    }

    // ------------------------------------------------------------------
    // Header
    // ------------------------------------------------------------------
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, HEADER_FROM, getWidth(), 0, HEADER_TO));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(14, 24, 14, 24));

        // Left: logo + title block
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));

        Pill logo = new Pill("SR", new Color(255, 255, 255, 40), Color.WHITE,
                new Font(UI_FAMILY, Font.BOLD, 16), 14, 0);
        logo.setPreferredSize(new Dimension(46, 46));
        logo.setMaximumSize(new Dimension(46, 46));
        logo.setAlignmentY(Component.CENTER_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setAlignmentY(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Student Result Processing System");
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel(COURSE_LINE + "   |   Marks, Grade, CGPA and Class Rank");
        sub.setFont(FONT_BASE);
        sub.setForeground(new Color(0xC7, 0xD2, 0xFE));
        sub.setBorder(new EmptyBorder(2, 0, 0, 0));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        text.add(title);
        text.add(sub);

        left.add(logo);
        left.add(Box.createHorizontalStrut(14));
        left.add(text);
        header.add(left, BorderLayout.WEST);

        // Right: date pill
        String today = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
        Pill date = new Pill(today, new Color(255, 255, 255, 36), Color.WHITE, FONT_BOLD, 20, 16);
        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        right.add(date);
        header.add(right, BorderLayout.EAST);

        return header;
    }

    // ------------------------------------------------------------------
    // Body: statistic cards on top, form on the left, table and preview on the right
    // ------------------------------------------------------------------
    private JComponent buildBody() {
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setBackground(BG);
        body.setBorder(new EmptyBorder(16, 20, 10, 20));

        body.add(buildStatsRow(), BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(16, 0));
        main.setOpaque(false);
        main.add(buildFormCard(), BorderLayout.WEST);
        main.add(buildRightSide(), BorderLayout.CENTER);
        body.add(main, BorderLayout.CENTER);
        return body;
    }

    private JComponent buildStatsRow() {
        JPanel row = new JPanel(new GridLayout(1, 5, 14, 0));
        row.setOpaque(false);
        row.add(statCard(0, "Students",      ACCENT,  TEXT_DARK));
        row.add(statCard(1, "Passed",        SUCCESS, SUCCESS));
        row.add(statCard(2, "Failed",        DANGER,  DANGER));
        row.add(statCard(3, "Class Average", new Color(0xF5, 0x9E, 0x0B), TEXT_DARK));
        row.add(statCard(4, "Topper",        new Color(0x8B, 0x5C, 0xF6), TEXT_DARK));
        return row;
    }

    private JComponent statCard(int idx, String caption, Color accent, Color valueColor) {
        RoundedPanel card = new RoundedPanel(14);
        card.setAccent(accent);
        card.setLayout(new BorderLayout());

        JLabel cap = new JLabel(caption.toUpperCase());
        cap.setFont(FONT_CAPTION);
        cap.setForeground(TEXT_MUTED);
        cap.setBorder(new EmptyBorder(12, 20, 0, 12));

        statValue[idx] = new JLabel("0");
        statValue[idx].setFont(FONT_STAT);
        statValue[idx].setForeground(valueColor);
        statValue[idx].setBorder(new EmptyBorder(0, 20, 0, 12));

        statSub[idx] = new JLabel(" ");
        statSub[idx].setFont(FONT_SMALL);
        statSub[idx].setForeground(TEXT_MUTED);
        statSub[idx].setBorder(new EmptyBorder(0, 20, 12, 12));

        card.add(cap, BorderLayout.NORTH);
        card.add(statValue[idx], BorderLayout.CENTER);
        card.add(statSub[idx], BorderLayout.SOUTH);
        return card;
    }

    // ------------------------------------------------------------------
    // Left column: student entry form
    // ------------------------------------------------------------------
    private JComponent buildFormCard() {
        RoundedPanel card = new RoundedPanel(14);
        card.setLayout(new BorderLayout());
        card.setPreferredSize(new Dimension(410, 100));

        JPanel head = titleBlock("Student Entry", "Enter details and marks, then save");
        head.setBorder(new EmptyBorder(16, 20, 6, 20));
        card.add(head, BorderLayout.NORTH);

        txtRoll = new RoundedField("e.g. 101");
        txtName = new RoundedField("Full name of the student");

        JPanel form = new ScrollablePanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(0, 20, 8, 20));

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;

        // Row 0: labels for roll number and name
        gc.gridy = 0; gc.gridx = 0; gc.gridwidth = 1; gc.weightx = 0.38;
        gc.insets = new Insets(6, 0, 4, 8);
        form.add(fieldLabel("Roll Number"), gc);
        gc.gridx = 1; gc.weightx = 0.62;
        gc.insets = new Insets(6, 0, 4, 0);
        form.add(fieldLabel("Student Name"), gc);

        // Row 1: fields
        gc.gridy = 1; gc.gridx = 0; gc.weightx = 0.38;
        gc.insets = new Insets(0, 0, 6, 8);
        form.add(txtRoll, gc);
        gc.gridx = 1; gc.weightx = 0.62;
        gc.insets = new Insets(0, 0, 6, 0);
        form.add(txtName, gc);

        // Row 2: marks header
        JLabel marksHeader = new JLabel("MARKS  (OUT OF " + MAX_MARKS + ")");
        marksHeader.setFont(FONT_CAPTION);
        marksHeader.setForeground(TEXT_MUTED);
        gc.gridy = 2; gc.gridx = 0; gc.gridwidth = 2; gc.weightx = 1;
        gc.insets = new Insets(12, 0, 4, 0);
        form.add(marksHeader, gc);

        // Rows 3..: one row per subject
        for (int i = 0; i < SUBJECTS.length; i++) {
            txtMarks[i] = new RoundedField("0-100");
            txtMarks[i].setHorizontalAlignment(JTextField.CENTER);
            txtMarks[i].setPreferredSize(new Dimension(76, 34));

            Pill code = new Pill(CODES[i], ACCENT_SOFT, ACCENT, FONT_CAPTION, 8, 8);
            code.setPreferredSize(new Dimension(44, 24));

            JLabel name = new JLabel(SUBJECTS[i]);
            name.setFont(FONT_SMALL);
            name.setForeground(TEXT_LABEL);
            name.setToolTipText(SUBJECTS[i]);

            JPanel codeWrap = new JPanel(new GridBagLayout());
            codeWrap.setOpaque(false);
            codeWrap.add(code);

            JPanel line = new JPanel(new BorderLayout(10, 0));
            line.setOpaque(false);
            line.add(codeWrap, BorderLayout.WEST);
            line.add(name, BorderLayout.CENTER);
            line.add(txtMarks[i], BorderLayout.EAST);

            gc.gridy = 3 + i;
            gc.insets = new Insets(3, 0, 3, 0);
            form.add(line, gc);
        }

        // Filler so that the content stays at the top
        gc.gridy = 3 + SUBJECTS.length;
        gc.weighty = 1;
        gc.fill = GridBagConstraints.BOTH;
        JPanel filler = new JPanel();
        filler.setOpaque(false);
        form.add(filler, gc);

        // Enter moves to the next field; Enter in the last marks field saves
        txtRoll.addActionListener(e -> txtRoll.transferFocus());
        txtName.addActionListener(e -> txtName.transferFocus());
        for (int i = 0; i < txtMarks.length; i++) {
            final RoundedField f = txtMarks[i];
            if (i == txtMarks.length - 1) f.addActionListener(e -> saveStudent());
            else f.addActionListener(e -> f.transferFocus());
        }

        JScrollPane formScroll = new JScrollPane(form,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(null);
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);
        styleScroll(formScroll);
        card.add(formScroll, BorderLayout.CENTER);

        // Buttons
        JPanel buttons = new JPanel(new GridLayout(2, 2, 10, 10));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(8, 20, 18, 20));

        FlatButton btnSave   = new FlatButton("Save Student",       ACCENT,    Color.WHITE);
        FlatButton btnClear  = new FlatButton("Clear Form",         SOFT_GREY, TEXT_LABEL);
        FlatButton btnDelete = new FlatButton("Delete Selected",    DANGER_BG, DANGER_DK);
        FlatButton btnReport = new FlatButton("Export Report Card", SUCCESS,   Color.WHITE);

        btnSave.addActionListener(e -> saveStudent());
        btnClear.addActionListener(e -> clearForm());
        btnDelete.addActionListener(e -> deleteSelected());
        btnReport.addActionListener(e -> exportSelectedReport());

        buttons.add(btnSave);
        buttons.add(btnClear);
        buttons.add(btnDelete);
        buttons.add(btnReport);
        card.add(buttons, BorderLayout.SOUTH);

        return card;
    }

    // ------------------------------------------------------------------
    // Right column: result sheet and report preview
    // ------------------------------------------------------------------
    private JComponent buildRightSide() {
        JPanel right = new JPanel(new BorderLayout(0, 14));
        right.setOpaque(false);

        // ---------- Table card ----------
        RoundedPanel tableCard = new RoundedPanel(14);
        tableCard.setLayout(new BorderLayout());

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(16, 20, 12, 20));
        top.add(titleBlock("Result Sheet", "Ranked by total marks. Click a column header to sort."),
                BorderLayout.WEST);

        txtSearch = new RoundedField("Search by roll number or name");
        txtSearch.setPreferredSize(new Dimension(260, 38));
        txtSearch.setToolTipText("Filter by roll number or name");
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        FlatButton btnAll = new FlatButton("Export All Report Cards", ACCENT_SOFT, ACCENT);
        btnAll.setPreferredSize(new Dimension(190, 38));
        btnAll.addActionListener(e -> exportAllReports());

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tools.setOpaque(false);
        tools.add(txtSearch);
        tools.add(btnAll);
        top.add(tools, BorderLayout.EAST);
        tableCard.add(top, BorderLayout.NORTH);

        String[] cols = new String[COL_RESULT + 1];
        cols[COL_ROLL] = "Roll No";
        cols[COL_NAME] = "Name";
        for (int i = 0; i < CODES.length; i++) cols[COL_FIRST_MARK + i] = CODES[i];
        cols[COL_TOTAL]   = "Total";
        cols[COL_PERCENT] = "Percent";
        cols[COL_CGPA]    = "CGPA";
        cols[COL_GRADE]   = "Grade";
        cols[COL_RANK]    = "Rank";
        cols[COL_RESULT]  = "Result";

        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int col) { return false; }
        };
        table = new JTable(tableModel);
        styleTable();

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(new LineBorder(BORDER_C, 1));
        sp.getViewport().setBackground(CARD);
        styleScroll(sp);

        JPanel tableWrap = new JPanel(new BorderLayout());
        tableWrap.setOpaque(false);
        tableWrap.setBorder(new EmptyBorder(0, 14, 14, 14));
        tableWrap.add(sp, BorderLayout.CENTER);
        tableCard.add(tableWrap, BorderLayout.CENTER);

        // ---------- Preview card ----------
        RoundedPanel previewCard = new RoundedPanel(14);
        previewCard.setLayout(new BorderLayout());
        previewCard.setPreferredSize(new Dimension(100, 235));

        JPanel previewHead = titleBlock("Report Card Preview", "Updates when you select a student");
        previewHead.setBorder(new EmptyBorder(14, 20, 10, 20));
        previewCard.add(previewHead, BorderLayout.NORTH);

        previewArea = new JTextArea();
        previewArea.setEditable(false);
        previewArea.setFont(FONT_MONO);
        previewArea.setForeground(TEXT_DARK);
        previewArea.setBackground(FIELD_BG);
        previewArea.setBorder(new EmptyBorder(10, 14, 10, 14));
        previewArea.setText(PREVIEW_HINT);

        JScrollPane psp = new JScrollPane(previewArea);
        psp.setBorder(new LineBorder(BORDER_C, 1));
        styleScroll(psp);

        JPanel previewWrap = new JPanel(new BorderLayout());
        previewWrap.setOpaque(false);
        previewWrap.setBorder(new EmptyBorder(0, 14, 14, 14));
        previewWrap.add(psp, BorderLayout.CENTER);
        previewCard.add(previewWrap, BorderLayout.CENTER);

        right.add(tableCard, BorderLayout.CENTER);
        right.add(previewCard, BorderLayout.SOUTH);
        return right;
    }

    private void styleTable() {
        table.setFont(FONT_BASE);
        table.setRowHeight(38);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(SELECTION);
        table.setSelectionForeground(TEXT_DARK);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Header with tooltips that show the full subject name
        JTableHeader h = new JTableHeader(table.getColumnModel()) {
            @Override public String getToolTipText(MouseEvent e) {
                int col = columnAtPoint(e.getPoint());
                if (col < 0) return null;
                int idx = table.convertColumnIndexToModel(col) - COL_FIRST_MARK;
                return (idx >= 0 && idx < SUBJECTS.length) ? SUBJECTS[idx] : null;
            }
        };
        table.setTableHeader(h);
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(100, 38));
        h.setDefaultRenderer(new HeaderRenderer());

        CellRenderer renderer = new CellRenderer();
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        int[] widths = new int[COL_RESULT + 1];
        widths[COL_ROLL] = 64;
        widths[COL_NAME] = 170;
        for (int i = 0; i < SUBJECTS.length; i++) widths[COL_FIRST_MARK + i] = 52;
        widths[COL_TOTAL] = 88;
        widths[COL_PERCENT] = 76;
        widths[COL_CGPA] = 56;
        widths[COL_GRADE] = 64;
        widths[COL_RANK] = 58;
        widths[COL_RESULT] = 78;
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onRowSelected();
        });
    }

    // ------------------------------------------------------------------
    // Footer with status message and data file location
    // ------------------------------------------------------------------
    private JComponent buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(CARD);
        footer.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, BORDER_C),
                new EmptyBorder(8, 24, 8, 24)));

        lblStatus = new JLabel("Ready");
        lblStatus.setFont(FONT_BOLD);
        lblStatus.setForeground(ACCENT);

        JLabel lblFile = new JLabel("Data file: " + new File(DATA_FILE).getAbsolutePath());
        lblFile.setFont(FONT_SMALL);
        lblFile.setForeground(TEXT_MUTED);

        footer.add(lblStatus, BorderLayout.WEST);
        footer.add(lblFile, BorderLayout.EAST);
        return footer;
    }

    // ==================================================================
    // Reusable styled components
    // ==================================================================
    private static JPanel titleBlock(String title, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(FONT_H2);
        t.setForeground(TEXT_DARK);
        JLabel s = new JLabel(subtitle);
        s.setFont(FONT_SMALL);
        s.setForeground(TEXT_MUTED);
        p.add(t, BorderLayout.NORTH);
        p.add(s, BorderLayout.CENTER);
        return p;
    }

    private static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(FONT_LABEL);
        l.setForeground(TEXT_LABEL);
        return l;
    }

    private static void styleScroll(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new SlimScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 10));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.getVerticalScrollBar().setOpaque(false);
        sp.getHorizontalScrollBar().setOpaque(false);
    }

    private static Color shade(Color c, float amount) {
        return new Color(Math.round(c.getRed() * (1 - amount)),
                         Math.round(c.getGreen() * (1 - amount)),
                         Math.round(c.getBlue() * (1 - amount)),
                         c.getAlpha());
    }

    /** White card with soft shadow, rounded corners and an optional coloured edge. */
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private Color accent;

        RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
            setBorder(new EmptyBorder(2, 2, 5, 2));
        }

        void setAccent(Color c) {
            accent = c;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1;
            int h = getHeight() - 3;

            g2.setColor(new Color(15, 23, 42, 12));
            g2.fillRoundRect(1, 3, w - 1, h, radius, radius);

            g2.setColor(CARD);
            g2.fillRoundRect(0, 0, w, h, radius, radius);

            if (accent != null) {
                Shape old = g2.getClip();
                g2.clip(new RoundRectangle2D.Float(0, 0, w, h, radius, radius));
                g2.setColor(accent);
                g2.fillRect(0, 0, 5, h);
                g2.setClip(old);
            }

            g2.setColor(BORDER_C);
            g2.drawRoundRect(0, 0, w, h, radius, radius);
            g2.dispose();
        }
    }

    /** Rounded text field with placeholder text and a focus ring. */
    private static class RoundedField extends JTextField {
        private final String hint;
        private boolean focused;

        RoundedField(String hint) {
            this.hint = hint;
            setOpaque(false);
            setFont(FONT_BASE);
            setForeground(TEXT_DARK);
            setCaretColor(ACCENT);
            setSelectionColor(SELECTION);
            setBorder(new EmptyBorder(6, 12, 6, 12));
            setPreferredSize(new Dimension(100, 36));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(focused ? Color.WHITE : FIELD_BG);
            g2.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
            g2.setColor(focused ? ACCENT : BORDER_C);
            g2.setStroke(new BasicStroke(focused ? 2f : 1f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
            g2.dispose();

            super.paintComponent(g);

            if (hint != null && getText().isEmpty()) {
                Graphics2D h = (Graphics2D) g.create();
                h.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                h.setColor(new Color(0x94, 0xA3, 0xB8));
                h.setFont(getFont());
                FontMetrics fm = h.getFontMetrics();
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                int textWidth = fm.stringWidth(hint);
                int x = getHorizontalAlignment() == CENTER
                        ? (getWidth() - textWidth) / 2
                        : getInsets().left;
                h.drawString(hint, x, y);
                h.dispose();
            }
        }
    }

    /** Flat rounded button with hover and pressed feedback. */
    private static class FlatButton extends JButton {
        private final Color fill;
        private boolean hover, pressed;

        FlatButton(String text, Color fill, Color textColor) {
            super(text);
            this.fill = fill;
            setFont(FONT_BOLD);
            setForeground(textColor);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(130, 40));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = pressed ? shade(fill, 0.16f) : hover ? shade(fill, 0.08f) : fill;
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Small label with a rounded background (used for badges and the date). */
    private static class Pill extends JLabel {
        private final Color fill;
        private final int arc;

        Pill(String text, Color fill, Color fg, Font font, int arc, int padX) {
            super(text, SwingConstants.CENTER);
            this.fill = fill;
            this.arc = arc;
            setFont(font);
            setForeground(fg);
            setOpaque(false);
            setBorder(new EmptyBorder(6, padX, 6, padX));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Panel that follows the width of its scroll pane viewport. */
    private static class ScrollablePanel extends JPanel implements Scrollable {
        ScrollablePanel(LayoutManager lm) { super(lm); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 64; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Thin, modern scroll bar. */
    private static class SlimScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = new Color(0xCB, 0xD5, 0xE1);
            trackColor = CARD;
        }
        @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }

        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging ? new Color(0x94, 0xA3, 0xB8) : thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }
    }

    /** Table header: soft grey, upper case, with sort arrows. */
    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, false, false, r, c);
            int modelCol = t.convertColumnIndexToModel(c);
            String text = String.valueOf(v).toUpperCase();

            RowSorter<?> rs = t.getRowSorter();
            if (rs != null && !rs.getSortKeys().isEmpty()) {
                RowSorter.SortKey key = rs.getSortKeys().get(0);
                if (key.getColumn() == modelCol && key.getSortOrder() != SortOrder.UNSORTED) {
                    text += key.getSortOrder() == SortOrder.ASCENDING ? "  \u25B2" : "  \u25BC";
                }
            }
            l.setText(text);
            l.setOpaque(true);
            l.setBackground(SOFT_GREY);
            l.setForeground(TEXT_MUTED);
            l.setFont(FONT_CAPTION);
            l.setHorizontalAlignment(modelCol == COL_NAME ? LEFT : CENTER);
            l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, BORDER_C),
                    new EmptyBorder(0, 10, 0, 10)));
            return l;
        }
    }

    /** Table cell renderer: zebra rows, red failing marks, coloured grade/rank/result badges. */
    private static class CellRenderer extends JLabel implements TableCellRenderer {
        private Color pillFill, pillText;

        CellRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            pillFill = null;
            pillText = null;

            int modelCol = t.convertColumnIndexToModel(col);
            setText(v == null ? "" : v.toString());
            setFont(FONT_BASE);
            setForeground(TEXT_DARK);
            setBackground(sel ? SELECTION : (row % 2 == 0 ? CARD : ROW_ALT));
            setHorizontalAlignment(modelCol == COL_NAME ? LEFT : CENTER);
            setBorder(new EmptyBorder(0, 10, 0, 10));

            if (modelCol >= COL_FIRST_MARK && modelCol < COL_TOTAL) {
                if (v instanceof Integer && (Integer) v < PASS_MARKS) {
                    setForeground(DANGER);
                    setFont(FONT_BOLD);
                }
            } else if (modelCol == COL_ROLL || modelCol == COL_PERCENT) {
                setFont(FONT_BOLD);
            } else if (modelCol == COL_GRADE) {
                setFont(FONT_BOLD);
                String g = String.valueOf(v);
                switch (g) {
                    case "O":
                        pillFill = SUCCESS_BG; pillText = SUCCESS_DK; break;
                    case "A+":
                    case "A":
                        pillFill = new Color(0xDB, 0xEA, 0xFE); pillText = new Color(0x1E, 0x40, 0xAF); break;
                    case "B+":
                    case "B":
                        pillFill = new Color(0xED, 0xE9, 0xFE); pillText = new Color(0x5B, 0x21, 0xB6); break;
                    case "C":
                        pillFill = new Color(0xFE, 0xF3, 0xC7); pillText = new Color(0x92, 0x40, 0x0E); break;
                    default:
                        pillFill = DANGER_BG; pillText = DANGER_DK; break;
                }
            } else if (modelCol == COL_RANK) {
                setFont(FONT_BOLD);
                if (v instanceof Integer) {
                    int rank = (Integer) v;
                    if (rank == 1)      { pillFill = new Color(0xF5, 0x9E, 0x0B); pillText = Color.WHITE; }
                    else if (rank == 2) { pillFill = new Color(0x94, 0xA3, 0xB8); pillText = Color.WHITE; }
                    else if (rank == 3) { pillFill = new Color(0xB4, 0x53, 0x09); pillText = Color.WHITE; }
                }
            } else if (modelCol == COL_RESULT) {
                setFont(FONT_BOLD);
                boolean pass = "PASS".equals(v);
                pillFill = pass ? SUCCESS_BG : DANGER_BG;
                pillText = pass ? SUCCESS_DK : DANGER_DK;
            }
            return this;
        }

        @Override protected void paintComponent(Graphics g) {
            if (pillFill == null) {
                super.paintComponent(g);
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            String text = getText();
            int pillH = 24;
            int pillW = Math.max(30, fm.stringWidth(text) + 22);
            int x = (getWidth() - pillW) / 2;
            int y = (getHeight() - pillH) / 2;

            g2.setColor(pillFill);
            g2.fillRoundRect(x, y, pillW, pillH, pillH, pillH);
            g2.setColor(pillText);
            g2.drawString(text, x + (pillW - fm.stringWidth(text)) / 2,
                    y + (pillH + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    // ==================================================================
    // Actions
    // ==================================================================
    private void saveStudent() {
        String rollText = txtRoll.getText().trim();
        String name = txtName.getText().trim().replace(",", " ");

        if (rollText.isEmpty() || name.isEmpty()) {
            error("Roll number and student name are required.");
            return;
        }
        int roll;
        try {
            roll = Integer.parseInt(rollText);
            if (roll <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            error("Roll number must be a positive whole number.");
            txtRoll.requestFocus();
            return;
        }

        int[] marks = new int[SUBJECTS.length];
        for (int i = 0; i < SUBJECTS.length; i++) {
            String t = txtMarks[i].getText().trim();
            try {
                marks[i] = Integer.parseInt(t);
                if (marks[i] < 0 || marks[i] > MAX_MARKS) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                error("Marks for " + SUBJECTS[i] + " must be a whole number between 0 and " + MAX_MARKS + ".");
                txtMarks[i].requestFocus();
                return;
            }
        }

        Student existing = findByRoll(roll);
        if (existing != null) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "A record with roll number " + roll + " already exists.\nDo you want to update it?",
                    "Confirm Update", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) return;
            existing.name = name;
            existing.marks = marks;
            status("Record updated for roll number " + roll);
        } else {
            Student s = new Student();
            s.roll = roll;
            s.name = name;
            s.marks = marks;
            students.add(s);
            status("New record added for roll number " + roll);
        }

        saveToFile();
        refreshAll();
        selectRoll(roll);
        clearFormFields();
    }

    private void deleteSelected() {
        Student s = getSelectedStudent();
        if (s == null) {
            error("Please select a student in the table first.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete the record of " + s.name + " (Roll " + s.roll + ")?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            students.remove(s);
            saveToFile();
            refreshAll();
            clearFormFields();
            previewArea.setText(PREVIEW_HINT);
            status("Record deleted");
        }
    }

    private void clearForm() {
        clearFormFields();
        table.clearSelection();
        status("Form cleared");
    }

    private void clearFormFields() {
        txtRoll.setText("");
        txtName.setText("");
        for (JTextField f : txtMarks) f.setText("");
        txtRoll.requestFocus();
    }

    private void onRowSelected() {
        Student s = getSelectedStudent();
        if (s == null) return;
        txtRoll.setText(String.valueOf(s.roll));
        txtName.setText(s.name);
        for (int i = 0; i < txtMarks.length; i++) txtMarks[i].setText(String.valueOf(s.marks[i]));
        previewArea.setText(buildReportCard(s));
        previewArea.setCaretPosition(0);
    }

    private void applyFilter() {
        String q = txtSearch.getText().trim();
        if (q.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q), 0, 1));
        }
    }

    // ==================================================================
    // Calculations
    // ==================================================================
    /** Recalculate every student and assign ranks (ties share the same rank). */
    private void calculateAll() {
        for (Student s : students) s.calculate();
        for (Student s : students) {
            int better = 0;
            for (Student o : students) {
                if (o.total > s.total) better++;
            }
            s.rank = better + 1;
        }
    }

    private void refreshAll() {
        calculateAll();
        students.sort(Comparator.<Student>comparingInt(s -> s.rank).thenComparingInt(s -> s.roll));

        tableModel.setRowCount(0);
        for (Student s : students) {
            Object[] row = new Object[tableModel.getColumnCount()];
            int c = 0;
            row[c++] = s.roll;
            row[c++] = s.name;
            for (int m : s.marks) row[c++] = m;
            row[c++] = s.total + " / " + (MAX_MARKS * SUBJECTS.length);
            row[c++] = DF.format(s.percentage) + "%";
            row[c++] = DF.format(s.cgpa);
            row[c++] = s.grade;
            row[c++] = s.rank;
            row[c++] = s.pass ? "PASS" : "FAIL";
            tableModel.addRow(row);
        }
        updateStats();
    }

    private void setStat(int idx, String value, String sub) {
        statValue[idx].setText(value);
        statSub[idx].setText(sub);
    }

    private void updateStats() {
        if (students.isEmpty()) {
            setStat(0, "0", "No records yet");
            setStat(1, "0", "Add a student to begin");
            setStat(2, "0", " ");
            setStat(3, "-", " ");
            setStat(4, "-", " ");
            return;
        }
        int passed = 0;
        double sumPct = 0, sumCgpa = 0;
        for (Student s : students) {
            if (s.pass) passed++;
            sumPct += s.percentage;
            sumCgpa += s.cgpa;
        }
        int n = students.size();
        int failed = n - passed;
        Student topper = students.get(0);

        setStat(0, String.valueOf(n), "records on file");
        setStat(1, String.valueOf(passed), DF.format(passed * 100.0 / n) + "% pass rate");
        setStat(2, String.valueOf(failed), DF.format(failed * 100.0 / n) + "% of the class");
        setStat(3, DF.format(sumPct / n) + "%", "Average CGPA " + DF.format(sumCgpa / n));
        setStat(4, topper.name, DF.format(topper.percentage) + "%  |  CGPA " + DF.format(topper.cgpa));
    }

    // ==================================================================
    // File handling
    // ==================================================================
    /** Writes all records to students.csv (roll,name,marks...). */
    private void saveToFile() {
        File file = new File(DATA_FILE);
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            for (Student s : students) {
                StringBuilder sb = new StringBuilder();
                sb.append(s.roll).append(',').append(s.name);
                for (int m : s.marks) sb.append(',').append(m);
                bw.write(sb.toString());
                bw.newLine();
            }
        } catch (IOException ex) {
            error("Could not save data file: " + ex.getMessage());
        }
    }

    /** Reads records from students.csv when the application starts. */
    private void loadFromFile() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] p = line.split(",");
                if (p.length != 2 + SUBJECTS.length) continue;
                try {
                    Student s = new Student();
                    s.roll = Integer.parseInt(p[0].trim());
                    s.name = p[1].trim();
                    for (int i = 0; i < SUBJECTS.length; i++) s.marks[i] = Integer.parseInt(p[2 + i].trim());
                    students.add(s);
                } catch (NumberFormatException ignored) {
                    // skip a corrupted line instead of failing the whole load
                }
            }
            status("Loaded " + students.size() + " record(s) from " + DATA_FILE);
        } catch (IOException ex) {
            error("Could not read data file: " + ex.getMessage());
        }
    }

    private void exportSelectedReport() {
        Student s = getSelectedStudent();
        if (s == null) {
            error("Please select a student in the table first.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("ReportCard_" + s.roll + ".txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        writeText(fc.getSelectedFile(), buildReportCard(s));
    }

    private void exportAllReports() {
        if (students.isEmpty()) {
            error("There are no records to export.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("All_Report_Cards.txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        StringBuilder sb = new StringBuilder();
        for (Student s : students) {
            sb.append(buildReportCard(s)).append(System.lineSeparator()).append(System.lineSeparator());
        }
        writeText(fc.getSelectedFile(), sb.toString());
    }

    private void writeText(File file, String text) {
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)))) {
            pw.print(text);
            status("Saved: " + file.getAbsolutePath());
            JOptionPane.showMessageDialog(this, "Report saved successfully.\n" + file.getAbsolutePath(),
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            error("Could not write file: " + ex.getMessage());
        }
    }

    private String buildReportCard(Student s) {
        String line = repeat('=', 66);
        String thin = repeat('-', 66);
        StringBuilder sb = new StringBuilder();
        sb.append(line).append('\n');
        sb.append(center("STUDENT REPORT CARD", 66)).append('\n');
        sb.append(center(COURSE_LINE, 66)).append('\n');
        sb.append(line).append('\n');
        sb.append(String.format("Roll Number  : %d%n", s.roll));
        sb.append(String.format("Student Name : %s%n", s.name));
        sb.append(String.format("Issued On    : %s%n",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))));
        sb.append(thin).append('\n');
        sb.append(String.format("%-42s %7s %6s %8s%n", "Subject", "Marks", "Max", "Status"));
        sb.append(thin).append('\n');
        for (int i = 0; i < SUBJECTS.length; i++) {
            sb.append(String.format("%-42s %7d %6d %8s%n", SUBJECTS[i], s.marks[i], MAX_MARKS,
                    s.marks[i] >= PASS_MARKS ? "Pass" : "Fail"));
        }
        sb.append(thin).append('\n');
        sb.append(String.format("%-30s: %d / %d%n", "Total Marks", s.total, MAX_MARKS * SUBJECTS.length));
        sb.append(String.format("%-30s: %s%%%n", "Percentage", DF.format(s.percentage)));
        sb.append(String.format("%-30s: %s / 10%n", "CGPA", DF.format(s.cgpa)));
        sb.append(String.format("%-30s: %s%n", "Grade", s.grade));
        sb.append(String.format("%-30s: %d of %d students%n", "Class Rank", s.rank, students.size()));
        sb.append(String.format("%-30s: %s%n", "Final Result", s.pass ? "PASS" : "FAIL"));
        sb.append(line).append('\n');
        sb.append("CGPA = Percentage / 9.5.  A student must score at least ").append(PASS_MARKS)
          .append(" in every subject to pass.\n");
        sb.append(line);
        return sb.toString();
    }

    // ==================================================================
    // Helpers
    // ==================================================================
    private Student getSelectedStudent() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        int roll = (Integer) tableModel.getValueAt(modelRow, COL_ROLL);
        return findByRoll(roll);
    }

    private Student findByRoll(int roll) {
        for (Student s : students) if (s.roll == roll) return s;
        return null;
    }

    private void selectRoll(int roll) {
        for (int i = 0; i < table.getRowCount(); i++) {
            int modelRow = table.convertRowIndexToModel(i);
            if ((Integer) tableModel.getValueAt(modelRow, COL_ROLL) == roll) {
                table.setRowSelectionInterval(i, i);
                table.scrollRectToVisible(table.getCellRect(i, 0, true));
                return;
            }
        }
    }

    private static String repeat(char ch, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(ch);
        return sb.toString();
    }

    private static String center(String text, int width) {
        int pad = Math.max(0, (width - text.length()) / 2);
        return repeat(' ', pad) + text;
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Input Error", JOptionPane.ERROR_MESSAGE);
    }

    private void status(String msg) {
        lblStatus.setText(msg);
    }

    // ==================================================================
    // Entry point
    // ==================================================================
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        UIManager.put("OptionPane.messageFont", FONT_BASE);
        UIManager.put("OptionPane.buttonFont", FONT_BASE);
        UIManager.put("ToolTip.font", FONT_SMALL);

        SwingUtilities.invokeLater(() -> new StudentResultSystem().setVisible(true));
    }
}