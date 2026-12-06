package com.iofairy.test;

import com.iofairy.string.CaseConverter;
import com.iofairy.string.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link Identifier} 的测试：isValidIdentifier 合法标识符判定（关键字/中文/排除词多种模式）、
 * toIdentifier 转合法标识符（不同前缀）、toColumns 批量转列名（含去重与驼峰转换）。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class IdentifierTest {

    @Nested
    @DisplayName("isValidIdentifier 合法标识符判定")
    class IsValidIdentifier {

        @Test
        @DisplayName("单参 / checkKeyword / 中文允许 / 排除词四种模式 × 9 种输入")
        public void testIsValidIdentifier() {
            String s1 = "1kfdsalkj";
            String s2 = null;
            String s3 = "   ";
            String s4 = "_lkjfdsa232$_";
            String s5 = "_lkjfdsa232_";
            String s6 = "_lkjfdsa中文232$_";
            String s7 = "_lkjfdsa232中文_";
            String s8 = "中文_lkjf*dsa232中文_";
            String s9 = "public";

            assertFalse(Identifier.isValidIdentifier(s1));
            assertFalse(Identifier.isValidIdentifier(s2));
            assertFalse(Identifier.isValidIdentifier(s3));
            assertTrue(Identifier.isValidIdentifier(s4));
            assertTrue(Identifier.isValidIdentifier(s5));
            assertFalse(Identifier.isValidIdentifier(s6));
            assertFalse(Identifier.isValidIdentifier(s7));
            assertFalse(Identifier.isValidIdentifier(s8));
            assertTrue(Identifier.isValidIdentifier(s9));

            assertFalse(Identifier.isValidIdentifier(s1, true));
            assertFalse(Identifier.isValidIdentifier(s2, true));
            assertFalse(Identifier.isValidIdentifier(s3, true));
            assertTrue(Identifier.isValidIdentifier(s4, true));
            assertTrue(Identifier.isValidIdentifier(s5, true));
            assertTrue(Identifier.isValidIdentifier(s6, true));
            assertTrue(Identifier.isValidIdentifier(s7, true));
            assertFalse(Identifier.isValidIdentifier(s8, true));
            assertTrue(Identifier.isValidIdentifier(s9, true));

            assertFalse(Identifier.isValidIdentifier(s1, true, false));
            assertFalse(Identifier.isValidIdentifier(s2, true, false));
            assertFalse(Identifier.isValidIdentifier(s3, true, false));
            assertFalse(Identifier.isValidIdentifier(s4, true, false));
            assertTrue(Identifier.isValidIdentifier(s5, true, false));
            assertFalse(Identifier.isValidIdentifier(s6, true, false));
            assertTrue(Identifier.isValidIdentifier(s7, true, false));
            assertFalse(Identifier.isValidIdentifier(s8, true, false));
            assertTrue(Identifier.isValidIdentifier(s9, true, false));

            assertFalse(Identifier.isValidIdentifier(s1, false, false));
            assertFalse(Identifier.isValidIdentifier(s2, false, false));
            assertFalse(Identifier.isValidIdentifier(s3, false, false));
            assertFalse(Identifier.isValidIdentifier(s4, false, false));
            assertTrue(Identifier.isValidIdentifier(s5, false, false));
            assertFalse(Identifier.isValidIdentifier(s6, false, false));
            assertFalse(Identifier.isValidIdentifier(s7, false, false));
            assertFalse(Identifier.isValidIdentifier(s8, false, false));
            assertTrue(Identifier.isValidIdentifier(s9, false, false));

            assertFalse(Identifier.isValidIdentifier(s1, false, false, Arrays.asList("assert", "public")));
            assertFalse(Identifier.isValidIdentifier(s2, false, false, Arrays.asList("assert", "public")));
            assertFalse(Identifier.isValidIdentifier(s3, false, false, Arrays.asList("assert", "public")));
            assertFalse(Identifier.isValidIdentifier(s4, false, false, Arrays.asList("assert", "public")));
            assertTrue(Identifier.isValidIdentifier(s5, false, false, Arrays.asList("assert", "public")));
            assertFalse(Identifier.isValidIdentifier(s6, false, false, Arrays.asList("assert", "public")));
            assertFalse(Identifier.isValidIdentifier(s7, false, false, Arrays.asList("assert", "public")));
            assertFalse(Identifier.isValidIdentifier(s8, false, false, Arrays.asList("assert", "public")));
            assertFalse(Identifier.isValidIdentifier(s9, false, false, Arrays.asList("assert", "public")));
        }
    }

    @Nested
    @DisplayName("toIdentifier 转合法标识符")
    class ToIdentifier {

        @Test
        @DisplayName("默认前缀 ext_ / null 前缀 / 自定义前缀（a 1_、aaa_）× 7 种输入（含中文/空串/null/已合法）")
        public void testToIdentifier() {
            String input1 = "test-12中3";
            String input2 = " 789 tes啊t";
            String input3 = "test_789@";
            String input4 = "";
            String input5 = "789 tes啊t";
            String input6 = null;
            String input7 = "test_789";

            assertEquals("test_123", Identifier.toIdentifier(input1));
            assertEquals("ext_789_test", Identifier.toIdentifier(input2));
            assertEquals("test_789", Identifier.toIdentifier(input3));
            assertEquals("ext_", Identifier.toIdentifier(input4));
            assertEquals("ext_789_test", Identifier.toIdentifier(input5));
            assertEquals("ext_null", Identifier.toIdentifier(input6));
            assertEquals("test_789", Identifier.toIdentifier(input7));

            assertEquals("test_123", Identifier.toIdentifier(input1, null));
            assertEquals("ext_789_test", Identifier.toIdentifier(input2, null));
            assertEquals("test_789", Identifier.toIdentifier(input3, null));
            assertEquals("ext_", Identifier.toIdentifier(input4, null));
            assertEquals("ext_789_test", Identifier.toIdentifier(input5, null));
            assertEquals("ext_null", Identifier.toIdentifier(input6, null));
            assertEquals("test_789", Identifier.toIdentifier(input7, null));

            assertEquals("test_123", Identifier.toIdentifier(input1, "a 1_"));
            assertEquals("a_1_789_test", Identifier.toIdentifier(input2, "a 1_"));
            assertEquals("test_789", Identifier.toIdentifier(input3, "a 1_"));
            assertEquals("a_1_", Identifier.toIdentifier(input4, "a 1_"));
            assertEquals("a_1_789_test", Identifier.toIdentifier(input5, "a 1_"));
            assertEquals("a_1_null", Identifier.toIdentifier(input6, "a 1_"));
            assertEquals("test_789", Identifier.toIdentifier(input7, "a 1_"));

            assertEquals("test_123", Identifier.toIdentifier(input1, "aaa_"));
            assertEquals("aaa_789_test", Identifier.toIdentifier(input2, "aaa_"));
            assertEquals("test_789", Identifier.toIdentifier(input3, "aaa_"));
            assertEquals("aaa_", Identifier.toIdentifier(input4, "aaa_"));
            assertEquals("aaa_789_test", Identifier.toIdentifier(input5, "aaa_"));
            assertEquals("aaa_null", Identifier.toIdentifier(input6, "aaa_"));
            assertEquals("test_789", Identifier.toIdentifier(input7, "aaa_"));
        }
    }

    @Nested
    @DisplayName("toColumns 批量转列名")
    class ToColumns {

        @Test
        @DisplayName("默认 ext_ 前缀 / abc_ / 1abc_ 前缀 × 12 元素列表（含 null 去重编号）与驼峰转换")
        public void testToColumns() {
            List<String> list = Arrays.asList("1", null, null, "2", "a", "  34@#%%  ", "#$%^&a   a", null, null, "abc_", "abc_", "abc_啊--");
            List<String> columns1 = Identifier.toColumns(list);
            List<String> columns2 = Identifier.toColumns("abc_", list);
            List<String> columns3 = Identifier.toColumns("1abc_", list);

            List<String> convertedList1 = columns1.stream().map(e -> CaseConverter.LU_LC.convert(e)).collect(Collectors.toList());
            List<String> convertedList2 = columns2.stream().map(e -> CaseConverter.LU_LC.convert(e)).collect(Collectors.toList());
            List<String> convertedList3 = columns3.stream().map(e -> CaseConverter.LU_LC.convert(e)).collect(Collectors.toList());

            assertEquals("[ext_1, ext_null, ext_null_1, ext_2, a, ext_34, a_a, ext_null_2, ext_null_3, abc_, abc__1, abc__2]", columns1.toString());
            assertEquals("[abc_1, abc_null, abc_null_1, abc_2, a, abc_34, a_a, abc_null_2, abc_null_3, abc_, abc__1, abc__2]", columns2.toString());
            assertEquals("[ext_1, ext_null, ext_null_1, ext_2, a, ext_34, a_a, ext_null_2, ext_null_3, abc_, abc__1, abc__2]", columns3.toString());
            assertEquals("[ext1, extNull, extNull1, ext2, a, ext34, aA, extNull2, extNull3, abc, abc1, abc2]", convertedList1.toString());
            assertEquals("[abc1, abcNull, abcNull1, abc2, a, abc34, aA, abcNull2, abcNull3, abc, abc1, abc2]", convertedList2.toString());
            assertEquals("[ext1, extNull, extNull1, ext2, a, ext34, aA, extNull2, extNull3, abc, abc1, abc2]", convertedList3.toString());
        }
    }
}
