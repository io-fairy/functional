package com.iofairy.test.si;

import com.iofairy.except.UndefinedFilterException;
import com.iofairy.except.UndefinedVariableException;
import com.iofairy.except.UnexpectedParameterException;
import com.iofairy.si.SI;
import com.iofairy.si.UndefinedVariablePolicy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SI 管道过滤器（Pipeline）的测试。
 * <p>
 * 分组：内置过滤器（trim/upper/cap/dt/num/currency/mask/pad/abbr/replace/url）/
 * 默认值与策略交互 / 过滤器注册 / 变量名提取 / 语法错误 / 嵌套交互。
 * 每个用例独立可运行，断言正序 (expected, actual)。
 * </p>
 *
 * @author GG
 * @version 2.0
 */
@DisplayName("SI 管道过滤器（Pipeline）")
public class SIPipelineTest {

    /* ==================== 外层静态 Fixture 与参数 Provider ==================== */

    /** 基础过滤器共用实例（$ 调用不改变状态，可安全共享） */
    private static final SI BASIC = SI.of("s", "  hello world  ", "name", "zhangsan", "code", "abc123DEF");

    /** dt / ':~ ' 过滤器共用实例 */
    private static final SI DT_SI = SI.of("create_time", LocalDateTime.of(2026, 11, 28, 10, 30, 45),
            "str", "2026-11-28 10:30:45",
            "bad", "not-a-date");

    /** num / currency 过滤器共用实例 */
    private static final SI NUM_SI = SI.of("amount", new BigDecimal("1234.56"),
            "n", 1234567,
            "bad", "not-a-number");

    static Stream<Arguments> basicPipelineCases() {
        return Stream.of(
                Arguments.of("${s | trim}", "hello world"),
                Arguments.of("${s | trim | upper}", "HELLO WORLD"),
                Arguments.of("${s | trim | upper | lower}", "hello world"),
                Arguments.of("${name | cap}", "Zhangsan"),
                Arguments.of("${name | cap | decap}", "zhangsan"),
                Arguments.of("${code | lower | substr(0, 3)}", "abc"),
                Arguments.of("${code | substr(-3)}", "DEF"),
                Arguments.of("${code | substr(-7, -4)}", "c12")
        );
    }

    static Stream<Arguments> staticPathPipelineCases() {
        return Stream.of(
                // 静态插值：位置参数 + 管道
                Arguments.of("位置参数 + trim | upper", "${? | trim | upper}", "HELLO", new Object[]{"  hello  "}),
                Arguments.of("位置参数 + trim", "${ | trim}", "hello", new Object[]{"  hello  "}),
                // 多个占位符
                Arguments.of("多个占位符各自命中", "${? | trim}-${ | upper}", "a-B", new Object[]{"  a  ", "b"}),
                // 无空格的 | 是普通字符，不影响静态路径
                Arguments.of("无空格的 | 是普通字符", "${x}", "a|b", new Object[]{"a|b"})
        );
    }

    static Stream<Arguments> dtFilterCases() {
        return Stream.of(
                Arguments.of("${create_time | dt(yyyy/MM/dd)}", "2026/11/28"),
                Arguments.of("${create_time | dt('HH:mm:ss')}", "10:30:45"),
                // DateTime.of(Object) 智能转换：字符串也能转
                Arguments.of("${str | dt(yyyy/MM/dd HH:mm:ss.SSS)}", "2026/11/28 10:30:45.000"),
                // 转换失败：默认宽容，原样传递
                Arguments.of("${bad | dt('yyyy')}", "not-a-date"),
                // `:~ ` 老语法行为保持不变
                Arguments.of("${create_time:~ yyyy/MM/dd}", "2026/11/28"),
                // `:~ ` 转换失败同样宽容
                Arguments.of("${bad:~ yyyy}", "not-a-date")
        );
    }

    static Stream<Arguments> numAndCurrencyCases() {
        return Stream.of(
                Arguments.of("${amount | num('#,##0.00')}", "1,234.56"),
                Arguments.of("${n | num('#,##0')}", "1,234,567"),
                // num 无参默认 pattern：#.##
                Arguments.of("${amount | num}", "1234.56"),
                // 非数字宽容传递
                Arguments.of("${bad | num('#,##0.00')}", "not-a-number"),
                // currency：默认 CNY
                Arguments.of("${amount | currency}", "¥1,234.56"),
                // 指定币种
                Arguments.of("${amount | currency('USD')}", "$1,234.56"),
                // JPY 按 ISO 4217 默认 0 位小数
                Arguments.of("${amount | currency('JPY')}", "¥1,235"),
                // 显式指定小数位
                Arguments.of("${amount | currency('USD', 0)}", "$1,235"),
                Arguments.of("${amount | currency('USD', 4)}", "$1,234.5600"),
                // 非数字宽容传递
                Arguments.of("${bad | currency}", "not-a-number")
        );
    }

    static Stream<Arguments> maskFilterCases() {
        return Stream.of(
                Arguments.of("手机号掩码", "${phone | mask(3, 4)}", "138****5678", null),
                Arguments.of("身份证掩码", "${idCard | mask(6, 4)}", "110101********1234", null),
                Arguments.of("中文姓名掩码", "${name | mask(1, 0)}", "张**", null),
                // 长度 <= headKeep + tailKeep：整体打码
                Arguments.of("过短字符串整体打码", "${short | mask(3, 4)}", "*****", null),
                // 自定义掩码符（静态路径 + 位置参数）
                Arguments.of("自定义掩码符", "${ | mask(2, 2, '#')}", "AB####GH", new Object[]{"ABCDEFGH"})
        );
    }

    static Stream<Arguments> padAbbrReplaceUrlCases() {
        return Stream.of(
                Arguments.of("padLeft 补零", "${seq | padLeft(12, '0')}", "000000000042", null),
                Arguments.of("padRight 默认空格", "${seq | padRight(12)}", "42          ", null),
                Arguments.of("静态路径 padLeft", "${ | padLeft(3, '0')}", "042", new Object[]{"42"}),
                // abbr：中间省略，头尾均保留可见（便于发现字符串在源头已被截断），总长含省略号
                Arguments.of("abbr 长度足够不截断", "${desc | abbr(10)}", "HelloWorld", null),
                Arguments.of("abbr 中间省略", "${desc | abbr(8)}", "Hel...ld", null),
                Arguments.of("abbr 极限长度", "${desc | abbr(5)}", "H...d", null),
                // 只够保留 1 个字符：保留头部、舍弃尾部
                Arguments.of("abbr 只保留头部", "${desc | abbr(4)}", "H...", null),
                // 装不下省略号：纯截断
                Arguments.of("abbr 纯截断", "${desc | abbr(3)}", "Hel", null),
                Arguments.of("abbr 长度为 0", "${desc | abbr(0)}", "", null),
                // abbr：自定义省略符
                Arguments.of("abbr 自定义省略符", "${desc | abbr(8, '…')}", "Hell…rld", null),
                Arguments.of("abbr 多字符省略符", "${desc | abbr(6, '……')}", "He……ld", null),
                // maxLen 装不下省略符：退化为纯截断
                Arguments.of("abbr 省略符装不下退化为截断", "${desc | abbr(2, '……')}", "He", null),
                // 空省略符：纯截断
                Arguments.of("abbr 空省略符纯截断", "${desc | abbr(5, '')}", "Hello", null),
                // replace
                Arguments.of("replace 替换路径分隔符", "${path | replace('\\', '/')}", "a/b/c", null),
                // url
                Arguments.of("url 编码", "${kw | url}", "a+b%26c", null)
        );
    }

    static Stream<Arguments> syntaxEdgeCases() {
        return Stream.of(
                // 无括号与有括号的无参过滤器等价
                Arguments.of("无括号无参过滤器", "${name | upper()}", "ZHANGSAN", null),
                // 裸参数与引号参数等价（不含逗号的参数）
                Arguments.of("裸参数 substr", "${code | substr(0, 3)}", "abc", null),
                Arguments.of("引号参数 substr", "${code | substr('0', '3')}", "abc", null),
                Arguments.of("裸参数 abbr", "${code | abbr(3)}", "abc", null),
                Arguments.of("引号参数 abbr", "${code | abbr('3')}", "abc", null),
                // 引号内的 | 不参与管道切分：作为 replace 的参数正常使用
                Arguments.of("引号内 | 不切分", "${ | replace('|', '-')}", "a-b", new Object[]{"a|b"}),
                // 引号内含 " | " 不会被误切分
                Arguments.of("引号内 ' | ' 不切分", "${ | replace(' | ', ' - ')}", "a - b", new Object[]{"a | b"}),
                // || 转义：冒号默认值中输出字面 |
                Arguments.of("|| 转义（冒号默认值）", "${t: a || b}", "a | b", null),
                // || 转义：裸参数中输出字面 |
                Arguments.of("|| 转义（裸参数）", "${ | replace(x||y, ' ')}", " ", new Object[]{"x|y"})
        );
    }

    static Stream<Arguments> variableNamesWithPipelineCases() {
        return Stream.of(
                // getVariableNames 不受管道影响：只返回变量名
                Arguments.of("${name | trim | upper}", Arrays.asList("name")),
                Arguments.of("${a | upper}x${b: N/A | trim}", Arrays.asList("a", "b")),
                // 无空格的 | 是普通字符，整体作为变量名
                Arguments.of("${a|b}", Arrays.asList("a|b")),
                // 冒号默认值与 :~ 依旧被排除
                Arguments.of("${d: 2026-01-01:~ yyyy | upper}", Arrays.asList("d"))
        );
    }

    static Stream<Arguments> pipelineParseErrorCases() {
        return Stream.of(
                // 空过滤器名
                Arguments.of("空过滤器名", "${name | }"),
                // 未闭合括号
                Arguments.of("未闭合括号", "${name | upper(}"),
                // 未闭合引号
                Arguments.of("未闭合引号", "${name | upper('a)}"),
                // 引号参数之间缺逗号
                Arguments.of("引号参数之间缺逗号", "${name | replace('a' 'b')}")
        );
    }

    static Stream<Arguments> abbrLongTextCases() {
        return Stream.of(
                Arguments.of("ASCII 省略符", "...<已省略部分内容>..."),
                Arguments.of("中文省略符", "……<已省略部分内容>……")
        );
    }

    /**
     * 每个测试结束后，重置全局配置，避免全局开关相互污染
     */
    @AfterEach
    public void resetGlobalConfig() {
        SI.setGlobalEnableUndefinedFilterException(true);
        SI.setGlobalEnableFilterConvertException(false);
        SI.setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy.KEEP);
        SI.unregisterGlobalFilter("fx");
    }

    /* ==================== 分组测试 ==================== */

    @Nested
    @DisplayName("内置过滤器")
    class BuiltInFilters {

        @ParameterizedTest(name = "[{index}] {0} => {1}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#basicPipelineCases")
        @DisplayName("基础链式过滤器：trim / upper / lower / cap / decap / substr")
        public void testBasicPipeline(String template, String expected) {
            assertEquals(expected, BASIC.$(template), template);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#staticPathPipelineCases")
        @DisplayName("静态插值 + 管道")
        public void testStaticPathPipeline(String label, String template, String expected, Object[] args) {
            assertEquals(expected, SI.$(template, args), label);
        }

        @Test
        @DisplayName("dt 过滤器与 ':~ ' 老语法等价")
        public void testDtFilterEquivalence() {
            // `:~ ` 与 dt 过滤器等价
            assertEquals(DT_SI.$("${create_time | dt('yyyyMMdd')}"), DT_SI.$("${create_time:~ yyyyMMdd}"));
        }

        @ParameterizedTest(name = "[{index}] {0} => {1}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#dtFilterCases")
        @DisplayName("dt 过滤器：日期格式化、字符串智能转换、失败宽容传递")
        public void testDtFilter(String template, String expected) {
            assertEquals(expected, DT_SI.$(template), template);
        }

        @ParameterizedTest(name = "[{index}] {0} => {1}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#numAndCurrencyCases")
        @DisplayName("num / currency 过滤器：数字格式化、币种与小数位、失败宽容传递")
        public void testNumAndCurrencyFilter(String template, String expected) {
            assertEquals(expected, NUM_SI.$(template), template);
        }

        @Test
        @DisplayName("未知币种抛 UnexpectedParameterException")
        public void testCurrencyUnknownCode() {
            assertThrows(UnexpectedParameterException.class, () -> NUM_SI.$("${amount | currency('XXX')}"));
        }

        @ParameterizedTest(name = "[{index}] {1} => {2}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#syntaxEdgeCases")
        @DisplayName("语法等价与转义边界：无括号 / 引号参数 / 引号内管道符 / || 转义")
        public void testPipelineSyntaxEdgeCases(String label, String template, String expected, Object[] args) {
            SI si = SI.of("name", "zhangsan", "code", "abc123DEF", "amount", "1234.56");
            assertEquals(expected, args == null ? si.$(template) : si.$(template, args), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#maskFilterCases")
        @DisplayName("mask 过滤器：头尾保留、整体打码、自定义掩码符")
        public void testMaskFilter(String label, String template, String expected, Object[] args) {
            SI si = SI.of("phone", "13812345678", "idCard", "110101199001011234", "name", "张三丰", "short", "12345");
            assertEquals(expected, args == null ? si.$(template) : si.$(template, args), label);
        }

        @Test
        @DisplayName("mask 参数错误：headKeep 为负、参数缺失")
        public void testMaskFilterInvalidArgs() {
            SI si = SI.of("phone", "13812345678");
            assertThrows(IllegalArgumentException.class, () -> si.$("${phone | mask(-1, 4)}"));
            assertThrows(UnexpectedParameterException.class, () -> si.$("${phone | mask(3)}"));
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#padAbbrReplaceUrlCases")
        @DisplayName("pad / abbr / replace / url 过滤器")
        public void testPadAbbrReplaceUrl(String label, String template, String expected, Object[] args) {
            SI si = SI.of("seq", "42", "desc", "HelloWorld", "path", "a\\b\\c", "kw", "a b&c");
            assertEquals(expected, args == null ? si.$(template) : si.$(template, args), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#abbrLongTextCases")
        @DisplayName("abbr 长文本：总长受控且省略符可见")
        public void testAbbrLongText(String label, String ellipsis) {
            SI si = SI.of("长文本", "这是一段很长很长很长很长很长很长很长很长很长很长很长很长的文本！");
            String result = si.$("${长文本 | abbr(20, " + ellipsis + ")}");
            assertEquals(20, result.length(), label);
            assertTrue(result.contains(ellipsis), label + " 应包含省略符: " + result);
        }
    }

    @Nested
    @DisplayName("默认值与策略交互")
    class DefaultValueAndPolicy {

        @Test
        @DisplayName("缺失变量：冒号默认值过过滤器链，策略路径不过滤器链")
        public void testDefaultValueWithPipeline() {
            SI si = SI.of("name", "zhangsan");
            // 值命中
            assertEquals("ZHANGSAN", si.$("${name | upper}"));
            // 缺失 + 冒号默认值：默认值过过滤器链
            assertEquals("UNKNOWN", si.$("${account: unknown | upper}"));
            assertEquals("unknown", si.$("${account:  unknown  | trim}"));
            // 缺失 + 无冒号默认值：策略行为，不过过滤器链
            assertEquals("${account | upper}", si.$("${account | upper}"));
            si.setUndefinedVariablePolicy(UndefinedVariablePolicy.DEFAULT).setUndefinedVariableValue("");
            assertEquals("", si.$("${account | upper}"));
            si.setUndefinedVariablePolicy(UndefinedVariablePolicy.EXCEPTION);
            assertThrows(UndefinedVariableException.class, () -> si.$("${account | upper}"));
        }

        @Test
        @DisplayName("未知过滤器：默认抛异常，实例/全局宽容开关逐级生效")
        public void testUndefinedFilter() {
            SI si = SI.of("name", "zhangsan");
            // 默认：抛 UndefinedFilterException
            UndefinedFilterException e = assertThrows(UndefinedFilterException.class, () -> si.$("${name | unknownFilter}"));
            assertTrue(e.getMessage().contains("unknownFilter"));
            // 实例宽容开关：跳过未知过滤器，链继续执行
            si.setEnableUndefinedFilterException(false);
            assertEquals("zhangsan", si.$("${name | unknownFilter}"));
            assertEquals("ZHANGSAN", si.$("${name | unknownFilter | upper}"));
            si.setEnableUndefinedFilterException(null);
            // 全局宽容开关
            SI.setGlobalEnableUndefinedFilterException(false);
            assertEquals("zhangsan", SI.$("${ | unknownFilter}", "zhangsan"));
            // 实例开关覆盖全局（全局宽容、实例严格）
            si.setEnableUndefinedFilterException(true);
            assertThrows(UndefinedFilterException.class, () -> si.$("${name | unknownFilter}"));
        }

        @Test
        @DisplayName("转换失败严格开关：实例 / 全局 / ':~ ' 老语法均受控")
        public void testStrictConvertException() {
            SI si = SI.of("bad", "not-a-number", "badDate", "not-a-date");
            // 默认宽容
            assertEquals("not-a-number", si.$("${bad | num('#,##0.00')}"));
            // 实例严格开关
            si.setEnableFilterConvertException(true);
            assertThrows(IllegalArgumentException.class, () -> si.$("${bad | num('#,##0.00')}"));
            assertThrows(IllegalArgumentException.class, () -> si.$("${badDate | dt('yyyy')}"));
            si.setEnableFilterConvertException(null);
            // 全局严格开关
            SI.setGlobalEnableFilterConvertException(true);
            assertThrows(IllegalArgumentException.class, () -> SI.$("${ | num('#,##0.00')}", "not-a-number"));
            // `:~ ` 同样受严格开关控制
            assertThrows(IllegalArgumentException.class, () -> si.$("${badDate:~ yyyy}"));
            SI.setGlobalEnableFilterConvertException(false);
            assertEquals("not-a-date", si.$("${badDate:~ yyyy}"));
        }

        @Test
        @DisplayName("null 值跳过整条过滤器链")
        public void testNullSkipsFilterChain() {
            SI si = SI.of("name", "zhangsan", "nothing", null);
            // null 值跳过整条过滤器链
            assertEquals("null", si.$("${nothing | upper | trim}"));
            // 正常值不受影响
            assertEquals("ZHANGSAN", si.$("${name | upper}"));
        }
    }

    @Nested
    @DisplayName("过滤器注册（register / unregister）")
    class FilterRegistry {

        @Test
        @DisplayName("实例注册覆盖内置过滤器，全局注册跨实例生效，移除后恢复")
        public void testFilterRegistry() {
            SI si = SI.of("phone", "13812345678", "name", "zhangsan");
            // 实例注册自定义过滤器
            si.registerFilter("fx", (v, args) -> v + "#" + args.get(0));
            assertEquals("zhangsan#USD", si.$("${name | fx('USD')}"));
            // 实例过滤器覆盖内置过滤器
            si.registerFilter("upper", (v, args) -> "[" + v.toString().toUpperCase() + "]");
            assertEquals("[ZHANGSAN]", si.$("${name | upper}"));
            // 移除实例过滤器，恢复全局（内置）行为
            si.unregisterFilter("upper");
            assertEquals("ZHANGSAN", si.$("${name | upper}"));
            // 全局注册自定义过滤器
            SI.registerGlobalFilter("prefix", (v, args) -> "<<" + v + ">>");
            assertEquals("<<zhangsan>>", si.$("${name | prefix}"));
            assertEquals("<<13812345678>>", si.$("${phone | prefix}"));
            // 全局移除
            SI.unregisterGlobalFilter("prefix");
            // 移除后（宽容模式）跳过
            SI.setGlobalEnableUndefinedFilterException(false);
            assertEquals("13812345678", si.$("${phone | prefix}"));
            SI.setGlobalEnableUndefinedFilterException(true);
            // 注册参数校验
            assertThrows(UnexpectedParameterException.class, () -> si.registerFilter("", (v, args) -> v));
            assertThrows(UnexpectedParameterException.class, () -> si.registerFilter(null, (v, args) -> v));
            assertThrows(UnexpectedParameterException.class, () -> si.registerFilter("ok", null));
        }
    }

    @Nested
    @DisplayName("变量名提取（getVariableNames）")
    class VariableNames {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#variableNamesWithPipelineCases")
        @DisplayName("getVariableNames 不受管道影响：只返回变量名")
        public void testGetVariableNamesWithPipeline(String template, List<String> expected) {
            assertEquals(expected, SI.getVariableNames(template), template);
        }
    }

    @Nested
    @DisplayName("语法错误")
    class ParseErrors {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.SIPipelineTest#pipelineParseErrorCases")
        @DisplayName("非法管道语法抛 UnexpectedParameterException")
        public void testPipelineParseErrors(String label, String template) {
            SI si = SI.of("name", "zhangsan");
            assertThrows(UnexpectedParameterException.class, () -> si.$(template), label);
        }
    }

    @Nested
    @DisplayName("嵌套交互")
    class NestedInteraction {

        @Test
        @DisplayName("嵌套模式智能降级：管道语法照常生效，真嵌套不受影响")
        public void testNestedValueWithPipeline() {
            // 嵌套模式智能降级：无真嵌套的模板走简单解析器，管道语法照常生效
            SI si = SI.of("name", "zhangsan").setEnableSIInVariables(true).setEnableSIInValues(true);
            assertEquals("zhangsan", si.$("${name}"));
            assertEquals("ZHANGSAN", si.$("${name | upper}"));
            assertEquals("zhangsan", si.$("${name | trim}"));
            assertEquals("zhangsan", si.$("${name | trim | upper | lower}"));
            // 字面管道符不受影响
            assertEquals("a | b zhangsan", si.$("a | b ${name}"));

            // 真嵌套模板仍走嵌套解析器，嵌套插值中的 `${...}` 照常解析
            SI si3 = SI.of("lang", "en", "name_en", "HelloEN").setEnableNestedSI(true);
            assertEquals("HelloEN", si3.$("${name_${lang}}"));

            // 嵌套值中的 `${...}` 照常解析（模板无真嵌套时走简单路径的值二次插值钩子）
            SI si2 = SI.of("a", "A${b}", "b", "B").setEnableSIInVariables(true).setEnableSIInValues(true);
            assertEquals("AB", si2.$("${a}"));
            assertEquals("AB", si2.$("${a | trim}"));

            // 嵌套值 + 真嵌套模板组合（原嵌套路径不受降级影响）
            SI si4 = SI.of("pre", "PSUF", "lang", "en", "pre_en", "PSUF")
                    .setEnableSIInVariables(true).setEnableSIInValues(true);
            assertEquals("PSUF", si4.$("${pre_${lang}}"));
            assertEquals("PSUF", si4.$("${nope_${lang}: ${pre}}"));

            // 值的解析同样智能降级：值中无真嵌套时走简单解析器，值中的管道语法生效
            SI si5 = SI.of("greet", "Hello ${name | upper}", "name", "world").setEnableNestedSI(true);
            assertEquals("Hello WORLD", si5.$("${greet}"));
            // 值中无占位符的普通文本不受影响
            SI si6 = SI.of("text", "a | b | c").setEnableSIInValues(true);
            assertEquals("a | b | c", si6.$("${text}"));
            // 值中含换行占位符（简单解析器无法识别）：保持嵌套解析兼容，冒号默认值照常生效
            SI si7 = SI.of("v", "Hello ${nick\nName: Jack}").setEnableNestedSI(true);
            assertEquals("Hello Jack", si7.$("${v}"));
        }

        @Test
        @DisplayName("嵌套边界：未闭合占位符整体回退为普通文本")
        public void testNestedUnclosedFallback() {
            SI si = SI.of("b", "B").setEnableNestedSI(true);
            assertEquals("${a${b", si.$("${a${b"));
            assertEquals("abc${", si.$("abc${"));
            assertEquals("a}b${", si.$("a}b${"));

            // 未闭合的外层 ${ 包住已闭合的内层 ${...}：外层前缀保持字面文本，内层照常插值
            SI siY = SI.of("y", "5").setEnableNestedSI(true);
            assertEquals("${x5z", siY.$("${x${y}z"));
            assertEquals("${5", siY.$("${${y}"));
            assertEquals("${a: 5", siY.$("${a: ${y}"));

            // 顶层 } 是普通字符（后跟已闭合的占位符）
            SI siV = SI.of("v", "V").setEnableNestedSI(true);
            assertEquals("a}bV", siV.$("a}b${v}"));
        }

        @Test
        @DisplayName("嵌套边界：${} 转义、${{a}、空默认值与非分隔符冒号")
        public void testNestedMetaAndColon() {
            // ${} 是 $ 的转义：占位符内部的 ${} 解析为 $，并参与 key 拼接
            SI si2 = SI.of("a$b", "DOLLAR").setEnableNestedSI(true);
            assertEquals("DOLLAR", si2.$("${a${}b}"));

            // 占位符内部的 { 是普通字符（${{a} 的 key 为 "{a}"，需搭配真嵌套模板才会走嵌套解析器）
            SI si3 = SI.of("lang", "en", "x_en", "X", "{a", "BRACE").setEnableNestedSI(true);
            assertEquals("XBRACE", si3.$("${x_${lang}}${{a}"));

            // 显式空默认值 `${a: }`：优先于缺失值策略返回空串；`${: x}` key 为空时用默认值
            SI si4 = SI.of("lang", "en", "x_en", "X").setEnableNestedSI(true);
            assertEquals("X", si4.$("${x_${lang}}${a: }"));
            assertEquals("Xx", si4.$("${x_${lang}}${: x}"));

            // `:` 后无空格不是默认值分隔符，整体作为变量名
            SI si5 = SI.of("lang", "en", "x_en", "X", "a:b", "COLON").setEnableNestedSI(true);
            assertEquals("XCOLON", si5.$("${x_${lang}}${a:b}"));
        }

        @Test
        @DisplayName("嵌套深度守卫：超过最大深度（64）抛异常而非 StackOverflowError")
        public void testNestedDepthGuard() {
            // 嵌套深度守卫：超过最大深度（64）抛出 UnexpectedParameterException，而非 StackOverflowError
            SI siDeep = SI.of().setEnableNestedSI(true);
            StringBuilder deep = new StringBuilder();
            for (int i = 0; i < 65; i++) deep.append("${x");
            assertThrows(UnexpectedParameterException.class, () -> siDeep.$(deep.toString()));
            // 恰好在最大深度内不抛异常（深度 64 的未闭合模板整体回退为普通文本）
            StringBuilder atLimit = new StringBuilder();
            for (int i = 0; i < 64; i++) atLimit.append("${x");
            assertEquals(atLimit.toString(), siDeep.$(atLimit.toString()));
        }
    }

}
