import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Makes compact review sheets with the JDK already installed by CI. */
class ClockContactSheet {
    public static void main(String[] args) throws Exception {
        Path directory = Path.of(args[0]);
        String mode = args[1];
        int tileWidth = 300, gap = 8, columns = 4, rows = 3;
        BufferedImage[] tiles = new BufferedImage[12];
        int tileHeight = 0;
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = ImageIO.read(directory.resolve(mode + "-" + i + ".png").toFile());
            if (tiles[i] == null) throw new IllegalStateException("Missing gallery " + i);
            tileHeight = Math.max(tileHeight, (int) Math.ceil(tiles[i].getHeight() * tileWidth / (double) tiles[i].getWidth()));
        }
        BufferedImage sheet = new BufferedImage(columns * (tileWidth + gap) + gap,
            rows * (tileHeight + gap) + gap, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(0x151517));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for (int i = 0; i < tiles.length; i++) {
            BufferedImage tile = tiles[i];
            int height = (int) Math.ceil(tile.getHeight() * tileWidth / (double) tile.getWidth());
            int x = gap + i % columns * (tileWidth + gap);
            int y = gap + i / columns * (tileHeight + gap);
            g.drawImage(tile, x, y, tileWidth, height, null);
        }
        g.dispose();
        File output = directory.resolve(mode + "-contact-sheet.png").toFile();
        if (!ImageIO.write(sheet, "png", output)) throw new IllegalStateException("PNG writer unavailable");
        System.out.println("Created " + output + " (" + sheet.getWidth() + "×" + sheet.getHeight() + ")");
    }
}
