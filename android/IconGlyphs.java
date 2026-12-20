package games.mcutycoon.studio;

/** Original lightweight, normalized monoline symbols; no bitmap icon packs. */
final class IconGlyphs {
  private final ScreenCanvas c;
  private final float x,y,k;
  private static final int COLOR = 0xf7fcffff;
  private IconGlyphs(ScreenCanvas c,float x,float y,float size) {
    this.c=c; this.x=x; this.y=y; k=size/24f;
  }
  static void draw(ScreenCanvas c,String key,float x,float y,float size) {
    new IconGlyphs(c,x,y,size).paint(key);
  }
  private void path(float... xy) {
    for(int i=2;i<xy.length;i+=2)
      c.line(x+xy[i-2]*k,y+xy[i-1]*k,x+xy[i]*k,y+xy[i+1]*k,Math.max(.9f,1.45f*k),COLOR);
  }
  private void outline(float x0,float y0,float w,float h,float r) {
    c.stroke(x+x0*k,y+y0*k,w*k,h*k,r*k,Math.max(.9f,1.45f*k),COLOR);
  }
  private void fill(float x0,float y0,float w,float h) {
    c.round(x+x0*k,y+y0*k,w*k,h*k,1.1f*k,COLOR);
  }
  private void paint(String key) {
    switch(key) {
      case "home":
        path(2,11,12,3,22,11); path(5,9,5,21,19,21,19,9); path(10,21,10,14,14,14,14,21); break;
      case "design":
        outline(5,5,14,14,2); outline(9,9,6,6,1);
        for(int p=7;p<=17;p+=5) {path(p,2,p,5);path(p,19,p,22);path(2,p,5,p);path(19,p,22,p);} break;
      case "factory":
        path(3,21,3,11,8,14,8,8,14,12,14,5,19,5,21,21,3,21);
        path(7,17,10,17); path(13,17,17,17); break;
      case "research":
        path(9,3,15,3); path(10,3,10,10,5,18,5,21,19,21,19,18,14,10,14,3);
        path(7,16,17,16); fill(11,12,2,2); break;
      case "lab":
        outline(3,5,18,14,2); path(5,13,8,13,10,9,13,15,15,12,19,12); path(9,21,15,21); break;
      case "market":
        path(3,4,3,21,22,21);path(6,16,11,12,15,14,21,7);path(17,7,21,7,21,11);break;
      case "shop":
        path(3,7,6,3,18,3,21,7,21,20,3,20,3,7,21,7);path(8,12,8,10,16,10,16,12);break;
      case "forum":
        path(3,4,21,4,21,17,11,17,6,21,6,17,3,17,3,4);
        path(7,9,17,9);path(7,13,15,13);break;
      case "company":
        outline(8,3,8,8,4);path(3,21,4,16,8,13,16,13,20,16,21,21,3,21);break;
      case "cash": case "price":
        path(12,2,12,22);path(17,6,8,6,6,8,6,11,8,12,16,12,18,14,18,17,16,19,6,19);break;
      case "star":
        path(12,2,15,8,22,9,17,14,18,21,12,17,6,21,7,14,2,9,9,8,12,2);break;
      case "date":
        outline(3,5,18,16,2);path(3,10,21,10);path(8,3,8,7);path(16,3,16,7);break;
      case "menu":
        path(4,6,20,6);path(4,12,20,12);path(4,18,20,18);break;
      case "pause":
        fill(7,4,3,16);fill(14,4,3,16);break;
      case "back":
        path(20,12,4,12,10,6);path(4,12,10,18);break;
      case "bolt":
        path(13,2,4,13,11,13,10,22,20,10,13,10,13,2);break;
      case "mountain":
        path(2,19,9,6,13,13,16,9,22,19,2,19);break;
      case "orbit":
        outline(4,4,16,16,8);path(4,17,8,13,16,8,21,7);fill(11,11,2,2);break;
      case "wave":
        path(2,13,5,7,8,7,11,18,14,18,17,7,19,7,22,13);break;
      default: outline(4,4,16,16,4);path(8,12,16,12);path(12,8,12,16);
    }
  }
}
