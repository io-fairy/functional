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

import com.iofairy.time.DateTimePattern;
import com.iofairy.top.G;
import com.iofairy.tcf.Try;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * DateTimePattern Demo: infer the date/time pattern from a sample date string.
 *
 * <ul>
 *   <li>{@link DateTimePattern#forSDF(String)}  - infer a pattern for {@link SimpleDateFormat} (legacy java.text)</li>
 *   <li>{@link DateTimePattern#forDTF(String)}  - infer a pattern for {@link DateTimeFormatter} (java.time)</li>
 *   <li>{@link DateTimePattern#getDTF(String)}  - build a {@link DateTimeFormatter} from an inferred pattern</li>
 * </ul>
 *
 * @author GG
 * @since 0.7.1
 */
public class DateTimePatternDemo {
    public static void main(String[] args) {
        forSDFBasics();
        System.out.println();
        forSDFRoundTrip();
        System.out.println();
        forDTFBasics();
        System.out.println();
        forDTFZone();
        System.out.println();
        forDTFRoundTrip();
    }

    /*
     * forSDF: infer a SimpleDateFormat pattern from a sample string.
     * separators (- / . space), Chinese units (年月日 时/点 分 秒 毫秒),
     * compact digits (yyyyMMddHHmmss), ISO-'T' and partial dates are all recognized.
     */
    private static void forSDFBasics() {
        System.out.println(">>>>> DateTimePattern.forSDF (infer pattern for SimpleDateFormat) <<<<<");
        System.out.println("'2020-01-02 06:06:06'          ->  " + DateTimePattern.forSDF("2020-01-02 06:06:06"));
        System.out.println("'2020/1/2 6:6:6.6'             ->  " + DateTimePattern.forSDF("2020/1/2 6:6:6.6"));
        System.out.println("'999.1.2 6:6:6.6'              ->  " + DateTimePattern.forSDF("999.1.2 6:6:6.6") + "        (3-digit year tolerated)");
        System.out.println("'01.2 6:6:6.6'                 ->  " + DateTimePattern.forSDF("01.2 6:6:6.6") + "          (no year, SDF defaults it to 1970)");
        System.out.println("'2020年1月2日6点6分'            ->  " + DateTimePattern.forSDF("2020年1月2日6点6分"));
        System.out.println("'2020年1月2日6时6分6秒6毫秒'    ->  " + DateTimePattern.forSDF("2020年1月2日6时6分6秒6毫秒"));
        System.out.println("'20200102060606'               ->  " + DateTimePattern.forSDF("20200102060606"));
        System.out.println("'20200102060606006'            ->  " + DateTimePattern.forSDF("20200102060606006"));
        System.out.println("'19990807T100501'              ->  " + DateTimePattern.forSDF("19990807T100501"));
        System.out.println("'2020'                         ->  " + DateTimePattern.forSDF("2020"));
        System.out.println("'6:6.655'                      ->  " + DateTimePattern.forSDF("6:6.655") + "                 (time only)");

        System.out.println("\n---- unrecognizable samples return null ----");
        System.out.println("'20201266665'                  ->  " + DateTimePattern.forSDF("20201266665") + "               (digits don't split into valid fields)");
        System.out.println("'99'                           ->  " + DateTimePattern.forSDF("99") + "                    (too short)");
        System.out.println("'2020/1/2 6:6.:6.6'            ->  " + DateTimePattern.forSDF("2020/1/2 6:6.:6.6") + "               (broken fragment)");
        System.out.println("'yyyy年MM月dd日HH时mm分ss秒'   ->  " + DateTimePattern.forSDF("yyyy年MM月dd日HH时mm分ss秒SSS毫秒") + "               (already a pattern, not a sample)");
    }

    /*
     * typical usage: infer the pattern, then parse the original string with it.
     * year 999 / month-day-only samples parse fine - SDF fills missing fields with epoch defaults.
     */
    private static void forSDFRoundTrip() {
        System.out.println(">>>>> forSDF round-trip: infer -> parse -> reformat <<<<<");
        String[] samples = {
                "2020年1月2日6点6分6秒6毫秒",
                "2020/1/2 6:6:6.6",
                "19990807T100501",
                "999-1-2",                      // missing time -> 00:00:00
                "6:6.655"                       // date missing  -> 1970-01-01
        };
        SimpleDateFormat std = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        for (String sample : samples) {
            String pattern = DateTimePattern.forSDF(sample);
            Date date = Try.tcf(() -> new SimpleDateFormat(pattern).parse(sample), true);
            System.out.println("'" + sample + "'  --" + pattern + "-->  " + (date == null ? "parse failed" : std.format(date)));
        }
    }

    /*
     * forDTF: infer a DateTimeFormatter pattern for java.time.
     * key differences vs forSDF:
     * - single letters (y/M/d/H/m/s): value width is flexible
     * - optional sections: [.SSS][.SS][.S] for fractions, [SSS毫秒] for optional literals
     * - stricter: samples without a year or with ambiguous 2-digit fields are rejected (null)
     */
    private static void forDTFBasics() {
        System.out.println(">>>>> DateTimePattern.forDTF (infer pattern for DateTimeFormatter) <<<<<");
        System.out.println("'2020-01-02 06:06:06'          ->  " + DateTimePattern.forDTF("2020-01-02 06:06:06"));
        System.out.println("'2020/1/2 6:6:6.6'             ->  " + DateTimePattern.forDTF("2020/1/2 6:6:6.6"));
        System.out.println("'999.1.2 6:6:6.6'              ->  " + DateTimePattern.forDTF("999.1.2 6:6:6.6"));
        System.out.println("'2020年1月2日6时6分6秒'        ->  " + DateTimePattern.forDTF("2020年1月2日6时6分6秒"));
        System.out.println("'2020年1月2日6时6分6秒006毫秒' ->  " + DateTimePattern.forDTF("2020年1月2日6时6分6秒006毫秒") + "   (optional literal section)");
        System.out.println("'20200102060606'               ->  " + DateTimePattern.forDTF("20200102060606"));
        System.out.println("'999'                          ->  " + DateTimePattern.forDTF("999") + "                    (y: flexible width)");

        System.out.println("\n---- stricter than forSDF: these return null (forSDF accepts them) ----");
        System.out.println("'01.2 6:6:6.6'                 ->  " + DateTimePattern.forDTF("01.2 6:6:6.6") + "  (no year)");
        System.out.println("'6:6.6'                        ->  " + DateTimePattern.forDTF("6:6.6") + "                  (time only)");
        System.out.println("'1月2日6时6分6秒6毫秒'         ->  " + DateTimePattern.forDTF("1月2日6时6分6秒6毫秒") + "  (no year)");
    }

    /*
     * zone info is recognized too:
     * - trailing 'Z'                      -> 'VV' section
     * - '[+08:00]'                        -> '['xxx']'
     * - '[Asia/Shanghai +08:00]'          -> '['VV xxx']'
     */
    private static void forDTFZone() {
        System.out.println(">>>>> forDTF: zone-aware samples <<<<<");
        System.out.println("'2020-01-02T06:16:26.036Z'                     ->  "
                + DateTimePattern.forDTF("2020-01-02T06:16:26.036Z"));
        System.out.println("'2025-01-02 06:16:26.036 [+08:00]'             ->  "
                + DateTimePattern.forDTF("2025-01-02 06:16:26.036 [+08:00]"));
        System.out.println("'2025-01-02 06:16:26.036 [Asia/Shanghai +08:00]' ->  "
                + DateTimePattern.forDTF("2025-01-02 06:16:26.036 [Asia/Shanghai +08:00]"));
    }

    /*
     * parse round-trip via getDTF. NOTE the classic trap:
     * ".6" under SDF's SSS = 6 milliseconds, but under DTF's [.SSS] section
     * ".6" fills the 3-digit fraction from the left -> 600 milliseconds!
     * the demo prints both so the difference is visible.
     */
    private static void forDTFRoundTrip() {
        System.out.println(">>>>> forDTF round-trip: forDTF -> getDTF -> parse <<<<<");

        String sample = "2020/1/2 6:6:6.6";
        String pattern = DateTimePattern.forDTF(sample);
        LocalDateTime ldt = LocalDateTime.parse(sample, DateTimePattern.getDTF(pattern));
        System.out.println("'" + sample + "'  --" + pattern + "-->  " + G.toString(ldt));
        System.out.println("        ^ fraction '.6' = 600 ms here; the same sample parsed by");
        System.out.println("          the forSDF pattern 'yyyy/MM/dd HH:mm:ss.SSS' gives 006 ms. Beware!");

        String zoneSample = "2025-01-02 06:16:26.036 [Asia/Shanghai +08:00]";
        String zonePattern = DateTimePattern.forDTF(zoneSample);
        ZonedDateTime zdt = ZonedDateTime.parse(zoneSample, DateTimePattern.getDTF(zonePattern));
        System.out.println("'" + zoneSample + "'  --" + zonePattern + "-->  " + G.toString(zdt));
    }
}
