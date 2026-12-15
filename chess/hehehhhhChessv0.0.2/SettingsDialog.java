import javax.swing.*;
import java.awt.*;

/** Einstellungsfenster mit Reitern Engine / Partie / Brett / Stockfish (optional). */
final class SettingsDialog extends JDialog {
    private final Settings settings;
    private boolean accepted, timeChanged;

    // Engine
    private final JComboBox<Difficulty> difficulty = new JComboBox<Difficulty>(Difficulty.values());
    private final JSpinner customElo;
    private final JComboBox<PlayStyle> style = new JComboBox<PlayStyle>(PlayStyle.values());
    private final JComboBox<OpponentType> opponent = new JComboBox<OpponentType>(OpponentType.values());
    private final JCheckBox useBook = new JCheckBox("Gambit-Eroeffnungsbuch benutzen");
    private final JComboBox<String> gambit = new JComboBox<String>();
    private final JSpinner engineSeconds;
    private final JComboBox<String> tempo = new JComboBox<String>(Settings.TEMPO_NAMES);
    private final JCheckBox allowResign = new JCheckBox("KI darf aufgeben, wenn die Stellung klar verloren ist");
    private final JCheckBox useStockfish = new JCheckBox("Stockfish verwenden (sonst spielt und analysiert die eigene Engine)");
    private final JCheckBox background = new JCheckBox("Analyse waehrend du nachdenkst (Bewertungsbalken)");
    // Partie
    private final JSpinner minutes, increment;
    private final JCheckBox autoQueen = new JCheckBox("Automatisch zur Dame umwandeln");
    private final JCheckBox confirm = new JCheckBox("Jeden Zug bestaetigen (Schutz vor Fehlklicks)");
    private final JCheckBox twoPlayers = new JCheckBox("Zwei Spieler / Analyse (KI zieht nicht selbst)");
    private final JCheckBox premoves = new JCheckBox("Vorzuege erlauben (Zug eingeben, waehrend die KI rechnet)");
    private final JCheckBox sound = new JCheckBox("Klaenge");
    // Brett
    private final JComboBox<String> theme = new JComboBox<String>(Settings.THEME_NAMES);
    private final JComboBox<String> pieceSet = new JComboBox<String>(Settings.PIECE_SET_NAMES);
    private final JCheckBox coords = new JCheckBox("Koordinaten anzeigen");
    private final JCheckBox legal = new JCheckBox("Moegliche Zuege anzeigen");
    private final JCheckBox lastMove = new JCheckBox("Letzten Zug markieren");
    private final JCheckBox evalBar = new JCheckBox("Bewertungsbalken anzeigen");
    private final JCheckBox engineLine = new JCheckBox("Engine-Variante anzeigen");
    private final JSlider animation = new JSlider(0, 500, 190);
    // Stockfish
    private final JTextField path = new JTextField(28);
    private final JSpinner threads, hash;

    SettingsDialog(Frame owner, Settings settings) {
        super(owner, "Einstellungen", true);
        this.settings = settings;
        customElo = new JSpinner(new SpinnerNumberModel(clamp(settings.customElo, 300, 3190), 300, 3190, 50));
        engineSeconds = new JSpinner(new SpinnerNumberModel(settings.engineSeconds, 0, 600, 1));
        minutes = new JSpinner(new SpinnerNumberModel(settings.clockMinutes, 0, 600, 1));
        increment = new JSpinner(new SpinnerNumberModel(settings.incrementSeconds, 0, 120, 1));
        int cores = Runtime.getRuntime().availableProcessors();
        threads = new JSpinner(new SpinnerNumberModel(clamp(settings.threads, 1, Math.max(1, cores)), 1, Math.max(1, cores), 1));
        hash = new JSpinner(new SpinnerNumberModel(clamp(settings.hashMb, 16, 4096), 16, 4096, 16));

        gambit.addItem("Zufall (nach Stil)");
        for (String n : OpeningBook.names(null)) gambit.addItem(n);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Engine", enginePanel());
        tabs.addTab("Partie", gamePanel());
        tabs.addTab("Brett", boardPanel());
        tabs.addTab("Stockfish", stockfishPanel());

        JButton ok = new JButton("OK"), cancel = new JButton("Abbrechen"), defaults = new JButton("Standardwerte");
        ok.addActionListener(e -> { apply(); accepted = true; dispose(); });
        cancel.addActionListener(e -> dispose());
        defaults.addActionListener(e -> load(new Settings()));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(defaults); buttons.add(cancel); buttons.add(ok);
        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        setLayout(new BorderLayout());
        add(tabs, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        load(settings);
        pack();
        setMinimumSize(new Dimension(560, getHeight()));
        setLocationRelativeTo(owner);
    }

    boolean accepted() { return accepted; }
    boolean timeChanged() { return timeChanged; }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    private JPanel form() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        return p;
    }

    private void row(JPanel p, int y, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(4, 0, 4, 10);
        if (label != null) { c.gridx = 0; p.add(new JLabel(label), c); c.gridx = 1; }
        else { c.gridx = 0; c.gridwidth = 2; }
        c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(4, 0, 4, 0);
        p.add(field, c);
    }

    private JComponent note(String text) {
        JLabel l = new JLabel("<html><body style='width:400px'>" + text + "</body></html>");
        l.setForeground(Ui.MUTED);
        l.setFont(l.getFont().deriveFont(11f));
        return l;
    }

    private JPanel enginePanel() {
        JPanel p = form(); int y = 0;
        row(p, y++, "Spielstaerke", difficulty);
        row(p, y++, "Eigene Elo", customElo);
        row(p, y++, "Stil", style);
        row(p, y++, "Gegner", opponent);
        row(p, y++, null, note("<b>Mensch:</b> die KI waehlt unter fast gleich guten Zuegen den gefaehrlichsten und spielt seltene Gambits. "
                + "<b>Engine/Bot:</b> nur der objektiv beste Zug und nur korrekte, scharfe Eroeffnungen - fuer Partien gegen andere Bots."));
        row(p, y++, null, useBook);
        row(p, y++, "Bevorzugtes Gambit", gambit);
        row(p, y++, "KI-Tempo (Maximum)", tempo);
        row(p, y++, null, note("Wie lange die staerkste Stufe pro Zug nachdenkt. Schon \"Schnell\" ist weit staerker als jeder Mensch; "
                + "\"Turnier\" teilt die Uhr wie in Engine-Turnieren ein (am staerksten, aber langsam)."));
        row(p, y++, "Feste Sekunden pro Zug", engineSeconds);
        row(p, y++, null, note("0 = Tempo-Einstellung benutzen. Sonst denkt die KI genau so lange (gedeckelt durch die Uhr)."));
        row(p, y++, null, background);
        row(p, y++, null, allowResign);
        difficulty.addActionListener(e -> customElo.setEnabled(difficulty.getSelectedItem() == Difficulty.CUSTOM));
        return p;
    }

    private JPanel gamePanel() {
        JPanel p = form(); int y = 0;
        row(p, y++, "Bedenkzeit (Minuten)", minutes);
        row(p, y++, "Inkrement (Sekunden)", increment);
        row(p, y++, null, note("0 Minuten = ohne Uhr. Eine neue Bedenkzeit gilt ab der naechsten Partie."));
        row(p, y++, null, autoQueen);
        row(p, y++, null, confirm);
        row(p, y++, null, twoPlayers);
        row(p, y++, null, premoves);
        row(p, y++, null, sound);
        row(p, y++, null, note("Fehlklick? Strg+Z nimmt jederzeit zurueck, auch waehrend die KI rechnet."));
        return p;
    }

    private JPanel boardPanel() {
        JPanel p = form(); int y = 0;
        row(p, y++, "Farben", theme);
        row(p, y++, "Figuren", pieceSet);
        row(p, y++, null, coords);
        row(p, y++, null, legal);
        row(p, y++, null, lastMove);
        row(p, y++, null, evalBar);
        row(p, y++, null, engineLine);
        animation.setMajorTickSpacing(100); animation.setPaintTicks(true); animation.setPaintLabels(true);
        row(p, y++, "Animation (ms)", animation);
        return p;
    }

    private JPanel stockfishPanel() {
        JPanel p = form(); int y = 0;
        JPanel pathRow = new JPanel(new BorderLayout(6, 0));
        JButton browse = new JButton("Suchen ...");
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (!path.getText().trim().isEmpty()) chooser.setSelectedFile(new java.io.File(path.getText().trim()));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) path.setText(chooser.getSelectedFile().getAbsolutePath());
        });
        pathRow.add(path, BorderLayout.CENTER); pathRow.add(browse, BorderLayout.EAST);
        row(p, y++, null, useStockfish);
        row(p, y++, null, note("Standard: aus. Die eigene Engine spielt alle Stufen, Stile, Hinweise und die Analyse selbst. "
                + "Mit Stockfish werden Zuege ab 1320 Elo, Tipps und die Bewertungsleiste von Stockfish berechnet."));
        row(p, y++, "Programmdatei", pathRow);
        row(p, y++, null, note("Leer lassen = automatisch suchen (stockfish.exe im Projektordner, Umgebungsvariable STOCKFISH_PATH, ...)."));
        row(p, y++, "Threads", threads);
        row(p, y++, "Hash (MB)", hash);
        row(p, y++, null, note("Mehr Threads und Hash = staerker. Faustregel: Threads = Kerne - 1, Hash 256-1024 MB."));
        return p;
    }

    private void load(Settings s) {
        difficulty.setSelectedItem(s.difficulty);
        customElo.setValue(clamp(s.customElo, 300, 3190));
        customElo.setEnabled(s.difficulty == Difficulty.CUSTOM);
        style.setSelectedItem(s.style);
        opponent.setSelectedItem(s.opponent);
        useBook.setSelected(s.useBook);
        gambit.setSelectedIndex(0);
        for (int i = 1; i < gambit.getItemCount(); i++) if (gambit.getItemAt(i).equals(s.preferredGambit)) gambit.setSelectedIndex(i);
        engineSeconds.setValue(s.engineSeconds);
        background.setSelected(s.backgroundAnalysis);
        allowResign.setSelected(s.allowResign);
        useStockfish.setSelected(s.useStockfish);
        minutes.setValue(s.clockMinutes);
        increment.setValue(s.incrementSeconds);
        autoQueen.setSelected(s.autoQueen);
        confirm.setSelected(s.confirmMoves);
        twoPlayers.setSelected(s.twoPlayers);
        premoves.setSelected(s.premoves);
        sound.setSelected(s.sound);
        tempo.setSelectedIndex(clamp(s.tempo, 0, Settings.TEMPO_NAMES.length - 1));
        theme.setSelectedIndex(clamp(s.theme, 0, Settings.THEME_NAMES.length - 1));
        pieceSet.setSelectedIndex(clamp(s.pieceSet, 0, Settings.PIECE_SET_NAMES.length - 1));
        coords.setSelected(s.showCoordinates);
        legal.setSelected(s.showLegalMoves);
        lastMove.setSelected(s.showLastMove);
        evalBar.setSelected(s.showEvalBar);
        engineLine.setSelected(s.showEngineLine);
        animation.setValue(clamp(s.animationMs, 0, 500));
        path.setText(s.stockfishPath);
        threads.setValue(clamp(s.threads, 1, (Integer) ((SpinnerNumberModel) threads.getModel()).getMaximum()));
        hash.setValue(clamp(s.hashMb, 16, 4096));
    }

    private void apply() {
        int newMinutes = (Integer) minutes.getValue(), newInc = (Integer) increment.getValue();
        timeChanged = newMinutes != settings.clockMinutes || newInc != settings.incrementSeconds;
        settings.difficulty = (Difficulty) difficulty.getSelectedItem();
        settings.customElo = (Integer) customElo.getValue();
        settings.style = (PlayStyle) style.getSelectedItem();
        settings.opponent = (OpponentType) opponent.getSelectedItem();
        settings.useBook = useBook.isSelected();
        settings.preferredGambit = gambit.getSelectedIndex() <= 0 ? "" : (String) gambit.getSelectedItem();
        settings.engineSeconds = (Integer) engineSeconds.getValue();
        settings.backgroundAnalysis = background.isSelected();
        settings.allowResign = allowResign.isSelected();
        settings.useStockfish = useStockfish.isSelected();
        settings.clockMinutes = newMinutes;
        settings.incrementSeconds = newInc;
        settings.autoQueen = autoQueen.isSelected();
        settings.confirmMoves = confirm.isSelected();
        settings.twoPlayers = twoPlayers.isSelected();
        settings.premoves = premoves.isSelected();
        settings.sound = sound.isSelected();
        settings.tempo = tempo.getSelectedIndex();
        settings.theme = theme.getSelectedIndex();
        settings.pieceSet = pieceSet.getSelectedIndex();
        settings.showCoordinates = coords.isSelected();
        settings.showLegalMoves = legal.isSelected();
        settings.showLastMove = lastMove.isSelected();
        settings.showEvalBar = evalBar.isSelected();
        settings.showEngineLine = engineLine.isSelected();
        settings.animationMs = animation.getValue();
        settings.stockfishPath = path.getText().trim();
        settings.threads = (Integer) threads.getValue();
        settings.hashMb = (Integer) hash.getValue();
    }
}
