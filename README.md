# Expression Parser Engine

Parse and evaluate small arithmetic expressions without passing them to a scripting engine. This is useful for configuration formulas where the expected language is deliberately narrower than Java or JavaScript.

## From text to an expression tree

```text
units * (price - discount)

             *
           /   \
        units   -
               / \
           price  discount
```

The parser consumes input from left to right using recursive descent. Instead of evaluating while reading, it creates a reusable tree. The caller later supplies the variable values.

| Grammar level | Production |
|:--|:--|
| expression | term, then zero or more (+ or −) term |
| term | unary, then zero or more (* or /) unary |
| unary | + unary, − unary, parenthesized expression, number or identifier |

The loops at the expression and term levels make subtraction and division left-associative: 10 − 3 − 2 evaluates to 5. Multiplication and division bind more tightly than addition and subtraction.

## Example

```java
var tree = ExpressionParser.parse("units * (price - discount)");
var total = tree.evaluate(Map.of(
    "units", new BigDecimal("3"),
    "price", new BigDecimal("12.50"),
    "discount", new BigDecimal("2.00")));
System.out.println(total); // 31.50
```

Using BigDecimal avoids binary floating-point artefacts for decimal literals; division uses DECIMAL128 rounding. Variables are resolved exclusively from the supplied map.

## Validation cases

| Input | Expected result |
|:--|:--|
| 2+3*4 | 14 |
| (2+3)*4 | 20 |
| 10-3-2 | 5 |
| 8/4/2 | 1 |
| .5 + 1.25 | 1.75 |
| 0.1+0.2 | 0.3 |
| 1/0 | ArithmeticException |
| 2 3 | Error with source offset |

The included test covers these cases plus unary operators, missing variables, unsupported syntax and excessive nesting. Expressions are capped at 1,000 characters with a nesting limit of 64.

## Scope

There are no function calls, exponent notation, assignment, reflection, or access to operating-system commands. This is a small arithmetic grammar rather than a general compiler. Division rounding follows DECIMAL128; addition, subtraction and multiplication are exact but may produce large numbers, so applications accepting hostile inputs should impose additional numeric limits.

## Build and test

Requires a JDK 17 or later. There are no external dependencies.

```bash
mkdir -p build
javac --release 17 -d build src/main/java/*.java src/test/java/*.java
java -cp build ExpressionParserTest
```

Run the example with `java -cp build ExpressionParser`.

Tested locally using OpenJDK 21 with Java 17 source/target settings.
