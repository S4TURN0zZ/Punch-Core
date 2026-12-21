"""Build Punch Core from named temporary client jars, remap only original Punch bytecode."""
import pathlib,sys,subprocess,os,tempfile,zipfile,json,shutil
root=pathlib.Path(__file__).resolve().parents[1]; deps=pathlib.Path(sys.argv[1]); versions=sys.argv[2:]
for v in versions:
 print("BUILD",v,flush=True)
 d=deps/v; rel="8" if v=="1.16.5" else "17" if v=="1.20.1" else "21"
 with tempfile.TemporaryDirectory() as tmp:
  t=pathlib.Path(tmp);src=t/"src";shutil.copytree(root/"modern/src",src)
  if v in ("1.16.5","1.20.1"):
   p=src/"punch/modern/SocialText.java";q=p.read_text().replace('Identifier.of("punch","social")','new Identifier("punch","social")')
   if v=="1.16.5":q=q.replace('import net.minecraft.text.Text;','import net.minecraft.text.Text;\nimport net.minecraft.text.LiteralText;').replace('Text.literal(', 'new LiteralText(')
   p.write_text(q)
   p=src/"punch/modern/mixin/SocialLabelMixin.java";p.write_text(p.read_text().replace("IF)V","I)V").replace(",float delta",""))
  if v in ("1.16.5","1.20.1"):
   p=src/"punch/modern/Modern.java";p.write_text(p.read_text().replace("d,x-scale,y-2*scale-6,x+scale,y+6,scale,0.0f,x-dx,y-scale-dy,",("" if v=="1.16.5" else "d,")+"x,y,scale,dx,dy,"))
  if v in ("1.16.5","1.20.1"):
   p=src/"punch/modern/mixin/CosmeticModelMixin.java";p.write_text(p.read_text().replace('Identifier.of("punch","textures/solid.png")','new Identifier("punch","textures/solid.png")').replace('.normal(matrices.peek(),nx,ny,nz)', '.normal(matrices.peek().getNormalMatrix(),nx,ny,nz).next()'))
   p=src/"punch/modern/PunchScreen.java";p.write_text(p.read_text().replace("double horizontal,double vertical","double vertical"))
  if v=="1.16.5":
   p=src/"punch/modern/mixin/CosmeticModelMixin.java";p.write_text(p.read_text().replace("getPositionMatrix()","getModel()").replace("getNormalMatrix()","getNormal()"))
   p=src/"punch/modern/Modern.java";q=p.read_text()
   q=q.replace("nativeImage.setColor(","nativeImage.setPixelColor(").replace("d.drawTexture(menuTextureId,x,y,w,h,0f,0f,iw,ih,iw,ih);","MinecraftClient.getInstance().getTextureManager().bindTexture(menuTextureId);DrawableHelper.drawTexture(d,x,y,w,h,0f,0f,iw,ih,iw,ih);")
   q=q.replace("import net.minecraft.client.gui.DrawContext;","import net.minecraft.client.util.math.MatrixStack;\nimport net.minecraft.client.gui.DrawableHelper;\nimport net.minecraft.text.TranslatableText;")
   q=q.replace("effect.getEffectType().value().getName()","effect.getEffectType().getName()")
   q=q.replace("mc().getCurrentFps()","parseFps(mc().fpsDebugString)")
   q=q.replace("    @Override public int fps()", '    static int parseFps(String s){try{return Integer.parseInt(s.split(" ")[0]);}catch(Exception e){return 0;}}\n    @Override public int fps()')
   q=q.replace('c.world.getBiome(c.player.getBlockPos()).getKey().map(k->k.getValue().getPath()).orElse("—")','String.valueOf(c.world.getRegistryManager().get(net.minecraft.util.registry.Registry.BIOME_KEY).getId(c.world.getBiome(c.player.getBlockPos())))')
   q=q.replace('new PackScreen(c.getResourcePackManager(),manager->{c.options.refreshResourcePacks(manager);c.setScreen(back);},c.getResourcePackDir(),Text.translatable("resourcePack.title"))','new PackScreen(back,c.getResourcePackManager(),manager->{c.options.resourcePacks.clear();c.options.incompatibleResourcePacks.clear();for(net.minecraft.resource.ResourcePackProfile profile:manager.getEnabledProfiles()){if(!profile.isAlwaysEnabled()){c.options.resourcePacks.add(profile.getName());if(!profile.getCompatibility().isCompatible())c.options.incompatibleResourcePacks.add(profile.getName());}}c.options.write();c.reloadResources();},c.getResourcePackDir(),new TranslatableText("resourcePack.title"))')
   q=q.replace('canvas(DrawContext d)','canvas(MatrixStack d)').replace('d.fill(x,y,x+w,y+h,a)','DrawableHelper.fill(d,x,y,x+w,y+h,a)').replace('d.drawText(MinecraftClient.getInstance().textRenderer,t,x,y,a,false)','MinecraftClient.getInstance().textRenderer.draw(d,t,x,y,a)').replace('d.getMatrices().','d.')
   q=q.replace(".setScreen(", ".openScreen(")
   for key in ("forward","left","back","right","jump"):q=q.replace(key+"Key","key"+key.capitalize())
   p.write_text(q)
   p=src/"punch/modern/PunchScreen.java";q=p.read_text().replace('import net.minecraft.client.gui.DrawContext;','import net.minecraft.client.util.math.MatrixStack;\nimport net.minecraft.text.LiteralText;').replace('Text.literal("Punch Mods")','new LiteralText("Punch Mods")').replace('render(DrawContext d','render(MatrixStack d').replace('close();return true','onClose();return true').replace('public void close(){','public void onClose(){').replace('shouldPause()','isPauseScreen()');p.write_text(q)
   p=src/"punch/modern/mixin/MenuMixin.java";q=p.read_text().replace('import net.minecraft.client.gui.Element;','import net.minecraft.client.gui.Element;\nimport net.minecraft.text.LiteralText;').replace('b.getX(),b.getY()','b.x,b.y').replace('method_37063','method_25411').replace('Element punch$add(Element button)','ClickableWidget punch$add(ClickableWidget button)').replace('ButtonWidget.builder(Text.literal("Punch Mods"),button->Modern.INSTANCE.open(s)).dimensions(bx,by,bw,20).build()','new ButtonWidget(bx,by,bw,20,new LiteralText("Punch Mods"),button->Modern.INSTANCE.open(s))');p.write_text(q)
   p=src/"punch/modern/mixin/HudMixin.java";q=p.read_text().replace('import net.minecraft.client.gui.DrawContext;','import net.minecraft.client.util.math.MatrixStack;').replace('import net.minecraft.client.render.RenderTickCounter;','').replace('Lnet/minecraft/class_332;','Lnet/minecraft/class_4587;').replace('Lnet/minecraft/class_9779;', 'F',1).replace('RenderTickCounter tick','float tick',1).replace('Lnet/minecraft/class_9779;','').replace(',RenderTickCounter tick,CallbackInfo ci',',CallbackInfo ci').replace('DrawContext d','MatrixStack d').replace('d.getMatrices().','d.');p.write_text(q)
   p=src/"punch/modern/mixin/SocialChatMixin.java";q=p.read_text().replace("TranslatableTextContent","TranslatableText").replace("text.getContent()","text").replace("method_44811(Lnet/minecraft/class_2561;Lnet/minecraft/class_7469;Lnet/minecraft/class_7591;)V","method_1812(Lnet/minecraft/class_2561;)V");p.write_text(q)
  if v=="1.20.1":
   p=src/"punch/modern/Modern.java";p.write_text(p.read_text().replace("effect.getEffectType().value().getName()","effect.getEffectType().getName()"))
   p=src/"punch/modern/mixin/HudMixin.java";p.write_text(p.read_text().replace("import net.minecraft.client.render.RenderTickCounter;","").replace("Lnet/minecraft/class_9779;", "F",1).replace("RenderTickCounter tick","float tick",1).replace("Lnet/minecraft/class_9779;","").replace(",RenderTickCounter tick,CallbackInfo ci",",CallbackInfo ci"))
  cp=os.pathsep.join([str(d/"named.jar"),(d/"classpath.txt").read_text(),str(deps/"fabric-loader.jar"),str(deps/"mixin.jar")]);classes=t/"classes";classes.mkdir()
  files=[*sorted((root/"src").rglob("*.java")),*sorted(src.rglob("*.java"))]
  subprocess.run(["java","-m","jdk.compiler/com.sun.tools.javac.Main","-source",rel,"-target",rel,"-proc:none","-encoding","UTF-8","-classpath",cp,"-d",str(classes),*map(str,files)],check=True)
  named=t/"punch-named.jar"
  with zipfile.ZipFile(named,"w",zipfile.ZIP_DEFLATED) as z:
   for f in classes.rglob("*.class"):z.write(f,f.relative_to(classes).as_posix())
   for f in (root/"assets").rglob("*"):
    if f.is_file():z.write(f,f.relative_to(root).as_posix())
   mix=json.loads((root/"modern/mixins.json").read_text());mix["compatibilityLevel"]="JAVA_"+rel
   z.writestr("punch-core.mixins.json",json.dumps(mix))
   z.writestr("fabric.mod.json",json.dumps({"schemaVersion":1,"id":"punch_hud","version":"0.1.0","name":"Punch Core","description":"Original native Punch Mods + modular HUD","environment":"client","entrypoints":{"client":["punch.modern.Modern"]},"mixins":["punch-core.mixins.json"],"depends":{"fabricloader":">=0.16.0","minecraft":"="+v,"java":">="+rel}}))
  out=root.parent/"bundled"/("punch-core-"+v+".jar")
  subprocess.run(["java","-Xmx768m","-jar",str(deps/"remapper.jar"),str(named),str(out),str(d/"mappings.tiny"),"named","intermediary",str(d/"named.jar"),*(d/"classpath.txt").read_text().split(os.pathsep),"--ignoreConflicts"],check=True)
  print(out,flush=True)
