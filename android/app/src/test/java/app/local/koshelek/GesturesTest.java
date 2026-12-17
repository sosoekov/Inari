package app.local.koshelek;
public class GesturesTest {
 @org.junit.Test public void verify(){
  for(int i=0;i<5;i++){
   assert Navigation.axis(21,22,8)==1;
   assert Navigation.axis(30,21,8)==1;
   assert Navigation.axis(6,10,8)==0;
   assert Navigation.axis(10,30,8)==-1;
   assert Navigation.release(i,-120,400,0,14)==Math.min(i+1,4);
   assert Navigation.release(i,120,400,0,14)==Math.max(i-1,0);
   assert Navigation.release(i,-40,400,-650,14)==Math.min(i+1,4);
   assert Navigation.release(i,-40,400,0,14)==i;
   assert Navigation.release(i,180,400,-750,14)==i;
   assert Navigation.position(i,80,400)==(i==0?0:80);
   assert Navigation.position(i,-80,400)==(i==4?0:-80);
  }
  assert Navigation.offset(42,64,0)==1;
  assert Navigation.offset(-42,64,0)==-1;
  assert Navigation.offset(5,64,0)==0;
  assert Navigation.offset(10,64,500)==1;
  assert Navigation.offset(-10,64,-500)==-1;
  System.out.println("OK");
 }
}
