public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    adjustForInsets(plotArea);
    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    setPlotAndDataArea(info, plotArea);
    drawBackgroundAndClip(g2, plotArea);

    double gapHorizontal = calculateGapHorizontal(plotArea);
    double gapVertical = calculateGapVertical(plotArea);

    drawInterior(g2, plotArea);

    double[] linkParameters = calculateLinkParameters(plotArea, gapHorizontal, gapVertical);
    PiePlotState state = initialise(g2, plotArea, this, null, info);

    setLinkAndExplodedPieArea(state, linkParameters);
    drawLinkArea(g2, state);

    setPieArea(state, linkParameters);
    checkDataSource(g2, plotArea);

    if (isCircular()) {
        adjustForCircular(plotArea);
    }

    List sectionKeys = getSectionKeys();
    if (sectionKeys.size() == 0) {
        return;
    }

    double[] arcParameters = calculateArcParameters(plotArea);
    drawBottomCircle(g2, arcParameters, sectionKeys);

    drawSides(g2, arcParameters, sectionKeys, pieArea, front, back);

    g2.setClip(oldClip);
    drawTopSections(g2, arcParameters, sectionKeys, info);

    List keys = getDataset().getKeys();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(), originalPlotArea.getY(),
            originalPlotArea.getWidth(), originalPlotArea.getHeight()
                    - depth);
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea,
                linkArea, state);
    } else {
        drawLabels(g2, keys, totalValue, adjustedPlotArea, linkArea,
                state);
    }

    g2.setClip(savedClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, originalPlotArea);
}