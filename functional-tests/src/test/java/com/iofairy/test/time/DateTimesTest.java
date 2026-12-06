package com.iofairy.test.time;

import com.iofairy.time.DateTime;
import com.iofairy.time.DateTimes;
import com.iofairy.time.DTC;
import com.iofairy.time.TZ;
import com.iofairy.top.G;
import com.iofairy.tcf.Try;
import com.iofairy.tuple.Tuple2;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.text.SimpleDateFormat;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link DateTimes} 工具类的测试：时区转换、小时/分钟/秒序列生成、DayOfWeek 工具、DTC 常量。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class DateTimesTest {

    /* ==================================================================================================================
     *                                                    时区转换
     * ================================================================================================================== */

    @Nested
    @DisplayName("时区转换")
    class TzConversion {

        @Test
        @DisplayName("Date / LocalDateTime 的默认时区↔指定时区转换，及 ZonedDateTime 的多种转换形态")
        public void testTzToTZ() {
            LocalDateTime ldt = LocalDateTime.of(2022, 1, 27, 6, 0, 10, 65891000);
            Date date = DateTime.of(ldt).toDate();

            Date date1 = DateTimes.defaultDateToTZ(date, TZ.MOSCOW);
            Date date2 = DateTimes.defaultDateToTZ(date, TZ.HONG_KONG);
            Date date3 = DateTimes.tzDateToTZ(date1, TZ.MOSCOW, TZ.DUBAI);
            Date date4 = DateTimes.tzDateToTZ(date1, TZ.SHANGHAI, TZ.NEW_YORK);
            Date date5 = DateTimes.tzDateToTZ(date1, null, null);

            LocalDateTime ldt1 = DateTimes.defaultLocalDTToTZ(ldt, TZ.MOSCOW);
            LocalDateTime ldt2 = DateTimes.defaultLocalDTToTZ(ldt, TZ.HONG_KONG);
            LocalDateTime ldt3 = DateTimes.tzLocalDTToTZ(ldt1, TZ.MOSCOW, TZ.DUBAI);
            LocalDateTime ldt4 = DateTimes.tzLocalDTToTZ(ldt1, TZ.SHANGHAI, TZ.NEW_YORK);
            LocalDateTime ldt5 = DateTimes.tzLocalDTToTZ(ldt1, null, null);

            ZonedDateTime zdt1 = DateTimes.tzDateToZonedDT(date, null, TZ.NEW_YORK);
            ZonedDateTime zdt2 = DateTimes.tzDateToZonedDT(date, TZ.MOSCOW, TZ.NEW_YORK);
            ZonedDateTime zdt3 = DateTimes.tzDateToZonedDT(date, TZ.NEW_YORK, TZ.DUBAI);
            ZonedDateTime zdt4 = DateTimes.tzDateToZonedDT(date, null, null);
            ZonedDateTime zdt5 = DateTimes.tzDateToZonedDT(date, TZ.NEW_YORK, TZ.NEW_YORK);

            assertEquals("2022-01-27 01:00:10.065", G.dtSimple(date1));
            assertEquals("2022-01-27 06:00:10.065", G.dtSimple(date2));
            assertEquals("2022-01-27 02:00:10.065", G.dtSimple(date3));
            assertEquals("2022-01-26 12:00:10.065", G.dtSimple(date4));
            assertEquals("2022-01-27 01:00:10.065", G.dtSimple(date5));
            assertEquals("2022-01-27 01:00:10.065", G.dtSimple(ldt1));
            assertEquals("2022-01-27 06:00:10.065", G.dtSimple(ldt2));
            assertEquals("2022-01-27 02:00:10.065", G.dtSimple(ldt3));
            assertEquals("2022-01-26 17:00:10.065 [America/New_York -05:00]", G.dtSimple(zdt1));
            assertEquals("2022-01-26 22:00:10.065 [America/New_York -05:00]", G.dtSimple(zdt2));
            assertEquals("2022-01-27 15:00:10.065 [Asia/Dubai +04:00]", G.dtSimple(zdt3));
            assertEquals("2022-01-27 06:00:10.065", G.dtSimple(zdt4));
            assertEquals("2022-01-27 06:00:10.065 [America/New_York -05:00]", G.dtSimple(zdt5));
        }

        @Test
        @DisplayName("Calendar / ZonedDateTime / Instant 的互转与统一时区语义")
        public void testToZonedDT() {
            LocalDateTime ldt = LocalDateTime.of(2022, 1, 27, 6, 0, 10, 65891000);
            DateTime dateTime = DateTime.of(ldt);
            Calendar calendar = dateTime.toUTCCalendar();
            ZonedDateTime zdt = dateTime.toZonedDT(TZ.UTC);

            ZonedDateTime zdt1 = DateTimes.toZonedDT(calendar, null);
            ZonedDateTime zdt2 = DateTimes.toZonedDT(calendar, TZ.DEFAULT_ZONE);

            ZonedDateTime zonedDateTime = dateTime.getZonedDateTime();

            assertEquals("2022-01-26 22:00:10.065 [UTC +00:00]", G.toString(zdt));
            assertEquals("2022-01-27 06:00:10.065", G.toString(zonedDateTime));
            assertEquals("2022-01-26 22:00:10.065 [UTC +00:00]", G.toString(calendar));
            assertEquals("2022-01-26 22:00:10.065 [UTC +00:00]", G.toString(zdt1));
            assertEquals("2022-01-27 06:00:10.065", G.toString(zdt2));
            assertEquals("2022-01-26T22:00:10.065891Z", zdt.toInstant().toString());
            assertEquals("2022-01-26T22:00:10.065891Z", zonedDateTime.toInstant().toString());
            assertEquals("2022-01-26T22:00:10.065Z", calendar.toInstant().toString());
        }

        @Test
        @DisplayName("LocalDateTime / ZonedDateTime / OffsetDateTime / Instant 统一转 UTC ZonedDateTime")
        public void testToUTCZonedDT() {
            LocalDateTime localDateTime = LocalDateTime.of(2022, 1, 1, 10, 10, 5, 987656789);
            ZonedDateTime zonedDateTime = ZonedDateTime.of(localDateTime, TZ.NEW_YORK);
            OffsetDateTime offsetDateTime = OffsetDateTime.of(localDateTime, ZoneOffset.UTC);
            Instant instant = localDateTime.toInstant(ZoneOffset.ofHours(8));

            ZonedDateTime zonedDateTime1 = DateTime.of(localDateTime).toZonedDT(null);
            ZonedDateTime zonedDateTime2 = DateTime.of(zonedDateTime).toZonedDT(null);
            ZonedDateTime zonedDateTime3 = DateTime.of(offsetDateTime).toZonedDT(null);
            ZonedDateTime zonedDateTime4 = DateTime.of(instant).toZonedDT(null);

            assertEquals("2022-01-01 10:10:05.987656789 [Asia/Shanghai +08:00 GMT+8 周六]", G.dtDetail(zonedDateTime1));
            assertEquals("2022-01-01 10:10:05.987656789 [America/New_York -05:00 GMT-5 周六]", G.dtDetail(zonedDateTime2));
            assertEquals("2022-01-01 10:10:05.987656789 [Z +00:00 GMT 周六]", G.dtDetail(zonedDateTime3));
            assertEquals("2022-01-01 10:10:05.987656789 [Asia/Shanghai +08:00 GMT+8 周六]", G.dtDetail(zonedDateTime4));
        }

        @Test
        @DisplayName("本地 Date 转指定时区 Date（含 Australia/Victoria 时区名）")
        public void testDateToTZ() {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date date = Try.tcf(() -> sdf.parse("2020-01-01 5:01:50"));

            // 本地时区(+8) → UTC
            assertEquals("2019-12-31 21:01:50", sdf.format(DateTimes.defaultDateToTZ(date, ZoneId.of("UTC"))));
            // Australia/Victoria(+11) → UTC
            assertEquals("2019-12-31 18:01:50",
                    sdf.format(DateTimes.tzDateToTZ(date, ZoneId.of("Australia/Victoria"), ZoneId.of("UTC"))));
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimesTest#calendarToTZCases")
        @DisplayName("Calendar 设置不同时区后，其持有的毫秒数不变")
        public void testCalendarToTZ(String label, TimeZone tz) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date date = Try.tcf(() -> sdf.parse("2019-12-31 22:01:50"));

            Calendar calendar = tz == null ? Calendar.getInstance() : Calendar.getInstance(tz);
            calendar.setTime(date);

            assertEquals("2019-12-31 22:01:50", sdf.format(calendar.getTime()), label);
        }
    }

    static Stream<Arguments> calendarToTZCases() {
        return Stream.of(
                Arguments.of("UTC Calendar", TimeZone.getTimeZone("UTC")),
                Arguments.of("UTC Calendar（重复用例，原 testCalendarToTZ1）", TimeZone.getTimeZone("UTC")),
                Arguments.of("本地 Calendar", null)
        );
    }

    /* ==================================================================================================================
     *                                              小时 / 分钟 / 秒 序列生成
     * ================================================================================================================== */

    @Nested
    @DisplayName("小时 / 分钟 / 秒 序列生成")
    class HourMinuteSecondSeries {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimesTest#hoursOfDayCases")
        @DisplayName("hoursOfDay：按前缀与分隔符生成 24 小时序列")
        public void testHoursOfDay(String label, List<String> actual, String expected) {
            assertEquals(expected, actual.toString(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimesTest#minutesOfHourCases")
        @DisplayName("minutesOfHour：按小时前缀与分隔符生成 60 分钟序列")
        public void testMinutesOfHour(String label, List<String> actual, String expected29) {
            assertEquals(60, actual.size(), label);
            assertEquals(expected29, actual.get(29), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimesTest#secondsOfMinuteCases")
        @DisplayName("secondsOfMinute：按分秒前缀与分隔符生成 60 秒序列")
        public void testSecondsOfMinute(String label, List<String> actual, String expected3, String expected39) {
            assertEquals(expected3, actual.get(3), label);
            assertEquals(expected39, actual.get(39), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimesTest#hourMinutesOfDayCases")
        @DisplayName("hourMinutesOfDay：生成全天 1440 个时:分序列")
        public void testHourMinutesOfDay(String label, List<String> actual, String expected999, String expected1439) {
            assertEquals(1440, actual.size(), label);
            assertEquals(expected999, actual.get(999), label);
            assertEquals(expected1439, actual.get(1439), label);
        }
    }

    static Stream<Arguments> hoursOfDayCases() {
        return Stream.of(
                Arguments.of("hoursOfDay(0, \":\")", DateTimes.hoursOfDay(0, ":"),
                        "[00, 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23]"),
                Arguments.of("hoursOfDay(0, \"\")", DateTimes.hoursOfDay(0, ""),
                        "[00, 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23]"),
                Arguments.of("hoursOfDay(1, \":\")", DateTimes.hoursOfDay(1, ":"),
                        "[00:00, 01:00, 02:00, 03:00, 04:00, 05:00, 06:00, 07:00, 08:00, 09:00, 10:00, 11:00, 12:00, 13:00, 14:00, " +
                                "15:00, 16:00, 17:00, 18:00, 19:00, 20:00, 21:00, 22:00, 23:00]"),
                Arguments.of("hoursOfDay(1, \"\")", DateTimes.hoursOfDay(1, ""),
                        "[0000, 0100, 0200, 0300, 0400, 0500, 0600, 0700, 0800, 0900, 1000, 1100, 1200, 1300, 1400, 1500, 1600, 1700, " +
                                "1800, 1900, 2000, 2100, 2200, 2300]"),
                Arguments.of("hoursOfDay(2, \":\")", DateTimes.hoursOfDay(2, ":"),
                        "[00:00:00, 01:00:00, 02:00:00, 03:00:00, 04:00:00, 05:00:00, 06:00:00, 07:00:00, 08:00:00, 09:00:00, 10:00:00, " +
                                "11:00:00, 12:00:00, 13:00:00, 14:00:00, 15:00:00, 16:00:00, 17:00:00, 18:00:00, 19:00:00, 20:00:00, 21:00:00, 22:00:00, 23:00:00]"),
                Arguments.of("hoursOfDay(2, \"\")", DateTimes.hoursOfDay(2, ""),
                        "[000000, 010000, 020000, 030000, 040000, 050000, 060000, 070000, 080000, 090000, 100000, 110000, 120000, 130000, " +
                                "140000, 150000, 160000, 170000, 180000, 190000, 200000, 210000, 220000, 230000]"),
                Arguments.of("hoursOfDay(\"20220806\", 0)", DateTimes.hoursOfDay("20220806", 0),
                        "[2022080600, 2022080601, 2022080602, 2022080603, 2022080604, 2022080605, 2022080606, " +
                                "2022080607, 2022080608, 2022080609, 2022080610, 2022080611, 2022080612, 2022080613, 2022080614, 2022080615, " +
                                "2022080616, 2022080617, 2022080618, 2022080619, 2022080620, 2022080621, 2022080622, 2022080623]"),
                Arguments.of("hoursOfDay(\"20220806\", 1)", DateTimes.hoursOfDay("20220806", 1),
                        "[202208060000, 202208060100, 202208060200, 202208060300, 202208060400, 202208060500, " +
                                "202208060600, 202208060700, 202208060800, 202208060900, 202208061000, 202208061100, 202208061200, 202208061300, " +
                                "202208061400, 202208061500, 202208061600, 202208061700, 202208061800, 202208061900, 202208062000, 202208062100, " +
                                "202208062200, 202208062300]"),
                Arguments.of("hoursOfDay(\"20220806\", 2)", DateTimes.hoursOfDay("20220806", 2),
                        "[20220806000000, 20220806010000, 20220806020000, 20220806030000, 20220806040000, 20220806050000, " +
                                "20220806060000, 20220806070000, 20220806080000, 20220806090000, 20220806100000, 20220806110000, 20220806120000, " +
                                "20220806130000, 20220806140000, 20220806150000, 20220806160000, 20220806170000, 20220806180000, 20220806190000, " +
                                "20220806200000, 20220806210000, 20220806220000, 20220806230000]"),
                Arguments.of("hoursOfDay(\"2022/08/06 \", 0, \":\")", DateTimes.hoursOfDay("2022/08/06 ", 0, ":"),
                        "[2022/08/06 00, 2022/08/06 01, 2022/08/06 02, 2022/08/06 03, 2022/08/06 04, 2022/08/06 05, " +
                                "2022/08/06 06, 2022/08/06 07, 2022/08/06 08, 2022/08/06 09, 2022/08/06 10, 2022/08/06 11, 2022/08/06 12, 2022/08/06 13, " +
                                "2022/08/06 14, 2022/08/06 15, 2022/08/06 16, 2022/08/06 17, 2022/08/06 18, 2022/08/06 19, 2022/08/06 20, 2022/08/06 21, " +
                                "2022/08/06 22, 2022/08/06 23]"),
                Arguments.of("hoursOfDay(\"2022/08/06 \", 1, \":\")", DateTimes.hoursOfDay("2022/08/06 ", 1, ":"),
                        "[2022/08/06 00:00, 2022/08/06 01:00, 2022/08/06 02:00, 2022/08/06 03:00, 2022/08/06 04:00, " +
                                "2022/08/06 05:00, 2022/08/06 06:00, 2022/08/06 07:00, 2022/08/06 08:00, 2022/08/06 09:00, 2022/08/06 10:00, " +
                                "2022/08/06 11:00, 2022/08/06 12:00, 2022/08/06 13:00, 2022/08/06 14:00, 2022/08/06 15:00, 2022/08/06 16:00, " +
                                "2022/08/06 17:00, 2022/08/06 18:00, 2022/08/06 19:00, 2022/08/06 20:00, 2022/08/06 21:00, 2022/08/06 22:00, 2022/08/06 23:00]"),
                Arguments.of("hoursOfDay(\"2022/08/06 \", 2, \":\")", DateTimes.hoursOfDay("2022/08/06 ", 2, ":"),
                        "[2022/08/06 00:00:00, 2022/08/06 01:00:00, 2022/08/06 02:00:00, 2022/08/06 03:00:00, " +
                                "2022/08/06 04:00:00, 2022/08/06 05:00:00, 2022/08/06 06:00:00, 2022/08/06 07:00:00, 2022/08/06 08:00:00, " +
                                "2022/08/06 09:00:00, 2022/08/06 10:00:00, 2022/08/06 11:00:00, 2022/08/06 12:00:00, 2022/08/06 13:00:00, 2022/08/06 14:00:00, " +
                                "2022/08/06 15:00:00, 2022/08/06 16:00:00, 2022/08/06 17:00:00, 2022/08/06 18:00:00, 2022/08/06 19:00:00, 2022/08/06 20:00:00, " +
                                "2022/08/06 21:00:00, 2022/08/06 22:00:00, 2022/08/06 23:00:00]")
        );
    }

    static Stream<Arguments> minutesOfHourCases() {
        return Stream.of(
                Arguments.of("minutesOfHour(\"\", false, \":\")", DateTimes.minutesOfHour("", false, ":"), "29"),
                Arguments.of("minutesOfHour(\"\", false, \"\")", DateTimes.minutesOfHour("", false, ""), "29"),
                Arguments.of("minutesOfHour(\"15\", false, \":\")", DateTimes.minutesOfHour("15", false, ":"), "15:29"),
                Arguments.of("minutesOfHour(\"15\", false, \"\")", DateTimes.minutesOfHour("15", false, ""), "1529"),
                Arguments.of("minutesOfHour(\"\", true, \":\")", DateTimes.minutesOfHour("", true, ":"), "29:00"),
                Arguments.of("minutesOfHour(\"\", true, \"\")", DateTimes.minutesOfHour("", true, ""), "2900"),
                Arguments.of("minutesOfHour(\"15\", true, \":\")", DateTimes.minutesOfHour("15", true, ":"), "15:29:00"),
                Arguments.of("minutesOfHour(\"15\", true, \"\")", DateTimes.minutesOfHour("15", true, ""), "152900")
        );
    }

    static Stream<Arguments> secondsOfMinuteCases() {
        return Stream.of(
                Arguments.of("secondsOfMinute(\"\", \":\")", DateTimes.secondsOfMinute("", ":"), "03", "39"),
                Arguments.of("secondsOfMinute(\"\", \"\")", DateTimes.secondsOfMinute("", ""), "03", "39"),
                Arguments.of("secondsOfMinute(\"56\", \":\")", DateTimes.secondsOfMinute("56", ":"), "56:03", "56:39"),
                Arguments.of("secondsOfMinute(\"56\", \"\")", DateTimes.secondsOfMinute("56", ""), "5603", "5639")
        );
    }

    static Stream<Arguments> hourMinutesOfDayCases() {
        return Stream.of(
                Arguments.of("hourMinutesOfDay(false, \":\")", DateTimes.hourMinutesOfDay(false, ":"), "16:39", "23:59"),
                Arguments.of("hourMinutesOfDay(true, \":\")", DateTimes.hourMinutesOfDay(true, ":"), "16:39:00", "23:59:00"),
                Arguments.of("hourMinutesOfDay(false, null)", DateTimes.hourMinutesOfDay(false, null), "1639", "2359"),
                Arguments.of("hourMinutesOfDay(true, null)", DateTimes.hourMinutesOfDay(true, null), "163900", "235900")
        );
    }

    /* ==================================================================================================================
     *                                                 DayOfWeek 工具
     * ================================================================================================================== */

    @Nested
    @DisplayName("DayOfWeek 工具")
    class DayOfWeekUtils {

        @ParameterizedTest(name = "[{index}] {0} -> {1} => {2}")
        @MethodSource("com.iofairy.test.time.DateTimesTest#daysBetweenCases")
        @DisplayName("daysBetween：一周内两个星期日的间隔（前向/后向两种口径）")
        public void testDaysBetween(DayOfWeek day1, DayOfWeek day2, String expected) {
            assertEquals(expected, DateTimes.daysBetween(day1, day2).toString());
        }

        @ParameterizedTest(name = "[{index}] {0} -> {1}")
        @MethodSource("com.iofairy.test.time.DateTimesTest#lastDayOfWeekCases")
        @DisplayName("getLastDayOfWeek：以指定星期为一周第一天时，最后一天为前推 6 天")
        public void testGetLastDayOfWeek(DayOfWeek firstDayOfWeek, DayOfWeek expectedLastDay) {
            assertEquals(expectedLastDay, DateTimes.getLastDayOfWeek(firstDayOfWeek));
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimesTest#nameOfDayOfWeekCases")
        @DisplayName("nameOfDayOfWeek：TextStyle × Locale 的星期名称（style/locale 为 null 时退化为低参重载）")
        public void testNameOfDayOfWeek(String label, DayOfWeek dayOfWeek, TextStyle style, Locale locale, String expected) {
            if (style == null && locale == null) {
                assertEquals(expected, DateTimes.nameOfDayOfWeek(dayOfWeek), label);
            } else if (style == null) {
                assertEquals(expected, DateTimes.nameOfDayOfWeek(dayOfWeek, locale), label);
            } else if (locale == null) {
                assertEquals(expected, DateTimes.nameOfDayOfWeek(dayOfWeek, style), label);
            } else {
                assertEquals(expected, DateTimes.nameOfDayOfWeek(dayOfWeek, style, locale), label);
            }
        }

        @Test
        @DisplayName("nameOfDayOfWeek(null) 抛 NullPointerException")
        public void testNameOfDayOfWeekThrow() {
            NullPointerException e = assertThrows(NullPointerException.class, () -> DateTimes.nameOfDayOfWeek(null));
            assertEquals("The parameter `dayOfWeek` must be non-null! ", e.getMessage());
        }

        @Test
        @DisplayName("DTC 周字段常量：一周第一天与最少天数（原 testDTConst 为纯打印，补真实断言）")
        public void testDTConst() {
            // WEEK_ISO：ISO-8601 标准，周一为一周第一天，一周最少 4 天
            assertEquals(DayOfWeek.MONDAY, DTC.WEEK_ISO.getFirstDayOfWeek());
            assertEquals(4, DTC.WEEK_ISO.getMinimalDaysInFirstWeek());
            assertEquals(DayOfWeek.MONDAY, DTC.MONDAY_MIN1.getFirstDayOfWeek());
            assertEquals(1, DTC.MONDAY_MIN1.getMinimalDaysInFirstWeek());
            assertEquals(DayOfWeek.MONDAY, DTC.MONDAY_MIN4.getFirstDayOfWeek());
            assertEquals(4, DTC.MONDAY_MIN4.getMinimalDaysInFirstWeek());
            assertEquals(DayOfWeek.SUNDAY, DTC.SUNDAY_MIN1.getFirstDayOfWeek());
            assertEquals(1, DTC.SUNDAY_MIN1.getMinimalDaysInFirstWeek());
            assertEquals(DayOfWeek.SUNDAY, DTC.SUNDAY_MIN4.getFirstDayOfWeek());
            assertEquals(4, DTC.SUNDAY_MIN4.getMinimalDaysInFirstWeek());
            assertEquals(DayOfWeek.SATURDAY, DTC.SATURDAY_MIN1.getFirstDayOfWeek());
            assertEquals(1, DTC.SATURDAY_MIN1.getMinimalDaysInFirstWeek());
            assertEquals(DayOfWeek.SATURDAY, DTC.SATURDAY_MIN4.getFirstDayOfWeek());
            assertEquals(4, DTC.SATURDAY_MIN4.getMinimalDaysInFirstWeek());
        }
    }

    static Stream<Arguments> daysBetweenCases() {
        return Stream.of(
                Arguments.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY, "(3, 4)"),
                Arguments.of(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, "(4, 3)"),
                Arguments.of(DayOfWeek.WEDNESDAY, DayOfWeek.WEDNESDAY, "(0, 0)"),
                Arguments.of(DayOfWeek.TUESDAY, DayOfWeek.SUNDAY, "(2, 5)"),
                Arguments.of(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, "(5, 2)"),
                Arguments.of(DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, "(6, 1)"),
                Arguments.of(DayOfWeek.THURSDAY, DayOfWeek.WEDNESDAY, "(1, 6)")
        );
    }

    static Stream<Arguments> lastDayOfWeekCases() {
        return Stream.of(
                Arguments.of(DayOfWeek.MONDAY, DayOfWeek.SUNDAY),
                Arguments.of(DayOfWeek.SUNDAY, DayOfWeek.SATURDAY),
                Arguments.of(DayOfWeek.TUESDAY, DayOfWeek.MONDAY),
                Arguments.of(DayOfWeek.WEDNESDAY, DayOfWeek.TUESDAY),
                Arguments.of(DayOfWeek.THURSDAY, DayOfWeek.WEDNESDAY),
                Arguments.of(DayOfWeek.FRIDAY, DayOfWeek.THURSDAY),
                Arguments.of(DayOfWeek.SATURDAY, DayOfWeek.FRIDAY)
        );
    }

    static Stream<Arguments> nameOfDayOfWeekCases() {
        return Stream.of(
                Arguments.of("FULL + US", DayOfWeek.MONDAY, TextStyle.FULL, Locale.US, "Monday"),
                Arguments.of("SHORT + ENGLISH", DayOfWeek.WEDNESDAY, TextStyle.SHORT, Locale.ENGLISH, "Wed"),
                Arguments.of("NARROW + ENGLISH", DayOfWeek.WEDNESDAY, TextStyle.NARROW, Locale.ENGLISH, "W"),
                Arguments.of("NARROW + CHINESE", DayOfWeek.WEDNESDAY, TextStyle.NARROW, Locale.CHINESE, "周三"),
                Arguments.of("NARROW_STANDALONE + CHINESE", DayOfWeek.FRIDAY, TextStyle.NARROW_STANDALONE, Locale.CHINESE, "五"),
                Arguments.of("默认 TextStyle + ENGLISH", DayOfWeek.WEDNESDAY, null, Locale.ENGLISH, "Wednesday"),
                Arguments.of("默认 TextStyle + CHINESE", DayOfWeek.SUNDAY, null, Locale.CHINESE, "星期日"),
                Arguments.of("系统默认 Locale", DayOfWeek.SUNDAY, null, null, "星期日"),
                Arguments.of("默认 Locale + NARROW", DayOfWeek.TUESDAY, TextStyle.NARROW, null, "周二")
        );
    }

}
