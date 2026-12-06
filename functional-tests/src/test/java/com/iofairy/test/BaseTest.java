package com.iofairy.test;

import com.iofairy.base.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code com.iofairy.base} 单例常量类的测试：False/True/No/Yes/Infinity/NegativeInfinity/PositiveInfinity/NaN/Zero/One/Empty/Top.Nul。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class BaseTest {

    @Test
    @DisplayName("base 单例常量：布尔/无穷/NaN/数值/空串/NUL")
    public void testBase() {
        assertFalse(False.FALSE.value);
        assertTrue(True.TRUE.value);
        assertFalse(No.NO.value);
        assertTrue(Yes.YES.value);
        assertEquals(Infinity.INFINITY.negativeInfinity, NegativeInfinity.NEGATIVE_INFINITY.value);
        assertEquals(Infinity.INFINITY.positiveInfinity, PositiveInfinity.POSITIVE_INFINITY.value);
        assertEquals(0, Double.compare(NaN.NAN.value, Float.NaN));
        assertEquals(0, Zero.ZERO.value);
        assertEquals(1, One.ONE.value);
        assertEquals("", Empty.EMPTY.value);
        assertEquals('\0', Top.Nul.NUL.value);
    }
}
