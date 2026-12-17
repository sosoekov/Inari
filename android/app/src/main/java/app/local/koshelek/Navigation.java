package app.local.koshelek;
class Navigation {
 static int axis(float x,float y,float slop){
  float a=Math.abs(x),b=Math.abs(y);
  if(a>=slop&&a>=.85f*b)return 1;
  if(b>slop*1.6f&&b>a*1.45f)return -1;
  if(b>slop*3)return -1;
  return 0;
 }
 static float position(int tab,float dx,int width){
  if(tab==0&&dx>0||tab==4&&dx<0)return 0;
  return Math.max(-width,Math.min(width,dx));
 }
 static int release(int tab,float x,int width,float velocity,int minimum){
  if(Math.abs(x)<minimum)return tab;
  float along=Math.signum(x)*velocity;
  if(along< -500||Math.abs(x)<width*.24f&&along<420)return tab;
  return Math.max(0,Math.min(4,tab+(x<0?1:-1)));
 }
 static int offset(int x,int step,int velocity){
  int delta=Math.round((float)x/step);
  if(Math.abs(velocity)>step*5)delta+=Integer.signum(velocity);
  return Math.max(-12,Math.min(12,delta));
 }
}
