package com.iofairy.test;

import com.iofairy.except.ConditionsNotMetException;
import com.iofairy.except.GeneralException;
import com.iofairy.except.IDGenerateException;
import com.iofairy.except.OutOfBoundsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@code com.iofairy.except} 异常体系的消息格式化（${0}/${?}/${_}/${…} 模板占位符）、
 * 堆栈信息（含 addSuppressed 结构）、code 设置的测试。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
@DisplayName("异常体系：消息模板格式化 / 堆栈结构 / code 设置")
public class ExceptionTest {

    static Stream<Arguments> outOfBoundsCases() {
        return Stream.of(
                Arguments.of("默认消息（数值 9 位小数截断）",
                        (Supplier<OutOfBoundsException>) () -> { throw new OutOfBoundsException(10.98767899876D); },
                        "数值超出所允许的范围，当前值为：[10.987678999]。"),
                Arguments.of("自定义消息追加",
                        (Supplier<OutOfBoundsException>) () -> { throw new OutOfBoundsException(10.98767000033D, "数值必须小于[10]。"); },
                        "数值超出所允许的范围，当前值为：[10.98767]。数值必须小于[10]。")
        );
    }

    static Stream<Arguments> conditionsNotMetCases() {
        return Stream.of(
                Arguments.of("${0} 与 ${?} 位置占位符",
                        (Supplier<ConditionsNotMetException>) () -> { throw new ConditionsNotMetException("orderId: ${0}, orderName: ${?}, `orderStatus` must be non-empty! ", 10000, "'order_test'"); },
                        "orderId: 10000, orderName: 'order_test', `orderStatus` must be non-empty! "),
                Arguments.of("${_} 占位符",
                        (Supplier<ConditionsNotMetException>) () -> { throw new ConditionsNotMetException("userId: ${_}, `phone` must be non-empty! ", 10000); },
                        "userId: 10000, `phone` must be non-empty! "),
                Arguments.of("${…} 占位符（与 ${_} 等价）",
                        (Supplier<ConditionsNotMetException>) () -> { throw new ConditionsNotMetException("userId: ${…}, `phone` must be non-empty! ", 10000); },
                        "userId: 10000, `phone` must be non-empty! "),
                Arguments.of("无占位符（纯模板）",
                        (Supplier<ConditionsNotMetException>) () -> { throw new ConditionsNotMetException("`orderStatus` must be non-empty! "); },
                        "`orderStatus` must be non-empty! "),
                Arguments.of("cause + ${_} 占位符",
                        (Supplier<ConditionsNotMetException>) () -> { throw new ConditionsNotMetException(new RuntimeException("发生了运行时异常！"), "userId: ${_}, `phone` must be non-empty! ", 10000); },
                        "userId: 10000, `phone` must be non-empty! "),
                Arguments.of("cause + 无占位符",
                        (Supplier<ConditionsNotMetException>) () -> { throw new ConditionsNotMetException(new RuntimeException("发生了运行时异常！"), "`orderStatus` must be non-empty! "); },
                        "`orderStatus` must be non-empty! ")
        );
    }

    @Nested
    @DisplayName("消息格式化")
    class MessageFormatting {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.ExceptionTest#outOfBoundsCases")
        @DisplayName("OutOfBoundsException：默认消息 + 自定义消息")
        public void testOutOfBoundsException(String label, Supplier<OutOfBoundsException> supplier, String expected) {
            assertEquals(expected, assertThrows(OutOfBoundsException.class, supplier::get).getMessage(), label);
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.ExceptionTest#conditionsNotMetCases")
        @DisplayName("ConditionsNotMetException：四种占位符 × 有无 cause")
        public void testConditionsNotMetException(String label, Supplier<ConditionsNotMetException> supplier, String expected) {
            assertEquals(expected, assertThrows(ConditionsNotMetException.class, supplier::get).getMessage(), label);
        }
    }

    @Nested
    @DisplayName("堆栈结构（addSuppressed）")
    class StackTraceStructure {

        /**
         * 原 testStackTraceSimple 为纯打印展示；此处把同一构造场景改为结构断言：
         * finally 抛出的异常成为主异常，try 中抛出的异常与"其他异常"被 suppressed。
         */
        @Test
        @DisplayName("addSuppressed 结构：cause 为 finally 异常的原因，try 异常被 suppress")
        public void testStackTraceSimple() {
            RuntimeException e = assertThrows(RuntimeException.class, this::addSuppressed);

            assertEquals(IOException.class, e.getCause().getClass());
            assertEquals("finally抛出的异常！", e.getCause().getMessage());
            assertEquals(2, e.getSuppressed().length);
            assertEquals(RuntimeException.class, e.getSuppressed()[0].getClass());
            assertEquals("IO异常！", e.getSuppressed()[0].getCause().getMessage());
            assertEquals("其他异常！", e.getSuppressed()[1].getMessage());
        }

        private void addSuppressed() {
            Throwable throwable = null;
            try {
                throw new RuntimeException(new IOException("IO异常！"));
            } catch (Exception e) {
                throwable = e;
                throw e;
            } finally {
                RuntimeException runtimeException = new RuntimeException(new IOException("finally抛出的异常！"));
                if (throwable != null) {
                    runtimeException.addSuppressed(throwable);
                    runtimeException.addSuppressed(new RuntimeException("其他异常！"));
                }
                throw runtimeException;
            }
        }
    }

    @Nested
    @DisplayName("code 与消息")
    class CodeAndMessage {

        @Test
        @DisplayName("GeneralException：setCode + ${_} 占位符")
        public void testGeneralException() {
            GeneralException e = assertThrows(GeneralException.class,
                    () -> { throw new GeneralException("userId: ${_}, `phone` must be non-empty! ", 10000).setCode("-1"); });
            assertEquals("-1", e.getCode());
            assertEquals("userId: 10000, `phone` must be non-empty! ", e.getMessage());
        }

        @Test
        @DisplayName("IDGenerateException：setCode + ${_} 占位符")
        public void testIDGenerationException() {
            IDGenerateException e = assertThrows(IDGenerateException.class,
                    () -> { throw new IDGenerateException("userId: ${_}, `phone` must be non-empty! ", 10000).setCode("-1"); });
            assertEquals("-1", e.getCode());
            assertEquals("userId: 10000, `phone` must be non-empty! ", e.getMessage());
        }
    }

}
