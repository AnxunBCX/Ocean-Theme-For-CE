package dev.hmclce.oceantheme.animation;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import org.jetbrains.annotations.Nullable;

/**
 * Gives the launcher window Ocean Theme's corner radius.
 *
 * <p>Ocean Theme sets {@code WindowChrome.CornerRadius="12"} on its main form.  HMCL
 * already rounds its window, but at radius 4: {@code DecoratorSkin} clips the
 * body container with a {@link Rectangle} whose arc width and height are 8.
 * Reaching Ocean Theme's look therefore only means widening that arc, not building a new
 * rounding mechanism.
 *
 * <p>No native call is involved.  {@code Controllers.initialize} puts the primary
 * stage in {@code StageStyle.TRANSPARENT} with a transparent scene fill, so
 * Windows draws no frame and the visible window shape is whatever JavaFX paints.
 * A DWM corner preference has nothing to act on for a layered window like this,
 * so the clip is the whole mechanism — which also means the radius behaves
 * identically on every platform.
 */
public final class OceanWindowCorners {

    /**
     * The radius Ocean Theme actually renders on Windows 11.
     *
     * <p>Ocean Theme's XAML asks for {@code WindowChrome.CornerRadius="12"}, but its
     * window is {@code AllowsTransparency="False"} with a
     * {@code SingleBorderWindow} style, so the visible corner is cut by DWM
     * rather than by WPF — and DWM rounds at its own 8px radius.  12 is what Ocean Theme
     * declares; 8 is what you see.  HMCL's window is genuinely transparent, so
     * JavaFX paints every pixel and nothing else will round it down for us.
     */
    public static final double OCEAN_CORNER_RADIUS = 8d;

    /** Radius {@code DecoratorSkin} clips with by default. */
    public static final double HMCL_CORNER_RADIUS = 4d;

    /** Style class {@code DecoratorSkin} puts on the shadowed window body. */
    private static final String BODY_CLASS = "body";

    private OceanWindowCorners() {
    }

    /** Applies Ocean Theme's corner radius to the launcher window. */
    public static void apply(Parent decorator) {
        setRadius(decorator, OCEAN_CORNER_RADIUS);
    }

    /** Restores HMCL's own corner radius. */
    public static void restore(Parent decorator) {
        setRadius(decorator, HMCL_CORNER_RADIUS);
    }

    private static void setRadius(Parent decorator, double radius) {
        @Nullable Rectangle clip = findBodyClip(decorator);
        if (clip != null) {
            // A Rectangle's arc spans the full corner, so it is twice the radius.
            clip.setArcWidth(radius * 2);
            clip.setArcHeight(radius * 2);
        }
    }

    /**
     * Finds the rounded clip {@code DecoratorSkin} installs on the window body.
     *
     * <p>Anchored on the {@code body} style class rather than simply taking the
     * first rounded clip in the tree: page content legitimately uses clips too, so
     * an unanchored search could start rounding a scroll viewport if the decorator
     * layout ever changes. The tree is walked directly instead of using a CSS
     * lookup because this runs while the skin is still being constructed, before
     * any CSS pass.
     */
    private static @Nullable Rectangle findBodyClip(Parent root) {
        @Nullable Parent body = findBody(root);
        if (body == null) {
            return null;
        }
        if (body instanceof Region region && region.getClip() instanceof Rectangle clip) {
            return clip;
        }
        for (Node child : body.getChildrenUnmodifiable()) {
            if (child instanceof Region region && region.getClip() instanceof Rectangle clip) {
                return clip;
            }
        }
        return null;
    }

    private static @Nullable Parent findBody(Parent root) {
        if (root.getStyleClass().contains(BODY_CLASS)) {
            return root;
        }
        for (Node child : root.getChildrenUnmodifiable()) {
            if (child instanceof Parent parent) {
                @Nullable Parent found = findBody(parent);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
