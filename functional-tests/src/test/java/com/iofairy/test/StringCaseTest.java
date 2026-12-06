package com.iofairy.test;

import com.iofairy.string.CaseAutoConverter;
import com.iofairy.string.CaseConverter;
import com.iofairy.string.CaseMapConverter;
import com.iofairy.string.StringCase;
import com.iofairy.string.StringConverter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static com.iofairy.string.CaseConverter.*;
import static com.iofairy.string.StringCase.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link StringCase} / {@link CaseConverter} / {@link CaseAutoConverter} / {@link CaseMapConverter} 的测试：
 * 各种命名风格间的相互转换（驼峰/下划线/连字符/空格分隔 × 大小写）、AutoConverter 自动识别、MapConverter 映射转换，
 * 以及 {@code StringCase.ALL_SEPARATORS} 作为目标风格的异常校验。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class StringCaseTest {

    private static final CaseAutoConverter CASE_AUTO_UPPER_HYPHEN_1 = CaseAutoConverter.of(UPPER_HYPHEN);
    private static final CaseAutoConverter CASE_AUTO_UPPER_HYPHEN_2 = CaseAutoConverter.of(UPPER_HYPHEN);
    private static final CaseAutoConverter CASE_AUTO_LOWER_UNDERSCORE = CaseAutoConverter.of(LOWER_UNDERSCORE);
    private static final CaseAutoConverter CASE_AUTO_UPPER_CAMEL = CaseAutoConverter.of(UPPER_CAMEL);

    private static final CaseMapConverter CASE_MAP_NON_RELAXED;
    private static final CaseMapConverter CASE_MAP_RELAXED;

    static {
        Map<String, String> ssMap = new HashMap<>();
        ssMap.put("hello World", "helloWorld");
        ssMap.put("hello_World", "helloWorld");
        ssMap.put("hello-World", "helloWorld");
        ssMap.put("HelloWorld", "helloWorld");
        CASE_MAP_NON_RELAXED = CaseMapConverter.of(ssMap, false);
        CASE_MAP_RELAXED = CaseMapConverter.of(ssMap, true);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("com.iofairy.test.StringCaseTest#convertCases")
    @DisplayName("convert：CaseConverter/StringCase/AutoConverter/MapConverter 各风格转换（含 null/空串/中文/特殊符号）")
    public void testStringCase(String label, StringConverter converter, String input, String expected) {
        assertEquals(expected, converter.convert(input), label);
    }

    @Test
    @DisplayName("UPPER_CAMEL.to(ALL_SEPARATORS) 抛 IllegalArgumentException")
    public void testAllSeparatorsThrow() {
        Exception e = assertThrows(IllegalArgumentException.class, () -> UPPER_CAMEL.to(ALL_SEPARATORS, "abcDef"));
        assertEquals("Parameter `toCase` cannot be `StringCase.ALL_SEPARATORS`! ", e.getMessage());
    }

    /* ==============================================================================================================
     *                                                      Provider
     * ============================================================================================================== */

    static Stream<Arguments> convertCases() {
        return Stream.of(
                Arguments.of("US_LC：null 输入", US_LC, null, null),
                Arguments.of("UU_UC：空串", UU_UC, "", ""),
                Arguments.of("UC_UU：小驼峰转大下划线", UC_UU, "id", "ID"),
                Arguments.of("UC_LH：小驼峰转小连字符", UC_LH, "iD", "i-d"),
                Arguments.of("LC_UC：小连字符转大驼峰", LC_UC, "iD", "ID"),
                Arguments.of("UC_LC：大驼峰转小驼峰", UC_LC, "Id", "id"),
                Arguments.of("LC_UC：大驼峰原样", LC_UC, "Id", "Id"),
                Arguments.of("US_LC：大下划线转小驼峰", US_LC, "ID", "id"),
                Arguments.of("LC_LU：大下划线转小下划线", LC_LU, "ID", "i_d"),
                Arguments.of("US_LC：混合小驼峰", US_LC, "aBcDeF", "abcdef"),
                Arguments.of("UU_UC：混合转首大写", UU_UC, "aBcDeF", "Abcdef"),
                Arguments.of("UC_LC：小驼峰原样", UC_LC, "aBcDeF", "aBcDeF"),
                Arguments.of("LC_UC：小驼峰首大写", LC_UC, "aBcDeF", "ABcDeF"),
                Arguments.of("LS_LC：空格分隔", LS_LC, "WorD_  woRd _WORD", "word_Word_word"),
                Arguments.of("LS_UU：空格转大下划线", LS_UU, "WorD_  woRd _WORD", "WORD___WORD__WORD"),
                Arguments.of("UU_UH：大驼峰转大连字符", UU_UH, "WorD_  woRd _WORD", "WORD-  WORD -WORD"),
                Arguments.of("UC_UU：符号前缀小驼峰", UC_UU, "!@#$abcDef%^&*()_", "!@#$ABC_DEF%^&*()_"),
                Arguments.of("LU_UC：下划线混合", LU_UC, "!@_#$_abc_Def%^&*()", "!@#$AbcDef%^&*()"),
                Arguments.of("UU_LS：下划线转空格", UU_LS, "!@_#$_abc_Def%^&*()", "!@ #$ abc def%^&*()"),
                Arguments.of("LU_LC：前缀符号小驼峰", LU_LC, "a!@#$_abc_Def%^&*()", "a!@#$AbcDef%^&*()"),
                Arguments.of("LU_UC：前缀符号大驼峰", LU_UC, "a!@#$_abc_Def%^&*()", "A!@#$AbcDef%^&*()"),
                Arguments.of("LS_UH：空格转小连字符", LS_UH, " 6 a B cDe f ", "-6-A-B-CDE-F-"),
                Arguments.of("US_LU：空格转小下划线", US_LU, " 6 a B cDe f ", "_6_a_b_cde_f_"),
                Arguments.of("US_LC：数字开头空格", US_LC, "567A B cDe f ", "567aBCdeF"),
                Arguments.of("US_UC：数字开头空格大驼峰", US_UC, "567A B cDe f ", "567aBCdeF"),
                Arguments.of("LU_UC：下划线单词", LU_UC, "567a_B_cDef  ", "567aBCdef  "),
                Arguments.of("AutoConverter UPPER_HYPHEN：全分隔符", CASE_AUTO_UPPER_HYPHEN_1, "___  --__   ", "___----__---"),
                Arguments.of("AutoConverter UPPER_HYPHEN：混合空格下划线", CASE_AUTO_UPPER_HYPHEN_2, "WorD_  woRd _WORD", "WORD_--WORD-_WORD"),
                Arguments.of("AutoConverter UPPER_HYPHEN：符号驼峰", CASE_AUTO_UPPER_HYPHEN_2, "!@#$abcDef%^&*()_", "!@#$ABCDEF%^&*()-"),
                Arguments.of("AutoConverter LOWER_UNDERSCORE：连续大写", CASE_AUTO_LOWER_UNDERSCORE, "567aAABcCCDef%^&", "567aaabcccdef%^&"),
                Arguments.of("MapConverter 非宽松：映射命中", CASE_MAP_NON_RELAXED, "hello World", "helloWorld"),
                Arguments.of("MapConverter 宽松：映射命中", CASE_MAP_RELAXED, "hello World", "helloWorld"),
                Arguments.of("MapConverter 非宽松：未命中原样", CASE_MAP_NON_RELAXED, "heLLo world", "heLLo world"),
                Arguments.of("MapConverter 宽松：未命中规范化", CASE_MAP_RELAXED, "heLLo world", "helloWorld"),
                Arguments.of("MapConverter 非宽松：全小写原样", CASE_MAP_NON_RELAXED, "helloworld", "helloworld"),
                Arguments.of("MapConverter 宽松：全小写规范化", CASE_MAP_RELAXED, "helloworld", "helloWorld"),
                Arguments.of("MapConverter 非宽松：null", CASE_MAP_NON_RELAXED, null, null),
                Arguments.of("MapConverter 宽松：null", CASE_MAP_RELAXED, null, null),
                Arguments.of("MapConverter 非宽松：空串", CASE_MAP_NON_RELAXED, "", ""),
                Arguments.of("MapConverter 宽松：空串", CASE_MAP_RELAXED, "", ""),
                Arguments.of("UC_UU：小驼峰转大下划线", UC_UU, "aBcDeF", "A_BC_DE_F"),
                Arguments.of("UU_LC：下划线大驼峰转小驼峰", UU_LC, "hello_World", "helloWorld"),
                Arguments.of("LU_UC：下划线混合转大驼峰", LU_UC, "hello_World", "HelloWorld"),
                Arguments.of("LS_UC：空格分隔转大驼峰", LS_UC, "hello World", "HelloWorld"),
                Arguments.of("US_LC：空格分隔转小驼峰", US_LC, "hello World", "helloWorld"),
                Arguments.of("AutoConverter LOWER_UNDERSCORE：全分隔符", CASE_AUTO_LOWER_UNDERSCORE, "___  --__   ", "_____--_____"),
                Arguments.of("AutoConverter LOWER_UNDERSCORE：混合符号", CASE_AUTO_LOWER_UNDERSCORE, "___ abc  bcd &* aa ** --__   ", "____abc__bcd_&*_aa_**_--_____"),
                Arguments.of("AutoConverter UPPER_CAMEL：全分隔符为空", CASE_AUTO_UPPER_CAMEL, "___  --__   ", ""),
                Arguments.of("AutoConverter UPPER_CAMEL：混合符号", CASE_AUTO_UPPER_CAMEL, "___ abc  bcd &* aa ** --__   ", "AbcBcd&*Aa**"),
                Arguments.of("AS_LC：全分隔符转空", AS_LC, "___  --__   ", ""),
                Arguments.of("AS_LC：混合符号驼峰", AS_LC, "___ abc  bcd &* aa ** --__   ", "abcBcd&*Aa**"),
                Arguments.of("AS_UC：全分隔符转空", AS_UC, "___  --__   ", ""),
                Arguments.of("AS_UC：混合符号大驼峰", AS_UC, "___ abc  bcd &* aa ** --__   ", "AbcBcd&*Aa**"),
                Arguments.of("LU_UC：无字母全分隔符保留", LU_UC, "___  --__   ", "  --   "),
                Arguments.of("LU_UC：混合符号保留分隔", LU_UC, "___ abc  bcd &* aa ** --__   ", " abc  bcd &* aa ** --   "),
                Arguments.of("LU_LC：无字母保留", LU_LC, "___  --__   ", "  --   "),
                Arguments.of("LU_LC：混合符号保留分隔", LU_LC, "___ abc  bcd &* aa ** --__   ", " abc  bcd &* aa ** --   "),
                Arguments.of("LU_LH：分隔符转连字符", LU_LH, "___  --__   ", "---  ----   "),
                Arguments.of("LU_LH：混合符号转连字符", LU_LH, "___ abc  bcd &* aa ** --__   ", "--- abc  bcd &* aa ** ----   "),
                Arguments.of("LU_UH：分隔符转大连字符", LU_UH, "___  --__   ", "---  ----   "),
                Arguments.of("LU_UH：混合符号转大连字符", LU_UH, "___ abc  bcd &* aa ** --__   ", "--- ABC  BCD &* AA ** ----   "),
                Arguments.of("AS_LC：中文下划线小驼峰", AS_LC, "aa_bb_中c_4a_中", "aaBb中c4a中"),
                Arguments.of("AS_UC：中文下划线大驼峰", AS_UC, "aa_bb_中c_4a_中", "AaBb中c4a中"),
                Arguments.of("LU_LC：中文下划线小驼峰", LU_LC, "aa_bb_中c_4a_中", "aaBb中c4a中"),
                Arguments.of("UU_UC：中文下划线大驼峰", UU_UC, "aa_bb_中c_4a_中", "AaBb中c4a中"),
                Arguments.of("AS_LU：分隔符转下划线", AS_LU, "___  --__   ", "____________"),
                Arguments.of("AS_UU：混合符号大下划线", AS_UU, "___ abc  bcd &* aa ** --__   ", "____ABC__BCD_&*_AA_**________"),
                Arguments.of("AS_LS：分隔符转空格", AS_LS, "___  --__   ", "            "),
                Arguments.of("AS_US：混合符号大空格", AS_US, "___ abc  bcd &* aa ** --__   ", "    ABC  BCD &* AA **        "),
                Arguments.of("AS_LH：分隔符转连字符", AS_LH, "___  --__   ", "------------"),
                Arguments.of("AS_UH：混合符号大连字符", AS_UH, "___ abc  bcd &* aa ** --__   ", "----ABC--BCD-&*-AA-**--------")
        );
    }
}
