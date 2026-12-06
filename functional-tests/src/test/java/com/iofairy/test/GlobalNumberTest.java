package com.iofairy.test;

import com.iofairy.top.G;
import com.iofairy.top.O;
import com.iofairy.top.S;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link G} / {@link O} / {@link S} 中数值相关 API 的测试：G.toString 数组与单值格式化、O.compare 跨类型比较、
 * O.indexOfMax / O.indexOfMin 最大最小值下标、O.isDouble 判定、O.toBigDecimal 转换、S.format 数字格式化（含 NaN/∞ 与 RoundingMode）。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class GlobalNumberTest {

    @Nested
    @DisplayName("G.toString 数值格式化")
    class NumberToString {

        @Test
        @DisplayName("toString：Object[]/double[]/Double[]/float[]/Number[]/List 与单值（NaN/∞/-∞/BigDecimal/超长 double）")
        public void testNumberToString() {
            Object[] objects = {"this is string", 1.0f, 100, 1, 'a', null, 0.0d / 0.0, Float.POSITIVE_INFINITY, 0f, 0d, 0, -0.0f, Double.NEGATIVE_INFINITY,
                    -10.000198f, 897.66897975569d, new BigDecimal("-100.1000000"), -9999999999.120000000089569999d};
            double[] ds = {0.0d / 0.0, Float.POSITIVE_INFINITY, 1.0f, Double.NEGATIVE_INFINITY, 10.000198f, 897.66897975569d, 9999999999.120000000089569999d};
            Double[] ds1 = {-0.0d / 0.0, -0.01 / 0.0, null, Double.NEGATIVE_INFINITY, 10.000198d, 897.66897975569d, 9999999999.120000000089569999d};
            float[] fs = {0.0f / -0.0f, 0.01f / 0.0f, Float.NEGATIVE_INFINITY, -10.000198f, 897.66897975569f};
            Number[] ns = {0.0d / 0.0, Float.POSITIVE_INFINITY, 1.0f, null, Double.NEGATIVE_INFINITY, 10.000198f, 897.66897975569d,
                    new BigDecimal("100.1000000"), 9999999999l, 9999999999.120000000089569999d};
            Object o = 9999999999.120000000089569999d;
            Object o1 = 0.01 / 0.0;
            Object o2 = Double.NEGATIVE_INFINITY;
            Number n = 897.66897975569d;
            Number n1 = 0.01 / 0.0;
            Number n2 = Double.NEGATIVE_INFINITY;
            double d = 897.66897975569d;
            double d1 = 0.01 / 0.0;
            double d2 = Double.NEGATIVE_INFINITY;
            List<Object> objectsList = Arrays.asList(objects);
            List<Number> numberList = Arrays.asList(ns);

            assertEquals("[\"this is string\", 1.0, 100, 1, 'a', null, NaN, ∞, 0.0, 0.0, 0, 0.0, -∞, -10.000198, 897.66898, -100.1, -9999999999.12]", G.toString(objects));
            assertEquals("[NaN, ∞, 1.0, -∞, 10.000198, 897.66898, 9999999999.12]", G.toString(ds));
            assertEquals("[NaN, -∞, null, -∞, 10.000198, 897.66898, 9999999999.12]", G.toString(ds1));
            assertEquals("[NaN, ∞, -∞, -10.000198, 897.669]", G.toString(fs));
            assertEquals("[NaN, ∞, 1.0, null, -∞, 10.000198, 897.66898, 100.1, 9999999999, 9999999999.12]", G.toString(ns));
            assertEquals("9999999999.12", G.toString(o));
            assertEquals("∞", G.toString(o1));
            assertEquals("-∞", G.toString(o2));
            assertEquals("897.66898", G.toString(n));
            assertEquals("∞", G.toString(n1));
            assertEquals("-∞", G.toString(n2));
            assertEquals("897.66898", G.toString(d));
            assertEquals("∞", G.toString(d1));
            assertEquals("-∞", G.toString(d2));
            assertEquals("[\"this is string\", 1.0, 100, 1, 'a', null, NaN, ∞, 0.0, 0.0, 0, 0.0, -∞, -10.000198, 897.66898, -100.1, -9999999999.12]", G.toString(objectsList));
            assertEquals("[NaN, ∞, 1.0, null, -∞, 10.000198, 897.66898, 100.1, 9999999999, 9999999999.12]", G.toString(numberList));
        }
    }

    @Nested
    @DisplayName("O.compare 跨类型比较")
    class CompareNumber {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.GlobalNumberTest#compareNumberCases")
        @DisplayName("compare：null/NaN/±∞/BigDecimal/BigInteger/±0.0 的三态与 -2 不可比较")
        public void testCompareNumber(String label, Supplier<Integer> compare, int expected) {
            assertEquals(expected, compare.get().intValue(), label);
        }
    }

    @Nested
    @DisplayName("O.indexOfMax / O.indexOfMin")
    class IndexOfMaxOrMin {

        @Test
        @DisplayName("indexOfMax / indexOfMin：基本类型数组（int/long/short/char/byte/double/float，含 NaN/±∞/空/null）")
        public void testIndexOfMaxOrMin1() {
            int i = 5;
            int[] nullIs = null;
            long[] ls = {};
            int[] is = {3, 5, 9, 4, 1};
            short[] ss = {20, 1, 5};
            char[] cs = {'a', 'A', 'z', '9'};
            byte[] bs = {20, -11, 5, 50};
            double[] ds = {20.0, 19.79, Double.NaN, 20.01, 19.81};
            float[] fs = {-20.0f, -19.79f, Float.NaN, -20.01f, -19.81f};
            double[] ds1 = {Double.NaN};
            double[] ds2 = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
            double[] ds3 = {Double.NaN, Double.POSITIVE_INFINITY, 20.01, 19.81, Double.NEGATIVE_INFINITY};
            float[] fs1 = {Float.NaN};
            float[] fs2 = {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY};
            float[] fs3 = {Float.NaN, Float.POSITIVE_INFINITY, -20.01f, -19.81f, Float.NEGATIVE_INFINITY};

            assertEquals(0, O.indexOfMax(new int[]{i}));
            assertEquals(-1, O.indexOfMax(nullIs));
            assertEquals(-1, O.indexOfMax(ls));
            assertEquals(2, O.indexOfMax(is));
            assertEquals(0, O.indexOfMax(ss));
            assertEquals(2, O.indexOfMax(cs));
            assertEquals(3, O.indexOfMax(bs));
            assertEquals(3, O.indexOfMax(ds));
            assertEquals(1, O.indexOfMax(fs));
            assertEquals(-1, O.indexOfMax(ds1));
            assertEquals(1, O.indexOfMax(ds2));
            assertEquals(1, O.indexOfMax(ds3));
            assertEquals(-1, O.indexOfMax(fs1));
            assertEquals(1, O.indexOfMax(fs2));
            assertEquals(1, O.indexOfMax(fs3));

            assertEquals(0, O.indexOfMin(new int[]{i}));
            assertEquals(-1, O.indexOfMin(nullIs));
            assertEquals(-1, O.indexOfMin(ls));
            assertEquals(4, O.indexOfMin(is));
            assertEquals(1, O.indexOfMin(ss));
            assertEquals(3, O.indexOfMin(cs));
            assertEquals(1, O.indexOfMin(bs));
            assertEquals(1, O.indexOfMin(ds));
            assertEquals(3, O.indexOfMin(fs));
            assertEquals(-1, O.indexOfMin(ds1));
            assertEquals(2, O.indexOfMin(ds2));
            assertEquals(4, O.indexOfMin(ds3));
            assertEquals(-1, O.indexOfMin(fs1));
            assertEquals(2, O.indexOfMin(fs2));
            assertEquals(4, O.indexOfMin(fs3));
        }

        @Test
        @DisplayName("indexOfMax / indexOfMin：包装类型数组（Number[]，含 null 元素与 NaN/±∞）")
        public void testIndexOfMaxOrMin2() {
            Integer i = null;
            Double[] nullDs = null;
            Long[] ls = new Long[0];
            Number[] ns = {null, BigInteger.valueOf(200), new BigDecimal("100.0005"), 1, null};
            Long nullL = null;
            double d = 0.05;
            BigDecimal bigDecimal = BigDecimal.valueOf(100.50);
            long l = 101;
            byte b = 20;
            Number[] ns1 = {Double.NaN};
            Number[] ns2 = {Double.POSITIVE_INFINITY, null, Float.NaN, Double.NEGATIVE_INFINITY, Double.NaN};
            Number[] ns3 = {Double.POSITIVE_INFINITY, Float.NaN, null, Double.NEGATIVE_INFINITY, Double.NaN, 20.01, 19.81, Double.NEGATIVE_INFINITY};
            Number[] ns4 = {i, nullL, d, bigDecimal, l, b};

            assertEquals(-1, O.indexOfMax(nullDs));
            assertEquals(-1, O.indexOfMax(ls));
            assertEquals(1, O.indexOfMax(ns));
            assertEquals(0, O.indexOfMax(ns1));
            assertEquals(2, O.indexOfMax(ns2));
            assertEquals(1, O.indexOfMax(ns3));
            assertEquals(4, O.indexOfMax(ns4));

            assertEquals(-1, O.indexOfMin(nullDs));
            assertEquals(-1, O.indexOfMin(ls));
            assertEquals(3, O.indexOfMin(ns));
            assertEquals(0, O.indexOfMin(ns1));
            assertEquals(3, O.indexOfMin(ns2));
            assertEquals(3, O.indexOfMin(ns3));
            assertEquals(2, O.indexOfMin(ns4));
        }
    }

    @Nested
    @DisplayName("O.isDouble 判定")
    class IsDouble {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.GlobalNumberTest#isDoubleCases")
        @DisplayName("isDouble：仅 Double 类型（含 NaN/±∞）为 true，Float 不算")
        public void testIsDouble(String label, Number input, boolean expected) {
            assertEquals(expected, O.isDouble(input), label);
        }
    }

    @Nested
    @DisplayName("O.toBigDecimal 转换")
    class ToBigDecimal {

        @Test
        @DisplayName("toBigDecimal：NaN/±∞ 抛 NumberFormatException、null 返回 null、float/double/BigDecimal/BigInteger 正常转换")
        public void testToBigDecimal() {
            assertThrows(NumberFormatException.class, () -> O.toBigDecimal(Double.NaN));
            assertThrows(NumberFormatException.class, () -> O.toBigDecimal(0.0d / 0.0));
            assertThrows(NumberFormatException.class, () -> O.toBigDecimal(Double.POSITIVE_INFINITY));
            assertThrows(NumberFormatException.class, () -> O.toBigDecimal(Double.NEGATIVE_INFINITY));
            assertThrows(NumberFormatException.class, () -> O.toBigDecimal(Float.NaN));
            assertThrows(NumberFormatException.class, () -> O.toBigDecimal(Float.POSITIVE_INFINITY));
            assertThrows(NumberFormatException.class, () -> O.toBigDecimal(Float.NEGATIVE_INFINITY));
            assertNull(O.toBigDecimal(null));
            assertEquals("1.0001", G.toString(O.toBigDecimal(1.0001f)));
            assertEquals("9999999999.12", G.toString(O.toBigDecimal(9999999999.120000000089569999d)));
            assertEquals("100.1", G.toString(O.toBigDecimal(new BigDecimal("100.1000000"))));
            assertEquals("-789789789789789789889789779.0", G.toString(O.toBigDecimal(new BigInteger("-789789789789789789889789779"))));
            // BigDecimal.valueOf(float) 保留 float 的二进制精度表示（0.10000000149011612），而 toBigDecimal(float) 输出人类可读的 0.1
            assertEquals("0.10000000149011612", BigDecimal.valueOf(0.1f).toString());
            assertEquals("0.1", G.toString(O.toBigDecimal(0.1f)));
            assertEquals("9.999999974752427E-7", BigDecimal.valueOf(0.000001f).toString());
            assertEquals("0.000001", G.toString(O.toBigDecimal(0.000001f)));
        }
    }

    @Nested
    @DisplayName("S.format 数字格式化")
    class Format {

        @Test
        @DisplayName("format：#.### / 0.000 / 0.00 / 百分比 pattern × NaN/±∞/float/double/long/BigDecimal × 默认/HALF_EVEN/UP 舍入与 null 处理")
        public void testFormat() {
            String pattern1 = "#.###";
            String pattern2 = "0.000";
            String pattern3 = "0.00";
            String pattern4 = "0.0%";
            String pattern5 = "0.00%";
            String pattern6 = "#.##%";

            assertEquals("NaN", S.format(0.0d / 0.0, pattern1));
            assertEquals("∞", S.format(Float.POSITIVE_INFINITY, pattern1));
            assertEquals("-∞", S.format(Double.NEGATIVE_INFINITY, pattern1));
            assertEquals("1", S.format(1.0f, pattern1));
            assertEquals("9999999999.12", S.format(9999999999.120000000089569999d, pattern1));
            assertEquals("9999999999", S.format(9999999999l, pattern1));
            assertEquals("-10", S.format(-10.000198f, pattern1));
            assertEquals("-∞", S.format(-0.01 / 0.0, pattern1));
            assertEquals("897.669", S.format(897.66897975569f, pattern1));
            assertEquals("NaN", S.format(Double.NaN, pattern1));
            assertEquals("NaN", S.format(0.0d / 0.0, pattern2));
            assertEquals("∞", S.format(Float.POSITIVE_INFINITY, pattern2));
            assertEquals("-∞", S.format(Double.NEGATIVE_INFINITY, pattern2));
            assertEquals("1.00", S.format(1.0f, pattern3));
            assertEquals("9999999999.120", S.format(9999999999.120000000089569999d, pattern2));
            assertEquals("9999999999.000", S.format(9999999999l, pattern2));
            assertEquals("-10.000", S.format(-10.000198f, pattern2));
            assertEquals("-∞", S.format(-0.01 / 0.0, pattern2));
            assertEquals("897.669", S.format(897.66897975569f, pattern2));
            assertEquals("NaN", S.format(Float.NaN, pattern2));
            assertEquals("NaN", S.format(0.0d / 0.0, pattern4));
            assertEquals("∞%", S.format(Float.POSITIVE_INFINITY, pattern5));
            assertEquals("-∞%", S.format(Double.NEGATIVE_INFINITY, pattern5));
            assertEquals("100%", S.format(1.0f, pattern6));
            assertEquals("999999999912%", S.format(9999999999.120000000089569999d, pattern6));
            assertEquals("999999999900.00%", S.format(9999999999l, pattern5));
            assertEquals("-1000.02%", S.format(-10.000198f, pattern5));
            assertEquals("-∞%", S.format(-0.01 / 0.0, pattern5));
            assertEquals("89766.90%", S.format(897.66897975569f, pattern5));
            assertEquals("NaN", S.format(Float.NaN, pattern5));
            assertEquals("100%", S.format(BigDecimal.valueOf(1.00003), "#.##%"));
            assertEquals("100.00%", S.format(BigDecimal.valueOf(1.00003), "0.00%"));
            assertEquals("100.01%", S.format(BigDecimal.valueOf(1.00005), "#.##%"));
            assertEquals("100.01%", S.format(BigDecimal.valueOf(1.00005), "0.00%"));
            assertEquals("1", S.format(BigDecimal.valueOf(1.003), "#.##"));
            assertEquals("1.00", S.format(BigDecimal.valueOf(1.003), "0.00"));
            assertEquals("1.01", S.format(BigDecimal.valueOf(1.005), "#.##"));
            assertEquals("1.01", S.format(BigDecimal.valueOf(1.005), "0.00"));
            assertEquals("0", S.format(null, "0.00", true));
            assertEquals("null", S.format(null, "0.00"));
            assertEquals("100%", S.format(BigDecimal.valueOf(1.00003), "#.##%", RoundingMode.HALF_EVEN));
            assertEquals("100.00%", S.format(BigDecimal.valueOf(1.00003), "0.00%", RoundingMode.HALF_EVEN));
            assertEquals("100%", S.format(BigDecimal.valueOf(1.00005), "#.##%", RoundingMode.HALF_EVEN));
            assertEquals("100.00%", S.format(BigDecimal.valueOf(1.00005), "0.00%", RoundingMode.HALF_EVEN));
            assertEquals("1", S.format(BigDecimal.valueOf(1.003), "#.##", RoundingMode.HALF_EVEN));
            assertEquals("1.00", S.format(BigDecimal.valueOf(1.003), "0.00", RoundingMode.HALF_EVEN));
            assertEquals("1", S.format(BigDecimal.valueOf(1.005), "#.##", RoundingMode.HALF_EVEN));
            assertEquals("1.00", S.format(BigDecimal.valueOf(1.005), "0.00", RoundingMode.HALF_EVEN));
            assertEquals("100.01%", S.format(BigDecimal.valueOf(1.00003), "#.##%", RoundingMode.UP));
            assertEquals("100.01%", S.format(BigDecimal.valueOf(1.00003), "0.00%", RoundingMode.UP));
            assertEquals("100.01%", S.format(BigDecimal.valueOf(1.00005), "#.##%", RoundingMode.UP));
            assertEquals("100.01%", S.format(BigDecimal.valueOf(1.00005), "0.00%", RoundingMode.UP));
            assertEquals("1.01", S.format(BigDecimal.valueOf(1.003), "#.##", RoundingMode.UP));
            assertEquals("1.01", S.format(BigDecimal.valueOf(1.003), "0.00", RoundingMode.UP));
            assertEquals("1.01", S.format(BigDecimal.valueOf(1.005), "#.##", RoundingMode.UP));
            assertEquals("1.01", S.format(BigDecimal.valueOf(1.005), "0.00", RoundingMode.UP));
        }
    }

    /* ==============================================================================================================
     *                                                      Provider
     * ============================================================================================================== */

    static Stream<Arguments> compareNumberCases() {
        return Stream.of(
                Arguments.of("null vs null", (Supplier<Integer>) () -> O.compare(null, null), -2),
                Arguments.of("null vs 数值", (Supplier<Integer>) () -> O.compare(null, 111111789789.00000), -2),
                Arguments.of("数值 vs null", (Supplier<Integer>) () -> O.compare(1, null), -2),
                Arguments.of("double vs BigDecimal（等值）", (Supplier<Integer>) () -> O.compare(111111789789.0, BigDecimal.valueOf(111111789789.00000)), 0),
                Arguments.of("double vs BigInteger（整数部分大）", (Supplier<Integer>) () -> O.compare(111111789789.0000102D, BigInteger.valueOf(111111789789L)), 1),
                Arguments.of("double vs double（精度差异）", (Supplier<Integer>) () -> O.compare(111111789789.000001, 111111789789.00010), -1),
                Arguments.of("NaN vs NaN", (Supplier<Integer>) () -> O.compare(Double.NaN, Float.NaN), 0),
                Arguments.of("NaN vs 正无穷", (Supplier<Integer>) () -> O.compare(Double.NaN, Double.POSITIVE_INFINITY), 1),
                Arguments.of("超大 BigDecimal vs 正无穷", (Supplier<Integer>) () -> O.compare(new BigDecimal("99999999999999999999999999.9999999999"), Double.POSITIVE_INFINITY), -1),
                Arguments.of("超大负 BigDecimal vs 负无穷", (Supplier<Integer>) () -> O.compare(new BigDecimal("-99999999999999999999999999.9999999999"), Double.NEGATIVE_INFINITY), 1),
                Arguments.of("-0.0 vs +0.0", (Supplier<Integer>) () -> O.compare(-0.0, +0.0), 0),
                Arguments.of("-1.0 vs BigDecimal(-1.0)", (Supplier<Integer>) () -> O.compare(-1.0, new BigDecimal("-1.0")), 0),
                Arguments.of("NaN vs null", (Supplier<Integer>) () -> O.compare(Float.NaN, null), -2),
                Arguments.of("float vs double（1.001 精度损失后等值）", (Supplier<Integer>) () -> O.compare(1.001f, 1.001d), 0),
                Arguments.of("负无穷 vs 负无穷", (Supplier<Integer>) () -> O.compare((-0.0001d / 0.0), Double.NEGATIVE_INFINITY), 0),
                Arguments.of("正无穷 vs 正无穷", (Supplier<Integer>) () -> O.compare((0.0001d / 0.0), Double.POSITIVE_INFINITY), 0)
        );
    }

    static Stream<Arguments> isDoubleCases() {
        return Stream.of(
                Arguments.of("null", null, false),
                Arguments.of("Float 0.1f", 0.1f, false),
                Arguments.of("Double 0.2d", 0.2d, true),
                Arguments.of("整数 987", 987, false),
                Arguments.of("Double.NaN", Double.NaN, true),
                Arguments.of("Double.NEGATIVE_INFINITY", Double.NEGATIVE_INFINITY, true),
                Arguments.of("Double.POSITIVE_INFINITY", Double.POSITIVE_INFINITY, true),
                Arguments.of("Float.NaN", Float.NaN, false),
                Arguments.of("Float.NEGATIVE_INFINITY", Float.NEGATIVE_INFINITY, false),
                Arguments.of("Float.POSITIVE_INFINITY", Float.POSITIVE_INFINITY, false)
        );
    }
}
