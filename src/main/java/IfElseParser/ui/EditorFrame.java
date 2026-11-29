package IfElseParser.ui;

import IfElseParser.ui.dialog.EditorDialogs;
import IfElseParser.ui.dialog.HelpDialog;
import IfElseParser.ui.dialog.TextInfoDialog;

import java.awt.event.*;
import javax.swing.*;
import javax.swing.event.DocumentListener;
import javax.swing.text.Element;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

import IfElseParser.parser.Parser;
import IfElseParser.parser.ParseError;

import java.util.List;
import java.io.InputStream;
import javax.swing.event.DocumentEvent;
import javax.swing.text.Highlighter;
import javax.swing.text.BadLocationException;

public class EditorFrame extends JFrame {
    private static final double EDITOR_SPACE_SHARE = 0.7;
    private static final String APPLICATION_NAME = "IfElseParser";
    private static final String NEW_DOCUMENT_NAME = "Новый документ";
    private static final int EDITOR_FONT_SIZE = 18;

    private final JTextPane editorArea = new JTextPane();
    private final JTextArea outputArea = new JTextArea();
    private final JLabel documentNameLabel = new JLabel(NEW_DOCUMENT_NAME);
    private Path currentFile;
    private String savedText = "";
    private final UndoManager undoManager = new UndoManager();
    private List<ParseError> displayedErrors = List.of();

    private final Action undoAction = createAction("Отменить", () -> {
        if (undoManager.canUndo()) {
            undoManager.undo();
        }
        updateUndoActions();
    });

    private final Action redoAction = createAction("Повторить", () -> {
        if (undoManager.canRedo()) {
            undoManager.redo();
        }
        updateUndoActions();
    });


    public EditorFrame() {
        super(NEW_DOCUMENT_NAME + " — " + APPLICATION_NAME);

        Font editorFont = loadEditorFont();

        editorArea.setFont(editorFont);
        outputArea.setFont(editorFont);
        editorArea.setMargin(new Insets(8, 10, 8, 10));
        outputArea.setMargin(new Insets(8, 10, 8, 10));

        new SyntaxHighlighter(editorArea);
        configureUndo();
        configureWindowClosing();
        configureMenusAndToolBar();
        configureErrorNavigation();
        configureAnalysisReset();

        JSplitPane splitPane = createEditorSplitPane();
        add(splitPane, BorderLayout.CENTER);

        setExtendedState(JFrame.MAXIMIZED_BOTH);
        SwingUtilities.invokeLater(() -> splitPane.setDividerLocation(EDITOR_SPACE_SHARE));
    }

    //--------Настройка интерфейса

    private void configureMenusAndToolBar() {
        // Команды работы с файлами
        Action newDocumentAction = createAction("Создать", this::newDocument);
        Action openAction = createAction("Открыть", this::openDocument);
        Action saveAction = createAction("Сохранить", this::saveDocument);
        Action saveAsAction = createAction("Сохранить как", this::saveDocumentAs);
        Action exitAction = createAction("Выход", this::closeDocumentWindow);

        Action[] fileActions = {newDocumentAction, openAction, saveAction, saveAsAction, exitAction};

        // Команды редактирования
        Action cutAction = createEditorAction("Вырезать", editorArea::cut);
        Action copyAction = createEditorAction("Копировать", editorArea::copy);
        Action pasteAction = createEditorAction("Вставить", editorArea::paste);
        Action deleteAction = createEditorAction("Удалить", () -> editorArea.replaceSelection(""));
        Action selectAllAction = createEditorAction("Выделить всё", editorArea::selectAll);

        Action[] editActions = {
                undoAction, redoAction, cutAction, copyAction, pasteAction, deleteAction, selectAllAction
        };

        Action helpAction = createAction("Вызов справки", () -> HelpDialog.show(this));
        Action aboutAction = createAction("О программе", () -> EditorDialogs.showAbout(this));

        Action[] helpActions = {helpAction, aboutAction};


        Action runAction = createAction("Пуск", this::runParser);
        setJMenuBar(new EditorMenuBar(fileActions, editActions, createTextActions(), runAction, helpActions));

        EditorToolBar toolBar = new EditorToolBar(
                new Action[]{newDocumentAction, openAction, saveAction},
                new Action[]{undoAction, redoAction, copyAction, cutAction, pasteAction},
                runAction,
                helpActions
        );
        add(toolBar.createScrollPane(), BorderLayout.NORTH);
    }

    private void configureErrorNavigation() {
        outputArea.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int offset = outputArea.viewToModel2D(e.getPoint());

                Element root = outputArea.getDocument()
                        .getDefaultRootElement();

                int index = root.getElementIndex(offset);

                if (index >= displayedErrors.size()) {
                    return;
                }

                int position = getErrorPosition(displayedErrors.get(index));

                if (position == -1) {
                    return;
                }

                editorArea.requestFocusInWindow();
                editorArea.setCaretPosition(position);
            }
        });
    }


    private void configureUndo() {
        undoAction.putValue(Action.ACCELERATOR_KEY, KeyStroke.getKeyStroke("control Z"));
        redoAction.putValue(Action.ACCELERATOR_KEY, KeyStroke.getKeyStroke("control Y"));

        editorArea.getDocument().addUndoableEditListener(event -> {
            var edit = event.getEdit();

            if (edit instanceof DocumentEvent documentEvent
                    && documentEvent.getType() == DocumentEvent.EventType.CHANGE) {
                return;
            }

            undoManager.addEdit(edit);
            updateUndoActions();
        });

        updateUndoActions();
    }

    private void configureWindowClosing() {
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeDocumentWindow();
            }
        });
    }


    private void configureAnalysisReset() {
        editorArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                clearAnalysis();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                clearAnalysis();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
    }


    private JSplitPane createEditorSplitPane() {
        outputArea.setEditable(false);

        documentNameLabel.setFont(new Font("Noto Sans", Font.BOLD, 15));
        documentNameLabel.setBorder(
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        );
        documentNameLabel.setToolTipText(NEW_DOCUMENT_NAME);

        JPanel editorPanel = new JPanel(new BorderLayout());
        editorPanel.add(documentNameLabel, BorderLayout.NORTH);
        editorPanel.add(new JScrollPane(editorArea), BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                editorPanel,
                new JScrollPane(outputArea)
        );

        splitPane.setResizeWeight(EDITOR_SPACE_SHARE);
        return splitPane;
    }


//---------------Документы

    private void setDocument(String text, Path path) {
        editorArea.setText(text);
        editorArea.setCaretPosition(0);
        clearAnalysis();

        currentFile = path;
        savedText = text;

        updateWindowTitle();
        resetUndoHistory();
    }

    private void newDocument() {
        if (confirmUnsavedChanges()) {
            setDocument("", null);
        }
    }

    private void openDocument() {
        JFileChooser chooser = FileChooserStyle.createChooser("Открыть файл");

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        if (!confirmUnsavedChanges()) {
            return;
        }

        Path path = chooser.getSelectedFile().toPath();

        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            setDocument(text, path);
        } catch (IOException | SecurityException e) {
            EditorDialogs.showError(
                    this, "Ошибка открытия", "Не удалось открыть файл:\n" + e.getMessage());
        }
    }

    private boolean saveDocument() {
        return currentFile == null ? saveDocumentAs() : writeDocument(currentFile);
    }

    private boolean saveDocumentAs() {
        JFileChooser chooser = FileChooserStyle.createChooser("Сохранить как");

        if (currentFile != null) {
            chooser.setSelectedFile(currentFile.toFile());
        }

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        Path path = chooser.getSelectedFile().toPath();

        if (Files.exists(path) && JOptionPane.showConfirmDialog(
                this,
                "Файл «" + path.getFileName() + "» уже существует. Заменить его?",
                "Подтверждение перезаписи",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        ) != JOptionPane.YES_OPTION) {
            return false;
        }

        return writeDocument(path);
    }

    private boolean writeDocument(Path path) {
        try {
            String text = editorArea.getText();
            Files.writeString(path, text, StandardCharsets.UTF_8);
            currentFile = path;
            savedText = text;
            updateWindowTitle();
            return true;
        } catch (IOException | SecurityException e) {
            EditorDialogs.showError(this, "Ошибка сохранения",
                    "Не удалось сохранить файл:\n" + e.getMessage());
            return false;
        }
    }

    private void closeDocumentWindow() {
        if (confirmUnsavedChanges()) {
            dispose();
        }
    }

    private boolean confirmUnsavedChanges() {
        if (editorArea.getText().equals(savedText)) {
            return true;
        }
        return switch (EditorDialogs.showUnsavedChanges(this)) {
            case SAVE -> saveDocument();
            case DISCARD -> true;
            case CANCEL -> false;
        };
    }

    private void updateWindowTitle() {
        String name = NEW_DOCUMENT_NAME;
        String tooltip = NEW_DOCUMENT_NAME;

        if (currentFile != null) {
            name = currentFile.getFileName().toString();
            tooltip = currentFile.toAbsolutePath().toString();
        }

        setTitle(name + " — " + APPLICATION_NAME);
        documentNameLabel.setText(name);
        documentNameLabel.setToolTipText(tooltip);
    }


//----------Парсер
    private void runParser() {
        editorArea.getHighlighter().removeAllHighlights();

        List<ParseError> errors = new Parser(editorArea.getText()).analyze();
        displayedErrors = errors;

        if (errors.isEmpty()) {
            outputArea.setForeground(new Color(0, 140, 60));
            outputArea.setText("Синтаксических ошибок не обнаружено.");
            outputArea.setCaretPosition(0);
            return;
        }

        StringBuilder result = new StringBuilder();

        for (ParseError error : errors) {
            result.append("Строка ")
                    .append(error.line())
                    .append(", столбец ")
                    .append(error.column())
                    .append(": ")
                    .append(error.message())
                    .append("\n");
        }

        outputArea.setForeground(new Color(200, 50, 50));
        outputArea.setText(result.toString());
        outputArea.setCaretPosition(0);

        highlightErrors(errors);
    }

    private void highlightErrors(List<ParseError> errors) {
        Highlighter highlighter = editorArea.getHighlighter();
        int length = editorArea.getDocument().getLength();

        if (length == 0) {
            return;
        }

        for (ParseError error : errors) {
            int position = getErrorPosition(error);

            if (position == -1) {
                continue;
            }

            int start = Math.min(position, length - 1);

            Highlighter.HighlightPainter painter =
                    (g, p0, p1, bounds, component) -> {
                        try {
                            var view = component.modelToView2D(position);

                            if (view == null) {
                                return;
                            }

                            Rectangle r = view.getBounds();
                            int y = r.y + r.height - 2;

                            g.setColor(Color.RED);
                            g.drawLine(r.x, y, r.x + 10, y);
                        } catch (BadLocationException ignored) {
                        }
                    };

            try {
                highlighter.addHighlight(start, start + 1, painter);
            } catch (BadLocationException ignored) {
            }
        }

        editorArea.repaint();
    }

    private int getErrorPosition(ParseError error) {
        Element root = editorArea.getDocument().getDefaultRootElement();
        Element line = root.getElement(error.line() - 1);

        if (line == null) {
            return -1;
        }

        return Math.min(
                line.getStartOffset() + error.column() - 1,
                editorArea.getDocument().getLength()
        );
    }

    private void clearAnalysis() {
        editorArea.getHighlighter().removeAllHighlights();
        displayedErrors = List.of();
        outputArea.setText("");
        editorArea.repaint();
    }

    // ----------Вспомогательные
    private Action createEditorAction(String name, Runnable command) {
        return createAction(name, () -> {
            editorArea.requestFocusInWindow();
            command.run();
        });
    }


    private static Action createAction(String name, Runnable command) {
        return new AbstractAction(name) {
            @Override
            public void actionPerformed(ActionEvent e) {
                command.run();
            }
        };
    }


    private Action[] createTextActions() {
        String[] titles = {
                "Постановка задачи", "Грамматика",
                "Классификация грамматики", "Метод анализа",
                "Тестовый пример", "Список литературы",
                "Исходный код программы"
        };

        Action[] actions = new Action[titles.length];

        for (int i = 0; i < titles.length; i++) {
            String title = titles[i];
            actions[i] = createAction(title, () -> TextInfoDialog.show(this, title));
        }

        return actions;
    }


    private void updateUndoActions() {
        undoAction.setEnabled(undoManager.canUndo());
        redoAction.setEnabled(undoManager.canRedo());
    }



    private void resetUndoHistory() {
        undoManager.discardAllEdits();
        updateUndoActions();
    }

    private Font loadEditorFont() {
        try (InputStream stream = getClass().getResourceAsStream(
                "/fonts/JetBrainsMono-Regular.ttf")) {

            if (stream == null) {
                throw new IOException("Файл шрифта не найден");
            }

            return Font.createFont(Font.TRUETYPE_FONT, stream)
                    .deriveFont((float) EDITOR_FONT_SIZE);

        } catch (IOException | FontFormatException e) {
            System.err.println("Ошибка загрузки шрифта: " + e.getMessage());
            return new Font("Monospaced", Font.PLAIN, EDITOR_FONT_SIZE);
        }
    }
}
