package IfElseParser.parser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Синтаксический анализатор if-else")
class ParserTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("validPrograms")
    @DisplayName("Корректные конструкции")
    void acceptsValidPrograms(String description, String source) {
        List<ParseError> errors = new Parser(source).analyze();
        assertTrue(errors.isEmpty(), () -> "Корректный код отклонён:\n"
                + source + "\nОшибки: " + errors);
    }

    private static Stream<Arguments> validPrograms() {
        return Stream.of(
                Arguments.of("Обычный if-else", "if (a > b) { x = 10; } else { x = -5; }"),
                Arguments.of("Все логические операции", "if (x >= 10 && y != 0 || z < 5) { result = x; } else { result = 0; }"),
                Arguments.of("Равенство, неравенство, отрицательные числа", "if (a == b || c <= -3) { x = a; } else { y = b; }"),
                Arguments.of("Идентификатор с цифрами", "if (x123 > 42) { result2 = x123; } else { result2 = 0; }"),
                Arguments.of("Скобки без пробелов", "if(a>b){x=1;}else{y=2;}"),
                Arguments.of("Пробелы, табуляция и переносы", "\n  if\t( a >= -10 )\n {\n  x = 0;\n }\n else {\n  y = -25;\n } \n"),
                Arguments.of("Идентификатор длиной 10000", "if (" + "a".repeat(10000)
                        + " > 0) { x = 1; } else { y = 2; }"),
                Arguments.of("Идентификаторы с ключевыми словами",
                        "if(if123>elseValue){if123=1;}else{elseValue=2;}"),
                Arguments.of("Заглавные буквы в идентификаторах",
                        "if(A1>B2){MAX=Else;}else{If=-10;}")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPrograms")
    @DisplayName("Ошибочные конструкции и восстановление")
    void rejectsInvalidPrograms(String description, String source, int expectedCount) {
        List<ParseError> errors = new Parser(source).analyze();
        assertEquals(expectedCount, errors.size(),
                () -> "Неверное количество ошибок для:\n" + source + "\nНайдено: " + errors);
    }

    private static Stream<Arguments> invalidPrograms() {
        return Stream.of(
                Arguments.of("Пустой ввод", "", 1),
                Arguments.of("Нет правого операнда", "if (a >) { x = 1; } else { y = 2; }", 1),
                Arguments.of("Нет точки с запятой", "if (a > b) { x = 1 } else { y = 2; }", 1),
                Arguments.of("Нет else", "if (a > b) { x = 1; }", 1),
                Arguments.of("Идентификатор начинается с цифры", "if (a > b) { 1x = 10; } else { x = 2; }", 1),
                Arguments.of("Неверное ключевое слово ifx", "ifx (a > b) { x = 1; } else { y = 2; }", 1),
                Arguments.of("elsewhere вместо else", "if (a > b) { x = 1; } elsewhere { y = 2; }", 1),
                Arguments.of("Пробел внутри if", "i f (a > b) { x = 1; } else { y = 2; }", 1),
                Arguments.of("Число без цифр в условии", "if (a > -) { x = 1; } else { y = 2; }", 1),
                Arguments.of("Плюс перед числом", "if (a > +1) { x = 1; } else { y = 2; }", 1),
                Arguments.of("Дробное число", "if (a > b) { x = 1.5; } else { y = 2; }", 1),
                Arguments.of("Недопустимый оператор >>", "if (a >> b) { x = 1; } else { y = 2; }", 1),
                Arguments.of("Отрицательное число без цифр", "if (a > b) { x = 1; } else { y = -; }", 1),
                Arguments.of("Лишний текст после if-else", "if (a > b) { x = 1; } else { y = 2; } abc", 1),
                Arguments.of("Два присваивания в первой ветви", "if (a > b) { x = 1; y = 2; } else { z = 3; }", 1),
                Arguments.of("Нет закрывающей )", "if (a > b { x = 1; } else { y = 2; }", 1),
                Arguments.of("Нет } перед else", "if (a > b) { x = 1; else { y = 2; }", 1),
                Arguments.of("Нет последней }", "if (a > b) { x = 1; } else { y = 2;", 1),
                Arguments.of("Нет ; и } в конце", "if (a > b) { x = 1; } else { y = 2", 2),
                Arguments.of("Пропущен =", "if (a > b) { x 10; } else { y = 20; }", 1),
                Arguments.of("Пропущено значение", "if (a > b) { x = ; } else { y = 20; }", 1),
                Arguments.of("Пустая первая ветвь", "if (a > b) { } else { y = 20; }", 1),
                Arguments.of("Пустая первая ветвь и нет }", "if (a > b) { else { y = 20; }", 2),
                Arguments.of("Ошибки в обеих ветвях", "if (a > b) { x = ; } else { y = ; }", 2),
                Arguments.of("Нет ; в обеих ветвях", "if (a > b) { x = 10 } else { y = 20 }", 2),
                Arguments.of("Нет оператора сравнения дважды", "if (a b && c d) { x = 1; } else { y = 2; }", 2),
                Arguments.of("Ошибка в двух сравнениях через &&", "if (a > + && b < -) { x = 1; } else { y = 2; }", 2),
                Arguments.of("Ошибка в первом сравнении через ||", "if (a > + || b < 5) { x = 1; } else { y = 2; }", 1),
                Arguments.of("Ошибка в условии и нет )", "if (a > + { x = 1; } else { y = 2; }", 2),
                Arguments.of("Ложная точка синхронизации else", "if (a > b) { x = + else; } else { y = 20; }", 1),
                Arguments.of("Ошибки в условии и обеих ветвях", "if (a > -) { x = ; } else { y = -; }", 3),
                Arguments.of("Ошибка в условии, пропущены три разделителя", "if (a > && b < c { x = ; else { y = 20 }", 5),
                Arguments.of("Нет ) и трёх разделителей", "if (a > b { x = 10 else { y = 20 }", 4),
                Arguments.of("Нет = и значения в разных ветвях", "if (a > b) { x 10; } else { y = ; }", 2),
                Arguments.of("Нет значения, ; и } перед else", "if (a > b) { x = else { y = 20; }", 3),
                Arguments.of("Лишний символ перед ;", "if (a > b) { x = +; } else { y = 20; }", 1),
                Arguments.of("Отсутствует оператор и правый операнд", "if(a){x=1;}else{y=2;}", 1)
        );
    }

    @Test
    @DisplayName("Восстановление с q: пропущены = и значение")
    void storesMissingAssignmentTokens() {
        List<ParseError> errors = new Parser(
                "if (a > b) { x 10; } else { y = ; }"
        ).analyze();

        assertEquals(2, errors.size());
        assertEquals("Expected: =", errors.get(0).message());
        assertEquals("=", errors.get(0).q());
        assertEquals("Expected: value", errors.get(1).message());
        assertEquals("0", errors.get(1).q());
    }

    @Test
    @DisplayName("Восстановление с q: пропущено значение сравнения")
    void storesMissingComparisonValue() {
        List<ParseError> errors = new Parser(
                "if (a > ) { x = 1; } else { y = 2; }"
        ).analyze();

        assertEquals(1, errors.size());
        assertEquals("Expected: value", errors.getFirst().message());
        assertEquals("0", errors.getFirst().q());
    }

    @Test
    @DisplayName("Восстановление с q: пропущена последовательность ;} перед else")
    void recoversTwoMissingTokensBeforeElse() {
        List<ParseError> errors = new Parser(
                "if (a > b) { x = 10 else { y = 20; }"
        ).analyze();

        assertEquals(2, errors.size());
        assertEquals("Expected: ;", errors.get(0).message());
        assertEquals("Expected: }", errors.get(1).message());
        assertEquals(";}", errors.get(0).q() + errors.get(1).q());
    }

    @Test
    @DisplayName("Восстановление с q: пропущена последовательность ;} в конце файла")
    void recoversTwoMissingTokensAtEof() {
        List<ParseError> errors = new Parser(
                "if (a > b) { x = 1; } else { y = 2"
        ).analyze();

        assertEquals(2, errors.size());
        assertEquals("Expected: ;", errors.get(0).message());
        assertEquals("Expected: }", errors.get(1).message());
        assertEquals(";}", errors.get(0).q() + errors.get(1).q());
    }

    @Test
    @DisplayName("Строка и столбец ошибки отсчитываются с единицы")
    void reportsLineAndColumn() {
        String source = "if (a > b) {\n    x = 10\n} else {\n    y = 20;\n}";
        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(1, errors.size());
        ParseError error = errors.getFirst();
        assertEquals("Expected: ;", error.message());
        assertEquals(2, error.line());
        assertEquals(11, error.column());
        assertEquals(";", error.q());
    }

    @Test
    @DisplayName("Повторный запуск анализатора не сохраняет старые ошибки")
    void clearsErrorsOnRepeatedAnalysis() {
        Parser parser = new Parser("if (a > b) { x = ; } else { y = 2; }");
        List<ParseError> first = parser.analyze();
        List<ParseError> second = parser.analyze();

        assertEquals(1, first.size());
        assertEquals(first, second);
    }


    @Test
    void detectsExtraLettersAndSymbols() {
        String source = """
                if (a+ >= b){
                    max = a;f
                }else{
                    max = b;+
                }
                """;

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(3, errors.size());

        assertEquals(
                List.of(
                        "Unexpected character: +",
                        "Unexpected character: f",
                        "Unexpected character: +"
                ),
                errors.stream().map(ParseError::message).toList()
        );

        assertEquals(
                List.of(1, 2, 4),
                errors.stream().map(ParseError::line).toList()
        );
    }


    @ParameterizedTest(name = "{0}")
    @MethodSource("validComparisons")
    @DisplayName("Допустимые операторы сравнения")
    void acceptsValidComparisons(String source) {
        assertTrue(new Parser(source).analyze().isEmpty());
    }

    private static Stream<String> validComparisons() {
        return Stream.of(
                "if(a>b){x=1;}else{y=2;}",
                "if(a<b){x=1;}else{y=2;}",
                "if(a>=b){x=1;}else{y=2;}",
                "if(a<=b){x=1;}else{y=2;}",
                "if(a==b){x=1;}else{y=2;}",
                "if(a!=b){x=1;}else{y=2;}",

                "if(10>5){x=1;}else{y=2;}",
                "if(-10<-5){x=-1;}else{y=-2;}",
                "if(10>a){x=1;}else{y=2;}",
                "if(a>-10){x=1;}else{y=2;}",

                "if(a>b&&c<d){x=1;}else{y=2;}",
                "if(a>b||c<d){x=1;}else{y=2;}",
                "if(a>b&&c<d||e!=f&&g==h){x=1;}else{y=2;}"
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("missingElements")
    @DisplayName("Пропущенные элементы грамматики")
    void rejectsMissingElements(String description, String source) {
        assertFalse(
                new Parser(source).analyze().isEmpty(),
                source
        );
    }

    private static Stream<Arguments> missingElements() {
        return Stream.of(
                Arguments.of("Нет if",
                        "(a>b){x=1;}else{y=2;}"),

                Arguments.of("Нет открывающей круглой скобки",
                        "if a>b){x=1;}else{y=2;}"),

                Arguments.of("Нет условия целиком",
                        "if(){x=1;}else{y=2;}"),

                Arguments.of("Нет левого операнда",
                        "if(>b){x=1;}else{y=2;}"),

                Arguments.of("Нет оператора сравнения",
                        "if(a b){x=1;}else{y=2;}"),

                Arguments.of("Нет правого операнда",
                        "if(a>){x=1;}else{y=2;}"),

                Arguments.of("Нет закрывающей круглой скобки",
                        "if(a>b{x=1;}else{y=2;}"),

                Arguments.of("Нет первой открывающей фигурной скобки",
                        "if(a>b)x=1;}else{y=2;}"),

                Arguments.of("Нет идентификатора первой ветви",
                        "if(a>b){=1;}else{y=2;}"),

                Arguments.of("Нет знака присваивания первой ветви",
                        "if(a>b){x 1;}else{y=2;}"),

                Arguments.of("Нет значения первой ветви",
                        "if(a>b){x=;}else{y=2;}"),

                Arguments.of("Нет точки с запятой первой ветви",
                        "if(a>b){x=1}else{y=2;}"),

                Arguments.of("Нет первой закрывающей скобки",
                        "if(a>b){x=1;else{y=2;}"),

                Arguments.of("Нет else",
                        "if(a>b){x=1;}{y=2;}"),

                Arguments.of("Нет второй открывающей скобки",
                        "if(a>b){x=1;}else y=2;}"),

                Arguments.of("Нет идентификатора второй ветви",
                        "if(a>b){x=1;}else{=2;}"),

                Arguments.of("Нет знака присваивания второй ветви",
                        "if(a>b){x=1;}else{y 2;}"),

                Arguments.of("Нет значения второй ветви",
                        "if(a>b){x=1;}else{y=;}"),

                Arguments.of("Нет точки с запятой второй ветви",
                        "if(a>b){x=1;}else{y=2}"),

                Arguments.of("Нет последней закрывающей скобки",
                        "if(a>b){x=1;}else{y=2;"),

                Arguments.of("Нет логического оператора",
                        "if(a>b c<d){x=1;}else{y=2;}"),

                Arguments.of("Нет сравнения после &&",
                        "if(a>b&&){x=1;}else{y=2;}"),

                Arguments.of("Нет сравнения после ||",
                        "if(a>b||){x=1;}else{y=2;}")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("malformedElements")
    @DisplayName("Недопустимые элементы грамматики")
    void rejectsMalformedElements(String description, String source) {
        assertFalse(
                new Parser(source).analyze().isEmpty(),
                source
        );
    }

    private static Stream<Arguments> malformedElements() {
        return Stream.of(
                // Ключевые слова

                Arguments.of("Неправильное написание if",
                        "iff(a>b){x=1;}else{y=2;}"),

                Arguments.of("Неправильное написание else",
                        "if(a>b){x=1;}els{y=2;}"),

                Arguments.of("Неправильный регистр if",
                        "IF(a>b){x=1;}else{y=2;}"),

                Arguments.of("Неправильный регистр else",
                        "if(a>b){x=1;}ELSE{y=2;}"),

                // Операторы сравнения

                Arguments.of("Присваивание вместо сравнения",
                        "if(a=b){x=1;}else{y=2;}"),

                Arguments.of("Оператор ===",
                        "if(a===b){x=1;}else{y=2;}"),

                Arguments.of("Оператор >>",
                        "if(a>>b){x=1;}else{y=2;}"),

                Arguments.of("Оператор <<",
                        "if(a<<b){x=1;}else{y=2;}"),

                Arguments.of("Оператор <>",
                        "if(a<>b){x=1;}else{y=2;}"),

                Arguments.of("Оператор =>",
                        "if(a=>b){x=1;}else{y=2;}"),

                Arguments.of("Оператор =<",
                        "if(a=<b){x=1;}else{y=2;}"),

                Arguments.of("Оператор !",
                        "if(a!b){x=1;}else{y=2;}"),

                Arguments.of("Пробел внутри оператора",
                        "if(a> =b){x=1;}else{y=2;}"),

                Arguments.of("Цепочка сравнений",
                        "if(a>b>c){x=1;}else{y=2;}"),

                // Логические операции

                Arguments.of("Одиночный &",
                        "if(a>b&c<d){x=1;}else{y=2;}"),

                Arguments.of("Одиночный |",
                        "if(a>b|c<d){x=1;}else{y=2;}"),

                Arguments.of("Тройной &&&",
                        "if(a>b&&&c<d){x=1;}else{y=2;}"),

                Arguments.of("Тройной |||",
                        "if(a>b|||c<d){x=1;}else{y=2;}"),

                Arguments.of("Два логических оператора подряд",
                        "if(a>b&&||c<d){x=1;}else{y=2;}"),

                Arguments.of("Логический оператор в начале",
                        "if(&&a>b){x=1;}else{y=2;}"),

                Arguments.of("Пробел внутри &&",
                        "if(a>b& &c<d){x=1;}else{y=2;}"),

                // Идентификаторы

                Arguments.of("Идентификатор с цифры",
                        "if(a>b){1x=1;}else{y=2;}"),

                Arguments.of("Подчёркивание в начале",
                        "if(a>b){_x=1;}else{y=2;}"),

                Arguments.of("Подчёркивание внутри",
                        "if(a>b){x_name=1;}else{y=2;}"),

                Arguments.of("Кириллица",
                        "if(a>b){имя=1;}else{y=2;}"),

                Arguments.of("Пробел внутри идентификатора",
                        "if(a>b){x name=1;}else{y=2;}"),

                Arguments.of("Число слева от присваивания",
                        "if(a>b){123=1;}else{y=2;}"),

                // Числа

                Arguments.of("Положительный знак",
                        "if(a>b){x=+10;}else{y=2;}"),

                Arguments.of("Минус без цифр",
                        "if(a>b){x=-;}else{y=2;}"),

                Arguments.of("Два минуса",
                        "if(a>b){x=--10;}else{y=2;}"),

                Arguments.of("Дробное число",
                        "if(a>b){x=1.5;}else{y=2;}"),

                Arguments.of("Буквы после числа",
                        "if(a>b){x=123abc;}else{y=2;}"),

                Arguments.of("Экспоненциальная запись",
                        "if(a>b){x=1e5;}else{y=2;}"),

                Arguments.of("Пробел после минуса",
                        "if(a>b){x=- 10;}else{y=2;}"),

                Arguments.of("Пробел внутри числа",
                        "if(a>b){x=12 34;}else{y=2;}"),

                // Присваивания

                Arguments.of("Сравнение вместо присваивания",
                        "if(a>b){x==1;}else{y=2;}"),

                Arguments.of("Составное присваивание",
                        "if(a>b){x+=1;}else{y=2;}"),

                Arguments.of("Арифметическое выражение",
                        "if(a>b){x=a+b;}else{y=2;}"),

                Arguments.of("Строковый литерал",
                        "if(a>b){x=\"abc\";}else{y=2;}"),

                Arguments.of("Два присваивания",
                        "if(a>b){x=1;y=2;}else{z=3;}"),

                // Структура

                Arguments.of("Пустая первая ветвь",
                        "if(a>b){}else{y=2;}"),

                Arguments.of("Пустая вторая ветвь",
                        "if(a>b){x=1;}else{}"),

                Arguments.of("Вложенный if",
                        "if(a>b){if(c>d){x=1;}else{y=2;}}else{z=3;}"),

                Arguments.of("Вложенные круглые скобки",
                        "if((a>b)){x=1;}else{y=2;}"),

                Arguments.of("Квадратные скобки",
                        "if[a>b]{x=1;}else{y=2;}"),

                Arguments.of("Лишняя ветвь else",
                        "if(a>b){x=1;}else{y=2;}else{z=3;}"),

                Arguments.of("Две конструкции if-else",
                        "if(a>b){x=1;}else{y=2;}if(c>d){x=1;}else{y=2;}"),

                Arguments.of("Комментарий",
                        "if(a>b){/*comment*/x=1;}else{y=2;}"),
                Arguments.of("else как значение",
                        "if(a>b){x=else;}else{y=2;}"),

                Arguments.of("if как значение",
                        "if(a>b){x=if;}else{y=2;}"),

                Arguments.of("if как имя переменной",
                        "if(a>b){if=1;}else{y=2;}"),

                Arguments.of("else как имя переменной",
                        "if(a>b){else=1;}else{y=2;}"),

                Arguments.of("if в условии",
                        "if(if>b){x=1;}else{y=2;}"),

                Arguments.of("else в условии",
                        "if(a>else){x=1;}else{y=2;}")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unexpectedCharacters")
    @DisplayName("Координаты лишних символов")
    void reportsUnexpectedCharacterPosition(
            String description, String source
    ) {
        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(1, errors.size(), errors.toString());

        ParseError error = errors.getFirst();

        assertEquals(1, error.line());
        assertEquals(source.indexOf('@') + 1, error.column());
    }

    private static Stream<Arguments> unexpectedCharacters() {
        return Stream.of(
                Arguments.of("Перед if",
                        "@if(a>b){x=1;}else{y=2;}"),

                Arguments.of("После if",
                        "if @(a>b){x=1;}else{y=2;}"),

                Arguments.of("Перед левым операндом",
                        "if(@a>b){x=1;}else{y=2;}"),

                Arguments.of("После левого операнда",
                        "if(a@>b){x=1;}else{y=2;}"),

                Arguments.of("Перед правым операндом",
                        "if(a>@b){x=1;}else{y=2;}"),

                Arguments.of("После правого операнда",
                        "if(a>b@){x=1;}else{y=2;}"),

                Arguments.of("Перед первой фигурной скобкой",
                        "if(a>b)@{x=1;}else{y=2;}"),

                Arguments.of("Перед первым идентификатором",
                        "if(a>b){@x=1;}else{y=2;}"),

                Arguments.of("После первого идентификатора",
                        "if(a>b){x@=1;}else{y=2;}"),

                Arguments.of("Перед первым значением",
                        "if(a>b){x=@1;}else{y=2;}"),

                Arguments.of("После первого значения",
                        "if(a>b){x=1@;}else{y=2;}"),

                Arguments.of("После первой точки с запятой",
                        "if(a>b){x=1;@}else{y=2;}"),

                Arguments.of("Перед else",
                        "if(a>b){x=1;}@else{y=2;}"),

                Arguments.of("После else",
                        "if(a>b){x=1;}else@{y=2;}"),

                Arguments.of("Перед вторым идентификатором",
                        "if(a>b){x=1;}else{@y=2;}"),

                Arguments.of("После второго идентификатора",
                        "if(a>b){x=1;}else{y@=2;}"),

                Arguments.of("Перед вторым значением",
                        "if(a>b){x=1;}else{y=@2;}"),

                Arguments.of("После второго значения",
                        "if(a>b){x=1;}else{y=2@;}"),

                Arguments.of("После второй точки с запятой",
                        "if(a>b){x=1;}else{y=2;@}"),

                Arguments.of("После всей конструкции",
                        "if(a>b){x=1;}else{y=2;}@")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("recoveryExamples")
    @DisplayName("Продолжение анализа после первой ошибки")
    void continuesAfterError(String description, String source) {
        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(2, errors.size(), errors.toString());

        assertEquals(
                source.indexOf('@') + 1,
                errors.get(0).column()
        );

        assertEquals(
                source.indexOf('+') + 1,
                errors.get(1).column()
        );

        assertEquals(
                "Unexpected character: +",
                errors.get(1).message()
        );
    }

    private static Stream<Arguments> recoveryExamples() {
        return Stream.of(
                Arguments.of("Ошибка перед if",
                        "@if(a>b){x=1;}else{y=2;+}"),

                Arguments.of("Ошибка после if",
                        "if@(a>b){x=1;}else{y=2;+}"),

                Arguments.of("Ошибка перед левым операндом",
                        "if(@a>b){x=1;}else{y=2;+}"),

                Arguments.of("Ошибка перед сравнением",
                        "if(a@>b){x=1;}else{y=2;+}"),

                Arguments.of("Ошибка перед правым операндом",
                        "if(a>@b){x=1;}else{y=2;+}"),

                Arguments.of("Ошибка после условия",
                        "if(a>b)@{x=1;}else{y=2;+}"),

                Arguments.of("Ошибка в первой ветви",
                        "if(a>b){x=@1;}else{y=2;+}"),

                Arguments.of("Ошибка после первого присваивания",
                        "if(a>b){x=1;@}else{y=2;+}"),

                Arguments.of("Ошибка перед else",
                        "if(a>b){x=1;}@else{y=2;+}"),

                Arguments.of("Ошибка после else",
                        "if(a>b){x=1;}else@{y=2;+}")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("extraCharacters")
    @DisplayName("Диагностика лишнего символа")
    void reportsExtraCharacter(
            String description,
            String source,
            String symbol
    ) {
        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(1, errors.size(), errors.toString());

        ParseError error = errors.getFirst();

        assertEquals(
                "Unexpected character: " + symbol,
                error.message()
        );

        assertEquals(source.lastIndexOf(symbol) + 1, error.column());
        assertEquals("", error.q());
    }

    private static Stream<Arguments> extraCharacters() {
        return Stream.of(
                Arguments.of("Плюс перед сравнением",
                        "if(a+>b){x=1;}else{y=2;}", "+"),

                Arguments.of("Плюс после сравнения",
                        "if(a>b+){x=1;}else{y=2;}", "+"),

                Arguments.of("Плюс после первого присваивания",
                        "if(a>b){x=1;+}else{y=2;}", "+"),

                Arguments.of("Лишняя буква",
                        "if(a>b){x=1;f}else{y=2;}", "f"),

                Arguments.of("Лишняя цифра",
                        "if(a>b){x=1;9}else{y=2;}", "9"),

                Arguments.of("Плюс после второго присваивания",
                        "if(a>b){x=1;}else{y=2;+}", "+"),

                Arguments.of("Лишний символ перед else",
                        "if(a>b){x=1;}@else{y=2;}", "@"),

                Arguments.of("Лишний символ после else",
                        "if(a>b){x=1;}else@{y=2;}", "@")
        );
    }

    @Test
    @DisplayName("Пустой ввод с пробельными символами")
    void rejectsWhitespaceOnly() {
        assertFalse(new Parser(" \t\r\n ").analyze().isEmpty());
    }

    @Test
    @DisplayName("Длинное целое число")
    void acceptsLongNumber() {
        String source = "if(a>b){x="
                + "9".repeat(10000)
                + ";}else{y=2;}";

        assertTrue(new Parser(source).analyze().isEmpty());
    }

    @Test
    @DisplayName("Корректный текст с переносами CRLF")
    void acceptsCrLf() {
        String source = "if(a>b){\r\n"
                + "    x=1;\r\n"
                + "}else{\r\n"
                + "    y=2;\r\n"
                + "}";

        assertTrue(new Parser(source).analyze().isEmpty());
    }

    @Test
    @DisplayName("Координаты нескольких ошибок при CRLF")
    void reportsCoordinatesWithCrLf() {
        String source = "if(a>b){\r\n"
                + "    x=1;@\r\n"
                + "}else{\r\n"
                + "    y=2;+\r\n"
                + "}";

        assertEquals(
                List.of(
                        new ParseError(
                                "Unexpected character: @", 2, 9, ""
                        ),
                        new ParseError(
                                "Unexpected character: +", 4, 9, ""
                        )
                ),
                new Parser(source).analyze()
        );
    }

    @Test
    @DisplayName("Лишние символы подряд")
    void rejectsExtraCharacterSequence() {
        String source = "if(a>b){x=1;@#$%}else{y=2;}";

        assertEquals(
                List.of(
                        new ParseError("Unexpected characters: @#$%", 1, 13, "")
                ),
                new Parser(source).analyze()
        );
    }

    @Test
    @DisplayName("Повторный анализ корректной конструкции")
    void repeatedlyAcceptsValidProgram() {
        Parser parser = new Parser("if(a>b){x=1;}else{y=2;}");

        assertTrue(parser.analyze().isEmpty());
        assertTrue(parser.analyze().isEmpty());
    }


    @Test
    void rejectsReservedKeywordAndContinues() {
        String source = "if(a>b){x=else;}else{y=2;+}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(2, errors.size());
        assertEquals("Reserved keyword: else", errors.get(0).message());
        assertEquals(source.indexOf("else") + 1, errors.get(0).column());
        assertEquals("Unexpected character: +", errors.get(1).message());
    }

    @Test
    void recoversMissingFirstBranch() {
        String source = "if(a <= else{max=;}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(
                List.of(
                        "Expected: value",
                        "Expected: )",
                        "Expected: first branch",
                        "Expected: value"
                ),
                errors.stream().map(ParseError::message).toList()
        );

        assertEquals("0", errors.get(0).q());
        assertEquals(")", errors.get(1).q());
        assertEquals("{x=0;}", errors.get(2).q());
    }

    @Test
    void skipsLongUnexpectedSequence() {
        String source = "if alabama(a>b){x=1;abc}else xyz{y=2;}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(
                List.of(
                        "Unexpected characters: alabama",
                        "Unexpected characters: abc",
                        "Unexpected characters: xyz"
                ),
                errors.stream().map(ParseError::message).toList()
        );
    }

    @Test
    void skipsUnexpectedTextBeforeComparisonOperator() {
        String source = "if(a abc def <= b){x=1;}else{y=2;}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(1, errors.size());
        assertEquals("Unexpected characters: abc def",
                errors.getFirst().message());
        assertEquals("", errors.getFirst().q());
    }

    @Test
    void insertsMissingComparisonOperator() {
        String source = "if(a b){x=1;}else{y=2;}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(1, errors.size());
        assertEquals("Expected: comparison operator",
                errors.getFirst().message());
        assertEquals("==", errors.getFirst().q());
    }

    @Test
    void skipsUnexpectedCharacterBeforeEquals() {
        String source = "if(a>b){x@=1;}else{y=2;}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(1, errors.size());
        assertEquals("Unexpected character: @", errors.getFirst().message());
        assertEquals(source.indexOf('@') + 1, errors.getFirst().column());
        assertEquals("", errors.getFirst().q());
    }

    @Test
    void skipsUnexpectedSequenceBeforeEquals() {
        String source = "if(a>b){x abc def =1;}else{y=2;}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(1, errors.size());
        assertEquals("Unexpected characters: abc def",
                errors.getFirst().message());
        assertEquals("", errors.getFirst().q());
    }

    @Test
    void recoversEqualsInBothBranches() {
        String source = "if(a>b){x 1;}else{y 2;}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(2, errors.size());
        assertEquals("Expected: =", errors.get(0).message());
        assertEquals("Expected: =", errors.get(1).message());
        assertEquals("=", errors.get(0).q());
        assertEquals("=", errors.get(1).q());
    }

    @Test
    void recoversInvalidOperandsAndMissingSemicolon() {
        String source = "if(@a<=+b){x=+}else{y=2;}";

        List<ParseError> errors = new Parser(source).analyze();

        assertEquals(
                List.of(
                        "Expected identifier or number",
                        "Expected identifier or number",
                        "Expected identifier or number",
                        "Expected: ;"
                ),
                errors.stream().map(ParseError::message).toList()
        );

        assertEquals(";", errors.get(3).q());
    }

    @Test
    void recoversComplexMalformedCondition() {
        String source = "if alabama a<= m=a else{ max = a;}";

        assertEquals(
                List.of(
                        new ParseError("Expected: (", 1, 3, "("),
                        new ParseError("Unexpected character: a", 1, 12, ""),
                        new ParseError("Unexpected characters: =a", 1, 17, ""),
                        new ParseError("Expected: )", 1, 20, ")"),
                        new ParseError("Expected: first branch", 1, 20, "{x=0;}")
                ),
                new Parser(source).analyze()
        );
    }

    @Test
    void recoversInvalidIdentifierAndValue() {
        String source = "if(a>b){1x=+;}else{y=2;}";

        assertEquals(
                List.of(
                        new ParseError("Expected letter", 1, 9, ""),
                        new ParseError("Expected identifier or number", 1, 12, "")
                ),
                new Parser(source).analyze()
        );
    }
    @Test
    void recoversMissingEqualsAtEof() {
        String source = "if(a>b){x=1;}else{y 2";

        assertEquals(
                List.of(
                        new ParseError("Expected: =", 1, 20, "="),
                        new ParseError("Expected: ;", 1, 22, ";"),
                        new ParseError("Expected: }", 1, 22, "}")
                ),
                new Parser(source).analyze()
        );
    }
    @Test
    void recoversUnfinishedAssignmentAtEof() {
        String source = "if(a>b){x=1;}else{y";

        assertEquals(
                List.of(
                        new ParseError("Expected: =", 1, 20, ""),
                        new ParseError("Expected: }", 1, 20, "}")
                ),
                new Parser(source).analyze()
        );
    }
}
