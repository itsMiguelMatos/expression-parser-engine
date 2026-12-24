import java.math.*;
import java.util.*;

/** Recursive-descent parser with a reusable syntax tree; no arbitrary code evaluation. */
public final class ExpressionParser {
    public sealed interface Node permits NumberNode,Variable,Unary,Binary {
        BigDecimal evaluate(Map<String,BigDecimal> variables);
    }
    public record NumberNode(BigDecimal value) implements Node {
        public BigDecimal evaluate(Map<String,BigDecimal> vars){return value;}
    }
    public record Variable(String name) implements Node {
        public BigDecimal evaluate(Map<String,BigDecimal> vars){
            BigDecimal value=vars.get(name);
            if(value==null)throw new IllegalArgumentException("unknown variable: "+name);
            return value;
        }
    }
    public record Unary(char operator,Node operand) implements Node {
        public BigDecimal evaluate(Map<String,BigDecimal> vars){
            BigDecimal n=operand.evaluate(vars);
            return operator=='-'?n.negate():n;
        }
    }
    public record Binary(char operator,Node left,Node right) implements Node {
        public BigDecimal evaluate(Map<String,BigDecimal> vars){
            BigDecimal a=left.evaluate(vars),b=right.evaluate(vars);
            return switch(operator){case '+'->a.add(b);case '-'->a.subtract(b);case '*'->a.multiply(b);
                case '/'->a.divide(b,MathContext.DECIMAL128);default->throw new IllegalStateException();};
        }
    }
    /** Discover required bindings without evaluating the expression. */
    public static Set<String> variables(Node root){
        var names=new TreeSet<String>();
        var pending=new ArrayDeque<Node>();
        pending.push(Objects.requireNonNull(root));
        while(!pending.isEmpty()){
            Node n=pending.pop();
            if(n instanceof Variable v)names.add(v.name());
            else if(n instanceof Unary u)pending.push(u.operand());
            else if(n instanceof Binary b){pending.push(b.left());pending.push(b.right());}
        }
        return Collections.unmodifiableSet(names);
    }
    private final String source;
    private int cursor;
    private ExpressionParser(String source){this.source=source;}
    public static Node parse(String source){
        Objects.requireNonNull(source);
        if(source.length()>1000)throw new IllegalArgumentException("expression longer than 1000 characters");
        var p=new ExpressionParser(source);
        Node n=p.expression(0);p.space();
        if(p.cursor!=source.length())throw p.error("unexpected token");
        return n;
    }
    private Node expression(int depth){
        Node n=term(depth);
        while(true){if(take('+'))n=new Binary('+',n,term(depth));else if(take('-'))n=new Binary('-',n,term(depth));else return n;}
    }
    private Node term(int depth){
        Node n=unary(depth);
        while(true){if(take('*'))n=new Binary('*',n,unary(depth));else if(take('/'))n=new Binary('/',n,unary(depth));else return n;}
    }
    private Node unary(int depth){
        if(depth>64)throw error("nesting limit");
        if(take('+'))return new Unary('+',unary(depth+1));
        if(take('-'))return new Unary('-',unary(depth+1));
        if(take('(')){
            Node n=expression(depth+1);
            if(!take(')'))throw error("expected ')'");
            return n;
        }
        space();int start=cursor;
        if(cursor<source.length()&&(Character.isLetter(source.charAt(cursor))||source.charAt(cursor)=='_')){
            cursor++;
            while(cursor<source.length()&&(Character.isLetterOrDigit(source.charAt(cursor))||source.charAt(cursor)=='_'))cursor++;
            return new Variable(source.substring(start,cursor));
        }
        while(cursor<source.length()&&digit(source.charAt(cursor)))cursor++;
        if(cursor<source.length()&&source.charAt(cursor)=='.'){
            cursor++;while(cursor<source.length()&&digit(source.charAt(cursor)))cursor++;
        }
        if(start==cursor)throw error("expected number, variable or '('");
        try{return new NumberNode(new BigDecimal(source.substring(start,cursor)));}
        catch(NumberFormatException ex){throw error("invalid decimal");}
    }
    private static boolean digit(char c){return c>='0'&&c<='9';}
    private void space(){while(cursor<source.length()&&Character.isWhitespace(source.charAt(cursor)))cursor++;}
    private boolean take(char c){space();if(cursor<source.length()&&source.charAt(cursor)==c){cursor++;return true;}return false;}
    private IllegalArgumentException error(String msg){return new IllegalArgumentException(msg+" at offset "+cursor);}
    public static void main(String[] args){
        String input=args.length==0?"units * (price - discount)":String.join(" ",args);
        Node tree=parse(input);
        System.out.println(tree);
        System.out.println(tree.evaluate(Map.of("units",new BigDecimal("3"),"price",new BigDecimal("12.50"),"discount",new BigDecimal("2.00"))));
    }
}
