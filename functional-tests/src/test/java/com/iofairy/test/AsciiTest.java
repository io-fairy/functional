package com.iofairy.test;

import com.iofairy.string.Ascii;
import com.iofairy.top.G;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link Ascii} 的测试：NUL 常量、toLower/toUpper/toLowerFirstChar/toUpperFirstChar 大小写转换、countCases 大小写与数字统计。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class AsciiTest {

    @Test
    @DisplayName("NUL 常量 = '\\0'")
    public void testNUL() {
        assertEquals('\0', Ascii.NUL);
    }

    @Nested
    @DisplayName("大小写转换")
    class ToUpperLower {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.AsciiTest#upperLowerCases")
        @DisplayName("toLower / toUpper / toLowerFirstChar / toUpperFirstChar（含 null 与空串）")
        public void testToUpperLower(String label, String input, String lower, String upper, String lowerFirst, String upperFirst) {
            assertEquals(lower, Ascii.toLower(input), label);
            assertEquals(upper, Ascii.toUpper(input), label);
            assertEquals(lowerFirst, Ascii.toLowerFirstChar(input), label);
            assertEquals(upperFirst, Ascii.toUpperFirstChar(input), label);
        }
    }

    @Nested
    @DisplayName("大小写与数字统计")
    class CountCases {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.AsciiTest#countCasesProvider")
        @DisplayName("countCases：[大写数, 小写数, 数字数]（含中英文混合）")
        public void testCountCases(String label, String input, String expected) {
            assertEquals(expected, G.toString(Ascii.countCases(input)), label);
        }
    }

    static Stream<Arguments> upperLowerCases() {
        return Stream.of(
                Arguments.of("null 输入",
                        null, null, null, null, null),
                Arguments.of("空串",
                        "", "", "", "", ""),
                Arguments.of("首字母小写 + 大写后缀",
                        "toUpperFirstCharABCDEFG",
                        "toupperfirstcharabcdefg", "TOUPPERFIRSTCHARABCDEFG",
                        "toUpperFirstCharABCDEFG", "ToUpperFirstCharABCDEFG"),
                Arguments.of("首字母大写 + 小写后缀",
                        "ToUpperFirstCharabcdefg",
                        "toupperfirstcharabcdefg", "TOUPPERFIRSTCHARABCDEFG",
                        "toUpperFirstCharabcdefg", "ToUpperFirstCharabcdefg"),
                Arguments.of("下划线开头（首字符非字母，转换无效）",
                        "_ToUpperFirstCharabcdefg",
                        "_toupperfirstcharabcdefg", "_TOUPPERFIRSTCHARABCDEFG",
                        "_ToUpperFirstCharabcdefg", "_ToUpperFirstCharabcdefg")
        );
    }

    static Stream<Arguments> countCasesProvider() {
        return Stream.of(
                Arguments.of("null 输入", null, "[0, 0, 0]"),
                Arguments.of("空串", "", "[0, 0, 0]"),
                Arguments.of("纯 ASCII（5 大写 8 小写 8 数字）", "$%^678 AblkjAE hhByyZ", "[5, 8, 8]"),
                Arguments.of("中英混合（中文穿插不干扰统计）", "$%^678中Ablkj文AEhhB字y符yZ", "[5, 8, 10]")
        );
    }
}
