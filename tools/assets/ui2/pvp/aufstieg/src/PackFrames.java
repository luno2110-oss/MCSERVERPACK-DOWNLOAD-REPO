import javax.imageio.ImageIO;
import java.nio.file.*;
public class PackFrames {
  public static void main(String[] args) throws Exception {
    Path dir=Files.createDirectories(Path.of(args[1]));
    int count=0;
    try(var files=Files.newDirectoryStream(Path.of(args[0]),"plate_*.png")){
      for(Path file:files){
        var im=ImageIO.read(file.toFile());
        String name=file.getFileName().toString().substring(6);
        String[] parts=name.replace(".png","").split("_");
        int tier=Integer.parseInt(parts[0]), tick=Integer.parseInt(parts[1]);
        if(im.getHeight()!=256||im.getWidth()!=256)throw new IllegalArgumentException();
        int[] header={0x01ff0000|(tick<<8)|(239+tier),0x0180ff00,0x01030000,0x01ffffff,0x01ffffff};
        im.setRGB(0,0,5,1,header,0,5);
        var target=dir.resolve(name).toFile();
        ImageIO.write(im,"png",target);
        var verify=ImageIO.read(target);
        for(int i=0;i<5;i++)if(verify.getRGB(i,0)!=header[i])throw new AssertionError();
        count++;
      }
    }
    System.out.println(count+" plates saved and verified");
  }
}
