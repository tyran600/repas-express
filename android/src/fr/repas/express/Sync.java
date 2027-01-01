package fr.repas.express;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
/* Synchro avec le PC sur le réseau local. Message : 4 octets de longueur, puis 12 octets d'IV et le texte chiffré (AES-GCM).
   La clé vient du code QR affiché par le PC et ne passe jamais sur le réseau. Aucune dépendance Android : testable sur PC. */
public class Sync {
  static final int MAX=8000000;
  public final byte[] key; public final int port; public List<String> ips=new ArrayList<String>();
  Sync(byte[] k,int p){ key=k; port=p; }
  /* REPAS1|clé en hexadécimal|port|ip,ip */
  public static Sync parse(String t){
    try{ String[] a=t.split("\\|"); if(a.length!=4||!a[0].equals("REPAS1")||!a[1].matches("[0-9a-f]{32}")) return null;
      byte[] k=new byte[16]; for(int i=0;i<16;i++) k[i]=(byte)Integer.parseInt(a[1].substring(2*i,2*i+2),16);
      int p=Integer.parseInt(a[2]); if(p<1024||p>65535) return null; Sync s=new Sync(k,p);
      for(String x:a[3].split(",")) if(x.matches("\\d{1,3}(\\.\\d{1,3}){3}")) s.ips.add(x); return s;
    }catch(Exception e){ return null; } }
  public String text(){ StringBuilder h=new StringBuilder(); for(byte b:key) h.append(Integer.toHexString((b&255)|256).substring(1)); StringBuilder i=new StringBuilder(); for(String x:ips) i.append(i.length()>0?",":"").append(x); return "REPAS1|"+h+"|"+port+"|"+i; }
  String id() throws Exception { StringBuilder h=new StringBuilder(); byte[] d=MessageDigest.getInstance("SHA-256").digest(key); for(int i=0;i<8;i++) h.append(Integer.toHexString((d[i]&255)|256).substring(1)); return h.toString(); }
  byte[] seal(byte[] m) throws Exception { byte[] iv=new byte[12]; new SecureRandom().nextBytes(iv); Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv)); byte[] e=c.doFinal(m), o=new byte[12+e.length]; System.arraycopy(iv,0,o,0,12); System.arraycopy(e,0,o,12,e.length); return o; }
  byte[] open(byte[] m) throws Exception { Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,m,0,12)); return c.doFinal(m,12,m.length-12); }
  String ask(String ip,String msg) throws Exception {
    Socket s=new Socket(); try{ s.connect(new InetSocketAddress(ip,port),1500); s.setSoTimeout(12000);
      DataOutputStream o=new DataOutputStream(new BufferedOutputStream(s.getOutputStream())); byte[] m=seal(msg.getBytes("UTF-8")); o.writeInt(m.length); o.write(m); o.flush();
      DataInputStream i=new DataInputStream(s.getInputStream()); int n=i.readInt(); if(n<28||n>MAX) throw new IOException(); byte[] r=new byte[n]; i.readFully(r); return new String(open(r),"UTF-8");
    } finally { s.close(); } }
  /* Le PC a changé d'adresse : on le cherche sur le Wi-Fi. */
  String find(){ DatagramSocket d=null;
    try{ d=new DatagramSocket(); d.setBroadcast(true); d.setSoTimeout(1500); byte[] q=("REPAS?"+id()).getBytes("UTF-8"), want=("REPAS!"+id()).getBytes("UTF-8");
      Set<InetAddress> to=new LinkedHashSet<InetAddress>(); to.add(InetAddress.getByName("255.255.255.255"));
      for(Enumeration<NetworkInterface> e=NetworkInterface.getNetworkInterfaces();e.hasMoreElements();) for(InterfaceAddress a:e.nextElement().getInterfaceAddresses()) if(a!=null&&a.getBroadcast()!=null) to.add(a.getBroadcast());
      for(InetAddress a:to) try{ d.send(new DatagramPacket(q,q.length,a,port)); }catch(IOException x){}
      for(int i=0;i<5;i++){ DatagramPacket p=new DatagramPacket(new byte[64],64); d.receive(p); if(Arrays.equals(Arrays.copyOf(p.getData(),p.getLength()),want)) return p.getAddress().getHostAddress(); }
    }catch(Exception e){} finally { if(d!=null) d.close(); } return null; }
  /* Renvoie la réponse, ou null. L'adresse qui marche passe en tête de liste. */
  public synchronized String call(String msg){
    for(String ip:new ArrayList<String>(ips)) try{ String r=ask(ip,msg); ips.remove(ip); ips.add(0,ip); return r; }catch(Exception e){}
    String ip=find(); if(ip==null) return null;
    try{ String r=ask(ip,msg); ips.remove(ip); ips.add(0,ip); while(ips.size()>4) ips.remove(4); return r; }catch(Exception e){ return null; } }
}
