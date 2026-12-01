private void handleNegativeValue(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double y1, double[] stack1, double xx1, double y0, double xxLeft, double[] adjStackLeft, double[] stackLeft, GeneralPath left, double y2, double xxRight, double[] adjStackRight, double[] stackRight, GeneralPath right) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge1);

    if (y0 >= 0.0) {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.closePath(); // replaced clone() with closePath()
    } else {
        double yleft = (y0 + y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.lineTo((float) xxLeft, transYLeft);
        left.closePath();
    }

    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge1);
    if (y2 >= 0.0) {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    } else {
        double yright = (y1 + y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transYRight);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    }
}