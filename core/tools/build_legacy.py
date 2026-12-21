"""Compile original shared UI + version adapter against SRG temp client; remap Punch only."""
import pathlib,sys,subprocess,os,tempfile,zipfile,shutil
root=pathlib.Path(__file__).resolve().parents[1];deps=pathlib.Path(sys.argv[1])
def hook_map(d):
    cls={};methods={};fields={};owner=''
    for line in (d/"mappings.tiny").read_text().splitlines():
        x=line.split("\t")
        if x[0]=="c":owner=x[2];cls[owner]=x[1]
        elif x[0]=="" and x[1]=="m":methods[(owner,x[4])]=(x[3],x[2])
        elif x[0]=="" and x[1]=="f":fields[(owner,x[4])]=x[3]
    names={"minecraft":"net/minecraft/client/Minecraft","hud":"net/minecraft/client/gui/GuiIngame","screen":"net/minecraft/client/gui/GuiScreen","title":"net/minecraft/client/gui/GuiMainMenu","pause":"net/minecraft/client/gui/GuiIngameMenu","button":"net/minecraft/client/gui/GuiButton","tab":"net/minecraft/client/gui/GuiPlayerTabOverlay","label":"net/minecraft/client/renderer/entity/Render","font":"net/minecraft/client/gui/FontRenderer"}
    names["chat"]="net/minecraft/client/gui/GuiNewChat"
    names["living"]="net/minecraft/client/renderer/entity/"+("RendererLivingEntity" if d.name=="1.8.9" else "RenderLivingBase")
    p={k:cls[v] for k,v in names.items()}
    hooks={"tick":("minecraft","func_71407_l"),"render":("hud","func_175180_a"),"score":("hud","func_180475_a"),"crosshair":("hud","func_175183_b" if d.name=="1.8.9" else "func_184045_a"),"init":("screen","func_146280_a"),"action":("title","func_146284_a"),"socialtab":("tab","func_175243_a"),"sociallabel":("label","func_147906_a"),"glyph":("font","func_181559_a"),"width":("font","func_78263_a"),"unicodeglyph":("font","func_78277_a"),"chatmsg":("chat","func_146227_a")}
    for k,(c,m) in hooks.items():p[k+".name"],p[k+".desc"]=methods[(names[c],m)]
    # SRG 1.12.2 records a generic Object descriptor; the real bytecode erases T to Entity.
    if d.name=="1.12.2":p["sociallabel.desc"]=p["sociallabel.desc"].replace("Ljava/lang/Object;","L"+cls["net/minecraft/entity/Entity"]+";",1)
    living_entity=cls["net/minecraft/entity/EntityLivingBase"]
    p["socialliving.name"]=methods[(names["living"],"func_177067_a")][0]
    # Select the typed implementation, not the compiler bridge receiving Entity/Object.
    p["socialliving.desc"]="(L"+living_entity+";DDD)V"
    p["cosmeticmodel.name"]=methods[(names["living"],"func_77036_a")][0]
    p["cosmeticmodel.desc"]="(L"+living_entity+";FFFFFF)V"
    formatted="net/minecraft/util/IChatComponent" if d.name=="1.8.9" else "net/minecraft/util/text/ITextComponent"
    p["chatcomponent"]=cls[formatted]
    p["formatted.owner"]=cls[formatted]
    p["formatted.name"]=methods[(formatted,"func_150254_d")][0]
    p["buttonlist"]=fields[(names["screen"],"field_146292_n")]
    p["fontx"]=fields[(names["font"],"field_78295_j")];p["fonty"]=fields[(names["font"],"field_78296_k")]
    return p
for v in sys.argv[2:]:
 print("BUILD",v,flush=True)
 d=deps/v
 with tempfile.TemporaryDirectory() as tmp:
  t=pathlib.Path(tmp);src=t/"src";shutil.copytree(root/"legacy/src",src)
  if v=="1.12.2":
   p=src/"punch/legacy/Legacy.java";p.write_text(p.read_text().replace("import net.minecraft.util.BlockPos;","import net.minecraft.util.math.BlockPos;").replace("net.minecraft.util.IChatComponent","net.minecraft.util.text.ITextComponent").replace("net.minecraft.util.ChatComponentTranslation","net.minecraft.util.text.TextComponentTranslation").replace("net.minecraft.util.ChatComponentText","net.minecraft.util.text.TextComponentString").replace("stack==null","stack==null||stack.func_190926_b()").replace("c.field_71439_g.func_70694_bm()","c.field_71439_g.func_184614_ca()").replace("stack.field_77994_a","stack.func_190916_E()").replace(".field_76791_y",".func_185359_l()"))
  cp=os.pathsep.join([str(d/"named.jar"),(d/"classpath.txt").read_text(),str(deps/"launchwrapper.jar"),str(deps/"asm.jar")]);classes=t/"classes";classes.mkdir()
  files=[*sorted((root/"src").rglob("*.java")),*sorted(src.rglob("*.java"))]
  subprocess.run(["java","-m","jdk.compiler/com.sun.tools.javac.Main","-source","8","-target","8","-proc:none","-encoding","UTF-8","-classpath",cp,"-d",str(classes),*map(str,files)],check=True)
  named=t/"punch-named.jar"
  with zipfile.ZipFile(named,"w",zipfile.ZIP_DEFLATED) as z:
   for f in classes.rglob("*.class"):z.write(f,f.relative_to(classes).as_posix())
   for f in (root/"assets").rglob("*"):
    if f.is_file():z.write(f,f.relative_to(root).as_posix())
   z.writestr("punch-hooks.properties","\n".join(k+"="+v for k,v in hook_map(d).items())+"\n")
  out=root.parent/"bundled"/("punch-core-"+v+".jar")
  subprocess.run(["java","-Xmx768m","-jar",str(deps/"remapper.jar"),str(named),str(out),str(d/"mappings.tiny"),"srg","official",str(d/"named.jar"),*(d/"classpath.txt").read_text().split(os.pathsep),"--ignoreConflicts"],check=True)
  print(out,flush=True)
