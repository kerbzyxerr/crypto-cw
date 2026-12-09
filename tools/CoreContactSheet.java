import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Five families by five backdrops, using the JDK already present in CI. */
class CoreContactSheet {
    public static void main(String[] args) throws Exception {
        Path dir=Path.of(args[0]);String[] widgets={"clock","music","calendar","screen","focus"};
        String[] backgrounds={"dark","light","color","checker","alpha"};
        int tile=180,gap=6,height=0;
        BufferedImage[][] images=new BufferedImage[5][5];
        for(int row=0;row<5;row++)for(int col=0;col<5;col++){
            images[row][col]=ImageIO.read(dir.resolve(widgets[row]+"-"+backgrounds[col]+".png").toFile());
            height=Math.max(height,(int)Math.ceil(images[row][col].getHeight()*tile/(double)images[row][col].getWidth()));
        }
        BufferedImage sheet=new BufferedImage(5*(tile+gap)+gap,5*(height+gap)+gap,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=sheet.createGraphics();g.setColor(new Color(0xff303030,true));g.fillRect(0,0,sheet.getWidth(),sheet.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for(int row=0;row<5;row++)for(int col=0;col<5;col++){
            BufferedImage image=images[row][col];int scaled=(int)Math.ceil(image.getHeight()*tile/(double)image.getWidth());
            g.drawImage(image,gap+col*(tile+gap),gap+row*(height+gap),tile,scaled,null);
        }
        g.dispose();ImageIO.write(sheet,"png",dir.resolve("core-contact-sheet.png").toFile());
    }
}
