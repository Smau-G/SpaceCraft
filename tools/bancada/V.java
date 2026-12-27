import dev.spacecraft.core.*; import org.joml.*;
public class V { public static void main(String[] a){ for (String id:new String[]{"trappist_1","alpha_centauri","kepler_452"}){ StarSystem s=Universe.system(id); System.out.println(id+" star "+s.star().id+" "+s.star().pos+" r "+s.star().radius+" c "+s.center);
 for(Body b:s.bodies) System.out.println("  "+b.id+" "+b.kind+" "+b.pos+" r "+b.radius+" land "+b.landable()+" dist "+b.pos.distance(s.star().pos)); }}}
