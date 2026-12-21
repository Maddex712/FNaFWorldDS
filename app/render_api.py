"""Generate compile-only Fusion declarations and delegate the unchanged GL calls."""
from pathlib import Path
import re

def typename(d):
    if d.startswith('['):return typename(d[1:])+'[]'
    if d.startswith('L'):return d[1:-1].replace('/','.').replace('$','.')
    return {'I':'int','Z':'boolean','V':'void','F':'float'}[d]

def renderer_stubs(t):
    methods=[]
    proxy=[]
    for line in Path(__file__).with_name('renderer.api').read_text().splitlines():
        name,sig=line.split()
        args,ret=sig[1:].split(')')
        result=typename(ret)
        params=re.findall(r'\[?(?:L[^;]+;|[IZF])',args)
        signature=', '.join(typename(p)+' p'+str(i) for i,p in enumerate(params))
        head=f'public {result} {name}({signature})'
        methods.append('    '+head.replace('public ','public abstract ')+';')
        call=', '.join('p'+str(i) for i in range(len(params)))
        prefix='' if result=='void' else 'return '
        proxy.append(f'    {head}{{ {prefix}base.{name}({call}); }}')
    stub=t/'GLRenderer.java'
    stub.write_text('package OpenGL; public abstract class GLRenderer { public static GLRenderer inst; public void pushClip(int x,int y,int w,int h){} public void popClip(){}\n'+'\n'.join(methods)+'\n}')
    (t/'ForwardRenderer.java').write_text('''package OpenGL;
abstract class ForwardRenderer extends GLRenderer {
    final GLRenderer base;
    ForwardRenderer(GLRenderer base){this.base=base;}
'''+'\n'.join(proxy)+'\n}')
    return [stub]
