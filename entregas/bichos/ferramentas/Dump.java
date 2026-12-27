import dev.spacecraft.universe.*; import dev.spacecraft.creature.gen.*; import java.nio.file.*; import java.util.*;
public class Dump { public static void main(String[] a) throws Exception {
 Catalog c=new Catalog(n->{try{return Files.readString(Path.of("/mnt/project-files/universo/gerador/"+n));}catch(Exception e){throw new RuntimeException(e);}});
 UniverseGenerator g=new UniverseGenerator(Long.parseLong(a[0]),c); int left=Integer.parseInt(a[1]);
 for(int x=2;left>0;x++) for(int i=0;i<g.systemCount(x,0,3)&&left>0;i++) for(Model.Planet p:g.system(x,0,3,i).planets()) { var l=GenMaker.of(p); if(l.isEmpty()||left--<=0) continue;
  System.err.println(p.name()+" tema "+p.surface().theme().id()+" g "+p.gravity()+" bichos "+l.size()+" "+l.stream().map(GenKind::name).toList());
  for(GenKind k:l) System.out.printf(Locale.ROOT,"%s %s %s %s %s %.2f %.2f %.2f %06X %06X %06X %06X 35 %s %s%n",k.shape(),k.head(),k.back(),k.skin(),k.pattern(),k.width(),k.height(),k.gravity(),k.colors().main(),k.colors().second(),k.colors().horn(),k.colors().glow(),p.surface().theme().id(),k.body()); } } }
