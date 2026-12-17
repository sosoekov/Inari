package app.local.koshelek;
public class VersionTest {
 @org.junit.Test public void verify()throws Exception{
  assert Updates.newer("v1.10","1.5");
  assert Updates.newer("v1.5.1","1.5");
  assert !Updates.newer("v1.5","1.5");
  assert !Updates.newer("v1.4","1.5");
  try{Updates.newer("v1.5/other","1.5");throw new AssertionError();}catch(java.io.IOException ok){}
  System.out.println("OK");
 }
}
