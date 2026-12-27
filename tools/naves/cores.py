"""Cores de pintura: 12 tons cada, escolhidos por 5 paradas a mao (luz, claro, base, sombra, fundo). Gera Color.java."""
C={ # id: (pt, en, paradas)
'white':('Branco Osso','Bone White','FFFBF0 E9E7E0 BCBDBF 7C8088 3E424E'),
'black':('Preto Azulado','Raven Black','8E93A6 4A4E60 353849 242636 12131E'),
'gray':('Cinza Tempestade','Storm Gray','D5D8DC 9A9FA8 767B88 4F5363 292B3A'),
'navy':('Azul Noite','Midnight Blue','8FB2E0 3C5C9A 2C4378 1F2C56 111733'),
'blue':('Azul Arara','Macaw Blue','A6E0FF 3C96E0 2A6CC0 214791 14245A'),
'teal':('Turquesa','Teal','BEF5E6 3FB8AC 2B8A8C 21606E 143445'),
'green':('Verde Mata','Forest Green','C9EE9C 5FA04A 41793F 2D5539 1A302C'),
'lime':('Verde Papagaio','Parrot Green','F0FF9E A6D63A 72AC30 467A34 24472F'),
'yellow':('Amarelo Ipe','Ipe Yellow','FFF9C0 FCD43C E09E28 A9682A 5C3528'),
'orange':('Laranja Sinal','Signal Orange','FFE0A0 F08A2E C76521 8E3F20 4F2828'),
'red':('Vermelho Uirapuru','Musician Wren Red','FFC09C E2462E B52C30 7C2034 401A2C'),
'wine':('Vinho','Wine','E79AA0 963248 6E2540 4A1C38 2A122A'),
'pink':('Rosa Ipe','Ipe Pink','FFE0EC F08AB4 CC5C94 8F3F7A 4C2650'),
'purple':('Roxo Acai','Acai Purple','D9B6F2 7E50B4 5B3A90 40296C 241943'),
'brown':('Marrom Jatoba','Jatoba Brown','E6BC90 A06A42 7A4A34 55322C 301D22'),
'gold':('Ouro Velho','Old Gold','FFF0A8 E8B23C BC7E2C 80502A 472C26'),
'copper':('Cobre','Copper','FFD4B0 D07E52 A35A42 6E3A38 3B222A'),
'sand':('Areia de Marte','Mars Sand','FFE6C2 D9A070 B47450 80503F 482E30'),
}
L={'cyan':'FFFFFF D8FFFF A6F4FA 6FE3F0 43BFDA 2A8FB0 1F6585','amber':'FFFFF0 FFF0B0 FFD868 FFB636 F08A20 B85A1C 7A3820','red':'FFF4EC FFC4B0 FF8A74 FF4C40 D82A38 981E34 5E162C',
'green':'FAFFEC D4FFB0 9CF47C 58DA5C 30B058 227C50 185440','violet':'FFF6FF EBCBFF CE98FF A766F4 7F44D0 5A309C 3A2168','pink':'FFF8FC FFD2EA FF9ED0 FA66B0 D03C90 962C72 5C1E50','white':'FFFFFF FFFFFF F6F8FF DCE4F4 B0BCD4 7C88A6 545C7A'}
import sys
def h(s): return [tuple(int(c[i:i+2],16) for i in (0,2,4)) for c in s.split()]
pos=[0,2,5,8,11]
def ramp(s):
    k=h(s); o=[]
    for i in range(12):
        j=max(q for q in range(5) if pos[q]<=i); j=min(j,3); t=(i-pos[j])/(pos[j+1]-pos[j]); o.append(tuple(round(a+(b-a)*t) for a,b in zip(k[j],k[j+1])))
    o[1]=tuple(round(a+(b-a)*.3) for a,b in zip(k[1],k[0])); return o
def hexs(r): return ', '.join('0x%02X%02X%02X'%c for c in r)
j='''package dev.spacecraft.hangar;

import java.util.Locale;

/** Tintas de casco. 12 tons, do mais claro ao mais escuro; o tom 2 e a cor cheia. Gerado por ferramentas/cores.py. */
public enum Color {
'''+',\n'.join('    %s(%s)'%(k.upper(),hexs(ramp(v[2]))) for k,v in C.items())+''';

    /** Rampa para o casco, e a mesma cor deslocada para faixa e detalhe, cuja cor cheia fica no tom 3. */
    public final int[] hull, trim = new int[10];
    Color(int... r) { hull = r; for (int i = 0; i < 10; i++) trim[i] = r[Math.max(0, i - 1)]; }
    public String id() { return name().toLowerCase(Locale.ROOT); }

    /** Cor das luzes, do vidro da ponte e da chama no vacuo. */
    public enum Light {
'''+',\n'.join('        %s(%s)'%(k.upper(),hexs(h(v))) for k,v in L.items())+''';
        public final int[] ramp;
        Light(int... r) { ramp = r; }
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }
}
'''
open('/home/user/ship/out/java/dev/spacecraft/hangar/Color.java','w').write(j)
