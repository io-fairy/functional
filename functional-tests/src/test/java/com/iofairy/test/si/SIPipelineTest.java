package com.iofairy.test.si;

import com.iofairy.except.UndefinedFilterException;
import com.iofairy.except.UnexpectedParameterException;
import com.iofairy.si.SI;
import com.iofairy.si.UndefinedVariablePolicy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SIPipelineTest {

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

    @Test
    public void testBasicPipeline() {
        SI si = SI.of("s", "  hello world  ", "name", "zhangsan", "code", "abc123DEF");
        assertEquals("hello world", si.$("${s | trim}"));
        assertEquals("HELLO WORLD", si.$("${s | trim | upper}"));
        assertEquals("hello world", si.$("${s | trim | upper | lower}"));
        assertEquals("Zhangsan", si.$("${name | cap}"));
        assertEquals("zhangsan", si.$("${name | cap | decap}"));
        assertEquals("abc", si.$("${code | lower | substr(0, 3)}"));
        assertEquals("DEF", si.$("${code | substr(-3)}"));
        assertEquals("c12", si.$("${code | substr(-7, -4)}"));
    }

    @Test
    public void testStaticPathPipeline() {
        // 静态插值：位置参数 + 管道
        assertEquals("HELLO", SI.$("${? | trim | upper}", "  hello  "));
        assertEquals("hello", SI.$("${ | trim}", "  hello  "));
        // 多个占位符
        assertEquals("a-B", SI.$("${? | trim}-${ | upper}", "  a  ", "b"));
        // 无空格的 | 是普通字符，不影响静态路径
        assertEquals("a|b", SI.$("${x}", "a|b"));
    }

    @Test
    public void testDtFilter() {
        LocalDateTime ldt = LocalDateTime.of(2026, 11, 28, 10, 30, 45);
        SI si = SI.of("create_time", ldt, "str", "2026-11-28 10:30:45", "bad", "not-a-date");

        assertEquals("2026/11/28", si.$("${create_time | dt(yyyy/MM/dd)}"));
        assertEquals("10:30:45", si.$("${create_time | dt('HH:mm:ss')}"));
        // DateTime.of(Object) 智能转换：字符串也能转
        assertEquals("2026/11/28 10:30:45.000", si.$("${str | dt(yyyy/MM/dd HH:mm:ss.SSS)}"));
        // 转换失败：默认宽容，原样传递
        assertEquals("not-a-date", si.$("${bad | dt('yyyy')}"));
        // `:~ ` 老语法行为保持不变
        assertEquals("2026/11/28", si.$("${create_time:~ yyyy/MM/dd}"));
        // `:~ ` 与 dt 过滤器等价
        assertEquals(si.$("${create_time | dt('yyyyMMdd')}"), si.$("${create_time:~ yyyyMMdd}"));
        // `:~ ` 转换失败同样宽容
        assertEquals("not-a-date", si.$("${bad:~ yyyy}"));
    }

    @Test
    public void testNumAndCurrencyFilter() {
        SI si = SI.of("amount", new BigDecimal("1234.56"), "n", 1234567, "bad", "not-a-number");
        assertEquals("1,234.56", si.$("${amount | num('#,##0.00')}"));
        assertEquals("1,234,567", si.$("${n | num('#,##0')}"));
        // num 无参默认 pattern：#.##
        assertEquals("1234.56", si.$("${amount | num}"));
        // 非数字宽容传递
        assertEquals("not-a-number", si.$("${bad | num('#,##0.00')}"));

        // currency：默认 CNY
        assertEquals("¥1,234.56", si.$("${amount | currency}"));
        // 指定币种
        assertEquals("$1,234.56", si.$("${amount | currency('USD')}"));
        // JPY 按 ISO 4217 默认 0 位小数
        assertEquals("¥1,235", si.$("${amount | currency('JPY')}"));
        // 显式指定小数位
        assertEquals("$1,235", si.$("${amount | currency('USD', 0)}"));
        assertEquals("$1,234.5600", si.$("${amount | currency('USD', 4)}"));
        // 非数字宽容传递
        assertEquals("not-a-number", si.$("${bad | currency}"));
        // 未知币种：抛异常
        assertThrows(UnexpectedParameterException.class, () -> si.$("${amount | currency('XXX')}"));
    }

    @Test
    public void testMaskFilter() {
        SI si = SI.of("phone", "13812345678", "idCard", "110101199001011234", "name", "张三丰", "short", "12345");
        assertEquals("138****5678", si.$("${phone | mask(3, 4)}"));
        assertEquals("110101********1234", si.$("${idCard | mask(6, 4)}"));
        assertEquals("张**", si.$("${name | mask(1, 0)}"));
        // 长度 <= headKeep + tailKeep：整体打码
        assertEquals("*****", si.$("${short | mask(3, 4)}"));
        // 自定义掩码符
        assertEquals("AB####GH", si.$("${ | mask(2, 2, '#')}", "ABCDEFGH"));
        // 参数错误
        assertThrows(IllegalArgumentException.class, () -> si.$("${phone | mask(-1, 4)}"));
        assertThrows(UnexpectedParameterException.class, () -> si.$("${phone | mask(3)}"));
    }

    @Test
    public void testPadAbbrReplaceUrl() {
        SI si = SI.of("seq", "42", "desc", "HelloWorld", "path", "a\\b\\c", "kw", "a b&c",
                "长文本", "这是一段很长很长很长很长很长很长很长很长很长很长很长很长的文本！");

        assertEquals("000000000042", si.$("${seq | padLeft(12, '0')}"));
        assertEquals("42          ", si.$("${seq | padRight(12)}"));
        assertEquals("042", si.$("${ | padLeft(3, '0')}", "42"));
        // abbr：中间省略，头尾均保留可见（便于发现字符串在源头已被截断），总长含省略号
        assertEquals("HelloWorld", si.$("${desc | abbr(10)}"));
        assertEquals("Hel...ld", si.$("${desc | abbr(8)}"));
        assertEquals("H...d", si.$("${desc | abbr(5)}"));
        assertEquals("H...", si.$("${desc | abbr(4)}"));    // 只够保留 1 个字符：保留头部、舍弃尾部
        assertEquals("Hel", si.$("${desc | abbr(3)}"));     // 装不下省略号：纯截断
        assertEquals("", si.$("${desc | abbr(0)}"));
        // abbr：自定义省略符
        assertEquals("Hell…rld", si.$("${desc | abbr(8, '…')}"));
        assertEquals("He……ld", si.$("${desc | abbr(6, '……')}"));
        // maxLen 装不下省略符：退化为纯截断
        assertEquals("He", si.$("${desc | abbr(2, '……')}"));
        // 空省略符：纯截断
        assertEquals("Hello", si.$("${desc | abbr(5, '')}"));
        // 省略符超参：抛异常
        assertThrows(UnexpectedParameterException.class, () -> si.$("${desc | abbr(8, '…', 'x')}"));
        // replace
        assertEquals("a/b/c", si.$("${path | replace('\\', '/')}"));
        // url
        assertEquals("a+b%26c", si.$("${kw | url}"));
        System.out.println(si.$("${长文本 | abbr(20, ...<已省略部分内容>...)}"));
        System.out.println(si.$("${长文本 | abbr(20, ……<已省略部分内容>……)}"));
    }

    @Test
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
        assertThrows(com.iofairy.except.UndefinedVariableException.class, () -> si.$("${account | upper}"));
    }

    @Test
    public void testPipelineSyntaxEdgeCases() {
        SI si = SI.of("name", "zhangsan", "code", "abc123DEF");

        // 无括号与有括号的无参过滤器等价
        assertEquals("ZHANGSAN", si.$("${name | upper()}"));
        // 裸参数与引号参数等价（不含逗号的参数）
        assertEquals("abc", si.$("${code | substr(0, 3)}"));
        assertEquals("abc", si.$("${code | substr('0', '3')}"));
        assertEquals("abc", si.$("${code | abbr(3)}"));
        assertEquals("abc", si.$("${code | abbr('3')}"));

        // 含逗号的参数（如数字 pattern）必须用引号，裸参数会被逗号拆成多个参数
        SI si2 = SI.of("amount", "1234.56");

        assertEquals("1,234.56", si2.$("${amount | num('#,##0.00')}"));
        // 引号内的 | 不参与管道切分：作为 replace 的参数正常使用
        assertEquals("a-b", si.$("${ | replace('|', '-')}", "a|b"));
        // 引号内含 " | " 不会被误切分
        assertEquals("a - b", si.$("${ | replace(' | ', ' - ')}", "a | b"));
        // || 转义：冒号默认值中输出字面 |
        assertEquals("a | b", si.$("${t: a || b}"));
        // || 转义：裸参数中输出字面 |
        assertEquals(" ", si.$("${ | replace(x||y, ' ')}", "x|y"));
        // 无空格的 | 是普通字符（保持向后兼容，整段作为变量名）
        List<String> names = SI.getVariableNames("${a|b}");
        assertEquals(1, names.size());
        assertEquals("a|b", names.get(0));
    }

    @Test
    public void testUndefinedFilter() {
        SI si = SI.of("name", "zhangsan");
        // 默认：抛 UndefinedFilterException
        UndefinedFilterException e = assertThrows(UndefinedFilterException.class, () -> si.$("${name | unknownFilter}"));
        System.out.println(e.getMessage());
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
    public void testNullSkipsFilterChain() {
        SI si = SI.of("name", "zhangsan", "nothing", null);
        // null 值跳过整条过滤器链
        assertEquals("null", si.$("${nothing | upper | trim}"));
        // 正常值不受影响
        assertEquals("ZHANGSAN", si.$("${name | upper}"));
    }

    @Test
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

    @Test
    public void testGetVariableNamesWithPipeline() {
        // getVariableNames 不受管道影响：只返回变量名
        assertEquals(Arrays.asList("name"), SI.getVariableNames("${name | trim | upper}"));
        assertEquals(Arrays.asList("a", "b"), SI.getVariableNames("${a | upper}x${b: N/A | trim}"));
        assertEquals(Arrays.asList("a|b"), SI.getVariableNames("${a|b}"));
        // 冒号默认值与 :~ 依旧被排除
        assertEquals(Arrays.asList("d"), SI.getVariableNames("${d: 2026-01-01:~ yyyy | upper}"));
    }

    @Test
    public void testPipelineParseErrors() {
        SI si = SI.of("name", "zhangsan");
        // 空过滤器名
        assertThrows(UnexpectedParameterException.class, () -> si.$("${name | }"));
        // 未闭合括号
        assertThrows(UnexpectedParameterException.class, () -> si.$("${name | upper(}"));
        // 未闭合引号
        assertThrows(UnexpectedParameterException.class, () -> si.$("${name | upper('a)}"));
        // 引号参数之间缺逗号
        assertThrows(UnexpectedParameterException.class, () -> si.$("${name | replace('a' 'b')}"));
    }

    @Test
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
    public void testNestedEdgeCases() {
        // 未闭合的 ${ 内部又出现未闭合的 ${：整体回退为普通文本（原样保留）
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
