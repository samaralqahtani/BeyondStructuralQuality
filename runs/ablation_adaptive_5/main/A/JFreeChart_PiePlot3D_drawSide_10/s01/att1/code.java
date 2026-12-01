protected void drawSide(Graphics2D g2,
                        Rectangle2D plotArea,
                        Arc2D arc,
                        Area front,
                        Area back,
                        Paint paint,
                        Paint outlinePaint,
                        Stroke outlineStroke,
                        boolean drawFront,
                        boolean drawBack) {

    Paint sidePaint = getDarkerSides() && paint instanceof Color
            ? ((Color) paint).darker()
            : paint;

    g2.setStroke(outlineStroke);

    SideDrawingContext context = new SideDrawingContext(
            g2, plotArea, arc, front, back, sidePaint, outlinePaint,
            drawFront, drawBack);

    double extent = arc.getAngleExtent();
    double start = arc.getAngleStart();
    double end = start + extent;

    if (extent < 0.0) {
        drawClockwiseSide(context, start, end, extent);
    } else if (extent > 0.0) {
        drawAnticlockwiseSide(context, start, end, extent);
    }
}

private void drawClockwiseSide(SideDrawingContext context,
                               double start,
                               double end,
                               double extent) {
    if (isAngleAtFront(start)) {
        drawClockwiseFromFront(context, end, extent);
    } else {
        drawClockwiseFromBack(context, end, extent);
    }
}

private void drawClockwiseFromFront(SideDrawingContext context,
                                    double end,
                                    double extent) {
    if (isAngleAtBack(end)) {
        context.renderBack(context.leftToEnd(context.back));
        context.renderFront(context.leftToStart(context.front));
        return;
    }

    if (extent > -180.0) {
        context.renderFront(context.endToStart(context.front));
        return;
    }

    Area leftFront = context.leftToStart(context.front);
    Area rightFront = context.endToRight(context.front);
    context.renderTogether(
            context.drawFront, leftFront, rightFront,
            context.drawBack, context.back);
}

private void drawClockwiseFromBack(SideDrawingContext context,
                                   double end,
                                   double extent) {
    if (isAngleAtFront(end)) {
        context.renderBack(context.startToRight(context.back));
        context.renderFront(context.endToRight(context.front));
        return;
    }

    if (extent > -180.0) {
        context.renderBack(context.startToEnd(context.back));
        return;
    }

    Area rightBack = context.startToRight(context.back);
    Area leftBack = context.leftToEnd(context.back);
    context.renderTogether(
            context.drawBack, rightBack, leftBack,
            context.drawFront, context.front);
}

private void drawAnticlockwiseSide(SideDrawingContext context,
                                   double start,
                                   double end,
                                   double extent) {
    if (isAngleAtFront(start)) {
        drawAnticlockwiseFromFront(context, end, extent);
    } else {
        drawAnticlockwiseFromBack(context, end, extent);
    }
}

private void drawAnticlockwiseFromFront(SideDrawingContext context,
                                        double end,
                                        double extent) {
    if (isAngleAtBack(end)) {
        context.renderBack(context.endToRight(context.back));
        context.renderFront(context.startToRight(context.front));
        return;
    }

    if (extent < 180.0) {
        context.renderFront(context.startToEnd(context.front));
        return;
    }

    Area rightFront = context.startToRight(context.front);
    Area leftFront = context.leftToEnd(context.front);
    context.renderTogether(
            context.drawFront, rightFront, leftFront,
            context.drawBack, context.back);
}

private void drawAnticlockwiseFromBack(SideDrawingContext context,
                                       double end,
                                       double extent) {
    if (isAngleAtFront(end)) {
        context.renderBack(context.leftToStart(context.back));
        context.renderFront(context.leftToEnd(context.front));
        return;
    }

    if (extent < 180.0) {
        context.renderBack(context.endToStart(context.back));
        return;
    }

    Area leftBack = context.startToLeft(context.back);
    Area rightBack = context.endToRight(context.back);
    context.renderTogether(
            context.drawBack, leftBack, rightBack,
            context.drawFront, context.front);
}

private static final class SideDrawingContext {

    private final Graphics2D graphics;
    private final Rectangle2D plotArea;
    private final Area front;
    private final Area back;
    private final Paint fillPaint;
    private final Paint outlinePaint;
    private final boolean drawFront;
    private final boolean drawBack;
    private final double startX;
    private final double endX;

    private SideDrawingContext(Graphics2D graphics,
                               Rectangle2D plotArea,
                               Arc2D arc,
                               Area front,
                               Area back,
                               Paint fillPaint,
                               Paint outlinePaint,
                               boolean drawFront,
                               boolean drawBack) {
        this.graphics = graphics;
        this.plotArea = plotArea;
        this.front = front;
        this.back = back;
        this.fillPaint = fillPaint;
        this.outlinePaint = outlinePaint;
        this.drawFront = drawFront;
        this.drawBack = drawBack;
        this.startX = arc.getStartPoint().getX();
        this.endX = arc.getEndPoint().getX();
    }

    private Area leftToStart(Area clippingArea) {
        return createArea(plotArea.getX(),
                startX - plotArea.getX(), clippingArea);
    }

    private Area leftToEnd(Area clippingArea) {
        return createArea(plotArea.getX(),
                endX - plotArea.getX(), clippingArea);
    }

    private Area startToRight(Area clippingArea) {
        return createArea(startX,
                plotArea.getMaxX() - startX, clippingArea);
    }

    private Area endToRight(Area clippingArea) {
        return createArea(endX,
                plotArea.getMaxX() - endX, clippingArea);
    }

    private Area startToEnd(Area clippingArea) {
        return createArea(startX, endX - startX, clippingArea);
    }

    private Area endToStart(Area clippingArea) {
        return createArea(endX, startX - endX, clippingArea);
    }

    private Area startToLeft(Area clippingArea) {
        return createArea(startX,
                plotArea.getX() - startX, clippingArea);
    }

    private Area createArea(double x, double width, Area clippingArea) {
        Area side = new Area(new Rectangle2D.Double(
                x, plotArea.getY(), width, plotArea.getHeight()));
        side.intersect(clippingArea);
        return side;
    }

    private void renderFront(Area area) {
        render(drawFront, area);
    }

    private void renderBack(Area area) {
        render(drawBack, area);
    }

    private void render(boolean enabled, Area area) {
        if (!enabled) {
            return;
        }

        graphics.setPaint(fillPaint);
        graphics.fill(area);
        graphics.setPaint(outlinePaint);
        graphics.draw(area);
    }

    private void renderTogether(boolean firstEnabled,
                                Area firstArea,
                                Area secondArea,
                                boolean thirdEnabled,
                                Area thirdArea) {
        graphics.setPaint(fillPaint);
        if (firstEnabled) {
            graphics.fill(firstArea);
            graphics.fill(secondArea);
        }
        if (thirdEnabled) {
            graphics.fill(thirdArea);
        }

        graphics.setPaint(outlinePaint);
        if (firstEnabled) {
            graphics.draw(firstArea);
            graphics.draw(secondArea);
        }
        if (thirdEnabled) {
            graphics.draw(thirdArea);
        }
    }
}