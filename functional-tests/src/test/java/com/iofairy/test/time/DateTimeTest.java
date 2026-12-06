package com.iofairy.test.time;

import com.iofairy.except.OutOfBoundsException;
import com.iofairy.time.DateTime;
import com.iofairy.time.RoundingDT;
import com.iofairy.time.TZ;
import com.iofairy.range.Range;
import com.iofairy.top.G;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigInteger;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.UnsupportedTemporalTypeException;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.stream.Stream;

import static com.iofairy.range.IntervalType.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link DateTime} 核心类的测试：构造与类型转换、格式化、加减/with/取值、round/roundTime、
 * 日期序列生成（datesByShift / datesFromRange）、解析（parse / parseAuto）、fill0/fill9、
 * 区间判断（in / dtInThisWeek / allDaysInThisWeek）、相对时间判断（isToday / isThisWeek 等）、周起止边界。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class DateTimeTest {

    /**
     * 标准夹具：2022-02-27 08:00:10.000000100（默认时区）派生出 7 种类型的 DateTime：<br>
     * [0]LocalDateTime [1]ZonedDateTime(默认时区) [2]ZonedDateTime(莫斯科) [3]Instant [4]OffsetDateTime [5]Calendar [6]Date
     */
    private static DateTime[] fixture(ZoneOffset odtOffset, TimeZone calendarTz) {
        LocalDateTime ldt = LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100);
        ZonedDateTime zdt = ldt.atZone(TZ.DEFAULT_ZONE);

        ZonedDateTime zdt1 = zdt.withZoneSameInstant(TZ.MOSCOW);
        Instant instant = zdt1.toInstant();
        OffsetDateTime odt = zdt1.toOffsetDateTime().withOffsetSameInstant(odtOffset);
        GregorianCalendar calendar = (GregorianCalendar) Calendar.getInstance(calendarTz);
        calendar.setTime(Date.from(zdt.toInstant()));
        Date date = calendar.getTime();

        return new DateTime[]{
                DateTime.of(ldt), DateTime.of(zdt), DateTime.of(zdt1), DateTime.of(instant),
                DateTime.of(odt), DateTime.of(calendar), DateTime.of(date)
        };
    }

    /* ==================================================================================================================
     *                                                  构造与类型转换
     * ================================================================================================================== */

    @Nested
    @DisplayName("构造与类型转换")
    class ConstructionAndConversion {

        @Test
        @DisplayName("toDate：多种时区类型转 Date，及 DateTime.of(Object) 的字符串/epoch/LocalDate/短整型构造")
        public void testToDate() {
            LocalDateTime ldt = LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100);
            ZonedDateTime zdt = ldt.atZone(TZ.DEFAULT_ZONE);

            ZonedDateTime zdt1 = zdt.withZoneSameInstant(TZ.MOSCOW);
            Instant instant1 = zdt1.toInstant();
            OffsetDateTime odt1 = zdt1.toOffsetDateTime();
            GregorianCalendar calendar1 = GregorianCalendar.from(zdt1);

            Date date = Date.from(zdt.toInstant());

            Date date01 = DateTime.of(zdt).toDate();
            Date date02 = DateTime.of(zdt1).toDate();
            Date date03 = DateTime.of(odt1).toDate();
            Date date04 = DateTime.of(calendar1).toDate();
            Date date05 = DateTime.of(instant1).toDate();

            assertEquals("2022-02-27 08:00:10.000", G.dtSimple(date));
            assertEquals("2022-02-27 08:00:10.000", G.dtSimple(date01));
            assertEquals("2022-02-27 08:00:10.000", G.dtSimple(date02));
            assertEquals("2022-02-27 08:00:10.000", G.dtSimple(date03));
            assertEquals("2022-02-27 08:00:10.000", G.dtSimple(date04));
            assertEquals("2022-02-27 08:00:10.000", G.dtSimple(date05));

            Object o1 = "20220227080010056";
            Object o2 = 1755964208695L;
            Object o3 = LocalDate.of(2025, 8, 23);
            DateTime dateTime1 = DateTime.of(o1);
            DateTime dateTime2 = DateTime.of(o2);
            DateTime dateTime3 = DateTime.of(o3);

            Object epochMillis = (short) -1;
            DateTime dateTime4 = DateTime.of(epochMillis);

            assertEquals("2022-02-27 08:00:10.056000000 [Asia/Shanghai +08:00 GMT+8 周日]", dateTime1.dtDetail());
            assertEquals("2025-08-23 23:50:08.695000000 [Asia/Shanghai +08:00 GMT+8 周六]", dateTime2.dtDetail());
            assertEquals("2025-08-23 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]", dateTime3.dtDetail());
            assertEquals("1970-01-01 07:59:59.999000000 [Asia/Shanghai +08:00 GMT+8 周四]", dateTime4.dtDetail());

            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> DateTime.of(new BigInteger("1")));
            assertEquals("If `dateTime` is of the `Number` type, it must be a `long` type or a type compatible with `long`, " +
                    "and can be converted to `long` without loss of precision. ", e.getMessage());
        }

        @Test
        @DisplayName("toOther：DateTime 与 Calendar/LocalDateTime/Instant/ZonedDateTime/OffsetDateTime 的全类型互转")
        public void testToOther() {
            LocalDateTime ldt = LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100);
            ZonedDateTime zdt = ldt.atZone(TZ.DEFAULT_ZONE);

            ZonedDateTime zdt1 = zdt.withZoneSameInstant(TZ.MOSCOW);
            Instant instant1 = zdt1.toInstant();
            OffsetDateTime odt1 = zdt1.toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
            GregorianCalendar calendar1 = (GregorianCalendar) Calendar.getInstance(TimeZone.getTimeZone(TZ.MOSCOW));
            calendar1.setTime(Date.from(zdt.toInstant()));
            Date date1 = calendar1.getTime();

            DateTime dt1 = DateTime.of(ldt);
            DateTime dt2 = DateTime.of(zdt);
            DateTime dt3 = DateTime.of(zdt1);
            DateTime dt4 = DateTime.of(instant1);
            DateTime dt5 = DateTime.of(odt1);
            DateTime dt6 = DateTime.of(calendar1);
            DateTime dt7 = DateTime.of(date1);

            DateTime dt8 = DateTime.of(ldt.toLocalDate());

            Calendar calendar01 = dt1.toDefaultCalendar();
            Calendar calendar02 = dt2.toDefaultCalendar();
            Calendar calendar03 = dt3.toUTCCalendar();
            Calendar calendar04 = dt4.toUTCCalendar();
            Calendar calendar05 = dt5.toCalendar(null);
            Calendar calendar06 = dt6.toCalendar(TZ.DUBAI);
            LocalDateTime ldt01 = dt6.toLocalDT();
            LocalDateTime ldt02 = dt7.toLocalDT();
            LocalDateTime ldt03 = dt1.toLocalDT();
            LocalDateTime ldt04 = dt2.toLocalDT();
            LocalDateTime ldt05 = dt3.toLocalDT();
            LocalDateTime ldt06 = dt4.toLocalDT();
            Instant instant01 = dt5.toInstant();
            Instant instant02 = dt6.toInstant();
            Instant instant03 = dt7.toInstant();
            Instant instant04 = dt1.toInstant();
            ZonedDateTime zdt01 = dt1.toDefaultZonedDT();
            ZonedDateTime zdt02 = dt2.toDefaultZonedDT();
            ZonedDateTime zdt03 = dt3.toUTCZonedDT();
            ZonedDateTime zdt04 = dt4.toUTCZonedDT();
            ZonedDateTime zdt05 = dt5.toZonedDT(null);
            ZonedDateTime zdt06 = dt6.toZonedDT(TZ.UTC);
            OffsetDateTime odt01 = dt7.toDefaultOffsetDT();
            OffsetDateTime odt02 = dt1.toDefaultOffsetDT();
            OffsetDateTime odt03 = dt2.toUTCOffsetDT();
            OffsetDateTime odt04 = dt3.toUTCOffsetDT();
            OffsetDateTime odt05 = dt4.toOffsetDT(null);
            OffsetDateTime odt06 = dt5.toOffsetDT(ZoneOffset.MIN);

            assertNotNull(dt8);

            assertEquals("2022-02-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", G.dtDetail(calendar01));
            assertEquals("2022-02-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", G.dtDetail(calendar02));
            assertEquals("2022-02-27 00:00:10.000000000 [UTC +00:00 GMT 周日]", G.dtDetail(calendar03));
            assertEquals("2022-02-27 00:00:10.000000000 [UTC +00:00 GMT 周日]", G.dtDetail(calendar04));
            assertEquals("2022-02-27 00:00:10.000000000 [UTC +00:00 GMT 周日]", G.dtDetail(calendar05));
            assertEquals("2022-02-27 04:00:10.000000000 [Asia/Dubai +04:00 GMT+4 周日]", G.dtDetail(calendar06));
            assertEquals("2022-02-27 03:00:10.000000000 [周日]", G.dtDetail(ldt01));
            assertEquals("2022-02-27 08:00:10.000000000 [周日]", G.dtDetail(ldt02));
            assertEquals("2022-02-27 08:00:10.000000100 [周日]", G.dtDetail(ldt03));
            assertEquals("2022-02-27 08:00:10.000000100 [周日]", G.dtDetail(ldt04));
            assertEquals("2022-02-27 03:00:10.000000100 [周日]", G.dtDetail(ldt05));
            assertEquals("2022-02-27 08:00:10.000000100 [周日]", G.dtDetail(ldt06));
            assertEquals("2022-02-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周日]", G.dtDetail(instant01));
            assertEquals("2022-02-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", G.dtDetail(instant02));
            assertEquals("2022-02-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", G.dtDetail(instant03));
            assertEquals("2022-02-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周日]", G.dtDetail(instant04));
            assertEquals("2022-02-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周日]", G.dtDetail(zdt01));
            assertEquals("2022-02-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周日]", G.dtDetail(zdt02));
            assertEquals("2022-02-27 00:00:10.000000100 [UTC +00:00 GMT 周日]", G.dtDetail(zdt03));
            assertEquals("2022-02-27 00:00:10.000000100 [UTC +00:00 GMT 周日]", G.dtDetail(zdt04));
            assertEquals("2022-02-27 00:00:10.000000100 [Z +00:00 GMT 周日]", G.dtDetail(zdt05));
            assertEquals("2022-02-27 00:00:10.000000000 [UTC +00:00 GMT 周日]", G.dtDetail(zdt06));
            assertEquals("2022-02-27 08:00:10.000000000 [+08:00 GMT+8 周日]", G.dtDetail(odt01));
            assertEquals("2022-02-27 08:00:10.000000100 [+08:00 GMT+8 周日]", G.dtDetail(odt02));
            assertEquals("2022-02-27 00:00:10.000000100 [+00:00 GMT 周日]", G.dtDetail(odt03));
            assertEquals("2022-02-27 00:00:10.000000100 [+00:00 GMT 周日]", G.dtDetail(odt04));
            assertEquals("2022-02-27 08:00:10.000000100 [+08:00 GMT+8 周日]", G.dtDetail(odt05));
            assertEquals("2022-02-26 06:00:10.000000100 [-18:00 GMT-18 周六]", G.dtDetail(odt06));
        }

        @Test
        @DisplayName("of：epoch 秒/毫秒、字段构造（含 UTC 与 null 时区）及公元负年份（-805）的边界")
        public void testOf() {
            DateTime dateTime01 = DateTime.of(0);
            DateTime dateTime02 = DateTime.of(1710076101113L);
            DateTime dateTime03 = DateTime.ofEpochSecond(0);
            DateTime dateTime04 = DateTime.ofEpochSecond(1710076101L);
            DateTime dateTime05 = DateTime.of(1970, 1, 1, 0, 0, 0, 26, TZ.UTC);
            DateTime dateTime06 = DateTime.of(1970, 1, 1, 8, 0, 0, 26, null);
            DateTime dateTime07 = DateTime.of(2024, 3, 10, 13, 8, 21, 0, TZ.UTC);
            DateTime dateTime08 = DateTime.of(2024, 3, 10, 21, 8, TZ.DEFAULT_ZONE);
            DateTime dateTime09 = DateTime.of(-805, 3, 10, 21, 8, 0, 26, TZ.DEFAULT_ZONE);
            String dateFormat = dateTime09.format("u-MM-dd HH:mm:ss.SSSSSSSSS '['VV xxx O E']'");

            assertEquals("1970-01-01 08:00:00.000", dateTime01.toString());
            assertEquals("2024-03-10 21:08:21.113", dateTime02.toString());
            assertEquals("1970-01-01 08:00:00.000", dateTime03.toString());
            assertEquals("2024-03-10 21:08:21.000", dateTime04.toString());
            assertEquals("1970-01-01 00:00:00.000 [UTC +00:00]", dateTime05.toString());
            assertEquals("1970-01-01 08:00:00.000", dateTime06.toString());
            assertEquals("2024-03-10 13:08:21.000 [UTC +00:00]", dateTime07.toString());
            assertEquals("2024-03-10 21:08:00.000", dateTime08.toString());
            assertEquals(0L, dateTime05.toEpochMilli());
            assertEquals(0L, dateTime06.toEpochMilli());
            assertEquals(1710076101000L, dateTime07.toEpochMilli());
            assertEquals(1710076080000L, dateTime08.toEpochMilli());

            assertEquals("806-03-10 21:08:00.000000026 [Asia/Shanghai +08:05 GMT+8:05:43 周五]", dateTime09.dtDetail());
            assertEquals("-805-03-10 21:08:00.000000026 [Asia/Shanghai +08:05 GMT+8:05:43 周五]", dateFormat);
            assertEquals("Fri Mar 18 21:02:17 CST 806", dateTime09.toDate().toString());
            assertEquals(-87564625063000L, dateTime09.toDate().getTime());
            assertEquals(-87564625063000L, dateTime09.toEpochMilli());
        }

        @Test
        @DisplayName("java.sql 子类的排除语义：Timestamp 可构造、Time 拒绝，及 toSQLDate/toTimestamp/toDT")
        public void testExcludeClass() {
            long timeMillis = DateTime.parse("2023-03-05 12:53:10.098").toInstant().toEpochMilli();
            java.sql.Date date = new java.sql.Date(timeMillis);
            Time time = new Time(timeMillis);
            Timestamp timestamp = new Timestamp(timeMillis);

            DateTime timestampDT = DateTime.of(timestamp);
            DateTime sqlDT = DateTime.of(date);
            DateTime timestampDT01 = timestampDT.plusDays(1);
            DateTime timestampDT02 = timestampDT.minusYears(1);
            DateTime timestampDT03 = timestampDT.minusDays(-10);
            DateTime timestampDTWithMax = timestampDT.withMax(ChronoUnit.HOURS);
            DateTime timestampDTFill0 = timestampDT.fill0(ChronoUnit.DAYS);

            java.sql.Date sqlDate = timestampDT.toSQLDate();
            Time time0 = timestampDT.toDT(Time.class);
            Timestamp timestamp1 = sqlDT.toTimestamp();
            java.sql.Date dt = sqlDT.toDT(java.sql.Date.class);
            Time time1 = sqlDT.toDT(Time.class);

            assertEquals("2023-03-05 12:53:10.098", timestampDT.toString());
            assertEquals("2023-03-05 00:00:00.000", sqlDT.toString());
            assertEquals("2023-03-06 12:53:10.098", timestampDT01.toString());
            assertEquals("2022-03-05 12:53:10.098", timestampDT02.toString());
            assertEquals("2023-03-15 12:53:10.098", timestampDT03.toString());
            assertEquals("2023-03-05 12:59:59.999", timestampDTWithMax.toString());
            assertEquals("2023-03-05 00:00:00.000", timestampDTFill0.toString());

            assertEquals("2023-03-05", sqlDate.toString());
            assertEquals("12:53:10", time0.toString());
            assertEquals("2023-03-05 00:00:00.0", timestamp1.toString());
            assertEquals("2023-03-05", dt.toString());
            assertEquals("00:00:00", time1.toString());

            assertThrows(UnsupportedTemporalTypeException.class, () -> DateTime.of(time));
        }

        @Test
        @DisplayName("of 不支持的类型抛 UnsupportedTemporalTypeException（Object / java.sql.Time）")
        public void testDTThrow() {
            UnsupportedTemporalTypeException e1 =
                    assertThrows(UnsupportedTemporalTypeException.class, () -> DateTime.of(new Object()));
            assertEquals("Only [java.util.Date, Calendar, LocalDateTime, ZonedDateTime, OffsetDateTime, Instant] is supported for `dateTime` parameter! ",
                    e1.getMessage());

            UnsupportedTemporalTypeException e2 =
                    assertThrows(UnsupportedTemporalTypeException.class, () -> DateTime.of(new Time(DateTime.now().toEpochMilli())));
            assertEquals("[java.sql.Time] are unsupported here, you can convert it to the `java.util.Date` first! ", e2.getMessage());
        }

        @Test
        @DisplayName("until：跨 DateTime/Instant/ZonedDateTime 的差值计算，及 Temporal LocalDate 构造的真实行为")
        public void testUntil() {
            DateTime fromDT = DateTime.parse("2023-06-30");
            DateTime toDT = DateTime.of(LocalDate.of(2023, 6, 1));
            Instant toInstant = toDT.getInstant();
            ZonedDateTime toZDT = toDT.toUTCZonedDT();

            /* DateTime.of((Temporal) LocalDate) 与 DateTime.of(LocalDate) 构造等价（内部按 atStartOfDay 处理） */
            assertEquals(DateTime.of(LocalDate.of(2023, 6, 1)).dtDetail(),
                    DateTime.of((Temporal) LocalDate.of(2023, 6, 1)).dtDetail());

            assertEquals(-4, fromDT.until(toDT, ChronoUnit.WEEKS));
            assertEquals(-4, fromDT.until(toInstant, ChronoUnit.WEEKS));
            assertEquals(-4, fromDT.until(toZDT, ChronoUnit.WEEKS));
            assertEquals(-29, fromDT.until(toDT, ChronoUnit.DAYS));
            assertEquals(-29, fromDT.until(toInstant, ChronoUnit.DAYS));
            assertEquals(-29, fromDT.until(toZDT, ChronoUnit.DAYS));
        }

        @Test
        @DisplayName("TZ.ZONE_IDS 与 JDK 可用时区 ID 集合一致")
        public void testZonedIds() {
            assertEquals(ZoneId.getAvailableZoneIds().toString(), TZ.ZONE_IDS.toString());
        }
    }

    /* ==================================================================================================================
     *                                                        格式化
     * ================================================================================================================== */

    @Nested
    @DisplayName("格式化")
    class Formatting {

        @Test
        @DisplayName("format：7 种时区类型 × 两种 pattern（纳秒 9 位补齐语义）")
        public void testDateTimeFormat() {
            LocalDateTime ldt = LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100987456);
            ZonedDateTime zdt = ldt.atZone(TZ.DEFAULT_ZONE);

            ZonedDateTime zdt1 = zdt.withZoneSameInstant(TZ.MOSCOW);
            Instant instant1 = zdt1.toInstant();
            OffsetDateTime odt1 = zdt1.toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
            GregorianCalendar calendar1 = GregorianCalendar.from(zdt1);
            Date date1 = calendar1.getTime();

            DateTime dt1 = DateTime.of(ldt);
            DateTime dt2 = DateTime.of(zdt);
            DateTime dt3 = DateTime.of(zdt1);
            DateTime dt4 = DateTime.of(instant1);
            DateTime dt5 = DateTime.of(odt1);
            DateTime dt6 = DateTime.of(calendar1);
            DateTime dt7 = DateTime.of(date1);

            assertEquals("2022/02/27 08:00:10.100987456 [周日]", dt1.format("yyyy/MM/dd HH:mm:ss.SSSSSSSSS '['E']'"));
            assertEquals("2022/02/27 08:00:10.100987456 [周日]", dt2.format("yyyy/MM/dd HH:mm:ss.SSSSSSSSS '['E']'"));
            assertEquals("2022/02/27 03:00:10.100987456 [周日]", dt3.format("yyyy/MM/dd HH:mm:ss.SSSSSSSSS '['E']'"));
            assertEquals("2022/02/27 08:00:10.100987456 [周日]", dt4.format("yyyy/MM/dd HH:mm:ss.SSSSSSSSS '['E']'"));
            assertEquals("2022/02/27 00:00:10.100987456 [周日]", dt5.format("yyyy/MM/dd HH:mm:ss.SSSSSSSSS '['E']'"));
            assertEquals("2022/02/27 03:00:10.100000000 [周日]", dt6.format("yyyy/MM/dd HH:mm:ss.SSSSSSSSS '['E']'"));
            assertEquals("2022/02/27 08:00:10.100000000 [周日]", dt7.format("yyyy/MM/dd HH:mm:ss.SSSSSSSSS '['E']'"));
            assertEquals("20220227080010.100987456 [周日]", dt1.format("yyyyMMddHHmmss.SSSSSSSSS '['E']'"));
            assertEquals("20220227080010.100987456 [周日]", dt2.format("yyyyMMddHHmmss.SSSSSSSSS '['E']'"));
            assertEquals("20220227030010.100987456 [周日]", dt3.format("yyyyMMddHHmmss.SSSSSSSSS '['E']'"));
            assertEquals("20220227080010.100987456 [周日]", dt4.format("yyyyMMddHHmmss.SSSSSSSSS '['E']'"));
            assertEquals("20220227000010.100987456 [周日]", dt5.format("yyyyMMddHHmmss.SSSSSSSSS '['E']'"));
            assertEquals("20220227030010.100000000 [周日]", dt6.format("yyyyMMddHHmmss.SSSSSSSSS '['E']'"));
            assertEquals("20220227080010.100000000 [周日]", dt7.format("yyyyMMddHHmmss.SSSSSSSSS '['E']'"));
        }
    }

    /* ==================================================================================================================
     *                                                  加减 / with / round
     * ================================================================================================================== */

    @Nested
    @DisplayName("加减 / with / round")
    class Arithmetic {

        @Test
        @DisplayName("plus/minus：7 种时区类型上的天/月/毫秒/时/周/微秒加减（含负数与跨时区夏令时）")
        public void testDTPlusAndMinus() {
            DateTime[] dts = fixture(ZoneOffset.UTC, TimeZone.getTimeZone(TZ.NEW_YORK));

            DateTime dt01 = dts[0].plusDays(2);
            DateTime dt02 = dts[1].plusMonths(5);
            DateTime dt03 = dts[2].plusMillis(1500);
            DateTime dt04 = dts[3].plusHours(39);
            DateTime dt05 = dts[4].plusDays(30);
            DateTime dt06 = dts[5].plusMonths(5);
            DateTime dt07 = dts[6].plusMicros(56987599);

            DateTime dt08 = dts[5].plusWeeks(-2);
            DateTime dt09 = dts[6].minusWeeks(-3);

            DateTime dt11 = dt01.minusDays(2);
            DateTime dt12 = dt02.minusMonths(5);
            DateTime dt13 = dt03.minusMillis(1500);
            DateTime dt14 = dt04.minusHours(39);
            DateTime dt15 = dt05.minusDays(30);
            DateTime dt16 = dt06.minusMonths(5);
            DateTime dt17 = dt07.minusMicros(56987599);

            assertEquals("2022-03-01 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周二]", dt01.dtDetail());
            assertEquals("2022-07-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周三]", dt02.dtDetail());
            assertEquals("2022-02-27 03:00:11.500000100 [Europe/Moscow +03:00 GMT+3 周日]", dt03.dtDetail());
            assertEquals("2022-02-28 23:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周一]", dt04.dtDetail());
            assertEquals("2022-03-29 00:00:10.000000100 [Z +00:00 GMT 周二]", dt05.dtDetail());
            assertEquals("2022-07-26 19:00:10.000000000 [America/New_York -04:00 GMT-4 周二]", dt06.dtDetail());
            assertEquals("2022-02-27 08:01:06.987599000 [Asia/Shanghai +08:00 GMT+8 周日]", dt07.dtDetail());
            assertEquals("2022-02-12 19:00:10.000000000 [America/New_York -05:00 GMT-5 周六]", dt08.dtDetail());
            assertEquals("2022-03-20 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", dt09.dtDetail());

            assertEquals("2022-02-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周日]", dt11.dtDetail());
            assertEquals("2022-02-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周日]", dt12.dtDetail());
            assertEquals("2022-02-27 03:00:10.000000100 [Europe/Moscow +03:00 GMT+3 周日]", dt13.dtDetail());
            assertEquals("2022-02-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周日]", dt14.dtDetail());
            assertEquals("2022-02-27 00:00:10.000000100 [Z +00:00 GMT 周日]", dt15.dtDetail());
            assertEquals("2022-02-26 19:00:10.000000000 [America/New_York -05:00 GMT-5 周六]", dt16.dtDetail());
            assertEquals("2022-02-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", dt17.dtDetail());
        }

        @Test
        @DisplayName("with* 与 daysOfMonth / get 系列：年月日时分秒纳秒字段替换与读取")
        public void testDTWithAndDaysOfMonthAndGet() {
            DateTime[] dts = fixture(ZoneOffset.UTC, TimeZone.getTimeZone(TZ.NEW_YORK));

            DateTime dt01 = dts[0].withYear(2020);
            DateTime dt02 = dts[1].withMonth(6);
            DateTime dt03 = dts[2].withDayOfYear(365);
            DateTime dt04 = dts[3].withDayOfMonth(15);
            DateTime dt05 = dts[4].withHour(10);
            DateTime dt06 = dts[5].withNano(987965856);
            DateTime dt07 = dts[6].withSecond(35);

            assertEquals("2020-02-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周四]", dt01.dtDetail());
            assertEquals("2022-06-27 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周一]", dt02.dtDetail());
            assertEquals("2022-12-31 03:00:10.000000100 [Europe/Moscow +03:00 GMT+3 周六]", dt03.dtDetail());
            assertEquals("2022-02-15 08:00:10.000000100 [Asia/Shanghai +08:00 GMT+8 周二]", dt04.dtDetail());
            assertEquals("2022-02-27 10:00:10.000000100 [Z +00:00 GMT 周日]", dt05.dtDetail());
            assertEquals("2022-02-26 19:00:10.987965856 [America/New_York -05:00 GMT-5 周六]", dt06.dtDetail());
            assertEquals("2022-02-27 08:00:35.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", dt07.dtDetail());

            assertEquals(29, dt01.daysOfMonth());
            assertEquals(30, dt02.daysOfMonth());
            assertEquals(31, dt03.daysOfMonth());
            assertEquals(28, dt04.daysOfMonth());
            assertEquals(28, dt05.daysOfMonth());
            assertEquals(28, dt06.daysOfMonth());
            assertEquals(28, dt07.daysOfMonth());
            assertEquals(2020, dt01.getYear());
            assertEquals(Month.JUNE, dt02.getMonth());
            assertEquals(12, dt03.getMonthValue());
            assertEquals(46, dt04.getDayOfYear());
            assertEquals(27, dt05.getDayOfMonth());
            assertEquals(19, dt06.getHour());
            assertEquals(DayOfWeek.SUNDAY, dt07.getDayOfWeek());
        }

        @Test
        @DisplayName("round：MONTHS / DAYS / SECONDS 三个粒度 × FLOOR/CEILING/HALF_UP（含 .5 秒的 HALF_UP 进位）")
        public void testRound() {
            LocalDateTime ldt = LocalDateTime.of(2021, 12, 27, 8, 0, 10, 100);
            ZonedDateTime zdt = ldt.atZone(TZ.DEFAULT_ZONE);

            ZonedDateTime zdt1 = zdt.withZoneSameInstant(TZ.NEW_YORK);
            Instant instant = zdt1.toInstant();
            GregorianCalendar calendar = (GregorianCalendar) Calendar.getInstance(TimeZone.getTimeZone(TZ.NEW_YORK));
            calendar.setTime(Date.from(zdt.toInstant()));
            Date date = calendar.getTime();

            DateTime dt1 = DateTime.of(zdt1);
            DateTime dt2 = DateTime.of(instant);
            DateTime dt3 = DateTime.of(date);

            DateTime roundFloor01 = dt1.round(ChronoUnit.MONTHS, RoundingDT.FLOOR);
            DateTime roundCeiling01 = dt1.round(ChronoUnit.MONTHS, RoundingDT.CEILING);
            DateTime roundHalfUp01 = dt1.round(ChronoUnit.MONTHS, RoundingDT.HALF_UP);
            DateTime roundFloor02 = dt2.round(ChronoUnit.MONTHS, RoundingDT.FLOOR);
            DateTime roundCeiling02 = dt2.round(ChronoUnit.MONTHS, RoundingDT.CEILING);
            DateTime roundHalfUp02 = dt2.round(ChronoUnit.MONTHS, RoundingDT.HALF_UP);
            DateTime roundFloor03 = dt3.round(ChronoUnit.MONTHS, RoundingDT.FLOOR);
            DateTime roundCeiling03 = dt3.round(ChronoUnit.MONTHS, RoundingDT.CEILING);
            DateTime roundHalfUp03 = dt3.round(ChronoUnit.MONTHS, RoundingDT.HALF_UP);
            DateTime roundFloor11 = dt1.round(ChronoUnit.DAYS, RoundingDT.FLOOR);
            DateTime roundCeiling11 = dt1.round(ChronoUnit.DAYS, RoundingDT.CEILING);
            DateTime roundHalfUp11 = dt1.round(ChronoUnit.DAYS, RoundingDT.HALF_UP);
            DateTime roundFloor12 = dt2.round(ChronoUnit.DAYS, RoundingDT.FLOOR);
            DateTime roundCeiling12 = dt2.round(ChronoUnit.DAYS, RoundingDT.CEILING);
            DateTime roundHalfUp12 = dt2.round(ChronoUnit.DAYS, RoundingDT.HALF_UP);
            DateTime roundFloor13 = dt3.round(ChronoUnit.DAYS, RoundingDT.FLOOR);
            DateTime roundCeiling13 = dt3.round(ChronoUnit.DAYS, RoundingDT.CEILING);
            DateTime roundHalfUp13 = dt3.round(ChronoUnit.DAYS, RoundingDT.HALF_UP);
            DateTime roundFloor21 = dt1.round(ChronoUnit.SECONDS, RoundingDT.FLOOR);
            DateTime roundCeiling21 = dt1.round(ChronoUnit.SECONDS, RoundingDT.CEILING);
            DateTime roundHalfUp21 = dt1.round(ChronoUnit.SECONDS, RoundingDT.HALF_UP);
            DateTime roundFloor22 = dt2.round(ChronoUnit.SECONDS, RoundingDT.FLOOR);
            DateTime roundCeiling22 = dt2.round(ChronoUnit.SECONDS, RoundingDT.CEILING);
            DateTime roundHalfUp22 = dt2.round(ChronoUnit.SECONDS, RoundingDT.HALF_UP);
            DateTime roundFloor23 = dt3.round(ChronoUnit.SECONDS, RoundingDT.FLOOR);
            DateTime roundCeiling23 = dt3.round(ChronoUnit.SECONDS, RoundingDT.CEILING);
            DateTime roundHalfUp23 = dt3.round(ChronoUnit.SECONDS, RoundingDT.HALF_UP);

            DateTime dt01 = dt1.withNano(500000000);
            DateTime dt02 = dt2.withNano(500000000);
            DateTime dt03 = dt3.withNano(500000000);
            DateTime roundFloor31 = dt01.round(ChronoUnit.SECONDS, RoundingDT.FLOOR);
            DateTime roundCeiling31 = dt01.round(ChronoUnit.SECONDS, RoundingDT.CEILING);
            DateTime roundHalfUp31 = dt01.round(ChronoUnit.SECONDS, RoundingDT.HALF_UP);
            DateTime roundFloor32 = dt02.round(ChronoUnit.SECONDS, RoundingDT.FLOOR);
            DateTime roundCeiling32 = dt02.round(ChronoUnit.SECONDS, RoundingDT.CEILING);
            DateTime roundHalfUp32 = dt02.round(ChronoUnit.SECONDS, RoundingDT.HALF_UP);
            DateTime roundFloor33 = dt03.round(ChronoUnit.SECONDS, RoundingDT.FLOOR);
            DateTime roundCeiling33 = dt03.round(ChronoUnit.SECONDS, RoundingDT.CEILING);
            DateTime roundHalfUp33 = dt03.round(ChronoUnit.SECONDS, RoundingDT.HALF_UP);

            assertEquals("2021-12-01 00:00:00.000000000 [America/New_York -05:00 GMT-5 周三]", roundFloor01.dtDetail());
            assertEquals("2022-01-01 00:00:00.000000000 [America/New_York -05:00 GMT-5 周六]", roundCeiling01.dtDetail());
            assertEquals("2022-01-01 00:00:00.000000000 [America/New_York -05:00 GMT-5 周六]", roundHalfUp01.dtDetail());
            assertEquals("2021-12-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周三]", roundFloor02.dtDetail());
            assertEquals("2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]", roundCeiling02.dtDetail());
            assertEquals("2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]", roundHalfUp02.dtDetail());
            assertEquals("2021-12-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周三]", roundFloor03.dtDetail());
            assertEquals("2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]", roundCeiling03.dtDetail());
            assertEquals("2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]", roundHalfUp03.dtDetail());
            assertEquals("2021-12-26 00:00:00.000000000 [America/New_York -05:00 GMT-5 周日]", roundFloor11.dtDetail());
            assertEquals("2021-12-27 00:00:00.000000000 [America/New_York -05:00 GMT-5 周一]", roundCeiling11.dtDetail());
            assertEquals("2021-12-27 00:00:00.000000000 [America/New_York -05:00 GMT-5 周一]", roundHalfUp11.dtDetail());
            assertEquals("2021-12-27 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundFloor12.dtDetail());
            assertEquals("2021-12-28 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周二]", roundCeiling12.dtDetail());
            assertEquals("2021-12-27 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundHalfUp12.dtDetail());
            assertEquals("2021-12-27 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundFloor13.dtDetail());
            assertEquals("2021-12-28 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周二]", roundCeiling13.dtDetail());
            assertEquals("2021-12-27 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundHalfUp13.dtDetail());
            assertEquals("2021-12-26 19:00:10.000000000 [America/New_York -05:00 GMT-5 周日]", roundFloor21.dtDetail());
            assertEquals("2021-12-26 19:00:11.000000000 [America/New_York -05:00 GMT-5 周日]", roundCeiling21.dtDetail());
            assertEquals("2021-12-26 19:00:10.000000000 [America/New_York -05:00 GMT-5 周日]", roundHalfUp21.dtDetail());
            assertEquals("2021-12-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundFloor22.dtDetail());
            assertEquals("2021-12-27 08:00:11.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundCeiling22.dtDetail());
            assertEquals("2021-12-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundHalfUp22.dtDetail());
            assertEquals("2021-12-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundFloor23.dtDetail());
            assertEquals("2021-12-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundCeiling23.dtDetail());
            assertEquals("2021-12-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundHalfUp23.dtDetail());
            assertEquals("2021-12-26 19:00:10.000000000 [America/New_York -05:00 GMT-5 周日]", roundFloor31.dtDetail());
            assertEquals("2021-12-26 19:00:11.000000000 [America/New_York -05:00 GMT-5 周日]", roundCeiling31.dtDetail());
            assertEquals("2021-12-26 19:00:11.000000000 [America/New_York -05:00 GMT-5 周日]", roundHalfUp31.dtDetail());
            assertEquals("2021-12-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundFloor32.dtDetail());
            assertEquals("2021-12-27 08:00:11.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundCeiling32.dtDetail());
            assertEquals("2021-12-27 08:00:11.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundHalfUp32.dtDetail());
            assertEquals("2021-12-27 08:00:10.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundFloor33.dtDetail());
            assertEquals("2021-12-27 08:00:11.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundCeiling33.dtDetail());
            assertEquals("2021-12-27 08:00:11.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", roundHalfUp33.dtDetail());
        }

        /* ------------------------------------------------ roundTime（参数化） ------------------------------------------------ */

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#roundTimeCases")
        @DisplayName("roundTime：HOURS/SECONDS 粒度 × 正负间隔 × FLOOR/CEILING/HALF_UP（含整点/整分边界与 .5 秒进位）")
        public void testRoundTime(String label, String baseKey, ChronoUnit unit, int amount, RoundingDT mode, String expected) {
            assertEquals(expected, roundTimeBase(baseKey).roundTime(unit, amount, mode).dtDetail(), label);
        }
    }

    /**
     * roundTime 基准时刻：<br>
     * zdt = 2021-02-28 09:00:16.000000100 Asia/Shanghai（由纽约 ZonedDateTime 派生）<br>
     * date = 2021-02-28 09:00:16.000000000 Asia/Shanghai（由纽约 Calendar 的 Date 派生）<br>
     * halfNano = date.withNano(500000000)、second59 = halfNano.withSecond(59)
     */
    private static DateTime roundTimeBase(String key) {
        LocalDateTime ldt = LocalDateTime.of(2021, 2, 28, 9, 0, 16, 100);
        ZonedDateTime zdt = ldt.atZone(TZ.DEFAULT_ZONE);
        ZonedDateTime zdt1 = zdt.withZoneSameInstant(TZ.NEW_YORK);
        GregorianCalendar calendar = (GregorianCalendar) Calendar.getInstance(TimeZone.getTimeZone(TZ.NEW_YORK));
        calendar.setTime(Date.from(zdt.toInstant()));
        Date date = calendar.getTime();
        switch (key) {
            case "zdt":
                return DateTime.of(zdt1);
            case "date":
                return DateTime.of(date);
            case "halfNano":
                return DateTime.of(date).withNano(500000000);
            case "second59":
                return DateTime.of(date).withNano(500000000).withSecond(59);
            default:
                throw new IllegalArgumentException("unknown roundTime base: " + key);
        }
    }

    static Stream<Arguments> roundTimeCases() {
        String nySat = " [America/New_York -05:00 GMT-5 周六]";
        String cnSun = " [Asia/Shanghai +08:00 GMT+8 周日]";
        String cnMon = " [Asia/Shanghai +08:00 GMT+8 周一]";
        return Stream.of(
                // ─────────── ZonedDateTime 基准（2021-02-27 20:00:16.000000100 纽约），HOURS ───────────
                Arguments.of("HOURS 0 FLOOR", "zdt", ChronoUnit.HOURS, 0, RoundingDT.FLOOR, "2021-02-27 20:00:00.000000000" + nySat),
                Arguments.of("HOURS 1 FLOOR", "zdt", ChronoUnit.HOURS, 1, RoundingDT.FLOOR, "2021-02-27 20:00:00.000000000" + nySat),
                Arguments.of("HOURS -2 FLOOR", "zdt", ChronoUnit.HOURS, -2, RoundingDT.FLOOR, "2021-02-27 20:00:00.000000000" + nySat),
                Arguments.of("HOURS 3 FLOOR", "zdt", ChronoUnit.HOURS, 3, RoundingDT.FLOOR, "2021-02-27 18:00:00.000000000" + nySat),
                Arguments.of("HOURS -5 FLOOR", "zdt", ChronoUnit.HOURS, -5, RoundingDT.FLOOR, "2021-02-27 20:00:00.000000000" + nySat),
                Arguments.of("HOURS 0 CEILING", "zdt", ChronoUnit.HOURS, 0, RoundingDT.CEILING, "2021-02-27 20:00:00.000000000" + nySat),
                Arguments.of("HOURS 1 CEILING", "zdt", ChronoUnit.HOURS, 1, RoundingDT.CEILING, "2021-02-27 21:00:00.000000000" + nySat),
                Arguments.of("HOURS -2 CEILING", "zdt", ChronoUnit.HOURS, -2, RoundingDT.CEILING, "2021-02-27 22:00:00.000000000" + nySat),
                Arguments.of("HOURS 3 CEILING", "zdt", ChronoUnit.HOURS, 3, RoundingDT.CEILING, "2021-02-27 21:00:00.000000000" + nySat),
                Arguments.of("HOURS -5 CEILING（跨天）", "zdt", ChronoUnit.HOURS, -5, RoundingDT.CEILING, "2021-02-28 00:00:00.000000000 [America/New_York -05:00 GMT-5 周日]"),
                Arguments.of("HOURS 0 HALF_UP", "zdt", ChronoUnit.HOURS, 0, RoundingDT.HALF_UP, "2021-02-27 20:00:00.000000000" + nySat),
                Arguments.of("HOURS 1 HALF_UP", "zdt", ChronoUnit.HOURS, 1, RoundingDT.HALF_UP, "2021-02-27 20:00:00.000000000" + nySat),
                Arguments.of("HOURS -2 HALF_UP", "zdt", ChronoUnit.HOURS, -2, RoundingDT.HALF_UP, "2021-02-27 20:00:00.000000000" + nySat),
                Arguments.of("HOURS 3 HALF_UP", "zdt", ChronoUnit.HOURS, 3, RoundingDT.HALF_UP, "2021-02-27 21:00:00.000000000" + nySat),
                Arguments.of("HOURS -5 HALF_UP", "zdt", ChronoUnit.HOURS, -5, RoundingDT.HALF_UP, "2021-02-27 20:00:00.000000000" + nySat),
                // ─────────── Date 基准（2021-02-28 09:00:16.000000000 上海），SECONDS ───────────
                Arguments.of("SECONDS 0 FLOOR", "date", ChronoUnit.SECONDS, 0, RoundingDT.FLOOR, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 1 FLOOR", "date", ChronoUnit.SECONDS, 1, RoundingDT.FLOOR, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS -2 FLOOR", "date", ChronoUnit.SECONDS, -2, RoundingDT.FLOOR, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 3 FLOOR", "date", ChronoUnit.SECONDS, 3, RoundingDT.FLOOR, "2021-02-28 09:00:15.000000000" + cnSun),
                Arguments.of("SECONDS -5 FLOOR", "date", ChronoUnit.SECONDS, -5, RoundingDT.FLOOR, "2021-02-28 09:00:15.000000000" + cnSun),
                Arguments.of("SECONDS 0 CEILING", "date", ChronoUnit.SECONDS, 0, RoundingDT.CEILING, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 1 CEILING", "date", ChronoUnit.SECONDS, 1, RoundingDT.CEILING, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS -2 CEILING", "date", ChronoUnit.SECONDS, -2, RoundingDT.CEILING, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 3 CEILING", "date", ChronoUnit.SECONDS, 3, RoundingDT.CEILING, "2021-02-28 09:00:18.000000000" + cnSun),
                Arguments.of("SECONDS -5 CEILING", "date", ChronoUnit.SECONDS, -5, RoundingDT.CEILING, "2021-02-28 09:00:20.000000000" + cnSun),
                Arguments.of("SECONDS 0 HALF_UP", "date", ChronoUnit.SECONDS, 0, RoundingDT.HALF_UP, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 1 HALF_UP", "date", ChronoUnit.SECONDS, 1, RoundingDT.HALF_UP, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS -2 HALF_UP", "date", ChronoUnit.SECONDS, -2, RoundingDT.HALF_UP, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 3 HALF_UP", "date", ChronoUnit.SECONDS, 3, RoundingDT.HALF_UP, "2021-02-28 09:00:15.000000000" + cnSun),
                Arguments.of("SECONDS -6 HALF_UP", "date", ChronoUnit.SECONDS, -6, RoundingDT.HALF_UP, "2021-02-28 09:00:18.000000000" + cnSun),
                // ─────────── .5 秒基准（09:00:16.500000000），SECONDS：HALF_UP 进位 ───────────
                Arguments.of("SECONDS 0 FLOOR", "halfNano", ChronoUnit.SECONDS, 0, RoundingDT.FLOOR, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 1 FLOOR", "halfNano", ChronoUnit.SECONDS, 1, RoundingDT.FLOOR, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS -2 FLOOR", "halfNano", ChronoUnit.SECONDS, -2, RoundingDT.FLOOR, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 3 FLOOR", "halfNano", ChronoUnit.SECONDS, 3, RoundingDT.FLOOR, "2021-02-28 09:00:15.000000000" + cnSun),
                Arguments.of("SECONDS -7 FLOOR", "halfNano", ChronoUnit.SECONDS, -7, RoundingDT.FLOOR, "2021-02-28 09:00:14.000000000" + cnSun),
                Arguments.of("SECONDS 0 CEILING", "halfNano", ChronoUnit.SECONDS, 0, RoundingDT.CEILING, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 1 CEILING", "halfNano", ChronoUnit.SECONDS, 1, RoundingDT.CEILING, "2021-02-28 09:00:17.000000000" + cnSun),
                Arguments.of("SECONDS -2 CEILING", "halfNano", ChronoUnit.SECONDS, -2, RoundingDT.CEILING, "2021-02-28 09:00:18.000000000" + cnSun),
                Arguments.of("SECONDS 3 CEILING", "halfNano", ChronoUnit.SECONDS, 3, RoundingDT.CEILING, "2021-02-28 09:00:18.000000000" + cnSun),
                Arguments.of("SECONDS -7 CEILING", "halfNano", ChronoUnit.SECONDS, -7, RoundingDT.CEILING, "2021-02-28 09:00:21.000000000" + cnSun),
                Arguments.of("SECONDS 0 HALF_UP", "halfNano", ChronoUnit.SECONDS, 0, RoundingDT.HALF_UP, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 1 HALF_UP", "halfNano", ChronoUnit.SECONDS, 1, RoundingDT.HALF_UP, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS -2 HALF_UP", "halfNano", ChronoUnit.SECONDS, -2, RoundingDT.HALF_UP, "2021-02-28 09:00:16.000000000" + cnSun),
                Arguments.of("SECONDS 3 HALF_UP", "halfNano", ChronoUnit.SECONDS, 3, RoundingDT.HALF_UP, "2021-02-28 09:00:15.000000000" + cnSun),
                Arguments.of("SECONDS -7 HALF_UP", "halfNano", ChronoUnit.SECONDS, -7, RoundingDT.HALF_UP, "2021-02-28 09:00:14.000000000" + cnSun),
                // ─────────── 59 秒 .5 基准（09:00:59.500000000），SECONDS ───────────
                Arguments.of("SECONDS 0 FLOOR", "second59", ChronoUnit.SECONDS, 0, RoundingDT.FLOOR, "2021-02-28 09:00:59.000000000" + cnSun),
                Arguments.of("SECONDS 1 FLOOR", "second59", ChronoUnit.SECONDS, 1, RoundingDT.FLOOR, "2021-02-28 09:00:59.000000000" + cnSun),
                Arguments.of("SECONDS -2 FLOOR", "second59", ChronoUnit.SECONDS, -2, RoundingDT.FLOOR, "2021-02-28 09:00:58.000000000" + cnSun),
                Arguments.of("SECONDS 3 FLOOR", "second59", ChronoUnit.SECONDS, 3, RoundingDT.FLOOR, "2021-02-28 09:00:57.000000000" + cnSun),
                Arguments.of("SECONDS -9 FLOOR", "second59", ChronoUnit.SECONDS, -9, RoundingDT.FLOOR, "2021-02-28 09:00:54.000000000" + cnSun),
                Arguments.of("SECONDS 0 CEILING", "second59", ChronoUnit.SECONDS, 0, RoundingDT.CEILING, "2021-02-28 09:00:59.000000000" + cnSun),
                Arguments.of("SECONDS 1 CEILING（进位到分）", "second59", ChronoUnit.SECONDS, 1, RoundingDT.CEILING, "2021-02-28 09:01:00.000000000" + cnSun),
                Arguments.of("SECONDS -2 CEILING（进位到分）", "second59", ChronoUnit.SECONDS, -2, RoundingDT.CEILING, "2021-02-28 09:01:00.000000000" + cnSun),
                Arguments.of("SECONDS 3 CEILING（进位到分）", "second59", ChronoUnit.SECONDS, 3, RoundingDT.CEILING, "2021-02-28 09:01:00.000000000" + cnSun),
                Arguments.of("SECONDS -9 CEILING（进位到分）", "second59", ChronoUnit.SECONDS, -9, RoundingDT.CEILING, "2021-02-28 09:01:00.000000000" + cnSun),
                Arguments.of("SECONDS 0 HALF_UP", "second59", ChronoUnit.SECONDS, 0, RoundingDT.HALF_UP, "2021-02-28 09:00:59.000000000" + cnSun),
                Arguments.of("SECONDS 1 HALF_UP", "second59", ChronoUnit.SECONDS, 1, RoundingDT.HALF_UP, "2021-02-28 09:00:59.000000000" + cnSun),
                Arguments.of("SECONDS -2 HALF_UP", "second59", ChronoUnit.SECONDS, -2, RoundingDT.HALF_UP, "2021-02-28 09:00:58.000000000" + cnSun),
                Arguments.of("SECONDS 3 HALF_UP（进位到分）", "second59", ChronoUnit.SECONDS, 3, RoundingDT.HALF_UP, "2021-02-28 09:01:00.000000000" + cnSun),
                Arguments.of("SECONDS -9 HALF_UP（进位到分）", "second59", ChronoUnit.SECONDS, -9, RoundingDT.HALF_UP, "2021-02-28 09:01:00.000000000" + cnSun),
                // ─────────── 边界：24 小时 / 60 秒 的整倍数 ───────────
                Arguments.of("HOURS 24 FLOOR", "halfNano", ChronoUnit.HOURS, 24, RoundingDT.FLOOR, "2021-02-28 00:00:00.000000000" + cnSun),
                Arguments.of("HOURS 24 CEILING（跨天）", "halfNano", ChronoUnit.HOURS, 24, RoundingDT.CEILING, "2021-03-01 00:00:00.000000000" + cnMon),
                Arguments.of("HOURS 24 HALF_UP", "halfNano", ChronoUnit.HOURS, 24, RoundingDT.HALF_UP, "2021-02-28 00:00:00.000000000" + cnSun),
                Arguments.of("SECONDS 60 FLOOR", "second59", ChronoUnit.SECONDS, 60, RoundingDT.FLOOR, "2021-02-28 09:00:00.000000000" + cnSun),
                Arguments.of("SECONDS 60 CEILING（进位到分）", "second59", ChronoUnit.SECONDS, 60, RoundingDT.CEILING, "2021-02-28 09:01:00.000000000" + cnSun),
                Arguments.of("SECONDS 60 HALF_UP（进位到分）", "second59", ChronoUnit.SECONDS, 60, RoundingDT.HALF_UP, "2021-02-28 09:01:00.000000000" + cnSun)
        );
    }

    /* ==================================================================================================================
     *                                                  日期序列生成
     * ================================================================================================================== */

    @Nested
    @DisplayName("日期序列生成")
    class DateSequence {

        @Test
        @DisplayName("datesByShift：起点/终点偏移生成序列（含 0 位移、空序列、跨时区类型）")
        public void testDatesByShift() {
            DateTime[] dts = fixture(ZoneOffset.UTC, TimeZone.getTimeZone(TZ.NEW_YORK));
            DateTime dt1 = dts[0];
            DateTime dt3 = dts[2];
            DateTime dt4 = dts[3];
            DateTime dt5 = dts[4];
            DateTime dt6 = dts[5];
            DateTime dt7 = dts[6];

            List<DateTime> zonedDateTimes1 = dt3.datesByShift(3, ChronoUnit.DAYS);
            List<DateTime> zonedDateTimes2 = dt3.datesByShift(-3, ChronoUnit.HOURS);
            List<DateTime> instants1 = dt4.datesByShift(3, 3, ChronoUnit.DAYS, true);
            List<DateTime> instants2 = dt4.datesByShift(-3, 3, ChronoUnit.DAYS, false);
            List<DateTime> offsetDateTimes1 = dt5.datesByShift(-3, 90, ChronoUnit.SECONDS, true);
            List<DateTime> offsetDateTimes2 = dt5.datesByShift(3, 90, ChronoUnit.SECONDS, false);
            List<DateTime> calendars1 = dt6.datesByShift(-2, -15, ChronoUnit.HOURS, true);
            List<DateTime> calendars2 = dt6.datesByShift(3, -15, ChronoUnit.HOURS, false);

            List<DateTime> dateTimes1 = dt1.datesByShift(-2, 2, ChronoUnit.WEEKS, true);
            List<DateTime> dateTimes2 = dt1.datesByShift(2, -2, ChronoUnit.WEEKS, false);
            List<DateTime> dateTimes3 = dt1.datesByShift(2, 0, ChronoUnit.WEEKS, true);
            List<DateTime> dateTimes4 = dt1.datesByShift(0, 0, ChronoUnit.WEEKS, false);

            assertEquals("[2022-02-27 03:00:10.000 [Europe/Moscow +03:00], 2022-02-28 03:00:10.000 [Europe/Moscow +03:00], 2022-03-01 03:00:10.000 [Europe/Moscow +03:00], 2022-03-02 03:00:10.000 [Europe/Moscow +03:00]]", G.toString(zonedDateTimes1));
            assertEquals("[2022-02-27 00:00:10.000 [Europe/Moscow +03:00], 2022-02-27 01:00:10.000 [Europe/Moscow +03:00], 2022-02-27 02:00:10.000 [Europe/Moscow +03:00], 2022-02-27 03:00:10.000 [Europe/Moscow +03:00]]", G.toString(zonedDateTimes2));
            assertEquals("[2022-02-27 08:00:10.000, 2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000, 2022-03-08 08:00:10.000]", G.toString(instants1));
            assertEquals("[2022-02-18 08:00:10.000, 2022-02-21 08:00:10.000, 2022-02-24 08:00:10.000]", G.toString(instants2));
            assertEquals("[2022-02-26 23:55:40.000 [Z +00:00], 2022-02-26 23:57:10.000 [Z +00:00], 2022-02-26 23:58:40.000 [Z +00:00], 2022-02-27 00:00:10.000 [Z +00:00]]", G.toString(offsetDateTimes1));
            assertEquals("[2022-02-27 00:01:40.000 [Z +00:00], 2022-02-27 00:03:10.000 [Z +00:00], 2022-02-27 00:04:40.000 [Z +00:00]]", G.toString(offsetDateTimes2));
            assertEquals("[2022-02-25 13:00:10.000 [America/New_York -05:00], 2022-02-26 04:00:10.000 [America/New_York -05:00], 2022-02-26 19:00:10.000 [America/New_York -05:00]]", G.toString(calendars1));
            assertEquals("[2022-02-27 10:00:10.000 [America/New_York -05:00], 2022-02-28 01:00:10.000 [America/New_York -05:00], 2022-02-28 16:00:10.000 [America/New_York -05:00]]", G.toString(calendars2));
            assertEquals("[2022-01-30 08:00:10.000, 2022-02-13 08:00:10.000, 2022-02-27 08:00:10.000]", G.toString(dateTimes1));
            assertEquals("[2022-03-13 08:00:10.000, 2022-03-27 08:00:10.000]", G.toString(dateTimes2));
            assertEquals("[2022-02-27 08:00:10.000]", G.toString(dateTimes3));
            assertEquals("[]", G.toString(dateTimes4));
        }

        @Test
        @DisplayName("datesFromRange：4 种区间开闭类型 × 跨类型（Instant/OffsetDateTime/Calendar）双向往返")
        public void testDatesFromRange() {
            LocalDateTime ldt1 = LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100);
            LocalDateTime ldt2 = LocalDateTime.of(2022, 3, 8, 8, 0, 11, 100);
            LocalDateTime ldt3 = LocalDateTime.of(2022, 3, 8, 8, 0, 9, 100);

            LocalDateTime ldt4 = LocalDateTime.of(2022, 2, 28, 23, 55, 40, 800000000);
            LocalDateTime ldt5 = LocalDateTime.of(2022, 3, 1, 0, 0, 10, 900000000);
            LocalDateTime ldt6 = LocalDateTime.of(2022, 3, 1, 0, 0, 10, 700000000);

            ZonedDateTime zdt1 = ldt1.atZone(TZ.DEFAULT_ZONE);
            ZonedDateTime zdt2 = ldt2.atZone(TZ.DEFAULT_ZONE);
            ZonedDateTime zdt3 = ldt3.atZone(TZ.DEFAULT_ZONE);
            ZonedDateTime zdt4 = ldt4.atZone(TZ.DEFAULT_ZONE);
            ZonedDateTime zdt5 = ldt5.atZone(TZ.DEFAULT_ZONE);
            ZonedDateTime zdt6 = ldt6.atZone(TZ.DEFAULT_ZONE);

            Instant instant1 = zdt1.toInstant();
            OffsetDateTime odt1 = zdt2.toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
            Calendar calendar1 = DateTime.of(zdt3).toCalendar(TZ.MOSCOW);

            Instant instant2 = zdt4.toInstant();
            OffsetDateTime odt2 = zdt5.toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
            Calendar calendar2 = DateTime.of(zdt6).toCalendar(TZ.NEW_YORK);

            DateTime dt01 = DateTime.of(instant1);
            DateTime dt02 = DateTime.of(odt1);
            DateTime dt03 = DateTime.of(calendar1);
            DateTime dt11 = DateTime.of(instant2);
            DateTime dt12 = DateTime.of(odt2);
            DateTime dt13 = DateTime.of(calendar2);

            List<DateTime> instants01 = dt01.datesFromRange(dt02, 3, ChronoUnit.DAYS, CLOSED);
            List<DateTime> instants02 = dt01.datesFromRange(dt03, 3, ChronoUnit.DAYS, CLOSED);
            List<DateTime> instants03 = dt01.datesFromRange(dt02, 3, ChronoUnit.DAYS, CLOSED_OPEN);
            List<DateTime> instants04 = dt01.datesFromRange(dt03, 3, ChronoUnit.DAYS, CLOSED_OPEN);
            List<DateTime> instants05 = dt01.datesFromRange(dt02, 3, ChronoUnit.DAYS, OPEN);
            List<DateTime> instants06 = dt01.datesFromRange(dt03, 3, ChronoUnit.DAYS, OPEN);
            List<DateTime> instants07 = dt01.datesFromRange(dt02, 3, ChronoUnit.DAYS, OPEN_CLOSED);
            List<DateTime> instants08 = dt01.datesFromRange(dt03, 3, ChronoUnit.DAYS, OPEN_CLOSED);
            List<DateTime> offsetDateTimes01 = dt02.datesFromRange(dt01, 3, ChronoUnit.DAYS, CLOSED);
            List<DateTime> calendars01 = dt03.datesFromRange(dt01, 3, ChronoUnit.DAYS, CLOSED);
            List<DateTime> offsetDateTimes02 = dt02.datesFromRange(dt01, 3, ChronoUnit.DAYS, CLOSED_OPEN);
            List<DateTime> calendars02 = dt03.datesFromRange(dt01, 3, ChronoUnit.DAYS, CLOSED_OPEN);
            List<DateTime> offsetDateTimes03 = dt02.datesFromRange(dt01, 3, ChronoUnit.DAYS, OPEN);
            List<DateTime> calendars03 = dt03.datesFromRange(dt01, 3, ChronoUnit.DAYS, OPEN);
            List<DateTime> offsetDateTimes04 = dt02.datesFromRange(dt01, 3, ChronoUnit.DAYS, OPEN_CLOSED);
            List<DateTime> calendars04 = dt03.datesFromRange(dt01, 3, ChronoUnit.DAYS, OPEN_CLOSED);

            List<DateTime> instants11 = dt11.datesFromRange(dt12, -90, ChronoUnit.SECONDS, CLOSED);
            List<DateTime> instants12 = dt11.datesFromRange(dt13, -90, ChronoUnit.SECONDS, CLOSED);
            List<DateTime> instants13 = dt11.datesFromRange(dt12, -90, ChronoUnit.SECONDS, CLOSED_OPEN);
            List<DateTime> instants14 = dt11.datesFromRange(dt13, -90, ChronoUnit.SECONDS, CLOSED_OPEN);
            List<DateTime> instants15 = dt11.datesFromRange(dt12, -90, ChronoUnit.SECONDS, OPEN);
            List<DateTime> instants16 = dt11.datesFromRange(dt13, -90, ChronoUnit.SECONDS, OPEN);
            List<DateTime> instants17 = dt11.datesFromRange(dt12, -90, ChronoUnit.SECONDS, OPEN_CLOSED);
            List<DateTime> instants18 = dt11.datesFromRange(dt13, -90, ChronoUnit.SECONDS, OPEN_CLOSED);
            List<DateTime> offsetDateTimes11 = dt12.datesFromRange(dt11, -90, ChronoUnit.SECONDS, CLOSED);
            List<DateTime> calendars11 = dt13.datesFromRange(dt11, -90, ChronoUnit.SECONDS, CLOSED);
            List<DateTime> offsetDateTimes12 = dt12.datesFromRange(dt11, -90, ChronoUnit.SECONDS, CLOSED_OPEN);
            List<DateTime> calendars12 = dt13.datesFromRange(dt11, -90, ChronoUnit.SECONDS, CLOSED_OPEN);
            List<DateTime> offsetDateTimes13 = dt12.datesFromRange(dt11, -90, ChronoUnit.SECONDS, OPEN);
            List<DateTime> calendars13 = dt13.datesFromRange(dt11, -90, ChronoUnit.SECONDS, OPEN);
            List<DateTime> offsetDateTimes14 = dt12.datesFromRange(dt11, -90, ChronoUnit.SECONDS, OPEN_CLOSED);
            List<DateTime> calendars14 = dt13.datesFromRange(dt11, -90, ChronoUnit.SECONDS, OPEN_CLOSED);

            assertEquals("[2022-02-27 08:00:10.000, 2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000, 2022-03-08 08:00:10.000]", G.toString(instants01));
            assertEquals("[2022-02-27 08:00:10.000, 2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000]", G.toString(instants02));
            assertEquals("[2022-02-27 08:00:10.000, 2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000]", G.toString(instants03));
            assertEquals("[2022-02-27 08:00:10.000, 2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000]", G.toString(instants04));
            assertEquals("[2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000]", G.toString(instants05));
            assertEquals("[2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000]", G.toString(instants06));
            assertEquals("[2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000, 2022-03-08 08:00:10.000]", G.toString(instants07));
            assertEquals("[2022-03-02 08:00:10.000, 2022-03-05 08:00:10.000]", G.toString(instants08));
            assertEquals("[2022-02-27 00:00:11.000 [Z +00:00], 2022-03-02 00:00:11.000 [Z +00:00], 2022-03-05 00:00:11.000 [Z +00:00], 2022-03-08 00:00:11.000 [Z +00:00]]", G.toString(offsetDateTimes01));
            assertEquals("[2022-03-02 03:00:09.000 [Europe/Moscow +03:00], 2022-03-05 03:00:09.000 [Europe/Moscow +03:00], 2022-03-08 03:00:09.000 [Europe/Moscow +03:00]]", G.toString(calendars01));
            assertEquals("[2022-03-02 00:00:11.000 [Z +00:00], 2022-03-05 00:00:11.000 [Z +00:00], 2022-03-08 00:00:11.000 [Z +00:00]]", G.toString(offsetDateTimes02));
            assertEquals("[2022-03-02 03:00:09.000 [Europe/Moscow +03:00], 2022-03-05 03:00:09.000 [Europe/Moscow +03:00], 2022-03-08 03:00:09.000 [Europe/Moscow +03:00]]", G.toString(calendars02));
            assertEquals("[2022-03-02 00:00:11.000 [Z +00:00], 2022-03-05 00:00:11.000 [Z +00:00]]", G.toString(offsetDateTimes03));
            assertEquals("[2022-03-02 03:00:09.000 [Europe/Moscow +03:00], 2022-03-05 03:00:09.000 [Europe/Moscow +03:00]]", G.toString(calendars03));
            assertEquals("[2022-02-27 00:00:11.000 [Z +00:00], 2022-03-02 00:00:11.000 [Z +00:00], 2022-03-05 00:00:11.000 [Z +00:00]]", G.toString(offsetDateTimes04));
            assertEquals("[2022-03-02 03:00:09.000 [Europe/Moscow +03:00], 2022-03-05 03:00:09.000 [Europe/Moscow +03:00]]", G.toString(calendars04));
            assertEquals("[2022-02-28 23:55:40.800, 2022-02-28 23:57:10.800, 2022-02-28 23:58:40.800, 2022-03-01 00:00:10.800]", G.toString(instants11));
            assertEquals("[2022-02-28 23:55:40.800, 2022-02-28 23:57:10.800, 2022-02-28 23:58:40.800]", G.toString(instants12));
            assertEquals("[2022-02-28 23:55:40.800, 2022-02-28 23:57:10.800, 2022-02-28 23:58:40.800]", G.toString(instants13));
            assertEquals("[2022-02-28 23:55:40.800, 2022-02-28 23:57:10.800, 2022-02-28 23:58:40.800]", G.toString(instants14));
            assertEquals("[2022-02-28 23:57:10.800, 2022-02-28 23:58:40.800]", G.toString(instants15));
            assertEquals("[2022-02-28 23:57:10.800, 2022-02-28 23:58:40.800]", G.toString(instants16));
            assertEquals("[2022-02-28 23:57:10.800, 2022-02-28 23:58:40.800, 2022-03-01 00:00:10.800]", G.toString(instants17));
            assertEquals("[2022-02-28 23:57:10.800, 2022-02-28 23:58:40.800]", G.toString(instants18));
            assertEquals("[2022-02-28 15:55:40.900 [Z +00:00], 2022-02-28 15:57:10.900 [Z +00:00], 2022-02-28 15:58:40.900 [Z +00:00], 2022-02-28 16:00:10.900 [Z +00:00]]", G.toString(offsetDateTimes11));
            assertEquals("[2022-02-28 10:57:10.700 [America/New_York -05:00], 2022-02-28 10:58:40.700 [America/New_York -05:00], 2022-02-28 11:00:10.700 [America/New_York -05:00]]", G.toString(calendars11));
            assertEquals("[2022-02-28 15:57:10.900 [Z +00:00], 2022-02-28 15:58:40.900 [Z +00:00], 2022-02-28 16:00:10.900 [Z +00:00]]", G.toString(offsetDateTimes12));
            assertEquals("[2022-02-28 10:57:10.700 [America/New_York -05:00], 2022-02-28 10:58:40.700 [America/New_York -05:00], 2022-02-28 11:00:10.700 [America/New_York -05:00]]", G.toString(calendars12));
            assertEquals("[2022-02-28 15:57:10.900 [Z +00:00], 2022-02-28 15:58:40.900 [Z +00:00]]", G.toString(offsetDateTimes13));
            assertEquals("[2022-02-28 10:57:10.700 [America/New_York -05:00], 2022-02-28 10:58:40.700 [America/New_York -05:00]]", G.toString(calendars13));
            assertEquals("[2022-02-28 15:55:40.900 [Z +00:00], 2022-02-28 15:57:10.900 [Z +00:00], 2022-02-28 15:58:40.900 [Z +00:00]]", G.toString(offsetDateTimes14));
            assertEquals("[2022-02-28 10:57:10.700 [America/New_York -05:00], 2022-02-28 10:58:40.700 [America/New_York -05:00]]", G.toString(calendars14));
        }

        @Test
        @DisplayName("datesFromRange：同端点区间（周粒度）的空/单元素序列")
        public void testDatesFromRange1() {
            LocalDateTime ldt1 = LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100);
            LocalDateTime ldt2 = LocalDateTime.of(2022, 3, 30, 8, 0, 11, 100);
            DateTime dt01 = DateTime.of(ldt1);
            DateTime dt02 = DateTime.of(ldt2);

            List<DateTime> dateTimes01 = dt01.datesFromRange(dt02, 2, ChronoUnit.WEEKS, CLOSED);
            List<DateTime> dateTimes02 = dt02.datesFromRange(dt01, -2, ChronoUnit.WEEKS, CLOSED);
            List<DateTime> dateTimes03 = dt01.datesFromRange(dt02, 2, ChronoUnit.WEEKS, CLOSED_OPEN);
            List<DateTime> dateTimes04 = dt02.datesFromRange(dt01, -2, ChronoUnit.WEEKS, CLOSED_OPEN);
            List<DateTime> dateTimes05 = dt01.datesFromRange(dt02, 2, ChronoUnit.WEEKS, OPEN);
            List<DateTime> dateTimes06 = dt02.datesFromRange(dt01, -2, ChronoUnit.WEEKS, OPEN);
            List<DateTime> dateTimes07 = dt01.datesFromRange(dt02, 2, ChronoUnit.WEEKS, OPEN_CLOSED);
            List<DateTime> dateTimes08 = dt02.datesFromRange(dt01, -2, ChronoUnit.WEEKS, OPEN_CLOSED);
            List<DateTime> dateTimes09 = dt01.datesFromRange(dt01, 2, ChronoUnit.WEEKS, CLOSED);
            List<DateTime> dateTimes10 = dt01.datesFromRange(dt01, 2, ChronoUnit.WEEKS, CLOSED_OPEN);
            List<DateTime> dateTimes11 = dt01.datesFromRange(dt01, -2, ChronoUnit.WEEKS, OPEN);
            List<DateTime> dateTimes12 = dt01.datesFromRange(dt01, -2, ChronoUnit.WEEKS, OPEN_CLOSED);

            assertEquals("[2022-02-27 08:00:10.000, 2022-03-13 08:00:10.000, 2022-03-27 08:00:10.000]", G.toString(dateTimes01));
            assertEquals("[2022-03-02 08:00:11.000, 2022-03-16 08:00:11.000, 2022-03-30 08:00:11.000]", G.toString(dateTimes02));
            assertEquals("[2022-02-27 08:00:10.000, 2022-03-13 08:00:10.000, 2022-03-27 08:00:10.000]", G.toString(dateTimes03));
            assertEquals("[2022-03-02 08:00:11.000, 2022-03-16 08:00:11.000, 2022-03-30 08:00:11.000]", G.toString(dateTimes04));
            assertEquals("[2022-03-13 08:00:10.000, 2022-03-27 08:00:10.000]", G.toString(dateTimes05));
            assertEquals("[2022-03-02 08:00:11.000, 2022-03-16 08:00:11.000]", G.toString(dateTimes06));
            assertEquals("[2022-03-13 08:00:10.000, 2022-03-27 08:00:10.000]", G.toString(dateTimes07));
            assertEquals("[2022-03-02 08:00:11.000, 2022-03-16 08:00:11.000]", G.toString(dateTimes08));
            assertEquals("[2022-02-27 08:00:10.000]", G.toString(dateTimes09));
            assertEquals("[2022-02-27 08:00:10.000]", G.toString(dateTimes10));
            assertEquals("[]", G.toString(dateTimes11));
            assertEquals("[]", G.toString(dateTimes12));
        }
    }

    /* ==================================================================================================================
     *                                                        解析
     * ================================================================================================================== */

    @Nested
    @DisplayName("解析")
    class Parsing {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#parseCases")
        @DisplayName("parse：宽松分隔符 / 中文单位 / 自定义 pattern / 指定时区")
        public void testParse(String label, String sample, String pattern, ZoneId zone, String expected) {
            assertEquals(expected, parse(sample, pattern, zone).dtDetail(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#parseAutoLocalCases")
        @DisplayName("parseAuto：无参自动识别（宽松分隔符/紧凑数字/ISO T/中文单位/Z 时区）")
        public void testParseAutoLocal(String label, String sample, String expected) {
            assertEquals(expected, DateTime.parse(sample).dtDetail(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#parseAutoWithArgsCases")
        @DisplayName("parseAuto：带 pattern / 时区参数的重入解析，及 DateTime.of(CharSequence) 的等价性")
        public void testParseAutoWithArgs(String label, String sample, String pattern, ZoneId zone, boolean useOf, String expected) {
            if (useOf) {
                assertEquals(expected, DateTime.of(sample).dtDetail(), label);
            } else {
                assertEquals(expected, parse(sample, pattern, zone).dtDetail(), label);
            }
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#parseAutoMoreCases")
        @DisplayName("parseAuto：再验证一轮（与首轮同源样本，覆盖默认/带参混合形态）")
        public void testParseAutoMore(String label, String sample, String pattern, ZoneId zone, String expected) {
            assertEquals(expected, parse(sample, pattern, zone).dtDetail(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#parseAutoFormatterCases")
        @DisplayName("parseAuto：外部 DateTimeFormatter（含 withZone 与方括号自描述时区）")
        public void testParseAutoWithFormatter(String label, String sample, DateTimeFormatter dtf, String expected) {
            assertEquals(expected, DateTime.parse(sample, dtf).dtDetail(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#parseAutoThrowCases")
        @DisplayName("parseAuto：位数残缺的紧凑数字抛 DateTimeParseException")
        public void testParseAutoThrow(String label, String sample, ZoneId zone) {
            assertThrows(DateTimeParseException.class, () -> parse(sample, null, zone), label);
        }
    }

    private static DateTime parse(String sample, String pattern, ZoneId zone) {
        if (pattern == null && zone == null) return DateTime.parse(sample);
        if (pattern == null) return DateTime.parse(sample, zone);
        if (zone == null) return DateTime.parse(sample, pattern);
        return DateTime.parse(sample, pattern, zone);
    }

    static Stream<Arguments> parseCases() {
        return Stream.of(
                Arguments.of("宽松分隔符", "2022-8-01 10:5:15", null, null,
                        "2022-08-01 10:05:15.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("ISO T + 弹性 pattern", "2022-8-01T10:5:15", "y-M-d'T'H:m:s", null,
                        "2022-08-01 10:05:15.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("零填充 pattern + 毫秒", "2022-8-01T10:5:15.987", "yyyy-MM-dd'T'HH:mm:ss.SSS", null,
                        "2022-08-01 10:05:15.987000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("仅年份", "2022", "y", null,
                        "2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("中文单位", "10点5分", "HH点mm分", null,
                        "1970-01-01 10:05:00.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("美式日期", "9/22/2024", "M/d/y", null,
                        "2024-09-22 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("美式日期 + 时", "9/22/2024 9", "M/d/y H", null,
                        "2024-09-22 09:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("UTC 时区", "2022-8-01 10:5:15", null, TZ.UTC,
                        "2022-08-01 10:05:15.000000000 [UTC +00:00 GMT 周一]"),
                Arguments.of("pattern 默认时区（重复用例）", "2022-8-01T10:5:15.987", "yyyy-MM-dd'T'HH:mm:ss.SSS", null,
                        "2022-08-01 10:05:15.987000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("pattern + 莫斯科时区", "2022-8-01T10:5:15.987", "y-M-d'T'H:m:s.SSS", TZ.MOSCOW,
                        "2022-08-01 10:05:15.987000000 [Europe/Moscow +03:00 GMT+3 周一]"),
                Arguments.of("仅年份（重复用例）", "2022", "y", null,
                        "2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("中文单位 + 纽约时区", "2点5分", "H点m分", TZ.NEW_YORK,
                        "1970-01-01 02:05:00.000000000 [America/New_York -05:00 GMT-5 周四]"),
                Arguments.of("五位年 pattern", "120220810170650666", "yyyyyMMddHHmmssSSS", null,
                        "12022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("美式日期（重复用例）", "9/22/2024", "M/d/y", null,
                        "2024-09-22 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("美式日期 23 时", "9/22/2024 23", "M/d/y H", null,
                        "2024-09-22 23:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周日]")
        );
    }

    static Stream<Arguments> parseAutoLocalCases() {
        return Stream.of(
                Arguments.of("宽松分隔符", "2022-8-01 10:5:15",
                        "2022-08-01 10:05:15.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("ISO T", "2022-8-01T10:5:15",
                        "2022-08-01 10:05:15.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("ISO T + 三位毫秒", "2022-8-01T10:5:15.987",
                        "2022-08-01 10:05:15.987000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("仅年份（四位）", "2022",
                        "2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("仅年份（三位）", "999",
                        "999-01-01 00:00:00.000000000 [Asia/Shanghai +08:05 GMT+8:05:43 周二]"),
                Arguments.of("中文单位（10点）", "10点5分",
                        "1970-01-01 10:05:00.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("ISO T + 两位小数", "2022-8-01T10:5:15.98",
                        "2022-08-01 10:05:15.980000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("紧凑数字：6 位", "202208",
                        "2022-08-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("紧凑数字：8 位", "20220810",
                        "2022-08-10 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("紧凑数字：10 位", "2022081017",
                        "2022-08-10 17:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("紧凑数字：12 位", "202208101706",
                        "2022-08-10 17:06:00.000000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("紧凑数字：14 位", "20220810170650",
                        "2022-08-10 17:06:50.000000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("紧凑数字：17 位", "20220810170650666",
                        "2022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("紧凑数字：ISO T 17 位", "20220810T170650666",
                        "2022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("中文单位全字段", "2点5分10秒98毫秒",
                        "1970-01-01 02:05:10.098000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位（5分起）", "5分10秒8毫秒",
                        "1970-01-01 00:05:10.008000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位（5分 + 两位毫秒）", "5分10秒98毫秒",
                        "1970-01-01 00:05:10.098000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("Z 时区：三位年份", "999/01/2T6:16:6.6Z",
                        "999-01-02 06:16:06.600000000 [Z +00:00 GMT 周三]"),
                Arguments.of("Z 时区：两位小数", "2020-01-2T6:16:6.65Z",
                        "2020-01-02 06:16:06.650000000 [Z +00:00 GMT 周四]"),
                Arguments.of("Z 时区：三位小数", "2020.01.2T6:16:6.036Z",
                        "2020-01-02 06:16:06.036000000 [Z +00:00 GMT 周四]")
        );
    }

    static Stream<Arguments> parseAutoWithArgsCases() {
        return Stream.of(
                Arguments.of("UTC 时区", "2022-8-01 10:5:15", null, TZ.UTC, false,
                        "2022-08-01 10:05:15.000000000 [UTC +00:00 GMT 周一]"),
                Arguments.of("默认时区", "2022-8-01T10:5:15", null, null, false,
                        "2022-08-01 10:05:15.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("默认时区 + 毫秒", "2022-8-01T10:5:15.987", null, null, false,
                        "2022-08-01 10:05:15.987000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("仅年份", "2022", null, null, false,
                        "2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("三位年份（LMT 偏移）", "999", null, null, false,
                        "999-01-01 00:00:00.000000000 [Asia/Shanghai +08:05 GMT+8:05:43 周二]"),
                Arguments.of("中文单位 + 纽约时区", "2点5分", null, TZ.NEW_YORK, false,
                        "1970-01-01 02:05:00.000000000 [America/New_York -05:00 GMT-5 周四]"),
                Arguments.of("两位小数", "2022-8-01T10:5:15.98", null, null, false,
                        "2022-08-01 10:05:15.980000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("紧凑 ISO T", "20220810T170650666", null, null, false,
                        "2022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("紧凑数字 17 位", "20220810170650666", null, null, false,
                        "2022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("中文单位全字段", "2点5分10秒98毫秒", null, null, false,
                        "1970-01-01 02:05:10.098000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位补零毫秒", "2点5分10秒098毫秒", null, null, false,
                        "1970-01-01 02:05:10.098000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位 1 毫秒", "2023年10月1日2点5分10秒1毫秒", null, null, false,
                        "2023-10-01 02:05:10.001000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("中文单位 100 毫秒", "2023年10月1日2时5分10秒100毫秒", null, null, false,
                        "2023-10-01 02:05:10.100000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("五位年 pattern", "020220810170650666", "yyyyyMMddHHmmssSSS", null, false,
                        "2022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("中文单位 8 毫秒", "5分10秒8毫秒", null, null, false,
                        "1970-01-01 00:05:10.008000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位 98 毫秒", "5分10秒98毫秒", null, null, false,
                        "1970-01-01 00:05:10.098000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位到秒", "5分10秒", null, null, false,
                        "1970-01-01 00:05:10.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("Z 时区三位年份", "999/01/2T6:16:6.6Z", null, null, false,
                        "999-01-02 06:16:06.600000000 [Z +00:00 GMT 周三]"),
                Arguments.of("Z 时区两位小数", "2020-01-2T6:16:6.65Z", null, null, false,
                        "2020-01-02 06:16:06.650000000 [Z +00:00 GMT 周四]"),
                Arguments.of("Z 时区三位小数", "2020.01.2T6:16:6.036Z", null, null, false,
                        "2020-01-02 06:16:06.036000000 [Z +00:00 GMT 周四]"),
                Arguments.of("of(CharSequence) 与 parse 等价：Z 三位年份", "999/01/2T6:16:6.6Z", null, null, true,
                        "999-01-02 06:16:06.600000000 [Z +00:00 GMT 周三]"),
                Arguments.of("of(CharSequence) 与 parse 等价：Z 两位小数", "2020-01-2T6:16:6.65Z", null, null, true,
                        "2020-01-02 06:16:06.650000000 [Z +00:00 GMT 周四]"),
                Arguments.of("of(CharSequence) 与 parse 等价：Z 三位小数", "2020.01.2T6:16:6.036Z", null, null, true,
                        "2020-01-02 06:16:06.036000000 [Z +00:00 GMT 周四]"),
                Arguments.of("方括号 GMT 偏移", "999-1-2 6:6:6 [GMT+04:00 +04:00]", null, null, false,
                        "999-01-02 06:06:06.000000000 [GMT+04:00 +04:00 GMT+4 周三]"),
                Arguments.of("方括号地区名（999 年 LMT）", "999/1/2 6:6:6.6 [Asia/Shanghai +08:00]", null, null, false,
                        "999-01-02 06:11:49.600000000 [Asia/Shanghai +08:05 GMT+8:05:43 周三]"),
                Arguments.of("方括号地区名（2025 年）", "2025-01-02 06:16:26.036 [Asia/Shanghai +08:00]", null, null, false,
                        "2025-01-02 06:16:26.036000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("方括号仅偏移量", "999-1-2 6:6:6 [+04:00]", null, null, false,
                        "999-01-02 06:06:06.000000000 [+04:00 +04:00 GMT+4 周三]"),
                Arguments.of("点分隔 + 仅偏移量", "999.1.2 6:6:6.6 [+08:00]", null, null, false,
                        "999-01-02 06:06:06.600000000 [+08:00 +08:00 GMT+8 周三]"),
                Arguments.of("2025 年仅偏移量", "2025-01-02 06:16:26.036 [+08:00]", null, null, false,
                        "2025-01-02 06:16:26.036000000 [+08:00 +08:00 GMT+8 周四]"),
                Arguments.of("点分隔 2025 年仅偏移量", "2025.01.02 06:16:26.036 [+08:00]", null, null, false,
                        "2025-01-02 06:16:26.036000000 [+08:00 +08:00 GMT+8 周四]"),
                Arguments.of("斜杠分隔 + 偏移量重复", "2025/01/02 06:16:26.036 [+08:00 +08:00]", null, null, false,
                        "2025-01-02 06:16:26.036000000 [+08:00 +08:00 GMT+8 周四]"),
                Arguments.of("点分隔 + GMT 偏移", "2025.01.02 06:16:26.036 [GMT+04:00 +04:00]", null, null, false,
                        "2025-01-02 06:16:26.036000000 [GMT+04:00 +04:00 GMT+4 周四]")
        );
    }

    static Stream<Arguments> parseAutoMoreCases() {
        return Stream.of(
                Arguments.of("宽松分隔符", "2022-8-01 10:5:15", null, null,
                        "2022-08-01 10:05:15.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("ISO T", "2022-8-01T10:5:15", null, null,
                        "2022-08-01 10:05:15.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("ISO T + 毫秒", "2022-8-01T10:5:15.987", null, null,
                        "2022-08-01 10:05:15.987000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("仅年份（四位）", "2022", null, null,
                        "2022-01-01 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("仅年份（三位）", "999", null, null,
                        "999-01-01 00:00:00.000000000 [Asia/Shanghai +08:05 GMT+8:05:43 周二]"),
                Arguments.of("中文单位（2点）", "2点5分", null, null,
                        "1970-01-01 02:05:00.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("两位小数", "2022-8-01T10:5:15.98", null, null,
                        "2022-08-01 10:05:15.980000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("紧凑 ISO T", "20220810T170650666", null, null,
                        "2022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("紧凑数字 17 位", "20220810170650666", null, null,
                        "2022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("中文单位全字段", "2点5分10秒98毫秒", null, null,
                        "1970-01-01 02:05:10.098000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位补零毫秒", "2点5分10秒098毫秒", null, null,
                        "1970-01-01 02:05:10.098000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位 1 毫秒", "2023年10月1日2点5分10秒1毫秒", null, null,
                        "2023-10-01 02:05:10.001000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("中文单位 100 毫秒", "2023年10月1日2时5分10秒100毫秒", null, null,
                        "2023-10-01 02:05:10.100000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("五位年 pattern", "020220810170650666", "yyyyyMMddHHmmssSSS", null,
                        "2022-08-10 17:06:50.666000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("中文单位 8 毫秒", "5分10秒8毫秒", null, null,
                        "1970-01-01 00:05:10.008000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位 98 毫秒", "5分10秒98毫秒", null, null,
                        "1970-01-01 00:05:10.098000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("中文单位到秒", "5分10秒", null, null,
                        "1970-01-01 00:05:10.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("Z 时区三位年份", "999/01/2T6:16:6.6Z", null, null,
                        "999-01-02 06:16:06.600000000 [Z +00:00 GMT 周三]"),
                Arguments.of("Z 时区两位小数", "2020-01-2T6:16:6.65Z", null, null,
                        "2020-01-02 06:16:06.650000000 [Z +00:00 GMT 周四]"),
                Arguments.of("Z 时区三位小数", "2020.01.2T6:16:6.036Z", null, null,
                        "2020-01-02 06:16:06.036000000 [Z +00:00 GMT 周四]"),
                Arguments.of("中文单位 + 迪拜时区", "2023年10月1日2点5分10秒1毫秒", null, TZ.DUBAI,
                        "2023-10-01 02:05:10.001000000 [Asia/Dubai +04:00 GMT+4 周日]"),
                Arguments.of("Z 时区 + 迪拜时区参数", "2020-01-2T6:16:6.65Z", null, TZ.DUBAI,
                        "2020-01-02 06:16:06.650000000 [Z +00:00 GMT 周四]")
        );
    }

    /* 外部 DateTimeFormatter 夹具（原 testParseAuto 中的 4 个 formatter） */
    private static final DateTimeFormatter DTF =
            DateTimeFormatter.ofPattern("y-MM-dd HH:mm:ss.SSS '['VV xxx']'");
    private static final DateTimeFormatter DTF_WITH_ZONE =
            DateTimeFormatter.ofPattern("y-MM-dd HH:mm:ss.SSS '['VV xxx']'").withZone(ZoneId.of("GMT+4"));
    private static final DateTimeFormatter OFFSET_DTF =
            DateTimeFormatter.ofPattern("y-MM-dd HH:mm:ss.SSS '['xxx']'");
    private static final DateTimeFormatter OFFSET_DTF_WITH_ZONE =
            DateTimeFormatter.ofPattern("y-MM-dd HH:mm:ss.SSS '['xxx']'").withZone(ZoneId.of("GMT+4"));

    static Stream<Arguments> parseAutoFormatterCases() {
        String date1 = "2025-01-02 06:16:06.036 [Z +00:00]";
        String date2 = "2025-01-02 06:16:06.036 [Asia/Dubai +04:00]";
        String date3 = "2025-01-02 06:16:06.036 [Asia/Shanghai +08:00]";
        String date4 = "2025-01-02 06:16:06.036 [+00:00]";
        String date5 = "2025-01-02 06:16:06.036 [+04:00]";
        String date6 = "2025-01-02 06:16:06.036 [+08:00]";
        return Stream.of(
                Arguments.of("DTF：Z", date1, DTF, "2025-01-02 06:16:06.036000000 [Z +00:00 GMT 周四]"),
                Arguments.of("DTF：迪拜", date2, DTF, "2025-01-02 06:16:06.036000000 [Asia/Dubai +04:00 GMT+4 周四]"),
                Arguments.of("DTF：上海", date3, DTF, "2025-01-02 06:16:06.036000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("DTF.withZone：Z", date1, DTF_WITH_ZONE, "2025-01-02 06:16:06.036000000 [Z +00:00 GMT 周四]"),
                Arguments.of("DTF.withZone：迪拜", date2, DTF_WITH_ZONE, "2025-01-02 06:16:06.036000000 [Asia/Dubai +04:00 GMT+4 周四]"),
                Arguments.of("DTF.withZone：上海", date3, DTF_WITH_ZONE, "2025-01-02 06:16:06.036000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("OFFSET_DTF：+00:00", date4, OFFSET_DTF, "2025-01-02 06:16:06.036000000 [Z +00:00 GMT 周四]"),
                Arguments.of("OFFSET_DTF：+04:00", date5, OFFSET_DTF, "2025-01-02 06:16:06.036000000 [+04:00 +04:00 GMT+4 周四]"),
                Arguments.of("OFFSET_DTF：+08:00", date6, OFFSET_DTF, "2025-01-02 06:16:06.036000000 [+08:00 +08:00 GMT+8 周四]"),
                Arguments.of("OFFSET_DTF.withZone：+00:00 → 转到 GMT+4", date4, OFFSET_DTF_WITH_ZONE, "2025-01-02 10:16:06.036000000 [GMT+04:00 +04:00 GMT+4 周四]"),
                Arguments.of("OFFSET_DTF.withZone：+04:00", date5, OFFSET_DTF_WITH_ZONE, "2025-01-02 06:16:06.036000000 [GMT+04:00 +04:00 GMT+4 周四]"),
                Arguments.of("OFFSET_DTF.withZone：+08:00 → 转到 GMT+4", date6, OFFSET_DTF_WITH_ZONE, "2025-01-02 02:16:06.036000000 [GMT+04:00 +04:00 GMT+4 周四]")
        );
    }

    static Stream<Arguments> parseAutoThrowCases() {
        return Stream.of(
                Arguments.of("17 位缺 1 位", "2022081017065066", null),
                Arguments.of("紧凑数字位数非法", "20228", null),
                Arguments.of("紧凑数字位数非法 + 时区参数", "2022810", TZ.NEW_YORK)
        );
    }

    /* ==================================================================================================================
     *                                                     fill0 / fill9
     * ================================================================================================================== */

    @Nested
    @DisplayName("fill0 / fill9")
    class Fill {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#fillCases")
        @DisplayName("fill：YEARS/MONTHS/DAYS/HOURS/MINUTES 粒度补 0 或补 9（含带时区的迪拜基准）")
        public void testFill(String label, String baseKey, boolean fill9, ChronoUnit unit, String expected) {
            DateTime base;
            switch (baseKey) {
                case "dt1":
                case "dt2":
                    base = DateTime.parse("2022-08-01 10:05:15.987", "yyyy-MM-dd HH:mm:ss.SSS");
                    break;
                case "dt3":
                case "dt4":
                    base = DateTime.parse("2022-07-10 10:05:15.987", "yyyy-MM-dd HH:mm:ss.SSS");
                    break;
                case "zonedDT":
                    base = DateTime.of(DateTime.parse("2022-02-10 10:05:15.987654789", "yyyy-MM-dd HH:mm:ss.SSSSSSSSS").toZonedDT(TZ.DUBAI));
                    break;
                default:
                    throw new IllegalArgumentException("unknown fill base: " + baseKey);
            }
            assertEquals(expected, (fill9 ? base.fill9(unit) : base.fill0(unit)).dtDetail(), label);
        }
    }

    static Stream<Arguments> fillCases() {
        String cn = " [Asia/Shanghai +08:00 GMT+8 周";
        return Stream.of(
                // ─────────── fill0：MONTHS / DAYS / HOURS ───────────
                Arguments.of("dt1 fill0 MONTHS", "dt1", false, ChronoUnit.MONTHS, "2022-08-01 00:00:00.000000000" + cn + "一]"),
                Arguments.of("dt1 fill0 DAYS", "dt1", false, ChronoUnit.DAYS, "2022-08-01 00:00:00.000000000" + cn + "一]"),
                Arguments.of("dt1 fill0 HOURS", "dt1", false, ChronoUnit.HOURS, "2022-08-01 10:00:00.000000000" + cn + "一]"),
                Arguments.of("dt2 fill0 MONTHS", "dt2", false, ChronoUnit.MONTHS, "2022-08-01 00:00:00.000000000" + cn + "一]"),
                Arguments.of("dt2 fill0 DAYS", "dt2", false, ChronoUnit.DAYS, "2022-08-01 00:00:00.000000000" + cn + "一]"),
                Arguments.of("dt2 fill0 HOURS", "dt2", false, ChronoUnit.HOURS, "2022-08-01 10:00:00.000000000" + cn + "一]"),
                Arguments.of("dt3 fill0 MONTHS", "dt3", false, ChronoUnit.MONTHS, "2022-07-01 00:00:00.000000000" + cn + "五]"),
                Arguments.of("dt3 fill0 DAYS", "dt3", false, ChronoUnit.DAYS, "2022-07-10 00:00:00.000000000" + cn + "日]"),
                Arguments.of("dt3 fill0 HOURS", "dt3", false, ChronoUnit.HOURS, "2022-07-10 10:00:00.000000000" + cn + "日]"),
                Arguments.of("dt4 fill0 MONTHS", "dt4", false, ChronoUnit.MONTHS, "2022-07-01 00:00:00.000000000" + cn + "五]"),
                Arguments.of("dt4 fill0 DAYS", "dt4", false, ChronoUnit.DAYS, "2022-07-10 00:00:00.000000000" + cn + "日]"),
                Arguments.of("dt4 fill0 HOURS", "dt4", false, ChronoUnit.HOURS, "2022-07-10 10:00:00.000000000" + cn + "日]"),
                // ─────────── fill9：MONTHS / DAYS / HOURS ───────────
                Arguments.of("dt1 fill9 MONTHS", "dt1", true, ChronoUnit.MONTHS, "2022-08-31 23:59:59.999999999" + cn + "三]"),
                Arguments.of("dt1 fill9 DAYS", "dt1", true, ChronoUnit.DAYS, "2022-08-01 23:59:59.999999999" + cn + "一]"),
                Arguments.of("dt1 fill9 HOURS", "dt1", true, ChronoUnit.HOURS, "2022-08-01 10:59:59.999999999" + cn + "一]"),
                Arguments.of("dt2 fill9 MONTHS", "dt2", true, ChronoUnit.MONTHS, "2022-08-31 23:59:59.999999999" + cn + "三]"),
                Arguments.of("dt2 fill9 DAYS", "dt2", true, ChronoUnit.DAYS, "2022-08-01 23:59:59.999999999" + cn + "一]"),
                Arguments.of("dt2 fill9 HOURS", "dt2", true, ChronoUnit.HOURS, "2022-08-01 10:59:59.999999999" + cn + "一]"),
                Arguments.of("dt3 fill9 MONTHS", "dt3", true, ChronoUnit.MONTHS, "2022-07-31 23:59:59.999999999" + cn + "日]"),
                Arguments.of("dt3 fill9 DAYS", "dt3", true, ChronoUnit.DAYS, "2022-07-10 23:59:59.999999999" + cn + "日]"),
                Arguments.of("dt3 fill9 HOURS", "dt3", true, ChronoUnit.HOURS, "2022-07-10 10:59:59.999999999" + cn + "日]"),
                Arguments.of("dt4 fill9 MONTHS", "dt4", true, ChronoUnit.MONTHS, "2022-07-31 23:59:59.999999999" + cn + "日]"),
                Arguments.of("dt4 fill9 DAYS", "dt4", true, ChronoUnit.DAYS, "2022-07-10 23:59:59.999999999" + cn + "日]"),
                Arguments.of("dt4 fill9 HOURS", "dt4", true, ChronoUnit.HOURS, "2022-07-10 10:59:59.999999999" + cn + "日]"),
                // ─────────── YEARS ───────────
                Arguments.of("dt1 fill0 YEARS", "dt1", false, ChronoUnit.YEARS, "2022-01-01 00:00:00.000000000" + cn + "六]"),
                Arguments.of("dt2 fill0 YEARS", "dt2", false, ChronoUnit.YEARS, "2022-01-01 00:00:00.000000000" + cn + "六]"),
                Arguments.of("dt3 fill0 YEARS", "dt3", false, ChronoUnit.YEARS, "2022-01-01 00:00:00.000000000" + cn + "六]"),
                Arguments.of("dt4 fill0 YEARS", "dt4", false, ChronoUnit.YEARS, "2022-01-01 00:00:00.000000000" + cn + "六]"),
                Arguments.of("dt1 fill9 YEARS", "dt1", true, ChronoUnit.YEARS, "2022-12-31 23:59:59.999999999" + cn + "六]"),
                Arguments.of("dt2 fill9 YEARS", "dt2", true, ChronoUnit.YEARS, "2022-12-31 23:59:59.999999999" + cn + "六]"),
                Arguments.of("dt3 fill9 YEARS", "dt3", true, ChronoUnit.YEARS, "2022-12-31 23:59:59.999999999" + cn + "六]"),
                Arguments.of("dt4 fill9 YEARS", "dt4", true, ChronoUnit.YEARS, "2022-12-31 23:59:59.999999999" + cn + "六]"),
                // ─────────── 带时区的迪拜基准 ───────────
                Arguments.of("zonedDT fill0 YEARS", "zonedDT", false, ChronoUnit.YEARS, "2022-01-01 00:00:00.000000000 [Asia/Dubai +04:00 GMT+4 周六]"),
                Arguments.of("zonedDT fill0 MONTHS", "zonedDT", false, ChronoUnit.MONTHS, "2022-02-01 00:00:00.000000000 [Asia/Dubai +04:00 GMT+4 周二]"),
                Arguments.of("zonedDT fill0 DAYS", "zonedDT", false, ChronoUnit.DAYS, "2022-02-10 00:00:00.000000000 [Asia/Dubai +04:00 GMT+4 周四]"),
                Arguments.of("zonedDT fill0 HOURS", "zonedDT", false, ChronoUnit.HOURS, "2022-02-10 06:00:00.000000000 [Asia/Dubai +04:00 GMT+4 周四]"),
                Arguments.of("zonedDT fill0 MINUTES", "zonedDT", false, ChronoUnit.MINUTES, "2022-02-10 06:05:00.000000000 [Asia/Dubai +04:00 GMT+4 周四]"),
                Arguments.of("zonedDT fill9 YEARS", "zonedDT", true, ChronoUnit.YEARS, "2022-12-31 23:59:59.999999999 [Asia/Dubai +04:00 GMT+4 周六]"),
                Arguments.of("zonedDT fill9 MONTHS", "zonedDT", true, ChronoUnit.MONTHS, "2022-02-28 23:59:59.999999999 [Asia/Dubai +04:00 GMT+4 周一]"),
                Arguments.of("zonedDT fill9 DAYS", "zonedDT", true, ChronoUnit.DAYS, "2022-02-10 23:59:59.999999999 [Asia/Dubai +04:00 GMT+4 周四]"),
                Arguments.of("zonedDT fill9 HOURS", "zonedDT", true, ChronoUnit.HOURS, "2022-02-10 06:59:59.999999999 [Asia/Dubai +04:00 GMT+4 周四]"),
                Arguments.of("zonedDT fill9 MINUTES", "zonedDT", true, ChronoUnit.MINUTES, "2022-02-10 06:05:59.999999999 [Asia/Dubai +04:00 GMT+4 周四]")
        );
    }

    /* ==================================================================================================================
     *                                                    区间 / 周内判断
     * ================================================================================================================== */

    @Nested
    @DisplayName("区间 / 周内判断")
    class RangeQuery {

        @Test
        @DisplayName("in：4 种区间开闭类型 × 边界点与内部点的包含判断（含空区间）")
        public void testIn() {
            DateTime ldt1 = DateTime.parse("2022-8-06 9:10:21.689");
            DateTime ldt2 = DateTime.parse("2022-8-06 11:10:21.689");
            DateTime ldt3 = DateTime.parse("2022-8-06 10:10:21.689");
            DateTime date1 = DateTime.parse("2022-8-06 9:10:21.689");
            DateTime date2 = DateTime.parse("2022-8-06 11:10:21.689");
            DateTime date3 = DateTime.parse("2022-8-06 10:10:21.689");

            assertTrue(date1.equals(ldt1));
            assertTrue(ldt1.in(date1, ldt2, CLOSED));
            assertTrue(ldt1.in(date1, ldt2, CLOSED_OPEN));
            assertFalse(ldt1.in(date1, ldt2, OPEN));
            assertFalse(ldt1.in(date1, ldt2, OPEN_CLOSED));
            assertTrue(date2.in(ldt3, ldt2, CLOSED));
            assertFalse(date2.in(ldt3, ldt2, CLOSED_OPEN));
            assertFalse(date2.in(ldt3, ldt2, OPEN));
            assertTrue(date2.in(ldt3, ldt2, OPEN_CLOSED));
            assertTrue(date3.in(ldt1, ldt2, CLOSED));
            assertTrue(date3.in(ldt1, ldt2, CLOSED_OPEN));
            assertTrue(date3.in(ldt1, ldt2, OPEN));
            assertTrue(date3.in(ldt1, ldt2, OPEN_CLOSED));

            // 空区间（闭开区间同端点）必不含
            assertFalse(ldt1.in(date2, ldt2, CLOSED_OPEN));
            assertFalse(ldt1.in(date2, ldt3, CLOSED_OPEN));
            assertFalse(ldt1.in(date1, ldt1, CLOSED_OPEN));

            Range<DateTime> range = Range.closedOpen(date1, ldt1);
            assertEquals("['2022-08-06 09:10:21', '2022-08-06 09:10:21')", range.toString());
            assertEquals("∅", range.toSimpleString());
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#dtInThisWeekCases")
        @DisplayName("dtInThisWeek：默认周一与自定义周日为一周第一天的口径")
        public void testDtInThisWeek(String label, String dtKey, DayOfWeek firstDay, DayOfWeek targetDay, String expected) {
            DateTime dt = dtFor(dtKey);
            DateTime result = firstDay == null ? dt.dtInThisWeek(targetDay) : dt.dtInThisWeek(firstDay, targetDay);
            assertEquals(expected, result.dtDetail(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#weekBoundCases")
        @DisplayName("first/lastInThisWeek：默认与自定义一周第一天（含跨月/跨年）")
        public void testWeekBound(String label, String dtKey, DayOfWeek firstDay, boolean isLast, String expected) {
            DateTime dt = dtFor(dtKey);
            DateTime result = firstDay == null
                    ? (isLast ? dt.lastInThisWeek() : dt.firstInThisWeek())
                    : (isLast ? dt.lastInThisWeek(firstDay) : dt.firstInThisWeek(firstDay));
            assertEquals(expected, result.dtDetail(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#allDaysInThisWeekCases")
        @DisplayName("allDaysInThisWeek：一周 7 天序列（默认与自定义一周第一天）")
        public void testAllDaysInThisWeek(String label, String dtKey, DayOfWeek firstDay, String expected) {
            DateTime dt = dtFor(dtKey);
            List<DateTime> result = firstDay == null ? dt.allDaysInThisWeek() : dt.allDaysInThisWeek(firstDay);
            assertEquals(expected, result.toString(), label);
        }
    }

    /** 周内判断测试用的基准时刻 */
    private static DateTime dtFor(String key) {
        switch (key) {
            case "dt1":
                return DateTime.parse("2021-12-27 06:01:50", "yyyy-MM-dd HH:mm:ss");  // 星期一
            case "dt2":
                return DateTime.parse("2021-12-29 06:01:50", "yyyy-MM-dd HH:mm:ss");  // 星期三
            case "dt3":
                return DateTime.parse("2022-01-01 06:01:50", "yyyy-MM-dd HH:mm:ss");  // 星期六
            case "dt4":
                return DateTime.parse("2022-01-02 06:01:50", "yyyy-MM-dd HH:mm:ss");  // 星期日
            case "dt5":
                return DateTime.parse("2026-04-02 06:01:50", "yyyy-MM-dd HH:mm:ss");  // 星期四
            case "thu":
                return DateTime.of(LocalDateTime.of(2026, 4, 2, 15, 50, 8));          // 星期四
            case "mon":
                return DateTime.of(LocalDateTime.of(2026, 3, 30, 15, 50, 8));         // 星期一
            default:
                throw new IllegalArgumentException("unknown dt key: " + key);
        }
    }

    static Stream<Arguments> dtInThisWeekCases() {
        return Stream.of(
                // ─────────── 默认周一为一周第一天 ───────────
                Arguments.of("dt1→周二", "dt1", null, DayOfWeek.TUESDAY, "2021-12-28 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt1→周四", "dt1", null, DayOfWeek.THURSDAY, "2021-12-30 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt1→周一", "dt1", null, DayOfWeek.MONDAY, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt1→周日", "dt1", null, DayOfWeek.SUNDAY, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt2→周二", "dt2", null, DayOfWeek.TUESDAY, "2021-12-28 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt2→周四", "dt2", null, DayOfWeek.THURSDAY, "2021-12-30 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt2→周一", "dt2", null, DayOfWeek.MONDAY, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt2→周日", "dt2", null, DayOfWeek.SUNDAY, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt3→周二", "dt3", null, DayOfWeek.TUESDAY, "2021-12-28 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt3→周四", "dt3", null, DayOfWeek.THURSDAY, "2021-12-30 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt3→周一", "dt3", null, DayOfWeek.MONDAY, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt3→周日", "dt3", null, DayOfWeek.SUNDAY, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt4→周二", "dt4", null, DayOfWeek.TUESDAY, "2021-12-28 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt4→周四", "dt4", null, DayOfWeek.THURSDAY, "2021-12-30 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt4→周一", "dt4", null, DayOfWeek.MONDAY, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt4→周日", "dt4", null, DayOfWeek.SUNDAY, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                // ─────────── 自定义周日为一周第一天 ───────────
                Arguments.of("dt1 (周日)→周二", "dt1", DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, "2021-12-28 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt1 (周日)→周四", "dt1", DayOfWeek.SUNDAY, DayOfWeek.THURSDAY, "2021-12-30 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt1 (周日)→周一", "dt1", DayOfWeek.SUNDAY, DayOfWeek.MONDAY, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt1 (周日)→周日", "dt1", DayOfWeek.SUNDAY, DayOfWeek.SUNDAY, "2021-12-26 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt2 (周日)→周二", "dt2", DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, "2021-12-28 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt2 (周日)→周四", "dt2", DayOfWeek.SUNDAY, DayOfWeek.THURSDAY, "2021-12-30 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt2 (周日)→周一", "dt2", DayOfWeek.SUNDAY, DayOfWeek.MONDAY, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt2 (周日)→周日", "dt2", DayOfWeek.SUNDAY, DayOfWeek.SUNDAY, "2021-12-26 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt3 (周日)→周二", "dt3", DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, "2021-12-28 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt3 (周日)→周四", "dt3", DayOfWeek.SUNDAY, DayOfWeek.THURSDAY, "2021-12-30 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt3 (周日)→周一", "dt3", DayOfWeek.SUNDAY, DayOfWeek.MONDAY, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt3 (周日)→周日", "dt3", DayOfWeek.SUNDAY, DayOfWeek.SUNDAY, "2021-12-26 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt4 (周日)→周二（下周）", "dt4", DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, "2022-01-04 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt4 (周日)→周四", "dt4", DayOfWeek.SUNDAY, DayOfWeek.THURSDAY, "2022-01-06 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt4 (周日)→周一", "dt4", DayOfWeek.SUNDAY, DayOfWeek.MONDAY, "2022-01-03 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt4 (周日)→周日", "dt4", DayOfWeek.SUNDAY, DayOfWeek.SUNDAY, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]")
        );
    }

    static Stream<Arguments> weekBoundCases() {
        return Stream.of(
                // ─────────── 默认周一为一周第一天 ───────────
                Arguments.of("dt1 first", "dt1", null, false, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt1 last", "dt1", null, true, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt2 first", "dt2", null, false, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt2 last", "dt2", null, true, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt3 first", "dt3", null, false, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt3 last", "dt3", null, true, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt4 first", "dt4", null, false, "2021-12-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt4 last", "dt4", null, true, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                // ─────────── 自定义周日为一周第一天 ───────────
                Arguments.of("dt1 (周日) first", "dt1", DayOfWeek.SUNDAY, false, "2021-12-26 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt1 (周日) last", "dt1", DayOfWeek.SUNDAY, true, "2022-01-01 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("dt2 (周日) first", "dt2", DayOfWeek.SUNDAY, false, "2021-12-26 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt2 (周日) last", "dt2", DayOfWeek.SUNDAY, true, "2022-01-01 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("dt3 (周日) first", "dt3", DayOfWeek.SUNDAY, false, "2021-12-26 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt3 (周日) last", "dt3", DayOfWeek.SUNDAY, true, "2022-01-01 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("dt4 (周日) first", "dt4", DayOfWeek.SUNDAY, false, "2022-01-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt4 (周日) last", "dt4", DayOfWeek.SUNDAY, true, "2022-01-08 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                // ─────────── dt5（2026-04-02 周四）× 5 种一周第一天 ───────────
                Arguments.of("dt5 (周日) first", "dt5", DayOfWeek.SUNDAY, false, "2026-03-29 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]"),
                Arguments.of("dt5 (周日) last", "dt5", DayOfWeek.SUNDAY, true, "2026-04-04 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("dt5 (周三) first", "dt5", DayOfWeek.WEDNESDAY, false, "2026-04-01 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周三]"),
                Arguments.of("dt5 (周三) last", "dt5", DayOfWeek.WEDNESDAY, true, "2026-04-07 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周二]"),
                Arguments.of("dt5 (周六) first", "dt5", DayOfWeek.SATURDAY, false, "2026-03-28 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周六]"),
                Arguments.of("dt5 (周六) last", "dt5", DayOfWeek.SATURDAY, true, "2026-04-03 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周五]"),
                Arguments.of("dt5 (周五) first", "dt5", DayOfWeek.FRIDAY, false, "2026-03-27 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周五]"),
                Arguments.of("dt5 (周五) last", "dt5", DayOfWeek.FRIDAY, true, "2026-04-02 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周四]"),
                Arguments.of("dt5 (周一) first", "dt5", DayOfWeek.MONDAY, false, "2026-03-30 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周一]"),
                Arguments.of("dt5 (周一) last", "dt5", DayOfWeek.MONDAY, true, "2026-04-05 06:01:50.000000000 [Asia/Shanghai +08:00 GMT+8 周日]")
        );
    }

    static Stream<Arguments> allDaysInThisWeekCases() {
        return Stream.of(
                Arguments.of("dt1 默认周一", "dt1", null,
                        "[2021-12-27 06:01:50.000, 2021-12-28 06:01:50.000, 2021-12-29 06:01:50.000, 2021-12-30 06:01:50.000, " +
                                "2021-12-31 06:01:50.000, 2022-01-01 06:01:50.000, 2022-01-02 06:01:50.000]"),
                Arguments.of("dt2 默认周一", "dt2", null,
                        "[2021-12-27 06:01:50.000, 2021-12-28 06:01:50.000, 2021-12-29 06:01:50.000, 2021-12-30 06:01:50.000, " +
                                "2021-12-31 06:01:50.000, 2022-01-01 06:01:50.000, 2022-01-02 06:01:50.000]"),
                Arguments.of("dt3 默认周一", "dt3", null,
                        "[2021-12-27 06:01:50.000, 2021-12-28 06:01:50.000, 2021-12-29 06:01:50.000, 2021-12-30 06:01:50.000, " +
                                "2021-12-31 06:01:50.000, 2022-01-01 06:01:50.000, 2022-01-02 06:01:50.000]"),
                Arguments.of("dt4 默认周一", "dt4", null,
                        "[2021-12-27 06:01:50.000, 2021-12-28 06:01:50.000, 2021-12-29 06:01:50.000, 2021-12-30 06:01:50.000, " +
                                "2021-12-31 06:01:50.000, 2022-01-01 06:01:50.000, 2022-01-02 06:01:50.000]"),
                Arguments.of("dt1 自定义周日", "dt1", DayOfWeek.SUNDAY,
                        "[2021-12-26 06:01:50.000, 2021-12-27 06:01:50.000, 2021-12-28 06:01:50.000, 2021-12-29 06:01:50.000, " +
                                "2021-12-30 06:01:50.000, 2021-12-31 06:01:50.000, 2022-01-01 06:01:50.000]"),
                Arguments.of("dt2 自定义周日", "dt2", DayOfWeek.SUNDAY,
                        "[2021-12-26 06:01:50.000, 2021-12-27 06:01:50.000, 2021-12-28 06:01:50.000, 2021-12-29 06:01:50.000, " +
                                "2021-12-30 06:01:50.000, 2021-12-31 06:01:50.000, 2022-01-01 06:01:50.000]"),
                Arguments.of("dt3 自定义周日", "dt3", DayOfWeek.SUNDAY,
                        "[2021-12-26 06:01:50.000, 2021-12-27 06:01:50.000, 2021-12-28 06:01:50.000, 2021-12-29 06:01:50.000, " +
                                "2021-12-30 06:01:50.000, 2021-12-31 06:01:50.000, 2022-01-01 06:01:50.000]"),
                Arguments.of("dt4 自定义周日", "dt4", DayOfWeek.SUNDAY,
                        "[2022-01-02 06:01:50.000, 2022-01-03 06:01:50.000, 2022-01-04 06:01:50.000, 2022-01-05 06:01:50.000, " +
                                "2022-01-06 06:01:50.000, 2022-01-07 06:01:50.000, 2022-01-08 06:01:50.000]"),
                Arguments.of("dt5 自定义周三", "dt5", DayOfWeek.WEDNESDAY,
                        "[2026-04-01 06:01:50.000, 2026-04-02 06:01:50.000, 2026-04-03 06:01:50.000, 2026-04-04 06:01:50.000, " +
                                "2026-04-05 06:01:50.000, 2026-04-06 06:01:50.000, 2026-04-07 06:01:50.000]")
        );
    }

    /* ==================================================================================================================
     *                                                      相对时间判断
     * ================================================================================================================== */

    @Nested
    @DisplayName("相对时间判断")
    class RelativeTime {

        @Test
        @DisplayName("now / nowWith：当前时间与带时区/偏移的当前时间")
        public void testNow() {
            DateTime now = DateTime.now();
            DateTime nowWithZone = DateTime.nowWith(TZ.MOSCOW);
            DateTime nowWithOffset = DateTime.nowWith(ZoneOffset.ofHours(-2));

            assertNotNull(now);
            assertNotNull(nowWithZone);
            assertNotNull(nowWithOffset);
            // now 为默认时区
            assertEquals(TZ.DEFAULT_ZONE, now.toZonedDT(null).getZone());
            // nowWith 保留指定的时区/偏移
            assertEquals(TZ.MOSCOW, nowWithZone.toZonedDT(null).getZone());
            assertEquals(ZoneOffset.ofHours(-2), nowWithOffset.toZonedDT(null).getZone());
            assertTrue(now.isToday());
        }

        @Test
        @DisplayName("isToday / isYesterday / isTomorrow 三态互斥")
        public void testIsTodayYesterdayTomorrow() {
            DateTime now = DateTime.of(ZonedDateTime.now(TZ.DEFAULT_ZONE));
            DateTime yesterday = now.minusDays(1);
            DateTime tomorrow = now.plusDays(1);

            assertTrue(now.isToday());
            assertFalse(now.isYesterday());
            assertFalse(now.isTomorrow());
            assertTrue(yesterday.isYesterday());
            assertFalse(yesterday.isToday());
            assertFalse(yesterday.isTomorrow());
            assertTrue(tomorrow.isTomorrow());
            assertFalse(tomorrow.isToday());
            assertFalse(tomorrow.isYesterday());
        }

        @Test
        @DisplayName("isThisWeek / isLastWeek / isNextWeek 三态互斥（含自定义周起始日）")
        public void testIsThisLastNextWeek() {
            DateTime now = DateTime.of(ZonedDateTime.now(TZ.DEFAULT_ZONE));
            DateTime lastWeek = now.minusWeeks(1);
            DateTime nextWeek = now.plusWeeks(1);

            assertTrue(now.isThisWeek());
            assertFalse(now.isLastWeek());
            assertFalse(now.isNextWeek());
            assertTrue(lastWeek.isLastWeek());
            assertFalse(lastWeek.isThisWeek());
            assertFalse(lastWeek.isNextWeek());
            assertTrue(nextWeek.isNextWeek());
            assertFalse(nextWeek.isThisWeek());
            assertFalse(nextWeek.isLastWeek());
            // 自定义周起始日：恰好偏移 7 天必然落在相邻周，两种口径结论一致
            assertTrue(lastWeek.isLastWeek(DayOfWeek.SUNDAY));
            assertTrue(nextWeek.isNextWeek(DayOfWeek.SUNDAY));
            assertFalse(lastWeek.isThisWeek(DayOfWeek.SUNDAY));
        }

        @Test
        @DisplayName("isThisMonth / isLastMonth / isNextMonth 三态互斥")
        public void testIsThisLastNextMonth() {
            DateTime now = DateTime.of(ZonedDateTime.now(TZ.DEFAULT_ZONE));
            DateTime lastMonth = now.minusMonths(1);
            DateTime nextMonth = now.plusMonths(1);

            assertTrue(now.isThisMonth());
            assertFalse(now.isLastMonth());
            assertFalse(now.isNextMonth());
            assertTrue(lastMonth.isLastMonth());
            assertFalse(lastMonth.isThisMonth());
            assertFalse(lastMonth.isNextMonth());
            assertTrue(nextMonth.isNextMonth());
            assertFalse(nextMonth.isThisMonth());
            assertFalse(nextMonth.isLastMonth());
        }

        @Test
        @DisplayName("isThisYear / isLastYear / isNextYear 三态互斥")
        public void testIsThisLastNextYear() {
            DateTime now = DateTime.of(ZonedDateTime.now(TZ.DEFAULT_ZONE));
            DateTime lastYear = now.minusYears(1);
            DateTime nextYear = now.plusYears(1);

            assertTrue(now.isThisYear());
            assertFalse(now.isLastYear());
            assertFalse(now.isNextYear());
            assertTrue(lastYear.isLastYear());
            assertFalse(lastYear.isThisYear());
            assertFalse(lastYear.isNextYear());
            assertTrue(nextYear.isNextYear());
            assertFalse(nextYear.isThisYear());
            assertFalse(nextYear.isLastYear());
        }

        @Test
        @DisplayName("isSameDay / isSameWeek / isSameMonth / isSameYear（含时区语义与自定义周起始日）")
        public void testIsSameDayWeekMonthYear() {
            DateTime dateTime = DateTime.of(LocalDateTime.of(2026, 11, 29, 10, 30, 45));

            /* ---------------- isSameDay ---------------- */
            assertTrue(dateTime.isSameDay(DateTime.of(LocalDateTime.of(2026, 11, 29, 23, 59, 59))));
            assertTrue(dateTime.isSameDay(DateTime.of(LocalDateTime.of(2026, 11, 29, 0, 0, 0))));
            assertFalse(dateTime.isSameDay(DateTime.of(LocalDateTime.of(2026, 11, 28, 10, 30, 45))));
            assertFalse(dateTime.isSameDay(DateTime.of(LocalDateTime.of(2026, 11, 30, 10, 30, 45))));

            // 时区语义：同一时刻、不同时区，本地日期不同则不算同一天
            DateTime dtShanghai = DateTime.of(ZonedDateTime.of(2026, 11, 30, 1, 30, 0, 0, TZ.SHANGHAI));
            DateTime dtUtc = DateTime.of(ZonedDateTime.of(2026, 11, 29, 17, 30, 0, 0, ZoneOffset.UTC));
            // 上海 11-30 01:30 与 UTC 11-29 17:30 是同一时刻
            assertEquals(dtShanghai.toEpochSecond(), dtUtc.toEpochSecond());
            assertFalse(dtShanghai.isSameDay(dtUtc));
            // 本地日期相同（同为 11-29）则算同一天
            DateTime dtShanghaiSame = DateTime.of(ZonedDateTime.of(2026, 11, 29, 10, 30, 0, 0, TZ.SHANGHAI));
            DateTime dtUtcSame = DateTime.of(ZonedDateTime.of(2026, 11, 29, 2, 30, 0, 0, ZoneOffset.UTC));
            assertTrue(dtShanghaiSame.isSameDay(dtUtcSame));

            /* ---------------- isSameWeek（默认周一为一周第一天） ---------------- */
            // 11-23（周一）~ 11-29（周日）同属一周
            assertTrue(dateTime.isSameWeek(DateTime.of(LocalDateTime.of(2026, 11, 28, 10, 0, 0))));
            assertTrue(dateTime.isSameWeek(DateTime.of(LocalDateTime.of(2026, 11, 23, 10, 0, 0))));
            assertFalse(dateTime.isSameWeek(DateTime.of(LocalDateTime.of(2026, 11, 22, 10, 0, 0))));
            assertFalse(dateTime.isSameWeek(DateTime.of(LocalDateTime.of(2026, 11, 30, 10, 0, 0))));
            // 指定周日为一周第一天：11-29（周日）是下周的第一天，与 11-28（周六）不再同周
            assertFalse(dateTime.isSameWeek(DateTime.of(LocalDateTime.of(2026, 11, 28, 10, 0, 0)), DayOfWeek.SUNDAY));
            assertTrue(dateTime.isSameWeek(DateTime.of(LocalDateTime.of(2026, 11, 29, 10, 0, 0)), DayOfWeek.SUNDAY));
            assertTrue(dateTime.isSameWeek(DateTime.of(LocalDateTime.of(2026, 12, 5, 10, 0, 0)), DayOfWeek.SUNDAY));
            assertFalse(dateTime.isSameWeek(DateTime.of(LocalDateTime.of(2026, 12, 6, 10, 0, 0)), DayOfWeek.SUNDAY));

            /* ---------------- isSameMonth / isSameYear ---------------- */
            assertTrue(dateTime.isSameMonth(DateTime.of(LocalDateTime.of(2026, 11, 1, 0, 0, 0))));
            assertTrue(dateTime.isSameMonth(DateTime.of(LocalDateTime.of(2026, 11, 30, 23, 59, 59))));
            assertTrue(dateTime.isSameMonth(DateTime.of(LocalDateTime.of(2026, 11, 30, 23, 59, 59, 1))));
            assertFalse(dateTime.isSameMonth(DateTime.of(LocalDateTime.of(2026, 12, 1, 0, 0, 0))));
            assertFalse(dateTime.isSameMonth(DateTime.of(LocalDateTime.of(2025, 11, 29, 10, 30, 45))));

            assertTrue(dateTime.isSameYear(DateTime.of(LocalDateTime.of(2026, 1, 1, 0, 0, 0))));
            assertTrue(dateTime.isSameYear(DateTime.of(LocalDateTime.of(2026, 12, 31, 23, 59, 59))));
            assertFalse(dateTime.isSameYear(DateTime.of(LocalDateTime.of(2027, 1, 1, 0, 0, 0))));
            assertFalse(dateTime.isSameYear(DateTime.of(LocalDateTime.of(2025, 12, 31, 23, 59, 59))));
        }

        @Test
        @DisplayName("isSame* 系列传 null 抛 NullPointerException")
        public void testIsSameThrow() {
            DateTime dateTime = DateTime.of(LocalDateTime.of(2026, 11, 29, 10, 30, 45));
            assertThrows(NullPointerException.class, () -> dateTime.isSameDay(null));
            assertThrows(NullPointerException.class, () -> dateTime.isSameWeek(null));
            assertThrows(NullPointerException.class, () -> dateTime.isSameWeek(DateTime.now(), null));
            assertThrows(NullPointerException.class, () -> dateTime.isSameMonth(null));
            assertThrows(NullPointerException.class, () -> dateTime.isSameYear(null));
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#nameOfDayOfWeekCases")
        @DisplayName("nameOfDayOfWeek：DateTime 实例的星期名称（TextStyle × Locale）")
        public void testNameOfDayOfWeek(String label, String dtKey, TextStyle style, Locale locale, String expected) {
            DateTime dt = dtFor(dtKey);
            if (style == null && locale == null) {
                assertEquals(expected, dt.nameOfDayOfWeek(), label);
            } else if (style == null) {
                assertEquals(expected, dt.nameOfDayOfWeek(locale), label);
            } else if (locale == null) {
                assertEquals(expected, dt.nameOfDayOfWeek(style), label);
            } else {
                assertEquals(expected, dt.nameOfDayOfWeek(style, locale), label);
            }
        }
    }

    static Stream<Arguments> nameOfDayOfWeekCases() {
        return Stream.of(
                Arguments.of("dt1 默认", "dt1", null, null, "星期一"),
                Arguments.of("dt2 默认", "dt2", null, null, "星期三"),
                Arguments.of("dt3 默认", "dt3", null, null, "星期六"),
                Arguments.of("dt4 默认", "dt4", null, null, "星期日"),
                Arguments.of("dt1 FULL", "dt1", TextStyle.FULL, null, "星期一"),
                Arguments.of("dt2 NARROW", "dt2", TextStyle.NARROW, null, "周三"),
                Arguments.of("dt3 SHORT", "dt3", TextStyle.SHORT, null, "周六"),
                Arguments.of("dt4 NARROW_STANDALONE", "dt4", TextStyle.NARROW_STANDALONE, null, "日"),
                Arguments.of("dt1 FULL + ENGLISH", "dt1", TextStyle.FULL, Locale.ENGLISH, "Monday"),
                Arguments.of("dt2 NARROW + ENGLISH", "dt2", TextStyle.NARROW, Locale.ENGLISH, "W"),
                Arguments.of("dt3 SHORT + ENGLISH", "dt3", TextStyle.SHORT, Locale.ENGLISH, "Sat"),
                Arguments.of("dt4 NARROW_STANDALONE + ENGLISH", "dt4", TextStyle.NARROW_STANDALONE, Locale.ENGLISH, "S")
        );
    }

    /* ==================================================================================================================
     *                                                    周内边界与起止
     * ================================================================================================================== */

    @Nested
    @DisplayName("周内边界与起止")
    class WeekBoundary {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#dtInThisWeekByIndexCases")
        @DisplayName("dtInThisWeek(firstDay, dayIndex)：三种一周第一天 × 序号 1/3/7")
        public void testDtInThisWeek1(String label, String dtKey, DayOfWeek firstDay, int dayIndex, String expected) {
            assertEquals(DateTime.of(expected), dtFor(dtKey).dtInThisWeek(firstDay, dayIndex), label);
        }

        @Test
        @DisplayName("dtInThisWeek(firstDay, dayIndex)：dayIndex=0 抛 OutOfBoundsException")
        public void testDtInThisWeek1Throw() {
            OutOfBoundsException e = assertThrows(OutOfBoundsException.class,
                    () -> dtFor("mon").dtInThisWeek(DayOfWeek.MONDAY, 0));
            assertEquals("数值超出所允许的范围，当前值为：[0]。参数`dayIndex`的取值范围必须为：[1, 7]。", e.getMessage());
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimeTest#dtInThisWeekByDayCases")
        @DisplayName("dtInThisWeek(firstDay, targetDay)：三种一周第一天 × 目标星期")
        public void testDtInThisWeek2(String label, String dtKey, DayOfWeek firstDay, DayOfWeek targetDay, String expected) {
            assertEquals(DateTime.of(expected), dtFor(dtKey).dtInThisWeek(firstDay, targetDay), label);
        }

        @Test
        @DisplayName("startOfHour / endOfHour：小时起止边界（原对象不变，不可变类）")
        public void testStartAndEndOfHour() {
            DateTime dateTime = DateTime.of(LocalDateTime.of(2026, 11, 29, 10, 30, 45, 12300));

            assertEquals("2026-11-29 10:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", dateTime.startOfHour().dtDetail());
            assertEquals("2026-11-29 10:59:59.999999999 [Asia/Shanghai +08:00 GMT+8 周日]", dateTime.endOfHour().dtDetail());
            assertEquals("2026-11-29 10:30:45.000012300 [Asia/Shanghai +08:00 GMT+8 周日]", dateTime.dtDetail());
        }

        @Test
        @DisplayName("startOfWeek / endOfWeek：默认与自定义一周第一天的周起止边界")
        public void testStartAndEndOfWeek() {
            // 2026-11-29 是星期日，默认周一为一周第一天：本周为 11-23（周一）~ 11-29（周日）
            DateTime dateTime = DateTime.of(LocalDateTime.of(2026, 11, 29, 10, 30, 45));

            assertEquals("2026-11-23 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", dateTime.startOfWeek().dtDetail());
            assertEquals("2026-11-29 23:59:59.999999999 [Asia/Shanghai +08:00 GMT+8 周日]", dateTime.endOfWeek().dtDetail());

            // 指定周日为一周第一天：本周为 11-29（周日）~ 12-05（周六）
            assertEquals("2026-11-29 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周日]", dateTime.startOfWeek(DayOfWeek.SUNDAY).dtDetail());
            assertEquals("2026-12-05 23:59:59.999999999 [Asia/Shanghai +08:00 GMT+8 周六]", dateTime.endOfWeek(DayOfWeek.SUNDAY).dtDetail());

            // 指定周三为一周第一天：11-25（周三）~ 12-01（周二）
            assertEquals("2026-11-25 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周三]", dateTime.startOfWeek(DayOfWeek.WEDNESDAY).dtDetail());
            assertEquals("2026-12-01 23:59:59.999999999 [Asia/Shanghai +08:00 GMT+8 周二]", dateTime.endOfWeek(DayOfWeek.WEDNESDAY).dtDetail());
        }
    }

    static Stream<Arguments> dtInThisWeekByIndexCases() {
        return Stream.of(
                // ─────────── 周四（2026-4-2）───────────
                Arguments.of("周四 (周一) 1", "thu", DayOfWeek.MONDAY, 1, "2026-3-30 15:50:8"),
                Arguments.of("周四 (周一) 3", "thu", DayOfWeek.MONDAY, 3, "2026-4-1 15:50:8"),
                Arguments.of("周四 (周一) 7", "thu", DayOfWeek.MONDAY, 7, "2026-4-5 15:50:8"),
                Arguments.of("周四 (周三) 1", "thu", DayOfWeek.WEDNESDAY, 1, "2026-4-1 15:50:8"),
                Arguments.of("周四 (周三) 3", "thu", DayOfWeek.WEDNESDAY, 3, "2026-4-3 15:50:8"),
                Arguments.of("周四 (周三) 7", "thu", DayOfWeek.WEDNESDAY, 7, "2026-4-7 15:50:8"),
                Arguments.of("周四 (周日) 1", "thu", DayOfWeek.SUNDAY, 1, "2026-3-29 15:50:8"),
                Arguments.of("周四 (周日) 3", "thu", DayOfWeek.SUNDAY, 3, "2026-3-31 15:50:8"),
                Arguments.of("周四 (周日) 7", "thu", DayOfWeek.SUNDAY, 7, "2026-4-4 15:50:8"),
                // ─────────── 周一（2026-3-30）───────────
                Arguments.of("周一 (周一) 1", "mon", DayOfWeek.MONDAY, 1, "2026-3-30 15:50:8"),
                Arguments.of("周一 (周一) 3", "mon", DayOfWeek.MONDAY, 3, "2026-4-1 15:50:8"),
                Arguments.of("周一 (周一) 7", "mon", DayOfWeek.MONDAY, 7, "2026-4-5 15:50:8")
        );
    }

    static Stream<Arguments> dtInThisWeekByDayCases() {
        return Stream.of(
                // ─────────── 周四（2026-4-2）───────────
                Arguments.of("周四 (周一)→周一", "thu", DayOfWeek.MONDAY, DayOfWeek.MONDAY, "2026-3-30 15:50:8"),
                Arguments.of("周四 (周一)→周三", "thu", DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, "2026-4-1 15:50:8"),
                Arguments.of("周四 (周一)→周日", "thu", DayOfWeek.MONDAY, DayOfWeek.SUNDAY, "2026-4-5 15:50:8"),
                Arguments.of("周四 (周三)→周三", "thu", DayOfWeek.WEDNESDAY, DayOfWeek.WEDNESDAY, "2026-4-1 15:50:8"),
                Arguments.of("周四 (周三)→周五", "thu", DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, "2026-4-3 15:50:8"),
                Arguments.of("周四 (周三)→周二", "thu", DayOfWeek.WEDNESDAY, DayOfWeek.TUESDAY, "2026-4-7 15:50:8"),
                Arguments.of("周四 (周日)→周日", "thu", DayOfWeek.SUNDAY, DayOfWeek.SUNDAY, "2026-3-29 15:50:8"),
                Arguments.of("周四 (周日)→周二", "thu", DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, "2026-3-31 15:50:8"),
                Arguments.of("周四 (周日)→周六", "thu", DayOfWeek.SUNDAY, DayOfWeek.SATURDAY, "2026-4-4 15:50:8"),
                // ─────────── 周一（2026-3-30）───────────
                Arguments.of("周一 (周一)→周一", "mon", DayOfWeek.MONDAY, DayOfWeek.MONDAY, "2026-3-30 15:50:8"),
                Arguments.of("周一 (周一)→周三", "mon", DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, "2026-4-1 15:50:8"),
                Arguments.of("周一 (周一)→周日", "mon", DayOfWeek.MONDAY, DayOfWeek.SUNDAY, "2026-4-5 15:50:8")
        );
    }

}
