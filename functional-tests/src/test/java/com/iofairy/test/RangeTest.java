package com.iofairy.test;

import com.iofairy.range.Range;
import com.iofairy.tcf.Try;
import com.iofairy.time.DateTimes;
import com.iofairy.time.TZ;
import com.iofairy.top.G;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.iofairy.range.IntervalType.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link Range} 的测试：of/autoSwap 构造与 toString/toSimpleString 输出、contains 包含判断、
 * hasInfinity/isEmpty 状态、15 组下界/上界别名字段一致性、hashCode 稳定性。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class RangeTest {

    @Nested
    @DisplayName("构造与 contains 判断")
    class RangeConstruction {

        @Test
        @DisplayName("of/autoSwap：null 边界无穷区间、BigDecimal/Date/char/String 区间、toSimpleString/带 formatter/时间戳输出与 contains")
        public void testRange() {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date date1 = Try.tcfs(() -> sdf.parse("2024-02-01 10:20:05"));
            Date date2 = Try.tcfs(() -> sdf.parse("2024-01-30 10:20:05"));
            Date date3 = Try.tcfs(() -> sdf.parse("2024-01-31 10:20:05"));
            Date date4 = Try.tcfs(() -> sdf.parse("2023-12-31 10:20:05"));

            Range<Comparable<?>> range01 = Range.of(null, null, CLOSED);
            Range<BigDecimal> range02 = Range.of(null, null, OPEN);
            Range<BigDecimal> range03 = Range.of(null, new BigDecimal("0.0"), CLOSED);
            Range<BigDecimal> range04 = Range.of(null, new BigDecimal("-0.0"), CLOSED_OPEN);
            Range<BigDecimal> range05 = Range.of(new BigDecimal("10.0"), new BigDecimal("-0.0"), CLOSED_OPEN);
            Range<Date> range06 = Range.of(date1, date1, CLOSED_OPEN);
            Range<Date> range07 = Range.of(date1, date2, CLOSED_OPEN);
            Range<Date> range08 = Range.of(date2, date1, CLOSED_OPEN);
            Range<Character> range09 = Range.of('\'', 'A', CLOSED_OPEN);
            Range<String> range10 = Range.of("hello", "world", CLOSED_OPEN);
            Range<Date> range11 = Range.autoSwap(date1, date2, CLOSED_OPEN);

            assertEquals("(-∞, +∞) --- (-∞, +∞)", range01 + " --- " + range01.toSimpleString());
            assertEquals("(-∞, +∞) --- (-∞, +∞)", range02 + " --- " + range02.toSimpleString());
            assertEquals("(-∞, 0.0] --- (-∞, 0.0]", range03 + " --- " + range03.toSimpleString());
            assertEquals("(-∞, 0.0) --- (-∞, 0.0)", range04 + " --- " + range04.toSimpleString());
            assertEquals("[10.0, 0.0) --- ∅", range05 + " --- " + range05.toSimpleString());
            assertEquals("['2024-02-01 10:20:05', '2024-02-01 10:20:05') --- ∅", range06 + " --- " + range06.toSimpleString());
            assertEquals("['2024-02-01 10:20:05', '2024-01-30 10:20:05') --- ∅", range07 + " --- " + range07.toSimpleString());
            assertEquals("['2024-01-30 10:20:05', '2024-02-01 10:20:05') --- ['2024-01-30 10:20:05', '2024-02-01 10:20:05')", range08 + " --- " + range08.toSimpleString());
            assertEquals("[''', 'A') --- [''', 'A')", range09 + " --- " + range09.toSimpleString());
            assertEquals("[\"hello\", \"world\") --- [\"hello\", \"world\")", range10 + " --- " + range10.toSimpleString());
            assertEquals("['2024-01-30 10:20:05', '2024-02-01 10:20:05') --- ['2024-01-30 10:20:05', '2024-02-01 10:20:05')", range11 + " --- " + range11.toSimpleString());
            assertEquals("['2024-01-30 10:20:05', '2024-02-01 10:20:05') --- ['2024-01-30 02:20:05.000000000 [UTC +00:00 GMT 周二]', '2024-02-01 02:20:05.000000000 [UTC +00:00 GMT 周四]')",
                    range11 + " --- " + range11.toString(DateTimes.DTF_NS_ZONE_OFFSET.withZone(TZ.UTC)));
            assertEquals("['2024-01-30 10:20:05', '2024-02-01 10:20:05') --- [1706581205000, 1706754005000)",
                    range11 + " --- " + range11.toString(DateTimes.DTF_NS_ZONE_OFFSET.withZone(TZ.UTC), true));

            assertTrue(range01.contains(new BigDecimal("-0.0")));
            assertTrue(range02.contains(new BigDecimal("-0.0")));
            assertFalse(range02.contains(null));
            assertTrue(range03.contains(new BigDecimal("-0.0")));
            assertFalse(range04.contains(new BigDecimal("-0.0")));
            assertFalse(range05.contains(new BigDecimal("1")));
            assertFalse(range05.contains(new BigDecimal("10.0")));
            assertFalse(range05.contains(new BigDecimal("-1")));
            assertFalse(range06.contains(date1));
            assertFalse(range06.contains(date2));
            assertFalse(range06.contains(date3));
            assertFalse(range06.contains(date4));
            assertFalse(range07.contains(date1));
            assertFalse(range07.contains(date2));
            assertTrue(range08.contains(date3));
            assertFalse(range08.contains(date4));

            assertTrue(range01.hasInfinity());
            assertTrue(range02.hasInfinity());
            assertTrue(range03.hasInfinity());
            assertTrue(range04.hasInfinity());
            assertFalse(range05.hasInfinity());
            assertFalse(range06.hasInfinity());
            assertFalse(range07.hasInfinity());
            assertFalse(range01.isEmpty);
            assertFalse(range02.isEmpty);
            assertFalse(range03.isEmpty);
            assertFalse(range04.isEmpty);
            assertTrue(range05.isEmpty);
            assertTrue(range06.isEmpty);
            assertTrue(range07.isEmpty);
        }

        @Test
        @DisplayName("下界/上界 15 组别名字段（lowerBound/start/min/...）指向同一引用")
        public void testRange1() {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date date1 = Try.tcfs(() -> sdf.parse("2024-01-30 10:55:05"));
            Date date2 = Try.tcfs(() -> sdf.parse("2024-02-01 10:20:05"));

            Range<BigDecimal> r1 = Range.of(new BigDecimal("-0.15"), new BigDecimal("10.5"), CLOSED_OPEN);
            Range<Date> r2 = Range.of(date1, date2, CLOSED_OPEN);

            List<BigDecimal> lowerBounds1 = Arrays.asList(new BigDecimal("-0.15"),
                    r1.lowerBound, r1.start, r1.min, r1.from, r1.earliest, r1.left, r1.infimum,
                    r1.head, r1.begin, r1.first, r1.origin, r1.source, r1.bottom, r1.floor);
            List<BigDecimal> upperBounds1 = Arrays.asList(new BigDecimal("10.5"),
                    r1.upperBound, r1.end, r1.max, r1.to, r1.latest, r1.right, r1.supremum,
                    r1.tail, r1.finish, r1.last, r1.destination, r1.target, r1.top, r1.ceiling);
            assertEquals(1, lowerBounds1.stream().distinct().count());
            assertEquals(1, upperBounds1.stream().distinct().count());

            List<Date> lowerBounds2 = Arrays.asList(date1,
                    r2.lowerBound, r2.start, r2.min, r2.from, r2.earliest, r2.left, r2.infimum,
                    r2.head, r2.begin, r2.first, r2.origin, r2.source, r2.bottom, r2.floor);
            List<Date> upperBounds2 = Arrays.asList(date2,
                    r2.upperBound, r2.end, r2.max, r2.to, r2.latest, r2.right, r2.supremum,
                    r2.tail, r2.finish, r2.last, r2.destination, r2.target, r2.top, r2.ceiling);
            Set<Date> datesSet1 = new HashSet<>(lowerBounds2);
            Set<Date> datesSet2 = new HashSet<>(upperBounds2);
            assertEquals("[2024-01-30 10:55:05.000]", G.toString(datesSet1));
            assertEquals("[2024-02-01 10:20:05.000]", G.toString(datesSet2));
        }
    }

    @Nested
    @DisplayName("hashCode 稳定性")
    class RangeHash {

        @Test
        @DisplayName("null/1/0 边界 × 四种开闭形态的 hashCode 固定值")
        public void testRangeHash() {
            Range<Comparable<?>> range01 = Range.open(null, null);
            Range<Comparable<?>> range02 = Range.openClosed(null, null);
            Range<Comparable<?>> range03 = Range.closedOpen(null, null);
            Range<Comparable<?>> range04 = Range.closed(null, null);
            Range<Integer> range05 = Range.open(1, null);
            Range<Integer> range06 = Range.openClosed(1, null);
            Range<Integer> range07 = Range.closedOpen(1, null);
            Range<Integer> range08 = Range.closed(1, null);
            Range<Integer> range09 = Range.open(null, 1);
            Range<Integer> range10 = Range.openClosed(null, 1);
            Range<Integer> range11 = Range.closedOpen(null, 1);
            Range<Integer> range12 = Range.closed(null, 1);
            Range<Integer> range13 = Range.open(null, 0);
            Range<Integer> range14 = Range.openClosed(null, 0);
            Range<Integer> range15 = Range.closedOpen(null, 0);
            Range<Integer> range16 = Range.closed(null, 0);

            assertEquals(1236122003, range01.hashCode());
            assertEquals(1236122003, range02.hashCode());
            assertEquals(1236122003, range03.hashCode());
            assertEquals(1236122003, range04.hashCode());
            assertEquals(1236122964, range05.hashCode());
            assertEquals(1236122964, range06.hashCode());
            assertEquals(-1598757631, range07.hashCode());
            assertEquals(-1598757631, range08.hashCode());
            assertEquals(1236122034, range09.hashCode());
            assertEquals(1236122086, range10.hashCode());
            assertEquals(1236122034, range11.hashCode());
            assertEquals(1236122086, range12.hashCode());
            assertEquals(1236122003, range13.hashCode());
            assertEquals(1236122055, range14.hashCode());
            assertEquals(1236122003, range15.hashCode());
            assertEquals(1236122055, range16.hashCode());
        }
    }
}
