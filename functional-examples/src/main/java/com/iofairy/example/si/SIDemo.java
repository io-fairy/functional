/*
 * Copyright (C) 2021 iofairy, <https://github.com/io-fairy/functional>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.iofairy.example.si;

import com.iofairy.si.SI;
import com.iofairy.si.UndefinedVariablePolicy;
import com.iofairy.tuple.Tuple;

import java.util.HashMap;
import java.util.Map;

/**
 * SI Demo: string interpolation covering — named/positional variables,
 * Tuple sources, {@code SI.init / SI.load / fill}, add/del/set, default
 * values ({@code ": "}), meta characters, nested interpolation, layered
 * config resolution, circular reference detection, pipeline filters,
 * custom filters, {@code ":~"} date pattern, undefined-variable policies
 * and variable-name extraction.
 *
 * @author GG
 * @since 0.7.1
 */
public class SIDemo {
    public static void main(String[] args) {
        staticInterpolation();
        System.out.println("============================================================");
        namedVariables();
        System.out.println("============================================================");
        tupleSource();
        System.out.println("============================================================");
        initLoadFill();
        System.out.println("============================================================");
        addDelSet();
        System.out.println("============================================================");
        defaultValueAndMetaChar();
        System.out.println("============================================================");
        nestedInterpolation();
        System.out.println("============================================================");
        layeredConfig();
        System.out.println("============================================================");
        cyclicDetection();
        System.out.println("============================================================");
        pipelineFilters();
        System.out.println("============================================================");
        customFilter();
        System.out.println("============================================================");
        datePattern();
        System.out.println("============================================================");
        undefinedPolicy();
        System.out.println("============================================================");
        variableNames();
        System.out.println("============================================================");
        abbrFilter();
    }

    static void staticInterpolation() {
        System.out.println(">>>>> positional variables (SI.$) <<<<<");
        System.out.println(SI.$("userId: ${0}, orderName: ${?}", 10000, "'order_test'"));
        /*
         * ${} is the escape of "$": prints a literal "$"
         */
        System.out.println(SI.$("price: ${0}${}", 100));
    }

    static void namedVariables() {
        System.out.println(">>>>> named variables (SI.of) <<<<<");
        SI si = SI.of("name", "Jack", "age", 20);
        System.out.println(si.$("name: ${name}, age: ${age}"));

        Map<String, Object> map = new HashMap<>();
        map.put("orderId", "order_123");
        map.put("price", 10.5);
        System.out.println(SI.of(map).$("orderId: ${orderId}, price: ${price}"));
    }

    static void tupleSource() {
        System.out.println(">>>>> Tuple as variable source <<<<<");
        /*
         * with alias: variables are ${NAME} / ${ID}
         */
        SI si = Tuple.of("zs", 123456).alias("NAME", "ID").toSI();
        System.out.println(si.$("${NAME}--${ID}"));
        /*
         * without alias: variables fall back to positional names ${_1} / ${_2}
         */
        SI si1 = Tuple.of("zs", 123456).toSI();
        System.out.println(si1.$("${_1}--${_2}"));
        /*
         * multiple tuples can be merged into one SI
         */
        SI si2 = SI.of(
                Tuple.of("zs", 20).alias("name", "age"),
                Tuple.of("tom", 190.5).alias("nickName", "height"));
        System.out.println(si2.$("${name}(${nickName}) is ${age}, height ${height}"));
    }

    static void initLoadFill() {
        System.out.println(">>>>> SI.init / SI.load: aligned key-value pairs (key ends with ' ->' / ' >>>' / ' >>') <<<<<");
        /*
         * SI.init: keys are auto-trimmed, so the pairs can be visually aligned;
         * the key part after trimming must end with the separator
         */
        SI si = SI.init("         ip ->", "127.0.0.1",
                "         db ->", "testdb",
                "       port ->", 3306);
        System.out.println(si.$("ip: ${ip}, port: ${port}, db: ${db}"));
        /*
         * fill: append more variables to an existing SI
         */
        si.fill("     dbType ->", "mysql");
        System.out.println(si.$("dbType: ${dbType}"));
        /*
         * SI.load: same key style; keys are taken as written (only the
         * separator suffix is stripped)
         */
        SI si2 = SI.load("ip ->", "192.168.0.1",
                "port ->", 8080);
        System.out.println(si2.$("ip: ${ip}, port: ${port}"));
    }

    static void addDelSet() {
        System.out.println(">>>>> add / del / set <<<<<");
        SI si = SI.of("name", "zs");
        System.out.println(si.$("${name}--${age}--${height}"));

        si.add("age", 20);                              // add pairs
        si.add(Tuple.of(190.5).alias("height"));        // add a tuple
        System.out.println(si.$("${name}--${age}--${height}"));

        si.del("age", "height");                        // delete variables
        System.out.println(si.$("${name}--${age}--${height}"));

        si.set(Tuple.of("tom", 21).alias("name", "age"));   // set: replace the whole variable set
        System.out.println(si.$("${name}--${age}--${height}"));
    }

    static void defaultValueAndMetaChar() {
        System.out.println(">>>>> default values (': ' separator, first occurrence wins) <<<<<");
        SI si = Tuple.of("zs", null).alias("NAME", "ID").toSI();
        System.out.println(si.$("${NAME}--${NAME: tom}"));      // value exists: default ignored
        System.out.println(si.$("${ID: 123456}"));              // value is null: default used
        System.out.println(si.$("${nickname: guest}"));         // variable missing: default used
        /*
         * "${ID1:}" (no space after ':') is NOT a default value, it stays literal;
         * "${age::20}" double colon is NOT the separator either
         */
        System.out.println(si.$("${ID1:}--${age::20}"));

        System.out.println(">>>>> meta characters <<<<<");
        SI si2 = Tuple.of("zs", 123456).alias("NAME", "ID").toSI();
        System.out.println(si2.$("$${ID}"));        // "$" escaped, then ${ID} interpolated -> "$123456"
        System.out.println(si2.$("$$$${ID}"));      // "$$$123456"
        System.out.println(si2.$("${}"));           // "${}" itself is the escape of '$' -> "$"
        System.out.println(si2.$("${}{ID}"));       // "${}" + "{ID}" -> "${ID}"
    }

    static void nestedInterpolation() {
        System.out.println(">>>>> nested interpolation (language-key style) <<<<<");
        /*
         * key "x_en" is composed of "x" + "_" + the value of "lang"
         */
        SI si = SI.of("lang", "en", "x_en", "Hello World").setEnableNestedSI(true);
        System.out.println(si.$("${x_${lang}}"));
        /*
         * default value after ": " also participates in nested parsing
         */
        System.out.println(si.$("${nickname: guest}"));
        System.out.println(si.$("${x_${lang}: default}"));
        /*
         * values themselves can contain placeholders (setEnableSIInValues)
         */
        SI si2 = SI.of("greet", "Hello ${name}", "name", "world").setEnableNestedSI(true);
        System.out.println(si2.$("${greet}"));
    }

    static void layeredConfig() {
        System.out.println(">>>>> nested interpolation: layered config resolution <<<<<");
        /*
         * typical use: multi-datasource config lookup.
         * "${${dbType}.${order}.dbName}" resolves to "ORACLE.1.dbName" / "mysql.1.dbName",
         * falling back to the default datasource when the specific key is missing
         */
        String tpl = "${${dbType}.${order}.dbName: ${${defaultDbType}.${defaultOrder}.dbName}}---}}}"
                + "---${${dbType}.${order}.password: ${${defaultDbType}.${defaultOrder}.password: mysql**sa-pass}}";
        SI si = SI.of("dbType", "ORACLE", "order", "1", "defaultDbType", "mysql").setEnableNestedSI(true);
        System.out.println(si.$(tpl));

        si.add("defaultOrder", "2", "mysql.2.dbName", "mysqlDb");
        System.out.println(si.$(tpl));      // default branch resolved

        si.add("ORACLE.1.dbName", "oracledb");
        System.out.println(si.$(tpl));      // specific branch resolved
    }

    static void cyclicDetection() {
        System.out.println(">>>>> circular reference detection <<<<<");
        Map<String, Object> map = new HashMap<>();
        map.put("one", "${three}");
        map.put("three", "${one}");
        map.put("four", 4);
        SI si = SI.of(map).setEnableNestedSI(true);
        try {
            si.$("value: ${one}");
        } catch (Exception e) {
            System.out.println("caught: " + e.getMessage());
        }
    }

    static void pipelineFilters() {
        System.out.println(">>>>> pipeline filters <<<<<");
        SI si = SI.of("price", 1234.567, "name", "abcdefghij12345", "birthday", "2026-12-02 06:00:00",
                "s", "  hello world  ", "phone", "13812345678", "code", "abc123DEF", "amount", "1234.56");
        System.out.println(si.$("price: ${price | num('#,##0.00')}"));
        System.out.println(si.$("amount: ${amount | currency}"));               // default CNY
        System.out.println(si.$("amount: ${amount | currency('USD')}"));
        System.out.println(si.$("name: ${name | abbr(10)}"));
        System.out.println(si.$("day: ${birthday | dt('yyyy/MM/dd')}"));
        System.out.println(si.$("code: ${name | substr(0, 4) | upper}"));
        System.out.println(si.$("s: ${s | trim | upper}"));
        System.out.println(si.$("phone: ${phone | mask(3, 4)}"));
        System.out.println(si.$("seq: ${ | padLeft(12, '0')}", "42"));
        System.out.println(si.$("path: ${ | replace('\\', '/')}", "a\\b\\c"));
        /*
         * missing variable + default value: the default value goes through the filter chain
         */
        System.out.println(si.$("${account: unknown | upper}"));
    }

    static void abbrFilter() {
        System.out.println(">>>>> abbr filter <<<<<");

        SI si = Tuple.of("字符串插值本质上是把变量或表达式直接写进字符串字面量里，由编译器或运行时求值后拼成结果，省掉「占位符 + 参数列表」" +
                        "的错位烦恼——各语言只是选了不同的记号：Kotlin、Scala、Groovy、C#、PHP、Bash 走 $ 系（\"Hi $name, ${expr}\"、" +
                        "$\"{name}\"、s\"$name\"），JavaScript/TypeScript 用反引号模板串  `Hi ${name}` ，Python 是 f\"{name=}\" " +
                        "这类 f-string，Ruby 用 \"#{name}\"，Swift 用 \"\\(name)\"，Rust 则以 format!(\"{}\", name) 的宏占位符实现同类效果；" +
                        "而 Go 至今没有原生插值，只有 fmt.Sprintf，Java 更是主流语言里少见的「试过又撤回」——JDK 21/22 曾预览过 STR.\"Hello \\{name}\" " +
                        "的模板处理器方案，JDK 23 因设计争议直接移除，现在只能靠 \"...%s...\".formatted(...) 或 String.format 顶上。" +
                        "这些写法看着像同一件事，差别其实在三点：能不能嵌任意表达式（多数能，Bash/PHP 偏弱）、有没有内建格式化与类型检查（C#/Python/Rust 较强）、" +
                        "以及是否区分「文本片段」和「值」——最后一点最要命，因为普通插值最终都塌成一个字符串，拼 SQL 或 HTML 时不会自动转义，所以真到安全敏感的场景，" +
                        "还是得回到参数绑定和模板引擎，而不是指望 f\"...\" 或 ${} 替你挡注入。")
                .alias("long-text").toSI();

        System.out.println(si.$("${long-text | abbr(10, ...<中间省略部分内容>...)}"));
        System.out.println(si.$("${long-text | abbr(20, ...<中间省略部分内容>...)}"));
        System.out.println(si.$("${long-text | abbr(30, ……<中间省略部分内容>……)}"));

    }

    static void customFilter() {
        System.out.println(">>>>> custom filters (register / override / unregister) <<<<<");
        SI si = SI.of("name", "zhangsan");
        si.registerFilter("fx", (v, args) -> v + "#" + args.get(0));
        System.out.println(si.$("${name | fx('USD')}"));
        /*
         * an instance filter can override a built-in one, and unregister restores it
         */
        si.registerFilter("upper", (v, args) -> "[" + v.toString().toUpperCase() + "]");
        System.out.println(si.$("${name | upper}"));
        si.unregisterFilter("upper");
        System.out.println(si.$("${name | upper}"));
        /*
         * global filters apply to every SI instance
         */
        SI.registerGlobalFilter("prefix", (v, args) -> "<<" + v + ">>");
        System.out.println(si.$("${name | prefix}"));
        SI.unregisterGlobalFilter("prefix");
    }

    static void datePattern() {
        System.out.println(">>>>> ':~' date pattern (legacy syntax, equivalent to dt filter) <<<<<");
        SI si = Tuple.of("127.0.0.1", "2025/08/2 10:05:01").alias("ip", "create_time").toSI();
        /*
         * ${var:~ pattern}: parse the variable value with the pattern, then reformat
         */
        System.out.println(si.$("${create_time:~ yyyy/MM/dd'T'HH:mm:ss.SSS}"));
        /*
         * ${var: literal-default:~ pattern}: when the variable is missing,
         * the default value is parsed by the pattern
         */
        System.out.println(si.$("${missing: 2025-08-15 20:30:01:~ yyyy/MM/dd'T'HH:mm:ss.SSS}"));
        /*
         * when the variable value carries its own zone info, the pattern can
         * capture it with '['xxx']' (variable bound via positional arguments)
         */
        System.out.println(SI.$("${create_time: 20250802100501:~ yyyy/MM/dd'T'HH:mm:ss.SSS '['xxx']'}",
                "2025-08-15 20:30:01 [+00:00]"));
    }

    static void undefinedPolicy() {
        System.out.println(">>>>> undefined variable policies <<<<<");
        /*
         * KEEP: keep the original placeholder in the output
         */
        System.out.println(SI.of().setUndefinedVariablePolicy(UndefinedVariablePolicy.KEEP).$("value: ${missing}"));
        /*
         * DEFAULT: output the configured default value
         */
        System.out.println(SI.of().setUndefinedVariablePolicy(UndefinedVariablePolicy.DEFAULT)
                .setUndefinedVariableValue("<N/A>").$("value: ${missing}"));
        /*
         * EXCEPTION: throw UndefinedVariableException
         */
        try {
            SI.of().setUndefinedVariablePolicy(UndefinedVariablePolicy.EXCEPTION).$("value: ${missing}");
        } catch (Exception e) {
            System.out.println("caught: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }

    static void variableNames() {
        System.out.println(">>>>> extract variable names from a template <<<<<");
        /*
         * getVariableNames: keeps duplicates, in order of appearance;
         * getVariableNameSet: de-duplicated, keeps first-occurrence order
         */
        System.out.println(SI.getVariableNames("${NAME}--${age}--${nickName}"));
        System.out.println(SI.getVariableNames("${a}-${b}-${a}"));
        System.out.println(SI.getVariableNameSet("${NAME}-${age}-${NAME}-${nickName}-${age}"));
        /*
         * default values / date patterns / escapes are excluded; `${a|b}` (no space
         * around '|') is an ordinary variable name, not a pipeline
         */
        System.out.println(SI.getVariableNames("${ID: abcd}--${create_time:~ yyyy/MM/dd}--${}--${ip}-${port}"));
        System.out.println(SI.getVariableNames("${a|b}"));
        /*
         * null / blank / no-placeholder inputs yield an empty list
         */
        System.out.println(SI.getVariableNames("no placeholder here"));     // []
        System.out.println(SI.getVariableNames(""));                        // []
    }
}
