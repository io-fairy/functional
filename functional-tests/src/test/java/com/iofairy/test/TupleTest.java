package com.iofairy.test;

import com.iofairy.except.AliasDuplicateException;
import com.iofairy.except.NumberOfAliasesException;
import com.iofairy.tuple.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static com.iofairy.test.MyTupleAlias.*;

/**
 * {@link Tuple} 系列（Tuple0-Tuple9）的测试：alias 别名绑定（枚举/字符串/null）、别名数量与重复校验、
 * copyAliases 复制、element/elementWithAlias 下标遍历、equals（含别名语义）、clone/copy、toMap、toString（含复杂嵌套容器）。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
public class TupleTest {

    @Nested
    @DisplayName("别名绑定")
    class TupleAliasOps {

        @Test
        @DisplayName("alias 绑定与 __(枚举)/__(字符串)/__(null) 取值，别名数量与重复校验")
        public void testTupleAlias() {
            Tuple4<Integer, String, String, Integer> userInfo = new Tuple4<>(1, "Tom", "nullval", 20);
            userInfo.alias(ID, NAME, null, AGE);
            Integer id = userInfo.__(ID);
            String name = userInfo.__("NAME");
            String nullVal = userInfo.__((TupleAlias) null);
            String nullVal1 = userInfo.__((String) null);
            assertEquals(1, id);
            assertEquals("Tom", name);
            assertEquals("nullval", nullVal);
            assertEquals("nullval", nullVal1);

            Tuple2<String, Integer> t2 = new Tuple2<>("abc", 20).alias("NAME", "AGE");
            Integer age = t2.<Integer>__("AGE");
            String name1 = t2.__(NAME);
            assertEquals(20, age);
            assertEquals("abc", name1);

            Tuple2<String, Integer> zsTuple = new Tuple2<>("zs", 12);
            Exception e1 = assertThrows(NumberOfAliasesException.class, () -> zsTuple.alias(A, B, C));
            assertEquals("参数`aliases`的长度不等于2。", e1.getMessage());
            Exception e2 = assertThrows(AliasDuplicateException.class, () -> zsTuple.alias(A, B, B));
            assertEquals("别名不能重复！", e2.getMessage());
        }

        @Test
        @DisplayName("copyAliases：元素数量不匹配抛异常；字符串别名与枚举别名复制后的 aliasType")
        public void testCopyAliases() {
            Tuple3<String, Integer, Integer> t3 = new Tuple3<>("a", 1, 2).alias(A, B, C);
            Tuple2<String, Integer> t2 = new Tuple2<>("abc", 20).alias("NAME", "AGE");
            Tuple2<String, Integer> t21 = new Tuple2<>("abc", 20).alias(NAME, AGE);
            Tuple2<String, Integer> t22 = new Tuple2<>("111", 15);
            Tuple2<String, Integer> t23 = new Tuple2<>("111", 15);

            assertEquals("tuple", t3.aliasType());
            Exception e = assertThrows(NumberOfAliasesException.class, () -> t3.copyAliases(t2));
            assertEquals("参数`tuple`的元素数量不等于3。", e.getMessage());
            assertEquals("tuple", t3.aliasType());

            t22.copyAliases(t2);
            assertEquals("string", t22.aliasType());
            t23.copyAliases(t21);
            assertEquals("tuple", t23.aliasType());
        }

        @ParameterizedTest(name = "[{index}] 下标 {0}")
        @MethodSource("com.iofairy.test.TupleTest#foreachElementsCases")
        @DisplayName("element(i) 不带别名与 elementWithAlias(i) 带别名遍历")
        public void testForeachElements(int index, Object expectedElement, String expectedAlias, Object expectedAliasValue) {
            Tuple2<String, Integer> t2 = new Tuple2<>("zs", 20).alias("name", "age");
            assertEquals(expectedElement, t2.element(index));
            Tuple2<String, Object> elementWithAlias = t2.elementWithAlias(index);
            assertEquals(expectedAlias, elementWithAlias._1);
            assertEquals(expectedAliasValue, elementWithAlias._2);
            assertEquals("(name: \"zs\", age: 20)", t2.toString());
        }
    }

    @Nested
    @DisplayName("equals 与 clone/copy")
    class TupleEquality {

        @Test
        @DisplayName("equals：Tuple0/Tuple1/Tuple2、null 元素、别名语义（无别名 vs 带别名不等）")
        public void testTupleEquals() {
            assertTrue(Tuple.of().equals(Tuple0.instance()));
            assertFalse(new Tuple2<>("1", "a").equals(Tuple0.instance()));
            assertTrue(Tuple.of(new Tuple2<>("zs", 123)).equals(new Tuple1<>(Tuple.of("zs", 123))));
            assertTrue(Tuple.of(new Tuple2<>("zs", null)).equals(new Tuple1<>(Tuple.of("zs", null))));
            assertFalse(Tuple.of(new Tuple2<>("zs", 123), 123).equals(new Tuple1<>(Tuple.of("zs", 123))));
            assertTrue(new Tuple2<>("zs", null).equals(new Tuple2<>("zs", null)));
            assertFalse(new Tuple2<>("zs", null).equals(new Tuple2<>("zs", 123)));
            assertFalse(new Tuple2<>("zs", null).equals(null));
            assertFalse(new Tuple2<>("zs", null).equals(new Object()));

            Tuple2<String, Object> zs = new Tuple2<>("zs", null);
            Tuple2<String, Object> zsWithAlias = new Tuple2<>("zs", null).alias(A, B);
            assertFalse(new Tuple2<>("zs", null).alias(A, B).equals(zs));
            assertTrue(zsWithAlias.equals(zs.copyAliases(zsWithAlias)));

            Tuple4<Integer, Tuple0, Object, Tuple2<String, Object>> tuple1 =
                    new Tuple4<>(1, Tuple0.instance(), null, new Tuple2<>("zs", null));
            Tuple4<Integer, Tuple0, Object, Tuple2<String, Object>> tuple2 =
                    new Tuple4<>(1, Tuple0.instance(), null, zsWithAlias);
            Tuple4<Integer, Tuple0, Object, Tuple2<String, Object>> tuple3 =
                    new Tuple4<>(1, Tuple0.instance(), null, new Tuple2<>("zs", null).alias(A, B));
            Tuple4<Integer, Tuple0, Object, Tuple2<String, Object>> tuple4 =
                    new Tuple4<>(1, Tuple0.instance(), null, new Tuple2<>("zs", null).alias("A", "B"));

            assertFalse(tuple1.equals(tuple2));
            assertTrue(tuple2.equals(tuple3));
            assertFalse(tuple3.equals(tuple4));
        }

        @Test
        @DisplayName("clone/copy：不共享引用，别名随克隆保留，嵌套元组 toString")
        public void testCloneAndCopy() {
            Tuple2<String, Integer> t2 = new Tuple2<>("zs", 20).alias("NAME", "AGE");
            Tuple2<String, Integer> clone1 = (Tuple2<String, Integer>) Tuple.clone(t2);
            Tuple4<Integer, Tuple0, Object, Tuple2<String, Object>> tuple =
                    new Tuple4<>(1, Tuple0.instance(), null, new Tuple2<>("zs", null).alias(A, B));
            Tuple4<Integer, Tuple0, Object, Tuple2<String, Object>> clone2 =
                    (Tuple4<Integer, Tuple0, Object, Tuple2<String, Object>>) Tuple.clone(tuple);
            Tuple4<Integer, Tuple0, Object, Tuple2<String, Object>> copy = tuple.copy();

            assertFalse(t2 == clone1);
            assertFalse(tuple == clone2);
            assertEquals("string", clone1.aliasType());
            assertEquals("null", clone2.aliasType());
            assertEquals("(A: \"zs\", B: null)", clone2._4.toString());
            assertEquals("(1, (), null, (A: \"zs\", B: null))", copy.toString());
        }
    }

    @Nested
    @DisplayName("toMap 与 toString")
    class ToMapAndToString {

        @Test
        @DisplayName("toMap：无别名为 _1/_2，别名为别名键，null 别名键保留 null")
        public void testTupleToMap() {
            Tuple2<String, Integer> t2 = new Tuple2<>("zs", 20);
            Map<String, Object> map = t2.toMap();
            assertEquals("{_1=zs, _2=20}", map.toString());
            t2.alias("NAME", "AGE");
            Map<String, Object> map1 = t2.toMap();
            assertEquals("{NAME=zs, AGE=20}", map1.toString());

            Tuple4<Integer, String, String, Integer> userInfo = new Tuple4<>(1, "Tom", "nullval", 20);
            userInfo.alias(ID, NAME, null, AGE);
            Map<String, Object> userMap = userInfo.toMap();
            assertEquals("{null=nullval, ID=1, NAME=Tom, AGE=20}", userMap.toString());
            assertEquals("nullval", userMap.get(null));
        }

        @Test
        @DisplayName("toString：9 元嵌套容器（char[]/Map/HashMap 多类型键/嵌套 Entry）")
        public void testTupleToString() {
            Object[] os = null;
            char ch = 'a';
            String s = "abc";
            char[] a = {'a', 'b', 'c'};
            char[] a1 = {};
            Character[] c1 = {'a', 'b', null, 'c'};
            Character[] c2 = {};
            CharSequence[] cs = {"a", "b", "", "c", null};
            CharSequence[] cs1 = {};
            String[] ss = {"a", "b", null, "", "c"};
            String[] ss1 = {};
            Integer[] is = {};
            boolean[] bs = {true, false};
            double[] ds = {1.123456, 2.20987, 3.36543};

            AbstractMap.SimpleEntry<char[], String> entry1 = new AbstractMap.SimpleEntry<>(new char[]{'a', 'b'}, "abc");
            AbstractMap.SimpleEntry<AbstractMap.SimpleEntry<char[], String>, String> entry2 = new AbstractMap.SimpleEntry<>(entry1, "123");

            List<Serializable> arraysArrayList = Arrays.asList("abc", "123", a);
            List<Serializable> subList = arraysArrayList.subList(0, 2);
            List<String> sList = new ArrayList<>();
            sList.add("a1");
            sList.add("a2");
            sList.add("a3");
            List<String> subList1 = sList.subList(0, 2);

            Map<Integer, Integer> map1 = Map.of(1, 2);
            Map<? extends Serializable, Integer> mapN = Map.of('1', 2, "3", 4);
            Map<Object, Object> singletonMap = Collections.singletonMap("a", subList);
            TreeMap<Object, Object> treeMap = new TreeMap<>();
            treeMap.put('1', 1);
            treeMap.put('2', subList1);
            treeMap.put('3', 3);
            NavigableMap<Object, Object> subMap1 = treeMap.subMap('1', true, '3', true);
            NavigableMap<Object, Object> subMap2 = treeMap.descendingMap();

            List<Object> csList = new ArrayList<>();
            csList.add("a");
            csList.add("");
            csList.add(null);
            csList.add(entry2);
            csList.add(arraysArrayList);
            csList.add(subMap1);
            csList.add(1);

            Map<Object, Object> hashMap = new HashMap<>();
            hashMap.put(c1, ss);
            hashMap.put(ss1, bs);
            hashMap.put(mapN, subMap2);
            hashMap.put(null, os);
            hashMap.put(singletonMap, csList);
            hashMap.put(subList1, cs);
            hashMap.put(map1, map1);

            Tuple9<Object[], Object, char[], char[], ? extends Map<?, Integer>, Character, Map<Object, Object>, double[], CharSequence[]> tuple =
                    Tuple.of(os, null, a, a1, mapN, ch, hashMap, ds, cs1).alias("1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th");

            String tupleString = tuple.toString();
            // HashMap 的 kv 顺序每次运行可能不同，因此只断言结构与关键片段
            assertEquals(9, tuple.arity());
            assertTrue(tupleString.startsWith("(") && tupleString.endsWith(")"));
            assertTrue(tupleString.contains("['a', 'b', 'c']"));
            assertTrue(tupleString.contains("8th: [1.123456, 2.20987, 3.36543]"));
            assertTrue(tupleString.contains("9th: [])"));
            assertTrue(tupleString.contains("1st: null"));
        }

        @Test
        @DisplayName("toString：三维数组嵌套与别名")
        public void testTupleToString1() {
            char[][][] chars = {{{'a', 'b'}, null}, {{'1', '2'}}, null, {}};
            Object[][][] objects = {{{'a', "b", null}, null}, {{'1', 2, 1.205}}, null, {}};
            Object[][][] objects1 = null;

            Tuple3<char[][][], Object[][][], Object[][][]> tuple = Tuple.of(chars, objects, objects1).alias("3DCharArr", "3DObjectArr", "3DObjectArr1");
            assertEquals("(3DCharArr: [[['a', 'b'], null], [['1', '2']], null, []], " +
                    "3DObjectArr: [[['a', \"b\", null], null], [['1', 2, 1.205]], null, []], 3DObjectArr1: null)", tuple.toString());
        }
    }

    static Stream<Arguments> foreachElementsCases() {
        return Stream.of(
                Arguments.of(0, "zs", "name", "zs"),
                Arguments.of(1, 20, "age", 20)
        );
    }
}
