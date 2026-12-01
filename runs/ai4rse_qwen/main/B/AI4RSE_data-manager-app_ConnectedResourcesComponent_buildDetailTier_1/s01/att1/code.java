private Div buildDetailTier(ConnectedDatasetView view) {
    var row = new Div();
    row.addClassNames("flex-horizontal", "items-start");
    row.getStyle().set("padding",
        "var(--lumo-space-m) var(--lumo-space-m)");
    row.getStyle().set("flex-wrap", "wrap");
    row.getStyle().set("gap", "var(--lumo-space-m) var(--lumo-space-xl)");
    row.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
    row.getStyle().set("border-top", "2px solid var(--lumo-contrast-10pct)");

    // Add creator information
    List<String> creators = view.creators();
    if (creators != null && !creators.isEmpty()) {
        addDetailCellCreator(row, creators);
    }

    // Add community information
    String community = view.community();
    if (community != null && !community.isBlank()) {
        addDetailCell(row, "Community", community);
    }

    // Add linked experiment information
    if (view.experimentId() != null) {
        addLinkedExperimentCell(row, view);
    }

    // Add attribution information
    addAttributionCell(row, view);

    return row;
}

private void addLinkedExperimentCell(Div row, ConnectedDatasetView view) {
    String expName = view.experimentName() != null ? view.experimentName() : view.experimentId();
    Component experimentComponent;
    
    if (context.projectId().isPresent()) {
        var href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
            context.projectId().get().value(), view.experimentId());
        var anchor = new Anchor(href, expName);
        anchor.setTarget(AnchorTarget.BLANK);
        anchor.addClassName("extra-small-body-text");
        anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
        experimentComponent = anchor;
    } else {
        experimentComponent = new Span(expName);
        experimentComponent.addClassName("extra-small-body-text");
    }
    
    addDetailCellComponent(row, "Linked Experiment", experimentComponent);
}

private void addAttributionCell(Div row, ConnectedDatasetView view) {
    String connectedBy = view.connectedByDisplayName();
    LocalDate connectedOn = view.connectedOn() != null
        ? LocalDate.ofInstant(view.connectedOn(), ZoneOffset.UTC)
        : null;

    String attributionText = buildAttributionText(connectedBy, connectedOn);
    
    if (!attributionText.isEmpty()) {
        var attribCell = new Div();
        attribCell.addClassName("extra-small-body-text");
        attribCell.getStyle().set("color", SECONDARY_COLOR);
        attribCell.getStyle().set("font-style", "italic");
        attribCell.setText(attributionText);
        row.add(attribCell);
    }
}

private String buildAttributionText(String connectedBy, LocalDate connectedOn) {
    boolean hasConnectedBy = connectedBy != null && !connectedBy.isBlank();
    boolean hasConnectedOn = connectedOn != null;
    
    if (hasConnectedBy && hasConnectedOn) {
        return "connected on " + connectedOn.format(DATE_FMT) + " by " + connectedBy;
    } else if (hasConnectedBy) {
        return "connected by " + connectedBy;
    } else if (hasConnectedOn) {
        return "connected on " + connectedOn.format(DATE_FMT);
    }
    
    return "";
}