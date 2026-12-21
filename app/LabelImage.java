package OpenGL;
import Banks.CImage;
import Objects.CText;

/** Refreshed's own type and texture for the live slot summary. */
public final class LabelImage {
    public static CImage get(CText label){
        return label.textSurface==null?null:label.textSurface.textTexture;
    }
}
