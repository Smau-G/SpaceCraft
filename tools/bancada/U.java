import dev.spacecraft.core.*; import java.util.*;
public class U { public static void main(String[] a){
 Universe.generate(5L, List.of());
 System.out.println("lugares " + Universe.GENERATED_ROOM);
 for (double d : new double[]{0,1e4,1e6,1e8}) { var l=Generated.near(new double[]{d,0,-d},1,99); System.out.println(d+" -> "+l.size()+" sistemas, 1o "+l.get(0).id()+" "+l.get(0).name()+" mundos "+l.stream().mapToInt(s->s.landable().size()).sum()); }
 List<String> ids=new ArrayList<>(); for(int i=0;i<Universe.GENERATED_ROOM;i++) ids.add("gen/"+(100+i)+"_7_7/0");
 long t=System.nanoTime(); Universe.generate(5L, ids); System.out.println("abrir cheio "+(System.nanoTime()-t)/1000000+" ms");
 var s=Universe.system(ids.get(6000)); System.out.println(s.id+" lugar "+s.index+" centro "+s.center+" igual "+(Universe.systemAt(s.center.x,s.center.z)==s)); 
 for (Body b:s.bodies) if(b.landable()) { System.out.println(b.id+" "+(Universe.body(b.id)==b)+" chao "+(Universe.surfaceAt(b.originX(),b.originZ())==b)+" x "+b.originX()+" z "+b.originZ()); }
}}
