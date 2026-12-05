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
import com.iofairy.time.Interval;
import com.iofairy.time.SignedInterval;
import com.iofairy.time.TZ;
import com.iofairy.top.G;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Interval Demo: {@link SignedInterval} (signed, supports negative values)
 * and {@link Interval} (non-negative) between any two temporal types
 * (mixing LocalDateTime / ZonedDateTime / Date / Calendar ...), plus
 * of/plus/minus, addTo/subtractFrom, unitExact conversion, format and
 * calculateApprox.
 *
 * @author GG
 * @since 0.7.1
 */
public class IntervalDemo {
    public static void main(String[] args) {
        between();
        System.out.println("============================================================");
        signedInterval();
        System.out.println("============================================================");
        nonNegativeInterval();
        System.out.println("============================================================");
        plusMinus();
        System.out.println("============================================================");
        addToSubtractFrom();
        System.out.println("============================================================");
        unitExact();
        System.out.println("============================================================");
        format();
        System.out.println("============================================================");
        calculateApprox();
    }

    static void between() {
        System.out.println(">>>>> SignedInterval.between: any two temporal types, order matters <<<<<");
        LocalDateTime fromLdt = LocalDateTime.of(2022, 2, 10, 3, 0, 0);
        LocalDateTime toLdt = LocalDateTime.of(2022, 6, 10, 3, 0, 0);

        SignedInterval si1 = SignedInterval.between(fromLdt, toLdt);
        SignedInterval si2 = SignedInterval.between(toLdt, fromLdt);        // negative interval
        System.out.println("from - to: " + si1);
        System.out.println("to - from: " + si2);

        /*
         * temporal types can be mixed freely, the moment in time is what counts
         */
        ZonedDateTime fromZdt = ZonedDateTime.of(fromLdt, TZ.SHANGHAI);
        ZonedDateTime toZdt = ZonedDateTime.of(toLdt, TZ.DUBAI);
        SignedInterval si3 = SignedInterval.between(fromZdt, toZdt);
        System.out.println("SHANGHAI - DUBAI: " + si3);

        Date fromDate = Date.from(fromZdt.toInstant());
        Date toDate = Date.from(toZdt.toInstant());
        SignedInterval si4 = SignedInterval.between(fromDate, toDate);
        System.out.println("Date - Date: " + si4);
        /*
         * works with DateTime as well
         */
        SignedInterval si5 = SignedInterval.between(DateTime.of("2025-05-31 10:06:24"), DateTime.of("2025-05-31 8:10:11"));
        System.out.println("DateTime - DateTime: " + si5);
    }

    static void signedInterval() {
        System.out.println(">>>>> SignedInterval.of: construct by unit (negative allowed) <<<<<");
        SignedInterval days = SignedInterval.of(3, ChronoUnit.DAYS);
        SignedInterval negDays = SignedInterval.of(-2, ChronoUnit.DAYS);
        SignedInterval months = SignedInterval.ofMonths(2);
        SignedInterval negMonths = SignedInterval.ofMonths(-5);
        SignedInterval years = SignedInterval.of(2, ChronoUnit.YEARS);

        System.out.println(days + "  -> " + days.toSimpleString());
        System.out.println(negDays + "  -> " + negDays.toSimpleString());
        System.out.println(months + "  -> " + months.toSimpleString());
        System.out.println(negMonths + "  -> " + negMonths.toSimpleString());
        System.out.println(years + "  -> " + years.toSimpleString());

        /*
         * plus / minus with intervals or single units
         */
        System.out.println("days.plus(months):     " + days.plus(months));
        System.out.println("negMonths.plus(2, YEARS):  " + negMonths.plus(2, ChronoUnit.YEARS));
        System.out.println("negMonths.plus(6, MONTHS): " + negMonths.plus(6, ChronoUnit.MONTHS));
        System.out.println("negMonths.minus(-2, MONTHS): " + negMonths.minus(-2, ChronoUnit.MONTHS));
    }

    static void nonNegativeInterval() {
        System.out.println(">>>>> Interval: the non-negative counterpart <<<<<");
        Interval days = Interval.of(3, ChronoUnit.DAYS);
        Interval months = Interval.ofMonths(5);
        System.out.println(days + "  -> " + days.toSimpleString());
        System.out.println(months + "  -> " + months.toSimpleString());
        System.out.println("days.plus(months): " + days.plus(months));
        /*
         * negative values are rejected
         */
        try {
            Interval.ofHours(-8);
        } catch (Exception e) {
            System.out.println("caught: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }

    static void plusMinus() {
        System.out.println(">>>>> multi-field construction & minus <<<<<");
        /*
         * arguments: (century, year, month, day, hour, minute, ...) fields with
         * mixed signs are normalized automatically
         */
        SignedInterval si = SignedInterval.of(0, 0, 1, -2, 530, -61);
        System.out.println("signedInterval: " + si);
        System.out.println("si.minus(0, 0, 0, 2, -13, 2): " + si.minus(new SignedInterval(0, 0, 0, 2, -13, 2)));
    }

    static void addToSubtractFrom() {
        System.out.println(">>>>> addTo / subtractFrom: apply the interval to a date <<<<<");
        Date date = DateTime.of("2022-03-02 10:00:00").toDate();

        SignedInterval plus5 = SignedInterval.ofDays(5);
        SignedInterval minus5 = SignedInterval.ofDays(-5);
        Interval interval = Interval.ofDays(5);

        System.out.println("signed( +5d).addTo(date):       " + G.dtSimple(plus5.addTo(date)));
        System.out.println("signed( -5d).addTo(date):       " + G.dtSimple(minus5.addTo(date)));
        System.out.println("unsigned(+5d).addTo(date):      " + G.dtSimple(interval.addTo(date)));
        System.out.println("signed( +5d).subtractFrom(date): " + G.dtSimple(plus5.subtractFrom(date)));
        System.out.println("signed( -5d).subtractFrom(date): " + G.dtSimple(minus5.subtractFrom(date)));
        System.out.println("unsigned(+5d).subtractFrom(date):" + G.dtSimple(interval.subtractFrom(date)));
        /*
         * temporal types (LocalDateTime etc.) are supported too
         */
        LocalDateTime ldt = LocalDateTime.of(2022, 3, 2, 10, 0, 0);
        System.out.println("signed(+5d).addTo(LocalDateTime): " + G.dtSimple(plus5.addTo(ldt)));
    }

    static void unitExact() {
        System.out.println(">>>>> unitExact: convert the interval to one exact unit <<<<<");
        SignedInterval si = SignedInterval.of(-1, -23, 1, 1, -2, 530, 1);
        Interval interval = Interval.of(3, 1, 3, 200, -650, 45, 900);
        System.out.println("signedInterval: " + si);
        System.out.println("interval:       " + interval);

        System.out.println("si.unitExact(YEARS):        " + si.unitExact(ChronoUnit.YEARS));
        System.out.println("si.unitExact(YEARS, 5):     " + si.unitExact(ChronoUnit.YEARS, 5));      // keep 5 decimals
        System.out.println("si.unitExactString(DAYS):   " + si.unitExactString(ChronoUnit.DAYS));
        System.out.println("si.unitExactString(DAYS, 6): " + si.unitExactString(ChronoUnit.DAYS, 6));
        System.out.println("interval.unitExact(MONTHS):  " + interval.unitExact(ChronoUnit.MONTHS));
        System.out.println("interval.unitExactString(HOURS, 6): " + interval.unitExactString(ChronoUnit.HOURS, 6));
    }

    static void format() {
        System.out.println(">>>>> format: custom pattern (c=century, y=year, M=month, d=day, t=total) <<<<<");
        SignedInterval si = SignedInterval.of(-1, 1, -240, 1, 1, -2, 530, 1);
        Interval interval = Interval.of(1, 3, 1, 3, 200, -650, 0, 900);

        System.out.println(si.format("c'c' y年 M'M' d天"));
        System.out.println(interval.format("c'c' y年 M'M' d天"));
        /*
         * `t` prefix outputs the total amount of that unit (approximate)
         */
        System.out.println(si.format("ty'y'ear's' tM2'm'onth's'"));
        System.out.println(interval.format("ty'y'ear's' tM2'm'onth's'"));
        /*
         * single quotes escape literal characters
         */
        System.out.println(si.format("'c c'"));
    }

    static void calculateApprox() {
        System.out.println(">>>>> calculateApprox: full-string with per-unit approximations <<<<<");
        SignedInterval si = SignedInterval.of(-1, 1, -240, 1, 1, -2, 530, 1);
        si.calculateApprox();
        System.out.println(si.toFullString());

        System.out.println("------------------------------------------------------------");
        System.out.println("getApproxDays:  " + si.getApproxDays());
        System.out.println("getApproxMonths: " + si.getApproxMonths());
        System.out.println("getApproxNanos: " + si.getApproxNanos());
    }
}
