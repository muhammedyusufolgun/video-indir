package tr.olgun.videoindir;

import java.net.URI;
import java.net.InetAddress;
import java.io.File;
import java.io.FileInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Locale;

/** Conservative checks for the initial URL and the saved file. Not a sandbox or antivirus. */
public final class PublicVideoUrl {
    private PublicVideoUrl(){}
    public static String normalize(String text){
        try{
            String value=text.trim();
            if(value.length()>8192)return null;
            URI u=new URI(value);
            if(!"https".equalsIgnoreCase(u.getScheme())||u.getUserInfo()!=null||
                    (u.getPort()!=-1&&u.getPort()!=443))return null;
            String host=u.getHost();
            if(host==null)return null;
            host=host.toLowerCase(Locale.ROOT);
            if(!host.contains(".")||host.endsWith(".")||host.contains(":")||host.matches("[0-9.]+"))return null;
            for(String suffix:new String[]{".localhost",".local",".internal",".lan",".home",".test",".invalid",".onion",".example"})
                if(host.endsWith(suffix))return null;
            return u.toASCIIString();
        }catch(Exception ex){return null;}
    }
    public static boolean publicAddress(InetAddress address){
        if(address.isAnyLocalAddress()||address.isLoopbackAddress()||address.isLinkLocalAddress()||
                address.isSiteLocalAddress()||address.isMulticastAddress())return false;
        byte[] b=address.getAddress();
        if(b.length==4){
            int x=b[0]&255,y=b[1]&255,z=b[2]&255;
            return !(x==0||x==10||x==127||x==169&&y==254||x==172&&y>=16&&y<=31||
                    x==192&&(y==168||y==0&&(z==0||z==2))||x==100&&y>=64&&y<=127||
                    x==198&&(y==18||y==19||y==51&&z==100)||x==203&&y==0&&z==113||x>=224);
        }
        return b.length==16&&(b[0]&0xe0)==0x20&&!(b[0]==0x20&&b[1]==0x01&&(b[2]&255)==0x0d&&(b[3]&255)==0xb8);
    }
    public static void verifyPublicHost(String url)throws IOException{
        String checked=normalize(url);
        if(checked==null)throw new IOException("Güvenli HTTPS bağlantısı gerekli.");
        String host=URI.create(checked).getHost();
        for(InetAddress address:InetAddress.getAllByName(host))
            if(!publicAddress(address))throw new IOException("Yerel veya özel ağ adreslerinden indirme engellendi.");
    }
    /** Reject text/HTML disguised as MP4. This is a container sniff, not malware scanning. */
    public static boolean hasMp4Header(File f)throws IOException{
        if(!f.isFile()||f.length()<16)return false;
        try(DataInputStream input=new DataInputStream(new FileInputStream(f))){
            long pos=0;
            while(pos+8<=Math.min(f.length(),4096)){
                long size=Integer.toUnsignedLong(input.readInt());
                int type=input.readInt();
                if(size<8||size>f.length()-pos)return false;
                if(type==0x66747970)return size>=16;
                long skip=size-8;
                if(pos+size>4096||input.skip(skip)!=skip)return false;
                pos+=size;
            }
        }
        return false;
    }
}
