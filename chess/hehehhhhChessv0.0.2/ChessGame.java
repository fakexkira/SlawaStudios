import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Hauptfenster.
 *
 * Bedienung (Auszug):
 *  - Zuege per Klick-Klick oder Ziehen.  Rechtsklick hebt die Auswahl auf.
 *  - Strg+Z: Zug zuruecknehmen (auch waehrend die KI rechnet), Strg+Y: wiederholen.
 *  - Pfeiltasten / Klick in die Zugliste: durch die Partie blaettern. Wer in einer alten
 *    Stellung zieht, spielt von dort weiter (der Rest wird verworfen).
 *  - "Zug bestaetigen" (Einstellungen) schuetzt vor Fehlklicks: Enter = ausfuehren, Esc = verwerfen.
 */
final class ChessGame extends JFrame {
    /** Ein Halbzug der Partie mit der Stellung danach und den Uhrzeiten. */
    private static final class Ply {
        final Move move; final String san; final GameState after; final long whiteMs, blackMs;
        final String note;
        Ply(Move move, String san, GameState after, long whiteMs, long blackMs, String note) {
            this.move = move; this.san = san; this.after = after; this.whiteMs = whiteMs; this.blackMs = blackMs; this.note = note;
        }
    }

    private static final Object[][] TIME_CONTROLS = {
        {"Unbegrenzt", 0, 0}, {"1 + 0 Bullet", 1, 0}, {"2 + 1 Bullet", 2, 1}, {"3 + 0 Blitz", 3, 0}, {"3 + 2 Blitz", 3, 2},
        {"5 + 0 Blitz", 5, 0}, {"5 + 3 Blitz", 5, 3}, {"10 + 0 Schnell", 10, 0}, {"10 + 5 Schnell", 10, 5},
        {"15 + 10 Schnell", 15, 10}, {"30 + 0 Klassisch", 30, 0}, {"60 + 30 Klassisch", 60, 30},
    };
    private static final Color BG = new Color(38, 37, 34), PANEL = new Color(48, 47, 43), CARD = new Color(57, 56, 52);
    private static final Color TEXT = new Color(235, 235, 230), MUTED = new Color(175, 175, 168), ACCENT = new Color(129, 182, 76);

    private final Settings settings = Settings.load();
    private final ComputerPlayer computer = new ComputerPlayer();
    private final BoardPanel board;
    private final EvalBar evalBar = new EvalBar();

    // Partie
    private GameState startState = GameState.initial();
    private final java.util.List<Ply> plies = new java.util.ArrayList<Ply>();
    private int cursor;                       // Anzahl angezeigter Halbzuege
    private Side humanSide = Side.WHITE;
    private final ChessClock clock = new ChessClock(10 * 60 * 1000L);
    private long initialMs = 10 * 60 * 1000L;
    private GameResult result = GameResult.ONGOING;
    private int selectedRow = -1, selectedCol = -1;
    private Move pendingMove;                 // wartet auf Bestaetigung
    private boolean engineThinking, hintRunning;
    private int engineGeneration, analysisGeneration;
    private String openingName = "";
    private boolean updatingControls;
    private long lastInfoUpdate;
    private Integer lastEngineScore;          // aus Sicht der KI

    // Bedienelemente
    private final JComboBox<Difficulty> difficultyBox = new JComboBox<Difficulty>(Difficulty.values());
    private final JComboBox<PlayStyle> styleBox = new JComboBox<PlayStyle>(PlayStyle.values());
    private final JComboBox<OpponentType> opponentBox = new JComboBox<OpponentType>(OpponentType.values());
    private final JComboBox<String> sideBox = new JComboBox<String>(new String[]{"Du spielst Weiss", "Du spielst Schwarz"});
    private final JComboBox<String> timeBox = new JComboBox<String>();
    private final JLabel status = new JLabel(" ");
    private final JLabel whiteName = new JLabel(), blackName = new JLabel();
    private final JLabel whiteClockLabel = new JLabel(), blackClockLabel = new JLabel();
    private final JLabel whiteCaptured = new JLabel(), blackCaptured = new JLabel();
    private final JLabel material = new JLabel();
    private final JLabel openingLabel = new JLabel(" ");
    private final JLabel engineInfo = new JLabel(" ");
    private final JLabel engineLine = new JLabel(" ");
    private final JLabel engineStatus = new JLabel(" ");
    private final JPanel whiteRow, blackRow;
    private final JPanel confirmPanel = new JPanel(new GridLayout(1, 2, 6, 0));
    private final MoveTableModel moveModel = new MoveTableModel();
    private final JTable moveTable = new JTable(moveModel);
    private final java.util.Map<String, AbstractButton> menuItems = new java.util.HashMap<String, AbstractButton>();

    static void launch() {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) {}
                new ChessGame().setVisible(true);
            }
        });
    }

    ChessGame() {
        super("BlueJ Chess - Gambit Edition");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1060, 720));
        setSize(1320, 880);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(6, 0));
        computer.configure(settings);

        board = new BoardPanel(currentState(), settings, new BoardPanel.SquareListener() {
            public void clicked(int row, int col) { squareClicked(row, col); }
            public void dropped(int fr, int fc, int tr, int tc) { squareDropped(fr, fc, tr, tc); }
            public boolean canDrag(int row, int col) { return canMovePiece(row, col); }
        });
        board.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { if (SwingUtilities.isRightMouseButton(e)) { deselect(); board.clearArrows(); } }
        });
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(BG);
        center.add(board, BorderLayout.CENTER);
        evalBar.setBackground(BG);
        center.add(evalBar, BorderLayout.WEST);
        add(center, BorderLayout.CENTER);
        whiteRow = playerRow(whiteName, whiteClockLabel, whiteCaptured);
        blackRow = playerRow(blackName, blackClockLabel, blackCaptured);
        add(createSidePanel(), BorderLayout.EAST);
        setJMenuBar(createMenuBar());
        installKeyBindings();

        for (Object[] tc : TIME_CONTROLS) timeBox.addItem((String) tc[0]);
        timeBox.addItem("Eigene (Einstellungen)");
        syncControls();
        installControlListeners();

        Timer uiTimer = new Timer(100, new ActionListener() {
            public void actionPerformed(ActionEvent e) { updateClock(); }
        });
        uiTimer.start();
        addWindowListener(new WindowAdapter() {
            public void windowClosed(WindowEvent e) { settings.save(); computer.close(); }
        });
        startNewGame();
        // Stockfish im Hintergrund starten, damit der erste Zug nicht wartet
        new Thread(new Runnable() {
            public void run() {
                computer.hasStockfish();
                SwingUtilities.invokeLater(new Runnable() { public void run() { refresh(); maybeStartAnalysis(); } });
            }
        }, "stockfish-start").start();
    }

    // ====================================================================== Aufbau der Oberflaeche

    private JPanel createSidePanel() {
        JPanel side = new JPanel(new BorderLayout(0, 10));
        side.setPreferredSize(new Dimension(380, 700));
        side.setBorder(BorderFactory.createEmptyBorder(12, 4, 12, 14));
        side.setBackground(PANEL);

        JPanel top = new JPanel();
        top.setOpaque(false); top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("BLUEJ CHESS");
        title.setForeground(Color.WHITE); title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(8));
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false); grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        addRow(grid, 0, "Staerke", difficultyBox);
        addRow(grid, 1, "Stil", styleBox);
        addRow(grid, 2, "Gegner", opponentBox);
        addRow(grid, 3, "Farbe", sideBox);
        addRow(grid, 4, "Zeit", timeBox);
        grid.setMaximumSize(new Dimension(400, 170));
        top.add(grid);

        JPanel players = new JPanel(new GridLayout(2, 1, 0, 6)); players.setOpaque(false);
        players.add(blackRow);
        players.add(whiteRow);
        players.setAlignmentX(Component.LEFT_ALIGNMENT);
        players.setMaximumSize(new Dimension(400, 130));
        top.add(Box.createVerticalStrut(8)); top.add(players);
        for (JLabel l : new JLabel[]{material, openingLabel, engineInfo, engineLine}) {
            l.setForeground(new Color(220, 220, 215)); l.setAlignmentX(Component.LEFT_ALIGNMENT);
            l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        }
        openingLabel.setForeground(new Color(240, 200, 120));
        openingLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        engineLine.setForeground(MUTED);
        top.add(Box.createVerticalStrut(6)); top.add(material);
        top.add(Box.createVerticalStrut(2)); top.add(openingLabel);
        top.add(Box.createVerticalStrut(2)); top.add(engineInfo);
        top.add(Box.createVerticalStrut(2)); top.add(engineLine);
        side.add(top, BorderLayout.NORTH);

        moveTable.setFont(new Font("Monospaced", Font.PLAIN, 14));
        moveTable.setRowHeight(22);
        moveTable.setBackground(CARD); moveTable.setForeground(TEXT);
        moveTable.setGridColor(new Color(70, 69, 64));
        moveTable.setShowVerticalLines(false);
        moveTable.setCellSelectionEnabled(false);
        moveTable.setFocusable(false);
        moveTable.getTableHeader().setReorderingAllowed(false);
        moveTable.getColumnModel().getColumn(0).setMaxWidth(46);
        moveTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, false, false, row, col);
                int ply = moveModel.plyAt(row, col);
                l.setBackground(ply > 0 && ply == cursor ? new Color(95, 120, 70) : CARD);
                l.setForeground(col == 0 ? MUTED : TEXT);
                l.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
                return l;
            }
        });
        moveTable.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                int row = moveTable.rowAtPoint(e.getPoint()), col = moveTable.columnAtPoint(e.getPoint());
                int ply = moveModel.plyAt(row, col);
                if (ply > 0) goTo(ply);
            }
        });
        JScrollPane scroll = new JScrollPane(moveTable);
        scroll.getViewport().setBackground(CARD);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(80, 79, 73)));
        side.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(); bottom.setOpaque(false); bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        JPanel nav = new JPanel(new GridLayout(1, 4, 4, 0)); nav.setOpaque(false);
        nav.add(button("|<", "Zum Anfang (Pos1)", new ActionListener(){ public void actionPerformed(ActionEvent e){ goTo(0); }}));
        nav.add(button("<", "Einen Halbzug zurueck blaettern (Pfeil links)", new ActionListener(){ public void actionPerformed(ActionEvent e){ goTo(cursor - 1); }}));
        nav.add(button(">", "Einen Halbzug vor blaettern (Pfeil rechts)", new ActionListener(){ public void actionPerformed(ActionEvent e){ goTo(cursor + 1); }}));
        nav.add(button(">|", "Zur aktuellen Stellung (Ende)", new ActionListener(){ public void actionPerformed(ActionEvent e){ goTo(plies.size()); }}));
        status.setForeground(Color.WHITE); status.setFont(new Font("SansSerif", Font.BOLD, 14));
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        engineStatus.setForeground(MUTED); engineStatus.setFont(new Font("SansSerif", Font.PLAIN, 11));
        engineStatus.setAlignmentX(Component.LEFT_ALIGNMENT);
        confirmPanel.setOpaque(false);
        confirmPanel.add(button("Zug ausfuehren (Enter)", null, new ActionListener(){ public void actionPerformed(ActionEvent e){ confirmPending(); }}));
        confirmPanel.add(button("Verwerfen (Esc)", null, new ActionListener(){ public void actionPerformed(ActionEvent e){ discardPending(); }}));
        confirmPanel.setVisible(false);
        JPanel buttons1 = new JPanel(new GridLayout(1, 4, 5, 0)); buttons1.setOpaque(false);
        buttons1.add(button("Neu", "Neue Partie (Strg+N)", new ActionListener(){ public void actionPerformed(ActionEvent e){ newGameAsked(); }}));
        buttons1.add(button("Zurueck", "Zug zuruecknehmen (Strg+Z)", new ActionListener(){ public void actionPerformed(ActionEvent e){ undo(); }}));
        buttons1.add(button("Vor", "Zuruckgenommenen Zug wiederholen (Strg+Y)", new ActionListener(){ public void actionPerformed(ActionEvent e){ redo(); }}));
        buttons1.add(button("Tipp", "Besten Zug zeigen (Strg+H)", new ActionListener(){ public void actionPerformed(ActionEvent e){ hint(); }}));
        JPanel buttons2 = new JPanel(new GridLayout(1, 4, 5, 0)); buttons2.setOpaque(false);
        buttons2.add(button("Drehen", "Brett drehen (Strg+F)", new ActionListener(){ public void actionPerformed(ActionEvent e){ flipBoard(); }}));
        buttons2.add(button("KI zieht", "Computer zieht jetzt fuer die Seite am Zug (Strg+M)", new ActionListener(){ public void actionPerformed(ActionEvent e){ forceEngineMove(); }}));
        buttons2.add(button("Remis", "Remis anbieten", new ActionListener(){ public void actionPerformed(ActionEvent e){ offerDraw(); }}));
        buttons2.add(button("Aufgeben", "Partie aufgeben", new ActionListener(){ public void actionPerformed(ActionEvent e){ resign(); }}));
        for (JComponent c : new JComponent[]{nav, confirmPanel, buttons1, buttons2}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT); c.setMaximumSize(new Dimension(400, 30));
        }
        bottom.add(nav); bottom.add(Box.createVerticalStrut(8));
        bottom.add(status); bottom.add(Box.createVerticalStrut(4)); bottom.add(engineStatus);
        bottom.add(Box.createVerticalStrut(6)); bottom.add(confirmPanel);
        bottom.add(Box.createVerticalStrut(6)); bottom.add(buttons1); bottom.add(Box.createVerticalStrut(5)); bottom.add(buttons2);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    private void addRow(JPanel grid, int y, String text, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y; c.gridx = 0; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(2, 0, 2, 8);
        JLabel l = new JLabel(text); l.setForeground(new Color(190, 190, 185));
        grid.add(l, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(2, 0, 2, 0);
        field.setPreferredSize(new Dimension(290, 26));
        grid.add(field, c);
    }

    private JButton button(String text, String tip, ActionListener listener) {
        JButton b = new JButton(text); b.setFocusable(false); b.addActionListener(listener);
        b.setMargin(new Insets(2, 4, 2, 4));
        if (tip != null) b.setToolTipText(tip);
        return b;
    }

    private JPanel playerRow(JLabel name, JLabel clockLabel, JLabel captured) {
        JPanel p = new JPanel(new BorderLayout(6, 2));
        p.setBackground(CARD); p.setBorder(BorderFactory.createEmptyBorder(6, 9, 6, 9));
        name.setForeground(Color.WHITE); name.setFont(new Font("SansSerif", Font.BOLD, 13));
        clockLabel.setForeground(Color.WHITE); clockLabel.setFont(new Font("Monospaced", Font.BOLD, 22));
        clockLabel.setOpaque(true); clockLabel.setBackground(CARD); clockLabel.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        captured.setForeground(new Color(215, 215, 210)); captured.setFont(new Font("SansSerif", Font.PLAIN, 18));
        p.add(name, BorderLayout.WEST); p.add(clockLabel, BorderLayout.EAST); p.add(captured, BorderLayout.SOUTH); return p;
    }

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();
        int mask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenu game = new JMenu("Partie");
        item(game, "Neue Partie", KeyStroke.getKeyStroke(KeyEvent.VK_N, mask), e -> newGameAsked());
        game.addSeparator();
        item(game, "Zug zuruecknehmen", KeyStroke.getKeyStroke(KeyEvent.VK_Z, mask), e -> undo());
        item(game, "Zug wiederholen", KeyStroke.getKeyStroke(KeyEvent.VK_Y, mask), e -> redo());
        item(game, "Zum Anfang", null, e -> goTo(0));
        item(game, "Zur aktuellen Stellung", null, e -> goTo(plies.size()));
        game.addSeparator();
        item(game, "Computer zieht jetzt", KeyStroke.getKeyStroke(KeyEvent.VK_M, mask), e -> forceEngineMove());
        item(game, "Seiten tauschen", null, e -> switchSides());
        check(game, "twoPlayers", "Zwei Spieler / Analyse (KI zieht nicht)", settings.twoPlayers, e -> {
            settings.twoPlayers = ((AbstractButton) e.getSource()).isSelected(); settingsChanged(); afterPositionChange();
        });
        game.addSeparator();
        item(game, "Remis anbieten", null, e -> offerDraw());
        item(game, "Aufgeben", null, e -> resign());
        game.addSeparator();
        item(game, "FEN laden ...", KeyStroke.getKeyStroke(KeyEvent.VK_L, mask), e -> loadFen());
        item(game, "FEN kopieren", null, e -> copyToClipboard(Fen.encode(currentState()), "FEN kopiert"));
        item(game, "PGN laden ...", KeyStroke.getKeyStroke(KeyEvent.VK_O, mask), e -> importPgn());
        item(game, "PGN einfuegen ...", null, e -> pastePgn());
        item(game, "PGN speichern ...", KeyStroke.getKeyStroke(KeyEvent.VK_S, mask), e -> exportPgn());
        item(game, "PGN kopieren", null, e -> copyToClipboard(pgnText(), "PGN kopiert"));
        game.addSeparator();
        item(game, "Beenden", null, e -> dispose());
        bar.add(game);

        JMenu ai = new JMenu("KI");
        JMenu strength = new JMenu("Spielstaerke");
        ButtonGroup g1 = new ButtonGroup();
        for (final Difficulty d : Difficulty.values()) {
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(d.label);
            r.addActionListener(e -> { if (d == Difficulty.CUSTOM) askCustomElo(); settings.difficulty = d; settingsChanged(); });
            g1.add(r); strength.add(r); menuItems.put("diff." + d.name(), r);
        }
        ai.add(strength);
        JMenu style = new JMenu("Stil");
        ButtonGroup g2 = new ButtonGroup();
        for (final PlayStyle s : PlayStyle.values()) {
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(s.label);
            r.addActionListener(e -> { settings.style = s; settingsChanged(); });
            g2.add(r); style.add(r); menuItems.put("style." + s.name(), r);
        }
        ai.add(style);
        JMenu opp = new JMenu("Gegner");
        ButtonGroup g3 = new ButtonGroup();
        for (final OpponentType o : OpponentType.values()) {
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(o.label);
            r.addActionListener(e -> { settings.opponent = o; settingsChanged(); });
            g3.add(r); opp.add(r); menuItems.put("opp." + o.name(), r);
        }
        ai.add(opp);
        ai.addSeparator();
        check(ai, "useBook", "Gambit-Eroeffnungsbuch benutzen", settings.useBook, e -> {
            settings.useBook = ((AbstractButton) e.getSource()).isSelected(); settingsChanged();
        });
        JMenu gambits = new JMenu("Bevorzugtes Gambit");
        ButtonGroup g4 = new ButtonGroup();
        java.util.List<String> names = new java.util.ArrayList<String>();
        names.add("");
        names.addAll(OpeningBook.names(null));
        for (final String n : names) {
            Side s = sideOfLine(n);
            String label = n.isEmpty() ? "Zufall (nach Stil)" : n + (s == Side.WHITE ? "  (als Weiss)" : "  (als Schwarz)");
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(label);
            r.addActionListener(e -> { settings.preferredGambit = n; settingsChanged(); });
            g4.add(r); gambits.add(r); menuItems.put("gambit." + n, r);
        }
        ai.add(gambits);
        JMenu think = new JMenu("Bedenkzeit der KI");
        ButtonGroup g5 = new ButtonGroup();
        for (final int sec : new int[]{0, 1, 2, 3, 5, 10, 20, 30, 60}) {
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(sec == 0 ? "Automatisch nach Uhr (staerkste Einstellung)" : sec + " s pro Zug");
            r.addActionListener(e -> { settings.engineSeconds = sec; settingsChanged(); });
            g5.add(r); think.add(r); menuItems.put("think." + sec, r);
        }
        ai.add(think);
        check(ai, "backgroundAnalysis", "Analyse auf Gegnerzeit (Ponder)", settings.backgroundAnalysis, e -> {
            settings.backgroundAnalysis = ((AbstractButton) e.getSource()).isSelected(); settingsChanged();
            if (settings.backgroundAnalysis) maybeStartAnalysis(); else stopAnalysis();
        });
        ai.addSeparator();
        item(ai, "Tipp: besten Zug zeigen", KeyStroke.getKeyStroke(KeyEvent.VK_H, mask), e -> hint());
        bar.add(ai);

        JMenu view = new JMenu("Ansicht");
        item(view, "Brett drehen", KeyStroke.getKeyStroke(KeyEvent.VK_F, mask), e -> flipBoard());
        JMenu theme = new JMenu("Brettfarben");
        ButtonGroup g6 = new ButtonGroup();
        for (int i = 0; i < Settings.THEME_NAMES.length; i++) {
            final int idx = i;
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(Settings.THEME_NAMES[i]);
            r.addActionListener(e -> { settings.theme = idx; settingsChanged(); });
            g6.add(r); theme.add(r); menuItems.put("theme." + i, r);
        }
        view.add(theme);
        check(view, "showCoordinates", "Koordinaten", settings.showCoordinates, e -> { settings.showCoordinates = sel(e); settingsChanged(); });
        check(view, "showLegalMoves", "Moegliche Zuege anzeigen", settings.showLegalMoves, e -> { settings.showLegalMoves = sel(e); settingsChanged(); });
        check(view, "showLastMove", "Letzten Zug markieren", settings.showLastMove, e -> { settings.showLastMove = sel(e); settingsChanged(); });
        check(view, "showEvalBar", "Bewertungsbalken", settings.showEvalBar, e -> { settings.showEvalBar = sel(e); settingsChanged(); });
        check(view, "showEngineLine", "Engine-Variante anzeigen", settings.showEngineLine, e -> { settings.showEngineLine = sel(e); settingsChanged(); });
        JMenu anim = new JMenu("Animation");
        ButtonGroup g7 = new ButtonGroup();
        String[] animNames = {"Aus", "Schnell", "Normal", "Langsam"};
        int[] animMs = {0, 110, 190, 350};
        for (int i = 0; i < animNames.length; i++) {
            final int ms = animMs[i];
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(animNames[i]);
            r.addActionListener(e -> { settings.animationMs = ms; settingsChanged(); });
            g7.add(r); anim.add(r); menuItems.put("anim." + ms, r);
        }
        view.add(anim);
        bar.add(view);

        JMenu extras = new JMenu("Extras");
        item(extras, "Einstellungen ...", KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, mask), e -> openSettings());
        check(extras, "confirmMoves", "Zuege bestaetigen (Schutz vor Fehlklicks)", settings.confirmMoves, e -> { settings.confirmMoves = sel(e); settingsChanged(); });
        check(extras, "autoQueen", "Automatisch zur Dame umwandeln", settings.autoQueen, e -> { settings.autoQueen = sel(e); settingsChanged(); });
        bar.add(extras);

        JMenu help = new JMenu("Hilfe");
        item(help, "Bedienung und Tastenkuerzel", KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), e -> showHelp());
        item(help, "Gambits im Buch", null, e -> showGambits());
        bar.add(help);
        return bar;
    }

    private static boolean sel(ActionEvent e) { return ((AbstractButton) e.getSource()).isSelected(); }

    private JMenuItem item(JMenu menu, String text, KeyStroke key, ActionListener l) {
        JMenuItem i = new JMenuItem(text);
        if (key != null) i.setAccelerator(key);
        i.addActionListener(l);
        menu.add(i);
        return i;
    }

    private void check(JMenu menu, String key, String text, boolean value, ActionListener l) {
        JCheckBoxMenuItem i = new JCheckBoxMenuItem(text, value);
        i.addActionListener(l);
        menu.add(i);
        menuItems.put(key, i);
    }

    private void installKeyBindings() {
        JRootPane root = getRootPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();
        bind(im, am, "LEFT", "back", () -> goTo(cursor - 1));
        bind(im, am, "RIGHT", "forward", () -> goTo(cursor + 1));
        bind(im, am, "HOME", "start", () -> goTo(0));
        bind(im, am, "END", "end", () -> goTo(plies.size()));
        bind(im, am, "ENTER", "confirm", this::confirmPending);
        bind(im, am, "ESCAPE", "escape", () -> { if (pendingMove != null) discardPending(); else { deselect(); board.clearArrows(); } });
    }

    private void bind(InputMap im, ActionMap am, String key, String name, final Runnable r) {
        im.put(KeyStroke.getKeyStroke(key), name);
        am.put(name, new AbstractAction() { public void actionPerformed(ActionEvent e) { r.run(); } });
    }

    private void installControlListeners() {
        difficultyBox.addActionListener(e -> {
            if (updatingControls) return;
            Difficulty d = (Difficulty) difficultyBox.getSelectedItem();
            if (d == Difficulty.CUSTOM) askCustomElo();
            settings.difficulty = d; settingsChanged();
        });
        styleBox.addActionListener(e -> { if (!updatingControls) { settings.style = (PlayStyle) styleBox.getSelectedItem(); settingsChanged(); } });
        opponentBox.addActionListener(e -> { if (!updatingControls) { settings.opponent = (OpponentType) opponentBox.getSelectedItem(); settingsChanged(); } });
        sideBox.addActionListener(e -> {
            if (updatingControls) return;
            Side chosen = sideBox.getSelectedIndex() == 1 ? Side.BLACK : Side.WHITE;
            if (chosen == humanSide) return;
            if (!plies.isEmpty() && !result.isOver()) {
                int answer = JOptionPane.showOptionDialog(this, "Wie soll gewechselt werden?", "Farbe wechseln",
                        JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                        new Object[]{"Neue Partie", "Seiten in dieser Partie tauschen", "Abbrechen"}, "Neue Partie");
                if (answer == 1) { switchSides(); return; }
                if (answer != 0) { syncControls(); return; }
            }
            humanSide = chosen;
            startNewGame();
        });
        timeBox.addActionListener(e -> {
            if (updatingControls) return;
            int i = timeBox.getSelectedIndex();
            if (i < 0) return;
            if (i < TIME_CONTROLS.length) {
                settings.clockMinutes = (Integer) TIME_CONTROLS[i][1];
                settings.incrementSeconds = (Integer) TIME_CONTROLS[i][2];
            } else {
                openSettings();
                return;
            }
            settingsChanged();
            if (plies.isEmpty()) startNewGame();
            else status.setText("Neue Bedenkzeit gilt ab der naechsten Partie");
        });
    }

    /** Uebertraegt die Einstellungen in alle Menues und Auswahlfelder. */
    private void syncControls() {
        updatingControls = true;
        difficultyBox.setSelectedItem(settings.difficulty);
        styleBox.setSelectedItem(settings.style);
        opponentBox.setSelectedItem(settings.opponent);
        sideBox.setSelectedIndex(humanSide == Side.BLACK ? 1 : 0);
        int timeIndex = TIME_CONTROLS.length;
        for (int i = 0; i < TIME_CONTROLS.length; i++)
            if ((Integer) TIME_CONTROLS[i][1] == settings.clockMinutes && (Integer) TIME_CONTROLS[i][2] == settings.incrementSeconds) timeIndex = i;
        timeBox.removeItemAt(timeBox.getItemCount() - 1);
        timeBox.addItem(timeIndex == TIME_CONTROLS.length ? "Eigene: " + settings.clockMinutes + " + " + settings.incrementSeconds : "Eigene (Einstellungen)");
        timeBox.setSelectedIndex(timeIndex);
        setSelected("diff." + settings.difficulty.name(), true);
        setSelected("style." + settings.style.name(), true);
        setSelected("opp." + settings.opponent.name(), true);
        setSelected("gambit." + settings.preferredGambit, true);
        setSelected("think." + settings.engineSeconds, true);
        setSelected("theme." + settings.theme, true);
        setSelected("anim." + settings.animationMs, true);
        setSelected("useBook", settings.useBook);
        setSelected("backgroundAnalysis", settings.backgroundAnalysis);
        setSelected("twoPlayers", settings.twoPlayers);
        setSelected("showCoordinates", settings.showCoordinates);
        setSelected("showLegalMoves", settings.showLegalMoves);
        setSelected("showLastMove", settings.showLastMove);
        setSelected("showEvalBar", settings.showEvalBar);
        setSelected("showEngineLine", settings.showEngineLine);
        setSelected("confirmMoves", settings.confirmMoves);
        setSelected("autoQueen", settings.autoQueen);
        evalBar.setVisible(settings.showEvalBar);
        updatingControls = false;
    }

    private void setSelected(String key, boolean value) {
        AbstractButton b = menuItems.get(key);
        if (b != null) b.setSelected(value);
    }

    private void settingsChanged() {
        syncControls();
        board.setSettings(settings);
        computer.configure(settings);
        settings.save();
        refresh();
    }

    private void askCustomElo() {
        SpinnerNumberModel model = new SpinnerNumberModel(settings.customElo, 300, 3190, 50);
        JSpinner spinner = new JSpinner(model);
        int ok = JOptionPane.showConfirmDialog(this, new Object[]{"Elo der KI (300 - 3190):", spinner}, "Eigene Elo",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) settings.customElo = (Integer) spinner.getValue();
    }

    private void openSettings() {
        SettingsDialog dialog = new SettingsDialog(this, settings);
        dialog.setVisible(true);
        if (dialog.accepted()) {
            boolean timeChanged = dialog.timeChanged();
            settingsChanged();
            if (timeChanged) {
                if (plies.isEmpty()) startNewGame();
                else status.setText("Neue Bedenkzeit gilt ab der naechsten Partie");
            }
        } else syncControls();
    }

    private static Side sideOfLine(String name) {
        for (OpeningBook.Line l : OpeningBook.lines()) if (l.name.equals(name)) return l.side;
        return Side.WHITE;
    }

    // ====================================================================== Partiezustand

    private GameState currentState() { return cursor == 0 ? startState : plies.get(cursor - 1).after; }
    private boolean isLive() { return cursor == plies.size(); }
    private Side engineSide() { return humanSide.opposite(); }

    private boolean computerToMove() {
        return !settings.twoPlayers && isLive() && !result.isOver() && currentState().getTurn() == engineSide();
    }

    private boolean humanMayMove() {
        if (result.isOver() && isLive()) return false;
        if (engineThinking || pendingMove != null) return false;
        if (settings.twoPlayers || !isLive()) return true;   // im Blaettermodus darf man von hier weiterspielen
        return currentState().getTurn() == humanSide;
    }

    private boolean canMovePiece(int row, int col) {
        if (!humanMayMove()) return false;
        Piece p = currentState().get(row, col);
        return p != null && p.getSide() == currentState().getTurn();
    }

    private void squareClicked(int row, int col) {
        if (!humanMayMove()) {
            if (engineThinking) status.setText("Die KI rechnet - Strg+Z nimmt deinen letzten Zug zurueck");
            return;
        }
        GameState state = currentState();
        Piece piece = state.get(row, col);
        if (selectedRow < 0) {
            if (piece != null && piece.getSide() == state.getTurn()) select(row, col);
            return;
        }
        if (row == selectedRow && col == selectedCol) { return; }
        if (piece != null && piece.getSide() == state.getTurn()) { select(row, col); return; }
        int fr = selectedRow, fc = selectedCol;
        deselect();
        tryHumanMove(fr, fc, row, col);
    }

    private void squareDropped(int fr, int fc, int tr, int tc) {
        if (!humanMayMove()) return;
        deselect();
        tryHumanMove(fr, fc, tr, tc);
    }

    private void tryHumanMove(int fr, int fc, int tr, int tc) {
        GameState state = currentState();
        java.util.List<Move> candidates = new java.util.ArrayList<Move>();
        for (Move m : state.legalMovesFrom(fr, fc)) if (m.toRow == tr && m.toCol == tc) candidates.add(m);
        if (candidates.isEmpty()) return;
        Move move = candidates.get(0);
        if (candidates.size() > 1) {
            PieceType promo = settings.autoQueen ? PieceType.QUEEN : choosePromotion();
            if (promo == null) return;
            for (Move m : candidates) if (m.promotion == promo) move = m;
        }
        if (settings.confirmMoves) {
            pendingMove = move;
            GameState preview = state.copy(); preview.makeMove(move);
            board.setState(preview);
            board.setPendingHighlight(move);
            board.setInputEnabled(false);
            confirmPanel.setVisible(true);
            status.setText("Zug " + San.format(state, move) + " ausfuehren?  Enter = ja, Esc = nein");
            return;
        }
        commitMove(move, true, null);
    }

    private void confirmPending() {
        if (pendingMove == null) return;
        Move m = pendingMove;
        pendingMove = null;
        confirmPanel.setVisible(false);
        board.setPendingHighlight(null);
        board.setState(currentState());
        board.setInputEnabled(true);
        commitMove(m, true, null);
    }

    private void discardPending() {
        if (pendingMove == null) return;
        pendingMove = null;
        confirmPanel.setVisible(false);
        board.setPendingHighlight(null);
        board.setState(currentState());
        board.setInputEnabled(true);
        refresh();
    }

    private void select(int row, int col) {
        selectedRow = row; selectedCol = col; board.setSelection(row, col, currentState().legalMovesFrom(row, col));
    }

    private void deselect() { selectedRow = selectedCol = -1; board.clearSelection(); }

    private PieceType choosePromotion() {
        Object[] options = {"Dame", "Turm", "Laeufer", "Springer"};
        int n = JOptionPane.showOptionDialog(this, "Umwandlung in:", "Bauernumwandlung",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (n == JOptionPane.CLOSED_OPTION) return null;
        if (n == 1) return PieceType.ROOK; if (n == 2) return PieceType.BISHOP;
        if (n == 3) return PieceType.KNIGHT; return PieceType.QUEEN;
    }

    /** Fuehrt einen Zug aus. Im Blaettermodus wird der Rest der Partie verworfen. */
    private void commitMove(Move move, boolean human, String note) {
        if (move == null) return;
        stopAnalysis();
        board.clearArrows();
        if (!isLive()) {
            // Ab hier weiterspielen: spaetere Zuege verwerfen, Uhr auf den Stand dieser Stellung
            while (plies.size() > cursor) plies.remove(plies.size() - 1);
            restoreClockForCursor();
            if (result.isOver()) result = GameResult.ONGOING;
            if (!clock.isActive()) clock.start();
        }
        GameState before = currentState();
        Piece animated = before.get(move.fromRow, move.fromCol).copy();
        String san = San.format(before, move);
        GameState after = before.copy();
        after.makeMove(move);
        clock.moveMade(before.getTurn());
        plies.add(new Ply(move, san, after, clock.get(Side.WHITE), clock.get(Side.BLACK), note));
        cursor = plies.size();
        if (openingName.isEmpty() || OpeningBook.identify(after).length() > 0) {
            String id = OpeningBook.identify(after);
            if (!id.isEmpty()) openingName = id;
        }
        board.setLastMove(move); board.setState(after); board.setInputEnabled(false);
        result = after.result();
        if (result.isOver()) clock.stop();
        refresh();
        board.animate(animated, move, new Runnable() {
            public void run() { afterPositionChange(); }
        });
    }

    /** Entscheidet nach jeder Aenderung, wer jetzt dran ist. */
    private void afterPositionChange() {
        board.setInputEnabled(true);
        if (result.isOver() && isLive()) { refresh(); stopAnalysis(); return; }
        if (computerToMove() && !engineThinking && pendingMove == null) startComputer();
        else { refresh(); maybeStartAnalysis(); }
    }

    private void startComputer() {
        stopAnalysis();
        engineThinking = true;
        final int generation = ++engineGeneration;
        final GameState position = currentState().copy();
        final Settings snapshot = settings.copy();
        final long w = clock.get(Side.WHITE), b = clock.get(Side.BLACK), inc = clock.increment();
        final boolean unlimited = clock.isUnlimited();
        status.setText("KI denkt ...");
        refresh();
        SwingWorker<ComputerPlayer.Decision, Void> worker = new SwingWorker<ComputerPlayer.Decision, Void>() {
            protected ComputerPlayer.Decision doInBackground() {
                return computer.choose(position, snapshot, w, b, inc, unlimited, (cp, mate, depth, pv) ->
                        SwingUtilities.invokeLater(() -> { if (generation == engineGeneration) showEval(cp, mate, depth, pv, position); }));
            }
            protected void done() {
                if (generation != engineGeneration) return;   // abgebrochen (Zuruecknehmen, neue Partie, ...)
                engineThinking = false;
                ComputerPlayer.Decision d;
                try { d = get(); }
                catch (Exception ex) {
                    status.setText("KI-Fehler: " + ex.getMessage());
                    refresh();
                    return;
                }
                if (d == null || d.move == null || result.isOver() || !isLive()) { refresh(); return; }
                describeDecision(d, position);
                if (d.scoreCp != null) lastEngineScore = d.scoreCp;
                commitMove(d.move, false, d.note);
            }
        };
        worker.execute();
    }

    private void cancelEngine() {
        if (engineThinking) {
            engineGeneration++;
            engineThinking = false;
            computer.cancel();
        }
        if (hintRunning) { hintRunning = false; engineGeneration++; computer.cancel(); }
    }

    private void describeDecision(ComputerPlayer.Decision d, GameState position) {
        StringBuilder text = new StringBuilder("KI: ");
        if (d.source.equals("Buch")) {
            text.append("Buchzug - ").append(d.opening).append(" (").append(d.note).append(")");
            openingName = d.opening;
        } else {
            text.append(d.source);
            if (d.depth > 0) text.append(" | Tiefe ").append(d.depth);
            if (d.mateIn != null) text.append(" | ").append(d.mateIn > 0 ? "setzt matt in " + d.mateIn : "wird matt in " + (-d.mateIn));
            else if (d.scoreCp != null) text.append(" | ").append(formatCp(d.scoreCp)).append(" fuer die KI");
            if (d.deviationCp > 0 || !d.note.isEmpty()) {
                text.append(" | Stil: ").append(d.note.isEmpty() ? "Stilzug" : d.note);
                if (d.deviationCp > 0) text.append(String.format(" (%.2f unter bestem Zug)", d.deviationCp / 100.0));
            }
        }
        engineInfo.setText("<html>" + escape(text.toString()) + "</html>");
    }

    private void showEval(int whiteCp, Integer whiteMate, int depth, String pv, GameState position) {
        evalBar.setEval(whiteCp, whiteMate);
        long now = System.currentTimeMillis();
        if (now - lastInfoUpdate < 250) return;
        lastInfoUpdate = now;
        if (!settings.showEngineLine) { engineLine.setText(" "); return; }
        String eval = whiteMate != null ? (whiteMate > 0 ? "#" + whiteMate : "#-" + (-whiteMate)) : formatCp(whiteCp);
        engineLine.setText("<html>Bewertung " + eval + " (Tiefe " + depth + "): " + escape(pvToSan(position, pv, 8)) + "</html>");
    }

    private static String formatCp(int cp) { return String.format("%+.2f", cp / 100.0); }

    private static String pvToSan(GameState position, String pv, int max) {
        if (pv == null || pv.isEmpty()) return "";
        GameState s = position.copy();
        StringBuilder out = new StringBuilder();
        int count = 0;
        for (String uci : pv.trim().split("\\s+")) {
            if (count >= max) { out.append(" ..."); break; }
            Move m = Move.fromUci(uci, s);
            if (m == null) break;
            if (s.getTurn() == Side.WHITE) out.append(s.getFullmoveNumber()).append(". ");
            else if (count == 0) out.append(s.getFullmoveNumber()).append("... ");
            out.append(San.format(s, m)).append(' ');
            s.makeMove(m);
            count++;
        }
        return out.toString().trim();
    }

    private static String escape(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    // ====================================================================== Hintergrundanalyse

    private void maybeStartAnalysis() {
        if (!settings.backgroundAnalysis || engineThinking || hintRunning || pendingMove != null) return;
        if (result.isOver() && isLive()) return;
        if (computerToMove()) return;
        final int generation = ++analysisGeneration;
        final GameState position = currentState().copy();
        Thread t = new Thread(new Runnable() {
            public void run() {
                computer.analyze(position, (cp, mate, depth, pv) -> SwingUtilities.invokeLater(() -> {
                    if (generation == analysisGeneration) showEval(cp, mate, depth, pv, position);
                }));
            }
        }, "analysis");
        t.setDaemon(true);
        t.start();
    }

    private void stopAnalysis() {
        analysisGeneration++;
        computer.stopAnalysis();
    }

    // ====================================================================== Zuruecknehmen und Blaettern

    /** Nimmt den letzten eigenen Zug zurueck (bricht eine laufende KI-Suche ab). */
    private void undo() {
        if (pendingMove != null) { discardPending(); return; }
        cancelEngine();
        if (cursor == 0) { refresh(); return; }
        int target = cursor - 1;
        if (!settings.twoPlayers) {
            // So weit zurueck, bis der Mensch am Zug ist
            while (target > 0 && stateAt(target).getTurn() != humanSide) target--;
            if (stateAt(target).getTurn() != humanSide) target = cursor - 1;
        }
        showPly(target);
        status.setText("Zurueckgenommen - zieh neu, oder Strg+Y zum Wiederholen");
    }

    private void redo() {
        if (pendingMove != null || engineThinking) return;
        if (cursor >= plies.size()) return;
        int target = cursor + 1;
        if (!settings.twoPlayers) {
            while (target < plies.size() && stateAt(target).getTurn() != humanSide) target++;
        }
        showPly(target);
    }

    private void goTo(int ply) {
        if (pendingMove != null) discardPending();
        if (ply < 0 || ply > plies.size() || ply == cursor) return;
        cancelEngine();
        showPly(ply);
    }

    private GameState stateAt(int n) { return n == 0 ? startState : plies.get(n - 1).after; }

    private void showPly(int n) {
        board.cancelAnimation();
        stopAnalysis();
        deselect();
        board.clearArrows();
        cursor = Math.max(0, Math.min(plies.size(), n));
        GameState s = currentState();
        board.setState(s);
        board.setLastMove(cursor == 0 ? null : plies.get(cursor - 1).move);
        if (isLive()) {
            result = s.result();
            restoreClockForCursor();
            if (!result.isOver()) clock.start(); else clock.stop();
        } else {
            clock.stop();
            restoreClockForCursor();
        }
        refresh();
        afterPositionChange();
    }

    private void restoreClockForCursor() {
        long w = cursor == 0 ? initialMs : plies.get(cursor - 1).whiteMs;
        long b = cursor == 0 ? initialMs : plies.get(cursor - 1).blackMs;
        clock.set(w, b, currentState().getTurn());
    }

    // ====================================================================== Aktionen

    private void newGameAsked() {
        if (!plies.isEmpty() && !result.isOver()) {
            int ok = JOptionPane.showConfirmDialog(this, "Laufende Partie abbrechen und neu beginnen?", "Neue Partie",
                    JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;
        }
        humanSide = sideBox.getSelectedIndex() == 1 ? Side.BLACK : Side.WHITE;
        startNewGame();
    }

    private void startNewGame() { startFrom(GameState.initial(), java.util.Collections.<Move>emptyList()); }

    private void startFrom(GameState start, java.util.List<Move> moves) {
        board.cancelAnimation();
        cancelEngine();
        stopAnalysis();
        if (pendingMove != null) discardPending();
        computer.newGame();
        startState = start;
        plies.clear();
        cursor = 0;
        openingName = "";
        lastEngineScore = null;
        result = GameResult.ONGOING;
        deselect();
        board.clearArrows();
        evalBar.reset();
        engineInfo.setText(" ");
        engineLine.setText(" ");
        initialMs = settings.clockMinutes * 60 * 1000L;
        clock.reset(initialMs, settings.incrementSeconds * 1000L);
        GameState s = start.copy();
        for (Move m : moves) {
            String san = San.format(s, m);
            GameState after = s.copy(); after.makeMove(m);
            plies.add(new Ply(m, san, after, initialMs, initialMs, null));
            s = after;
        }
        cursor = plies.size();
        String id = OpeningBook.identify(s);
        if (!id.isEmpty()) openingName = id;
        board.setFlipped(humanSide == Side.BLACK);
        evalBar.setFlipped(humanSide == Side.BLACK);
        board.setState(s);
        board.setLastMove(plies.isEmpty() ? null : plies.get(plies.size() - 1).move);
        result = s.result();
        clock.set(initialMs, initialMs, s.getTurn());
        if (!result.isOver()) clock.start();
        syncControls();
        refresh();
        afterPositionChange();
    }

    private void forceEngineMove() {
        if (pendingMove != null) discardPending();
        if (engineThinking) return;
        if (!isLive()) {
            while (plies.size() > cursor) plies.remove(plies.size() - 1);
            restoreClockForCursor();
            result = currentState().result();
            if (!result.isOver()) clock.start();
        }
        if (result.isOver()) return;
        // Die KI uebernimmt die Seite am Zug
        humanSide = currentState().getTurn().opposite();
        if (settings.twoPlayers) { settings.twoPlayers = false; settingsChanged(); }
        board.setFlipped(humanSide == Side.BLACK);
        evalBar.setFlipped(humanSide == Side.BLACK);
        syncControls();
        startComputer();
    }

    private void switchSides() {
        cancelEngine();
        humanSide = humanSide.opposite();
        board.setFlipped(humanSide == Side.BLACK);
        evalBar.setFlipped(humanSide == Side.BLACK);
        syncControls();
        afterPositionChange();
    }

    private void flipBoard() {
        board.flip();
        evalBar.setFlipped(board.isFlipped());
    }

    private void hint() {
        if (engineThinking || hintRunning || (result.isOver() && isLive())) return;
        stopAnalysis();
        hintRunning = true;
        final int generation = ++engineGeneration;
        final GameState position = currentState().copy();
        status.setText("Suche Tipp ...");
        new SwingWorker<ComputerPlayer.Decision, Void>() {
            protected ComputerPlayer.Decision doInBackground() { return computer.hint(position, 2000); }
            protected void done() {
                if (generation != engineGeneration) return;
                hintRunning = false;
                try {
                    ComputerPlayer.Decision d = get();
                    if (d != null && d.move != null && currentState().positionKey().equals(position.positionKey())) {
                        board.clearArrows();
                        board.addArrow(d.move, new Color(255, 170, 0, 170));
                        String eval = d.mateIn != null ? "Matt in " + Math.abs(d.mateIn) : d.scoreCp == null ? "" : formatCp(d.scoreCp);
                        status.setText("Tipp: " + San.format(position, d.move) + (eval.isEmpty() ? "" : "  (" + eval + ")"));
                    } else refresh();
                } catch (Exception ex) { refresh(); }
                maybeStartAnalysis();
            }
        }.execute();
    }

    private void resign() {
        if (result.isOver() || plies.isEmpty() && cursor == 0 && settings.twoPlayers) return;
        cancelEngine();
        if (!isLive()) goTo(plies.size());
        Side loser = settings.twoPlayers ? currentState().getTurn() : humanSide;
        result = new GameResult(loser == Side.WHITE ? GameResult.Kind.BLACK_WINS : GameResult.Kind.WHITE_WINS,
                loser.displayName() + " hat aufgegeben");
        clock.stop(); stopAnalysis(); refresh();
    }

    private void offerDraw() {
        if (result.isOver() || engineThinking) return;
        int elo = settings.elo();
        int score = lastEngineScore != null ? lastEngineScore : -materialBalance() * (engineSide() == Side.WHITE ? -1 : 1);
        boolean solid = settings.style == PlayStyle.SOLID || settings.opponent == OpponentType.ENGINE;
        boolean accepted = settings.twoPlayers || elo < 1000
                || (elo < 1600 && score <= 150)
                || (plies.size() >= 30 && score <= (solid ? 15 : -80));
        if (accepted) {
            result = new GameResult(GameResult.Kind.DRAW, "Remis vereinbart"); clock.stop(); stopAnalysis(); refresh();
        } else JOptionPane.showMessageDialog(this, settings.style == PlayStyle.SOLID
                ? "Die KI lehnt das Remis ab." : "Die KI lehnt ab - sie will dich mattsetzen.");
    }

    private void loadFen() {
        String fen = JOptionPane.showInputDialog(this, "FEN eingeben:", Fen.encode(currentState()));
        if (fen == null) return;
        try {
            GameState s = Fen.decode(fen);
            startFrom(s, java.util.Collections.<Move>emptyList());
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Ungueltige FEN", JOptionPane.ERROR_MESSAGE); }
    }

    private void importPgn() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            String text = new String(java.nio.file.Files.readAllBytes(chooser.getSelectedFile().toPath()), java.nio.charset.StandardCharsets.UTF_8);
            loadPgnText(text);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "PGN-Fehler", JOptionPane.ERROR_MESSAGE); }
    }

    private void pastePgn() {
        JTextArea area = new JTextArea(12, 50);
        int ok = JOptionPane.showConfirmDialog(this, new JScrollPane(area), "PGN oder Zugfolge einfuegen (z.B. 1.e4 c6 2.d4 d5)",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;
        try { loadPgnText(area.getText()); }
        catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "PGN-Fehler", JOptionPane.ERROR_MESSAGE); }
    }

    private void loadPgnText(String text) {
        GameState[] start = new GameState[1];
        java.util.List<Move> moves = PgnWriter.parse(text, start);
        startFrom(start[0], moves);
    }

    private String pgnText() {
        java.util.List<String> sans = new java.util.ArrayList<String>();
        for (int i = 0; i < plies.size(); i++) sans.add(plies.get(i).san);
        String engine = settings.twoPlayers ? "Spieler" : "KI (" + settings.difficulty.label + ", " + settings.style.name() + ")";
        String white = humanSide == Side.WHITE || settings.twoPlayers ? "Spieler" : engine;
        String black = humanSide == Side.BLACK || settings.twoPlayers ? "Spieler" : engine;
        return PgnWriter.create(startState, sans, white, black, result, openingName);
    }

    private void exportPgn() {
        JFileChooser chooser = new JFileChooser(); chooser.setSelectedFile(new java.io.File("bluej-partie.pgn"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            java.nio.file.Files.write(chooser.getSelectedFile().toPath(), pgnText().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            status.setText("PGN gespeichert");
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "PGN-Fehler", JOptionPane.ERROR_MESSAGE); }
    }

    private void copyToClipboard(String text, String message) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(text), null);
            status.setText(message);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, text); }
    }

    private void showHelp() {
        String text = "<html><body style='width:430px'>"
                + "<h3>Bedienung</h3>"
                + "<b>Ziehen:</b> Figur anklicken und Zielfeld klicken, oder Figur mit der Maus ziehen. Rechtsklick hebt die Auswahl auf.<br>"
                + "<b>Fehlklick?</b> Strg+Z nimmt den Zug zurueck - auch waehrend die KI schon rechnet. Strg+Y stellt ihn wieder her.<br>"
                + "<b>Zug bestaetigen:</b> unter Extras einschalten - dann wird jeder Zug erst mit Enter ausgefuehrt.<br>"
                + "<b>Blaettern:</b> Pfeiltasten, Pos1/Ende oder Klick in die Zugliste. Ziehst du in einer alten Stellung, geht die Partie von dort weiter.<br>"
                + "<b>KI zieht (Strg+M):</b> die KI uebernimmt die Seite, die am Zug ist.<br>"
                + "<b>Zwei Spieler / Analyse:</b> du ziehst fuer beide Seiten, die Bewertung laeuft mit.<br>"
                + "<h3>Gegen andere Bots spielen (z.B. chess.com Maximum)</h3>"
                + "Staerke <i>Maximum</i>, Gegner <i>Engine/Bot</i>. Waehle als deine Farbe die Farbe des fremden Bots, "
                + "gib dessen Zuege hier ein und spiele die Antworten der KI dort nach. Die KI spielt dann ohne Stil-Abweichungen "
                + "und nur korrekte Eroeffnungen, mit voller Stockfish-Staerke und Bedenkzeit nach Uhr.<br>"
                + "<h3>Gegen Menschen</h3>"
                + "Gegner <i>Mensch</i> und Stil <i>Aggressiv</i> oder <i>Gambit-Chaos</i>: die KI spielt seltene Gambits "
                + "(Alien-Gambit, Frankenstein-Dracula, Halasz, Portugiesisch, Brentano ...) und waehlt unter fast gleich guten "
                + "Zuegen den gefaehrlichsten (Opfer, Koenigsangriff, keine Damentausche).<br>"
                + "<h3>Tasten</h3>Strg+N neu, Strg+Z/Y zurueck/vor, Strg+H Tipp, Strg+F drehen, Strg+M KI zieht, "
                + "Strg+L FEN, Strg+O PGN laden, Strg+S PGN speichern, Strg+Komma Einstellungen, F1 Hilfe."
                + "</body></html>";
        JOptionPane.showMessageDialog(this, text, "Hilfe", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showGambits() {
        StringBuilder sb = new StringBuilder("<html><body style='width:520px'>");
        String last = "";
        for (OpeningBook.Line l : OpeningBook.lines()) {
            if (l.error != null || l.name.equals(last)) continue;
            last = l.name;
            sb.append("<b>").append(escape(l.name)).append("</b> (").append(l.side == Side.WHITE ? "Weiss" : "Schwarz")
              .append(", ").append(l.soundness == OpeningBook.Soundness.WILD ? "wild - nur gegen Menschen" : "scharf - auch gegen Engines")
              .append(")<br><code>").append(escape(l.san)).append("</code><br><br>");
        }
        JEditorPane pane = new JEditorPane("text/html", sb.append("</body></html>").toString());
        pane.setEditable(false);
        JScrollPane scroll = new JScrollPane(pane);
        scroll.setPreferredSize(new Dimension(600, 500));
        JOptionPane.showMessageDialog(this, scroll, "Gambits im Eroeffnungsbuch", JOptionPane.PLAIN_MESSAGE);
    }

    // ====================================================================== Anzeige

    private void updateClock() {
        if (!result.isOver() && isLive()) {
            Side flagged = clock.flagged();
            if (flagged != null) {
                cancelEngine();
                Side winner = flagged.opposite();
                GameState s = currentState();
                result = s.hasMatingMaterial(winner)
                        ? new GameResult(winner == Side.WHITE ? GameResult.Kind.WHITE_WINS : GameResult.Kind.BLACK_WINS, "Zeit abgelaufen")
                        : new GameResult(GameResult.Kind.DRAW, "Zeit, aber kein Mattmaterial");
                clock.stop(); stopAnalysis();
                refresh();
            }
        }
        updateClockLabels();
    }

    private void updateClockLabels() {
        whiteClockLabel.setText(clock.text(Side.WHITE));
        blackClockLabel.setText(clock.text(Side.BLACK));
        Side running = currentState().getTurn();
        boolean ticking = clock.isActive() && !result.isOver() && isLive();
        whiteClockLabel.setBackground(ticking && running == Side.WHITE ? new Color(90, 120, 60) : CARD);
        blackClockLabel.setBackground(ticking && running == Side.BLACK ? new Color(90, 120, 60) : CARD);
        if (!clock.isUnlimited()) {
            if (clock.get(Side.WHITE) < 20000) whiteClockLabel.setForeground(new Color(255, 120, 110)); else whiteClockLabel.setForeground(Color.WHITE);
            if (clock.get(Side.BLACK) < 20000) blackClockLabel.setForeground(new Color(255, 120, 110)); else blackClockLabel.setForeground(Color.WHITE);
        }
    }

    private void refresh() {
        GameState state = currentState();
        String engineName = settings.difficulty == Difficulty.CUSTOM ? "KI " + settings.customElo + " Elo" : "KI " + settings.difficulty.label.split(" - ")[0];
        if (settings.twoPlayers) { whiteName.setText("Weiss"); blackName.setText("Schwarz"); }
        else {
            whiteName.setText(humanSide == Side.WHITE ? "Weiss - Du" : "Weiss - " + engineName);
            blackName.setText(humanSide == Side.BLACK ? "Schwarz - Du" : "Schwarz - " + engineName);
        }
        whiteCaptured.setText(symbols(state.capturedByWhite()));
        blackCaptured.setText(symbols(state.capturedByBlack()));
        int balance = materialBalance();
        material.setText(balance == 0 ? "Material: ausgeglichen" : balance > 0 ? "Material: Weiss +" + Math.round(balance / 100.0) : "Material: Schwarz +" + Math.round(-balance / 100.0));
        openingLabel.setText(openingName.isEmpty() ? " " : "Eroeffnung: " + openingName);
        moveModel.fireTableDataChanged();
        if (cursor > 0) {
            int row = moveModel.rowOfPly(cursor);
            if (row >= 0 && row < moveModel.getRowCount()) moveTable.scrollRectToVisible(moveTable.getCellRect(row, 0, true));
        }
        if (pendingMove != null) { /* Text bleibt */ }
        else if (!isLive()) status.setText("<html>Halbzug " + cursor + "/" + plies.size() + " - zieh, um von hier weiterzuspielen<br>(Strg+Y / Pfeil rechts = vor)</html>");
        else if (result.isOver()) status.setText(result.pgnScore() + "  " + result.reason);
        else if (engineThinking) status.setText("KI denkt ...");
        else if (state.isInCheck(state.getTurn())) status.setText(state.getTurn().displayName() + " steht im Schach");
        else status.setText(state.getTurn().displayName() + " am Zug" + (state.getTurn() == humanSide && !settings.twoPlayers ? " (du)" : ""));
        engineStatus.setText(computer.status());
        evalBar.setVisible(settings.showEvalBar);
        if (!settings.showEngineLine) engineLine.setText(" ");
        updateClockLabels();
        board.repaint();
    }

    private String symbols(java.util.List<Piece> pieces) {
        StringBuilder text = new StringBuilder(); for (Piece p : pieces) text.append(p.symbol()); return text.toString();
    }

    private int materialBalance() {
        int balance = 0;
        GameState state = currentState();
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = state.get(r, c); if (p == null || p.getType() == PieceType.KING) continue;
            balance += p.getSide() == Side.WHITE ? p.getType().centipawns() : -p.getType().centipawns();
        }
        return balance;
    }

    /** Zugliste: Spalten Nr. | Weiss | Schwarz. */
    private final class MoveTableModel extends AbstractTableModel {
        private boolean blackStarts() { return startState.getTurn() == Side.BLACK; }
        public int getRowCount() {
            int n = plies.size() + (blackStarts() ? 1 : 0);
            return (n + 1) / 2;
        }
        public int getColumnCount() { return 3; }
        public String getColumnName(int c) { return c == 0 ? "#" : c == 1 ? "Weiss" : "Schwarz"; }
        public boolean isCellEditable(int r, int c) { return false; }
        /** Halbzug-Nummer (1-basiert) einer Zelle, 0 = keine. */
        int plyAt(int row, int col) {
            if (row < 0 || col < 1) return 0;
            int index = row * 2 + (col - 1) - (blackStarts() ? 1 : 0);
            return index >= 0 && index < plies.size() ? index + 1 : 0;
        }
        int rowOfPly(int ply) { return (ply - 1 + (blackStarts() ? 1 : 0)) / 2; }
        public Object getValueAt(int row, int col) {
            if (col == 0) return (startState.getFullmoveNumber() + row) + ".";
            int ply = plyAt(row, col);
            if (ply == 0) return blackStarts() && row == 0 && col == 1 ? "..." : "";
            Ply p = plies.get(ply - 1);
            return p.san + (p.note != null && !p.note.isEmpty() && (p.note.contains("opfer") || p.note.contains("Gambit")) ? "!?" : "");
        }
    }
}
