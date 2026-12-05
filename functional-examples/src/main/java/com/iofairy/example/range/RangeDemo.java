/*
 * Copyright (C) 2021 iofairy, <https://github.com/io-fairy/functional>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.iofairy.example.range;

import com.iofairy.range.Range;
import com.iofairy.range.Ranges;
import com.iofairy.time.DateTime;
import com.iofairy.time.DateTimes;
import com.iofairy.time.TZ;
import com.iofairy.tcf.Try;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static com.iofairy.range.IntervalType.*;

/**
 * Range & Ranges Demo: mathematical intervals with open/closed bounds,
 * infinite bounds, auto-swapping, empty ranges, contains checks,
 * range splitting and range parsing (including date/time ranges).
 *
 * @author GG
 * @since 0.7.1
 */
public class RangeDemo {
    public static void main(String[] args) {
        rangeOfBasics();
        System.out.println();
        dateTimeRanges();
        System.out.println();
        containsSemantics();
        System.out.println();
        isEmptyAndInfinity();
        System.out.println();
        boundAliases();
        System.out.println();
        rangesSplit();
        System.out.println();
        rangesParse();
        System.out.println();
        inferRangeType();
    }

    /*
     * Range.of accepts null as +/-infinity. IntervalType controls bound inclusivity:
     * CLOSED / OPEN / CLOSED_OPEN / OPEN_CLOSED.
     * note: a reversed range is NOT auto-swapped by Range.of - it's simply empty (∅).
     */
    private static void rangeOfBasics() {
        System.out.println(">>>>> Range.of: interval types & infinite bounds <<<<<");
        Range<BigDecimal> all = Range.of(null, null, CLOSED);
        Range<BigDecimal> openAll = Range.of(null, null, OPEN);
        Range<BigDecimal> toZero = Range.of(null, new BigDecimal("0.0"), CLOSED);
        Range<BigDecimal> zeroOpen = Range.of(null, new BigDecimal("-0.0"), CLOSED_OPEN);
        Range<BigDecimal> reversed = Range.of(new BigDecimal("10.0"), new BigDecimal("-0.0"), CLOSED_OPEN);
        Range<Character> charRange = Range.of('\'', 'A', CLOSED_OPEN);
        Range<String> strRange = Range.of("hello", "world", CLOSED_OPEN);

        System.out.println("all:       " + all + " --- " + all.toSimpleString());
        System.out.println("openAll:   " + openAll + " --- " + openAll.toSimpleString() + "   (all-open unbounded range is still non-empty)");
        System.out.println("toZero:    " + toZero + " --- " + toZero.toSimpleString());
        System.out.println("zeroOpen:  " + zeroOpen + " --- " + zeroOpen.toSimpleString());
        System.out.println("reversed:  " + reversed + " --- " + reversed.toSimpleString() + "            (lower > upper -> empty)");
        System.out.println("charRange: " + charRange + " --- " + charRange.toSimpleString());
        System.out.println("strRange:  " + strRange + " --- " + strRange.toSimpleString());

        System.out.println("\n---- shorthand factories & autoSwap ----");
        System.out.println("Range.closed(1, 5):       " + Range.closed(1, 5));
        System.out.println("Range.open(1, 5):         " + Range.open(1, 5));
        System.out.println("Range.closedOpen(1, 5):   " + Range.closedOpen(1, 5));
        System.out.println("Range.openClosed(1, 5):   " + Range.openClosed(1, 5));
        System.out.println("Range.autoSwap(10, 1, CLOSED_OPEN): " + Range.autoSwap(10, 1, CLOSED_OPEN).toSimpleString()
                + "   (bounds are swapped automatically)");
    }

    /*
     * date/time ranges work like any Comparable. formatting is the highlight:
     * - plain toString:             bounds rendered via their own toString
     * - toString(dtf):              bounds rendered with a DateTimeFormatter (zone applied)
     * - toString(dtf, true):        bounds rendered as epoch millis (for storage / JSON)
     */
    private static void dateTimeRanges() {
        System.out.println(">>>>> Range<Date>: date/time intervals <<<<<");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Date d1 = Try.tcfs(() -> sdf.parse("2024-01-30 10:20:05"));
        Date d2 = Try.tcfs(() -> sdf.parse("2024-02-01 10:20:05"));

        Range<Date> dateRange = Range.of(d1, d2, CLOSED_OPEN);
        Range<Date> dateEmpty = Range.of(d2, d2, CLOSED_OPEN);
        Range<Date> dateSwapped = Range.autoSwap(d2, d1, CLOSED_OPEN);

        System.out.println("dateRange:  " + dateRange + " --- " + dateRange.toSimpleString());
        System.out.println("dateEmpty:  " + dateEmpty.toSimpleString() + "   (same bounds + half-open -> empty)");
        System.out.println("dateSwapped:" + dateSwapped.toSimpleString() + "  (autoSwap fixes the order)");

        System.out.println("\n---- formatted output with zone ----");
        System.out.println("toString(DTF_NS_ZONE_OFFSET.withZone(UTC)):");
        System.out.println("        " + dateRange.toString(DateTimes.DTF_NS_ZONE_OFFSET.withZone(TZ.UTC)));
        System.out.println("toString(DTF_NS_ZONE_OFFSET.withZone(UTC), true)  (epoch millis):");
        System.out.println("        " + dateRange.toString(DateTimes.DTF_NS_ZONE_OFFSET.withZone(TZ.UTC), true));

        System.out.println("\n---- LocalDate / DateTime ranges ----");
        Range<LocalDate> ldRange = Range.closedOpen(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 1));
        System.out.println("Range<LocalDate>: " + ldRange);
        DateTime dt1 = DateTime.of("2025-07-06 18:50:00");
        DateTime dt2 = DateTime.of("2025-07-07 10:02:00");
        Range<DateTime> dtRange = Range.openClosed(dt1, dt2);
        System.out.println("Range<DateTime>:  " + dtRange);
    }

    /*
     * contains honors bound inclusivity precisely:
     * closed lower bound includes the endpoint, open upper bound excludes it.
     * an empty or reversed range contains nothing - even its own bounds.
     */
    private static void containsSemantics() {
        System.out.println(">>>>> contains: boundary semantics <<<<<");
        Range<BigDecimal> closedOpen = Range.of(new BigDecimal("-0.15"), new BigDecimal("10.5"), CLOSED_OPEN);
        System.out.println("closedOpen(-0.15, 10.5): " + closedOpen.toSimpleString());
        System.out.println("contains(-0.15): " + closedOpen.contains(new BigDecimal("-0.15")) + "   (lower bound is closed)");
        System.out.println("contains(10.5):  " + closedOpen.contains(new BigDecimal("10.5")) + "    (upper bound is open)");
        System.out.println("contains(1):     " + closedOpen.contains(new BigDecimal("1")));
        System.out.println("contains(null):  " + closedOpen.contains(null) + "        (null is never contained)");

        Range<BigDecimal> reversed = Range.of(new BigDecimal("10.0"), new BigDecimal("-0.0"), CLOSED_OPEN);
        System.out.println("\nreversed range [10.0, -0.0) is empty:");
        System.out.println("contains(10.0): " + reversed.contains(new BigDecimal("10.0")) + "   (false - own bound rejected too)");

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Date d1 = Try.tcfs(() -> sdf.parse("2024-01-30 10:20:05"));
        Date d2 = Try.tcfs(() -> sdf.parse("2024-02-01 10:20:05"));
        Range<Date> dateRange = Range.of(d1, d2, CLOSED_OPEN);
        System.out.println("\ndate range " + dateRange.toSimpleString() + ":");
        System.out.println("contains('2024-01-30 10:20:05'): " + dateRange.contains(d1));
        System.out.println("contains('2024-02-01 10:20:05'): " + dateRange.contains(d2) + "   (open upper bound)");
        System.out.println("contains('2024-01-31 10:20:05'): " + dateRange.contains(Try.tcfs(() -> sdf.parse("2024-01-31 10:20:05"))));
    }

    /*
     * hasInfinity: any bound is null. isEmpty: the range contains no value at all
     * (reversed ranges and single-point half-open ranges are empty;
     *  all-open unbounded ranges are NOT empty).
     */
    private static void isEmptyAndInfinity() {
        System.out.println(">>>>> hasInfinity / isEmpty <<<<<");
        Range<BigDecimal> all = Range.of(null, null, CLOSED);
        Range<BigDecimal> openAll = Range.of(null, null, OPEN);
        Range<BigDecimal> finite = Range.of(new BigDecimal("-0.15"), new BigDecimal("10.5"), CLOSED_OPEN);
        Range<BigDecimal> reversed = Range.of(new BigDecimal("10.0"), new BigDecimal("-0.0"), CLOSED_OPEN);

        System.out.println("all:      " + all.toSimpleString() + "  ->  hasInfinity: " + all.hasInfinity() + ", isEmpty: " + all.isEmpty);
        System.out.println("openAll:  " + openAll.toSimpleString() + "  ->  hasInfinity: " + openAll.hasInfinity() + ", isEmpty: " + openAll.isEmpty);
        System.out.println("finite:   " + finite.toSimpleString() + "  ->  hasInfinity: " + finite.hasInfinity() + ", isEmpty: " + finite.isEmpty);
        System.out.println("reversed: " + reversed.toSimpleString() + "  ->  hasInfinity: " + reversed.hasInfinity() + ", isEmpty: " + reversed.isEmpty);
    }

    /*
     * the lower/upper bounds expose 15 aliases each, so you can pick the one
     * that reads best in your domain: math (infimum/supremum), stream (head/tail),
     * database (floor/ceiling), business (from/to), ...
     */
    private static void boundAliases() {
        System.out.println(">>>>> bound field aliases <<<<<");
        Range<Integer> r = Range.closedOpen(1, 100);
        boolean lowerAllSame = r.lowerBound == r.start && r.start == r.min && r.min == r.from
                && r.from == r.earliest && r.earliest == r.left && r.left == r.infimum
                && r.infimum == r.head && r.head == r.begin && r.begin == r.first
                && r.first == r.origin && r.origin == r.source && r.source == r.bottom
                && r.bottom == r.floor;
        boolean upperAllSame = r.upperBound == r.end && r.end == r.max && r.max == r.to
                && r.to == r.latest && r.latest == r.right && r.right == r.supremum
                && r.supremum == r.tail && r.tail == r.finish && r.finish == r.last
                && r.last == r.destination && r.destination == r.target && r.target == r.top
                && r.top == r.ceiling;
        System.out.println("r: " + r);
        System.out.println("lowerBound == start/min/from/earliest/left/infimum/head/begin/first/origin/source/bottom/floor : " + lowerAllSame);
        System.out.println("upperBound == end/max/to/latest/right/supremum/tail/finish/last/destination/target/top/ceiling : " + upperAllSame);
        System.out.println("usage: `if (order.createTime within r.from .. r.to)` reads naturally; `r.infimum/r.supremum` reads math-like.");
    }

    /*
     * Ranges.split: evenly (or skewed) partition an integer range into N sub-ranges.
     * skewRatio shifts the split points: positive -> earlier segments larger, negative -> smaller.
     * the original interval type (half-open) is preserved.
     */
    private static void rangesSplit() {
        System.out.println(">>>>> Ranges.split: partition a range into N sub-ranges <<<<<");
        List<Range<Long>> even = Ranges.split(0, 500, 5, 0);
        List<Range<Long>> skewed = Ranges.split(-100, 400, 5, 0.1f);
        List<Range<Long>> skewed2 = Ranges.split(-600, -100, 5, -0.1f);
        List<Range<Long>> open = Ranges.split(Range.openClosed(-100L, 400L), 5, 0.1f);

        System.out.println("split(0, 500, 5, 0)            (even):     " + even);
        System.out.println("split(-100, 400, 5, 0.1f)      (skew +0.1): " + skewed);
        System.out.println("split(-600, -100, 5, -0.1f)    (skew -0.1): " + skewed2);
        System.out.println("split(Range.openClosed(-100, 400), 5, 0.1f): " + open);
        System.out.println("        ^ interval type (a, b] is preserved in every sub-range");
    }

    /*
     * Ranges.parseRange: the reverse of toString - build a Range from its string form.
     * supports numbers, chars, epoch millis, dates (auto or pattern-based, with zone),
     * infinity symbols (-∞ / +∞) and the empty-range symbol ∅.
     */
    private static void rangesParse() {
        System.out.println(">>>>> Ranges.parseRange: parse a Range from its string form <<<<<");
        Range<Byte> byteRange = Ranges.parseRange("( 0 ,  -1 )", byte.class);
        Range<BigInteger> biRange = Ranges.parseRange("[-∞ ,  -1]", BigInteger.class);
        Range<Character> charRange = Ranges.parseRange("(''' ,  'a']", char.class);
        Range<LocalDate> ldRange = Ranges.parseRange("[ -∞ ,   '2025/3/1')", LocalDate.class);
        Range<BigDecimal> dbRange = Ranges.parseRange("[-9032565856500000000.69420144556655484565455 ,  1.4654654649494616165]", BigDecimal.class);

        System.out.println("byte:      " + byteRange);
        System.out.println("bigInteger:" + biRange);
        System.out.println("character: " + charRange + "   (escaped quote bound)");
        System.out.println("localDate: " + ldRange);
        System.out.println("bigDecimal:" + dbRange + "   (full precision preserved)");

        System.out.println("\n---- date/time parsing ----");
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("y M d H:m");
        Range<DateTime> dtPattern = Ranges.parseRange("( '2025 7 6 18:50' ,  '2025 7 7 10:2' ]", DateTime.class, dtf);
        System.out.println("with pattern 'y M d H:m':           " + dtPattern);

        DateTimeFormatter dtfUtc = DateTimeFormatter.ofPattern("y M d H:m").withZone(TZ.UTC);
        Range<DateTime> dtZone = Ranges.parseRange("( '2025 7 6 18:50' ,  '2025 7 7 10:2' ]", DateTime.class, dtfUtc);
        System.out.println("same string, zone = UTC:            " + dtZone.toString(DateTimes.DTF_MS_ZONE_OFFSET));
        System.out.println("        ^ no-zone pattern text is interpreted in the formatter's zone");

        Range<DateTime> dtFull = Ranges.parseRange("('2025-07-06 18:50:20.000 [UTC +00:00]', '2025-07-07 10:02:16.000 [UTC +00:00]']", DateTime.class, null);
        System.out.println("self-describing (zone embedded):    " + dtFull.toString(DateTimes.DTF_MS_ZONE_OFFSET));

        Range<DateTime> dtEpoch = Ranges.parseRange("(1735660800000 ,  1755571819180]", DateTime.class, null);
        System.out.println("epoch millis bounds:                " + dtEpoch);
        System.out.println("empty symbol:                       " + Ranges.parseRange("∅", Calendar.class));
    }

    /*
     * Ranges.inferPossibleRangeType: guess the value type from the string itself.
     * the boolean flag controls whether bare epoch-millis-looking numbers may be
     * interpreted as dates (Long vs DateTime).
     */
    private static void inferRangeType() {
        System.out.println(">>>>> Ranges.inferPossibleRangeType: guess the type from the string <<<<<");
        System.out.println("(''' ,  'a']                                             ->  " + Ranges.inferPossibleRangeType("(''' ,  'a']", false).getSimpleName());
        System.out.println("∅                                                        ->  " + Ranges.inferPossibleRangeType("∅", false).getSimpleName());
        System.out.println("[-∞ ,  -1]                                               ->  " + Ranges.inferPossibleRangeType("[-∞ ,  -1]", false).getSimpleName());
        System.out.println("[ '2025/01/01' ,   '2025/3/1')                           ->  " + Ranges.inferPossibleRangeType("[ '2025/01/01' ,   '2025/3/1')", false).getSimpleName());
        System.out.println("[-9032658.694256587 ,  1.5]                              ->  " + Ranges.inferPossibleRangeType("[-9032658.694256587 ,  1.5]", false).getSimpleName());
        System.out.println("[-9032565856500000000.69420144556655484565455 ,  1.46…]  ->  " + Ranges.inferPossibleRangeType("[-9032565856500000000.69420144556655484565455 ,  1.4654654649494616165]", false).getSimpleName());
        System.out.println("( 1756985546550 ,  1756995546550]  (allowEpoch=false)    ->  " + Ranges.inferPossibleRangeType("( 1756985546550 ,  1756995546550]", false).getSimpleName());
        System.out.println("( 1756985546550 ,  1756995546550]  (allowEpoch=true)     ->  " + Ranges.inferPossibleRangeType("( 1756985546550 ,  1756995546550]", true).getSimpleName());
    }
}
