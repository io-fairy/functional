package com.iofairy.test;

import com.iofairy.except.ConditionsNotMetException;
import com.iofairy.except.OutOfBoundsException;
import com.iofairy.range.Range;
import com.iofairy.range.Ranges;
import com.iofairy.time.DateTime;
import com.iofairy.time.DateTimes;
import com.iofairy.time.TZ;
import com.iofairy.top.G;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link Ranges} 的测试：split 均分区间（含偏斜系数与开闭区间形态）、非法参数校验、
 * parseRange 字符串解析（数值/字符/日期时间/∅/∞）、inferPossibleRangeType 区间类型推断。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class RangesTest {

    @Nested
    @DisplayName("split 均分区间")
    class DivideRange {

        @Test
        @DisplayName("split：正负区间 × 正负偏斜系数 × closedOpen/openClosed 形态")
        public void testDivideRange() {
            List<Range<Long>> ranges1 = Ranges.split(0, 500, 5, 0);
            List<Range<Long>> ranges2 = Ranges.split(-600, -100, 5, -0.1f);
            List<Range<Long>> ranges3 = Ranges.split(-100, 400, 5, 0.1f);
            List<Range<Long>> ranges4 = Ranges.split(2, 48900568, 6, -0.1f);
            List<Range<Long>> ranges5 = Ranges.split(0, 5, 5, 0);
            List<Range<Long>> ranges6 = Ranges.split(0, 5, 5, -0.2f);
            List<Range<Long>> ranges7 = Ranges.split(Range.openClosed(-100L, 400L), 5, 0.1f);
            List<Range<Long>> ranges8 = Ranges.split(Range.openClosed(2L, 48900568L), 6, -0.1f);

            assertEquals("[[0, 100), [100, 200), [200, 300), [300, 400), [400, 500)]", ranges1.toString());
            assertEquals("[[-600, -478), [-478, -368), [-368, -269), [-269, -180), [-180, -100)]", ranges2.toString());
            assertEquals("[[-100, -18), [-18, 72), [72, 171), [171, 280), [280, 400)]", ranges3.toString());
            assertEquals("[[2, 10436576), [10436576, 19829492), [19829492, 28283116), [28283116, 35891378), [35891378, 42738813), [42738813, 48900568)]", ranges4.toString());
            assertEquals("[[0, 1), [1, 2), [2, 3), [3, 4), [4, 5)]", ranges5.toString());
            assertEquals("[[0, 1), [1, 2), [2, 3), [3, 4), [4, 5)]", ranges6.toString());
            assertEquals("[(-100, -18], (-18, 72], (72, 171], (171, 280], (280, 400]]", ranges7.toString());
            assertEquals("[(2, 10436576], (10436576, 19829492], (19829492, 28283116], (28283116, 35891378], (35891378, 42738813], (42738813, 48900568]]", ranges8.toString());
        }
    }

    @Nested
    @DisplayName("split 参数校验")
    class CheckArgument {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.RangesTest#checkArgumentCases")
        @DisplayName("非法 range 形态 / splitCount < 2 / 区间长度不足 / skewRatio 越界 / 无穷区间")
        public void testCheckArgument(String label, Supplier<Object> call, Class<? extends Exception> exceptionClass, String message) {
            Exception e = assertThrows(exceptionClass, call::get, label);
            assertEquals(message, e.getMessage(), label);
        }
    }

    @Nested
    @DisplayName("parseRange 字符串解析")
    class ParseRange {

        @Test
        @DisplayName("parseRange：byte/BigInteger/char/DateTime/LocalDate/double/BigDecimal/带 formatter/时间戳/Calendar/∅")
        public void testParseRange() {
            Range<Byte> byteRange = Ranges.parseRange("( 0 ,  -1 )", byte.class);
            Range<BigInteger> biRange = Ranges.parseRange("[-∞ ,  -1]", BigInteger.class);
            Range<Character> charRange = Ranges.parseRange("(-∞ ,  +∞]", char.class);
            Range<Character> charRange1 = Ranges.parseRange("(''' ,  'a']", char.class);
            DateTime dt = DateTime.of("2025-07-05");
            Range<DateTime> dtRange = Ranges.parseRange("∅", (Class<DateTime>) dt.getClass());
            Range<LocalDate> ldRange = Ranges.parseRange("[ -∞ ,   '2025/3/1')", LocalDate.class);
            Range<Double> doubleRange = Ranges.parseRange("[-9032565856500000000.69420144556655484565455 ,  1.5]", double.class);
            Range<Double> doubleRange1 = Ranges.parseRange("[-903256585 ,  1]", double.class);
            Range<BigDecimal> dbRange = Ranges.parseRange("[-9032565856500000000.69420144556655484565455 ,  1.4654654649494616165]", BigDecimal.class);
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("y M d H:m");
            Range<DateTime> dtRange1 = Ranges.parseRange("( '2025 7 6 18:50' ,  '2025 7 7 10:2' ]", DateTime.class, dtf);
            dtf = dtf.withZone(TZ.UTC);
            Range<DateTime> dtRange2 = Ranges.parseRange("( '2025 7 6 18:50' ,  '2025 7 7 10:2' ]", DateTime.class, dtf);
            Range<DateTime> dtRange3 = Ranges.parseRange("('2025-07-06 18:50:20.000 [UTC +00:00]', '2025-07-07 10:02:16.000 [UTC +00:00]']", DateTime.class, null);
            Range<DateTime> dtRange4 = Ranges.parseRange("(1735660800000 ,  1755571819180]", DateTime.class, null);
            Range<Calendar> dtRange5 = Ranges.parseRange("∅", Calendar.class);

            assertEquals("(0, -1)", byteRange.toString());
            assertEquals("(-∞, -1]", biRange.toString());
            assertEquals("(-∞, +∞)", charRange.toString());
            assertEquals("(''', 'a']", charRange1.toString());
            assertTrue(charRange1.lowerBound == '\'');
            assertEquals("('1970-01-01 08:00:00', '1970-01-01 08:00:00')", dtRange.toString());
            assertEquals("(-∞, '2025-03-01')", ldRange.toString());
            assertEquals("[-9032565856499999700.0, 1.5]", doubleRange.toString());
            assertEquals("[-903256585.0, 1.0]", doubleRange1.toString());
            assertEquals("[-9032565856500000000.69420144556655484565455, 1.4654654649494616165]", dbRange.toString());
            assertEquals("-9032565856500000000.69420144556655484565455", G.toString(dbRange.lowerBound, 30));
            assertEquals("('2025-07-06 18:50:00', '2025-07-07 10:02:00']", dtRange1.toString());
            assertEquals("('2025-07-06 18:50:00.000 [UTC +00:00]', '2025-07-07 10:02:00.000 [UTC +00:00]']", dtRange2.toString(DateTimes.DTF_MS_ZONE_OFFSET));
            assertEquals("('2025-07-06 18:50:20.000 [UTC +00:00]', '2025-07-07 10:02:16.000 [UTC +00:00]']", dtRange3.toString(DateTimes.DTF_MS_ZONE_OFFSET));
            assertEquals("('2025-01-01 00:00:00', '2025-08-19 10:50:19']", dtRange4.toString());
            assertEquals("('1970-01-01 08:00:00', '1970-01-01 08:00:00')", dtRange5.toString());
        }
    }

    @Nested
    @DisplayName("inferPossibleRangeType 类型推断")
    class InferPossibleRangeType {

        @Test
        @DisplayName("char/Integer/Long/DateTime/Double/BigDecimal 推断与非法字符串抛 IllegalArgumentException")
        public void testInferPossibleRangeType() {
            String s01 = "(''' ,  'a']";
            String s02 = "∅";
            String s03 = "[-∞ ,  -1]";
            String s04 = "[ '2025/01/01' ,   '2025/3/1')";
            String s05 = "[-9032658.694256587 ,  1.5]";
            String s06 = "[-903256585 ,  1]";
            String s07 = "[-9032565856500000000.69420144556655484565455 ,  1.4654654649494616165]";
            String s08 = "(-∞ ,  +∞]";
            String s09 = "(''' ,  '']";
            String s10 = null;
            String s11 = "[null ,  1]";
            String s12 = "[56944656546465465465464984898 ,  -1]";
            String s13 = "( 1756985546550 ,  1756995546550]";
            String s14 = "( 1756985546550 ,  -175699554655]";
            String s15 = "( 1756985546550 ,  +∞]";

            assertSame(Character.class, Ranges.inferPossibleRangeType(s01, false));
            assertSame(Integer.class, Ranges.inferPossibleRangeType(s02, false));
            assertSame(Long.class, Ranges.inferPossibleRangeType(s03, false));
            assertSame(DateTime.class, Ranges.inferPossibleRangeType(s04, false));
            assertSame(Double.class, Ranges.inferPossibleRangeType(s05, false));
            assertSame(Long.class, Ranges.inferPossibleRangeType(s06, false));
            assertSame(BigDecimal.class, Ranges.inferPossibleRangeType(s07, false));
            assertSame(Integer.class, Ranges.inferPossibleRangeType(s08, false));
            assertSame(BigInteger.class, Ranges.inferPossibleRangeType(s12, false));
            assertSame(Long.class, Ranges.inferPossibleRangeType(s13, false));
            assertSame(Long.class, Ranges.inferPossibleRangeType(s14, true));
            assertSame(DateTime.class, Ranges.inferPossibleRangeType(s15, true));
            assertSame(BigInteger.class, Ranges.inferPossibleRangeType(s12, true));
            assertSame(DateTime.class, Ranges.inferPossibleRangeType(s13, true));

            Exception e1 = assertThrows(IllegalArgumentException.class, () -> Ranges.inferPossibleRangeType(s09, false));
            assertEquals("The string '(''' ,  '']' cannot be parsed to a `Range` instance. ", e1.getMessage());
            Exception e2 = assertThrows(IllegalArgumentException.class, () -> Ranges.inferPossibleRangeType(s10, false));
            assertEquals("The string 'null' cannot be parsed to a `Range` instance. ", e2.getMessage());
            Exception e3 = assertThrows(IllegalArgumentException.class, () -> Ranges.inferPossibleRangeType(s11, false));
            assertEquals("The string '[null ,  1]' cannot be parsed to a `Range` instance. ", e3.getMessage());
        }
    }

    /* ==============================================================================================================
     *                                                      Provider
     * ============================================================================================================== */

    static Stream<Arguments> checkArgumentCases() {
        return Stream.of(
                Arguments.of("open 区间非法（必须半开区间）",
                        (Supplier<Object>) () -> Ranges.split(Range.open(0L, 500L), 1, 0),
                        ConditionsNotMetException.class, "The `range` must be half open interval! "),
                Arguments.of("splitCount < 2",
                        (Supplier<Object>) () -> Ranges.split(Range.closedOpen(0L, 500L), 1, 0),
                        ConditionsNotMetException.class, "Parameter `splitCount` must ≥ 2! "),
                Arguments.of("区间长度不足 splitCount",
                        (Supplier<Object>) () -> Ranges.split(0, 4, 5, 0),
                        ConditionsNotMetException.class, "(`endIndex` - `beginIndex`) must be ≥ `splitCount`! "),
                Arguments.of("skewRatio 越界（-1 不在 (-1, 1) 内）",
                        (Supplier<Object>) () -> Ranges.split(Range.closedOpen(0L, 500L), 5, -1),
                        OutOfBoundsException.class, "数值超出所允许的范围，当前值为：[-1.0]。参数`skewRatio`的取值范围为：(-1, 1)。"),
                Arguments.of("range 上下界均为 null（非半开区间）",
                        (Supplier<Object>) () -> Ranges.split(Range.closedOpen(null, null), 5, -1),
                        ConditionsNotMetException.class, "The `range` must be half open interval! "),
                Arguments.of("上界为 null（无穷区间）",
                        (Supplier<Object>) () -> Ranges.split(Range.closedOpen(1L, null), 5, -1),
                        ConditionsNotMetException.class, "The `range` can't be an infinite interval! ")
        );
    }
}
