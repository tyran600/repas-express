package fr.repas.express;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import java.util.*;
/* Lecture d'un code dans une image de la caméra (luminance seule). Sans dépendance Android : testable sur PC. */
public class Code {
  final MultiFormatReader reader=new MultiFormatReader(); byte[] rot;
  Code(boolean qr){ Map<DecodeHintType,Object> h=new EnumMap<DecodeHintType,Object>(DecodeHintType.class); h.put(DecodeHintType.TRY_HARDER,Boolean.TRUE);
    h.put(DecodeHintType.POSSIBLE_FORMATS,qr?EnumSet.of(BarcodeFormat.QR_CODE):EnumSet.of(BarcodeFormat.EAN_13,BarcodeFormat.EAN_8,BarcodeFormat.UPC_A,BarcodeFormat.UPC_E)); reader.setHints(h); }
  String one(byte[] y,int w,int h){ try{ return reader.decodeWithState(new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(y,w,h,0,0,w,h,false)))).getText(); }catch(ReaderException e){ return null; } finally { reader.reset(); } }
  /* L'image arrive couchée quand le téléphone est droit : on essaie dans les deux sens. */
  String read(byte[] y,int w,int h){
    if(rot==null||rot.length!=w*h) rot=new byte[w*h];
    for(int j=0;j<h;j++) for(int i=0;i<w;i++) rot[i*h+(h-1-j)]=y[j*w+i];
    String t=one(rot,h,w); return t!=null?t:one(y,w,h); }
}
