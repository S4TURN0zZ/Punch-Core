import java.io.*;import java.util.*;import java.util.zip.*;import org.objectweb.asm.*;import org.objectweb.asm.tree.*;import org.objectweb.asm.tree.analysis.*;import punch.transform.PunchTransformer;
class Verify {
 public static void main(String[] a)throws Exception{
  Properties p=new Properties();p.load(Verify.class.getResourceAsStream("/punch-hooks.properties"));
  PunchTransformer t=new PunchTransformer();int total=0;
  try(ZipFile z=new ZipFile(a[0])){
   for(String k:Arrays.asList("minecraft","hud","screen","title","pause","tab","label","living","font","chat")){
    String c=p.getProperty(k);byte[] b=z.getInputStream(z.getEntry(c+".class")).readAllBytes();byte[] o=t.transform(c,c,b);
    if(Arrays.equals(b,o))throw new AssertionError("No transform: "+k);
    ClassNode n=new ClassNode();new ClassReader(o).accept(n,0);
    for(Object m:n.methods){MethodNode mn=(MethodNode)m;if((mn.access&(Opcodes.ACC_NATIVE|Opcodes.ACC_ABSTRACT))!=0)continue;new Analyzer(new BasicVerifier()).analyze(n.name,mn);total++;}
   }
  }
  System.out.println("Verified "+total+" methods");
 }
}
