protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();

    if (xAxis == null || yAxis == null) {
        return;
    }

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());

    double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());
    double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());

    double xmin = xAxis.getLowerBound();
    double xmax = xAxis.getUpperBound();
    double ymin = yAxis.getLowerBound();
    double ymax = yAxis.getUpperBound();

    double xxmin = xAxis.valueToJava2D(xmin, area, getDomainAxisEdge());
    double xxmax = xAxis.valueToJava2D(xmax, area, getDomainAxisEdge());
    double yymin = yAxis.valueToJava2D(ymin, area, getRangeAxisEdge());
    double yymax = yAxis.valueToJava2D(ymax, area, getRangeAxisEdge());

    Rectangle2D[] r = new Rectangle2D[4];
    boolean somethingToDraw = false;

    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            double min1 = (i % 2 == 0) ? Math.min(yymin, yy) : Math.min(yymax, yy);
            double min2 = ((i / 2) % 2 == 0) ? Math.min(xxmin, xx) : Math.min(xx, xxmax);
            double abs1 = (i % 2 == 0) ? Math.abs(yy - yymin) : Math.abs(yy - yymax);
            double abs2 = ((i / 2) % 2 == 0) ? Math.abs(xx - xxmin) : Math.abs(xx - xxmax);

            if ((i % 2 == 0 && x > xmin || i % 2 != 0 && x < xmax) && ((i / 2) % 2 == 0 && y < ymax || (i / 2) % 2 != 0 && y > ymin)) {
                if (this.orientation == PlotOrientation.HORIZONTAL) {
                    r[i] = new Rectangle2D.Double(min1, min2, abs1, abs2);
                } else {
                    r[i] = new Rectangle2D.Double(min2, min1, abs2, abs1);
                }
                somethingToDraw = true;
            }
        }
    }

    if (somethingToDraw) {
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getBackgroundAlpha()));

        for (int i = 0; i < 4; i++) {
            if (this.quadrantPaint[i] != null && r[i] != null) {
                g2.setPaint(this.quadrantPaint[i]);
                g2.fill(r[i]);
            }
        }
        g2.setComposite(originalComposite);
    }
}