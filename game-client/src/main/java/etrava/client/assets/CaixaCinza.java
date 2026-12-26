package etrava.client.assets;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import etrava.sim.content.PropDef;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * O volume cinza de um prop sem arte (D-234): pegada e altura do {@code PropDef}, na projeção do jogo, com
 * andares marcados e, nas construções, a porta no meio da face sul. Serve para julgar o tamanho de um mapa
 * antes de haver arte. 1 m = 32 x 16 px no chão e 28 px de altura (metade da {@code IsoProjection}, escala 2).
 */
final class CaixaCinza {
    private static final double X = 32, Y = 16, Z = 28;

    private CaixaCinza() {}

    static Texture textura(PropDef def) {
        BufferedImage img = desenhar(def.id(), def.width(), def.depth(), Math.max(0.2, def.height()),
                "construcao".equals(def.category()));
        Pixmap px = new Pixmap(img.getWidth(), img.getHeight(), Pixmap.Format.RGBA8888);
        px.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < img.getHeight(); y++)
            for (int x = 0; x < img.getWidth(); x++) px.drawPixel(x, y, Integer.rotateLeft(img.getRGB(x, y), 8));
        Texture t = new Texture(px);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        px.dispose();
        return t;
    }

    static BufferedImage desenhar(String id, double w, double d, double h, boolean construcao) {
        int larg = (int) Math.ceil((w + d) * X), alt = (int) Math.ceil((w + d) * Y + h * Z);
        BufferedImage img = new BufferedImage(larg, alt, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        face(g, d, h, new Color(0xB4B2AC), 0, 0, h, w, 0, h, w, d, h, 0, d, h);          // o teto
        face(g, d, h, new Color(0x8E8C87), 0, d, 0, w, d, 0, w, d, h, 0, d, h);          // sul, a da porta
        face(g, d, h, new Color(0x6E6C69), w, d, 0, w, 0, 0, w, 0, h, w, d, h);          // leste
        g.setColor(new Color(0x4C4A48));
        if (construcao) {
            for (double z = 3; z < h - 0.5; z += 3) {                                    // um risco por andar
                linha(g, d, h, 0, d, z, w, d, z);
                linha(g, d, h, w, d, z, w, 0, z);
            }
            face(g, d, h, new Color(0x3A3836), w / 2 - 0.6, d, 0, w / 2 + 0.6, d, 0, w / 2 + 0.6, d, 2.2, w / 2 - 0.6, d, 2.2);
        }
        nome(g, id.substring(id.indexOf('_') + 1).replace('_', ' '), w, d, h, construcao);
        g.dispose();
        return img;
    }

    private static double px(double d, double x, double y) { return (x - y + d) * X; }
    private static double py(double h, double x, double y, double z) { return (x + y) * Y + (h - z) * Z; }

    /** Quatro pontos (x, y, z). */
    private static void face(Graphics2D g, double d, double h, Color cor, double... p) {
        Polygon q = new Polygon();
        for (int i = 0; i < p.length; i += 3) q.addPoint((int) Math.round(px(d, p[i], p[i + 1])), (int) Math.round(py(h, p[i], p[i + 1], p[i + 2])));
        g.setColor(cor);
        g.fillPolygon(q);
        g.setColor(new Color(0x4C4A48));
        g.drawPolygon(q);
    }

    private static void linha(Graphics2D g, double d, double h, double x0, double y0, double z0, double x1, double y1, double z1) {
        g.drawLine((int) px(d, x0, y0), (int) py(h, x0, y0, z0), (int) px(d, x1, y1), (int) py(h, x1, y1, z1));
    }

    /** O nome inclinado com a face sul; nas construções, logo acima da porta. */
    private static void nome(Graphics2D g, String texto, double w, double d, double h, boolean construcao) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 40));
        double lt = g.getFontMetrics().stringWidth(texto);
        double esc = Math.min(w * X * 0.9 / lt, (construcao ? 1.2 : h * 0.8) * Z / 40);
        double z = construcao ? Math.min(h - 1.4, 3.3) : h * 0.25, x = (w - lt * esc / X) / 2;
        AffineTransform antes = g.getTransform();
        g.transform(new AffineTransform(esc, esc * Y / X, 0, esc, px(d, x, d), py(h, x, d, z)));
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x1E1C1B));
        g.drawString(texto, 0, 0);
        g.setTransform(antes);
    }
}
