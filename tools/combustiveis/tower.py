from kit import *
S=Skin
def tank2(top=True):
    """parede de tanque de cobre 2 de largura, com as colunas certas da folha do Create"""
    def fn(f,i,j,ni,nj):
        if f in('up','down'): return S('fluid_tank_top_connected',16 if i==0 else 48,0 if j==0 else 32)
        x=16 if i==0 else 48; y=0 if j==0 else 32 if j==nj-1 else 16
        return S('fluid_tank_connected',x,y)
    return fn
CAS=S('girder',0,0)
def build():
    m=Model()
    # pernas de viga
    for x in (1,39):
        for z in (1,39):
            for f in (0,): m.box((x,0,z),(x+8,16,z+8),S('girder_pole_side',4,0),top=S('girder_pole',8,0))
            m.box((x-1,0,z-1),(x+9,2,z+9),S('industrial_iron_block',3,0),top=S('industrial_iron_block',3,3))
    # plataforma de revestimento de latao
    def deck(f,i,j,ni,nj):
        if f in('up','down'):
            X=[(0,0),(1,0),(2,0)][i][0]; return S('brass_casing_connected',DX[(i,j)][0],DX[(i,j)][1])
        return None
    m.tiled((0,16,0),(48,20,48),lambda f,i,j,ni,nj: S('fluid_tank_top_connected',16+16*i,16*j) if f in('up','down') else S('fluid_tank_connected',16+16*i,42))
    # coluna
    m.tiled((8,20,8),(40,52,40),tank2(),skip=('up','down'))
    m.tiled((8,54,8),(40,86,40),tank2(),skip=('up','down'))
    for y in (52,86): 
        m.box((7,y,7),(41,y+2,41),S('fluid_tank_connected',16,48),skip=('up','down'))
        m.tiled((7,y,7),(41,y+2,41),lambda f,i,j,ni,nj:S('brass_block',0,0) if f in('up','down') else None)
    m.tiled((10,88,10),(38,96,38),lambda f,i,j,ni,nj:(S('fluid_tank_top_connected',18+16*i,2+16*j) if f=='up' else None if f=='down' else S('fluid_tank_connected',16+16*i,48)))
    return m
if __name__=='__main__':
    m=build(); preview(allq(m),'t.png')
