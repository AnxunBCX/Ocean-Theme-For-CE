package dev.hmclce.oceantheme;

import javafx.beans.property.ObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.css.CssMetaData;
import javafx.css.StyleOrigin;
import javafx.css.Styleable;
import javafx.css.StyleableProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Effect;
import javafx.scene.effect.InnerShadow;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderImage;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/// Maps computed JavaFX Paint templates onto animated OpenPCL palettes without invalidating root CSS.
@NotNullByDefault
final class OceanDynamicPalettePublisher {
    /// Minimum delay between scene-graph discovery passes for lazily created controls.
    private static final long DISCOVERY_INTERVAL_NANOS = 1_000_000_000L;

    /// RGB tolerance covering one half-byte of CSS serialization precision.
    private static final double COLOR_TOLERANCE = 0.5 / 255.0 + 1.0e-12;

    /// JavaFX skin node whose `-fx-fill` property delegates back to its owning Labeled control.
    private static final String LABELED_TEXT_CLASS_NAME =
            "com.sun.javafx.scene.control.LabeledText";

    /// Brightness percentages consumed by JavaFX `derive(...)` declarations in the Ocean stylesheet.
    private static final double @Unmodifiable [] DERIVED_BRIGHTNESS = {
            -0.38, -0.30, -0.18, -0.10, -0.04,
            0.18, 0.20, 0.26, 0.34, 0.35, 0.38, 0.45, 0.48, 0.50,
            0.55, 0.58, 0.65, 0.68, 0.70, 0.72, 0.74, 0.76, 0.78, 0.82,
            0.84, 0.86, 0.88, 0.92
    };

    /// Node-property key marking a background owned by one publisher capture.
    private static final String SURFACE_STYLE_KEY =
            OceanDynamicPalettePublisher.class.getName() + ".surfaceStyle";

    /// Node-property key prefix marking one generic styleable Paint owned by a publisher capture.
    private static final String PAINT_STYLE_KEY_PREFIX =
            OceanDynamicPalettePublisher.class.getName() + ".paintStyle.";

    /// Node-property key marking a border owned by one publisher capture.
    private static final String BORDER_STYLE_KEY =
            OceanDynamicPalettePublisher.class.getName() + ".borderStyle";

    /// Node-property key marking a CSS Effect owned by one publisher capture.
    private static final String EFFECT_STYLE_KEY =
            OceanDynamicPalettePublisher.class.getName() + ".effectStyle";

    /// Palette published by root CSS while this publisher is active.
    private final OceanThemeService.PublishedPalette baselinePalette;

    /// Captured Region backgrounds keyed by node identity.
    private final Map<Region, AnimatedSurface> surfaces = new IdentityHashMap<>();

    /// Captured CSS Paint properties keyed by observable-property identity.
    private final Map<ObjectProperty<@Nullable Paint>, AnimatedPaintProperty> paintProperties =
            new IdentityHashMap<>();

    /// Captured Region borders keyed by node identity.
    private final Map<Region, AnimatedBorder> borders = new IdentityHashMap<>();

    /// Captured palette-colored CSS effects keyed by node identity.
    private final Map<Node, AnimatedEffect> effects = new IdentityHashMap<>();

    /// Parents whose child changes are observed so newly attached pages are colored before display.
    private final Map<Parent, Boolean> observedParents = new IdentityHashMap<>();

    /// Roots added while one frame transaction owns the scene graph.
    private final Map<Node, Boolean> pendingAddedRoots = new IdentityHashMap<>();

    /// Roots removed while one frame transaction owns the scene graph.
    private final Map<Node, Boolean> pendingRemovedRoots = new IdentityHashMap<>();

    /// Shared scene-graph listener that synchronously prepares newly attached content.
    private final ListChangeListener<Node> childrenListener = this::handleChildrenChanged;

    /// Paint mapper for the most recently published rainbow frame.
    private PalettePaintMapper mapper;

    /// Decorator root currently owned by this publisher, or `null` before capture.
    private @Nullable Parent root;

    /// Earliest monotonic time at which another discovery pass may run.
    private long nextDiscoveryNanos;

    /// Whether one refresh-and-frame transaction currently owns the captured scene graph.
    private boolean updatingTree;

    /// Creates a publisher whose computed CSS templates use the supplied baseline palette.
    OceanDynamicPalettePublisher(OceanThemeService.PublishedPalette baselinePalette) {
        this.baselinePalette = baselinePalette;
        mapper = PalettePaintMapper.between(baselinePalette, baselinePalette);
    }

    /// Reports whether computed CSS templates still use this publisher's source palette.
    boolean usesBaseline(OceanThemeService.PublishedPalette palette) {
        return baselinePalette.equals(palette);
    }

    /// Captures palette-capable properties below one decorator root.
    void capture(Parent nextRoot) {
        if (root != nextRoot) {
            stop();
            root = nextRoot;
        }
        refreshNodes(nextRoot, true);
        nextDiscoveryNanos = System.nanoTime() + DISCOVERY_INTERVAL_NANOS;
    }

    /// Publishes one resolved frame and discovers lazily-created controls at a bounded cadence.
    void publish(Parent nextRoot, OceanThemeService.PublishedPalette palette, long nowNanos) {
        PalettePaintMapper nextMapper = PalettePaintMapper.between(baselinePalette, palette);
        mapper = nextMapper;
        updateCapturedMappers(nextMapper);
        if (root != nextRoot) {
            capture(nextRoot);
        } else if (nowNanos >= nextDiscoveryNanos) {
            refreshNodes(nextRoot, false);
            nextDiscoveryNanos = nowNanos + DISCOVERY_INTERVAL_NANOS;
        }
        updateTree(nextRoot, false, false, true);
    }

    /// Publishes one test frame against the currently captured root.
    void publishCaptured(OceanThemeService.PublishedPalette palette) {
        Parent capturedRoot = root;
        if (capturedRoot != null) {
            publish(capturedRoot, palette, System.nanoTime());
        }
    }

    /// Restores all properties still owned by this publisher and releases the captured root.
    void stop() {
        for (Parent parent : List.copyOf(observedParents.keySet())) {
            parent.getChildrenUnmodifiable().removeListener(childrenListener);
        }
        observedParents.clear();
        for (AnimatedSurface surface : List.copyOf(surfaces.values())) {
            surface.restore();
        }
        for (AnimatedPaintProperty paintProperty : List.copyOf(paintProperties.values())) {
            paintProperty.restore();
        }
        for (AnimatedBorder border : List.copyOf(borders.values())) {
            border.restore();
        }
        for (AnimatedEffect effect : List.copyOf(effects.values())) {
            effect.restore();
        }
        surfaces.clear();
        paintProperties.clear();
        borders.clear();
        effects.clear();
        pendingAddedRoots.clear();
        pendingRemovedRoots.clear();
        root = null;
        nextDiscoveryNanos = 0L;
    }

    /// Updates listener-side mapping before a CSS pulse can publish a new computed template.
    private void updateCapturedMappers(PalettePaintMapper nextMapper) {
        surfaces.values().forEach(surface -> surface.updateMapper(nextMapper));
        paintProperties.values().forEach(paintProperty -> paintProperty.updateMapper(nextMapper));
        borders.values().forEach(border -> border.updateMapper(nextMapper));
        effects.values().forEach(effect -> effect.updateMapper(nextMapper));
    }

    /// Refreshes cached properties and publishes the current frame as one non-reentrant transaction.
    private void refreshNodes(Parent activeRoot, boolean forceCss) {
        updateTree(activeRoot, true, forceCss, true);
    }

    /// Runs discovery and frame publication to completion before draining nested structural work.
    private void updateTree(Parent activeRoot,
                            boolean refreshNodes,
                            boolean forceCss,
                            boolean applyAll) {
        if (updatingTree) {
            return;
        }
        updatingTree = true;
        try {
            if (refreshNodes) {
                refreshNodesOnce(activeRoot, forceCss);
            }
            if (applyAll) {
                applyFrame(mapper);
            }
            drainStructuralChanges(activeRoot);
        } finally {
            updatingTree = false;
        }
    }

    /// Performs one non-reentrant discovery pass and updates structural observation.
    private void refreshNodesOnce(Parent activeRoot, boolean forceCss) {
        if (forceCss) {
            activeRoot.applyCss();
        }
        Map<Region, Boolean> surfaceCandidates = new IdentityHashMap<>();
        Map<ObjectProperty<@Nullable Paint>, PaintCandidate> paintCandidates = new IdentityHashMap<>();
        Map<Region, Boolean> borderCandidates = new IdentityHashMap<>();
        Map<Node, Boolean> effectCandidates = new IdentityHashMap<>();
        collectNodes(
                activeRoot,
                surfaceCandidates,
                paintCandidates,
                borderCandidates,
                effectCandidates,
                false);

        for (Region region : List.copyOf(surfaces.keySet())) {
            if (!surfaceCandidates.containsKey(region)) {
                @Nullable AnimatedSurface removed = surfaces.remove(region);
                if (removed != null) {
                    removed.restore();
                }
            }
        }
        for (ObjectProperty<@Nullable Paint> property : List.copyOf(paintProperties.keySet())) {
            if (!paintCandidates.containsKey(property)) {
                @Nullable AnimatedPaintProperty removed = paintProperties.remove(property);
                if (removed != null) {
                    removed.restore();
                }
            }
        }
        for (Region region : List.copyOf(borders.keySet())) {
            if (!borderCandidates.containsKey(region)) {
                @Nullable AnimatedBorder removed = borders.remove(region);
                if (removed != null) {
                    removed.restore();
                }
            }
        }
        for (Node node : List.copyOf(effects.keySet())) {
            if (!effectCandidates.containsKey(node)) {
                @Nullable AnimatedEffect removed = effects.remove(node);
                if (removed != null) {
                    removed.restore();
                }
            }
        }
        captureCandidates(surfaceCandidates, paintCandidates, borderCandidates, effectCandidates);
        refreshObservedParents(activeRoot);
    }

    /// Queues changed subtrees and recolors attached additions before JavaFX can render baseline CSS.
    private void handleChildrenChanged(ListChangeListener.Change<? extends Node> change) {
        while (change.next()) {
            for (Node removed : change.getRemoved()) {
                pendingRemovedRoots.put(removed, Boolean.TRUE);
            }
            for (Node added : change.getAddedSubList()) {
                pendingAddedRoots.put(added, Boolean.TRUE);
            }
        }
        Parent activeRoot = root;
        if (activeRoot == null) {
            pendingAddedRoots.clear();
            pendingRemovedRoots.clear();
            return;
        }
        nextDiscoveryNanos = System.nanoTime() + DISCOVERY_INTERVAL_NANOS;
        if (updatingTree) {
            return;
        }
        updateTree(activeRoot, false, false, false);
    }

    /// Drains queued additions and removals until mapped-Paint listeners stop mutating the graph.
    private void drainStructuralChanges(Parent activeRoot) {
        while (!pendingAddedRoots.isEmpty() || !pendingRemovedRoots.isEmpty()) {
            Map<Node, Boolean> addedRoots = new IdentityHashMap<>(pendingAddedRoots);
            Map<Node, Boolean> removedRoots = new IdentityHashMap<>(pendingRemovedRoots);
            pendingAddedRoots.clear();
            pendingRemovedRoots.clear();

            releaseDetachedNodes(activeRoot, removedRoots);
            for (Node addedRoot : addedRoots.keySet()) {
                if (!isAttachedToRoot(addedRoot, activeRoot)
                        || hasQueuedAncestor(addedRoot, addedRoots)) {
                    continue;
                }
                addedRoot.applyCss();
                CaptureBatch captured = captureSubtree(addedRoot, activeRoot);
                observeParents(addedRoot);
                captured.apply(mapper);
            }
        }
    }

    /// Captures dynamic properties from one CSS-resolved attached subtree.
    private CaptureBatch captureSubtree(Node subtreeRoot, Parent activeRoot) {
        Map<Region, Boolean> surfaceCandidates = new IdentityHashMap<>();
        Map<ObjectProperty<@Nullable Paint>, PaintCandidate> paintCandidates = new IdentityHashMap<>();
        Map<Region, Boolean> borderCandidates = new IdentityHashMap<>();
        Map<Node, Boolean> effectCandidates = new IdentityHashMap<>();
        collectNodes(
                subtreeRoot,
                surfaceCandidates,
                paintCandidates,
                borderCandidates,
                effectCandidates,
                protectedByAncestor(subtreeRoot, activeRoot));
        return captureCandidates(surfaceCandidates, paintCandidates, borderCandidates, effectCandidates);
    }

    /// Adds previously unseen candidates and returns exactly the properties captured by this pass.
    private CaptureBatch captureCandidates(
            Map<Region, Boolean> surfaceCandidates,
            Map<ObjectProperty<@Nullable Paint>, PaintCandidate> paintCandidates,
            Map<Region, Boolean> borderCandidates,
            Map<Node, Boolean> effectCandidates) {
        CaptureBatch captured = new CaptureBatch();
        for (Region region : surfaceCandidates.keySet()) {
            if (!surfaces.containsKey(region)) {
                @Nullable AnimatedSurface surface = AnimatedSurface.capture(region, mapper);
                if (surface != null) {
                    surfaces.put(region, surface);
                    captured.surfaces.add(surface);
                }
            }
        }
        paintCandidates.forEach((property, candidate) -> {
            if (!paintProperties.containsKey(property)) {
                @Nullable AnimatedPaintProperty paintProperty =
                        AnimatedPaintProperty.capture(candidate, property, mapper);
                if (paintProperty != null) {
                    paintProperties.put(property, paintProperty);
                    captured.paintProperties.add(paintProperty);
                }
            }
        });
        for (Region region : borderCandidates.keySet()) {
            if (!borders.containsKey(region)) {
                @Nullable AnimatedBorder border = AnimatedBorder.capture(region, mapper);
                if (border != null) {
                    borders.put(region, border);
                    captured.borders.add(border);
                }
            }
        }
        for (Node node : effectCandidates.keySet()) {
            if (!effects.containsKey(node)) {
                @Nullable AnimatedEffect effect = AnimatedEffect.capture(node, mapper);
                if (effect != null) {
                    effects.put(node, effect);
                    captured.effects.add(effect);
                }
            }
        }
        return captured;
    }

    /// Releases listeners and style ownership for nodes no longer reachable from the active root.
    private void releaseDetachedNodes(Parent activeRoot, Map<Node, Boolean> removedRoots) {
        Map<Node, Boolean> detachedNodes = new IdentityHashMap<>();
        for (Node removedRoot : removedRoots.keySet()) {
            if (!isAttachedToRoot(removedRoot, activeRoot)) {
                collectSubtreeNodes(removedRoot, detachedNodes);
            }
        }
        if (detachedNodes.isEmpty()) {
            return;
        }

        for (Parent parent : List.copyOf(observedParents.keySet())) {
            if (detachedNodes.containsKey(parent)) {
                parent.getChildrenUnmodifiable().removeListener(childrenListener);
                observedParents.remove(parent);
            }
        }
        for (Region region : List.copyOf(surfaces.keySet())) {
            if (detachedNodes.containsKey(region)) {
                @Nullable AnimatedSurface removed = surfaces.remove(region);
                if (removed != null) {
                    removed.restore();
                }
            }
        }
        for (ObjectProperty<@Nullable Paint> property : List.copyOf(paintProperties.keySet())) {
            @Nullable AnimatedPaintProperty animated = paintProperties.get(property);
            if (animated != null && detachedNodes.containsKey(animated.node())) {
                paintProperties.remove(property);
                animated.restore();
            }
        }
        for (Region region : List.copyOf(borders.keySet())) {
            if (detachedNodes.containsKey(region)) {
                @Nullable AnimatedBorder removed = borders.remove(region);
                if (removed != null) {
                    removed.restore();
                }
            }
        }
        for (Node node : List.copyOf(effects.keySet())) {
            if (detachedNodes.containsKey(node)) {
                @Nullable AnimatedEffect removed = effects.remove(node);
                if (removed != null) {
                    removed.restore();
                }
            }
        }
    }

    /// Observes every Parent in one newly attached subtree.
    private void observeParents(Node node) {
        if (!(node instanceof Parent parent)) {
            return;
        }
        if (observedParents.putIfAbsent(parent, Boolean.TRUE) == null) {
            parent.getChildrenUnmodifiable().addListener(childrenListener);
        }
        for (Node child : parent.getChildrenUnmodifiable()) {
            observeParents(child);
        }
    }

    /// Collects node identities from one subtree without inspecting any style metadata.
    private static void collectSubtreeNodes(Node node, Map<Node, Boolean> nodes) {
        nodes.put(node, Boolean.TRUE);
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collectSubtreeNodes(child, nodes);
            }
        }
    }

    /// Reports whether one node is currently reachable from the active decorator root.
    private static boolean isAttachedToRoot(Node node, Parent activeRoot) {
        @Nullable Node current = node;
        while (current != null) {
            if (current == activeRoot) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    /// Reports whether another queued addition already contains this node's complete subtree.
    private static boolean hasQueuedAncestor(Node node, Map<Node, Boolean> addedRoots) {
        @Nullable Parent parent = node.getParent();
        while (parent != null) {
            if (addedRoots.containsKey(parent)) {
                return true;
            }
            parent = parent.getParent();
        }
        return false;
    }

    /// Reports whether an attached ancestor protects all descendant foreground Paints.
    private static boolean protectedByAncestor(Node node, Parent activeRoot) {
        @Nullable Parent parent = node.getParent();
        while (parent != null) {
            if (protectsForeground(parent)) {
                return true;
            }
            if (parent == activeRoot) {
                return false;
            }
            parent = parent.getParent();
        }
        return false;
    }

    /// Tracks every live Parent so nested content-host and skin changes are observed immediately.
    private void refreshObservedParents(Parent activeRoot) {
        Map<Parent, Boolean> candidates = new IdentityHashMap<>();
        collectParents(activeRoot, candidates);
        for (Parent parent : List.copyOf(observedParents.keySet())) {
            if (!candidates.containsKey(parent)) {
                parent.getChildrenUnmodifiable().removeListener(childrenListener);
                observedParents.remove(parent);
            }
        }
        candidates.keySet().forEach(parent -> {
            if (observedParents.putIfAbsent(parent, Boolean.TRUE) == null) {
                parent.getChildrenUnmodifiable().addListener(childrenListener);
            }
        });
    }

    /// Collects all Parent nodes reachable from one active decorator root.
    private static void collectParents(Parent parent, Map<Parent, Boolean> candidates) {
        candidates.put(parent, Boolean.TRUE);
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (child instanceof Parent childParent) {
                collectParents(childParent, candidates);
            }
        }
    }

    /// Recursively discovers styleable properties while preserving semantic and contrast-critical subtrees.
    private static void collectNodes(Node node,
                                     Map<Region, Boolean> surfaceCandidates,
                                     Map<ObjectProperty<@Nullable Paint>, PaintCandidate> paintCandidates,
                                     Map<Region, Boolean> borderCandidates,
                                     Map<Node, Boolean> effectCandidates,
                                     boolean protectedForeground) {
        boolean semanticSurface = protectsSemanticSurface(node);
        boolean protectChildren = protectedForeground || protectsForeground(node);
        if (!semanticSurface && node instanceof Region region) {
            surfaceCandidates.put(region, Boolean.TRUE);
            borderCandidates.put(region, Boolean.TRUE);
        }
        collectStyleablePaints(node, paintCandidates, protectChildren);
        effectCandidates.put(node, Boolean.TRUE);
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collectNodes(
                        child,
                        surfaceCandidates,
                        paintCandidates,
                        borderCandidates,
                        effectCandidates,
                        protectChildren);
            }
        }
    }

    /// Discovers observable CSS Paint properties, retaining protected text and icon foregrounds.
    private static void collectStyleablePaints(
            Node node,
            Map<ObjectProperty<@Nullable Paint>, PaintCandidate> candidates,
            boolean protectedForeground) {
        for (CssMetaData<? extends Styleable, ?> metadata : node.getCssMetaData()) {
            String propertyName = metadata.getProperty();
            if (protectedForeground
                    && (propertyName.equals("-fx-text-fill") || propertyName.equals("-fx-fill"))) {
                continue;
            }
            if (propertyName.equals("-fx-fill")
                    && node.getClass().getName().equals(LABELED_TEXT_CLASS_NAME)) {
                continue;
            }
            @Nullable StyleableProperty<?> styleableProperty = styleableProperty(metadata, node);
            if (!(styleableProperty instanceof ObjectProperty<?> property)
                    || !(property.getValue() instanceof Paint)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            ObjectProperty<@Nullable Paint> paintProperty =
                    (ObjectProperty<@Nullable Paint>) (ObjectProperty<?>) property;
            candidates.put(
                    paintProperty,
                    new PaintCandidate(node, PAINT_STYLE_KEY_PREFIX + propertyName));
        }
    }

    /// Resolves one node-specific styleable property from type-erased CSS metadata.
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static @Nullable StyleableProperty<?> styleableProperty(
            CssMetaData<? extends Styleable, ?> metadata,
            Node node) {
        return ((CssMetaData) metadata).getStyleableProperty(node);
    }

    /// Reports whether a node's surface carries fixed semantic meaning.
    private static boolean protectsSemanticSurface(Node node) {
        for (String styleClass : node.getStyleClass()) {
            String normalized = styleClass.toLowerCase(Locale.ROOT);
            if (normalized.contains("danger")
                    || normalized.contains("warning")
                    || normalized.contains("error")
                    || normalized.contains("success")
                    || normalized.equals("info")
                    || normalized.endsWith("-info")
                    || normalized.equals("alpha")
                    || normalized.equals("beta")
                    || normalized.equals("release")) {
                return true;
            }
        }
        return false;
    }

    /// Reports whether a node and its descendants must retain fixed contrast-critical foregrounds.
    private static boolean protectsForeground(Node node) {
        if (protectsSemanticSurface(node)) {
            return true;
        }
        for (String styleClass : node.getStyleClass()) {
            String normalized = styleClass.toLowerCase(Locale.ROOT);
            if (normalized.equals("ocean-brand-label")
                    || normalized.equals("ocean-brand")
                    || normalized.equals("accent-button")
                    || normalized.equals("jfx-button-raised")
                    || normalized.equals("ocean-jfx-primary")
                    || normalized.equals("ocean-launch-login-tab-active")
                    || normalized.equals("ocean-interface-mode-button")
                    || normalized.equals("ocean-api-primary-button")) {
                return true;
            }
        }
        return false;
    }

    /// Applies one frame to every attached property, including pages hidden before a transition reveal.
    private void applyFrame(PalettePaintMapper nextMapper) {
        for (AnimatedSurface surface : surfaces.values()) {
            Region region = surface.region();
            if (region.getScene() != null) {
                surface.apply(nextMapper);
            }
        }
        for (AnimatedPaintProperty paintProperty : paintProperties.values()) {
            Node node = paintProperty.node();
            if (node.getScene() != null) {
                paintProperty.apply(nextMapper);
            }
        }
        for (AnimatedBorder border : borders.values()) {
            Region region = border.region();
            if (region.getScene() != null) {
                border.apply(nextMapper);
            }
        }
        for (AnimatedEffect effect : effects.values()) {
            Node node = effect.node();
            if (node.getScene() != null) {
                effect.apply(nextMapper);
            }
        }
    }

    /// Holds properties first captured from one changed subtree for targeted frame publication.
    @NotNullByDefault
    private static final class CaptureBatch {
        /// Newly captured Region backgrounds.
        private final List<AnimatedSurface> surfaces = new ArrayList<>();

        /// Newly captured generic CSS Paint properties.
        private final List<AnimatedPaintProperty> paintProperties = new ArrayList<>();

        /// Newly captured Region borders.
        private final List<AnimatedBorder> borders = new ArrayList<>();

        /// Newly captured CSS effects.
        private final List<AnimatedEffect> effects = new ArrayList<>();

        /// Publishes one frame only to attached properties captured by this subtree pass.
        private void apply(PalettePaintMapper mapper) {
            for (AnimatedSurface surface : surfaces) {
                if (surface.region().getScene() != null) {
                    surface.apply(mapper);
                }
            }
            for (AnimatedPaintProperty paintProperty : paintProperties) {
                if (paintProperty.node().getScene() != null) {
                    paintProperty.apply(mapper);
                }
            }
            for (AnimatedBorder border : borders) {
                if (border.region().getScene() != null) {
                    border.apply(mapper);
                }
            }
            for (AnimatedEffect effect : effects) {
                if (effect.node().getScene() != null) {
                    effect.apply(mapper);
                }
            }
        }
    }

    /// Owns one Region background while preserving its latest CSS-computed template.
    @NotNullByDefault
    private static final class AnimatedSurface {
        /// Region whose background is observed.
        private final Region region;

        /// Background present before publisher ownership.
        private final @Nullable Background originalBackground;

        /// CSS origin present before publisher ownership.
        private final @Nullable StyleOrigin originalOrigin;

        /// Styleable background property used for restoration.
        private final StyleableProperty<@Nullable Background> property;

        /// Listener that captures CSS and application changes before mapping them.
        private final ChangeListener<@Nullable Background> listener;

        /// Identity token preventing stale publishers from restoring newer ownership.
        private final Object ownershipMarker = new Object();

        /// Latest unmapped CSS or application background template.
        private @Nullable Background template;

        /// Mapper for the currently visible rainbow frame.
        private PalettePaintMapper mapper;

        /// Whether the current property change was initiated by this publisher.
        private boolean publishing;

        /// Captures background ownership and installs its synchronous remapping listener.
        private AnimatedSurface(Region region,
                                @Nullable Background originalBackground,
                                @Nullable StyleOrigin originalOrigin,
                                StyleableProperty<@Nullable Background> property,
                                PalettePaintMapper mapper) {
            this.region = region;
            this.originalBackground = originalBackground;
            this.originalOrigin = originalOrigin;
            this.property = property;
            this.mapper = mapper;
            template = originalBackground;
            listener = (observable, oldValue, newValue) -> handleExternalChange(newValue);
        }

        /// Captures one unbound styleable Region background.
        private static @Nullable AnimatedSurface capture(Region region, PalettePaintMapper mapper) {
            if (region.backgroundProperty().isBound()
                    || !(region.backgroundProperty() instanceof StyleableProperty<?> rawProperty)) {
                return null;
            }
            @SuppressWarnings("unchecked")
            StyleableProperty<@Nullable Background> property =
                    (StyleableProperty<@Nullable Background>) rawProperty;
            AnimatedSurface surface = new AnimatedSurface(
                    region, region.getBackground(), property.getStyleOrigin(), property, mapper);
            region.getProperties().put(SURFACE_STYLE_KEY, surface.ownershipMarker);
            region.backgroundProperty().addListener(surface.listener);
            return surface;
        }

        /// Returns the observed Region.
        private Region region() {
            return region;
        }

        /// Updates the mapper used by synchronous CSS-change handling.
        private void updateMapper(PalettePaintMapper nextMapper) {
            mapper = nextMapper;
        }

        /// Maps the latest computed template onto one rainbow frame.
        private void apply(PalettePaintMapper nextMapper) {
            mapper = nextMapper;
            publish(nextMapper.mapBackground(template));
        }

        /// Captures an external template and remaps it before the current pulse can render stale colors.
        private void handleExternalChange(@Nullable Background nextTemplate) {
            if (publishing
                    || region.getProperties().get(SURFACE_STYLE_KEY) != ownershipMarker
                    || region.backgroundProperty().isBound()) {
                return;
            }
            template = nextTemplate;
            publish(mapper.mapBackground(nextTemplate));
        }

        /// Sets one mapped background without treating it as a new CSS template.
        private void publish(@Nullable Background background) {
            if (region.getProperties().get(SURFACE_STYLE_KEY) != ownershipMarker
                    || region.backgroundProperty().isBound()
                    || Objects.equals(region.getBackground(), background)) {
                return;
            }
            publishing = true;
            try {
                region.setBackground(background);
            } finally {
                publishing = false;
            }
        }

        /// Removes observation and restores the captured value and CSS origin when still owned.
        private void restore() {
            region.backgroundProperty().removeListener(listener);
            if (region.getProperties().get(SURFACE_STYLE_KEY) != ownershipMarker) {
                return;
            }
            region.getProperties().remove(SURFACE_STYLE_KEY);
            if (!region.backgroundProperty().isBound()) {
                property.applyStyle(originalOrigin, originalBackground);
            }
        }
    }

    /// Owns one Region border while preserving its latest CSS-computed template.
    @NotNullByDefault
    private static final class AnimatedBorder {
        /// Region whose border is observed.
        private final Region region;

        /// Border present before publisher ownership.
        private final @Nullable Border originalBorder;

        /// CSS origin present before publisher ownership.
        private final @Nullable StyleOrigin originalOrigin;

        /// Styleable border property used for restoration.
        private final StyleableProperty<@Nullable Border> property;

        /// Listener that captures CSS and application changes before mapping them.
        private final ChangeListener<@Nullable Border> listener;

        /// Identity token preventing stale publishers from restoring newer ownership.
        private final Object ownershipMarker = new Object();

        /// Latest unmapped CSS or application border template.
        private @Nullable Border template;

        /// Mapper for the currently visible rainbow frame.
        private PalettePaintMapper mapper;

        /// Whether the current property change was initiated by this publisher.
        private boolean publishing;

        /// Captures border ownership and installs its synchronous remapping listener.
        private AnimatedBorder(Region region,
                               @Nullable Border originalBorder,
                               @Nullable StyleOrigin originalOrigin,
                               StyleableProperty<@Nullable Border> property,
                               PalettePaintMapper mapper) {
            this.region = region;
            this.originalBorder = originalBorder;
            this.originalOrigin = originalOrigin;
            this.property = property;
            this.mapper = mapper;
            template = originalBorder;
            listener = (observable, oldValue, newValue) -> handleExternalChange(newValue);
        }

        /// Captures one unbound styleable Region border.
        private static @Nullable AnimatedBorder capture(Region region, PalettePaintMapper mapper) {
            if (region.borderProperty().isBound()
                    || !(region.borderProperty() instanceof StyleableProperty<?> rawProperty)) {
                return null;
            }
            @SuppressWarnings("unchecked")
            StyleableProperty<@Nullable Border> property =
                    (StyleableProperty<@Nullable Border>) rawProperty;
            AnimatedBorder border = new AnimatedBorder(
                    region, region.getBorder(), property.getStyleOrigin(), property, mapper);
            region.getProperties().put(BORDER_STYLE_KEY, border.ownershipMarker);
            region.borderProperty().addListener(border.listener);
            return border;
        }

        /// Returns the observed Region.
        private Region region() {
            return region;
        }

        /// Updates the mapper used by synchronous CSS-change handling.
        private void updateMapper(PalettePaintMapper nextMapper) {
            mapper = nextMapper;
        }

        /// Maps the latest computed template onto one rainbow frame.
        private void apply(PalettePaintMapper nextMapper) {
            mapper = nextMapper;
            publish(nextMapper.mapBorder(template));
        }

        /// Captures an external template and remaps it before the current pulse can render stale colors.
        private void handleExternalChange(@Nullable Border nextTemplate) {
            if (publishing
                    || region.getProperties().get(BORDER_STYLE_KEY) != ownershipMarker
                    || region.borderProperty().isBound()) {
                return;
            }
            template = nextTemplate;
            publish(mapper.mapBorder(nextTemplate));
        }

        /// Sets one mapped border without treating it as a new CSS template.
        private void publish(@Nullable Border border) {
            if (region.getProperties().get(BORDER_STYLE_KEY) != ownershipMarker
                    || region.borderProperty().isBound()
                    || Objects.equals(region.getBorder(), border)) {
                return;
            }
            publishing = true;
            try {
                region.setBorder(border);
            } finally {
                publishing = false;
            }
        }

        /// Removes observation and restores the captured value and CSS origin when still owned.
        private void restore() {
            region.borderProperty().removeListener(listener);
            if (region.getProperties().get(BORDER_STYLE_KEY) != ownershipMarker) {
                return;
            }
            region.getProperties().remove(BORDER_STYLE_KEY);
            if (!region.borderProperty().isBound()) {
                property.applyStyle(originalOrigin, originalBorder);
            }
        }
    }

    /// Owns one styleable CSS Effect while preserving its latest computed template.
    @NotNullByDefault
    private static final class AnimatedEffect {
        /// Node whose effect is observed.
        private final Node node;

        /// Effect present before publisher ownership.
        private final @Nullable Effect originalEffect;

        /// CSS origin present before publisher ownership.
        private final @Nullable StyleOrigin originalOrigin;

        /// Concrete observable Effect property.
        private final ObjectProperty<@Nullable Effect> property;

        /// Styleable Effect property used for restoration.
        private final StyleableProperty<@Nullable Effect> styleableProperty;

        /// Listener that captures CSS and application changes before mapping them.
        private final ChangeListener<@Nullable Effect> listener;

        /// Identity token preventing stale publishers from restoring newer ownership.
        private final Object ownershipMarker = new Object();

        /// Latest unmapped CSS or application Effect template.
        private @Nullable Effect template;

        /// Mapper for the currently visible rainbow frame.
        private PalettePaintMapper mapper;

        /// Whether the current property change was initiated by this publisher.
        private boolean publishing;

        /// Captures Effect ownership and installs its synchronous remapping listener.
        private AnimatedEffect(Node node,
                               @Nullable Effect originalEffect,
                               @Nullable StyleOrigin originalOrigin,
                               ObjectProperty<@Nullable Effect> property,
                               StyleableProperty<@Nullable Effect> styleableProperty,
                               PalettePaintMapper mapper) {
            this.node = node;
            this.originalEffect = originalEffect;
            this.originalOrigin = originalOrigin;
            this.property = property;
            this.styleableProperty = styleableProperty;
            this.mapper = mapper;
            template = originalEffect;
            listener = (observable, oldValue, newValue) -> handleExternalChange(newValue);
        }

        /// Captures one unbound styleable Effect property.
        private static @Nullable AnimatedEffect capture(Node node, PalettePaintMapper mapper) {
            @SuppressWarnings("unchecked")
            ObjectProperty<@Nullable Effect> property =
                    (ObjectProperty<@Nullable Effect>) (ObjectProperty<?>) node.effectProperty();
            if (property.isBound() || !(property instanceof StyleableProperty<?> rawStyleable)) {
                return null;
            }
            @SuppressWarnings("unchecked")
            StyleableProperty<@Nullable Effect> styleableProperty =
                    (StyleableProperty<@Nullable Effect>) rawStyleable;
            AnimatedEffect effect = new AnimatedEffect(
                    node,
                    property.get(),
                    styleableProperty.getStyleOrigin(),
                    property,
                    styleableProperty,
                    mapper);
            node.getProperties().put(EFFECT_STYLE_KEY, effect.ownershipMarker);
            property.addListener(effect.listener);
            return effect;
        }

        /// Returns the observed node.
        private Node node() {
            return node;
        }

        /// Updates the mapper used by synchronous CSS-change handling.
        private void updateMapper(PalettePaintMapper nextMapper) {
            mapper = nextMapper;
        }

        /// Maps the latest computed template onto one rainbow frame.
        private void apply(PalettePaintMapper nextMapper) {
            mapper = nextMapper;
            publish(nextMapper.mapEffect(template));
        }

        /// Captures an external template and remaps it before the current pulse can render stale colors.
        private void handleExternalChange(@Nullable Effect nextTemplate) {
            if (publishing
                    || node.getProperties().get(EFFECT_STYLE_KEY) != ownershipMarker
                    || property.isBound()) {
                return;
            }
            template = nextTemplate;
            publish(mapper.mapEffect(nextTemplate));
        }

        /// Sets one mapped Effect without treating it as a new CSS template.
        private void publish(@Nullable Effect effect) {
            if (node.getProperties().get(EFFECT_STYLE_KEY) != ownershipMarker
                    || property.isBound()
                    || Objects.equals(property.get(), effect)) {
                return;
            }
            publishing = true;
            try {
                property.set(effect);
            } finally {
                publishing = false;
            }
        }

        /// Removes observation and restores the captured value and CSS origin when still owned.
        private void restore() {
            property.removeListener(listener);
            if (node.getProperties().get(EFFECT_STYLE_KEY) != ownershipMarker) {
                return;
            }
            node.getProperties().remove(EFFECT_STYLE_KEY);
            if (!property.isBound()) {
                styleableProperty.applyStyle(originalOrigin, originalEffect);
            }
        }
    }

    /// Identifies one node-specific CSS Paint property and its independent ownership slot.
    @NotNullByDefault
    private record PaintCandidate(
            /// Node exposing the styleable property.
            Node node,
            /// Node-property key used to separate multiple Paint properties on the same node.
            String ownershipKey) {
    }

    /// Owns one generic styleable Paint while preserving its latest CSS-computed template.
    @NotNullByDefault
    private static final class AnimatedPaintProperty {
        /// Node exposing the observed property.
        private final Node node;

        /// Node-property key used for stale-publisher ownership checks.
        private final String ownershipKey;

        /// Paint present before publisher ownership.
        private final @Nullable Paint originalPaint;

        /// CSS origin present before publisher ownership.
        private final @Nullable StyleOrigin originalOrigin;

        /// Concrete observable Paint property.
        private final ObjectProperty<@Nullable Paint> property;

        /// Styleable Paint property used for restoration.
        private final StyleableProperty<@Nullable Paint> styleableProperty;

        /// Listener that captures CSS and application changes before mapping them.
        private final ChangeListener<@Nullable Paint> listener;

        /// Identity token preventing stale publishers from restoring newer ownership.
        private final Object ownershipMarker = new Object();

        /// Latest unmapped CSS or application Paint template.
        private @Nullable Paint template;

        /// Mapper for the currently visible rainbow frame.
        private PalettePaintMapper mapper;

        /// Whether the current property change was initiated by this publisher.
        private boolean publishing;

        /// Captures Paint ownership and installs its synchronous remapping listener.
        private AnimatedPaintProperty(PaintCandidate candidate,
                                      @Nullable Paint originalPaint,
                                      @Nullable StyleOrigin originalOrigin,
                                      ObjectProperty<@Nullable Paint> property,
                                      StyleableProperty<@Nullable Paint> styleableProperty,
                                      PalettePaintMapper mapper) {
            node = candidate.node();
            ownershipKey = candidate.ownershipKey();
            this.originalPaint = originalPaint;
            this.originalOrigin = originalOrigin;
            this.property = property;
            this.styleableProperty = styleableProperty;
            this.mapper = mapper;
            template = originalPaint;
            listener = (observable, oldValue, newValue) -> handleExternalChange(newValue);
        }

        /// Captures one unbound styleable Paint property.
        private static @Nullable AnimatedPaintProperty capture(
                PaintCandidate candidate,
                ObjectProperty<@Nullable Paint> property,
                PalettePaintMapper mapper) {
            if (property.isBound() || !(property instanceof StyleableProperty<?> rawStyleable)) {
                return null;
            }
            @SuppressWarnings("unchecked")
            StyleableProperty<@Nullable Paint> styleableProperty =
                    (StyleableProperty<@Nullable Paint>) rawStyleable;
            AnimatedPaintProperty animated = new AnimatedPaintProperty(
                    candidate,
                    property.get(),
                    styleableProperty.getStyleOrigin(),
                    property,
                    styleableProperty,
                    mapper);
            candidate.node().getProperties().put(candidate.ownershipKey(), animated.ownershipMarker);
            property.addListener(animated.listener);
            return animated;
        }

        /// Returns the observed node.
        private Node node() {
            return node;
        }

        /// Updates the mapper used by synchronous CSS-change handling.
        private void updateMapper(PalettePaintMapper nextMapper) {
            mapper = nextMapper;
        }

        /// Maps the latest computed template onto one rainbow frame.
        private void apply(PalettePaintMapper nextMapper) {
            mapper = nextMapper;
            publish(nextMapper.mapPaint(template));
        }

        /// Captures an external template and remaps it before the current pulse can render stale colors.
        private void handleExternalChange(@Nullable Paint nextTemplate) {
            if (publishing
                    || node.getProperties().get(ownershipKey) != ownershipMarker
                    || property.isBound()) {
                return;
            }
            template = nextTemplate;
            publish(mapper.mapPaint(nextTemplate));
        }

        /// Sets one mapped Paint without treating it as a new CSS template.
        private void publish(@Nullable Paint paint) {
            if (node.getProperties().get(ownershipKey) != ownershipMarker
                    || property.isBound()
                    || Objects.equals(property.get(), paint)) {
                return;
            }
            publishing = true;
            try {
                property.set(paint);
            } finally {
                publishing = false;
            }
        }

        /// Removes observation and restores the captured value and CSS origin when still owned.
        private void restore() {
            property.removeListener(listener);
            if (node.getProperties().get(ownershipKey) != ownershipMarker) {
                return;
            }
            node.getProperties().remove(ownershipKey);
            if (!property.isBound()) {
                styleableProperty.applyStyle(originalOrigin, originalPaint);
            }
        }
    }

    /// Maps Paints from one root CSS palette to one current OpenPCL frame.
    @NotNullByDefault
    private static final class PalettePaintMapper {
        /// Direct and JavaFX-derived RGB pairs in matching priority order.
        private final @Unmodifiable List<ColorPair> colorPairs;

        /// Creates one immutable mapper from precomputed RGB pairs.
        private PalettePaintMapper(@Unmodifiable List<ColorPair> colorPairs) {
            this.colorPairs = List.copyOf(colorPairs);
        }

        /// Builds direct and derived mappings between two compatible published palettes.
        private static PalettePaintMapper between(OceanThemeService.PublishedPalette baseline,
                                                  OceanThemeService.PublishedPalette current) {
            List<ColorPair> direct = new ArrayList<>();
            addPairs(direct, baseline.colors(), current.colors());
            addPair(direct, baseline.accent(), current.accent());
            addPair(direct, baseline.accentDark(), current.accentDark());
            addPair(direct, baseline.accentLight(), current.accentLight());
            addPair(direct, baseline.backgroundStart(), current.backgroundStart());
            addPair(direct, baseline.backgroundEnd(), current.backgroundEnd());
            addPair(direct, baseline.sidebar(), current.sidebar());
            addPair(direct, baseline.card(), current.card());
            addPair(direct, baseline.text(), current.text());
            addPair(direct, baseline.backgroundAccent(), current.backgroundAccent());
            addPair(direct, baseline.backgroundOverlay(), current.backgroundOverlay());
            addStopPairs(direct, baseline.titleStops(), current.titleStops());
            addStopPairs(direct, baseline.pageStops(), current.pageStops());
            addStopPairs(
                    direct,
                    OceanThemeService.javaFxRenderableStops(baseline.pageStops()),
                    OceanThemeService.javaFxRenderableStops(current.pageStops()));

            List<ColorPair> all = new ArrayList<>(direct);
            for (ColorPair pair : direct) {
                for (double brightness : DERIVED_BRIGHTNESS) {
                    addPair(all,
                            deriveColor(pair.baseline(), brightness),
                            deriveColor(pair.current(), brightness));
                }
            }
            return new PalettePaintMapper(all);
        }

        /// Adds matching palette colors by list position.
        private static void addPairs(List<ColorPair> target,
                                     @Unmodifiable List<Color> baseline,
                                     @Unmodifiable List<Color> current) {
            int count = Math.min(baseline.size(), current.size());
            for (int index = 0; index < count; index++) {
                addPair(target, baseline.get(index), current.get(index));
            }
        }

        /// Adds matching gradient-stop colors by list position.
        private static void addStopPairs(List<ColorPair> target,
                                         @Unmodifiable List<OpenPclThemeEngine.ColorStop> baseline,
                                         @Unmodifiable List<OpenPclThemeEngine.ColorStop> current) {
            int count = Math.min(baseline.size(), current.size());
            for (int index = 0; index < count; index++) {
                addPair(target, baseline.get(index).color(), current.get(index).color());
            }
        }

        /// Adds one RGB mapping while retaining pair order for intentional aliases.
        private static void addPair(List<ColorPair> target, Color baseline, Color current) {
            target.add(new ColorPair(baseline, current));
        }

        /// Maps every palette-derived fill while preserving CSS geometry, insets, and images.
        private @Nullable Background mapBackground(@Nullable Background background) {
            if (background == null) {
                return null;
            }
            boolean changed = false;
            List<BackgroundFill> fills = new ArrayList<>(background.getFills().size());
            for (BackgroundFill fill : background.getFills()) {
                Paint mapped = Objects.requireNonNull(mapPaint(fill.getFill()));
                changed |= mapped != fill.getFill();
                fills.add(new BackgroundFill(mapped, fill.getRadii(), fill.getInsets()));
            }
            if (!changed) {
                return background;
            }
            @Unmodifiable List<BackgroundImage> images = background.getImages();
            return new Background(fills, images);
        }

        /// Maps every palette-derived border side while preserving CSS geometry and images.
        private @Nullable Border mapBorder(@Nullable Border border) {
            if (border == null) {
                return null;
            }
            boolean changed = false;
            List<BorderStroke> strokes = new ArrayList<>(border.getStrokes().size());
            for (BorderStroke stroke : border.getStrokes()) {
                Paint top = Objects.requireNonNull(mapPaint(stroke.getTopStroke()));
                Paint right = Objects.requireNonNull(mapPaint(stroke.getRightStroke()));
                Paint bottom = Objects.requireNonNull(mapPaint(stroke.getBottomStroke()));
                Paint left = Objects.requireNonNull(mapPaint(stroke.getLeftStroke()));
                changed |= top != stroke.getTopStroke()
                        || right != stroke.getRightStroke()
                        || bottom != stroke.getBottomStroke()
                        || left != stroke.getLeftStroke();
                strokes.add(new BorderStroke(
                        top, right, bottom, left,
                        stroke.getTopStyle(), stroke.getRightStyle(),
                        stroke.getBottomStyle(), stroke.getLeftStyle(),
                        stroke.getRadii(), stroke.getWidths(), stroke.getInsets()));
            }
            if (!changed) {
                return border;
            }
            @Unmodifiable List<BorderImage> images = border.getImages();
            return new Border(strokes, images);
        }

        /// Maps CSS shadow colors while preserving blur geometry and the existing input chain.
        private @Nullable Effect mapEffect(@Nullable Effect effect) {
            if (effect instanceof DropShadow shadow) {
                Color color = mapColor(shadow.getColor());
                if (color == shadow.getColor()) {
                    return shadow;
                }
                DropShadow mapped = new DropShadow(
                        shadow.getBlurType(),
                        color,
                        shadow.getRadius(),
                        shadow.getSpread(),
                        shadow.getOffsetX(),
                        shadow.getOffsetY());
                mapped.setInput(shadow.getInput());
                return mapped;
            }
            if (effect instanceof InnerShadow shadow) {
                Color color = mapColor(shadow.getColor());
                if (color == shadow.getColor()) {
                    return shadow;
                }
                InnerShadow mapped = new InnerShadow(
                        shadow.getBlurType(),
                        color,
                        shadow.getRadius(),
                        shadow.getChoke(),
                        shadow.getOffsetX(),
                        shadow.getOffsetY());
                mapped.setInput(shadow.getInput());
                return mapped;
            }
            return effect;
        }

        /// Maps one Color or gradient while leaving unrelated and fixed Paints unchanged.
        private @Nullable Paint mapPaint(@Nullable Paint paint) {
            if (paint instanceof Color color) {
                return mapColor(color);
            }
            if (paint instanceof LinearGradient gradient) {
                @Unmodifiable List<Stop> stops = mapStops(gradient.getStops());
                if (stops == gradient.getStops()) {
                    return gradient;
                }
                return new LinearGradient(
                        gradient.getStartX(), gradient.getStartY(),
                        gradient.getEndX(), gradient.getEndY(),
                        gradient.isProportional(), gradient.getCycleMethod(), stops);
            }
            if (paint instanceof RadialGradient gradient) {
                @Unmodifiable List<Stop> stops = mapStops(gradient.getStops());
                if (stops == gradient.getStops()) {
                    return gradient;
                }
                return new RadialGradient(
                        gradient.getFocusAngle(), gradient.getFocusDistance(),
                        gradient.getCenterX(), gradient.getCenterY(), gradient.getRadius(),
                        gradient.isProportional(), gradient.getCycleMethod(), stops);
            }
            return paint;
        }

        /// Maps gradient stop colors and reuses the original immutable list when nothing changed.
        private @Unmodifiable List<Stop> mapStops(@Unmodifiable List<Stop> stops) {
            List<Stop> mapped = new ArrayList<>(stops.size());
            boolean changed = false;
            for (Stop stop : stops) {
                Color color = mapColor(stop.getColor());
                changed |= color != stop.getColor();
                mapped.add(new Stop(stop.getOffset(), color));
            }
            return changed ? List.copyOf(mapped) : stops;
        }

        /// Maps RGB through the first matching palette role while preserving computed opacity.
        private Color mapColor(Color color) {
            for (ColorPair pair : colorPairs) {
                if (sameRgb(color, pair.baseline())) {
                    Color current = pair.current();
                    if (sameRgb(color, current)) {
                        return color;
                    }
                    return new Color(
                            current.getRed(), current.getGreen(), current.getBlue(), color.getOpacity());
                }
            }
            return color;
        }

        /// Reports whether two colors have the same CSS-serialized RGB channels.
        private static boolean sameRgb(Color first, Color second) {
            return Math.abs(first.getRed() - second.getRed()) <= COLOR_TOLERANCE
                    && Math.abs(first.getGreen() - second.getGreen()) <= COLOR_TOLERANCE
                    && Math.abs(first.getBlue() - second.getBlue()) <= COLOR_TOLERANCE;
        }

        /// Reproduces JavaFX's perceptual `derive(color, brightness)` color calculation.
        private static Color deriveColor(Color color, double brightness) {
            double baseBrightness = 0.3 * color.getRed()
                    + 0.59 * color.getGreen()
                    + 0.11 * color.getBlue();
            double adjusted = brightness;
            if (brightness > 0) {
                if (baseBrightness > 0.85) {
                    adjusted *= 1.6;
                } else if (baseBrightness > 0.6) {
                    adjusted = brightness;
                } else if (baseBrightness > 0.5) {
                    adjusted *= 0.9;
                } else if (baseBrightness > 0.4) {
                    adjusted *= 0.8;
                } else if (baseBrightness > 0.3) {
                    adjusted *= 0.7;
                } else {
                    adjusted *= 0.6;
                }
            } else if (baseBrightness < 0.2) {
                adjusted *= 0.6;
            }
            adjusted = clamp(adjusted, -1, 1);

            double saturation = color.getSaturation();
            double value = color.getBrightness();
            if (adjusted > 0) {
                saturation *= 1 - adjusted;
                value += (1 - value) * adjusted;
            } else {
                value *= adjusted + 1;
            }
            return Color.hsb(
                    (int) color.getHue(),
                    clamp(saturation, 0, 1),
                    clamp(value, 0, 1),
                    color.getOpacity());
        }

        /// Clamps one floating-point value to an inclusive range.
        private static double clamp(double value, double minimum, double maximum) {
            return Math.max(minimum, Math.min(maximum, value));
        }
    }

    /// Pairs one baseline RGB role with its current OpenPCL RGB value.
    @NotNullByDefault
    private record ColorPair(
            /// RGB source resolved by root CSS.
            Color baseline,
            /// RGB destination for the current rainbow frame.
            Color current) {
    }
}
