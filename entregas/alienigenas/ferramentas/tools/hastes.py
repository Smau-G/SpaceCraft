"""hastes.py : harpoon and arrow in flight. They point to -z, turning about y=0 of the bolt."""
import drenn_all as d, sarn_all as a
m=d.new('drenn_harpoon',64,32); m.bone('body',(0,24,0)); d.hide(m.cube('body',(-.5,-.5,-4),(1,1,16)),2,1); d.bone_(m.cube('body',(-1.5,-.5,-7),(3,1,3)),4,2); d.bone_(m.cube('body',(-.5,-.5,-10),(1,1,3)),4,3); m.build()
m=a.new('sarn_arrow',32,32); m.bone('body',(0,24,0)); a.cloth(m.cube('body',(-.5,-.5,-5),(1,1,11)),2,1); m.cube('body',(-.5,-.5,-8),(1,1,3)).fill('uv',1,1); m.cube('body',(-1.5,-.5,4),(3,1,2)).fill(a.MIR,3,1); m.cube('body',(-.5,-1.5,4),(1,3,2)).fill(a.MIR,2,1); m.build()
