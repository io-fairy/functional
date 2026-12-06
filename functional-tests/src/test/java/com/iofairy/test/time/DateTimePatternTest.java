package com.iofairy.test.time;

import com.iofairy.time.DateTimePattern;
import com.iofairy.tcf.Try;
import com.iofairy.top.G;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * DateTimePattern 两个推理器的测试：<br>
 * {@code forSDF} 推理 SimpleDateFormat pattern；{@code forDTF} 推理 DateTimeFormatter pattern（语法更严格，支持可选段与时区段）。
 * <p>
 * 每条用例均为"推理 + 往返解析"两段断言：先断言推理出的 pattern，再用该 pattern 解析原样本并统一格式重打，
 * <p>
 * ⚠ 经典陷阱（写用例时须牢记）：同一个 {@code ".6"}，
 * 按 forSDF 模式 {@code yyyy/MM/dd HH:mm:ss.SSS} 解析为 <b>.006</b>（SDF 的 SSS 右对齐截取），
 * 按 forDTF 模式 {@code y/M/d H:m:s[.SSS][.SS][.S]} 解析为 <b>.600</b>（DTF 分数段左填充）。
 * 两个解析器混用时不能套用彼此的期望值。
 *
 * @author GG
 * @version 2.0
 */
public class DateTimePatternTest {

    /* ==================================================================================================================
     *                                                     forSDF
     * ================================================================================================================== */

    static Stream<Arguments> forSdfCases() {
        return Stream.of(
                // ─────────── 中文单位 ───────────
                Arguments.of("中文单位：全字段（时）", "2020年1月2日6时6分6秒6毫秒",
                        "yyyy年MM月dd日HH时mm分ss秒SSS毫秒", "2020-01-02 06:06:06.006"),
                Arguments.of("中文单位：无年份（时）", "1月2日6时6分6秒6毫秒",
                        "MM月dd日HH时mm分ss秒SSS毫秒", "1970-01-02 06:06:06.006"),
                Arguments.of("中文单位：到秒", "2020年1月2日6时6分6秒",
                        "yyyy年MM月dd日HH时mm分ss秒", "2020-01-02 06:06:06.000"),
                Arguments.of("中文单位：点字单位", "2020年1月2日6点6分",
                        "yyyy年MM月dd日HH点mm分", "2020-01-02 06:06:00.000"),
                Arguments.of("中文单位：仅日期（单位数）", "2020年1月2日",
                        "yyyy年MM月dd日", "2020-01-02 00:00:00.000"),
                Arguments.of("中文单位：仅日期（零填充）", "2020年01月02日",
                        "yyyy年MM月dd日", "2020-01-02 00:00:00.000"),
                Arguments.of("中文单位：无年份（时）", "1月2日6时6分6秒6毫秒",
                        "MM月dd日HH时mm分ss秒SSS毫秒", "1970-01-02 06:06:06.006"),
                Arguments.of("中文单位：无年份（点）", "1月2日6点6分6秒6毫秒",
                        "MM月dd日HH点mm分ss秒SSS毫秒", "1970-01-02 06:06:06.006"),
                // ─────────── 分隔符日期时间 ───────────
                Arguments.of("点分隔符：三位年份容忍", "999.1.2 6:6:6.6",
                        "yyyy.MM.dd HH:mm:ss.SSS", "0999-01-02 06:06:06.006"),
                Arguments.of("横杠分隔符", "2020-1-2 6:6:6.6",
                        "yyyy-MM-dd HH:mm:ss.SSS", "2020-01-02 06:06:06.006"),
                Arguments.of("斜杠分隔符", "2020/1/2 6:6:6.6",
                        "yyyy/MM/dd HH:mm:ss.SSS", "2020-01-02 06:06:06.006"),
                Arguments.of("横杠分隔符：零填充全宽", "2020-01-02 06:06:06",
                        "yyyy-MM-dd HH:mm:ss", "2020-01-02 06:06:06.000"),
                Arguments.of("横杠分隔符：三位年份", "999-1-2 6:6:6",
                        "yyyy-MM-dd HH:mm:ss", "0999-01-02 06:06:06.000"),
                Arguments.of("点分隔符：无年份", "01.2 6:6:6.6",
                        "MM.dd HH:mm:ss.SSS", "1970-01-02 06:06:06.006"),
                Arguments.of("横杠分隔符：无年份", "01-2 6:6:6.6",
                        "MM-dd HH:mm:ss.SSS", "1970-01-02 06:06:06.006"),
                Arguments.of("仅分秒：单位数毫秒", "6:6.6",
                        "mm:ss.SSS", "1970-01-01 00:06:06.006"),
                Arguments.of("仅分秒：三位毫秒", "6:6.655",
                        "mm:ss.SSS", "1970-01-01 00:06:06.655"),
                Arguments.of("仅时间：零填充", "06:06:6",
                        "HH:mm:ss", "1970-01-01 06:06:06.000"),
                Arguments.of("仅时间：单位数", "6:6:6",
                        "HH:mm:ss", "1970-01-01 06:06:06.000"),
                // ─────────── 紧凑数字 ───────────
                Arguments.of("紧凑数字：17 位带毫秒", "20200102060606006",
                        "yyyyMMddHHmmssSSS", "2020-01-02 06:06:06.006"),
                Arguments.of("紧凑数字：14 位", "20200102060606",
                        "yyyyMMddHHmmss", "2020-01-02 06:06:06.000"),
                // ─────────── 仅日期 ───────────
                Arguments.of("仅年份：三位年份", "999",
                        "yyyy", "0999-01-01 00:00:00.000"),
                Arguments.of("仅年份：四位年份", "2020",
                        "yyyy", "2020-01-01 00:00:00.000"),
                Arguments.of("日期：零填充横杠", "2020-01-02",
                        "yyyy-MM-dd", "2020-01-02 00:00:00.000"),
                Arguments.of("日期：三位年份横杠", "999-1-2",
                        "yyyy-MM-dd", "0999-01-02 00:00:00.000"),
                Arguments.of("日期：零填充点", "2020.01.02",
                        "yyyy.MM.dd", "2020-01-02 00:00:00.000"),
                Arguments.of("日期：三位年份点", "999.1.2",
                        "yyyy.MM.dd", "0999-01-02 00:00:00.000"),
                Arguments.of("日期：单位数点", "1.2",
                        "MM.dd", "1970-01-02 00:00:00.000"),
                Arguments.of("日期：零填充点", "01.02",
                        "MM.dd", "1970-01-02 00:00:00.000"),
                // ─────────── ISO 'T' 分隔 ───────────
                Arguments.of("ISO T：紧凑日期时间", "19990807T100501",
                        "yyyyMMdd'T'HHmmss", "1999-08-07 10:05:01.000"),
                Arguments.of("ISO T：斜杠 + 毫秒", "2020/1/2T6:06:6.6",
                        "yyyy/MM/dd'T'HH:mm:ss.SSS", "2020-01-02 06:06:06.006"),
                Arguments.of("ISO T：斜杠 + 三位年份", "999/1/2T6:6:06.6",
                        "yyyy/MM/dd'T'HH:mm:ss.SSS", "0999-01-02 06:06:06.006"),
                Arguments.of("ISO T：横杠 + 毫秒", "2020-1-2T6:06:6.6",
                        "yyyy-MM-dd'T'HH:mm:ss.SSS", "2020-01-02 06:06:06.006"),
                Arguments.of("ISO T：横杠 + 三位年份", "999-1-2T6:06:6.6",
                        "yyyy-MM-dd'T'HH:mm:ss.SSS", "0999-01-02 06:06:06.006"),
                Arguments.of("ISO T：点 + 两位毫秒（.96 解析为 .096）", "2020.1.2T16:6:6.96",
                        "yyyy.MM.dd'T'HH:mm:ss.SSS", "2020-01-02 16:06:06.096"),
                Arguments.of("ISO T：点 + 三位年份", "999.1.2T16:6:6.6",
                        "yyyy.MM.dd'T'HH:mm:ss.SSS", "0999-01-02 16:06:06.006"),
                Arguments.of("ISO T：斜杠到秒", "2020/1/2T6:06:6",
                        "yyyy/MM/dd'T'HH:mm:ss", "2020-01-02 06:06:06.000"),
                Arguments.of("ISO T：斜杠三位年份到秒", "999/1/2T6:6:06",
                        "yyyy/MM/dd'T'HH:mm:ss", "0999-01-02 06:06:06.000"),
                Arguments.of("ISO T：横杠到秒", "2020-1-2T6:06:6",
                        "yyyy-MM-dd'T'HH:mm:ss", "2020-01-02 06:06:06.000"),
                Arguments.of("ISO T：横杠三位年份到秒", "999-1-2T6:06:6",
                        "yyyy-MM-dd'T'HH:mm:ss", "0999-01-02 06:06:06.000"),
                Arguments.of("ISO T：点到秒（16 时）", "2020.1.2T16:6:6",
                        "yyyy.MM.dd'T'HH:mm:ss", "2020-01-02 16:06:06.000"),
                Arguments.of("ISO T：点三位年份到秒", "999.1.2T16:6:6",
                        "yyyy.MM.dd'T'HH:mm:ss", "0999-01-02 16:06:06.000"),
                Arguments.of("ISO T：紧凑 + 毫秒（2009 年）", "20090807T100501550",
                        "yyyyMMdd'T'HHmmssSSS", "2009-08-07 10:05:01.550"),
                Arguments.of("ISO T：紧凑 + 毫秒（0999 年）", "09990803T221500007",
                        "yyyyMMdd'T'HHmmssSSS", "0999-08-03 22:15:00.007"),
                // ─────────── 非法样本：返回 null ───────────
                Arguments.of("非法样本：空的秒段", "2020/1/2 6:6.:6.6",
                        null, null),
                Arguments.of("非法样本：数字段切不出字段", "20201266665",
                        null, null),
                Arguments.of("非法样本：长度太短", "99",
                        null, null),
                Arguments.of("非法样本：模式串被当作样本", "yyyy年MM月dd日HH时mm分ss秒SSS毫秒",
                        null, null),
                Arguments.of("非法样本：SSSS 四位毫秒模式串", "yyyy年MM月dd日HH时mm分ss秒SSSS毫秒",
                        null, null),
                Arguments.of("非法样本：年份残缺（7 位年）", "9990807T100501",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（斜杠）", "20/1/2T6:06:6.6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（横杠）", "20-1-2T06:6:6.6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（点）", "20.1.2T16:6:6.6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（斜杠，到秒）", "20/1/2T6:06:6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（横杠，到秒）", "20-1-2T06:6:6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（点，到秒）", "20.1.2T16:6:6",
                        null, null),
                Arguments.of("非法样本：缺秒段", "2020.1.2T16:6",
                        null, null)
        );
    }

    /**
     * 往返断言：推理 pattern → SimpleDateFormat 解析原样本 → 统一格式重打。<br>
     * 非法样本断言推理结果为 null（不进入解析）。
     */
    private String sdfRoundTrip(String sample) {
        String format = DateTimePattern.forSDF(sample);
        if (format == null) return null;
        SimpleDateFormat sdf = new SimpleDateFormat(format);
        Date date = Try.tcf(() -> sdf.parse(sample), true);
        assertNotNull(date, sample);
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(date);
    }

    @Nested
    @DisplayName("forSDF：推理 SimpleDateFormat pattern 并往返解析")
    class ForSDF {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimePatternTest#forSdfCases")
        @DisplayName("forSDF：中文单位 / 分隔符 / 紧凑数字 / ISO T / 非法样本")
        public void testInferAndParse(String label, String sample, String expectedPattern, String expectedParsed) {
            assertEquals(expectedPattern, DateTimePattern.forSDF(sample), label);
            assertEquals(expectedParsed, sdfRoundTrip(sample), label);
        }
    }

    /* ==================================================================================================================
     *                                                     forDTF
     * ================================================================================================================== */

    static Stream<Arguments> forDtfCases() {
        return Stream.of(
                // ─────────── 中文单位 ───────────
                Arguments.of("中文单位：毫秒字面量（无年份，拒收）", "2020年1月2日6时6分6秒6毫秒",
                        null, null),
                Arguments.of("中文单位：无年份（拒收）", "1月2日6时6分6秒6毫秒",
                        null, null),
                Arguments.of("中文单位：到秒", "2020年1月2日6时6分6秒",
                        "y年M月d日H时m分s秒", "2020-01-02 06:06:06.000"),
                Arguments.of("中文单位：点字单位", "2020年1月2日6点6分",
                        "y年M月d日H点m分", "2020-01-02 06:06:00.000"),
                Arguments.of("中文单位：仅日期（单位数）", "2020年1月2日",
                        "y年M月d日", "2020-01-02 00:00:00.000"),
                Arguments.of("中文单位：仅日期（零填充）", "2020年01月02日",
                        "y年M月d日", "2020-01-02 00:00:00.000"),
                Arguments.of("中文单位：无年份毫秒字面量（拒收）", "1月2日6时6分6秒6毫秒",
                        null, null),
                Arguments.of("中文单位：无年份点字（拒收）", "1月2日6点6分6秒6毫秒",
                        null, null),
                Arguments.of("中文单位：可选毫秒段 [SSS毫秒]", "2020年1月2日6时6分6秒006毫秒",
                        "y年M月d日H时m分s秒[SSS毫秒]", "2020-01-02 06:06:06.006"),
                Arguments.of("中文单位：点字 + 可选毫秒段", "2020年1月2日6点6分6秒060毫秒",
                        "y年M月d日H点m分s秒[SSS毫秒]", "2020-01-02 06:06:06.060"),
                Arguments.of("中文单位：无年份可选毫秒段", "6时6分6秒006毫秒",
                        "H时m分s秒[SSS毫秒]", "1970-01-01 06:06:06.006"),
                Arguments.of("中文单位：无年份点字可选毫秒段", "6点6分6秒060毫秒",
                        "H点m分s秒[SSS毫秒]", "1970-01-01 06:06:06.060"),
                // ─────────── 分隔符日期时间 ───────────
                Arguments.of("点分隔符：三位年份", "999.1.2 6:6:6.6",
                        "y.M.d H:m:s[.SSS][.SS][.S]", "999-01-02 06:06:06.600"),
                Arguments.of("横杠分隔符", "2020-1-2 6:6:6.6",
                        "y-M-d H:m:s[.SSS][.SS][.S]", "2020-01-02 06:06:06.600"),
                Arguments.of("斜杠分隔符", "2020/1/2 6:6:6.6",
                        "y/M/d H:m:s[.SSS][.SS][.S]", "2020-01-02 06:06:06.600"),
                Arguments.of("横杠分隔符：零填充全宽", "2020-01-02 06:06:06",
                        "y-M-d H:m:s", "2020-01-02 06:06:06.000"),
                Arguments.of("横杠分隔符：三位年份", "999-1-2 6:6:6",
                        "y-M-d H:m:s", "999-01-02 06:06:06.000"),
                Arguments.of("点分隔符：无年份（拒收）", "01.2 6:6:6.6",
                        null, null),
                Arguments.of("横杠分隔符：无年份（拒收）", "01-2 6:6:6.6",
                        null, null),
                Arguments.of("仅分秒（拒收）", "6:6.6",
                        null, null),
                Arguments.of("仅分秒三位毫秒（拒收）", "6:6.655",
                        null, null),
                Arguments.of("仅年份：三位", "999",
                        "y", "999-01-01 00:00:00.000"),
                Arguments.of("仅年份：四位", "2020",
                        "y", "2020-01-01 00:00:00.000"),
                Arguments.of("日期：零填充横杠（零填充保留 yyyy 全宽）", "2020-01-02",
                        "yyyy-MM-dd", "2020-01-02 00:00:00.000"),
                Arguments.of("日期：三位年份横杠", "999-1-2",
                        "y-M-d", "999-01-02 00:00:00.000"),
                Arguments.of("日期：零填充点（弹性宽度）", "2020.01.02",
                        "y.M.d", "2020-01-02 00:00:00.000"),
                Arguments.of("日期：三位年份点", "999.1.2",
                        "y.M.d", "999-01-02 00:00:00.000"),
                Arguments.of("仅时间：零填充", "06:06:6",
                        "H:m:s", "1970-01-01 06:06:06.000"),
                Arguments.of("仅时间：单位数", "6:6:6",
                        "H:m:s", "1970-01-01 06:06:06.000"),
                Arguments.of("仅日期单位数（拒收）", "1.2",
                        null, null),
                Arguments.of("仅日期零填充（拒收）", "01.02",
                        null, null),
                // ─────────── 紧凑数字 ───────────
                Arguments.of("紧凑数字：17 位带毫秒", "20200102060606006",
                        "yyyyMMddHHmmssSSS", "2020-01-02 06:06:06.006"),
                Arguments.of("紧凑数字：14 位", "20200102060606",
                        "yyyyMMddHHmmss", "2020-01-02 06:06:06.000"),
                // ─────────── ISO 'T' 分隔 ───────────
                Arguments.of("ISO T：紧凑日期时间", "19990807T100501",
                        "yyyyMMdd'T'HHmmss", "1999-08-07 10:05:01.000"),
                Arguments.of("ISO T：斜杠 + 可选毫秒段", "2020/1/2T6:06:6.6",
                        "y/M/d'T'H:m:s[.SSS][.SS][.S]", "2020-01-02 06:06:06.600"),
                Arguments.of("ISO T：斜杠三位年份", "999/1/2T6:6:06.6",
                        "y/M/d'T'H:m:s[.SSS][.SS][.S]", "999-01-02 06:06:06.600"),
                Arguments.of("ISO T：横杠 + 可选毫秒段", "2020-1-2T6:06:6.6",
                        "y-M-d'T'H:m:s[.SSS][.SS][.S]", "2020-01-02 06:06:06.600"),
                Arguments.of("ISO T：横杠三位年份", "999-1-2T6:06:6.6",
                        "y-M-d'T'H:m:s[.SSS][.SS][.S]", "999-01-02 06:06:06.600"),
                Arguments.of("ISO T：点两位毫秒（.96 解析为 .960）", "2020.1.2T16:6:6.96",
                        "y.M.d'T'H:m:s[.SSS][.SS][.S]", "2020-01-02 16:06:06.960"),
                Arguments.of("ISO T：点三位年份", "999.1.2T16:6:6.6",
                        "y.M.d'T'H:m:s[.SSS][.SS][.S]", "999-01-02 16:06:06.600"),
                Arguments.of("ISO T：斜杠到秒", "2020/1/2T6:06:6",
                        "y/M/d'T'H:m:s", "2020-01-02 06:06:06.000"),
                Arguments.of("ISO T：斜杠三位年份到秒", "999/1/2T6:6:06",
                        "y/M/d'T'H:m:s", "999-01-02 06:06:06.000"),
                Arguments.of("ISO T：横杠到秒", "2020-1-2T6:06:6",
                        "y-M-d'T'H:m:s", "2020-01-02 06:06:06.000"),
                Arguments.of("ISO T：横杠三位年份到秒", "999-1-2T6:06:6",
                        "y-M-d'T'H:m:s", "999-01-02 06:06:06.000"),
                Arguments.of("ISO T：点到秒（16 时）", "2020.1.2T16:6:6",
                        "y.M.d'T'H:m:s", "2020-01-02 16:06:06.000"),
                Arguments.of("ISO T：点三位年份到秒", "999.1.2T6:6:6",
                        "y.M.d'T'H:m:s", "999-01-02 06:06:06.000"),
                Arguments.of("ISO T：紧凑 + 毫秒（2009 年）", "20090807T100501550",
                        "yyyyMMdd'T'HHmmssSSS", "2009-08-07 10:05:01.550"),
                Arguments.of("ISO T：紧凑 + 毫秒（0999 年）", "09990803T221500007",
                        "yyyyMMdd'T'HHmmssSSS", "999-08-03 22:15:00.007"),
                // ─────────── 非法样本：返回 null ───────────
                Arguments.of("非法样本：空的秒段", "2020/1/2 6:6.:6.6",
                        null, null),
                Arguments.of("非法样本：数字段切不出字段", "20201266665",
                        null, null),
                Arguments.of("非法样本：长度太短", "99",
                        null, null),
                Arguments.of("非法样本：模式串被当作样本", "yyyy年MM月dd日HH时mm分ss秒SSS毫秒",
                        null, null),
                Arguments.of("非法样本：SSSS 四位毫秒模式串", "yyyy年MM月dd日HH时mm分ss秒SSSS毫秒",
                        null, null),
                Arguments.of("非法样本：年份残缺（7 位年）", "9990807T100501",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（斜杠）", "20/1/2T6:06:6.6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（横杠）", "20-1-2T06:6:6.6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（点）", "20.1.2T16:6:6.6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（斜杠，到秒）", "20/1/2T6:06:6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（横杠，到秒）", "20-1-2T06:6:6",
                        null, null),
                Arguments.of("非法样本：两位年份 ISO T（点，到秒）", "20.1.2T16:6:6",
                        null, null),
                Arguments.of("非法样本：缺秒段", "2020.1.2T16:6",
                        null, null),
                // ─────────── 时区段：Z 结尾 → VV ───────────
                Arguments.of("Z 时区段：斜杠", "2020/01/2T6:16:6Z",
                        "y/M/d'T'H:m:sVV", "2020-01-02 06:16:06.000 [Z +00:00]"),
                Arguments.of("Z 时区段：横杠", "2020-01-2T6:16:6Z",
                        "y-M-d'T'H:m:sVV", "2020-01-02 06:16:06.000 [Z +00:00]"),
                Arguments.of("Z 时区段：点", "2020.01.2T6:16:6Z",
                        "y.M.d'T'H:m:sVV", "2020-01-02 06:16:06.000 [Z +00:00]"),
                Arguments.of("Z 时区段：斜杠一位小数", "999/01/2T6:16:6.6Z",
                        "y/M/d'T'H:m:s[.SSS][.SS][.S]VV", "999-01-02 06:16:06.600 [Z +00:00]"),
                Arguments.of("Z 时区段：横杠一位小数", "2020-01-2T6:16:6.6Z",
                        "y-M-d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:06.600 [Z +00:00]"),
                Arguments.of("Z 时区段：点一位小数", "2020.01.2T6:16:6.6Z",
                        "y.M.d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:06.600 [Z +00:00]"),
                Arguments.of("Z 时区段：斜杠两位小数", "2020/01/2T6:16:6.65Z",
                        "y/M/d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:06.650 [Z +00:00]"),
                Arguments.of("Z 时区段：横杠两位小数", "2020-01-2T6:16:6.65Z",
                        "y-M-d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:06.650 [Z +00:00]"),
                Arguments.of("Z 时区段：点两位小数", "2020.01.2T6:16:6.65Z",
                        "y.M.d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:06.650 [Z +00:00]"),
                Arguments.of("Z 时区段：斜杠三位小数", "2020/01/2T6:16:6.036Z",
                        "y/M/d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:06.036 [Z +00:00]"),
                Arguments.of("Z 时区段：横杠三位小数", "2020-01-2T6:16:6.036Z",
                        "y-M-d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:06.036 [Z +00:00]"),
                Arguments.of("Z 时区段：点三位小数", "2020.01.2T6:16:6.036Z",
                        "y.M.d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:06.036 [Z +00:00]"),
                Arguments.of("Z 时区段：横杠零填充全宽", "2020-01-02T06:16:26.036Z",
                        "y-M-d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:26.036 [Z +00:00]"),
                Arguments.of("Z 时区段：点零填充全宽", "2020.01.02T06:16:26.036Z",
                        "y.M.d'T'H:m:s[.SSS][.SS][.S]VV", "2020-01-02 06:16:26.036 [Z +00:00]"),
                // ─────────── 时区段：方括号自描述 → '['VV xxx']' / '['xxx']' ───────────
                Arguments.of("方括号时区段：GMT 偏移（VV + xxx）", "999-1-2 6:6:6 [GMT+04:00 +04:00]",
                        "y-M-d H:m:s '['VV xxx']'", "999-01-02 06:06:06.000 [GMT+04:00 +04:00]"),
                Arguments.of("方括号时区段：地区名 + 偏移（999 年，LMT +08:05:43 与 +08:00 不一致，时刻偏移 +5:43）",
                        "999/1/2 6:6:6.6 [Asia/Shanghai +08:00]",
                        "y/M/d H:m:s[.SSS][.SS][.S] '['VV xxx']'", "999-01-02 06:11:49.600"),
                Arguments.of("方括号时区段：地区名 + 偏移（2025 年，偏移一致）",
                        "2025-01-02 06:16:26.036 [Asia/Shanghai +08:00]",
                        "y-M-d H:m:s[.SSS][.SS][.S] '['VV xxx']'", "2025-01-02 06:16:26.036"),
                Arguments.of("方括号时区段：仅偏移量（xxx）", "999-1-2 6:6:6 [+04:00]",
                        "y-M-d H:m:s '['xxx']'", "999-01-02 06:06:06.000 [+04:00 +04:00]"),
                Arguments.of("方括号时区段：点分隔 + 仅偏移量", "999.1.2 6:6:6.6 [+08:00]",
                        "y.M.d H:m:s[.SSS][.SS][.S] '['xxx']'", "999-01-02 06:06:06.600 [+08:00 +08:00]"),
                Arguments.of("方括号时区段：横杠 + 仅偏移量", "2025-01-02 06:16:26.036 [+08:00]",
                        "y-M-d H:m:s[.SSS][.SS][.S] '['xxx']'", "2025-01-02 06:16:26.036 [+08:00 +08:00]"),
                Arguments.of("方括号时区段：点 + 仅偏移量", "2025.01.02 06:16:26.036 [+08:00]",
                        "y.M.d H:m:s[.SSS][.SS][.S] '['xxx']'", "2025-01-02 06:16:26.036 [+08:00 +08:00]"),
                Arguments.of("方括号时区段：斜杠 + 偏移量重复出现", "2025/01/02 06:16:26.036 [+08:00 +08:00]",
                        "y/M/d H:m:s[.SSS][.SS][.S] '['VV xxx']'", "2025-01-02 06:16:26.036 [+08:00 +08:00]"),
                Arguments.of("方括号时区段：点 + GMT 偏移（VV + xxx）", "2025.01.02 06:16:26.036 [GMT+04:00 +04:00]",
                        "y.M.d H:m:s[.SSS][.SS][.S] '['VV xxx']'", "2025-01-02 06:16:26.036 [GMT+04:00 +04:00]")
        );
    }

    /**
     * 往返断言：推理 pattern → getDTF 取 formatter → 解析原样本 → G.toString 统一格式重打。<br>
     * pattern 含 V/x（时区段）时走 ZonedDateTime 解析，否则走 LocalDateTime。<br>
     * 非法样本断言推理结果为 null（不进入解析）。
     */
    private String dtfRoundTrip(String sample) {
        String format = DateTimePattern.forDTF(sample);
        if (format == null) return null;
        DateTimeFormatter dtf = DateTimePattern.getDTF(format);
        if (format.contains("V") || format.contains("x")) {
            return G.toString(ZonedDateTime.parse(sample, dtf));
        }
        return G.toString(LocalDateTime.parse(sample, dtf));
    }

    @Nested
    @DisplayName("forDTF：推理 DateTimeFormatter pattern 并往返解析")
    class ForDTF {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.DateTimePatternTest#forDtfCases")
        @DisplayName("forDTF：中文单位 / 分隔符 / 紧凑数字 / ISO T / 可选段 / 时区段 / 非法样本")
        public void testInferAndParse(String label, String sample, String expectedPattern, String expectedParsed) {
            assertEquals(expectedPattern, DateTimePattern.forDTF(sample), label);
            assertEquals(expectedParsed, dtfRoundTrip(sample), label);
        }
    }

}
