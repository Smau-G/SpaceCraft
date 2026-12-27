#!/usr/bin/env python3
# git merge driver: junta json de objeto chave a chave (base, nosso, deles)
import json,sys
b,o,t=[json.load(open(p)) if open(p).read().strip() else {} for p in sys.argv[1:4]]
def m(b,o,t):
    r={}
    for k in list(o)+[k for k in t if k not in o]:
        ib,io,it=k in b,k in o,k in t
        if io and it:
            if o[k]==t[k]: r[k]=o[k]
            elif isinstance(o[k],dict) and isinstance(t[k],dict): r[k]=m(b.get(k) if isinstance(b.get(k),dict) else {},o[k],t[k])
            elif ib and b[k]==t[k]: r[k]=o[k]
            elif isinstance(o[k],list) and isinstance(t[k],list) and not(ib and b[k]==o[k]):
                r[k]=o[k]+[x for x in t[k] if x not in o[k]]
            else: r[k]=t[k]
        elif io:
            if not(ib and b[k]==o[k]): r[k]=o[k]
        elif not(ib and b[k]==t[k]): r[k]=t[k]
    return r
json.dump(m(b,o,t),open(sys.argv[2],'w'),ensure_ascii=False,indent=1); open(sys.argv[2],'a').write('\n')
