package com.iofairy.test;

import com.iofairy.except.BaseRuntimeException;
import com.iofairy.except.ConditionsNotMetException;
import com.iofairy.validator.ErrorMsgType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Stream;

import static com.iofairy.validator.Preconditions.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code com.iofairy.validator.Preconditions} 的测试：getErrorMsg 各 ErrorMsgType 的消息模板、
 * checkXxx 系列校验（通过/不通过）、checkCondition / checkGeneralException 的 code 与消息模板。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
@DisplayName("Preconditions：参数校验前置条件")
public class PreconditionsTest {

    @Nested
    @DisplayName("getErrorMsg 消息模板")
    class GetErrorMsg {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.PreconditionsTest#errorMsgCases")
        @DisplayName("11 种 ErrorMsgType × 6 种入参形态（空数组/null 数组/null 串/空白串/含 null 数组/普通串）")
        public void testGetErrorMsg(ErrorMsgType type, String exp1, String exp2, String exp3, String exp4, String exp5, String exp6) {
            String[] s1 = {};
            String[] s2 = null;
            String s3 = null;
            String s4 = "  ";
            String[] s5 = {null, "p2", "p3"};
            String s6 = "p1";

            assertEquals(exp1, getErrorMsg(type, s1), type + " / 空数组");
            assertEquals(exp2, getErrorMsg(type, s2), type + " / null 数组");
            assertEquals(exp3, getErrorMsg(type, s3), type + " / null 串");
            assertEquals(exp4, getErrorMsg(type, s4), type + " / 空白串");
            assertEquals(exp5, getErrorMsg(type, s5), type + " / 含 null 数组");
            assertEquals(exp6, getErrorMsg(type, s6), type + " / 普通串");
        }
    }

    @Nested
    @DisplayName("checkXxx 校验")
    class CheckOps {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.PreconditionsTest#preconditionsThrowCases")
        @DisplayName("校验不通过时抛出对应异常与消息")
        public void testPreconditions(String label, Executable executable, Class<? extends Exception> type, String expectedMsg) {
            Exception e = assertThrows(type, executable, label);
            assertEquals(expectedMsg, e.getMessage(), label);
        }

        @Test
        @DisplayName("校验通过时不抛异常")
        public void testPreconditionsNoThrow() {
            assertDoesNotThrow(() -> checkHasBlank(Arrays.asList("1", "a", "b"), args("p1", "p2", "p3")));

            StringBuilder s = null;
            assertDoesNotThrow(() -> checkAllNullNPE(args(s, " ", null), null));

            /*
             * 原 testPreconditions 的 case 14（checkAllEmpty(args("", "a", "b")) 期望 RuntimeException）
             * 是 throwException() 模式造成的假覆盖：元素不全部为 empty 时实际不抛任何异常，
             * 原断言满足于 throwException() 自己抛出的 RuntimeException。
             */
            assertDoesNotThrow(() -> checkAllEmpty(args("", "a", "b")));
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.PreconditionsTest#conditionCases")
        @DisplayName("checkCondition / checkGeneralException：code 与消息模板")
        public void testPreconditions1(String label, Executable executable, String expectedCode, String expectedMsg) {
            BaseRuntimeException e = assertThrows(BaseRuntimeException.class, executable, label);
            assertEquals(expectedCode, e.getCode(), label);
            assertEquals(expectedMsg, e.getMessage(), label);
        }
    }

    static Stream<Arguments> errorMsgCases() {
        return Stream.of(
                Arguments.of(ErrorMsgType.NULL,
                        "This parameter must be non-null! ", "This parameter must be non-null! ", "This parameter must be non-null! ",
                        "This parameter must be non-null! ", "All parameters [null, p2, p3] must be non-null! ", "The parameter `p1` must be non-null! "),
                Arguments.of(ErrorMsgType.NOT_NULL,
                        "This parameter must be null! ", "This parameter must be null! ", "This parameter must be null! ",
                        "This parameter must be null! ", "All parameters [null, p2, p3] must be null! ", "The parameter `p1` must be null! "),
                Arguments.of(ErrorMsgType.EMPTY,
                        "This parameter must be non-empty! ", "This parameter must be non-empty! ", "This parameter must be non-empty! ",
                        "This parameter must be non-empty! ", "All parameters [null, p2, p3] must be non-empty! ", "The parameter `p1` must be non-empty! "),
                Arguments.of(ErrorMsgType.NOT_EMPTY,
                        "This parameter must be empty! ", "This parameter must be empty! ", "This parameter must be empty! ",
                        "This parameter must be empty! ", "All parameters [null, p2, p3] must be empty! ", "The parameter `p1` must be empty! "),
                Arguments.of(ErrorMsgType.BLANK,
                        "This parameter must be non-blank! ", "This parameter must be non-blank! ", "This parameter must be non-blank! ",
                        "This parameter must be non-blank! ", "All parameters [null, p2, p3] must be non-blank! ", "The parameter `p1` must be non-blank! "),
                Arguments.of(ErrorMsgType.NOT_BLANK,
                        "This parameter must be blank! ", "This parameter must be blank! ", "This parameter must be blank! ",
                        "This parameter must be blank! ", "All parameters [null, p2, p3] must be blank! ", "The parameter `p1` must be blank! "),
                Arguments.of(ErrorMsgType.HAS_BLANK,
                        "None of the parameters can be blank! ", "None of the parameters can be blank! ", "None of the parameters can be blank! ",
                        "None of the parameters can be blank! ", "None of these parameters [null, p2, p3] can be blank! ", "The parameter `p1` must be non-blank! "),
                Arguments.of(ErrorMsgType.ALL_BLANK,
                        "At least one parameter can't be blank! ", "At least one parameter can't be blank! ", "At least one parameter can't be blank! ",
                        "At least one parameter can't be blank! ", "At least one of these parameters [null, p2, p3] can't be blank! ", "The parameter `p1` must be non-blank! "),
                Arguments.of(ErrorMsgType.HAS_EMPTY,
                        "None of the parameters can be empty! ", "None of the parameters can be empty! ", "None of the parameters can be empty! ",
                        "None of the parameters can be empty! ", "None of these parameters [null, p2, p3] can be empty! ", "The parameter `p1` must be non-empty! "),
                Arguments.of(ErrorMsgType.ALL_EMPTY,
                        "At least one parameter can't be empty! ", "At least one parameter can't be empty! ", "At least one parameter can't be empty! ",
                        "At least one parameter can't be empty! ", "At least one of these parameters [null, p2, p3] can't be empty! ", "The parameter `p1` must be non-empty! "),
                Arguments.of(ErrorMsgType.HAS_NULL,
                        "None of the parameters can be null! ", "None of the parameters can be null! ", "None of the parameters can be null! ",
                        "None of the parameters can be null! ", "None of these parameters [null, p2, p3] can be null! ", "The parameter `p1` must be non-null! "),
                Arguments.of(ErrorMsgType.ALL_NULL,
                        "At least one parameter can't be null! ", "At least one parameter can't be null! ", "At least one parameter can't be null! ",
                        "At least one parameter can't be null! ", "At least one of these parameters [null, p2, p3] can't be null! ", "The parameter `p1` must be non-null! ")
        );
    }

    static Stream<Arguments> preconditionsThrowCases() {
        return Stream.of(
                Arguments.of("checkBlank：空白串",
                        (Executable) () -> checkBlank(" "),
                        ConditionsNotMetException.class, "This parameter must be non-blank! "),
                Arguments.of("checkNotBlank：非 blank 判定为不满足",
                        (Executable) () -> checkNotBlank("1", null),
                        ConditionsNotMetException.class, "This parameter must be blank! "),
                Arguments.of("checkHasBlank：p3 为 blank（带参数名）",
                        (Executable) () -> checkHasBlank(args("1", "a", "  "), args("p1", "p2", "p3")),
                        ConditionsNotMetException.class, "None of these parameters [p1, p2, p3] can be blank! But parameter [p3] is blank! "),
                Arguments.of("checkHasNullNPE：下标 1、3 为 null",
                        (Executable) () -> checkHasNullNPE(args(" ", null, new StringBuilder("abc"), (String[]) null)),
                        NullPointerException.class, "None of the parameters can be null! But parameters with index [1, 3] are null! "),
                Arguments.of("checkAllNullNPE：全部为 null（带参数名）",
                        (Executable) () -> checkAllNullNPE(args(null, null), args("name", "id")),
                        NullPointerException.class, "At least one of these parameters [name, id] can't be null! "),
                Arguments.of("checkHasBlank：values 为 null 数组",
                        (Executable) () -> checkHasBlank((String[]) null, args("name", "id")),
                        ConditionsNotMetException.class, "None of these parameters [name, id] can be blank! "),
                Arguments.of("checkHasNull：list 为 null（带参数名）",
                        (Executable) () -> checkHasNull(args("abc", new Object[]{}, (List<?>) null), args("name", "ids", "list")),
                        ConditionsNotMetException.class, "None of these parameters [name, ids, list] can be null! But parameter [list] is null! "),
                Arguments.of("checkHasEmpty：ids/list 为 empty（带参数名）",
                        (Executable) () -> checkHasEmpty(args("abc", new Object[]{}, (List<?>) null, 1), args("name", "ids", "list", "count")),
                        ConditionsNotMetException.class, "None of these parameters [name, ids, list, count] can be empty! But parameters [ids, list] are empty! "),
                Arguments.of("checkHasEmpty：别名不足时降级为下标",
                        (Executable) () -> checkHasEmpty(args("abc", new Object[]{}, (List<?>) null, 1), args("name", "ids")),
                        ConditionsNotMetException.class, "None of these parameters [name, ids] can be empty! But parameters with index [1, 2] are empty! "),
                Arguments.of("listErrorParams：HAS_BLANK 误用于非 CharSequence 集合",
                        (Executable) () -> listErrorParams(ErrorMsgType.HAS_BLANK, Arrays.asList("abc", new Object[]{}, (List<?>) null), args("name", "ids")),
                        ClassCastException.class, "The `ErrorMsgType.HAS_BLANK` can only be used to validate a `Collection<? extends CharSequence>`. "),
                Arguments.of("checkAllEmpty：全部为 empty（带参数名）",
                        (Executable) () -> checkAllEmpty(args("", new Object[]{}, (List<?>) null, new HashMap<>()), args("name", "ids", "list", "map")),
                        ConditionsNotMetException.class, "At least one of these parameters [name, ids, list, map] can't be empty! "),
                Arguments.of("checkAllEmpty：含 null 的空参数",
                        (Executable) () -> checkAllEmpty(args("", null, "")),
                        ConditionsNotMetException.class, "At least one parameter can't be empty! ")
        );
    }

    static Stream<Arguments> conditionCases() {
        return Stream.of(
                Arguments.of("checkCondition：默认 code 400",
                        (Executable) () -> checkCondition(true, "orderId: ${0}, orderName: ${?}, `orderStatus` must be non-empty! ", 10000, "'order_test'"),
                        "400", "orderId: 10000, orderName: 'order_test', `orderStatus` must be non-empty! "),
                Arguments.of("checkCondition：自定义 code",
                        (Executable) () -> checkCondition("-10", true, "orderId: ${0}, orderName: ${?}, `orderStatus` must be non-empty! ", 10000, "'order_test1'"),
                        "-10", "orderId: 10000, orderName: 'order_test1', `orderStatus` must be non-empty! "),
                Arguments.of("checkGeneralException：code 为 null",
                        (Executable) () -> checkGeneralException(true, "orderId: ${0}, orderName: ${?}, `orderStatus` must be non-empty! ", 10000, "'order_test2'"),
                        null, "orderId: 10000, orderName: 'order_test2', `orderStatus` must be non-empty! "),
                Arguments.of("checkGeneralException：自定义 code",
                        (Executable) () -> checkGeneralException("-50", true, "orderId: ${0}, orderName: ${?}, `orderStatus` must be non-empty! ", 10000, "'order_test3'"),
                        "-50", "orderId: 10000, orderName: 'order_test3', `orderStatus` must be non-empty! ")
        );
    }

}
