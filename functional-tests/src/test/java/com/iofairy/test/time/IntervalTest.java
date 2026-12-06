package com.iofairy.test.time;

import com.iofairy.time.DateTime;
import com.iofairy.time.Interval;
import com.iofairy.time.SignedInterval;
import com.iofairy.time.TZ;
import com.iofairy.tcf.Try;
import com.iofairy.top.G;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.util.Calendar;
import java.util.Date;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link Interval} / {@link SignedInterval} 的测试：between 六类型输入（正反方向）、
 * addTo/subtractFrom/plusTo/minusFrom 时间运算、plus/minus 间隔运算、
 * toSimpleString / toFullString、calculateApprox 近似换算、unitExact 精确单位换算、format 格式化。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class IntervalTest {

    /* ==============================================================================================================
     *                                                      夹具
     * ============================================================================================================== */

    /**
     * 六类型时刻夹具：from/to 各含 LocalDateTime / Instant / OffsetDateTime / ZonedDateTime / Date / Calendar。<br>
     * Instant 统一按 {@code ZoneOffset.ofHours(8)} 换算，OffsetDateTime/ZonedDateTime 按 {@link TZ#NEW_YORK}，Date/Calendar 按默认时区。
     */
    private static final class Times {
        final LocalDateTime fromLdt, toLdt;
        final Instant fromInstant, toInstant;
        final OffsetDateTime fromOdt, toOdt;
        final ZonedDateTime fromZdt, toZdt;
        final Date fromDate, toDate;
        final Calendar fromCal, toCal;

        private Times(LocalDateTime fromLdt, LocalDateTime toLdt) {
            ZoneOffset zo = ZoneOffset.ofHours(8);
            this.fromLdt = fromLdt;
            this.fromInstant = fromLdt.toInstant(zo);
            this.fromOdt = OffsetDateTime.ofInstant(fromInstant, TZ.NEW_YORK);
            this.fromZdt = ZonedDateTime.ofInstant(fromInstant, TZ.NEW_YORK);
            this.fromDate = Date.from(fromInstant);
            this.fromCal = DateTime.of(fromInstant).toDefaultCalendar();
            this.toLdt = toLdt;
            this.toInstant = toLdt.toInstant(zo);
            this.toOdt = OffsetDateTime.ofInstant(toInstant, TZ.NEW_YORK);
            this.toZdt = ZonedDateTime.ofInstant(toInstant, TZ.NEW_YORK);
            this.toDate = Date.from(toInstant);
            this.toCal = DateTime.of(toInstant).toDefaultCalendar();
        }
    }

    /** 夹具 A：1903-06-15 10:56:43.987656789 → 2020-08-10 03:33:10.987656700 */
    private static Times fixtureA() {
        return new Times(LocalDateTime.of(1903, 6, 15, 10, 56, 43, 987656789),
                LocalDateTime.of(2020, 8, 10, 3, 33, 10, 987656700));
    }

    /** 夹具 B：1903-02-15 10:56:43.987656789 → 2020-04-10 03:33:10.987656700 */
    private static Times fixtureB() {
        return new Times(LocalDateTime.of(1903, 2, 15, 10, 56, 43, 987656789),
                LocalDateTime.of(2020, 4, 10, 3, 33, 10, 987656700));
    }

    /* ==============================================================================================================
     *                                          SignedInterval.between
     * ============================================================================================================== */

    @Nested
    @DisplayName("SignedInterval.between")
    class SignedIntervalBetween {

        @Test
        @DisplayName("between：六类型输入正反方向 + ZDT 组 + addTo/subtractFrom 往返（负 interval 反向补偿）")
        public void testSignedInterval() {
            Times t = fixtureA();
            ZonedDateTime fromZDT = LocalDateTime.of(2022, 2, 10, 3, 0).atZone(TZ.NEW_YORK);
            ZonedDateTime toZDT = LocalDateTime.of(2022, 6, 10, 3, 0).atZone(TZ.NEW_YORK);
            ZonedDateTime fromZDT1 = LocalDateTime.of(1900, 1, 1, 0, 0).atZone(TZ.DEFAULT_ZONE);
            ZonedDateTime toZDT1 = LocalDateTime.of(2009, 7, 6, 0, 0).atZone(TZ.DEFAULT_ZONE);
            assertEquals("2022-02-10 03:00:00.000000000 [America/New_York -05:00 GMT-5 周四]", G.dtDetail(fromZDT));
            assertEquals("2022-06-10 03:00:00.000000000 [America/New_York -04:00 GMT-4 周五]", G.dtDetail(toZDT));
            assertEquals("1900-01-01 00:00:00.000000000 [Asia/Shanghai +08:05 GMT+8:05:43 周一]", G.dtDetail(fromZDT1));
            assertEquals("2009-07-06 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", G.dtDetail(toZDT1));

            SignedInterval si1 = SignedInterval.between(t.fromLdt, t.toLdt);
            SignedInterval si2 = SignedInterval.between(t.fromLdt, t.toInstant);
            SignedInterval si3 = SignedInterval.between(t.fromLdt, t.toOdt);
            SignedInterval si4 = SignedInterval.between(t.fromLdt, t.toZdt);
            SignedInterval si5 = SignedInterval.between(t.toLdt, t.fromLdt);
            SignedInterval si6 = SignedInterval.between(t.toLdt, t.fromInstant);
            SignedInterval si7 = SignedInterval.between(t.toLdt, t.fromOdt);
            SignedInterval si8 = SignedInterval.between(t.toLdt, t.fromZdt);
            SignedInterval si9 = SignedInterval.between(t.fromDate, t.toDate);
            SignedInterval si10 = SignedInterval.between(t.fromCal, t.toCal);
            SignedInterval si11 = SignedInterval.between(t.toDate, t.fromDate);
            SignedInterval si12 = SignedInterval.between(t.toCal, t.fromCal);
            SignedInterval si13 = SignedInterval.between(fromZDT, toZDT);
            SignedInterval si14 = SignedInterval.between(toZDT, fromZDT);
            SignedInterval si15 = SignedInterval.between(fromZDT1, toZDT1);
            SignedInterval si16 = SignedInterval.between(toZDT1, fromZDT1);

            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si4.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si5.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si6.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si7.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si8.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", si9.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", si10.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-27秒0毫秒", si11.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-27秒0毫秒", si12.toString());
            assertEquals("4月0天0时0分0秒0毫秒", si13.toString());
            assertEquals("-4月0天0时0分0秒0毫秒", si14.toString());
            assertEquals("1世纪9年6月5天0时0分0秒0毫秒", si15.toString());
            assertEquals("-1世纪-9年-6月-5天0时0分0秒0毫秒", si16.toString());
            assertTrue(si1.equals(si2));
            assertTrue(si3.equals(si4));
            assertFalse(si1.equals(si5));
            assertTrue(si7.equals(si8));

            Temporal temporal1 = si1.subtractFrom(t.toInstant);
            Temporal temporal2 = si1.addTo(t.fromLdt);
            Temporal temporal3 = si6.subtractFrom(t.fromInstant);
            Temporal temporal4 = si6.addTo(t.toLdt);
            assertEquals("1903-06-14 10:56:43.987", G.dtSimple(temporal1));
            assertEquals("2020-08-10 03:33:10.987", G.dtSimple(temporal2));
            assertEquals("2020-08-09 03:33:10.987", G.dtSimple(temporal3));
            assertEquals("1903-06-15 10:56:43.987", G.dtSimple(temporal4));

            Temporal t1 = si13.subtractFrom(toZDT);
            Temporal t2 = si14.addTo(toZDT);
            Temporal t3 = si15.addTo(fromZDT1);
            Temporal t4 = si16.addTo(toZDT1);
            assertEquals("2022-02-10 03:00:00.000000000 [America/New_York -05:00 GMT-5 周四]", G.dtDetail(t1));
            assertEquals("2022-02-10 03:00:00.000000000 [America/New_York -05:00 GMT-5 周四]", G.dtDetail(t2));
            assertEquals("2009-07-06 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", G.dtDetail(t3));
            assertEquals("1900-01-01 00:00:00.000000000 [Asia/Shanghai +08:05 GMT+8:05:43 周一]", G.dtDetail(t4));
        }

        @Test
        @DisplayName("between：六类型输入正反方向（2 月短月变体，-22 天）+ addTo/subtractFrom 往返")
        public void testSignedInterval1() {
            Times t = fixtureB();
            SignedInterval si1 = SignedInterval.between(t.fromLdt, t.toLdt);
            SignedInterval si2 = SignedInterval.between(t.fromLdt, t.toInstant);
            SignedInterval si3 = SignedInterval.between(t.fromLdt, t.toOdt);
            SignedInterval si4 = SignedInterval.between(t.fromLdt, t.toZdt);
            SignedInterval si5 = SignedInterval.between(t.toLdt, t.fromLdt);
            SignedInterval si6 = SignedInterval.between(t.toLdt, t.fromInstant);
            SignedInterval si7 = SignedInterval.between(t.toLdt, t.fromOdt);
            SignedInterval si8 = SignedInterval.between(t.toLdt, t.fromZdt);
            SignedInterval si9 = SignedInterval.between(t.fromDate, t.toDate);
            SignedInterval si10 = SignedInterval.between(t.fromCal, t.toCal);
            SignedInterval si11 = SignedInterval.between(t.toDate, t.fromDate);
            SignedInterval si12 = SignedInterval.between(t.toCal, t.fromCal);

            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si4.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si5.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si6.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si7.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si8.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", si9.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", si10.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-27秒0毫秒", si11.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-27秒0毫秒", si12.toString());
            assertTrue(si1.equals(si2));
            assertTrue(si3.equals(si4));
            assertFalse(si1.equals(si5));
            assertTrue(si7.equals(si8));

            Temporal temporal1 = si1.subtractFrom(t.toInstant);
            Temporal temporal2 = si1.addTo(t.fromLdt);
            Temporal temporal3 = si6.subtractFrom(t.fromInstant);
            Temporal temporal4 = si6.addTo(t.toLdt);
            assertEquals("1903-02-12 10:56:43.987", G.dtSimple(temporal1));
            assertEquals("2020-04-10 03:33:10.987", G.dtSimple(temporal2));
            assertEquals("2020-04-07 03:33:10.987", G.dtSimple(temporal3));
            assertEquals("1903-02-15 10:56:43.987", G.dtSimple(temporal4));
        }

        @Test
        @DisplayName("between（Temporal 域）+ minusFrom/plusTo：Instant/LocalDateTime/DateTime 强类型返回值")
        public void testSignedInterval2() {
            Times t = fixtureA();
            SignedInterval si1 = SignedInterval.between(t.fromLdt, t.toLdt);
            SignedInterval si2 = SignedInterval.between(t.fromLdt, t.toInstant);
            SignedInterval si3 = SignedInterval.between(t.fromLdt, t.toOdt);
            SignedInterval si4 = SignedInterval.between(t.fromLdt, t.toZdt);
            SignedInterval si5 = SignedInterval.between(t.toLdt, t.fromLdt);
            SignedInterval si6 = SignedInterval.between(t.toLdt, t.fromInstant);
            SignedInterval si7 = SignedInterval.between(t.toLdt, t.fromOdt);
            SignedInterval si8 = SignedInterval.between(t.toLdt, t.fromZdt);
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si4.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si5.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si6.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si7.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si8.toString());

            Instant temporal1 = si1.minusFrom(t.toInstant);
            LocalDateTime temporal2 = si1.plusTo(t.fromLdt);
            Instant temporal3 = si6.minusFrom(t.fromInstant);
            LocalDateTime temporal4 = si6.plusTo(t.toLdt);
            DateTime dt1 = si1.minusFrom(DateTime.of(t.toInstant));
            DateTime dt2 = si1.plusTo(DateTime.of(t.fromLdt));
            DateTime dt3 = si6.minusFrom(DateTime.of(t.fromInstant));
            DateTime dt4 = si6.plusTo(DateTime.of(t.toLdt));
            assertEquals("1903-06-14 10:56:43.987", G.dtSimple(temporal1));
            assertEquals("2020-08-10 03:33:10.987", G.dtSimple(temporal2));
            assertEquals("2020-08-09 03:33:10.987", G.dtSimple(temporal3));
            assertEquals("1903-06-15 10:56:43.987", G.dtSimple(temporal4));
            assertEquals("1903-06-14 10:56:43.987", dt1.toString());
            assertEquals("2020-08-10 03:33:10.987", dt2.toString());
            assertEquals("2020-08-09 03:33:10.987", dt3.toString());
            assertEquals("1903-06-15 10:56:43.987", dt4.toString());
        }

        @Test
        @DisplayName("between（2 月短月变体）+ minusFrom/plusTo 的强类型返回值")
        public void testSignedInterval3() {
            Times t = fixtureB();
            SignedInterval si1 = SignedInterval.between(t.fromLdt, t.toLdt);
            SignedInterval si2 = SignedInterval.between(t.fromLdt, t.toInstant);
            SignedInterval si3 = SignedInterval.between(t.fromLdt, t.toOdt);
            SignedInterval si4 = SignedInterval.between(t.fromLdt, t.toZdt);
            SignedInterval si5 = SignedInterval.between(t.toLdt, t.fromLdt);
            SignedInterval si6 = SignedInterval.between(t.toLdt, t.fromInstant);
            SignedInterval si7 = SignedInterval.between(t.toLdt, t.fromOdt);
            SignedInterval si8 = SignedInterval.between(t.toLdt, t.fromZdt);
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si4.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si5.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si6.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si7.toString());
            assertEquals("-1世纪-17年-1月-22天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si8.toString());

            Instant temporal1 = si1.minusFrom(t.toInstant);
            LocalDateTime temporal2 = si1.plusTo(t.fromLdt);
            Instant temporal3 = si6.minusFrom(t.fromInstant);
            LocalDateTime temporal4 = si6.plusTo(t.toLdt);
            assertEquals("1903-02-12 10:56:43.987", G.dtSimple(temporal1));
            assertEquals("2020-04-10 03:33:10.987", G.dtSimple(temporal2));
            assertEquals("2020-04-07 03:33:10.987", G.dtSimple(temporal3));
            assertEquals("1903-02-15 10:56:43.987", G.dtSimple(temporal4));
        }

        @Test
        @DisplayName("between：DateTime 与原生类型混合输入（Date/Calendar/ZDT 组）")
        public void testSignedIntervalDateTime() {
            Times t = fixtureA();
            DateTime fromDate = DateTime.of(t.fromDate);
            DateTime fromCalendar = DateTime.of(t.fromCal);
            DateTime toDate = DateTime.of(t.toDate);
            DateTime toCalendar = DateTime.of(t.toCal);
            ZonedDateTime fromZDT = LocalDateTime.of(2022, 2, 10, 3, 0).atZone(TZ.NEW_YORK);
            ZonedDateTime toZDT = LocalDateTime.of(2022, 6, 10, 3, 0).atZone(TZ.NEW_YORK);
            ZonedDateTime fromZDT1 = LocalDateTime.of(1900, 1, 1, 0, 0).atZone(TZ.DEFAULT_ZONE);
            ZonedDateTime toZDT1 = LocalDateTime.of(2009, 7, 6, 0, 0).atZone(TZ.DEFAULT_ZONE);
            assertEquals("2022-02-10 03:00:00.000000000 [America/New_York -05:00 GMT-5 周四]", G.dtDetail(fromZDT));
            assertEquals("2022-06-10 03:00:00.000000000 [America/New_York -04:00 GMT-4 周五]", G.dtDetail(toZDT));
            assertEquals("1900-01-01 00:00:00.000000000 [Asia/Shanghai +08:05 GMT+8:05:43 周一]", G.dtDetail(fromZDT1));
            assertEquals("2009-07-06 00:00:00.000000000 [Asia/Shanghai +08:00 GMT+8 周一]", G.dtDetail(toZDT1));

            SignedInterval si1 = SignedInterval.between(DateTime.of(t.fromLdt), t.toLdt);
            SignedInterval si2 = SignedInterval.between(t.fromLdt, DateTime.of(t.toInstant));
            SignedInterval si3 = SignedInterval.between(t.fromLdt, t.toOdt);
            SignedInterval si4 = SignedInterval.between(DateTime.of(t.fromLdt), DateTime.of(t.toZdt));
            SignedInterval si5 = SignedInterval.between(t.toLdt, DateTime.of(t.fromLdt));
            SignedInterval si6 = SignedInterval.between(DateTime.of(t.toLdt), t.fromInstant);
            SignedInterval si7 = SignedInterval.between(t.toLdt, DateTime.of(t.fromOdt));
            SignedInterval si8 = SignedInterval.between(DateTime.of(t.toLdt), DateTime.of(t.fromZdt));
            SignedInterval si9 = SignedInterval.between(fromDate, toDate);
            SignedInterval si10 = SignedInterval.between(fromCalendar, toCalendar);
            SignedInterval si11 = SignedInterval.between(toDate, fromDate);
            SignedInterval si12 = SignedInterval.between(toCalendar, fromCalendar);
            SignedInterval si13 = SignedInterval.between(DateTime.of(fromZDT), toZDT);
            SignedInterval si14 = SignedInterval.between(toZDT, DateTime.of(fromZDT));
            SignedInterval si15 = SignedInterval.between(fromZDT1, toZDT1);
            SignedInterval si16 = SignedInterval.between(DateTime.of(toZDT1), DateTime.of(fromZDT1));

            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", si4.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si5.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si6.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si7.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-26秒-999毫秒-999微秒-911纳秒", si8.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", si9.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", si10.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-27秒0毫秒", si11.toString());
            assertEquals("-1世纪-17年-1月-24天-16时-36分-27秒0毫秒", si12.toString());
            assertEquals("4月0天0时0分0秒0毫秒", si13.toString());
            assertEquals("-4月0天0时0分0秒0毫秒", si14.toString());
            assertEquals("1世纪9年6月5天0时0分0秒0毫秒", si15.toString());
            assertEquals("-1世纪-9年-6月-5天0时0分0秒0毫秒", si16.toString());
        }
    }

    /* ==============================================================================================================
     *                                                Interval.between
     * ============================================================================================================== */

    @Nested
    @DisplayName("Interval.between")
    class IntervalBetween {

        @Test
        @DisplayName("between：六类型输入（无符号绝对值，正反方向同值）+ addTo/subtractFrom 往返")
        public void testInterval() {
            Times t = fixtureA();
            Interval iv1 = Interval.between(t.fromLdt, t.toLdt);
            Interval iv2 = Interval.between(t.fromLdt, t.toInstant);
            Interval iv3 = Interval.between(t.fromLdt, t.toOdt);
            Interval iv4 = Interval.between(t.fromLdt, t.toZdt);
            Interval iv5 = Interval.between(t.toLdt, t.fromLdt);
            Interval iv6 = Interval.between(t.toLdt, t.fromInstant);
            Interval iv7 = Interval.between(t.toLdt, t.fromOdt);
            Interval iv8 = Interval.between(t.toLdt, t.fromZdt);
            Interval iv9 = Interval.between(t.fromDate, t.toDate);
            Interval iv10 = Interval.between(t.fromCal, t.toCal);
            Interval iv11 = Interval.between(t.toDate, t.fromDate);
            Interval iv12 = Interval.between(t.toCal, t.fromCal);

            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv4.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv5.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv6.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv7.toString());
            assertEquals("1世纪17年1月25天17时36分26秒999毫秒999微秒911纳秒", iv8.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv9.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv10.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv11.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv12.toString());
            assertTrue(iv1.equals(iv2));
            assertTrue(iv3.equals(iv4));
            assertTrue(iv1.equals(iv5));
            // 注：iv7 与 iv8 的 toString 差 1 小时（Odt 与 Zdt 路径的取整差异），但内部值相等，equals 为 true
            assertTrue(iv7.equals(iv8));

            Temporal temporal1 = iv1.subtractFrom(t.toInstant);
            Temporal temporal2 = iv1.addTo(t.fromLdt);
            Temporal temporal3 = iv6.subtractFrom(t.fromInstant);
            Temporal temporal4 = iv6.addTo(t.toLdt);
            assertEquals("1903-06-15 10:56:43.987", G.dtSimple(temporal1));
            assertEquals("2020-08-10 03:33:10.987", G.dtSimple(temporal2));
            assertEquals("1786-04-20 18:20:16.987", G.dtSimple(temporal3));
            assertEquals("2137-10-05 20:09:37.987", G.dtSimple(temporal4));
        }

        @Test
        @DisplayName("between：六类型输入（2 月短月变体，无符号绝对值）+ addTo/subtractFrom 往返")
        public void testInterval1() {
            Times t = fixtureB();
            Interval iv1 = Interval.between(t.fromLdt, t.toLdt);
            Interval iv2 = Interval.between(t.fromLdt, t.toInstant);
            Interval iv3 = Interval.between(t.fromLdt, t.toOdt);
            Interval iv4 = Interval.between(t.fromLdt, t.toZdt);
            Interval iv5 = Interval.between(t.toLdt, t.fromLdt);
            Interval iv6 = Interval.between(t.toLdt, t.fromInstant);
            Interval iv7 = Interval.between(t.toLdt, t.fromOdt);
            Interval iv8 = Interval.between(t.toLdt, t.fromZdt);
            Interval iv9 = Interval.between(t.fromDate, t.toDate);
            Interval iv10 = Interval.between(t.fromCal, t.toCal);
            Interval iv11 = Interval.between(t.toDate, t.fromDate);
            Interval iv12 = Interval.between(t.toCal, t.fromCal);

            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv4.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv5.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv6.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv7.toString());
            assertEquals("1世纪17年1月25天17时36分26秒999毫秒999微秒911纳秒", iv8.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv9.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv10.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv11.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv12.toString());
            assertTrue(iv1.equals(iv2));
            assertTrue(iv3.equals(iv4));
            assertTrue(iv1.equals(iv5));
            // 注：iv7 与 iv8 的 toString 差 1 小时（Odt 与 Zdt 路径的取整差异），但内部值相等，equals 为 true
            assertTrue(iv7.equals(iv8));

            Temporal temporal1 = iv1.subtractFrom(t.toInstant);
            Temporal temporal2 = iv1.addTo(t.fromLdt);
            Temporal temporal3 = iv6.subtractFrom(t.fromInstant);
            Temporal temporal4 = iv6.addTo(t.toLdt);
            assertEquals("1903-02-15 10:56:43.987", G.dtSimple(temporal1));
            assertEquals("2020-04-10 03:33:10.987", G.dtSimple(temporal2));
            assertEquals("1785-12-20 18:20:16.987", G.dtSimple(temporal3));
            assertEquals("2137-06-04 20:09:37.987", G.dtSimple(temporal4));
        }

        @Test
        @DisplayName("between（无符号）+ minusFrom/plusTo：负数间隔在无符号 Interval 下按相反方向运算")
        public void testInterval2() {
            Times t = fixtureA();
            Interval iv1 = Interval.between(t.fromLdt, t.toLdt);
            Interval iv2 = Interval.between(t.fromLdt, t.toInstant);
            Interval iv3 = Interval.between(t.fromLdt, t.toOdt);
            Interval iv4 = Interval.between(t.fromLdt, t.toZdt);
            Interval iv5 = Interval.between(t.toLdt, t.fromLdt);
            Interval iv6 = Interval.between(t.toLdt, t.fromInstant);
            Interval iv7 = Interval.between(t.toLdt, t.fromOdt);
            Interval iv8 = Interval.between(t.toLdt, t.fromZdt);
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv4.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv5.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv6.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv7.toString());
            assertEquals("1世纪17年1月25天17时36分26秒999毫秒999微秒911纳秒", iv8.toString());

            Instant temporal1 = iv1.minusFrom(t.toInstant);
            LocalDateTime temporal2 = iv1.plusTo(t.fromLdt);
            Instant temporal3 = iv6.minusFrom(t.fromInstant);
            LocalDateTime temporal4 = iv6.plusTo(t.toLdt);
            assertEquals("1903-06-15 10:56:43.987", G.dtSimple(temporal1));
            assertEquals("2020-08-10 03:33:10.987", G.dtSimple(temporal2));
            assertEquals("1786-04-20 18:20:16.987", G.dtSimple(temporal3));
            assertEquals("2137-10-05 20:09:37.987", G.dtSimple(temporal4));
        }

        @Test
        @DisplayName("between（2 月短月变体，无符号）+ minusFrom/plusTo")
        public void testInterval3() {
            Times t = fixtureB();
            Interval iv1 = Interval.between(t.fromLdt, t.toLdt);
            Interval iv2 = Interval.between(t.fromLdt, t.toInstant);
            Interval iv3 = Interval.between(t.fromLdt, t.toOdt);
            Interval iv4 = Interval.between(t.fromLdt, t.toZdt);
            Interval iv5 = Interval.between(t.toLdt, t.fromLdt);
            Interval iv6 = Interval.between(t.toLdt, t.fromInstant);
            Interval iv7 = Interval.between(t.toLdt, t.fromOdt);
            Interval iv8 = Interval.between(t.toLdt, t.fromZdt);
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv4.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv5.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv6.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv7.toString());
            assertEquals("1世纪17年1月25天17时36分26秒999毫秒999微秒911纳秒", iv8.toString());

            Instant temporal1 = iv1.minusFrom(t.toInstant);
            LocalDateTime temporal2 = iv1.plusTo(t.fromLdt);
            Instant temporal3 = iv6.minusFrom(t.fromInstant);
            LocalDateTime temporal4 = iv6.plusTo(t.toLdt);
            assertEquals("1903-02-15 10:56:43.987", G.dtSimple(temporal1));
            assertEquals("2020-04-10 03:33:10.987", G.dtSimple(temporal2));
            assertEquals("1785-12-20 18:20:16.987", G.dtSimple(temporal3));
            assertEquals("2137-06-04 20:09:37.987", G.dtSimple(temporal4));
        }

        @Test
        @DisplayName("between：DateTime 与原生类型混合输入（Date/Calendar/ZDT 组，无符号绝对值）")
        public void testIntervalDateTime() {
            Times t = fixtureA();
            DateTime fromDate = DateTime.of(t.fromDate);
            DateTime fromCalendar = DateTime.of(t.fromCal);
            DateTime toDate = DateTime.of(t.toDate);
            DateTime toCalendar = DateTime.of(t.toCal);

            Interval iv1 = Interval.between(DateTime.of(t.fromLdt), t.toLdt);
            Interval iv2 = Interval.between(t.fromLdt, DateTime.of(t.toInstant));
            Interval iv3 = Interval.between(t.fromLdt, t.toOdt);
            Interval iv4 = Interval.between(DateTime.of(t.fromLdt), DateTime.of(t.toZdt));
            Interval iv5 = Interval.between(DateTime.of(t.toLdt), DateTime.of(t.fromLdt));
            Interval iv6 = Interval.between(t.toLdt, DateTime.of(t.fromInstant));
            Interval iv7 = Interval.between(DateTime.of(t.toLdt), t.fromOdt);
            Interval iv8 = Interval.between(t.toLdt, t.fromZdt);
            Interval iv9 = Interval.between(fromDate, toDate);
            Interval iv10 = Interval.between(fromCalendar, toCalendar);
            Interval iv11 = Interval.between(toDate, fromDate);
            Interval iv12 = Interval.between(toCalendar, fromCalendar);

            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv1.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv2.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv3.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv4.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv5.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv6.toString());
            assertEquals("1世纪17年1月25天16时36分26秒999毫秒999微秒911纳秒", iv7.toString());
            assertEquals("1世纪17年1月25天17时36分26秒999毫秒999微秒911纳秒", iv8.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv9.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv10.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv11.toString());
            assertEquals("1世纪17年1月25天16时36分27秒0毫秒", iv12.toString());
        }

        @Test
        @DisplayName("between：DateTime.parse 1900 年 LMT 偏移（Date bug 语义）与 OffsetDateTime 组合 + plusTo/minusFrom 往返")
        public void testInterval4() {
            ZonedDateTime fromZDT = LocalDateTime.of(2022, 2, 10, 3, 0).atZone(TZ.NEW_YORK);
            ZonedDateTime toZDT = LocalDateTime.of(2022, 6, 10, 3, 0).atZone(TZ.NEW_YORK);
            DateTime dateDT = DateTime.of(Try.tcf(() -> new SimpleDateFormat("yyyy-MM-dd").parse("1900-1-1"), false));
            DateTime fromDT1 = DateTime.parse("1900-1-1");
            DateTime toDT1 = DateTime.of(LocalDateTime.of(2009, 7, 6, 0, 0).atZone(TZ.DEFAULT_ZONE));
            OffsetDateTime fromODT2 = LocalDateTime.of(1900, 1, 1, 0, 0).atOffset(ZoneOffset.of("+08:05"));
            ZonedDateTime toZDT2 = LocalDateTime.of(2009, 7, 6, 0, 0).atZone(TZ.DEFAULT_ZONE);
            LocalDateTime fromLocalDateTime = LocalDateTime.of(1903, 2, 15, 10, 56, 43, 987656789);
            Instant fromInstant = fromLocalDateTime.toInstant(ZoneOffset.ofHours(8));
            ZonedDateTime fromZonedDateTime = ZonedDateTime.ofInstant(fromInstant, TZ.NEW_YORK);
            LocalDateTime toLocalDateTime = LocalDateTime.of(2020, 4, 10, 3, 33, 10, 987656700);

            Interval iv1 = Interval.between(fromZDT, toZDT);
            Interval iv2 = Interval.between(fromDT1, toDT1);
            Interval iv3 = Interval.between(toZDT2, fromODT2);
            Interval iv4 = Interval.between(toLocalDateTime, fromZonedDateTime);

            assertEquals("4月0天0时0分0秒0毫秒", iv1.toString());
            assertEquals("1世纪9年6月5天0时0分0秒0毫秒", iv2.toString());
            assertEquals("1世纪9年6月5天0时5分0秒0毫秒", iv3.toString());
            assertEquals("1世纪17年1月25天17时36分26秒999毫秒999微秒911纳秒", iv4.toString());

            Temporal toDate1 = iv1.addTo(fromZDT);
            DateTime toDate2 = iv2.plusTo(fromDT1);
            Temporal toDate3 = iv3.addTo(fromODT2);
            Temporal toDate4 = iv4.addTo(fromZonedDateTime);
            Temporal fromDate1 = iv1.subtractFrom(toZDT);
            DateTime fromDate2 = iv2.minusFrom(toDT1);
            Temporal fromDate3 = iv3.subtractFrom(toZDT2);
            Temporal fromDate4 = iv4.subtractFrom(toLocalDateTime);
            assertEquals("2022-06-10T03:00-04:00[America/New_York]", toDate1.toString());
            assertEquals("2009-07-06 00:00:00.000", toDate2.toString());
            assertEquals("2009-07-06T00:05+08:05", toDate3.toString());
            assertEquals("2020-04-09T15:33:10.987656700-04:00[America/New_York]", toDate4.toString());
            assertEquals("2022-02-10T03:00-05:00[America/New_York]", fromDate1.toString());
            assertEquals("1900-01-01 00:00:00.000", fromDate2.toString());
            assertEquals("1899-12-30T23:55+08:05:43[Asia/Shanghai]", fromDate3.toString());
            assertEquals("1903-02-15T09:56:43.987656789", fromDate4.toString());
        }
    }

    /* ==============================================================================================================
     *                                            plus / minus / addTo / subtractFrom
     * ============================================================================================================== */

    @Nested
    @DisplayName("plus / minus / addTo / subtractFrom")
    class PlusMinus {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.IntervalTest#signedIntervalPlusMinusCases")
        @DisplayName("SignedInterval.of/ofMonths 工厂与 plus/minus 间隔运算（toString + toSimpleString）")
        public void testSignedIntervalPlusMinus(String label, SignedInterval si, String expectedFull, String expectedSimple) {
            assertEquals(expectedFull, si.toString(), label);
            assertEquals(expectedSimple, si.toSimpleString(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.IntervalTest#intervalPlusMinusCases")
        @DisplayName("Interval.of/ofMonths 工厂与 plus/minus 间隔运算（toString + toSimpleString）")
        public void testIntervalPlusMinus(String label, Interval interval, String expectedFull, String expectedSimple) {
            assertEquals(expectedFull, interval.toString(), label);
            assertEquals(expectedSimple, interval.toSimpleString(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.IntervalTest#datePlusMinusCases")
        @DisplayName("addTo/subtractFrom：Date/Calendar 基准上 ±5 天（含负 interval 反向补偿）")
        public void testDatePlusMinus(String label, String baseKey, String opKey, String expected) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date date = Try.tcf(() -> sdf.parse("2022-03-02 10:00:00"), false);
            Calendar calendar = DateTime.of(date).toDefaultCalendar();
            SignedInterval si1 = SignedInterval.ofDays(5);
            SignedInterval si2 = SignedInterval.ofDays(-5);
            Interval interval = Interval.ofDays(5);
            boolean isDate = "date".equals(baseKey);
            Object result;
            switch (opKey) {
                case "si1.add":
                    result = isDate ? si1.addTo(date) : si1.addTo(calendar);
                    break;
                case "si2.add":
                    result = isDate ? si2.addTo(date) : si2.addTo(calendar);
                    break;
                case "iv.add":
                    result = isDate ? interval.addTo(date) : interval.addTo(calendar);
                    break;
                case "si1.sub":
                    result = isDate ? si1.subtractFrom(date) : si1.subtractFrom(calendar);
                    break;
                case "si2.sub":
                    result = isDate ? si2.subtractFrom(date) : si2.subtractFrom(calendar);
                    break;
                case "iv.sub":
                    result = isDate ? interval.subtractFrom(date) : interval.subtractFrom(calendar);
                    break;
                default:
                    throw new IllegalArgumentException("unknown op: " + opKey);
            }
            String actual = result instanceof Date ? G.dtSimple((Date) result) : G.dtSimple((Calendar) result);
            assertEquals(expected, actual, label);
        }

        @Test
        @DisplayName("Interval.of 多参数构造与 minus、非法负参数抛 IllegalArgumentException")
        public void testIntervalPlus() {
            SignedInterval signedInterval = SignedInterval.of(0, 0, 1, -2, 530, -61);
            SignedInterval minusSI = signedInterval.minus(new SignedInterval(0, 0, 0, 2, -13, 2));
            Interval interval = Interval.of(0, 0, 1, -2, 530, -61);
            Interval minusInterval = interval.minus(new Interval(0, 0, 0, 2, -13, 2));
            assertEquals("1天6时48分59秒0毫秒", signedInterval.toString());
            assertEquals("1天5时1分57秒0毫秒", minusSI.toString());
            assertEquals("1天6时48分59秒0毫秒", interval.toString());
            assertEquals("1天5时1分57秒0毫秒", minusInterval.toString());

            IllegalArgumentException e1 = assertThrows(IllegalArgumentException.class, () -> Interval.ofHours(-8));
            assertEquals("Interval构造函数的所有参数都必须 ≥ 0! ", e1.getMessage());
            IllegalArgumentException e2 = assertThrows(IllegalArgumentException.class, () -> Interval.of(-1, 10, 1));
            assertEquals("Interval构造函数的所有参数都必须 ≥ 0! ", e2.getMessage());
        }
    }

    /* ==============================================================================================================
     *                                      格式化与换算（toSimpleString / calculateApprox / unitExact / format）
     * ============================================================================================================== */

    @Nested
    @DisplayName("格式化与换算")
    class FormatAndCalc {

        @Test
        @DisplayName("toSimpleString：省略 0 值单位")
        public void testToSimpleString() {
            assertEquals("1年1时6分50秒", SignedInterval.of(1, 0, 0, 1, -2, 530, 0).toSimpleString());
            assertEquals("1年3天58分900毫秒", Interval.of(1, 0, 3, 1, -2, 0, 900).toSimpleString());
        }

        @Test
        @DisplayName("calculateApprox：近似换算及 getApproxDays/getApproxMonths/getApproxNanos")
        public void testCalculateApprox() {
            SignedInterval signedInterval = SignedInterval.of(-2, 1, -240, 1, 1, -2, 530, 1, 2, 1);
            Interval interval = Interval.of(1, 3, 1, 3, 200, -650, 0, 900, 2, 2);
            assertEquals("-2世纪1年-240月1天1时6分50秒1毫秒2微秒1纳秒", signedInterval.toSimpleString());
            assertEquals("1世纪3年1月3天189时10分900毫秒2微秒2纳秒", interval.toSimpleString());

            SignedInterval signedInterval1 = signedInterval.calculateApprox();
            Interval interval1 = interval.calculateApprox();
            assertEquals("-2世纪1年-240月1天1时6分50秒1毫秒2微秒1纳秒\n" +
                    "相当于：\n" +
                    "● -218 年(近似值)\n" +
                    "● -2627 月(近似值)\n" +
                    "● -11426 周(近似值)\n" +
                    "● -79987 天(近似值)\n" +
                    "● -1919689 时(近似值)\n" +
                    "● -115181367 分(近似值)\n" +
                    "● -6910882077 秒(近似值)\n" +
                    "● -6910882077998 毫秒(近似值)\n" +
                    "● -6910882077998997 微秒(近似值)\n" +
                    "● -6910882077998997999 纳秒(近似值)", signedInterval1.toFullString());
            assertEquals("1世纪3年1月3天189时10分0秒900毫秒2微秒2纳秒\n" +
                    "相当于：\n" +
                    "● 103 年(近似值)\n" +
                    "● 1237 月(近似值)\n" +
                    "● 5380 周(近似值)\n" +
                    "● 37661 天(近似值)\n" +
                    "● 903871 时(近似值)\n" +
                    "● 54232266 分(近似值)\n" +
                    "● 3253936002 秒(近似值)\n" +
                    "● 3253936002900 毫秒(近似值)\n" +
                    "● 3253936002900002 微秒(近似值)\n" +
                    "● 3253936002900002002 纳秒(近似值)", interval1.toFullString());
            assertEquals(-79987, signedInterval1.getApproxDays());
            assertEquals(1237, interval1.getApproxMonths());
            assertEquals(-6910882077998997999L, signedInterval1.getApproxNanos().longValue());
            assertEquals(3253936002900002002L, interval1.getApproxNanos().longValue());
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.IntervalTest#unitExactCases")
        @DisplayName("unitExact/unitExactString：按时间单位精确换算（默认 3 位与指定 scale）")
        public void testUnitExact(String label, Object obj, ChronoUnit unit, Integer scale, boolean exactNumber, Object expected) {
            double num;
            String str;
            if (obj instanceof SignedInterval) {
                SignedInterval si = (SignedInterval) obj;
                num = scale == null ? si.unitExact(unit) : si.unitExact(unit, scale);
                str = scale == null ? si.unitExactString(unit) : si.unitExactString(unit, scale);
            } else {
                Interval iv = (Interval) obj;
                num = scale == null ? iv.unitExact(unit) : iv.unitExact(unit, scale);
                str = scale == null ? iv.unitExactString(unit) : iv.unitExactString(unit, scale);
            }
            if (expected instanceof String) assertEquals(expected, str, label);
            else assertEquals(((Number) expected).doubleValue(), num, label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.IntervalTest#formatCases")
        @DisplayName("format：c/y/M/d 占位符、t 前缀近似值与字面量引号")
        public void testFormat(String label, Object obj, String pattern, String expected) {
            String actual = obj instanceof SignedInterval
                    ? ((SignedInterval) obj).format(pattern)
                    : ((Interval) obj).format(pattern);
            assertEquals(expected, actual, label);
        }
    }

    /* ==============================================================================================================
     *                                                      Provider
     * ============================================================================================================== */

    static Stream<Arguments> signedIntervalPlusMinusCases() {
        SignedInterval si01 = SignedInterval.of(3, ChronoUnit.DAYS);
        SignedInterval si02 = SignedInterval.of(-2, ChronoUnit.DAYS);
        SignedInterval si03 = SignedInterval.ofMonths(2);
        SignedInterval si04 = SignedInterval.ofMonths(-5);
        return Stream.of(
                Arguments.of("of(3, DAYS)", si01, "3天0时0分0秒0毫秒", "3天"),
                Arguments.of("of(-2, DAYS)", si02, "-2天0时0分0秒0毫秒", "-2天"),
                Arguments.of("ofMonths(2)", si03, "2月0天0时0分0秒0毫秒", "2月"),
                Arguments.of("ofMonths(-5)", si04, "-5月0天0时0分0秒0毫秒", "-5月"),
                Arguments.of("si01.plus(si03)", si01.plus(si03), "2月3天0时0分0秒0毫秒", "2月3天"),
                Arguments.of("si01.plus(si04)", si01.plus(si04), "-5月3天0时0分0秒0毫秒", "-5月3天"),
                Arguments.of("si02.plus(5, DAYS)", si02.plus(5, ChronoUnit.DAYS), "3天0时0分0秒0毫秒", "3天"),
                Arguments.of("si03.plus(-5, MONTHS)", si03.plus(-5, ChronoUnit.MONTHS), "-3月0天0时0分0秒0毫秒", "-3月"),
                Arguments.of("si04.plus(2, YEARS)", si04.plus(2, ChronoUnit.YEARS), "2年-5月0天0时0分0秒0毫秒", "2年-5月"),
                Arguments.of("si04.plus(6, MONTHS)", si04.plus(6, ChronoUnit.MONTHS), "1月0天0时0分0秒0毫秒", "1月"),
                Arguments.of("si04.plus(2, MONTHS)", si04.plus(2, ChronoUnit.MONTHS), "-3月0天0时0分0秒0毫秒", "-3月"),
                Arguments.of("si03.minus(5, MONTHS)", si03.minus(5, ChronoUnit.MONTHS), "-3月0天0时0分0秒0毫秒", "-3月"),
                Arguments.of("si04.minus(-2, YEARS)", si04.minus(-2, ChronoUnit.YEARS), "2年-5月0天0时0分0秒0毫秒", "2年-5月"),
                Arguments.of("si04.minus(-6, MONTHS)", si04.minus(-6, ChronoUnit.MONTHS), "1月0天0时0分0秒0毫秒", "1月"),
                Arguments.of("si04.minus(-2, MONTHS)", si04.minus(-2, ChronoUnit.MONTHS), "-3月0天0时0分0秒0毫秒", "-3月")
        );
    }

    static Stream<Arguments> intervalPlusMinusCases() {
        Interval iv01 = Interval.of(3, ChronoUnit.DAYS);
        Interval iv03 = Interval.ofMonths(2);
        Interval iv04 = Interval.ofMonths(5);
        return Stream.of(
                Arguments.of("of(3, DAYS)", iv01, "3天0时0分0秒0毫秒", "3天"),
                Arguments.of("ofMonths(2)", iv03, "2月0天0时0分0秒0毫秒", "2月"),
                Arguments.of("ofMonths(5)", iv04, "5月0天0时0分0秒0毫秒", "5月"),
                Arguments.of("iv01.plus(iv03)", iv01.plus(iv03), "2月3天0时0分0秒0毫秒", "2月3天"),
                Arguments.of("iv01.plus(iv04)", iv01.plus(iv04), "5月3天0时0分0秒0毫秒", "5月3天"),
                Arguments.of("iv04.plus(2, YEARS)", iv04.plus(2, ChronoUnit.YEARS), "2年5月0天0时0分0秒0毫秒", "2年5月"),
                Arguments.of("iv04.plus(6, MONTHS)", iv04.plus(6, ChronoUnit.MONTHS), "11月0天0时0分0秒0毫秒", "11月"),
                Arguments.of("iv04.plus(-2, MONTHS)", iv04.plus(-2, ChronoUnit.MONTHS), "3月0天0时0分0秒0毫秒", "3月"),
                Arguments.of("iv03.minus(-5, MONTHS)", iv03.minus(-5, ChronoUnit.MONTHS), "7月0天0时0分0秒0毫秒", "7月"),
                Arguments.of("iv04.minus(2, MONTHS)", iv04.minus(2, ChronoUnit.MONTHS), "3月0天0时0分0秒0毫秒", "3月")
        );
    }

    static Stream<Arguments> datePlusMinusCases() {
        String add5 = "2022-03-07 10:00:00.000";
        String sub5 = "2022-02-25 10:00:00.000";
        return Stream.of(
                Arguments.of("Date +5天（SignedInterval.ofDays）", "date", "si1.add", add5),
                Arguments.of("Date +(-5)天（SignedInterval.ofDays(-5)）", "date", "si2.add", sub5),
                Arguments.of("Date +5天（Interval.ofDays）", "date", "iv.add", add5),
                Arguments.of("Date -5天（SignedInterval.ofDays）", "date", "si1.sub", sub5),
                Arguments.of("Date -(-5)天（SignedInterval.ofDays(-5)）", "date", "si2.sub", add5),
                Arguments.of("Date -5天（Interval.ofDays）", "date", "iv.sub", sub5),
                Arguments.of("Calendar +5天（SignedInterval.ofDays）", "calendar", "si1.add", add5),
                Arguments.of("Calendar +(-5)天（SignedInterval.ofDays(-5)）", "calendar", "si2.add", sub5),
                Arguments.of("Calendar +5天（Interval.ofDays）", "calendar", "iv.add", add5),
                Arguments.of("Calendar -5天（SignedInterval.ofDays）", "calendar", "si1.sub", sub5),
                Arguments.of("Calendar -(-5)天（SignedInterval.ofDays(-5)）", "calendar", "si2.sub", add5),
                Arguments.of("Calendar -5天（Interval.ofDays）", "calendar", "iv.sub", sub5)
        );
    }

    static Stream<Arguments> unitExactCases() {
        SignedInterval signedInterval = SignedInterval.of(-1, -23, 1, 1, -2, 530, 1);
        Interval interval = Interval.of(3, 1, 3, 200, -650, 45, 900);
        Interval interval1 = Interval.between(DateTime.of("2025-05-31 10:06:24"), DateTime.of("2025-05-31 8:10:11"));
        return Stream.of(
                Arguments.of("SI 年（默认 3 位）", signedInterval, ChronoUnit.YEARS, null, true, -2.914),
                Arguments.of("SI 年（5 位）", signedInterval, ChronoUnit.YEARS, 5, true, -2.9138),
                Arguments.of("SI 月（默认 3 位）", signedInterval, ChronoUnit.MONTHS, null, false, "-34.966"),
                Arguments.of("SI 月（6 位）", signedInterval, ChronoUnit.MONTHS, 6, false, "-34.96562"),
                Arguments.of("SI 天（默认 3 位）", signedInterval, ChronoUnit.DAYS, null, false, "-1064.244"),
                Arguments.of("SI 天（6 位）", signedInterval, ChronoUnit.DAYS, 6, false, "-1064.244213"),
                Arguments.of("IV 月（默认 3 位）", interval, ChronoUnit.MONTHS, null, true, 37.358),
                Arguments.of("IV 月（5 位）", interval, ChronoUnit.MONTHS, 5, true, 37.35754),
                Arguments.of("IV 天（默认 3 位）", interval, ChronoUnit.DAYS, null, false, "1137.047"),
                Arguments.of("IV 天（6 位）", interval, ChronoUnit.DAYS, 6, false, "1137.046851"),
                Arguments.of("IV 时（默认 3 位）", interval, ChronoUnit.HOURS, null, false, "27289.124"),
                Arguments.of("IV 时（6 位）", interval, ChronoUnit.HOURS, 6, false, "27289.124417"),
                Arguments.of("IV1 时（默认 3 位）", interval1, ChronoUnit.HOURS, null, true, 1.937),
                Arguments.of("IV1 时（2 位）", interval1, ChronoUnit.HOURS, 2, true, 1.94),
                Arguments.of("IV1 分（默认 3 位）", interval1, ChronoUnit.MINUTES, null, false, "116.217"),
                Arguments.of("IV1 分（6 位）", interval1, ChronoUnit.MINUTES, 6, false, "116.216667"),
                Arguments.of("IV1 秒（默认 3 位）", interval1, ChronoUnit.SECONDS, null, false, "6973"),
                Arguments.of("IV1 秒（6 位）", interval1, ChronoUnit.SECONDS, 6, false, "6973")
        );
    }

    static Stream<Arguments> formatCases() {
        SignedInterval signedInterval = SignedInterval.of(-1, 1, -240, 1, 1, -2, 530, 1, 2, 1);
        Interval interval = Interval.of(1, 3, 1, 3, 200, -650, 0, 900, 2, 2);
        return Stream.of(
                Arguments.of("SI：c/y/M/d 占位符", signedInterval, "c'c' y年 M'M' d天", "-1c 1年 -240M 1天"),
                Arguments.of("IV：c/y/M/d 占位符", interval, "c'c' y年 M'M' d天", "1c 3年 1M 3天"),
                Arguments.of("SI：t 前缀近似值", signedInterval, "ty'y'ear's' tM2'm'onth's' td3'd' tH小时",
                        "-118years -1427.97months -43462.811d -1043107小时"),
                Arguments.of("IV：t 前缀近似值", interval, "ty'y'ear's' tM2'm'onth's' td3'd' tH小时",
                        "103years 1237.36months 37661.296d 903871小时"),
                Arguments.of("SI：字面量引号包裹占位符", signedInterval, "'c c'", "'-1 -1'")
        );
    }
}
