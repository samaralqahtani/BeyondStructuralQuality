```java
public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    Rectangle2D originalPlotArea = adjustPlotArea(plotArea, info);
    Shape savedClip = saveClip(g2, plotArea);

    PiePlotState state = initialiseDrawing(g2, plotArea, info);
    PieDataset dataset = getDataset();

    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleEmptyDataset(g2, plotArea, savedClip);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        handleTooManyElements(g2, plotArea);
        return;
    }

    if (isCircular()) {
        plotArea = adjustPlotAreaForCircular(plotArea);
    }

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.size() == 0) {
        return;
    }

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    ArrayList arcList = generateArcList(dataset, totalValue, plotArea);

    Shape oldClip = g2.getClip();
    Area[] pieAreas = generatePieAreas(plotArea);

    drawBottomCircle(g2, plotArea, arcList);
    drawSides(g2, arcList, pieAreas, plotArea);

    g2.setClip(oldClip);

    drawTopSections(g2, arcList, sectionKeys, info, plotArea);
    drawLabels(g2, sectionKeys, totalValue, originalPlotArea, state.getLinkArea(), state);

    g2.setClip(savedClip);
    drawOutline(g2, originalPlotArea);
}

private Rectangle2D adjustPlotArea(Rectangle2D plotArea, PlotRenderingInfo info) {
    Rectangle