public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    adjustForInsets(plotArea);
    setPlotAndDataArea(info, plotArea);
    drawBackgroundAndClip(g2, plotArea);
    adjustPlotArea(plotArea);
    PiePlotState state = initialisePlotState(g2, plotArea, info);
    setLinkAndExplodedPieArea(state, plotArea);
    PieDataset dataset = getDataset();

    if (isDatasetEmpty(dataset)) {
        drawNoDataMessage(g2, plotArea);
        resetClipAndDrawOutline(g2, plotArea);
        return;
    }

    if (isTooManyElements(dataset, plotArea)) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    adjustPlotAreaForCircular(plotArea);
    List sectionKeys = dataset.getKeys();

    if (sectionKeys.isEmpty()) {
        return;
    }

    drawPieChart(g2, plotArea, dataset, sectionKeys, state, info);
    drawLabels(g2, dataset, plotArea, state);
    resetClipAndDrawOutline(g2, plotArea);
}