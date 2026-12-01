private Div buildDetailTier(ConnectedDatasetView view) {
    var row = createStyledRow();
    
    addCreatorCell(row, view.creators());
    addCommunityCell(row, view.community());
    addExperimentCell(row, view);
    addAttributionCell(row, view);
    
    return row;
}

private Div createStyledRow() {
    var row = new Div();
    row.addClassNames("flex-horizontal", "items-start");
    row.getStyle().set("padding", "var(--lumo-space-m) var(--lumo-space-m)");
    row.getStyle().set("flex-wrap", "wrap");
    row.getStyle().set("gap", "var(--lumo-space-m) var(--lumo-space-xl)");
    row.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
    row.getStyle().set("border-top", "2px solid var(--lumo-contrast-10pct)");
    return row;
}

private void addCreatorCell(Div row, List<String> creators) {
    if (creators != null && !creators.isEmpty()) {
        addDetailCellCreator(row, creators);
    }
}

private void addCommunityCell(Div row, String community) {
    if (community != null && !community.isBlank()) {
        addDetailCell(row, "Community", community);
    }
}

private void addExperimentCell(Div row, ConnectedDatasetView view) {
    if (view.experimentId() != null) {
        String expName = view.experimentName() != null ? 
            view.experimentName() : view.experimentId();
        Component experimentComponent = createExperimentComponent(expName, view.experimentId());
        addDetailCellComponent(row, "Linked Experiment", experimentComponent);
    }
}

private Component createExperimentComponent(String expName, String experimentId) {
    Component experimentComponent;
    if (context.projectId().isPresent()) {
        var href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
            context.projectId().get().value(), experimentId);
        var anchor = new Anchor(href, expName);
        anchor.setTarget(AnchorTarget.BLANK);
        anchor.addClassName("extra-small-body-text");
        anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
        experimentComponent = anchor;
    } else {
        experimentComponent = new Span(expName);
        experimentComponent.addClassName("extra-small-body-text");
    }
    return experimentComponent;
}

private void addAttributionCell(Div row, ConnectedDatasetView view) {
    String connectedBy = view.connectedByDisplayName();
    LocalDate connectedOn = view.connectedOn() != null
        ? LocalDate.ofInstant(view.connectedOn(), ZoneOffset.UTC)
        : null;
        
    String attributionText = buildAttributionText(connectedBy, connectedOn);
    if (!attributionText.isEmpty()) {
        var attribCell = createAttributionCell(attributionText);
        row.add(attribCell);
    }
}

private String buildAttributionText(String connectedBy, LocalDate connectedOn) {
    if ((connectedBy != null && !connectedBy.isBlank()) && connectedOn != null) {
        return "connected on " + connectedOn.format(DATE_FMT) + " by " + connectedBy;
    } else if (connectedBy != null && !connectedBy.isBlank()) {
        return "connected by " + connectedBy;
    } else if (connectedOn != null) {
        return "connected on " + connectedOn.format(DATE_FMT);
    }
    return "";
}

private Div createAttributionCell(String text) {
    var attribCell = new Div();
    attribCell.addClassName("extra-small-body-text");
    attribCell.getStyle().set("color", SECONDARY_COLOR);
    attribCell.getStyle().set("font-style", "italic");
    attribCell.setText(text);
    return attribCell;
}