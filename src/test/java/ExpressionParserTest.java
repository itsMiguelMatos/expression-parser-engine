import java.math.*;
import java.util.*;
public class ExpressionParserTest {
    static void eq(String expression,String expected){
        var v=ExpressionParser.parse(expression).evaluate(Map.of("x",new BigDecimal("4")));
        if(v.compareTo(new BigDecimal(expected))!=0)throw new AssertionError(expression+" = "+v);
    }
    static void bad(String source){try{ExpressionParser.parse(source);throw new AssertionError(source);}catch(IllegalArgumentException expected){}}
    public static void main(String[] args){
        eq("2+3*4","14");eq("(2+3)*4","20");eq("10-3-2","5");eq("8/4/2","1");eq("-x * -2","8");eq(".5 + 1.25","1.75");
        eq("0.1+0.2","0.3");bad("2 3");bad("(2+4");bad("1e3");bad(".");bad("x;system()");bad("(".repeat(66)+"1"+")".repeat(66));
        try{ExpressionParser.parse("1/0").evaluate(Map.of());throw new AssertionError();}catch(ArithmeticException expected){}
        try{ExpressionParser.parse("missing").evaluate(Map.of());throw new AssertionError();}catch(IllegalArgumentException expected){}
        System.out.println("ExpressionParserTest OK");
    }
}
