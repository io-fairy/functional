package com.iofairy.test.si;

import com.iofairy.except.CircularReferencesException;
import com.iofairy.except.UndefinedVariableException;
import com.iofairy.except.UnexpectedParameterException;
import com.iofairy.except.UnexpectedTypeException;
import com.iofairy.si.SI;
import com.iofairy.si.StringExtractor;
import com.iofairy.si.StringToken;
import com.iofairy.si.StringType;
import com.iofairy.tuple.Tuple;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SI 插值器（Interpolator）的测试。
 * <p>
 * 分组：实例插值 / 静态插值 / 冒号默认值 / 元字符 / 值管理（add/del/set）/
 * 工厂方法（init/load/of）/ 非法参数 / StringExtractor / 异常行为 / 嵌套插值 / 日期 pattern / 变量名提取。
 * 每个用例独立可运行，断言正序 (expected, actual)。
 * </p>
 *
 * @author GG
 * @version 2.0
 */
@DisplayName("SI 插值器（Interpolator）")
public class InterpolatorTest {

    /* ==================== 外层静态参数 Provider ==================== */

    /**
     * 静态插值 SI.$() 的参数化用例。
     * <p>Arguments: (用例说明, 模板 source, 期望结果, 位置参数数组)。
     * 参数数组直接传给 varargs，保留原始调用的 varargs 语义。</p>
     */
    static Stream<Arguments> staticInterpolationCases() {
        // 占位符带默认值 / 双冒号 / 换行的混合模板
        String tpl06 = "${NAME}--${ID: abcd}--${ID::abcd}--${nick\nName: Jack}--${ID::abcd}--${height: 180}";
        // 空默认值 / 空占位符 key / 元字符的混合模板
        String tpl10 = "${ID: : }--${: empty}--${ID: }--${}--${}{a}--${:}";
        // StringBuffer 场景（CharSequence 重载）
        StringBuffer sb2 = new StringBuffer();
        StringBuffer sb3 = new StringBuffer();
        sb3.append((Object) null);
        StringBuffer sb4 = new StringBuffer();
        sb4.append((Object) null);
        sb4.append("${: empty}--${");
        sb4.append("ID: }--${");
        sb4.append("}");
        Object[] sevenArgs = {null, 789, "a", 'b', "c", "d", 'e'};

        return Stream.of(
                // ${nick\nName: Jack}：${} 内不能包含换行，无法解析，整段按普通文本保留
                // 原调用 SI.$(tpl, null)：单个 null 字面量在 varargs 位置直接作为数组引用（args == null），等价于无位置参数
                Arguments.of("值未提供时占位符保留原文",
                        "${NAME}--${age}--${nickName}--${nick\nName: Jack}--${ID}--${height}",
                        "${NAME}--${age}--${nickName}--${nick\nName: Jack}--${ID}--${height}",
                        null),
                // "null" 不是模板（无占位符），原样返回
                Arguments.of("非模板字符串原样返回",
                        "null", "null",
                        null),
                Arguments.of("非模板字符串 + 多余参数被忽略",
                        "null", "null",
                        new Object[]{new Object(), "a", "b"}),
                // 冒号默认值生效：${ID: abcd} → abcd；${height: 180} → 180
                Arguments.of("冒号默认值生效，非法语法保留原文",
                        tpl06, "${NAME}--abcd--${ID::abcd}--${nick\nName: Jack}--${ID::abcd}--180",
                        null),
                Arguments.of("位置参数按序命中占位符",
                        tpl06, "null--789--a--${nick\nName: Jack}--${ID::abcd}--180",
                        new Object[]{null, 789, "a"}),
                Arguments.of("位置参数继续向后命中",
                        tpl06, "null--789--a--${nick\nName: Jack}--b--c",
                        new Object[]{null, 789, "a", 'b', "c"}),
                Arguments.of("多余位置参数被忽略",
                        tpl06, "null--789--a--${nick\nName: Jack}--b--c",
                        new Object[]{null, 789, "a", 'b', "c", "d"}),
                // ${ID: : }：默认值为 " "（冒号后第一个空格是分隔符，第二个空格才是默认值）；args == null，无位置参数
                Arguments.of("空 key 与空默认值的边界",
                        tpl10, ": --empty----$--${a}--${:}",
                        null),
                Arguments.of("空 key 场景 + 位置参数命中",
                        tpl10, "null--789--a--$--${a}--b",
                        sevenArgs),
                Arguments.of("空 key 场景 + 部分位置参数",
                        tpl10, "null--789--a--$--${a}--${:}",
                        new Object[]{null, 789, "a"}),
                // StringBuffer 为 null 时返回 null
                Arguments.of("StringBuffer 空串",
                        sb2, "", null),
                Arguments.of("StringBuffer 内容为字符串 null",
                        sb3, "null", null),
                // sb4 内容：null${: empty}--${ID: }--${} → null + empty + -- + $（args == null，无位置参数）
                Arguments.of("StringBuffer 拼接的模板正常解析",
                        sb4, "nullempty----$", null),
                Arguments.of("StringBuffer 模板 + 多余参数被忽略",
                        sb2, "", sevenArgs),
                Arguments.of("StringBuffer 字符串 null 内容 + 多余参数",
                        sb3, "null", sevenArgs),
                Arguments.of("StringBuffer 模板 + 位置参数命中",
                        sb4, "nullnull--789--$", sevenArgs)
        );
    }

    /**
     * SI.getVariableNames 的参数化用例。Arguments: (输入, 期望变量名列表)
     */
    static Stream<Arguments> variableNamesCases() {
        return Stream.of(
                // 普通变量，按出现顺序返回
                Arguments.of("${NAME}--${age}--${nickName}", Arrays.asList("NAME", "age", "nickName")),
                // 默认值、日期 pattern 与两者并存时，均只取变量名（':' 后、':~' 后都不算变量名）
                Arguments.of("${ID: abcd}--${create_time:~ yyyy/MM/dd}--${create_time: 2025-01-01:~ yyyyMMdd}",
                        Arrays.asList("ID", "create_time", "create_time")),
                // ${} 是转义成字面量 $ 的元字符，不算变量；${nick\nName: Jack} 含换行无法匹配，不算变量
                Arguments.of("${ip}--$${port}--${}--${nick\nName: Jack}", Arrays.asList("ip", "port")),
                // 重复变量名保留（不去重）
                Arguments.of("${a}-${b}-${a}", Arrays.asList("a", "b", "a")),
                // 变量名不做 trim，与 $() 解析规则保持一致
                Arguments.of("${: empty}--${ID1: }--${ ID1 }", Arrays.asList("", "ID1", " ID1 ")),
                // 无占位符 / null / 空白字符串，返回空列表
                Arguments.of("no placeholder here", Collections.emptyList()),
                Arguments.of("", Collections.emptyList()),
                Arguments.of("   ", Collections.emptyList()),
                Arguments.of(null, Collections.emptyList()),
                // StringBuilder 等 CharSequence 也可传入
                Arguments.of(new StringBuilder("${x}${y}"), Arrays.asList("x", "y"))
        );
    }

    /**
     * SI.getVariableNameSet 的参数化用例。Arguments: (输入, 期望变量名 Set)
     */
    static Stream<Arguments> variableNameSetCases() {
        return Stream.of(
                // 保序去重：保留首次出现的顺序
                Arguments.of("${NAME}-${age}-${NAME}-${nickName}-${age}",
                        new LinkedHashSet<>(Arrays.asList("NAME", "age", "nickName"))),
                // 默认值、pattern、转义符、无 trim 的解析规则与 getVariableNames 一致
                Arguments.of("${ID: abcd}--${create_time:~ yyyy/MM/dd}--${ID: 123}--${ ID1 }--${ ID1 }--${}{key1}--${}",
                        new LinkedHashSet<>(Arrays.asList("ID", "create_time", " ID1 "))),
                // 无占位符 / null / 空白字符串，返回空 Set
                Arguments.of("no placeholder here", Collections.emptySet()),
                Arguments.of(null, Collections.emptySet()),
                Arguments.of("   ", Collections.emptySet()),
                // StringBuilder 等 CharSequence 也可传入
                Arguments.of(new StringBuilder("${x}${y}"), new LinkedHashSet<>(Arrays.asList("x", "y")))
        );
    }

    /* ==================== 分组测试 ==================== */

    @Nested
    @DisplayName("实例插值 si.$()")
    class InstanceInterpolation {

        @Test
        @DisplayName("两个 Tuple 混合插值，未命中占位符保留原文")
        public void testInterpolator() {
            Tuple t1 = Tuple.of("zs", 123456).alias("NAME", "ID");
            Tuple t2 = Tuple.of(20, "tom", 190.5).alias("age", "nickName", "height");
            // ${nick\nName: Jack}: ${} can't contain \n, it will be ignore
            String parse = SI.of(t1, t2).$("${NAME}--${age}--${nickName}--${nick\nName: Jack}--${ID}--${height}");

            assertEquals("zs--20--tom--${nick\nName: Jack}--123456--190.5", parse);
        }

        @Test
        @DisplayName("Tuple.toSI 后按别名插值")
        public void testInterpolator1() {
            SI si = Tuple.of("zs", 20, "tom", 190.5, 123456).alias("name", "age", "nickName", "height", "id").toSI();

            String parse = si.$("${name}--${age}--${nickName}--${id}--${height}");

            assertEquals("zs--20--tom--123456--190.5", parse);
        }

        @Test
        @DisplayName("模板前后缀普通字符保留原文")
        public void testInterpolator2() {
            SI si = Tuple.of("zs", 20, "tom", 190.5, 123456).alias("name", "age", "nickName", "height", "id").toSI();

            String parse = si.$("--${name}--${age}--${nickName}--${id}--${height}--");

            assertEquals("--zs--20--tom--123456--190.5--", parse);
        }

        @Test
        @DisplayName("普通字符串（含残缺占位符）原样返回")
        public void testNormalString() {
            SI si0 = Tuple.of("zs", 123456).alias("NAME", "ID").toSI();
            String parse = si0.$("");
            assertEquals("", parse);
            parse = si0.$("abcdefg");
            assertEquals("abcdefg", parse);
            parse = si0.$("abcdefg${==");
            assertEquals("abcdefg${==", parse);
        }
    }

    @Nested
    @DisplayName("静态插值 SI.$()")
    class StaticInterpolation {

        @Test
        @DisplayName("source 为 null 时返回 null，与位置参数无关")
        public void nullSourceShouldReturnNull() {
            assertNull(SI.$(null, null));
            assertNull(SI.$(null, new Object(), "a", "b"));
            StringBuffer sb1 = null;
            assertNull(SI.$(sb1, null));
            assertNull(SI.$(sb1, null, 789, "a", 'b', "c", "d", 'e'));
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.InterpolatorTest#staticInterpolationCases")
        @DisplayName("静态插值参数化用例")
        public void testStaticInterpolation(String label, CharSequence source, String expected, Object[] args) {
            assertEquals(expected, SI.$(source, args), label);
        }
    }

    @Nested
    @DisplayName("冒号默认值（': ' 分隔符）")
    class DefaultValue {

        @Test
        @DisplayName("默认值与未命中占位符的混合行为")
        public void testDefaultValue() {
            // use ": " set default value
            String source = "${NAME}--${NAME: tom}--${age: 20}--${ID1:}" +
                    "--${ ID1 }--${ID1: }--${id1}--${age::20}--${ID}" +
                    "--${ ID1:  }--${ID: 123456}";
            Tuple t1 = Tuple.of("zs", null).alias("NAME", "ID");
            SI si = SI.of(t1, null, Tuple.empty());
            String parse = si.$(source);

            assertEquals("zs--zs--20--${ID1:}--${ ID1 }----${id1}--${age::20}--null-- --null", parse);
        }

        @Test
        @DisplayName("空 key 占位符与默认值组合")
        public void testDefaultValue1() {
            // use ": " set default value
            String source = "ID1: ${ID1: }--${ID1: : }--${ID: : }--${ID: }--${: }--${ID1: }";
            SI si = Tuple.of("123456", "emptyKey").alias("ID1", "").toSI();
            String parse = si.$(source);

            assertEquals("ID1: 123456--123456--: ----emptyKey--123456", parse);
        }

        @Test
        @DisplayName("无 alias Tuple 与空默认值组合")
        public void testDefaultValue2() {
            // use ": " set default value
            String source = "--ID1: ${ID1: }--${ID1: : }--${ID: : }--${: empty}--${ID: }--";
            SI si = Tuple.of("123456").alias("ID1").toSI();
            String parse = si.$(source);

            assertEquals("--ID1: 123456--123456--: --empty----", parse);
        }

        @Test
        @DisplayName("默认值 + 位置命中 + 双冒号非法语法混合")
        public void testDefaultValue3() {
            // use ": " set default value
            String source = "${NAME}--${NAME: tom}--${age: 20}--${ID1:}" +
                    "--${ ID1 }--ID1: ${ID1: }--${ID2: }--${id1}--${age::20}--${ID}" +
                    "--${ ID1:  }--${ID: 123456}";
            Tuple t1 = Tuple.of("zs", null, "id1-123456").alias("NAME", "ID", "ID1");
            SI si = SI.of(t1, null, Tuple.empty());
            String parse = si.$(source);

            assertEquals("zs--zs--20--${ID1:}--${ ID1 }--ID1: id1-123456----${id1}--${age::20}--null-- --null", parse);
        }
    }

    @Nested
    @DisplayName("元字符转义")
    class MetaChar {

        @Test
        @DisplayName("${} 转义为 $，$$ 前缀阻止占位符解析")
        public void testMetaChar() {
            SI si = Tuple.of("zs", 123456).alias("NAME", "ID").toSI();
            // ${} will be parsed $
            String parse = si.$("${NAME}--$${ID}--$$$${ID}--${}{ID}--${}");

            assertEquals("zs--$123456--$$$123456--${ID}--$", parse);
        }
    }

    @Nested
    @DisplayName("值管理（add / del / set / toSI）")
    class ValueManagement {

        @Test
        @DisplayName("toSI 默认别名 _1/_2 与 add/del/set 的值替换序列")
        public void testTupleToSI() {
            String source = "${NAME}--${age: 18}--${nickName}--${ID}--${height}--${_1}--${_2}";

            SI si0 = Tuple.of("zs", 123456).alias("NAME", "ID").toSI();
            String parse = si0.$(source);
            assertEquals("zs--18--${nickName}--123456--${height}--${_1}--${_2}", parse);

            SI si1 = Tuple.of("zs", 123456).toSI();   // alias is _1, _2
            parse = si1.$(source);
            assertEquals("${NAME}--18--${nickName}--${ID}--${height}--zs--123456", parse);

            /*
             * add, del, set
             */
            SI si = Tuple.of().toSI();
            parse = si.$(source);
            assertEquals("${NAME}--18--${nickName}--${ID}--${height}--${_1}--${_2}", parse);

            Tuple t2 = Tuple.of(20, "tom").alias("age", "nickName");
            si.add(t2);         // add
            parse = si.$(source);
            assertEquals("${NAME}--20--tom--${ID}--${height}--${_1}--${_2}", parse);

            HashMap<String, Object> hashMap = new HashMap<>();
            hashMap.put("height", 175);
            si.add(hashMap);    // add
            parse = si.$(source);
            assertEquals("${NAME}--20--tom--${ID}--175--${_1}--${_2}", parse);

            si.del("age", "nickName");  // delete
            parse = si.$(source);
            assertEquals("${NAME}--18--${nickName}--${ID}--175--${_1}--${_2}", parse);

            Tuple t3 = Tuple.of(20, "tom").alias("age", "nickName");
            si.set(t3);             // set
            parse = si.$(source);
            assertEquals("${NAME}--20--tom--${ID}--${height}--${_1}--${_2}", parse);

            Tuple t4 = Tuple.of();
            si.set(t4);             // set
            parse = si.$(source);
            assertEquals("${NAME}--18--${nickName}--${ID}--${height}--${_1}--${_2}", parse);
        }

        @Test
        @DisplayName("SI.of 起始值的 add/del/set 序列")
        public void testAddSetDel() {
            String source = "${NAME}--${age}--${nickName}--${ID}--${height}";

            Tuple t1 = Tuple.of("zs", 123456).alias("NAME", "ID");
            SI si = SI.of(t1);
            String parse = si.$(source);
            assertEquals("zs--${age}--${nickName}--123456--${height}", parse);

            Tuple t2 = Tuple.of(20, "tom").alias("age", "nickName");
            si.add(t2);         // add
            parse = si.$(source);
            assertEquals("zs--20--tom--123456--${height}", parse);

            HashMap<String, Object> hashMap = new HashMap<>();
            hashMap.put("height", 175);
            si.add(hashMap);    // add
            parse = si.$(source);
            assertEquals("zs--20--tom--123456--175", parse);

            si.del("age", "nickName");  // delete
            parse = si.$(source);
            assertEquals("zs--${age}--${nickName}--123456--175", parse);

            Tuple t3 = Tuple.of(20, "tom").alias("age", "nickName");
            si.set(t3);             // set
            parse = si.$(source);
            assertEquals("${NAME}--20--tom--${ID}--${height}", parse);
        }
    }

    @Nested
    @DisplayName("工厂方法（init / load / of）")
    class FactoryMethods {

        /**
         * 断言四种 key 对齐风格（前置空格 / 后置空格 / 全角空格 / 多种分隔符）解析结果一致。
         */
        private void assertDbInfo(SI si, String expected) {
            String infoTemplate = "ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}";
            String dbInfo = si.$(infoTemplate);
            assertEquals(expected, dbInfo);
        }

        @Test
        @DisplayName("SI.init 六种 key 对齐风格均正确解析")
        public void testInit() {
            String expected = "ip: 127.0.0.1---port: 3306---db: testdb---otherInfo: (\"isCluster\", true)";

            SI s1 = SI.init("         ip ->", "127.0.0.1",
                            "         db ->", "testdb",
                            "       port ->", 3306,
                            "     dbType ->", "mysql",
                            " other_info ->", Tuple.of("isCluster", true),
                            "description ->", new Object());
            assertDbInfo(s1, expected);

            SI s2 = SI.init("ip          ->", "127.0.0.1",
                            "db          ->", "testdb",
                            "port        ->", 3306,
                            "dbType      ->", "mysql",
                            "other_info  ->", Tuple.of("isCluster", true),
                            "description ->", new Object());
            assertDbInfo(s2, expected);

            SI s3 = SI.init("ip          ->　", "127.0.0.1",
                            "db          ->　", "testdb",
                            "port        ->　", 3306,
                            "dbType      ->　", "mysql",
                            "other_info  ->　", Tuple.of("isCluster", true),
                            "            ->　", null,
                            "description ->　", new Object());
            assertDbInfo(s3, expected);

            SI s4 = SI.init("ip          >>> \n　", "127.0.0.1",
                            "db          >>> \n　", "testdb",
                            "port        >>> \n　", 3306,
                            "dbType      >>> \n　", "mysql",
                            "other_info  >>> \n　", Tuple.of("isCluster", true),
                            "            >>> \n　", null,
                            "description >>> \n　", new Object());
            assertDbInfo(s4, expected);

            SI s5 = SI.init("ip          >>　", "127.0.0.1",
                            "db          >>　", "testdb",
                            "port        >>　", 3306,
                            "dbType      >>　", "mysql",
                            "other_info  >>　", Tuple.of("isCluster", true),
                            "            >>　", null,
                            "description >>　", new Object());
            assertDbInfo(s5, expected);

            SI s6 = SI.init("         ip >>> ", "127.0.0.1",
                            "         db >>> ", "testdb",
                            "       port >>> ", 3306,
                            "            >>> ", null,
                            "description >>> ", new Object());

            s6.fill("     dbType >>> ", "mysql",
                    " other_info >>> ", Tuple.of("isCluster", true));

            assertDbInfo(s6, expected);
        }

        @Test
        @DisplayName("SI.load 紧凑 key 风格与模板端空格容忍")
        public void testLoad() {
            SI si = SI.load("ip ->", "127.0.0.1",
                    "port ->", 3306,
                    "db ->", "testdb",
                    "dbType ->", "mysql",
                    "other_info ->", Tuple.of("isCluster", true),
                    "description ->", new Object());

            String dbInfo = si.$("ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}");
            assertEquals("ip: 127.0.0.1---port: 3306---db: testdb---otherInfo: (\"isCluster\", true)", dbInfo);

            SI s2 = SI.load("   ip  ->", "127.0.0.1",
                    "   port    ->", 3306,
                    "   db  ->", "testdb",
                    "   dbType  ->", "mysql",
                    "   other_info ->", Tuple.of("isCluster", true),
                    "   description ->", new Object());

            String dbInfo2 = s2.$("ip: ${   ip }---port: ${   port   }---db: ${   db }---otherInfo: ${   other_info}");
            assertEquals("ip: 127.0.0.1---port: 3306---db: testdb---otherInfo: (\"isCluster\", true)", dbInfo2);
        }

        @Test
        @DisplayName("SI.of 键值对直接构建")
        public void testOfPairs() {
            SI si = SI.of("ip", "127.0.0.1",
                    "port", 3306,
                    "db", "testdb",
                    "dbType", "mysql",
                    "other_info", Tuple.of("isCluster", true),
                    "description", new Object());

            String dbInfo = si.$("ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}");
            assertEquals("ip: 127.0.0.1---port: 3306---db: testdb---otherInfo: (\"isCluster\", true)", dbInfo);
        }
    }

    @Nested
    @DisplayName("非法参数与 null 输入")
    class InvalidArguments {

        @Test
        @DisplayName("null 输入静默接受，非法 key 分隔符抛异常")
        public void testNull() {
            SI si = new SI(null, Tuple.empty());
            SI si1 = new SI((Tuple) null);
            SI si2 = Tuple.of(null).toSI();
            Map<String, Object> nullMap = null;
            SI.of();
            SI.of((Tuple[]) null);
            SI.of((Map<String, Object>) null);
            SI.of(nullMap);
            SI.load();
            SI.load(null);
            SI.init();
            SI.init(null);
            SI.init(" ->", null);
            SI.init("   ->   ", null);
            SI.init("   >>>   ", null);
            SI.init("   >>   ", null);
            SI.load(" ->", null);
            SI.load(" >>>", null);
            SI.load(" >>", null);
            assertThrows(NullPointerException.class, () -> SI.init(null, null));
            assertThrows(UnexpectedTypeException.class, () -> SI.init(new Object(), null));
            assertThrows(RuntimeException.class, () -> SI.init(null, null, null));
            assertThrows(UnexpectedParameterException.class, () -> SI.init("", null));
            assertThrows(UnexpectedParameterException.class, () -> SI.init("->", null));

            // key 必须以 " ->" / " >>>" / " >>" 结尾，" >>>>" 不合法
            UnexpectedParameterException e =
                    assertThrows(UnexpectedParameterException.class, () -> SI.init(" >>>>", null));
            assertEquals("Index: 0. This parameter is a key, the key must be end with \" ->\" or \" >>>\" or \" >>\". ",
                    e.getMessage());
            assertThrows(UnexpectedParameterException.class, () -> SI.load("->", null));
            assertThrows(UnexpectedParameterException.class, () -> SI.load(" -> ", null));
            assertThrows(UnexpectedParameterException.class, () -> SI.load(" >>> ", null));
            assertThrows(UnexpectedParameterException.class, () -> SI.load(" >> ", null));
        }
    }

    @Nested
    @DisplayName("StringExtractor.split")
    class StringExtractorSplit {

        @Test
        @DisplayName("空串返回空列表，普通文本切出单个 STRING token")
        public void testStringExtractor() {
            List<StringToken> emptyTokens = StringExtractor.split("");
            assertTrue(emptyTokens.isEmpty());

            List<StringToken> tokens = StringExtractor.split("abcd===1234===");
            assertEquals(1, tokens.size());
            StringToken token = tokens.get(0);
            assertEquals(StringType.STRING, token.getType());
            assertEquals("abcd===1234===", token.getValue());
            assertEquals("abcd===1234===", token.getOriginValue());
        }
    }

    @Nested
    @DisplayName("异常行为")
    class ExceptionBehavior {

        @Test
        @DisplayName("开启未定义变量异常后，缺失占位符抛 UndefinedVariableException")
        public void testInterpolatorException() {
            Tuple t1 = Tuple.of("zs", 123456).alias("NAME", "ID");
            Tuple t2 = Tuple.of(20, "tom", 190.5).alias("age", "nickName", "height");
            SI si = SI.of(t1, t2).setEnableUndefinedVariableException(true);

            UndefinedVariableException e = assertThrows(UndefinedVariableException.class,
                    () -> si.$("${NAME}--${age}--${nickName}--${name}--${ID}--${height}"));
            assertEquals("Cannot resolve variable `name` in \"${NAME}--${age}--${nickName}--${name}--${ID}--${height}\". ",
                    e.getMessage());
        }

        @Test
        @DisplayName("循环引用：值链触发检测抛异常，模板端换行占位符保留原文")
        public void testCheckCyclic() {
            HashMap<String, Object> hashMap = new HashMap<>();
            hashMap.put("one", "-${four}-${three}-${two}");
            hashMap.put("two", "${three}");
            hashMap.put("three", "${a: ${a: ${number\n}}}");
            hashMap.put("four", 4);
            hashMap.put("five", 5);
            hashMap.put("five$", "${number\n}");
            hashMap.put("six", "${}");
            hashMap.put("number\n", "${one}");

            SI si = SI.of(hashMap).setEnableNestedSI(true);

            /* 模板端 ${number\n} 含换行无法解析，整段按普通文本保留 */
            assertEquals("5--${number\n}", si.$("${five}--${number\n}"));

            // 值命中优先于冒号默认值：默认值不参与解析，无循环
            assertEquals("5", si.$("${five: ${number\n}}"));

            // 元字符拼接：${five${six}} → key 变为 five$，值的解析链触发循环检测
            CircularReferencesException e = assertThrows(CircularReferencesException.class, () -> si.$("${five${six}}"));
            assertEquals("Circular references in string interpolation of \"${five${six}}\": five$ -> number\n -> one -> three -> number\n",
                    e.getMessage());

            // 默认值引用到命中变量：${key} 缺失 → 保持原文 → five 值命中返回 5
            assertEquals("5", si.$("${five: ${key}}"));
        }

        @Test
        @DisplayName("多层嵌套循环引用抛异常；关闭值内 SI 后保留原文")
        public void testCheckCyclic1() {
            Map<String, Object> map = new HashMap<>();
            map.put("one", "${number.${order.${level}}}");
            map.put("order", "1");
            map.put("order.1", "2");
            map.put("level", "1");
            map.put("number.2", "${one}");
            map.put("number.1", "${one}");
            String tpl = "${number.${order.${level}}}abc}";
            SI si = SI.of(map).setEnableNestedSI(true);

            CircularReferencesException e = assertThrows(CircularReferencesException.class, () -> si.$(tpl));
            assertEquals("Circular references in string interpolation of \"${number.${order.${level}}}abc}\": number.2 -> one -> number.2",
                    e.getMessage());

            si.setEnableSIInValues(false);
            String $ = si.$(tpl);
            assertEquals("${one}abc}", $);
        }
    }

    @Nested
    @DisplayName("嵌套插值（setEnableNestedSI）")
    class NestedInterpolation {

        @Test
        @DisplayName("嵌套解析：元字符与未命中变量的降级行为")
        public void testEnableNestedParse() {
            String tpl = "${key}{}";
            SI si = Tuple.of("$").alias("key").toSI();
            String $ = si.$(tpl);
            assertEquals("${}", $);

            tpl = "${a.${}${b}: ${c}.${d}.${}name}--${e${f}}}";

            si = Tuple.of("6", "7", "8", "e8value").alias("b", "c", "f", "e8").toSI();
            $ = si.$(tpl);
            assertEquals("${a.$6: 7.${d}.$name}--${e8}}", $);

            si = Tuple.of("6", "7", "8").alias("b", "c", "f").toSI();
            $ = si.$(tpl);
            assertEquals("${a.$6: 7.${d}.$name}--${e8}}", $);

            si = Tuple.of("6", "7", "8").alias("b", "c", "d").toSI();
            $ = si.$(tpl);
            assertEquals("${a.$6: 7.8.$name}--${e${f}}}", $);
        }

        @Test
        @DisplayName("分层配置嵌套解析：add 渐进补值")
        public void testEnableNestedParse1() {
            String tpl = "${${dbType}.${order}.dbName: ${${defaultDbType}.${defaultOrder}.dbName}}---}}}" +
                    "---${${dbType}.${order}.password: ${${defaultDbType}.${defaultOrder}.password: mysql**sa-pass}}";
            Map<String, String> map = new HashMap<>();
            map.put("dbType", "ORACLE");
            map.put("order", "1");
            map.put("defaultDbType", "mysql");

            SI si = SI.of(map).setEnableNestedSI(true);

            String $ = si.$(tpl);
            assertEquals("${mysql.${defaultOrder}.dbName}---}}}---mysql**sa-pass", $);

            si.add("defaultOrder", "2", "mysql.2.dbName", "mysqlDb");
            $ = si.$(tpl);
            assertEquals("mysqlDb---}}}---mysql**sa-pass", $);

            si.add("ORACLE.1.dbName", "oracledb", "mysql.2.password", "\\mysql**edb");
            $ = si.$(tpl);
            assertEquals("oracledb---}}}---\\mysql**edb", $);

            si.add("ORACLE.1.password", "oracl{}{abc}*edb");
            $ = si.$(tpl);
            assertEquals("oracledb---}}}---oracl{}{abc}*edb", $);
        }

        @Test
        @DisplayName("全默认值模板：缺失全部变量时冒号默认值逐层兜底")
        public void testEnableNestedParse2() {
            String tpl = "${}{${dbType: sqlserver}.${order: 2}.dbName: ${${defaultDbType: mysql}.${defaultOrder: 1}.password: mysql**sa-pass}}";

            SI si = SI.of().setEnableNestedSI(true);

            String $ = si.$(tpl);
            assertEquals("${sqlserver.2.dbName: mysql**sa-pass}", $);
        }

        @Test
        @DisplayName("复杂嵌套边界：Tuple 值 / 空 key 补值 / 循环引用 / 策略优先级")
        public void testEnableNestedParse3() {
            Map<String, Object> valueMap = new HashMap<>();
            valueMap.put("order", "这是order的值");
            valueMap.put("带{的key", "value这是带{的值！");
            valueMap.put("level", "1");
            valueMap.put("number.1", new ArrayList<Tuple>() {{
                add(Tuple.of("${带{的key}", "${a2: ${a3: ${}{a\nb}}}", "${c\ne}", "${a3: ${: }}"));
            }});
            valueMap.put("${a\nb}", "带换行符");
            valueMap.put("a", "--${b}--");
            valueMap.put("b", null);
            valueMap.put("a1", "**${a2: ${level}-${level}}**");
            valueMap.put("c1", "${a3: ${a4}}");

            String tpl = "${--${{--${number: ${number.${level}}}--${a}--${a}--${a1}--${c1}--${: }--${";

            SI si = SI.of(valueMap).setEnableNestedSI(true);

            String $ = si.$(tpl);
            assertEquals("${--${{--[(\"value这是带{的值！\", \"${a\nb}\", \"${c\ne}\", \"\")]----null------null----**1-1**--${a4}----${", $);

            si.add("", "empty string value.");
            $ = si.$(tpl);
            assertEquals("${--${{--[(\"value这是带{的值！\", \"${a\nb}\", \"${c\ne}\", \"empty string value.\")]----null------null----**1-1**--${a4}--empty string value.--${", $);

            si.add("c\ne", "${a}");
            si.add("b", "${${}{e}}");   // ${${}{e}} 中的 key 为 ${e 而不是：${e}
            si.add("${e", "${c\ne}");

            // 循环引用：number.1 → c\ne → a → b → ${e → c\ne
            CircularReferencesException e1 = assertThrows(CircularReferencesException.class, () -> si.$(tpl));
            assertEquals("Circular references in string interpolation of \"${--${{--${number: ${number.${level}}}--${a}--${a}--${a1}--${c1}--${: }--${\": number.1 -> c\ne -> a -> b -> ${e -> c\ne",
                    e1.getMessage());

            si.setEnableUndefinedVariableException(true);
            /*
             * 0.7.0 行为变更：占位符有冒号默认值时，优先使用冒号默认值，不再抛 UndefinedVariableException。
             * `${number: ${number.${level}}}` 进入默认值解析后命中循环引用，
             * 故此时抛出的异常与未开老开关时（上方断言）完全一致。
             */
            CircularReferencesException e2 = assertThrows(CircularReferencesException.class, () -> si.$(tpl));
            assertEquals("Circular references in string interpolation of \"${--${{--${number: ${number.${level}}}--${a}--${a}--${a1}--${c1}--${: }--${\": number.1 -> c\ne -> a -> b -> ${e -> c\ne",
                    e2.getMessage());
        }

        @Test
        @DisplayName("init 构建的值支持嵌套解析（-> 与 >> 两种分隔符）")
        public void testInitForNestedParse() {
            String infoTemplate = "ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}";
            String expected = "ip: 127.0.0.1---port: 3306---db: testdb---otherInfo: (\"isCluster\", \"this is description.\")";

            SI s1 = SI.init("         ip ->", "127.0.0.1",
                            "         db ->", "testdb",
                            "       port ->", 3306,
                            "     dbType ->", "mysql",
                            " other_info ->", Tuple.of("isCluster", "${: ${这是一个描述}}"),
                            " 这是一个描述 ->", "this is description.")
                    .setEnableNestedSI(true);

            String dbInfo = s1.$(infoTemplate);
            assertEquals(expected, dbInfo);

            s1 = SI.init("         ip >> ", "127.0.0.1",
                            "         db >> ", "testdb",
                            "       port >> ", 3306,
                            "     dbType >> ", "mysql",
                            " other_info >> ", Tuple.of("isCluster", "${: ${这是一个描述}}"),
                            " 这是一个描述 >> ", "this is description.")
                    .setEnableNestedSI(true);

            dbInfo = s1.$(infoTemplate);
            assertEquals(expected, dbInfo);
        }
    }

    @Nested
    @DisplayName("日期 pattern（':~' 后缀）")
    class DatePattern {

        @Test
        @DisplayName("值命中 / 缺省值 / 自描述时区串三种 pattern 场景")
        public void testInterpolatorPattern() {
            String tpl = "ip: ${ip}---create_time1: ${create_time} ---port: ${port}---create_time2: ${create_time:~ yyyy/MM/dd'T'HH:mm:ss.SSS}";
            SI si = Tuple.of("127.0.0.1", "22", "2025/08/2 10:05:01").alias("ip", "port", "create_time").toSI();
            String result = si.$(tpl);
            assertEquals("ip: 127.0.0.1---create_time1: 2025/08/2 10:05:01 ---port: 22---create_time2: 2025/08/02T10:05:01.000", result);

            tpl = "ip: ${ip}---create_time1: ${create_time} ---port: ${port}---create_time2: ${create_time: 2025/08/2 10:05:01:~ yyyy/MM/dd'T'HH:mm:ss.SSS}";
            si = Tuple.of("127.0.0.1", "22").alias("ip", "port").toSI();
            result = si.$(tpl);
            assertEquals("ip: 127.0.0.1---create_time1: ${create_time} ---port: 22---create_time2: 2025/08/02T10:05:01.000", result);

            tpl = "ip: ${ip}---create_time1: ${create_time:~ yyyy/MM/dd'T'HH:mm:ss.SSS}---create_time2: ${create_time: 20250802100501:~ yyyy/MM/dd'T'HH:mm:ss.SSS '['xxx']'} ---port: ${port}---create_time3: ${create_time: 2025/08/2 10:05:01:~ yyyy/MM/dd'T'HH:mm:ss.SSS}";
            result = SI.$(tpl, "127.0.0.1", null, "2025-08-15 20:30:01 [+00:00]");
            assertEquals("ip: 127.0.0.1---create_time1: null---create_time2: 2025/08/15T20:30:01.000 [+00:00] ---port: ${port}---create_time3: 2025/08/02T10:05:01.000", result);
        }
    }

    @Nested
    @DisplayName("变量名提取（getVariableNames / getVariableNameSet）")
    class VariableNames {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.InterpolatorTest#variableNamesCases")
        @DisplayName("getVariableNames：按出现顺序返回变量名列表")
        public void testGetVariableNames(CharSequence source, List<String> expected) {
            assertEquals(expected, SI.getVariableNames(source));
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.si.InterpolatorTest#variableNameSetCases")
        @DisplayName("getVariableNameSet：保序去重返回变量名集合")
        public void testGetVariableNameSet(CharSequence source, Set<String> expected) {
            assertEquals(expected, SI.getVariableNameSet(source));
        }
    }

}
