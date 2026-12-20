import javax.tools.*;
import java.util.*;
public class Compile {
 public static void main(String[] a) {
  JavaCompiler c=ToolProvider.getSystemJavaCompiler();
  StandardJavaFileManager fm=c.getStandardFileManager(null,null,java.nio.charset.StandardCharsets.UTF_8);
  boolean ok=c.getTask(null,fm,null,List.of("--release","8","-cp",a[0],"-d",a[1]),null,fm.getJavaFileObjects(Arrays.copyOfRange(a,2,a.length))).call();
  System.exit(ok?0:1);
 }
}
