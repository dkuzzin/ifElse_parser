package IfElseParser.ui.dialog;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TextInfoDialog {
    private static final Dimension CONTENT_SIZE = new Dimension(820, 520);

    private static final String[] SOURCE_FILES = {
            "IfElseParser/Main.java",
            "IfElseParser/parser/Parser.java",
            "IfElseParser/parser/ParseError.java",
            "IfElseParser/ui/EditorFrame.java",
            "IfElseParser/ui/EditorMenuBar.java",
            "IfElseParser/ui/EditorToolBar.java",
            "IfElseParser/ui/SyntaxHighlighter.java",
            "IfElseParser/ui/ToolBarIcon.java",
            "IfElseParser/ui/FileChooserStyle.java",
            "IfElseParser/ui/dialog/EditorDialogs.java",
            "IfElseParser/ui/dialog/HelpDialog.java",
            "IfElseParser/ui/dialog/TextInfoDialog.java"
    };

    private TextInfoDialog() {
    }

    public static void show(JFrame owner, String title) {
        JDialog dialog = new JDialog(owner, title, true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JTextArea text = createTextArea(title);

        JScrollPane scroll = new JScrollPane(text);

        JButton closeButton = EditorDialogs.createButton("Закрыть");
        closeButton.addActionListener(event -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        buttons.add(closeButton);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        content.add(scroll, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(closeButton);

        dialog.getRootPane().registerKeyboardAction(
                event -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        dialog.setMinimumSize(new Dimension(480, 300));
        dialog.setPreferredSize(CONTENT_SIZE);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    static JTextArea createTextArea(String title) {
        boolean codeLike = title.equals("Грамматика")
                || title.equals("Тестовый пример")
                || title.equals("Исходный код программы");

        JTextArea text = new JTextArea(contentFor(title));
        text.setFont(new Font(
                codeLike ? "Monospaced" : "Noto Sans",
                Font.PLAIN,
                codeLike ? 14 : 16
        ));
        text.setEditable(false);
        text.setLineWrap(!codeLike);
        text.setWrapStyleWord(!codeLike);
        text.setCaretPosition(0);
        text.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        return text;
    }

    private static String contentFor(String title) {
        return switch (title) {

            case "Постановка задачи" -> """
                    ПОСТАНОВКА ЗАДАЧИ

                    Цель работы — разработать синтаксический анализатор условного оператора if-else языка Java с графическим интерфейсом.

                    Входные данные — текст одной конструкции:

                    if (условие) {
                        переменная = значение;
                    } else {
                        переменная = значение;
                    }

                    Условие состоит из сравнений идентификаторов и целых десятичных чисел. Допустимые операторы сравнения: >, <, >=, <=, ==, !=. Сравнения могут объединяться операторами && и ||; && имеет более высокий приоритет.

                    Идентификаторы состоят из латинских букв и цифр и начинаются с буквы. Слова if и else зарезервированы; регистр учитывается. Перед целым числом допускается знак минус.

                    Обе ветви обязательны, каждая содержит ровно одно присваивание. Вложенные условные операторы, арифметические выражения и дополнительные скобки для группировки условия не поддерживаются.

                    Анализатор проверяет соответствие текста заданной грамматике, сообщает об ошибках с указанием строки и столбца, выполняет нейтрализацию и по возможности продолжает анализ.

                    Программа поддерживает редактирование текста, работу с файлами UTF-8, синтаксическую подсветку и переход к месту ошибки. Введённый код не исполняется.
                    """;

            case "Грамматика" -> """
                    КОНТЕКСТНО-СВОБОДНАЯ ГРАММАТИКА

                    G[<IfElse>] = (Z, VT, VN, P)

                    Z = <IfElse>
                    VT = {a, ..., z, A, ..., Z, 0, ..., 9,
                          (, ), {, }, ;, =, >, <, !, &, |, -}
                    VN = {<IfElse>, <Condition>, <OrTail>, <AndExpr>, <AndTail>,
                          <Comparison>, <CompareOp>, <Value>, <Assignment>,
                          <Identifier>, <IdTail>, <Number>, <Sign>, <NumTail>,
                          <Letter>, <Digit>}

                    ПРОДУКЦИИ P

                    1.  <IfElse> -> if ( <Condition> ) { <Assignment> } else { <Assignment> }
                    2.  <Condition> -> <AndExpr> <OrTail>
                    3.  <OrTail> -> || <AndExpr> <OrTail> | ε
                    4.  <AndExpr> -> <Comparison> <AndTail>
                    5.  <AndTail> -> && <Comparison> <AndTail> | ε
                    6.  <Comparison> -> <Value> <CompareOp> <Value>
                    7.  <CompareOp> -> > | < | >= | <= | == | !=
                    8.  <Value> -> <Identifier> | <Number>
                    9.  <Assignment> -> <Identifier> = <Value> ;
                    10. <Identifier> -> <Letter> <IdTail>
                    11. <IdTail> -> <Letter> <IdTail> | <Digit> <IdTail> | ε
                    12. <Number> -> <Sign> <Digit> <NumTail>
                    13. <Sign> -> - | ε
                    14. <NumTail> -> <Digit> <NumTail> | ε
                    15. <Letter> -> 'a' | ... | 'z' | 'A' | ... | 'Z'
                    16. <Digit> -> '0' | ... | '9'

                    ОБОЗНАЧЕНИЯ

                    ->    правило вывода
                    |     выбор альтернативы
                    ε     пустая цепочка
                    <...> нетерминальный символ

                    ДОПОЛНИТЕЛЬНЫЕ ОГРАНИЧЕНИЯ

                    При распознавании идентификаторов цепочки if и else
                    исключаются как служебные слова. Имена if123, elseValue,
                    If и Else допустимы.

                    Пробельные символы обрабатываются отдельно от продукций.
                    Они допускаются между элементами, но не внутри ключевых
                    слов, идентификаторов, чисел и составных операторов.
                    """;

            case "Классификация грамматики" -> """
                    КЛАССИФИКАЦИЯ ГРАММАТИКИ

                    Грамматика G[<IfElse>] относится к типу 2 по классификации Хомского — контекстно-свободным грамматикам.

                    Каждая продукция имеет вид:

                    A -> α

                    где A — один нетерминал, α — цепочка терминалов и нетерминалов, в том числе пустая цепочка ε.

                    Например:

                    <Condition> -> <AndExpr> <OrTail>
                    <Assignment> -> <Identifier> = <Value> ;

                    В представленном виде грамматика не является автоматной (тип 3): некоторые продукции содержат несколько нетерминалов в правой части и не соответствуют праволинейной или леволинейной форме.

                    Грамматика не является S-грамматикой: некоторые правые части начинаются с нетерминала, например <AndExpr> в продукции <Condition>.

                    Праворекурсивные продукции <OrTail> и <AndTail> позволяют распознавать последовательности сравнений. Структура грамматики задаёт более высокий приоритет && по сравнению с ||.
                    """;

            case "Метод анализа" -> """
                    МЕТОД СИНТАКСИЧЕСКОГО АНАЛИЗА

                    Для распознавания конструкций применяется метод рекурсивного спуска. Основным нетерминалам соответствуют процедуры класса Parser.

                    analyze() сбрасывает состояние анализатора и запускает ifElse(). Нумерация строк и столбцов начинается с единицы.

                    ifElse() распознаёт обязательные элементы условного оператора и вызывает condition() и assignment().

                    condition() и andExpr() обрабатывают логические операции || и && соответственно. Продукции OrTail и AndTail реализованы циклами.

                    comparison() распознаёт два значения и оператор сравнения. assignment() распознаёт идентификатор, знак равенства, значение и точку с запятой. value() распознаёт идентификатор или число.

                    matchesRequired() проверяет ожидаемую последовательность без её чтения. match() пропускает пробельные символы и читает ожидаемую последовательность, если она присутствует. advance() перемещает позицию и обновляет координаты.

                    ДИАГНОСТИКА И НЕЙТРАЛИЗАЦИЯ

                    Нейтрализация реализована с использованием принципов метода Айронса [1]. В теоретическом алгоритме определяются возможные продолжения недостроенных кустов дерева разбора, отбрасывается ошибочный фрагмент и формируется восстановительная цепочка q.

                    В программе допустимые точки продолжения анализа заданы заранее для соответствующих процедур грамматики. Дерево разбора явно не строится.

                    neutralize() регистрирует ошибку, её координаты и цепочку q; при пустой q вызывает recoverTo().

                    recoverTo() пропускает символы до точки продолжения анализа или конца текста, не считывая найденную границу.

                    expectOrInsert() распознаёт обязательный элемент, отбрасывает лишний фрагмент или виртуально восстанавливает пропущенный элемент, когда это возможно.

                    Например, для пропущенной точки с запятой формируется q = ";". При отбрасывании лишней последовательности q = ε. Исходный текст при восстановлении не изменяется.

                    РЕЗУЛЬТАТ АНАЛИЗА

                    analyze() возвращает список объектов ParseError, содержащих сообщение, строку, столбец и восстановительную цепочку q. Пустой список означает отсутствие обнаруженных синтаксических ошибок. Интерфейс выводит сообщения и отмечает позиции ошибок.
                    """;

            case "Тестовый пример" -> """
                    ТЕСТОВЫЕ ПРИМЕРЫ

                    1. Корректная конструкция

                    if (a > b) { x = 10; } else { x = -5; }

                    Результат: ошибок нет.

                    2. Составное логическое условие

                    if (x >= 10 && y != 0 || z < 5) {
                        result = x;
                    } else {
                        result = 0;
                    }

                    Результат: ошибок нет.

                    3. Пропущенная точка с запятой

                    if (a > b) {
                        x = 10
                    } else {
                        y = 20;
                    }

                    Результат: 1 ошибка, q = ";".

                    4. Несколько синтаксических ошибок

                    if (a > -) {
                        x = ;
                    } else {
                        y = -;
                    }

                    Результат: 3 ошибки — два числа без цифр и
                    отсутствующее значение первого присваивания.

                    5. Пропущенные завершающие символы

                    if (a > b) {
                        x = 1;
                    } else {
                        y = 2

                    Результат: 2 ошибки. Восстановительные цепочки
                    q1 = ";", q2 = "}".

                    6. Лишние последовательности символов

                    if alabama (a >= b) {
                        max = a; abc
                    } else xyz {
                        max = b;
                    }

                    Результат: 3 ошибки; отбрасываются alabama, abc и xyz.

                    7. Комбинированная нейтрализация

                    if alabama a<= m=a else{ max = a;}

                    Результат: 5 ошибок. Пропускаются a и =a,
                    восстанавливаются круглые скобки и первая ветвь.
                    Вторая ветвь распознаётся без ошибок.

                    8. Локальная нейтрализация

                    if (@a <= +b) {
                        1x = +
                    } else {
                        y = ;
                    }

                    Результат: 6 ошибок. Анализ продолжается внутри
                    повреждённых сравнений и присваиваний.

                    АВТОМАТИЗИРОВАННОЕ ТЕСТИРОВАНИЕ

                    Класс ParserTest содержит 200 тестовых проверок JUnit 5.
                    Проверяются корректность конструкций, диагностика,
                    координаты ошибок, восстановительные цепочки q,
                    продолжение анализа и повторный запуск анализатора.

                    Запуск тестов из корня Maven-проекта:

                    mvn test
                    """;

            case "Список литературы" -> """
                    СПИСОК ИСПОЛЬЗОВАННЫХ ИСТОЧНИКОВ

                    1. Шорников Ю. В. Теория языков программирования: проектирование и реализация : учебное пособие. — Новосибирск : Изд-во НГТУ, 2022. — 290 с. ISBN 978-5-7782-4817-5.

                    2. The Java Language Specification. Java SE 21 Edition.
                    https://docs.oracle.com/javase/specs/jls/se21/html/

                    3. Java Platform, Standard Edition 21 API Specification. Package javax.swing.
                    https://docs.oracle.com/en/java/javase/21/docs/api/java.desktop/javax/swing/package-summary.html

                    4. JUnit 5 User Guide.
                    https://docs.junit.org/5.11.4/user-guide/index.html
                    """;

            case "Исходный код программы" -> loadSources();

            default -> "Информация для этого пункта не найдена.";
        };
    }

    private static String loadSources() {
        StringBuilder result = new StringBuilder(
                "ИСХОДНЫЙ КОД ПРОГРАММЫ IFELSEPARSER\n\n"
        );

        int loaded = 0;

        for (String name : SOURCE_FILES) {
            String source = null;

            // Попытка прочитать исходник из ресурсов JAR.
            try (InputStream stream = TextInfoDialog.class
                    .getResourceAsStream("/sources/" + name)) {

                if (stream != null) {
                    source = new String(
                            stream.readAllBytes(),
                            StandardCharsets.UTF_8
                    );
                }
            } catch (IOException ignored) {
                // Попробуем прочитать файл из каталога проекта.
            }

            // При запуске из IntelliJ IDEA.
            if (source == null) {
                try {
                    source = Files.readString(
                            Path.of("src/main/java", name),
                            StandardCharsets.UTF_8
                    );
                } catch (IOException ignored) {
                    // Исходный файл не найден.
                }
            }

            if (source != null) {
                result.append("========== ")
                        .append(name)
                        .append(" ==========\n\n")
                        .append(source)
                        .append("\n\n");

                loaded++;
            }
        }

        if (loaded == 0) {
            return """
                    Исходные файлы не найдены.

                    Для просмотра кода запустите приложение
                    из корневого каталога Maven-проекта.

                    При автономном запуске JAR исходные файлы
                    должны быть дополнительно включены в ресурсы.
                    """;
        }

        return result.toString();
    }
}
