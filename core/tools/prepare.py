import pathlib,json,hashlib,urllib.request,zipfile,concurrent.futures,sys,subprocess,os
root=pathlib.Path(sys.argv[1]).resolve()
root.mkdir(parents=True,exist_ok=True)
def get(url,path,sha1=None):
 path=pathlib.Path(path)
 if path.exists() and (not sha1 or hashlib.sha1(path.read_bytes()).hexdigest()==sha1):return path
 path.parent.mkdir(parents=True,exist_ok=True)
 for i in range(3):
  try:
   with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'PunchCoreBuild/0.1'}),timeout=45) as r:b=r.read()
   if sha1 and hashlib.sha1(b).hexdigest()!=sha1:raise ValueError('hash mismatch '+str(path))
   tmp=path.with_suffix(path.suffix+'.'+str(os.getpid())+'.tmp');tmp.write_bytes(b);tmp.replace(path);return path
  except Exception as e:
   if i==2:raise
def load(url):return json.load(urllib.request.urlopen(url,timeout=30))
def srg_to_tiny(src,jar,dest):
 # Extract field descriptors from official jar using the class file constant pool.
 import struct
 def fields(data):
  p=8;count=int.from_bytes(data[p:p+2],'big');p+=2;cp={};i=1
  while i<count:
   t=data[p];p+=1
   if t==1:
    n=int.from_bytes(data[p:p+2],'big');p+=2;cp[i]=data[p:p+n].decode('utf-8','replace');p+=n
   elif t in (3,4,9,10,11,12,17,18):p+=4
   elif t in (5,6):p+=8;i+=1
   elif t in (7,8,16,19,20):p+=2
   elif t==15:p+=3
   else:raise ValueError(t)
   i+=1
  p+=6;n=int.from_bytes(data[p:p+2],'big');p+=2+2*n
  n=int.from_bytes(data[p:p+2],'big');p+=2;result={}
  for _ in range(n):
   a,name,desc,attrs=struct.unpack_from('>HHHH',data,p);p+=8;result[cp[name]]=cp[desc]
   for j in range(attrs):size=int.from_bytes(data[p+2:p+6],'big');p+=6+size
  return result
 classes={};members={}
 for line in src.read_text().splitlines():
  parts=line.split()
  if not parts:continue
  if parts[0]=='CL:':classes[parts[1]]=parts[2]
  elif parts[0]=='FD:':
   a,n=parts[1].rsplit('/',1);members.setdefault(a,[]).append(('f',n,parts[2].rsplit('/',1)[1]))
  elif parts[0]=='MD:':
   a,n=parts[1].rsplit('/',1);members.setdefault(a,[]).append(('m',n,parts[3].rsplit('/',1)[1],parts[2]))
 out=['tiny\t2\t0\tofficial\tsrg']
 with zipfile.ZipFile(jar) as z:
  names=set(z.namelist())
  for obf,srg in classes.items():
   if obf+'.class' not in names:continue
   out.append('c\t'+obf+'\t'+srg);fs=fields(z.read(obf+'.class'))
   for item in members.get(obf,[]):
    if item[0]=='f':
     if item[1] in fs:out.append('\tf\t'+fs[item[1]]+'\t'+item[1]+'\t'+item[2])
    else:out.append('\tm\t'+item[3]+'\t'+item[1]+'\t'+item[2])
 dest.write_text('\n'.join(out)+'\n')
def prepare(v):
 d=root/v;d.mkdir(exist_ok=True)
 row=next(x for x in json.loads((root/'versions.json').read_text())['versions'] if x['id']==v)
 meta=json.loads(get(row['url'],d/'version.json',row['sha1']).read_text());jar=get(meta['downloads']['client']['url'],d/'client.jar',meta['downloads']['client']['sha1'])
 jobs=[]
 for lib in meta['libraries']:
  art=lib.get('downloads',{}).get('artifact')
  if art and art.get('url') and not ('natives-' in art['path']):
   jobs.append((art['url'],root/'libs'/art['path'],art['sha1']))
 # Cache paths are shared across versions; deduplicate concurrent writes via unique download filenames
 def dl(a):
  try:return get(*a)
  except Exception as e:print('lib fail',v,a[0],e,flush=True);raise
 with concurrent.futures.ThreadPoolExecutor(max_workers=10) as ex:libs=list(ex.map(dl,dict.fromkeys(jobs)))
 (d/'classpath.txt').write_text(os.pathsep.join(map(str,libs)))
 legacy=v in ('1.8.9','1.12.2')
 if legacy:
  srg=root/('189.srg' if v=='1.8.9' else '112.srg');mapping=d/'mappings.tiny';srg_to_tiny(srg,jar,mapping)
  subprocess.run(['java','-Xmx1G','-jar',str(root/'remapper.jar'),str(jar),str(d/'named.jar'),str(mapping),'official','srg',*map(str,libs),'--ignoreConflicts'],check=True,stdout=subprocess.DEVNULL)
 else:
  ijar=get(f'https://maven.fabricmc.net/net/fabricmc/intermediary/{v}/intermediary-{v}-v2.jar',d/'intermediary.jar')
  with zipfile.ZipFile(ijar) as z:(d/'intermediary.tiny').write_bytes(z.read('mappings/mappings.tiny'))
  ver=load('https://meta.fabricmc.net/v2/versions/yarn/'+v)[0]['version']
  yjar=get(f'https://maven.fabricmc.net/net/fabricmc/yarn/{urllib.parse.quote(ver)}/yarn-{urllib.parse.quote(ver)}-v2.jar',d/'yarn.jar')
  with zipfile.ZipFile(yjar) as z:(d/'mappings.tiny').write_bytes(z.read('mappings/mappings.tiny'))
  subprocess.run(['java','-Xmx1G','-jar',str(root/'remapper.jar'),str(jar),str(d/'inter.jar'),str(d/'intermediary.tiny'),'official','intermediary',*map(str,libs),'--ignoreConflicts'],check=True,stdout=subprocess.DEVNULL)
  subprocess.run(['java','-Xmx1G','-jar',str(root/'remapper.jar'),str(d/'inter.jar'),str(d/'named.jar'),str(d/'mappings.tiny'),'intermediary','named',*map(str,libs),'--ignoreConflicts'],check=True,stdout=subprocess.DEVNULL)
 print('READY',v,flush=True)
if __name__=='__main__':
 dependencies={'remapper.jar': ['https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.10.4/tiny-remapper-0.10.4-fat.jar', 'd78e8e115ba5ac99421ce2d5e84e88b91a5f08b7'], 'fabric-loader.jar': ['https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.16.10/fabric-loader-0.16.10.jar', 'dbd932c2a3641d2c41cf9abfe47e140a5753fa86'], 'mixin.jar': ['https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.15.4+mixin.0.8.7/sponge-mixin-0.15.4+mixin.0.8.7.jar', '6a12aacc794f1078458433116e9ed42c1cc98096'], 'launchwrapper.jar': ['https://libraries.minecraft.net/net/minecraft/launchwrapper/1.12/launchwrapper-1.12.jar', '111e7bea9c968cdb3d06ef4632bf7ff0824d0f36'], 'asm.jar': ['https://libraries.minecraft.net/org/ow2/asm/asm-all/5.0.3/asm-all-5.0.3.jar', '4333508b8dd8ee72aa4e39afa713b3a74579b773'], '189.srg': ['https://raw.githubusercontent.com/BigBroadBean/mappings-extracted/2265da88e93c20411ec70f0b892f4fbc84ebc3c9/1.8.9/joined.srg', '923263e733557ed12384eeb33fe6412b1eb64594'], '112.srg': ['https://raw.githubusercontent.com/BigBroadBean/mappings-extracted/2265da88e93c20411ec70f0b892f4fbc84ebc3c9/1.12.2/joined.srg', 'f98b2a90c5b8c4f108b1d455ca62e522ab1b8cb0']}
 get('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json',root/'versions.json')
 for name,(url,digest) in dependencies.items():get(url,root/name,digest)
 for v in sys.argv[2:]:prepare(v)
