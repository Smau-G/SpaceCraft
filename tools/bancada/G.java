package dev.spacecraft.core;
import dev.spacecraft.core.terrain.*;
import java.util.*;
public class G { public static void main(String[] a){
 long t0=System.nanoTime(); Universe.generate(1234,List.of()); var near=Generated.near(new double[3],3,400);
 System.out.println(near.size()+" sistemas "+(System.nanoTime()-t0)/1e6+" ms");
 Map<String,String> seen=new TreeMap<>(); List<String> ids=new ArrayList<>();
 for(var s:near)for(var p:s.landable())if(seen.putIfAbsent(p.surface().theme().id(),p.id())==null&&!ids.contains(s.id()))ids.add(s.id());
 Universe.generate(1234,ids);
 for(var e:seen.entrySet()){ Body b=Universe.body(e.getValue()); long t=System.nanoTime(); Terrain r=(Terrain)Surface.of(b); double init=(System.nanoTime()-t)/1e6;
  long n=0; int[] max={0}; int lo=999,hi=-999; t=System.nanoTime();
  for(int k=0;k<60;k++){ int x=(k%8)*16+320,z=(k/8)*16-64; var c=r.chunk(x,z); for(var q:c){lo=Math.min(lo,q.top);hi=Math.max(hi,q.top);for(int y=-64;y<=q.top;y++)if(r.block(q,y)>=0)n++;}
   int fx=x,fz=z; r.features(new Sink(){public int x0(){return fx;}public int z0(){return fz;}public int size(){return 16;}public void set(int X,int Y,int Z,int B){if(X<fx||X>fx+15||Z<fz||Z>fz+15)return;max[0]++;}public boolean empty(int X,int Y,int Z){return true;}});}
  System.out.printf("%-24s base %d top %d..%d mar %d init %.0fms chunk %.2fms pecas %d%n",e.getKey(),b.baseY(),lo,hi,r.seaBlock()<0?-99:r.sea(),init,(System.nanoTime()-t)/60e6,max[0]/60); } } }
