package punch.transform;
import java.util.*;
import java.io.*;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
/** Version-pinned, narrowly scoped hooks. Mapping values are generated from the build's SRG mapping. */
public final class PunchTransformer implements IClassTransformer {
    private static final String HOOK="punch/legacy/Legacy";
    private final Properties p=new Properties();
    public PunchTransformer(){try(InputStream in=getClass().getResourceAsStream("/punch-hooks.properties")){if(in==null)throw new IOException("mapping");p.load(in);}catch(IOException e){throw new IllegalStateException("Punch hook mapping missing",e);}}
    private String get(String k){return p.getProperty(k,"");}
    private MethodInsnNode invoke(String method,String desc){return new MethodInsnNode(Opcodes.INVOKESTATIC,HOOK,method,desc,false);}
    private boolean method(MethodNode m,String k){return m.name.equals(get(k+".name"))&&m.desc.equals(get(k+".desc"));}
    private void returns(MethodNode m,String name,String desc,boolean self){
        for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==Opcodes.RETURN){InsnList ins=new InsnList();if(self)ins.add(new VarInsnNode(Opcodes.ALOAD,0));ins.add(invoke(name,desc));m.instructions.insertBefore(n,ins);}
    }
    private void guard(MethodNode m,String name,String desc,boolean selfAndButton,boolean boolReturn){
        InsnList ins=new InsnList();if(selfAndButton){ins.add(new VarInsnNode(Opcodes.ALOAD,0));ins.add(new VarInsnNode(Opcodes.ALOAD,1));}
        ins.add(invoke(name,desc));LabelNode go=new LabelNode();
        ins.add(new JumpInsnNode(Opcodes.IFEQ,go));
        if(boolReturn){ins.add(new InsnNode(Opcodes.ICONST_0));ins.add(new InsnNode(Opcodes.IRETURN));}else ins.add(new InsnNode(Opcodes.RETURN));
        ins.add(go);ins.add(new FrameNode(Opcodes.F_SAME,0,null,0,null));m.instructions.insert(ins);
    }
    @Override public byte[] transform(String name,String transformed,byte[] bytes){
        if(bytes==null)return null;
        String owner=name.replace('.','/');
        boolean mc=owner.equals(get("minecraft")),hud=owner.equals(get("hud")),screen=owner.equals(get("screen")),menu=owner.equals(get("title"))||owner.equals(get("pause"));
        boolean chat=owner.equals(get("chat"));
        boolean tab=owner.equals(get("tab")),label=owner.equals(get("label")),living=owner.equals(get("living")),font=owner.equals(get("font"));
        if(!mc&&!hud&&!screen&&!menu&&!tab&&!label&&!living&&!font&&!chat)return bytes;
        try{
            ClassNode node=new ClassNode();new ClassReader(bytes).accept(node,0);int count=0;
            for(Object method:node.methods){MethodNode m=(MethodNode)method;
                if(chat&&method(m,"chatmsg")){InsnList i=new InsnList();i.add(new VarInsnNode(Opcodes.ALOAD,1));i.add(invoke("socialChat","(Ljava/lang/Object;)Ljava/lang/Object;"));i.add(new TypeInsnNode(Opcodes.CHECKCAST,get("chatcomponent")));i.add(new VarInsnNode(Opcodes.ASTORE,1));m.instructions.insert(i);count++;}
                if(tab&&method(m,"socialtab")){for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==Opcodes.ARETURN){InsnList i=new InsnList();i.add(new VarInsnNode(Opcodes.ALOAD,1));i.add(invoke("socialTab","(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/String;"));m.instructions.insertBefore(n,i);}count++;}
                if(label&&method(m,"sociallabel")){InsnList i=new InsnList();i.add(new VarInsnNode(Opcodes.ALOAD,1));i.add(new VarInsnNode(Opcodes.ALOAD,2));i.add(invoke("socialLabel","(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;"));i.add(new VarInsnNode(Opcodes.ASTORE,2));m.instructions.insert(i);count++;}
                if(living&&method(m,"cosmeticmodel")){for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==Opcodes.RETURN){InsnList i=new InsnList();i.add(new VarInsnNode(Opcodes.ALOAD,1));i.add(invoke("cosmeticModel","(Ljava/lang/Object;)V"));m.instructions.insertBefore(n,i);}count++;}
                if(living&&method(m,"socialliving")){
                    for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
                        MethodInsnNode call=(MethodInsnNode)n;
                        if(call.name.equals(get("formatted.name"))&&call.owner.equals(get("formatted.owner"))&&call.desc.equals("()Ljava/lang/String;")){
                            InsnList i=new InsnList();i.add(new VarInsnNode(Opcodes.ALOAD,1));i.add(invoke("socialLivingLabel","(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/String;"));m.instructions.insert(n,i);count++;
                        }
                    }
                }
                if(font&&(method(m,"glyph")||method(m,"unicodeglyph")||method(m,"width")||(m.name.equals("getCharWidthFloat")&&m.desc.equals("(C)F")))){boolean glyph=method(m,"glyph")||method(m,"unicodeglyph"),floatWidth=!glyph&&m.desc.equals("(C)F");InsnList i=new InsnList();LabelNode next=new LabelNode();i.add(new VarInsnNode(Opcodes.ILOAD,1));i.add(new LdcInsnNode(0xe001));i.add(new JumpInsnNode(Opcodes.IF_ICMPNE,next));if(glyph){i.add(new VarInsnNode(Opcodes.ALOAD,0));i.add(new FieldInsnNode(Opcodes.GETFIELD,node.name,get("fontx"),"F"));i.add(new VarInsnNode(Opcodes.ALOAD,0));i.add(new FieldInsnNode(Opcodes.GETFIELD,node.name,get("fonty"),"F"));i.add(invoke("socialGlyph","(FF)F"));i.add(new InsnNode(Opcodes.FRETURN));}else if(floatWidth){i.add(new LdcInsnNode(9f));i.add(new InsnNode(Opcodes.FRETURN));}else{i.add(new IntInsnNode(Opcodes.BIPUSH,9));i.add(new InsnNode(Opcodes.IRETURN));}i.add(next);i.add(new FrameNode(Opcodes.F_SAME,0,null,0,null));m.instructions.insert(i);count++;}
                if(mc&&method(m,"tick")){returns(m,"tick","()V",false);count++;}
                if(hud&&method(m,"render")){returns(m,"hud","()V",false);count++;}
                if(hud&&method(m,"score")){returns(m,"afterScore","()V",false);guard(m,"beforeScore","()Z",false,false);count++;}
                if(hud&&method(m,"crosshair")){guard(m,"customCrosshair","()Z",false,m.desc.endsWith(")Z"));count++;}
                if(screen&&method(m,"init")){returns(m,"menu","(L"+get("screen")+";)V",true);count++;}
                if(menu&&method(m,"action")){guard(m,"action","(L"+get("screen")+";L"+get("button")+";)Z",true,false);count++;}
            }
            if(count==0){System.err.println("[Punch Core] No hook matched "+owner+"; original class retained.");return bytes;}
            ClassWriter w=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(w);System.out.println("[Punch Core] "+owner+" hooks="+count);return w.toByteArray();
        }catch(RuntimeException e){System.err.println("[Punch Core] Hook disabled for "+owner+": "+e.getClass().getSimpleName());return bytes;}
    }
}
