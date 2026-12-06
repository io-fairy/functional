package com.iofairy.test.si;

import com.iofairy.except.UndefinedVariableException;
import com.iofairy.si.SI;
import com.iofairy.si.UndefinedVariablePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SI 变量未定义策略（UndefinedVariablePolicy）测试。
 * <p>
 * 解析顺序（三条路径一致）：① 值命中 → ② 冒号默认值（任何策略下优先，不抛异常）→ ③ 按生效策略（KEEP/DEFAULT/EXCEPTION）
 * 分组：实例路径 si.$() / 静态路径 SI.$() / 嵌套模式 setEnableNestedSI(true)。
 * </p>
 *
 * @author GG
 * @version 2.0
 */
@DisplayName("SI 变量未定义策略（UndefinedVariablePolicy）")
public class SIUndefinedVariablePolicyTest {

    /**
     * 全局配置是静态的，每个用例前重置，避免相互影响
     */
    @BeforeEach
    public void resetGlobalConfig() {
        SI.setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy.KEEP);
        SI.setGlobalUndefinedVariableValue("");
    }

    @Nested
    @DisplayName("实例路径 si.$()")
    class InstancePath {

        @Test
        @DisplayName("KEEP 策略（默认）：行为与 0.6.1 完全一致")
        public void testInstanceKeepPolicy() {
            SI si = SI.of("name", "zhangsan", "dt", "2026/11/27 12:00:01");

            // 值命中
            assertEquals("hello zhangsan", si.$("hello ${name}"));

            // 值命中 + pattern
            assertEquals("date: 2026/11/27", si.$("date: ${dt:~ yyyy/MM/dd}"));

            // 缺失 + 冒号默认值（无 pattern）→ 用冒号默认值
            assertEquals("hello world", si.$("hello ${name2: world}"));

            // 缺失 + 冒号默认值 + pattern → 冒号默认值按 pattern 格式化
            assertEquals("date: 2026/11/27", si.$("date: ${dt2: 2026/11/27 12:00:01:~ yyyy/MM/dd}"));

            // 缺失 + 无冒号默认值 → 保持原文
            assertEquals("hello ${age}", si.$("hello ${age}"));

            // 缺失 + 无冒号默认值 + pattern → 保持原文
            assertEquals("date: ${dt3:~ yyyy/MM/dd}", si.$("date: ${dt3:~ yyyy/MM/dd}"));

            // ${} 转义不受影响
            assertEquals("$ 100", si.$("${} 100"));
        }

        @Test
        @DisplayName("DEFAULT 策略：缺失时用默认值，冒号默认值优先")
        public void testInstanceDefaultPolicy() {
            SI si = SI.of("name", "zhangsan").setUndefinedVariablePolicy(UndefinedVariablePolicy.DEFAULT);

            // 未配置缺失默认值 → 空字符串
            assertEquals("hello ", si.$("hello ${age}"));

            // 配置缺失默认值
            si.setUndefinedVariableValue("unknown");
            assertEquals("hello unknown", si.$("hello ${age}"));

            // 配置 "null" 字符串 → 渲染 null 文本
            si.setUndefinedVariableValue("null");
            assertEquals("hello null", si.$("hello ${age}"));

            // 冒号默认值优先于缺失默认值
            assertEquals("hello N/A", si.$("hello ${age2: N/A}"));

            // 缺失默认值不做 pattern 格式化，原样输出
            si.setUndefinedVariableValue("2026-01-01");
            assertEquals("date: 2026-01-01", si.$("date: ${dt:~ yyyy/MM/dd}"));

            // 值命中时策略不起作用
            assertEquals("hello zhangsan", si.$("hello ${name}"));
        }

        @Test
        @DisplayName("EXCEPTION 策略：抛 UndefinedVariableException；冒号默认值优先，不抛异常")
        public void testInstanceExceptionPolicy() {
            SI si = SI.of("name", "zhangsan").setUndefinedVariablePolicy(UndefinedVariablePolicy.EXCEPTION);

            // 值命中，正常插值
            assertEquals("hello zhangsan", si.$("hello ${name}"));

            // 缺失 + 无冒号默认值 → 抛异常
            UndefinedVariableException e = assertThrows(UndefinedVariableException.class, () -> si.$("hello ${age}"));
            assertEquals("Cannot resolve variable `age` in \"hello ${age}\". ", e.getMessage());

            // 缺失 + 冒号默认值 → 不抛异常，用冒号默认值（0.6.1 行为修复）
            assertEquals("hello N/A", si.$("hello ${age2: N/A}"));

            // 嵌套缺失同理：EXCEPTION 策略下，无冒号默认值 → 抛异常
            SI si2 = SI.of("a", "A").setEnableNestedSI(true).setUndefinedVariablePolicy(UndefinedVariablePolicy.EXCEPTION);
            assertThrows(UndefinedVariableException.class, () -> si2.$("${a}${b}"));
        }

        @Test
        @DisplayName("老开关 enableUndefinedVariableException 兼容性")
        public void testLegacyEnableUndefinedVariableException() {
            SI si = SI.of("name", "zhangsan");

            // 默认 false，行为同 KEEP
            assertFalse(si.isEnableUndefinedVariableException());
            assertEquals(UndefinedVariablePolicy.KEEP, si.getUndefinedVariablePolicy());
            assertEquals("hello ${age}", si.$("hello ${age}"));

            // true → 等效 EXCEPTION（无冒号默认值时抛异常）
            si.setEnableUndefinedVariableException(true);
            assertTrue(si.isEnableUndefinedVariableException());
            assertEquals(UndefinedVariablePolicy.EXCEPTION, si.getUndefinedVariablePolicy());
            assertThrows(UndefinedVariableException.class, () -> si.$("hello ${age}"));

            // 行为修复：有冒号默认值时不再抛异常，改用冒号默认值
            assertEquals("hello N/A", si.$("hello ${age2: N/A}"));

            // 新策略显式设置后，优先于老开关
            si.setUndefinedVariablePolicy(UndefinedVariablePolicy.KEEP);
            assertEquals(UndefinedVariablePolicy.KEEP, si.getUndefinedVariablePolicy());
            assertEquals("hello ${age}", si.$("hello ${age}"));

            // setUndefinedVariablePolicy(null) 恢复跟随（此时老开关仍为 true）
            si.setUndefinedVariablePolicy(null);
            assertEquals(UndefinedVariablePolicy.EXCEPTION, si.getUndefinedVariablePolicy());
        }

        @Test
        @DisplayName("实例跟随全局：未显式设置时沿用全局配置，显式设置后覆盖")
        public void testInstanceFollowGlobal() {
            SI.setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy.DEFAULT);
            SI.setGlobalUndefinedVariableValue("N/A");

            // 新实例自动跟随全局
            SI si = SI.of("name", "zhangsan");
            assertEquals(UndefinedVariablePolicy.DEFAULT, si.getUndefinedVariablePolicy());
            assertEquals("N/A", si.getUndefinedVariableValue());
            assertEquals("hello N/A", si.$("hello ${age}"));

            // 实例显式设置覆盖全局
            si.setUndefinedVariablePolicy(UndefinedVariablePolicy.EXCEPTION);
            assertThrows(UndefinedVariableException.class, () -> si.$("hello ${age}"));
            si.setUndefinedVariablePolicy(UndefinedVariablePolicy.KEEP);
            assertEquals("hello ${age}", si.$("hello ${age}"));

            // 置 null 恢复跟随全局
            si.setUndefinedVariablePolicy(null);
            assertEquals(UndefinedVariablePolicy.DEFAULT, si.getUndefinedVariablePolicy());
            assertEquals("hello N/A", si.$("hello ${age}"));

            // 实例缺失默认值覆盖全局
            si.setUndefinedVariableValue("unknown");
            assertEquals("hello unknown", si.$("hello ${age}"));
            si.setUndefinedVariableValue(null);
            assertEquals("hello N/A", si.$("hello ${age}"));

            // 全局重置：null → KEEP / ""
            SI.setGlobalUndefinedVariablePolicy(null);
            SI.setGlobalUndefinedVariableValue(null);
            assertEquals(UndefinedVariablePolicy.KEEP, SI.getGlobalUndefinedVariablePolicy());
            assertEquals("", SI.getGlobalUndefinedVariableValue());
        }
    }

    @Nested
    @DisplayName("静态路径 SI.$()")
    class StaticPath {

        @Test
        @DisplayName("KEEP（默认）：占位符多于参数才算缺失，行为与 0.6.1 一致")
        public void testStaticKeepPolicy() {
            // 参数充足，按序赋值
            assertEquals("a 1 b 2", SI.$("a ${x} b ${y}", "1", "2"));

            // 占位符多于参数 → 缺失，保持原文（默认 KEEP）
            assertEquals("a 1 b ${y}", SI.$("a ${x} b ${y}", "1"));

            // 参数多于占位符 → 多余参数忽略
            assertEquals("a 1 b 2", SI.$("a ${x} b ${y}", "1", "2", "3"));

            // 冒号默认值 + pattern → 格式化
            assertEquals("a 1 b 2026/11/27", SI.$("a ${x} b ${y: 2026/11/27 12:00:01:~ yyyy/MM/dd}", "1"));
        }

        @Test
        @DisplayName("静态插值：全局策略生效；冒号默认值优先（含无 pattern 的情况）")
        public void testStaticDefaultAndExceptionPolicy() {
            // DEFAULT：用全局缺失默认值
            SI.setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy.DEFAULT);
            SI.setGlobalUndefinedVariableValue("N/A");
            assertEquals("a 1 b N/A", SI.$("a ${x} b ${y}", "1"));

            // 冒号默认值优先于策略（无 pattern → 原样输出冒号默认值）
            assertEquals("a 1 b D", SI.$("a ${x} b ${y: D}", "1"));

            // EXCEPTION：抛异常
            SI.setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy.EXCEPTION);
            assertThrows(UndefinedVariableException.class, () -> SI.$("a ${x} b ${y}", "1"));

            // EXCEPTION + 冒号默认值 → 不抛异常
            assertEquals("a 1 b D", SI.$("a ${x} b ${y: D}", "1"));
        }
    }

    @Nested
    @DisplayName("嵌套模式 setEnableNestedSI(true)")
    class NestedMode {

        @Test
        @DisplayName("嵌套模式下三种策略的行为，冒号默认值任何策略下优先")
        public void testNestedMode() {
            SI si = SI.of("a", "A${b}", "b", "B").setEnableNestedSI(true);

            // 嵌套正常解析
            assertEquals("AB", si.$("${a}"));

            // KEEP（默认）：缺失保持原文
            assertEquals("AB${c}", si.$("${a}${c}"));

            // 嵌套冒号默认值 → 任何策略下优先
            assertEquals("ABCD", si.$("${a}${c: CD}"));

            // DEFAULT：缺失默认值
            si.setUndefinedVariablePolicy(UndefinedVariablePolicy.DEFAULT);
            si.setUndefinedVariableValue("unknown");
            assertEquals("ABunknown", si.$("${a}${c}"));

            // EXCEPTION：抛异常；有冒号默认值不抛
            si.setUndefinedVariablePolicy(UndefinedVariablePolicy.EXCEPTION);
            si.setUndefinedVariableValue(null);
            assertThrows(UndefinedVariableException.class, () -> si.$("${a}${c}"));
            assertEquals("ABCD", si.$("${a}${c: CD}"));
        }
    }

}
