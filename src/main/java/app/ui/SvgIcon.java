package app.ui;

import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Lightweight JavaFX renderer for the application's simple SVG icon assets.
 * The shapes remain vector-based at runtime and take their color from CSS.
 */
public final class SvgIcon extends Region {

    private static final Pattern SAFE_ICON_NAME = Pattern.compile("[a-z0-9-]+");
    private static final double DEFAULT_SIZE = 16.0;

    private final Group vector = new Group();
    private String icon;
    private double iconSize = DEFAULT_SIZE;
    private double viewBoxX;
    private double viewBoxY;
    private double viewBoxWidth = 24.0;
    private double viewBoxHeight = 24.0;

    public SvgIcon() {
        getStyleClass().add("svg-icon");
        setMouseTransparent(true);
        setFocusTraversable(false);
        getChildren().add(vector);
    }

    public SvgIcon(String icon, double iconSize) {
        this();
        setIconSize(iconSize);
        setIcon(icon);
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        String normalized = icon == null ? "" : icon.trim().toLowerCase(Locale.ROOT);
        if (!SAFE_ICON_NAME.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid SVG icon name: " + icon);
        }
        this.icon = normalized;
        loadSvg("/icons/" + normalized + ".svg");
        requestLayout();
    }

    public double getIconSize() {
        return iconSize;
    }

    public void setIconSize(double iconSize) {
        if (!Double.isFinite(iconSize) || iconSize <= 0) {
            throw new IllegalArgumentException("Icon size must be a positive finite number");
        }
        this.iconSize = iconSize;
        requestLayout();
    }

    private void loadSvg(String resourcePath) {
        try (InputStream input = SvgIcon.class.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IllegalArgumentException("SVG icon resource not found: " + resourcePath);
            }

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setExpandEntityReferences(false);
            factory.setXIncludeAware(false);

            Document document = factory.newDocumentBuilder().parse(input);
            Element svg = document.getDocumentElement();
            readViewBox(svg.getAttribute("viewBox"));

            vector.getChildren().clear();
            addSvgChildren(svg, inherited(svg, "fill", "black"), inherited(svg, "stroke", "none"));
            if (vector.getChildren().isEmpty()) {
                throw new IllegalArgumentException("SVG icon contains no supported shapes: " + resourcePath);
            }
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Could not load SVG icon: " + resourcePath, exception);
        }
    }

    private void readViewBox(String viewBox) {
        String[] values = viewBox == null ? new String[0] : viewBox.trim().split("[\\s,]+");
        if (values.length != 4) {
            throw new IllegalArgumentException("SVG icon must define a four-value viewBox");
        }
        viewBoxX = Double.parseDouble(values[0]);
        viewBoxY = Double.parseDouble(values[1]);
        viewBoxWidth = Double.parseDouble(values[2]);
        viewBoxHeight = Double.parseDouble(values[3]);
        if (viewBoxWidth <= 0 || viewBoxHeight <= 0) {
            throw new IllegalArgumentException("SVG icon viewBox dimensions must be positive");
        }
    }

    private void addSvgChildren(Element parent, String inheritedFill, String inheritedStroke) {
        NodeList children = parent.getChildNodes();
        for (int index = 0; index < children.getLength(); index++) {
            org.w3c.dom.Node child = children.item(index);
            if (!(child instanceof Element element)) {
                continue;
            }

            String fill = inherited(element, "fill", inheritedFill);
            String stroke = inherited(element, "stroke", inheritedStroke);
            switch (element.getTagName()) {
                case "path" -> addPath(element, fill, stroke);
                case "circle" -> addCircle(element, fill, stroke);
                case "g" -> addSvgChildren(element, fill, stroke);
                default -> {
                    // Metadata and definitions are intentionally ignored for UI icons.
                }
            }
        }
    }

    private void addPath(Element element, String fill, String stroke) {
        SVGPath path = new SVGPath();
        path.setContent(element.getAttribute("d"));
        styleShape(path, element, fill, stroke);
        vector.getChildren().add(path);
    }

    private void addCircle(Element element, String fill, String stroke) {
        Circle circle = new Circle(
            number(element, "cx", 0),
            number(element, "cy", 0),
            number(element, "r", 0)
        );
        styleShape(circle, element, fill, stroke);
        vector.getChildren().add(circle);
    }

    private void styleShape(Shape shape, Element element, String fill, String stroke) {
        if (isVisiblePaint(fill)) {
            shape.setFill(Color.BLACK);
            shape.getStyleClass().add("svg-icon-fill");
        } else {
            shape.setFill(Color.TRANSPARENT);
        }

        if (isVisiblePaint(stroke)) {
            shape.setStroke(Color.BLACK);
            shape.setStrokeWidth(number(element, "stroke-width", 1.0));
            shape.setStrokeLineCap(lineCap(inherited(element, "stroke-linecap", "round")));
            shape.setStrokeLineJoin(lineJoin(inherited(element, "stroke-linejoin", "round")));
            shape.getStyleClass().add("svg-icon-stroke");
        }
    }

    private static boolean isVisiblePaint(String value) {
        return value != null && !value.isBlank() && !"none".equalsIgnoreCase(value);
    }

    private static String inherited(Element element, String attribute, String fallback) {
        String value = element.getAttribute(attribute);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static double number(Element element, String attribute, double fallback) {
        String value = element.getAttribute(attribute);
        return value == null || value.isBlank() ? fallback : Double.parseDouble(value);
    }

    private static StrokeLineCap lineCap(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "round" -> StrokeLineCap.ROUND;
            case "square" -> StrokeLineCap.SQUARE;
            default -> StrokeLineCap.BUTT;
        };
    }

    private static StrokeLineJoin lineJoin(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "round" -> StrokeLineJoin.ROUND;
            case "bevel" -> StrokeLineJoin.BEVEL;
            default -> StrokeLineJoin.MITER;
        };
    }

    @Override
    protected double computeMinWidth(double height) {
        return iconSize;
    }

    @Override
    protected double computeMinHeight(double width) {
        return iconSize;
    }

    @Override
    protected double computePrefWidth(double height) {
        return iconSize;
    }

    @Override
    protected double computePrefHeight(double width) {
        return iconSize;
    }

    @Override
    protected double computeMaxWidth(double height) {
        return iconSize;
    }

    @Override
    protected double computeMaxHeight(double width) {
        return iconSize;
    }

    @Override
    protected void layoutChildren() {
        if (vector.getChildren().isEmpty()) {
            return;
        }

        double width = getWidth() > 0 ? getWidth() : iconSize;
        double height = getHeight() > 0 ? getHeight() : iconSize;
        double scale = Math.min(width / viewBoxWidth, height / viewBoxHeight);
        vector.getTransforms().setAll(new Scale(scale, scale, 0, 0));
        vector.setLayoutX((width - viewBoxWidth * scale) / 2.0 - viewBoxX * scale);
        vector.setLayoutY((height - viewBoxHeight * scale) / 2.0 - viewBoxY * scale);
    }

    /** Visible for focused rendering tests. */
    int renderedShapeCount() {
        return vector.getChildren().size();
    }

    /** Visible for focused rendering tests. */
    Bounds renderedBounds() {
        return vector.getBoundsInLocal();
    }
}
