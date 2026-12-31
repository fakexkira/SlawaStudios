import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Hauptfenster.
 *
 * Bedienung (Auszug):
 *  - Zuege per Klick-Klick oder Ziehen. Waehrend die KI rechnet, kann man einen Vorzug eingeben (rot).
 *  - Rechte Maustaste: Pfeile und Markierungen zeichnen, Vorzug/Auswahl aufheben.
 *  - Strg+Z: Zug zuruecknehmen (auch waehrend die KI rechnet), Strg+Y: wiederholen.
 *  - Pfeiltasten / Klick in Zugliste oder Bewertungsverlauf: durch die Partie blaettern.
 *    Wer in einer alten Stellung zieht, spielt von dort weiter.
 */
final class ChessGame extends JFrame {
    /** Ein Halbzug der Partie mit der Stellung danach und den Uhrzeiten. */
    private static final class Ply {
        final Move move; final String san; final GameState after; final long whiteMs, blackMs; final String note;
        Ply(Move move, String san, GameState after, long whiteMs, long blackMs, String note) {
            this.move = move; this.san = san; this.after = after; this.whiteMs = whiteMs; this.blackMs = blackMs; this.note = note;
        }
        boolean sacrifice() { return note != null && note.toLowerCase().contains("opfer"); }
    }

    private static final Color HINT_ARROW = new Color(255, 170, 0, 190);

    private final Settings settings = withPieceSet(Settings.load());

    private static Settings withPieceSet(Settings s) { Ui.pieceSet = s.pieceSet; return s; }
    private final ComputerPlayer computer = new ComputerPlayer();
    private final BoardPanel board;
    private final EvalBar evalBar = new EvalBar();
    private final PlayerBar topBar = new PlayerBar(), bottomBar = new PlayerBar();
    private final MoveListPanel moveList;
    private final EvalGraph evalGraph;

    // Partie
    private GameState startState = GameState.initial();
    private final java.util.List<Ply> plies = new java.util.ArrayList<Ply>();
    private int cursor;                       // Anzahl angezeigter Halbzuege
    private Side humanSide = Side.WHITE;
    private final ChessClock clock = new ChessClock(10 * 60 * 1000L);
    private long initialMs = 10 * 60 * 1000L;
    private GameResult result = GameResult.ONGOING;
    private boolean resultAnnounced;
    private int selectedRow = -1, selectedCol = -1;
    private Move pendingMove;                 // wartet auf Bestaetigung
    private int[] premove;                    // Vorzug {fr, fc, tr, tc}
    private boolean engineThinking, hintRunning;
    /** Die KI hat Aufgabe angeboten und wartet auf die Antwort. */
    private boolean resignOffered;
    /** Aufgabe abgelehnt: die KI spielt den Rest der Partie im Comeback-Modus (ab diesem Halbzug). */
    private boolean comeback;
    private int comebackPly;
    private int engineGeneration, analysisGeneration;
    private String openingName = "";
    private long lastInfoUpdate;
    private Integer lastEngineScore;          // aus Sicht der KI

    // Seitenleiste
    private final JLabel status = Ui.label(" ", Font.BOLD, 17, Ui.TEXT);
    private final JLabel openingLabel = Ui.label(" ", Font.BOLD, 13, Ui.GOLD);
    private final JLabel configLabel = Ui.label(" ", Font.PLAIN, 12, Ui.MUTED);
    private final JLabel evalLabel = Ui.label("0.00", Font.BOLD, 26, Ui.TEXT);
    private final JLabel depthLabel = Ui.label(" ", Font.PLAIN, 12, Ui.MUTED);
    private final JLabel engineInfo = Ui.label(" ", Font.PLAIN, 12, new Color(0xd6d4ce));
    private final JLabel engineLine = Ui.label(" ", Font.PLAIN, 12, Ui.MUTED);
    private final JLabel engineStatus = Ui.label(" ", Font.PLAIN, 11, Ui.FAINT);
    private final JPanel confirmPanel = new JPanel(new GridLayout(1, 2, 8, 0));
    private final java.util.Map<String, AbstractButton> menuItems = new java.util.HashMap<String, AbstractButton>();
    private JPanel boardArea;

    // Analyse, Coach, Training, Puzzles
    private final Analyzer analyzer = new Analyzer();          // volle Kraft: Analyse, Training, Puzzles
    private final Analyzer coachAnalyzer = new Analyzer();     // Live-Coach: 1 Thread nebenher
    private final java.util.concurrent.ExecutorService coachWorker = java.util.concurrent.Executors.newSingleThreadExecutor(ReviewUi.DAEMON);
    private final ReviewUi.CoachCard coachCard = new ReviewUi.CoachCard(222);
    private Ui.Card engineCard;
    /** Bewertung einer Stellung fuer den Coach (key = positionKey, schuetzt vor veralteten Ergebnissen). */
    private static final class CoachEval { String key; Analyzer.Eval eval, threat; }
    private final java.util.Map<Integer, CoachEval> coachEvals = new java.util.HashMap<Integer, CoachEval>();
    private final java.util.Map<Integer, String> coachRequested = new java.util.HashMap<Integer, String>();
    private final java.util.Map<Integer, Review.PlyInfo> coachInfo = new java.util.HashMap<Integer, Review.PlyInfo>();
    private int coachGeneration;
    private final ReviewUi.ModeBar modeBar = new ReviewUi.ModeBar();
    private final CardLayout modes = new CardLayout();
    private final JPanel modeHolder = new JPanel(modes);
    private ReviewView reviewView;
    private TrainingView trainingView;
    private PuzzleView puzzleView;
    private String mode = "";
    private boolean clockPausedByMode;
    private Ui.FlatButton sandboxButton;
    /** Gesicherte Partie waehrend einer Was-waere-wenn-Variante (null = keine Variante aktiv). */
    private Sandbox sandbox;
    private static final class Sandbox {
        GameState start; java.util.List<Ply> plies; int cursor; Side human; boolean twoPlayers;
        long whiteMs, blackMs; boolean clockActive; GameResult result; boolean announced; String opening;
    }

    static void launch() {
        SwingUtilities.invokeLater(() -> {
            Ui.install();
            new ChessGame().setVisible(true);
        });
    }

    ChessGame() {
        super("BlueJ Chess");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(980, 680));
        setSize(Math.min(1400, (int) (screen.width * 0.9)), Math.min(900, (int) (screen.height * 0.9)));
        setLocationRelativeTo(null);
        setIconImage(appIcon());
        computer.configure(settings);

        board = new BoardPanel(currentState(), settings, new BoardPanel.SquareListener() {
            public void clicked(int row, int col) { squareClicked(row, col); }
            public void dropped(int fr, int fc, int tr, int tc) { squareDropped(fr, fc, tr, tc); }
            public boolean canDrag(int row, int col) { return canMovePiece(row, col); }
            public void rightClicked() { clearPremove(); deselect(); }
        });
        moveList = new MoveListPanel(this::goTo);
        evalGraph = new EvalGraph(this::goTo);

        JPanel content = new JPanel(new BorderLayout(14, 0));
        content.setBackground(Ui.BG);
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 14));
        content.add(createBoardArea(), BorderLayout.CENTER);
        content.add(createSidebar(), BorderLayout.EAST);
        analyzer.configure(settings, false);
        coachAnalyzer.configure(settings, true);
        reviewView = new ReviewView(reviewHost());
        trainingView = new TrainingView(trainingHost());
        puzzleView = new PuzzleView(new PuzzleView.Host() {
            public Analyzer analyzer() { return analyzer; }
            public Settings settings() { return settings; }
        });
        modeHolder.add(content, "play");
        modeHolder.add(reviewView, "review");
        modeHolder.add(trainingView, "train");
        modeHolder.add(puzzleView, "puzzle");
        modeBar.onSelect(i -> setMode(new String[]{"play", "review", "train", "puzzle"}[i]));
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Ui.BG);
        root.add(modeBar, BorderLayout.NORTH);
        root.add(modeHolder, BorderLayout.CENTER);
        setContentPane(root);
        setJMenuBar(createMenuBar());
        installKeyBindings();

        new Timer(100, e -> updateClock()).start();
        addWindowListener(new WindowAdapter() {
            public void windowClosed(WindowEvent e) { if (sandbox != null) settings.twoPlayers = sandbox.twoPlayers; settings.save(); computer.close(); analyzer.close(); coachAnalyzer.close(); }
        });
        startNewGame();
        // Stockfish (nur wenn eingeschaltet) im Hintergrund starten, damit der erste Zug nicht wartet
        Thread warm = new Thread(() -> {
            if (settings.useStockfish) { computer.hasStockfish(); analyzer.hasStockfish(); }
            SwingUtilities.invokeLater(() -> { refresh(); maybeStartAnalysis(); });
        }, "stockfish-start");
        warm.setDaemon(true);
        warm.start();
    }

    private static Image appIcon() {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics(); Ui.aa(g);
        g.setColor(Ui.ACCENT); g.fillRoundRect(0, 0, 64, 64, 16, 16);
        Ui.drawPiece(g, PieceType.KNIGHT, Side.WHITE, 6, 6, 52, true);
        g.dispose();
        return img;
    }

    // ====================================================================== Aufbau der Oberflaeche

    /** Brett mit Bewertungsbalken und den beiden Spielerleisten, immer quadratisch und zentriert. */
    private JPanel createBoardArea() {
        boardArea = new JPanel(null) {
            public void doLayout() {
                int W = getWidth(), H = getHeight(), barH = 54, gap = 6;
                int evalW = settings.showEvalBar ? 34 : 0;
                int size = Math.min(W - evalW, H - 2 * (barH + gap));
                size = Math.max(160, size / 8 * 8) + 2;
                int x = evalW + (W - evalW - size) / 2;
                int y = (H - (size + 2 * (barH + gap))) / 2;
                topBar.setBounds(x, y, size, barH);
                board.setBounds(x, y + barH + gap, size, size);
                bottomBar.setBounds(x, y + barH + gap + size + gap, size, barH);
                evalBar.setBounds(x - evalW, y + barH + gap + 1, 24, size - 2);
                evalBar.setVisible(settings.showEvalBar);
            }
        };
        boardArea.setOpaque(false);
        boardArea.add(topBar); boardArea.add(board); boardArea.add(bottomBar); boardArea.add(evalBar);
        boardArea.setPreferredSize(new Dimension(760, 760));
        return boardArea;
    }

    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout(0, 10));
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(392, 700));

        // ---- Kopf: Status, Eroeffnung, aktuelle Einstellungen
        Ui.Card head = new Ui.Card(null, Ui.PANEL);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        for (JComponent c : new JComponent[]{status, openingLabel, configLabel}) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(status); head.add(Box.createVerticalStrut(4)); head.add(openingLabel); head.add(Box.createVerticalStrut(6)); head.add(configLabel);
        configLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        configLabel.setToolTipText("Klicken: neue Partie mit anderen Einstellungen");
        configLabel.addMouseListener(new MouseAdapter() { public void mousePressed(MouseEvent e) { newGameAsked(); } });

        // ---- Engine
        Ui.Card engine = new Ui.Card(new BorderLayout(0, 6), Ui.PANEL);
        engineCard = engine;
        engine.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JPanel evalRow = new JPanel(new BorderLayout(10, 0)); evalRow.setOpaque(false);
        evalRow.add(evalLabel, BorderLayout.WEST);
        JPanel depthBox = new JPanel(new GridLayout(2, 1)); depthBox.setOpaque(false);
        depthBox.add(depthLabel); depthBox.add(engineStatus);
        evalRow.add(depthBox, BorderLayout.CENTER);
        engine.add(evalRow, BorderLayout.NORTH);
        JPanel lines = new JPanel(new GridLayout(2, 1, 0, 2)); lines.setOpaque(false);
        lines.add(engineInfo); lines.add(engineLine);
        engine.add(lines, BorderLayout.CENTER);

        JPanel north = new JPanel(); north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        head.setAlignmentX(Component.LEFT_ALIGNMENT); engine.setAlignmentX(Component.LEFT_ALIGNMENT);
        coachCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        north.add(head); north.add(Box.createVerticalStrut(10)); north.add(coachCard); north.add(Box.createVerticalStrut(10)); north.add(engine);
        side.add(north, BorderLayout.NORTH);

        // ---- Zugliste
        Ui.Card moves = new Ui.Card(new BorderLayout(), Ui.CARD);
        moves.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));
        JLabel movesTitle = Ui.label("  ZUEGE", Font.BOLD, 11, Ui.MUTED);
        movesTitle.setBorder(BorderFactory.createEmptyBorder(2, 8, 6, 0));
        moves.add(movesTitle, BorderLayout.NORTH);
        moves.add(Ui.scroll(moveList), BorderLayout.CENTER);
        side.add(moves, BorderLayout.CENTER);

        // ---- Unten: Verlauf, Navigation, Aktionen
        JPanel south = new JPanel(); south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        evalGraph.setAlignmentX(Component.LEFT_ALIGNMENT);
        evalGraph.setMaximumSize(new Dimension(2000, 74));
        south.add(evalGraph);
        south.add(Box.createVerticalStrut(8));

        JPanel nav = new JPanel(new GridLayout(1, 4, 6, 0)); nav.setOpaque(false);
        nav.add(button("", Ui.Glyph.FIRST, Ui.Kind.NORMAL, "Zum Anfang (Pos1)", e -> goTo(0)));
        nav.add(button("", Ui.Glyph.PREV, Ui.Kind.NORMAL, "Zurueck blaettern (Pfeil links)", e -> goTo(cursor - 1)));
        nav.add(button("", Ui.Glyph.NEXT, Ui.Kind.NORMAL, "Vor blaettern (Pfeil rechts)", e -> goTo(cursor + 1)));
        nav.add(button("", Ui.Glyph.LAST, Ui.Kind.NORMAL, "Zur aktuellen Stellung (Ende)", e -> goTo(plies.size())));

        confirmPanel.setOpaque(false);
        confirmPanel.add(button("Ausfuehren", Ui.Glyph.CHECK, Ui.Kind.PRIMARY, "Zug ausfuehren (Enter)", e -> confirmPending()));
        confirmPanel.add(button("Verwerfen", Ui.Glyph.CROSS, Ui.Kind.NORMAL, "Zug verwerfen (Esc)", e -> discardPending()));
        confirmPanel.setVisible(false);

        JPanel row1 = new JPanel(new GridLayout(1, 4, 6, 0)); row1.setOpaque(false);
        row1.add(button("Zurueck", Ui.Glyph.UNDO, Ui.Kind.NORMAL, "Zug zuruecknehmen (Strg+Z) - auch waehrend die KI rechnet", e -> undo()));
        row1.add(button("Vor", Ui.Glyph.REDO, Ui.Kind.NORMAL, "Zurueckgenommenen Zug wiederholen (Strg+Y)", e -> redo()));
        row1.add(button("Tipp", Ui.Glyph.HINT, Ui.Kind.NORMAL, "Besten Zug zeigen (Strg+H)", e -> hint()));
        row1.add(button("Drehen", Ui.Glyph.FLIP, Ui.Kind.NORMAL, "Brett drehen (Strg+F)", e -> flipBoard()));
        JPanel row3 = new JPanel(new GridLayout(1, 2, 6, 0)); row3.setOpaque(false);
        row3.add(button("KI-Zug aendern", Ui.Glyph.ROBOT, Ui.Kind.NORMAL,
                "Letzten KI-Zug zuruecknehmen und selbst einen anderen Zug fuer die KI setzen (Strg+E)", e -> editAiMove()));
        row3.add(sandboxButton = button("Variante", Ui.Glyph.PLAY, Ui.Kind.NORMAL,
                "Was waere wenn: beide Seiten frei ziehen, Bewertung live - danach zurueck zur Partie (Strg+B)", e -> toggleSandbox()));
        JPanel row2 = new JPanel(new GridLayout(1, 4, 6, 0)); row2.setOpaque(false);
        row2.add(button("Remis", Ui.Glyph.HALF, Ui.Kind.NORMAL, "Remis anbieten", e -> offerDraw()));
        row2.add(button("Aufgeben", Ui.Glyph.FLAG, Ui.Kind.DANGER, "Partie aufgeben", e -> resign()));
        row2.add(button("", Ui.Glyph.GEAR, Ui.Kind.NORMAL, "Einstellungen (Strg+Komma)", e -> openSettings()));
        final Ui.FlatButton more = button("", Ui.Glyph.MENU, Ui.Kind.NORMAL, "Mehr: FEN, PGN, Seiten tauschen ...", null);
        more.addActionListener(e -> moreMenu().show(more, 0, more.getHeight()));
        row2.add(more);
        Ui.FlatButton newGame = button("Neue Partie", Ui.Glyph.PLUS, Ui.Kind.PRIMARY, "Neue Partie (Strg+N)", e -> newGameAsked());

        for (JComponent c : new JComponent[]{nav, confirmPanel, row1, row3, row2, newGame}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(2000, c == newGame ? 48 : 40));
        }
        south.add(nav); south.add(Box.createVerticalStrut(8));
        south.add(confirmPanel); south.add(Box.createVerticalStrut(6));
        south.add(row1); south.add(Box.createVerticalStrut(6));
        south.add(row3); south.add(Box.createVerticalStrut(6));
        south.add(row2); south.add(Box.createVerticalStrut(10));
        south.add(newGame);
        side.add(south, BorderLayout.SOUTH);
        return side;
    }

    private Ui.FlatButton button(String text, Ui.Glyph glyph, Ui.Kind kind, String tip, ActionListener l) {
        Ui.FlatButton b = new Ui.FlatButton(text, glyph, kind, tip);
        if (l != null) b.addActionListener(l);
        return b;
    }

    private JPopupMenu moreMenu() {
        JPopupMenu m = new JPopupMenu();
        addItem(m, "Partie analysieren", e -> openReview());
        JCheckBoxMenuItem coachItem = new JCheckBoxMenuItem("Live-Coach", settings.coach);
        coachItem.addActionListener(e -> setCoach(coachItem.isSelected()));
        m.add(coachItem);
        m.addSeparator();
        addItem(m, "KI-Zug aendern", e -> editAiMove());
        addItem(m, sandbox == null ? "Variante ausprobieren (Was waere wenn)" : "Zurueck zur Partie", e -> toggleSandbox());
        addItem(m, "Computer zieht jetzt fuer die Seite am Zug", e -> forceEngineMove());
        addItem(m, "Seiten tauschen", e -> switchSides());
        JCheckBoxMenuItem two = new JCheckBoxMenuItem("Zwei Spieler / Analyse", settings.twoPlayers);
        two.addActionListener(e -> { settings.twoPlayers = two.isSelected(); settingsChanged(); afterPositionChange(); });
        m.add(two);
        m.addSeparator();
        addItem(m, "FEN laden ...", e -> loadFen());
        addItem(m, "FEN kopieren", e -> copyToClipboard(Fen.encode(currentState()), "FEN kopiert"));
        addItem(m, "PGN laden ...", e -> importPgn());
        addItem(m, "PGN einfuegen ...", e -> pastePgn());
        addItem(m, "PGN speichern ...", e -> exportPgn());
        addItem(m, "PGN kopieren", e -> copyToClipboard(pgnText(), "PGN kopiert"));
        m.addSeparator();
        addItem(m, "Gambits im Buch", e -> showGambits());
        addItem(m, "Hilfe und Tastenkuerzel", e -> showHelp());
        return m;
    }

    private static void addItem(JPopupMenu m, String text, ActionListener l) {
        JMenuItem i = new JMenuItem(text); i.addActionListener(l); m.add(i);
    }

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();
        int mask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenu game = new JMenu("Partie");
        item(game, "Neue Partie ...", KeyStroke.getKeyStroke(KeyEvent.VK_N, mask), e -> newGameAsked());
        item(game, "Revanche (gleiche Einstellungen, Farben getauscht)", null, e -> { humanSide = humanSide.opposite(); startNewGame(); });
        game.addSeparator();
        item(game, "Zug zuruecknehmen", KeyStroke.getKeyStroke(KeyEvent.VK_Z, mask), e -> undo());
        item(game, "Zug wiederholen", KeyStroke.getKeyStroke(KeyEvent.VK_Y, mask), e -> redo());
        item(game, "Zum Anfang", null, e -> goTo(0));
        item(game, "Zur aktuellen Stellung", null, e -> goTo(plies.size()));
        game.addSeparator();
        item(game, "KI-Zug aendern", KeyStroke.getKeyStroke(KeyEvent.VK_E, mask), e -> editAiMove());
        item(game, "Variante ausprobieren / zurueck zur Partie", KeyStroke.getKeyStroke(KeyEvent.VK_B, mask), e -> toggleSandbox());
        item(game, "Computer zieht jetzt", KeyStroke.getKeyStroke(KeyEvent.VK_M, mask), e -> forceEngineMove());
        item(game, "Seiten tauschen", null, e -> switchSides());
        check(game, "twoPlayers", "Zwei Spieler / Analyse (KI zieht nicht)", settings.twoPlayers, e -> {
            settings.twoPlayers = sel(e); settingsChanged(); afterPositionChange();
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
        JMenu tempo = new JMenu("KI-Tempo");
        ButtonGroup gt = new ButtonGroup();
        for (int i = 0; i < Settings.TEMPO_NAMES.length; i++) {
            final int idx = i;
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(Settings.TEMPO_NAMES[i]);
            r.addActionListener(e -> { settings.tempo = idx; settingsChanged(); });
            gt.add(r); tempo.add(r); menuItems.put("tempo." + i, r);
        }
        ai.add(tempo);
        JMenu style = new JMenu("Stil");
        ButtonGroup g2 = new ButtonGroup();
        for (final PlayStyle s : PlayStyle.values()) {
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(s.label);
            r.setToolTipText("<html><body style='width:320px'>" + s.description + "</body></html>");
            r.addActionListener(e -> { settings.style = s; settingsChanged(); });
            g2.add(r); style.add(r); menuItems.put("style." + s.name(), r);
            if (s == PlayStyle.GAMBIT_CHAOS) style.addSeparator();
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
        check(ai, "useBook", "Gambit-Eroeffnungsbuch benutzen", settings.useBook, e -> { settings.useBook = sel(e); settingsChanged(); });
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
        check(ai, "backgroundAnalysis", "Analyse auf Gegnerzeit (Bewertung live)", settings.backgroundAnalysis, e -> {
            settings.backgroundAnalysis = sel(e); settingsChanged();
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
        JMenu pieces = new JMenu("Figuren");
        ButtonGroup gPieces = new ButtonGroup();
        for (int i = 0; i < Settings.PIECE_SET_NAMES.length; i++) {
            final int idx = i;
            JRadioButtonMenuItem r = new JRadioButtonMenuItem(Settings.PIECE_SET_NAMES[i]);
            r.addActionListener(e -> { settings.pieceSet = idx; settingsChanged(); });
            gPieces.add(r); pieces.add(r); menuItems.put("pieces." + i, r);
        }
        view.add(pieces);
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

        JMenu learn = new JMenu("Lernen");
        item(learn, "Partie analysieren", KeyStroke.getKeyStroke(KeyEvent.VK_R, mask), e -> openReview());
        item(learn, "Eroeffnungstraining", KeyStroke.getKeyStroke(KeyEvent.VK_T, mask), e -> setMode("train"));
        item(learn, "Puzzles", KeyStroke.getKeyStroke(KeyEvent.VK_P, mask), e -> setMode("puzzle"));
        learn.addSeparator();
        check(learn, "coach", "Live-Coach: erklaert Zuege waehrend der Partie", settings.coach, e -> setCoach(sel(e)));
        item(learn, "Zurueck zur Partie", null, e -> setMode("play"));
        bar.add(learn);

        JMenu extras = new JMenu("Extras");
        item(extras, "Einstellungen ...", KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, mask), e -> openSettings());
        check(extras, "sound", "Klaenge", settings.sound, e -> { settings.sound = sel(e); settingsChanged(); });
        check(extras, "premoves", "Vorzuege erlauben (waehrend die KI rechnet)", settings.premoves, e -> { settings.premoves = sel(e); settingsChanged(); });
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

    private void item(JMenu menu, String text, KeyStroke key, ActionListener l) {
        JMenuItem i = new JMenuItem(text);
        if (key != null) i.setAccelerator(key);
        i.addActionListener(l);
        menu.add(i);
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
        bind(im, am, "LEFT", "back", () -> key("back"));
        bind(im, am, "RIGHT", "forward", () -> key("forward"));
        bind(im, am, "HOME", "start", () -> key("start"));
        bind(im, am, "END", "end", () -> key("end"));
        bind(im, am, "ENTER", "confirm", () -> key("confirm"));
        bind(im, am, "ESCAPE", "escape", () -> key("escape"));
    }

    /** Tasten gehen an die gerade sichtbare Ansicht. */
    private void key(String k) {
        if (mode.equals("review")) { reviewView.key(k); return; }
        if (mode.equals("train")) { trainingView.key(k); return; }
        if (mode.equals("puzzle")) { puzzleView.key(k); return; }
        switch (k) {
            case "back": goTo(cursor - 1); break;
            case "forward": goTo(cursor + 1); break;
            case "start": goTo(0); break;
            case "end": goTo(plies.size()); break;
            case "confirm": confirmPending(); break;
            default:
                if (pendingMove != null) discardPending();
                else { clearPremove(); deselect(); board.clearArrows(); board.clearUserMarks(); board.hideResult(); }
        }
    }

    private void bind(InputMap im, ActionMap am, String key, String name, final Runnable r) {
        im.put(KeyStroke.getKeyStroke(key), name);
        am.put(name, new AbstractAction() { public void actionPerformed(ActionEvent e) { r.run(); } });
    }

    /** Uebertraegt die Einstellungen in alle Menues. */
    private void syncControls() {
        setSelected("diff." + settings.difficulty.name(), true);
        setSelected("tempo." + settings.tempo, true);
        setSelected("style." + settings.style.name(), true);
        setSelected("opp." + settings.opponent.name(), true);
        setSelected("gambit." + settings.preferredGambit, true);
        setSelected("theme." + settings.theme, true);
        setSelected("pieces." + settings.pieceSet, true);
        Ui.pieceSet = settings.pieceSet;
        setSelected("anim." + settings.animationMs, true);
        for (String k : new String[]{"useBook", "backgroundAnalysis", "twoPlayers", "showCoordinates", "showLegalMoves",
                "showLastMove", "showEvalBar", "showEngineLine", "confirmMoves", "autoQueen", "sound", "premoves", "coach"}) {
            boolean v;
            switch (k) {
                case "useBook": v = settings.useBook; break;
                case "backgroundAnalysis": v = settings.backgroundAnalysis; break;
                case "twoPlayers": v = settings.twoPlayers; break;
                case "showCoordinates": v = settings.showCoordinates; break;
                case "showLegalMoves": v = settings.showLegalMoves; break;
                case "showLastMove": v = settings.showLastMove; break;
                case "showEvalBar": v = settings.showEvalBar; break;
                case "showEngineLine": v = settings.showEngineLine; break;
                case "confirmMoves": v = settings.confirmMoves; break;
                case "autoQueen": v = settings.autoQueen; break;
                case "sound": v = settings.sound; break;
                case "coach": v = settings.coach; break;
                default: v = settings.premoves;
            }
            setSelected(k, v);
        }
        if (boardArea != null) boardArea.revalidate();
    }

    private void setSelected(String key, boolean value) {
        AbstractButton b = menuItems.get(key);
        if (b != null) b.setSelected(value);
    }

    private void settingsChanged() {
        syncControls();
        board.setSettings(settings);
        computer.configure(settings);
        analyzer.configure(settings, false);
        coachAnalyzer.configure(settings, true);
        settings.save();
        if (boardArea != null) { boardArea.doLayout(); boardArea.repaint(); }
        refresh();
        getRootPane().repaint();
    }

    private void askCustomElo() {
        SpinnerNumberModel model = new SpinnerNumberModel(Math.max(300, Math.min(3190, settings.customElo)), 300, 3190, 50);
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
                else board.toast("Neue Bedenkzeit gilt ab der naechsten Partie");
            }
        } else syncControls();
    }

    private static Side sideOfLine(String name) {
        for (OpeningBook.Line l : OpeningBook.lines()) if (l.name.equals(name)) return l.side;
        return Side.WHITE;
    }

    // ====================================================================== Partiezustand

    private GameState currentState() { return cursor == 0 ? startState : plies.get(cursor - 1).after; }
    private GameState stateAt(int n) { return n == 0 ? startState : plies.get(n - 1).after; }
    private boolean isLive() { return cursor == plies.size(); }
    private Side engineSide() { return humanSide.opposite(); }

    private boolean computerToMove() {
        return !settings.twoPlayers && isLive() && !result.isOver() && !resignOffered && currentState().getTurn() == engineSide();
    }

    private boolean premoveAllowed() {
        return settings.premoves && engineThinking && isLive() && !settings.twoPlayers && !result.isOver() && pendingMove == null;
    }

    private boolean humanMayMove() {
        if (result.isOver() && isLive()) return false;
        if (engineThinking || pendingMove != null) return false;
        if (settings.twoPlayers || !isLive()) return true;   // im Blaettermodus darf man von hier weiterspielen
        return currentState().getTurn() == humanSide;
    }

    private boolean canMovePiece(int row, int col) {
        Piece p = currentState().get(row, col);
        if (p == null) return false;
        if (premoveAllowed()) return p.getSide() == humanSide;
        return humanMayMove() && p.getSide() == currentState().getTurn();
    }

    private void squareClicked(int row, int col) {
        if (premoveAllowed()) { premoveClick(row, col); return; }
        if (!humanMayMove()) return;
        GameState state = currentState();
        Piece piece = state.get(row, col);
        if (selectedRow < 0) {
            if (piece != null && piece.getSide() == state.getTurn()) select(row, col);
            return;
        }
        if (row == selectedRow && col == selectedCol) return;
        if (piece != null && piece.getSide() == state.getTurn()) { select(row, col); return; }
        int fr = selectedRow, fc = selectedCol;
        deselect();
        tryHumanMove(fr, fc, row, col);
    }

    private void premoveClick(int row, int col) {
        Piece piece = currentState().get(row, col);
        if (selectedRow < 0 || (piece != null && piece.getSide() == humanSide && (row != selectedRow || col != selectedCol))) {
            if (piece != null && piece.getSide() == humanSide) {
                selectedRow = row; selectedCol = col;
                board.setSelection(row, col, java.util.Collections.<Move>emptyList());
            }
            return;
        }
        if (row == selectedRow && col == selectedCol) return;
        setPremove(selectedRow, selectedCol, row, col);
    }

    private void squareDropped(int fr, int fc, int tr, int tc) {
        if (premoveAllowed()) { setPremove(fr, fc, tr, tc); return; }
        if (!humanMayMove()) return;
        deselect();
        tryHumanMove(fr, fc, tr, tc);
    }

    private void setPremove(int fr, int fc, int tr, int tc) {
        deselect();
        premove = new int[]{fr, fc, tr, tc};
        board.setPremove(premove);
    }

    private void clearPremove() {
        if (premove == null) return;
        premove = null;
        board.setPremove(null);
    }

    /** Nach dem KI-Zug: gespeicherten Vorzug ausfuehren, falls er jetzt legal ist. */
    private boolean tryExecutePremove() {
        if (premove == null) return false;
        int[] p = premove;
        clearPremove();
        if (!isLive() || result.isOver() || currentState().getTurn() != humanSide) return false;
        Move chosen = null;
        for (Move m : currentState().legalMovesFrom(p[0], p[1]))
            if (m.toRow == p[2] && m.toCol == p[3] && (chosen == null || m.promotion == PieceType.QUEEN)) chosen = m;
        if (chosen == null) { board.toast("Vorzug nicht moeglich - verworfen"); return false; }
        commitMove(chosen, null);
        return true;
    }

    private void tryHumanMove(int fr, int fc, int tr, int tc) {
        final GameState state = currentState();
        final java.util.List<Move> candidates = new java.util.ArrayList<Move>();
        for (Move m : state.legalMovesFrom(fr, fc)) if (m.toRow == tr && m.toCol == tc) candidates.add(m);
        if (candidates.isEmpty()) {
            if (state.get(fr, fc) != null && settings.sound) Sound.play(Sound.Effect.ILLEGAL);
            return;
        }
        if (candidates.size() > 1 && !settings.autoQueen) {
            board.setInputEnabled(false);
            board.showPromotion(tr, tc, state.getTurn(), type -> {
                board.setInputEnabled(true);
                if (type == null) { refresh(); return; }
                for (Move m : candidates) if (m.promotion == type) proceedHumanMove(state, m);
            });
            return;
        }
        Move move = candidates.get(0);
        for (Move m : candidates) if (m.promotion == PieceType.QUEEN) move = m;
        proceedHumanMove(state, move);
    }

    private void proceedHumanMove(GameState state, Move move) {
        if (settings.confirmMoves) {
            pendingMove = move;
            GameState preview = state.copy(); preview.makeMove(move);
            board.setState(preview);
            board.setPendingHighlight(move);
            board.setInputEnabled(false);
            confirmPanel.setVisible(true);
            status.setText("Zug " + San.format(state, move) + " ausfuehren?");
            return;
        }
        commitMove(move, null);
    }

    private void confirmPending() {
        if (pendingMove == null) return;
        Move m = pendingMove;
        pendingMove = null;
        confirmPanel.setVisible(false);
        board.setPendingHighlight(null);
        board.setState(currentState());
        board.setInputEnabled(true);
        commitMove(m, null);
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

    /** Fuehrt einen Zug aus. Im Blaettermodus wird der Rest der Partie verworfen. */
    private void commitMove(Move move, String note) {
        if (move == null) return;
        stopAnalysis();
        board.clearArrows();
        board.hideResult();
        if (!isLive()) {
            // Ab hier weiterspielen: spaetere Zuege verwerfen, Uhr auf den Stand dieser Stellung
            while (plies.size() > cursor) plies.remove(plies.size() - 1);
            evalGraph.truncate(cursor);
            coachTruncate(cursor);
            restoreClockForCursor();
            if (result.isOver()) { result = GameResult.ONGOING; resultAnnounced = false; }
            if (!clock.isActive()) clock.start();
        }
        GameState before = currentState();
        Piece animated = before.get(move.fromRow, move.fromCol).copy();
        boolean capture = before.get(move.toRow, move.toCol) != null || move.enPassant;
        String san = San.format(before, move);
        GameState after = before.copy();
        after.makeMove(move);
        clock.moveMade(before.getTurn());
        plies.add(new Ply(move, san, after, clock.get(Side.WHITE), clock.get(Side.BLACK), note));
        cursor = plies.size();
        String id = identifyOpening(after);
        if (!id.isEmpty()) openingName = id;
        board.setLastMove(move); board.setState(after); board.setInputEnabled(false);
        result = after.result();
        if (result.isOver()) clock.stop();
        if (settings.sound && !result.isOver()) {
            if (after.isInCheck(after.getTurn())) Sound.play(Sound.Effect.CHECK);
            else if (move.castle) Sound.play(Sound.Effect.CASTLE);
            else if (capture) Sound.play(Sound.Effect.CAPTURE);
            else Sound.play(Sound.Effect.MOVE);
        }
        refresh();
        board.animate(animated, move, this::afterPositionChange);
    }

    /** Entscheidet nach jeder Aenderung, wer jetzt dran ist. */
    private void afterPositionChange() {
        board.setInputEnabled(true);
        coachTick();
        if (result.isOver() && isLive()) { refresh(); stopAnalysis(); announceResult(); return; }
        if (premove != null && tryExecutePremove()) return;
        if (computerToMove() && !engineThinking && pendingMove == null) startComputer();
        else { refresh(); maybeStartAnalysis(); }
    }

    private void announceResult() {
        if (resultAnnounced || !result.isOver()) return;
        resultAnnounced = true;
        if (settings.sound) Sound.play(Sound.Effect.END);
        String title;
        if (result.kind == GameResult.Kind.DRAW) title = "Remis";
        else {
            Side winner = result.kind == GameResult.Kind.WHITE_WINS ? Side.WHITE : Side.BLACK;
            if (settings.twoPlayers) title = winner.displayName() + " gewinnt";
            else title = winner == humanSide ? "Du hast gewonnen!" : "Die KI gewinnt";
        }
        board.showResult(title, result.reason + "  (" + result.pgnScore() + ")", new String[]{"Analyse", "Neue Partie", "Revanche"}, i -> {
            if (i == 0) openReview();
            else if (i == 1) newGameAsked();
            else { humanSide = humanSide.opposite(); startNewGame(); }
        });
    }

    private void startComputer() {
        stopAnalysis();
        engineThinking = true;
        final int generation = ++engineGeneration;
        final GameState position = currentState().copy();
        final Settings snapshot = settings.copy();
        snapshot.swindle = comeback;
        final long w = clock.get(Side.WHITE), b = clock.get(Side.BLACK), inc = clock.increment();
        final boolean unlimited = clock.isUnlimited();
        refresh();
        SwingWorker<Decision, Void> worker = new SwingWorker<Decision, Void>() {
            protected Decision doInBackground() {
                return computer.choose(position, snapshot, w, b, inc, unlimited, (cp, mate, depth, pv) ->
                        SwingUtilities.invokeLater(() -> { if (generation == engineGeneration) showEval(cp, mate, depth, pv, position); }));
            }
            protected void done() {
                if (generation != engineGeneration) return;   // abgebrochen (Zuruecknehmen, neue Partie, ...)
                engineThinking = false;
                Decision d;
                try { d = get(); }
                catch (Exception ex) { status.setText("KI-Fehler: " + ex.getMessage()); refresh(); return; }
                if (d == null || d.move == null || result.isOver() || !isLive()) { refresh(); return; }
                if (d.resign && snapshot.allowResign && !comeback) { offerResign(d); return; }
                describeDecision(d, position);
                if (d.taunt != null) botBar().say(d.taunt); else botBar().clearSpeech();   // alte Blase nicht stehen lassen
                if (d.scoreCp != null) lastEngineScore = d.scoreCp;
                commitMove(d.move, d.note);
            }
        };
        worker.execute();
    }

    /**
     * Die KI steht klar verloren und bietet die Aufgabe an. Annehmen = Sieg. Weiterspielen = Comeback-Modus:
     * die KI sucht ab jetzt nach Fallen, Patt und Dauerschach, um die Partie doch noch zu drehen.
     */
    private void offerResign(Decision d) {
        resignOffered = true;
        clock.stop();
        String why = resignReason(d);
        engineInfo.setText("<html>" + escape("Die KI bietet Aufgabe an: " + why + "  |  Weiterspielen = Comeback-Modus") + "</html>");
        botBar().say("Ich stehe verloren. Aufgabe annehmen - oder soll ich das Comeback suchen?");
        refresh();
        board.showQuestion("Die KI bietet Aufgabe an", why,
                new String[]{"Annehmen", "Weiterspielen"}, i -> {
                    resignOffered = false;
                    if (!isLive() || result.isOver()) { refresh(); return; }
                    if (i == 0) botResigns(d);
                    else declineResign();
                });
    }

    private void declineResign() {
        comeback = true;
        comebackPly = cursor;
        botBar().say("Na gut. Dann suche ich das krasseste Comeback.");
        engineInfo.setText("<html>" + escape("Comeback-Modus: die KI sucht Fallen, Patt und Dauerschach") + "</html>");
        board.toast("Comeback-Modus aktiv");
        clock.start();
        afterPositionChange();
    }

    private static String resignReason(Decision d) {
        return d.mateIn != null && d.mateIn < 0 ? "Matt in " + (-d.mateIn) + " ist nicht mehr abzuwenden"
                : d.scoreCp != null ? String.format("Stellung verloren (%+.1f)", d.scoreCp / 100.0) : "Stellung verloren";
    }

    /** Die KI gibt auf (angebotene Aufgabe angenommen). */
    private void botResigns(Decision d) {
        Side loser = engineSide();
        String why = resignReason(d);
        engineInfo.setText("<html>" + escape("Die KI gibt auf: " + why) + "</html>");
        botBar().say("Gut gespielt - ich gebe auf.");
        result = new GameResult(loser == Side.WHITE ? GameResult.Kind.BLACK_WINS : GameResult.Kind.WHITE_WINS,
                "KI gibt auf (" + why + ")");
        clock.stop(); stopAnalysis(); refresh(); announceResult();
    }

    private void cancelEngine() {
        if (engineThinking) { engineGeneration++; engineThinking = false; computer.cancel(); }
        if (hintRunning) { hintRunning = false; engineGeneration++; computer.cancel(); }
    }

    private void describeDecision(Decision d, GameState position) {
        StringBuilder text = new StringBuilder();
        if (d.source.equals("Buch")) {
            text.append("Buchzug: ").append(d.opening).append(" - ").append(d.note);
            openingName = d.opening;
        } else {
            text.append(d.source);
            if (d.mateIn != null) text.append("  |  ").append(d.mateIn > 0 ? "setzt matt in " + d.mateIn : "wird matt in " + (-d.mateIn));
            if (d.deviationCp > 0 || !d.note.isEmpty()) {
                text.append("  |  ").append(d.note.isEmpty() ? "Stilzug" : d.note);
                if (d.deviationCp > 0) text.append(String.format(" (-%.2f)", d.deviationCp / 100.0));
            }
        }
        if (settings.style == PlayStyle.SOLID && settings.opponent == OpponentType.HUMAN && d.style != null)
            text.insert(0, "[Auto: " + d.style.shortName + "] ");
        engineInfo.setText("<html>" + escape(text.toString()) + "</html>");
        engineInfo.setToolTipText(text.toString());
    }

    private void showEval(int whiteCp, Integer whiteMate, int depth, String pv, GameState position) {
        evalBar.setEval(whiteCp, whiteMate);
        int ply = position.plyCount() - startState.plyCount();
        if (depth >= 10 && ply >= 0 && ply <= plies.size() && position.positionKey().equals(stateAt(ply).positionKey()))
            evalGraph.put(ply, whiteMate != null ? (whiteMate > 0 ? 3000 : -3000) : whiteCp);
        long now = System.currentTimeMillis();
        if (now - lastInfoUpdate < 150) return;
        lastInfoUpdate = now;
        String eval = whiteMate != null ? (whiteMate > 0 ? "#" + whiteMate : "#-" + (-whiteMate)) : formatCp(whiteCp);
        evalLabel.setText(eval);
        evalLabel.setForeground(whiteMate != null ? Ui.GOLD : Ui.TEXT);
        depthLabel.setText("Tiefe " + depth + (engineThinking ? "  -  KI rechnet" : "  -  Analyse"));
        if (settings.showEngineLine) engineLine.setText("<html>" + escape(pvToSan(position, pv, 9)) + "</html>");
        else engineLine.setText(" ");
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
        Thread t = new Thread(() -> computer.analyze(position, (cp, mate, depth, pv) -> SwingUtilities.invokeLater(() -> {
            if (generation == analysisGeneration) showEval(cp, mate, depth, pv, position);
        })), "analysis");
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
        clearPremove();
        cancelEngine();
        if (cursor == 0) { refresh(); return; }
        int target = cursor - 1;
        if (!settings.twoPlayers) {
            while (target > 0 && stateAt(target).getTurn() != humanSide) target--;
            if (stateAt(target).getTurn() != humanSide) target = cursor - 1;
        }
        showPly(target);
        board.toast("Zurueckgenommen  -  Strg+Y stellt wieder her");
    }

    private void redo() {
        if (pendingMove != null || engineThinking) return;
        if (cursor >= plies.size()) return;
        int target = cursor + 1;
        if (!settings.twoPlayers) while (target < plies.size() && stateAt(target).getTurn() != humanSide) target++;
        showPly(target);
    }

    private void goTo(int ply) {
        if (pendingMove != null) discardPending();
        if (ply < 0 || ply > plies.size() || ply == cursor) return;
        clearPremove();
        cancelEngine();
        showPly(ply);
    }

    private void showPly(int n) {
        board.cancelAnimation();
        board.hideResult();
        resignOffered = false;
        stopAnalysis();
        deselect();
        board.clearArrows();
        cursor = Math.max(0, Math.min(plies.size(), n));
        if (comeback && cursor < comebackPly) comeback = false;    // vor die abgelehnte Aufgabe zurueckgenommen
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
        NewGameDialog dialog = new NewGameDialog(this, settings, humanSide);
        dialog.setVisible(true);
        if (!dialog.accepted()) return;
        humanSide = dialog.humanSide();
        settingsChanged();
        startNewGame();
    }

    private void startNewGame() { startFrom(GameState.initial(), java.util.Collections.<Move>emptyList()); }

    private void startFrom(GameState start, java.util.List<Move> moves) {
        if (sandbox != null) {      // neue Partie beendet eine offene Variante
            settings.twoPlayers = sandbox.twoPlayers;
            sandbox = null;
            if (sandboxButton != null) sandboxButton.setText("Variante");
        }
        board.cancelAnimation();
        board.hideResult();
        cancelEngine();
        stopAnalysis();
        clearPremove();
        if (pendingMove != null) discardPending();
        computer.newGame();
        resignOffered = false; comeback = false; comebackPly = 0;
        topBar.clearSpeech(); bottomBar.clearSpeech();
        coachReset();
        startState = start;
        plies.clear();
        cursor = 0;
        openingName = "";
        lastEngineScore = null;
        result = GameResult.ONGOING;
        resultAnnounced = false;
        deselect();
        board.clearArrows();
        board.clearUserMarks();
        evalBar.reset();
        evalGraph.clear();
        evalLabel.setText("0.00"); evalLabel.setForeground(Ui.TEXT);
        depthLabel.setText(" "); engineInfo.setText(" "); engineLine.setText(" ");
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
        String id = identifyOpening(s);
        if (!id.isEmpty()) openingName = id;
        board.setFlipped(humanSide == Side.BLACK);
        evalBar.setFlipped(humanSide == Side.BLACK);
        board.setState(s);
        board.setLastMove(plies.isEmpty() ? null : plies.get(plies.size() - 1).move);
        result = s.result();
        clock.set(initialMs, initialMs, s.getTurn());
        if (!result.isOver()) clock.start();
        syncControls();
        setMode("play");
        refresh();
        afterPositionChange();
    }

    private void forceEngineMove() {
        if (pendingMove != null) discardPending();
        if (engineThinking) return;
        if (!isLive()) {
            while (plies.size() > cursor) plies.remove(plies.size() - 1);
            evalGraph.truncate(cursor);
            restoreClockForCursor();
            result = currentState().result();
            if (!result.isOver()) clock.start();
        }
        if (result.isOver()) return;
        humanSide = currentState().getTurn().opposite();   // die KI uebernimmt die Seite am Zug
        if (settings.twoPlayers) { settings.twoPlayers = false; settingsChanged(); }
        board.setFlipped(humanSide == Side.BLACK);
        evalBar.setFlipped(humanSide == Side.BLACK);
        syncControls();
        startComputer();
    }

    private void switchSides() {
        cancelEngine();
        clearPremove();
        humanSide = humanSide.opposite();
        board.setFlipped(humanSide == Side.BLACK);
        evalBar.setFlipped(humanSide == Side.BLACK);
        syncControls();
        afterPositionChange();
    }

    /**
     * KI-Zug aendern: geht vor den letzten Zug der KI zurueck. Der Spieler setzt dort selbst einen Zug
     * fuer die KI-Seite (alles ab dort wird verworfen) und ist danach wieder am Zug.
     */
    private void editAiMove() {
        if (pendingMove != null) discardPending();
        if (settings.twoPlayers) { board.toast("Im Zwei-Spieler-Modus einfach zuruecknehmen und anders ziehen"); return; }
        clearPremove();
        cancelEngine();
        int n = cursor;
        while (n > 0 && stateAt(n - 1).getTurn() != engineSide()) n--;
        if (n == 0) { board.toast("Die KI hat in dieser Partie noch nicht gezogen"); return; }
        final Move played = plies.get(n - 1).move;
        final String san = plies.get(n - 1).san;
        showPly(n - 1);
        board.addArrow(played, new Color(150, 150, 150, 150));
        board.toast("KI spielte " + san + " - setze jetzt einen anderen Zug fuer die KI");
        status.setText("Zug fuer die KI (" + engineSide().displayName() + ") setzen");
    }

    private void toggleSandbox() { if (sandbox == null) enterSandbox(); else leaveSandbox(); }

    /** Was waere wenn: Partie sichern, Uhr anhalten, beide Seiten frei ziehen lassen. */
    private void enterSandbox() {
        if (pendingMove != null) discardPending();
        clearPremove();
        cancelEngine();
        Sandbox sb = new Sandbox();
        sb.start = startState; sb.plies = new java.util.ArrayList<Ply>(plies); sb.cursor = cursor; sb.human = humanSide;
        sb.twoPlayers = settings.twoPlayers; sb.whiteMs = clock.get(Side.WHITE); sb.blackMs = clock.get(Side.BLACK);
        sb.clockActive = clock.isActive(); sb.result = result; sb.announced = resultAnnounced; sb.opening = openingName;
        sandbox = sb;
        clock.stop();
        settings.twoPlayers = true;
        if (sandboxButton != null) sandboxButton.setText("Zur Partie");
        syncControls();
        board.toast("Variante: ziehe fuer beide Seiten - \"Zur Partie\" stellt alles wieder her");
        refresh();
        afterPositionChange();
    }

    private void leaveSandbox() {
        Sandbox sb = sandbox;
        if (sb == null) return;
        if (pendingMove != null) discardPending();
        clearPremove();
        cancelEngine();
        stopAnalysis();
        sandbox = null;
        startState = sb.start;
        plies.clear(); plies.addAll(sb.plies);
        cursor = sb.cursor; humanSide = sb.human; settings.twoPlayers = sb.twoPlayers;
        result = sb.result; resultAnnounced = sb.announced; openingName = sb.opening;
        board.hideResult();
        board.clearArrows();
        board.setState(currentState());
        board.setLastMove(cursor == 0 ? null : plies.get(cursor - 1).move);
        evalGraph.clear();
        coachReset();
        clock.set(sb.whiteMs, sb.blackMs, currentState().getTurn());
        if (sb.clockActive && !result.isOver()) clock.start();
        if (sandboxButton != null) sandboxButton.setText("Variante");
        syncControls();
        board.toast("Zurueck in der Partie");
        refresh();
        afterPositionChange();
    }

    private void flipBoard() {
        board.flip();
        evalBar.setFlipped(board.isFlipped());
        refresh();
    }

    private void hint() {
        if (engineThinking || hintRunning || (result.isOver() && isLive())) return;
        stopAnalysis();
        hintRunning = true;
        final int generation = ++engineGeneration;
        final GameState position = currentState().copy();
        board.toast("Suche Tipp ...");
        new SwingWorker<Decision, Void>() {
            protected Decision doInBackground() { return computer.hint(position, 900); }
            protected void done() {
                if (generation != engineGeneration) return;
                hintRunning = false;
                try {
                    Decision d = get();
                    if (d != null && d.move != null && currentState().positionKey().equals(position.positionKey())) {
                        board.clearArrows();
                        board.addArrow(d.move, HINT_ARROW);
                        String eval = d.mateIn != null ? "Matt in " + Math.abs(d.mateIn) : d.scoreCp == null ? "" : formatCp(d.scoreCp);
                        board.toast("Tipp: " + San.format(position, d.move) + (eval.isEmpty() ? "" : "   (" + eval + ")"));
                    }
                } catch (Exception ignored) {}
                refresh();
                maybeStartAnalysis();
            }
        }.execute();
    }

    private void resign() {
        if (result.isOver() || (plies.isEmpty() && settings.twoPlayers)) return;
        int ok = JOptionPane.showConfirmDialog(this, "Wirklich aufgeben?", "Aufgeben", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        cancelEngine();
        clearPremove();
        if (!isLive()) showPly(plies.size());
        Side loser = settings.twoPlayers ? currentState().getTurn() : humanSide;
        result = new GameResult(loser == Side.WHITE ? GameResult.Kind.BLACK_WINS : GameResult.Kind.WHITE_WINS,
                loser.displayName() + " hat aufgegeben");
        clock.stop(); stopAnalysis(); refresh(); announceResult();
    }

    private void offerDraw() {
        if (result.isOver() || engineThinking) return;
        int elo = settings.elo();
        int score = lastEngineScore != null ? lastEngineScore : -materialBalance() * (engineSide() == Side.WHITE ? -1 : 1);
        boolean solid = settings.style.drawFriendly || settings.opponent == OpponentType.ENGINE;
        boolean accepted = settings.twoPlayers || elo < 1000
                || (elo < 1600 && score <= 150)
                || (plies.size() >= 30 && score <= (solid ? 15 : -80));
        if (accepted) {
            result = new GameResult(GameResult.Kind.DRAW, "Remis vereinbart"); clock.stop(); stopAnalysis(); refresh(); announceResult();
        } else board.toast(settings.style.drawFriendly ? "Die KI lehnt das Remis ab" : "Abgelehnt - die KI will dich mattsetzen");
    }

    private void loadFen() {
        String fen = JOptionPane.showInputDialog(this, "FEN eingeben:", Fen.encode(currentState()));
        if (fen == null) return;
        try { startFrom(Fen.decode(fen), java.util.Collections.<Move>emptyList()); }
        catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Ungueltige FEN", JOptionPane.ERROR_MESSAGE); }
    }

    private void importPgn() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            loadPgnText(new String(java.nio.file.Files.readAllBytes(chooser.getSelectedFile().toPath()), java.nio.charset.StandardCharsets.UTF_8));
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
        settings.twoPlayers = true;          // geladene Partien erst einmal in Ruhe ansehen/analysieren
        settingsChanged();
        startFrom(start[0], moves);
        board.toast("Partie geladen - Analyse-Modus (KI zieht nicht)");
    }

    private String pgnText() {
        java.util.List<String> sans = new java.util.ArrayList<String>();
        for (Ply p : plies) sans.add(p.san);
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
            board.toast("PGN gespeichert");
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "PGN-Fehler", JOptionPane.ERROR_MESSAGE); }
    }

    private void copyToClipboard(String text, String message) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(text), null);
            board.toast(message);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, text); }
    }

    private static String styleHelp() {
        StringBuilder sb = new StringBuilder();
        for (PlayStyle ps : PlayStyle.values())
            sb.append("<b>").append(ps.label.split(" - ")[0]).append(":</b> ").append(ps.description).append("<br>");
        return sb.toString();
    }

    private void showHelp() {
        String text = "<html><body style='width:440px'>"
                + "<h3>Bedienung</h3>"
                + "<b>Ziehen:</b> Figur anklicken und Zielfeld klicken, oder mit der Maus ziehen.<br>"
                + "<b>Vorzug:</b> Waehrend die KI rechnet, kannst du schon deinen naechsten Zug eingeben (rot markiert). "
                + "Er wird sofort nach dem KI-Zug ausgefuehrt, wenn er dann legal ist. Rechtsklick hebt ihn auf.<br>"
                + "<b>Pfeile:</b> mit der rechten Maustaste ziehen. Rechtsklick auf ein Feld markiert es. Linksklick loescht alles.<br>"
                + "<b>Fehlklick?</b> Strg+Z nimmt den Zug zurueck - auch waehrend die KI schon rechnet. Strg+Y stellt ihn wieder her.<br>"
                + "<b>Blaettern:</b> Pfeiltasten, Pos1/Ende, Klick in die Zugliste oder in den Bewertungsverlauf.<br>"
                + "<b>Tempo:</b> KI > KI-Tempo. Standard ist etwa 1 Sekunde pro Zug - schon das ist weit staerker als jeder Mensch.<br>"
                + "<h3>Gegen andere Bots (z.B. chess.com Maximum)</h3>"
                + "Staerke <i>Maximum</i>, Gegner <i>Engine/Bot</i>, KI-Tempo <i>Gruendlich</i> oder <i>Turnier</i>. "
                + "Waehle als deine Farbe die Farbe des fremden Bots, gib dessen Zuege hier ein und spiele die Antworten dort nach.<br>"
                + "<h3>Tasten</h3>Strg+N neu, Strg+Z/Y zurueck/vor, Strg+H Tipp, Strg+F drehen, Strg+M KI zieht, "
                + "Strg+L FEN, Strg+O PGN laden, Strg+S PGN speichern, Strg+Komma Einstellungen, Esc abbrechen, F1 Hilfe.<br>"
                + "<h3>Lernen</h3>Strg+R Partie analysieren, Strg+T Eroeffnungstraining, Strg+P Puzzles. "
                + "Der Live-Coach (Lernen > Live-Coach) bewertet und erklaert deine Zuege waehrend der Partie."
                + "<h3>Spielstile (KI > Stil oder Neue Partie)</h3>" + styleHelp()
                + "<h3>Figuren</h3>Ansicht > Figuren: Neo (plastisch), Klassisch (flach) oder die alten Schrift-Figuren."
                + "</body></html>";
        JOptionPane.showMessageDialog(this, text, "Hilfe", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showGambits() {
        StringBuilder sb = new StringBuilder("<html><body style='width:520px; font-family:sans-serif; color:#eeeeea; background:#262421'>");
        String last = "";
        for (OpeningBook.Line l : OpeningBook.lines()) {
            if (l.error != null || l.name.equals(last)) continue;
            last = l.name;
            sb.append("<b>").append(escape(l.name)).append("</b> <span style='color:#a9a69f'>(").append(l.side == Side.WHITE ? "Weiss" : "Schwarz")
              .append(", ").append(l.family == OpeningBook.Family.TROLL ? "Troll-Eroeffnung des Taktikers - nur gegen Menschen"
                      : l.soundness == OpeningBook.Soundness.WILD ? "wild - nur gegen Menschen" : "scharf - auch gegen Engines")
              .append(")</span><br><code>").append(escape(l.san)).append("</code><br><br>");
        }
        JEditorPane pane = new JEditorPane("text/html", sb.append("</body></html>").toString());
        pane.setEditable(false);
        pane.setBackground(Ui.PANEL);
        JScrollPane scroll = Ui.scroll(pane);
        scroll.setPreferredSize(new Dimension(620, 520));
        JOptionPane.showMessageDialog(this, scroll, "Gambits im Eroeffnungsbuch", JOptionPane.PLAIN_MESSAGE);
    }

    // ====================================================================== Anzeige

    private void updateClock() {
        if (!result.isOver() && isLive()) {
            Side flagged = clock.flagged();
            if (flagged != null) {
                cancelEngine();
                clearPremove();
                Side winner = flagged.opposite();
                GameState s = currentState();
                result = s.hasMatingMaterial(winner)
                        ? new GameResult(winner == Side.WHITE ? GameResult.Kind.WHITE_WINS : GameResult.Kind.BLACK_WINS, "Zeit abgelaufen")
                        : new GameResult(GameResult.Kind.DRAW, "Zeit, aber kein Mattmaterial");
                clock.stop(); stopAnalysis();
                refresh();
                announceResult();
            }
        }
        updatePlayerBars();
    }

    /** Die Leiste, auf der die KI sitzt. */
    private PlayerBar botBar() {
        Side top = board.isFlipped() ? Side.WHITE : Side.BLACK;
        return engineSide() == top ? topBar : bottomBar;
    }

    /** Untertitel der KI: Stil, bei "Automatisch" der gerade gewaehlte. */
    private String botSubtitle() {
        PlayStyle st = settings.style;
        if (st == PlayStyle.SOLID) {
            if (settings.opponent == OpponentType.ENGINE) return st.shortName + " · Engine pur";
            PlayStyle auto = computer.autoStyle();
            return st.shortName + (auto == null || auto == PlayStyle.SOLID ? " · liest dich" : " · jetzt " + auto.shortName);
        }
        return st.shortName + (st.book == PlayStyle.Book.THEORY && st != PlayStyle.OPENING_EXPERT ? " · wie " + st.persona : "");
    }

    private void updatePlayerBars() {
        Side top = board.isFlipped() ? Side.WHITE : Side.BLACK;
        fillBar(topBar, top);
        fillBar(bottomBar, top.opposite());
    }

    private void fillBar(PlayerBar bar, Side side) {
        GameState state = currentState();
        boolean bot = !settings.twoPlayers && side == engineSide();
        if (settings.twoPlayers) { bar.name = side.displayName(); bar.subtitle = ""; }
        else if (bot) {
            bar.name = settings.difficulty == Difficulty.CUSTOM ? "KI " + settings.customElo : "KI " + settings.difficulty.label.split(" - ")[0];
            bar.subtitle = botSubtitle();
        } else { bar.name = "Du"; bar.subtitle = side.displayName(); }
        bar.bot = bot;
        bar.thinking = bot && engineThinking;
        bar.captured = side == Side.WHITE ? state.capturedByWhite() : state.capturedByBlack();
        int balance = materialBalance();
        int adv = (int) Math.round((side == Side.WHITE ? balance : -balance) / 100.0);
        bar.advantage = Math.max(0, adv);
        bar.showClock = !clock.isUnlimited();
        bar.clockText = clock.text(side);
        bar.clockActive = clock.isActive() && !result.isOver() && isLive() && state.getTurn() == side;
        bar.lowTime = !clock.isUnlimited() && clock.get(side) < 20000;
        bar.repaint();
    }

    private void refresh() {
        GameState state = currentState();
        openingLabel.setText(openingName.isEmpty() ? " " : openingName);
        String time = settings.clockMinutes == 0 ? "ohne Uhr" : settings.clockMinutes + "+" + settings.incrementSeconds;
        String strength = settings.difficulty == Difficulty.CUSTOM ? settings.customElo + " Elo" : settings.difficulty.label.split(" - ")[0];
        configLabel.setText(sandbox != null ? "Variante (Was waere wenn)  ·  Uhr angehalten"
                : settings.twoPlayers ? "Zwei Spieler / Analyse  ·  " + time
                : strength + "  ·  " + settings.style.shortName + "  ·  gegen "
                + (settings.opponent == OpponentType.HUMAN ? "Mensch" : "Engine") + "  ·  " + time
                + (settings.maximum() ? "  ·  Tempo " + Settings.TEMPO_NAMES[settings.tempo].split(" ")[0] : ""));

        java.util.List<String> sans = new java.util.ArrayList<String>();
        java.util.List<Boolean> marks = new java.util.ArrayList<Boolean>();
        for (Ply p : plies) { sans.add(p.san); marks.add(p.sacrifice()); }
        moveList.setData(sans, marks, startState.getFullmoveNumber(), startState.getTurn() == Side.BLACK, cursor);
        java.util.List<Review.Kind> kinds = new java.util.ArrayList<Review.Kind>();
        for (int i = 1; i <= plies.size(); i++) { Review.PlyInfo p = coachShown(i); kinds.add(p == null ? null : p.kind); }
        moveList.setKinds(kinds);
        Review.PlyInfo badge = coachShown(cursor);
        if (badge != null && pendingMove == null) board.setBadge(badge.move.toRow, badge.move.toCol, badge.kind); else board.clearBadge();
        coachCard.setVisible(settings.coach && !settings.twoPlayers);
        coachShow();
        engineCard.setVisible(!(settings.coach && !settings.twoPlayers));
        evalGraph.setRange(plies.size(), cursor);

        if (pendingMove != null) { /* Text bleibt */ }
        else if (!isLive()) status.setText("Halbzug " + cursor + " von " + plies.size());
        else if (result.isOver()) status.setText(result.pgnScore() + "  ·  " + result.reason);
        else if (engineThinking) status.setText("KI denkt ...");
        else if (state.isInCheck(state.getTurn()))
            status.setText(!settings.twoPlayers && state.getTurn() == humanSide ? "Du stehst im Schach!" : state.getTurn().displayName() + " steht im Schach!");
        else if (settings.twoPlayers) status.setText(state.getTurn().displayName() + " am Zug");
        else status.setText(state.getTurn() == humanSide ? "Du bist am Zug" : "KI am Zug");
        if (!isLive()) openingLabel.setText("<html>Ansicht - zieh, um von hier weiterzuspielen</html>");
        engineStatus.setText(computer.status());
        if (!settings.showEngineLine) engineLine.setText(" ");
        updatePlayerBars();
        board.repaint();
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

    // ====================================================================== Ansichten: Spielen, Analyse, Training, Puzzles

    private void setMode(String m) {
        if (m.equals(mode)) return;
        if (mode.equals("play") && clock.isActive() && isLive() && !result.isOver()) { clock.stop(); clockPausedByMode = true; }
        mode = m;
        modes.show(modeHolder, m);
        modeBar.select(m.equals("play") ? 0 : m.equals("review") ? 1 : m.equals("train") ? 2 : 3);
        if (m.equals("play")) {
            if (clockPausedByMode && isLive() && !result.isOver() && !clock.isUnlimited()) clock.start();
            clockPausedByMode = false;
            refresh();
        } else if (m.equals("review")) reviewView.openEmpty();
        else if (m.equals("train")) trainingView.activated();
        else puzzleView.activated();
        updateModeStatus();
    }

    private void updateModeStatus() {
        modeBar.status = clockPausedByMode ? "Partie pausiert - zurueck unter \"Spielen\"" : settings.coach && !settings.twoPlayers ? "Live-Coach an" : "";
        modeBar.repaint();
    }

    /** Analysiert die aktuelle Partie (oder oeffnet die leere Analyse-Ansicht). */
    private void openReview() {
        if (pendingMove != null) discardPending();
        ReviewView.Game g = currentGameData();
        setMode("review");
        if (!g.moves.isEmpty()) reviewView.open(g);
    }

    private ReviewView.Game currentGameData() {
        ReviewView.Game g = new ReviewView.Game();
        g.start = startState.copy();
        for (Ply p : plies) g.moves.add(p.move);
        String bot = settings.difficulty == Difficulty.CUSTOM ? "KI " + settings.customElo : "KI " + settings.difficulty.label.split(" - ")[0];
        if (settings.twoPlayers) { g.white = "Weiss"; g.black = "Schwarz"; }
        else {
            g.perspective = humanSide;
            g.white = humanSide == Side.WHITE ? "Du" : bot; g.black = humanSide == Side.BLACK ? "Du" : bot;
            g.whiteBot = humanSide != Side.WHITE; g.blackBot = humanSide != Side.BLACK;
        }
        GameResult r = plies.isEmpty() ? GameResult.ONGOING : plies.get(plies.size() - 1).after.result();
        g.result = result.isOver() ? result.pgnScore() : r.isOver() ? r.pgnScore() : "laufend";
        return g;
    }

    private ReviewView.Host reviewHost() {
        return new ReviewView.Host() {
            public ReviewView.Game currentGame() { return currentGameData(); }
            public Analyzer analyzer() { return analyzer; }
            public Settings settings() { return settings; }
            public void continueFrom(GameState start, java.util.List<Move> moves, Side human) { playFrom(start, moves, human, settings.coach); }
            public void loadPgnForReview() { pgnForReview(); }
        };
    }

    private TrainingView.Host trainingHost() {
        return new TrainingView.Host() {
            public Analyzer analyzer() { return analyzer; }
            public Settings settings() { return settings; }
            public void continueFrom(GameState start, java.util.List<Move> moves, Side human) { playFrom(start, moves, human, true); }
        };
    }

    /** Ab einer Stellung gegen die KI weiterspielen (aus Analyse oder Training). */
    private void playFrom(GameState start, java.util.List<Move> moves, Side human, boolean coach) {
        humanSide = human;
        settings.twoPlayers = false;
        settings.coach = coach;
        settingsChanged();
        startFrom(start, moves);
        board.toast(coach ? "Weiterspielen gegen die KI - der Coach ist an" : "Weiterspielen gegen die KI");
    }

    private void pgnForReview() {
        Object[] options = {"PGN-Datei waehlen ...", "PGN einfuegen ...", "Abbrechen"};
        int choice = JOptionPane.showOptionDialog(this, "Welche Partie soll analysiert werden?", "PGN analysieren",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        String text = null;
        try {
            if (choice == 0) {
                JFileChooser chooser = new JFileChooser();
                if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
                text = new String(java.nio.file.Files.readAllBytes(chooser.getSelectedFile().toPath()), java.nio.charset.StandardCharsets.UTF_8);
            } else if (choice == 1) {
                JTextArea area = new JTextArea(12, 50);
                int ok = JOptionPane.showConfirmDialog(this, new JScrollPane(area), "PGN oder Zugfolge einfuegen (z.B. 1.e4 c6 2.d4 d5)",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (ok != JOptionPane.OK_OPTION) return;
                text = area.getText();
            } else return;
            GameState[] start = new GameState[1];
            java.util.List<Move> moves = PgnWriter.parse(text, start);
            if (moves.isEmpty()) { JOptionPane.showMessageDialog(this, "Keine Zuege gefunden.", "PGN", JOptionPane.WARNING_MESSAGE); return; }
            ReviewView.Game g = new ReviewView.Game();
            g.start = start[0]; g.moves = moves;
            g.white = pgnTag(text, "White", "Weiss"); g.black = pgnTag(text, "Black", "Schwarz");
            g.result = pgnTag(text, "Result", "*");
            reviewView.start(g);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "PGN-Fehler", JOptionPane.ERROR_MESSAGE); }
    }

    private static String pgnTag(String pgn, String tag, String fallback) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[" + tag + "\\s+\"([^\"]*)\"\\]").matcher(pgn);
        return m.find() && !m.group(1).trim().isEmpty() && !m.group(1).equals("?") ? m.group(1).trim() : fallback;
    }

    private static String identifyOpening(GameState s) {
        String id = OpeningTheory.identify(s);
        return id.isEmpty() ? OpeningBook.identify(s) : id;
    }

    // ====================================================================== Live-Coach

    private void setCoach(boolean on) {
        settings.coach = on;
        if (on && settings.twoPlayers) { settings.twoPlayers = false; }
        settingsChanged();
        updateModeStatus();
        if (on) { coachShow(); coachTick(); }
    }

    private void coachReset() {
        coachGeneration++;
        coachEvals.clear(); coachRequested.clear(); coachInfo.clear();
        coachCard.idle("Ich schaue dir ueber die Schulter: Nach jedem Zug sage ich dir, wie gut er war und warum - "
                + "und ich warne dich, wenn der Gegner etwas droht.");
        coachCard.note(""); coachCard.actions();
    }

    private void coachTruncate(int keep) {
        coachEvals.keySet().removeIf(k -> k > keep);
        coachRequested.keySet().removeIf(k -> k > keep);
        coachInfo.keySet().removeIf(k -> k > keep);
    }

    private boolean coachActive() { return settings.coach && !settings.twoPlayers; }

    /** Fordert die noetigen Bewertungen an: vor dem eigenen Zug (mit Drohung) und nach dem eigenen Zug. */
    private void coachTick() {
        if (!coachActive()) return;
        int n = plies.size();
        GameState live = stateAt(n);
        if (live.result().isOver()) { if (n >= 1 && stateAt(n - 1).getTurn() == humanSide) requestCoachEval(n, 300, false); return; }
        if (live.getTurn() == humanSide) {
            if (n >= 1) requestCoachEval(n - 1, 500, false);    // fuer die Bewertung des KI-Zuges (falls noch nicht da)
            requestCoachEval(n, 700, true);
        } else if (n >= 1) {
            requestCoachEval(n - 1, 500, false);
            requestCoachEval(n, 450, false);                     // nach dem eigenen Zug (laeuft neben der KI)
        }
    }

    private void requestCoachEval(final int n, final long ms, final boolean threat) {
        if (n < 0 || n > plies.size()) return;
        final GameState s = stateAt(n).copy();
        final String key = s.positionKey();
        String stored = coachRequested.get(n);
        if (stored != null && (stored.equals(key + "+t") || (!threat && stored.equals(key)))) return;
        coachRequested.put(n, threat ? key + "+t" : key);
        final int gen = coachGeneration;
        coachWorker.submit(() -> {
            if (gen != coachGeneration) return;
            Analyzer.Eval e = coachAnalyzer.evaluate(s, ms, 2);
            Analyzer.Eval t = null;
            if (threat) { GameState nm = Analyzer.nullMove(s); if (nm != null && !nm.legalMoves().isEmpty()) t = coachAnalyzer.evaluate(nm, 250, 1); }
            final Analyzer.Eval threatEval = t;
            SwingUtilities.invokeLater(() -> {
                if (gen != coachGeneration) return;
                CoachEval ce = coachEvals.get(n);
                if (ce == null || !ce.key.equals(key)) { ce = new CoachEval(); ce.key = key; coachEvals.put(n, ce); }
                if (ce.eval == null || e.best() != null && (ce.eval.best() == null || e.best().depth >= ce.eval.best().depth)) ce.eval = e;
                if (threatEval != null) ce.threat = threatEval;
                coachClassify();
            });
        });
    }

    private CoachEval coachEvalFor(int n) {
        if (n < 0 || n > plies.size()) return null;
        CoachEval ce = coachEvals.get(n);
        return ce != null && ce.eval != null && ce.key.equals(stateAt(n).positionKey()) ? ce : null;
    }

    /** Gueltige Bewertung des Halbzugs k (1-basiert) oder null. */
    private Review.PlyInfo coachValid(int k) {
        if (k < 1 || k > plies.size()) return null;
        Review.PlyInfo p = coachInfo.get(k);
        if (p == null || !p.move.toUci().equals(plies.get(k - 1).move.toUci()) || !p.before.positionKey().equals(stateAt(k - 1).positionKey())) return null;
        return p;
    }

    /** Symbol fuer Brett und Zugliste: eigene Zuege immer, KI-Zuege nur wenn besonders. */
    private Review.PlyInfo coachShown(int k) {
        if (!coachActive()) return null;
        Review.PlyInfo p = coachValid(k);
        if (p == null) return null;
        if (p.mover == humanSide) return p;
        return p.kind.bad() && p.kind != Review.Kind.INACCURACY || p.kind.great() ? p : null;
    }

    private void coachClassify() {
        boolean changed = false;
        for (int k = 1; k <= plies.size(); k++) {
            if (coachValid(k) != null) continue;
            CoachEval a = coachEvalFor(k - 1), b = coachEvalFor(k);
            if (a == null || b == null) continue;
            Review.PlyInfo prev = coachValid(k - 1);
            Review.PlyInfo p = Review.classify(stateAt(k - 1), plies.get(k - 1).move, a.eval, b.eval,
                    k >= 2 ? plies.get(k - 2).move : null, prev == null ? null : prev.kind, prev == null ? 0 : prev.loss);
            p.ply = k;
            Coach.explain(p);
            coachInfo.put(k, p);
            changed = true;
        }
        coachShow();
        if (changed) refresh();
    }

    /** Text der Coach-Karte: der eigene letzte Zug, dazu Hinweise zum Zug der KI und Drohungen. */
    private void coachShow() {
        if (!coachActive()) return;
        int n = isLive() ? plies.size() : cursor;
        int mine = -1;
        for (int k = n; k >= 1; k--) if (plies.get(k - 1).after.getTurn() != humanSide) { mine = k; break; }
        Review.PlyInfo p = coachValid(mine);
        if (mine < 0) {
            coachCard.idle(humanSide == currentState().getTurn()
                    ? "Du bist am Zug. Nach jedem Zug sage ich dir, wie gut er war und warum."
                    : "Die KI beginnt. Danach kommentiere ich deine Zuege.");
            coachCard.note(coachNoteForBot(n));
            coachCard.actions();
            return;
        }
        if (p == null) {
            coachCard.say(null, "Ich pruefe " + plies.get(mine - 1).san + " ...", "");
            coachCard.note(""); coachCard.actions();
            return;
        }
        coachCard.say(p.kind, p.headline, p.text);
        coachCard.note(mine == n ? "" : coachNoteForBot(n));
        boolean takeBackable = p.kind.bad() && isLive() && mine >= plies.size() - 1 && !settings.twoPlayers;
        if (takeBackable) {
            final Review.PlyInfo info = p;
            coachCard.actions(button("Zuruecknehmen", Ui.Glyph.UNDO, Ui.Kind.PRIMARY, "Zug zuruecknehmen und den besseren Zug zeigen", e -> {
                undo();
                Move best = Move.fromUci(info.bestUci, currentState());
                if (best != null) board.addArrow(best, new Color(129, 182, 76, 200));
            }), button("Weiterspielen", Ui.Glyph.NEXT, Ui.Kind.NORMAL, null, e -> coachCard.actions()));
        } else coachCard.actions();
    }

    /** Kommentar zum letzten KI-Zug (Halbzug n) und zur Drohung in der Stellung. */
    private String coachNoteForBot(int n) {
        if (n < 1 || plies.get(n - 1).after.getTurn() != humanSide) return "";
        StringBuilder sb = new StringBuilder();
        Review.PlyInfo bot = coachValid(n);
        if (bot != null) {
            if (bot.kind == Review.Kind.BLUNDER || bot.kind == Review.Kind.MISTAKE)
                sb.append("Die KI hat mit ").append(bot.san).append(" daneben gegriffen - such die Bestrafung! ");
            else if (bot.kind == Review.Kind.BRILLIANT) sb.append("Achtung, ").append(bot.san).append(" ist ein brillantes Opfer der KI. ");
            else if (bot.kind == Review.Kind.GREAT) sb.append("Starker Zug der KI: ").append(bot.san).append(". ");
        }
        CoachEval ce = coachEvalFor(n);
        if (ce != null && ce.threat != null) {
            String t = Coach.threatText(stateAt(n), ce.threat);
            if (!t.isEmpty()) sb.append(t);
        }
        return sb.toString().trim();
    }
}
