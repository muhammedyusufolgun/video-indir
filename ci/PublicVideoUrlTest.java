package tr.olgun.videoindir;
import java.net.InetAddress;
import java.nio.file.Files;
import java.io.File;
import java.io.DataOutputStream;
import java.io.FileOutputStream;
public final class PublicVideoUrlTest {
    public static void main(String[] args)throws Exception{
        require(PublicVideoUrl.normalize("https://www.gzt.com/video")==null?false:true,"public HTTPS");
        require(PublicVideoUrl.normalize("https://upload.wikimedia.org/wikipedia/commons/a/a7/V8.webm")!=null,"CC0 example");
        for(String bad:new String[]{"http://example.org/x","file:///tmp/video.mp4","https://user:pass@example.org","https://127.0.0.1/x","https://[::1]/x","https://localhost/x","https://foo.local/x","https://example.org:1234/x","https://abc.internal/x"})
            require(PublicVideoUrl.normalize(bad)==null,bad);
        for(String ip:new String[]{"127.0.0.1","10.0.0.1","172.16.0.1","192.168.0.1","169.254.1.1","100.64.0.1","::1","fc00::1","fe80::1","192.0.2.1","2001:db8::1"})
            require(!PublicVideoUrl.publicAddress(InetAddress.getByName(ip)),ip);
        require(PublicVideoUrl.publicAddress(InetAddress.getByName("8.8.8.8")),"public IPv4");
        require(PublicVideoUrl.publicAddress(InetAddress.getByName("2606:4700:4700::1111")),"public IPv6");
        File f=File.createTempFile("video-check",".mp4");
        try{
            Files.writeString(f.toPath(),"<html>not video</html>");
            require(!PublicVideoUrl.hasMp4Header(f),"reject HTML");
            try(DataOutputStream o=new DataOutputStream(new FileOutputStream(f))){
                o.writeInt(16);o.writeInt(0x66747970);o.writeLong(0);
            }
            require(PublicVideoUrl.hasMp4Header(f),"recognize ftyp");
        }finally{f.delete();}
        System.out.println("PASS URL, address and MP4 header checks");
    }
    private static void require(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
}
