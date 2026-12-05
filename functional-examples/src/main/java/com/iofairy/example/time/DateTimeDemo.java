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
package com.iofairy.example.time;

import com.iofairy.time.DateTime;
import com.iofairy.time.RoundingDT;
import com.iofairy.time.TZ;
import com.iofairy.top.G;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import static com.iofairy.range.IntervalType.*;

/**
 * DateTime Demo: creation from any temporal type / epoch / number / string,
 * parse (pattern & auto-recognition), detail/simple formatting, conversion
 * between temporal types, plus/minus, round, withLocalDate/Time, until,
 * start/end boundaries, date sequence generation (datesByShift /
 * datesFromRange) and relative judgments (isToday / isSameDay /
 * isLastWeek ...).
 *
 * @author GG
 * @since 0.7.1
 */
public class DateTimeDemo {
    public static void main(String[] args) {
        createAndConvert();
        System.out.println("============================================================");
        ofNumbersAndStrings();
        System.out.println("============================================================");
        parse();
        System.out.println("============================================================");
        format();
        System.out.println("============================================================");
        plusMinus();
        System.out.println("============================================================");
        round();
        System.out.println("============================================================");
        withLocalDateAndTime();
        System.out.println("============================================================");
        until();
        System.out.println("============================================================");
        startEndOf();
        System.out.println("============================================================");
        datesByShiftAndRange();
        System.out.println("============================================================");
        dayOfWeekName();
        System.out.println("============================================================");
        relativeJudge();
    }

    static void createAndConvert() {
        System.out.println(">>>>> create from any temporal type <<<<<");
        LocalDateTime ldt = LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100);
        ZonedDateTime zdt = ZonedDateTime.of(ldt, TZ.SHANGHAI);

        DateTime dt1 = DateTime.of(ldt);
        DateTime dt2 = DateTime.of(zdt);
        DateTime dt3 = DateTime.of(Instant.now());
        DateTime dt4 = DateTime.of(new Date());
        DateTime dt5 = DateTime.of(ldt.toLocalDate());

        System.out.println("dt1: " + dt1.dtDetail());      // 2022-02-27 08:00:10.000000100 [周日]
        System.out.println("dt2: " + dt2.dtDetail());      // [Asia/Shanghai +08:00 GMT+8 周日]
        System.out.println("dt3: " + dt3.dtDetail());
        System.out.println("dt4: " + dt4.dtDetail());
        System.out.println("dt5: " + dt5.dtDetail());      // 2022-02-27 00:00:00.000000000 [周日]

        System.out.println("toDate: " + G.dtSimple(dt2.toDate()));
        System.out.println("toLocalDT: " + G.dtDetail(dt2.toLocalDT()));
        System.out.println("toInstant: " + dt2.toInstant());
        System.out.println("toUTCZonedDT: " + G.dtDetail(dt2.toUTCZonedDT()));
        System.out.println("toCalendar(DUBAI): " + G.dtDetail(dt2.toCalendar(TZ.DUBAI)));
    }

    static void ofNumbersAndStrings() {
        System.out.println(">>>>> create from epoch / field values / number & string (auto-recognition) <<<<<");
        DateTime epochMilli = DateTime.of(1710076101113L);          // epoch millis
        DateTime epochSecond = DateTime.ofEpochSecond(1710076101L); // epoch seconds
        DateTime byFields = DateTime.of(2024, 3, 10, 21, 8, TZ.SHANGHAI);
        DateTime byString = DateTime.of("20220227080010056");       // compact string, auto-parsed

        System.out.println("of(epochMilli): " + epochMilli);
        System.out.println("ofEpochSecond: " + epochSecond);
        System.out.println("of(fields, TZ): " + byFields);
        System.out.println("of(\"20220227080010056\"): " + byString);

        System.out.println("toEpochMilli: " + epochMilli.toEpochMilli());
        System.out.println("getInstant: " + epochMilli.getInstant());
    }

    static void parse() {
        System.out.println(">>>>> parse: with pattern & auto-recognition <<<<<");
        /*
         * parse with an explicit pattern
         */
        System.out.println(DateTime.parse("2022-8-01T10:5:15.987", "yyyy-MM-dd'T'HH:mm:ss.SSS"));
        System.out.println(DateTime.parse("10点5分", "HH点mm分"));
        System.out.println(DateTime.parse("9/22/2024", "M/d/y"));
        /*
         * parse(String, TZ): the string is interpreted in the given zone
         */
        System.out.println(DateTime.parse("2022-8-01 10:5:15", TZ.UTC));
        /*
         * auto-recognition: loose separators, compact numbers, Chinese time units
         */
        System.out.println(DateTime.parse("2022-8-01 10:5:15"));
        System.out.println(DateTime.parse("2022-8-01T10:5:15.987"));
        System.out.println(DateTime.parse("2022"));                 // year only
        System.out.println(DateTime.parse("202208"));               // yyyyMM
        System.out.println(DateTime.parse("20220810170650666"));    // yyyyMMddHHmmssSSS
        System.out.println(DateTime.parse("2023年10月1日2点5分10秒1毫秒"));
        System.out.println(DateTime.parse("2020-01-2T6:16:6.65Z"));
    }

    static void format() {
        System.out.println(">>>>> format <<<<<");
        DateTime dt = DateTime.of(LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100));
        System.out.println(dt.format("yyyy/MM/dd HH:mm:ss.SSSSSSSSS '['E']'"));
        System.out.println(dt.format("yyyyMMddHHmmss"));
        System.out.println(dt.format("yyyy-MM-dd HH:mm:ss '['VV xxx']'"));
    }

    static void plusMinus() {
        System.out.println(">>>>> plus / minus <<<<<");
        DateTime dt = DateTime.of(LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100));
        System.out.println("plusDays(2): " + G.dtSimple(dt.plusDays(2).toDate()));
        System.out.println("plusMonths(5): " + G.dtSimple(dt.plusMonths(5).toDate()));
        System.out.println("plusHours(39): " + G.dtSimple(dt.plusHours(39).toDate()));
        System.out.println("plusWeeks(-2): " + G.dtSimple(dt.plusWeeks(-2).toDate()));   // negative = minus
        System.out.println("minusDays(30): " + G.dtSimple(dt.minusDays(30).toDate()));
        System.out.println("minusMillis(1500): " + G.dtSimple(dt.minusMillis(1500).toDate()));
    }

    static void round() {
        System.out.println(">>>>> round (FLOOR / CEILING / HALF_UP) <<<<<");
        DateTime dt = DateTime.of(LocalDateTime.of(2021, 12, 27, 8, 0, 10, 500000000));
        System.out.println("round MONTHS FLOOR:   " + dt.round(ChronoUnit.MONTHS, RoundingDT.FLOOR));
        System.out.println("round MONTHS CEILING: " + dt.round(ChronoUnit.MONTHS, RoundingDT.CEILING));
        System.out.println("round MONTHS HALF_UP: " + dt.round(ChronoUnit.MONTHS, RoundingDT.HALF_UP));
        System.out.println("round DAYS HALF_UP:   " + dt.round(ChronoUnit.DAYS, RoundingDT.HALF_UP));
        System.out.println("round SECONDS FLOOR:  " + dt.round(ChronoUnit.SECONDS, RoundingDT.FLOOR));
        System.out.println("round SECONDS CEILING:" + dt.round(ChronoUnit.SECONDS, RoundingDT.CEILING));
    }

    static void withLocalDateAndTime() {
        System.out.println(">>>>> withLocalDate / withLocalTime / withLocalDateTime <<<<<");
        DateTime dt = DateTime.of(ZonedDateTime.of(LocalDateTime.of(2022, 2, 27, 8, 0, 10), TZ.MOSCOW));
        LocalDateTime override = LocalDateTime.of(2023, 11, 1, 11, 3, 10);

        System.out.println("MOSCOW: " + dt.dtDetail());
        System.out.println("withLocalDateTime: " + dt.withLocalDateTime(override).dtDetail());
        System.out.println("withLocalDate:     " + dt.withLocalDate(override.toLocalDate()).dtDetail());
        System.out.println("withLocalTime:     " + dt.withLocalTime(override.toLocalTime()).dtDetail());
    }

    static void until() {
        System.out.println(">>>>> until: amount of time to another date <<<<<");
        DateTime from = DateTime.parse("2023-06-30");
        DateTime to = DateTime.of(LocalDate.of(2023, 6, 1));
        System.out.println("until(to, WEEKS): " + from.until(to, ChronoUnit.WEEKS));
        System.out.println("until(to, DAYS):  " + from.until(to, ChronoUnit.DAYS));
        System.out.println("until(to, MONTHS): " + from.until(to, ChronoUnit.MONTHS));
    }

    static void startEndOf() {
        System.out.println(">>>>> startOf / endOf boundaries <<<<<");
        DateTime dt = DateTime.of(LocalDateTime.of(2022, 2, 27, 8, 30, 15, 100));
        System.out.println("startOfHour: " + G.dtDetail(dt.startOfHour()));
        System.out.println("endOfHour: " + G.dtDetail(dt.endOfHour()));
        System.out.println("startOfDay: " + G.dtDetail(dt.startOfDay()));
        System.out.println("endOfDay: " + G.dtDetail(dt.endOfDay()));
        System.out.println("startOfWeek(MONDAY): " + G.dtDetail(dt.startOfWeek(DayOfWeek.MONDAY)));
        System.out.println("endOfWeek(MONDAY): " + G.dtDetail(dt.endOfWeek(DayOfWeek.MONDAY)));
        System.out.println("startOfMonth: " + G.dtDetail(dt.startOfMonth()));
        System.out.println("endOfMonth: " + G.dtDetail(dt.endOfMonth()));
        System.out.println("startOfYear: " + G.dtDetail(dt.startOfYear()));
        System.out.println("endOfYear: " + G.dtDetail(dt.endOfYear()));
    }

    static void datesByShiftAndRange() {
        System.out.println(">>>>> datesByShift: date sequence around a pivot <<<<<");
        DateTime dt = DateTime.parse("2022-02-27 08:00:10");
        System.out.println("datesByShift(3, DAYS):  " + dt.datesByShift(3, ChronoUnit.DAYS));
        System.out.println("datesByShift(-3, HOURS): " + dt.datesByShift(-3, ChronoUnit.HOURS));

        System.out.println(">>>>> datesFromRange: date sequence within a range (step by unit) <<<<<");
        DateTime to = DateTime.parse("2022-03-08 08:00:11");
        System.out.println("CLOSED:      " + dt.datesFromRange(to, 3, ChronoUnit.DAYS, CLOSED));
        System.out.println("CLOSED_OPEN: " + dt.datesFromRange(to, 3, ChronoUnit.DAYS, CLOSED_OPEN));
        System.out.println("OPEN_CLOSED: " + dt.datesFromRange(to, 3, ChronoUnit.DAYS, OPEN_CLOSED));
    }

    static void dayOfWeekName() {
        System.out.println(">>>>> nameOfDayOfWeek <<<<<");
        System.out.println(DateTime.parse("2021-12-27").nameOfDayOfWeek());
        System.out.println(DateTime.parse("2021-12-29").nameOfDayOfWeek());
        System.out.println(DateTime.parse("2022-01-02").nameOfDayOfWeek());
    }

    static void relativeJudge() {
        System.out.println(">>>>> relative judgments <<<<<");
        DateTime now = DateTime.of(LocalDateTime.now());
        DateTime yesterday = now.minusDays(1);
        DateTime tomorrow = now.plusDays(1);
        DateTime lastWeek = now.minusWeeks(1);
        DateTime lastMonth = now.minusMonths(1);
        DateTime someDay = DateTime.of(LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100));

        System.out.println("now.isToday(): " + now.isToday());
        System.out.println("yesterday.isYesterday(): " + yesterday.isYesterday());
        System.out.println("tomorrow.isTomorrow(): " + tomorrow.isTomorrow());
        System.out.println("now.isThisWeek(): " + now.isThisWeek());
        System.out.println("lastWeek.isLastWeek(): " + lastWeek.isLastWeek());
        System.out.println("now.isThisMonth(): " + now.isThisMonth());
        System.out.println("lastMonth.isLastMonth(): " + lastMonth.isLastMonth());
        System.out.println("now.isThisYear(): " + now.isThisYear());
        System.out.println("now.isSameDay(yesterday): " + now.isSameDay(yesterday));
        System.out.println("now.isSameWeek(someDay): " + now.isSameWeek(someDay));
        System.out.println("now.isSameMonth(someDay): " + now.isSameMonth(someDay));
        System.out.println("now.isSameYear(someDay): " + now.isSameYear(someDay));
    }
}
