private Div buildDetailTier(ConnectedDatasetView view) {
    var row = createStyledRow();
    
    // Add creator cell if available
    List<String> creators = view.creators();
    if (creators != null && !creators.isEmpty()) {
        addDetailCellCreator(row, creators);
    }

    // Add community cell if available
    String community = view.community();
    if (community != null && !community.isBlank()) {
        addDetailCell(row, "Community", community);
    }

    // Add linked experiment cell if available
    if (view.experimentId() != null) {
        addLinkedExperimentCell(row, view);
    }

    // Add attribution cell
    addAttributionCell(row, view);

    return row;
}

private Div createStyledRow() {
    var row = new Div();
    row.addClassNames("flex-horizontal", "items-start");
    row.getStyle()
        .set("padding", "var(--lumo-space-m) var(--lumo-space-m)")
        .set("flex-wrap", "wrap")
        .set("gap", "var(--lumo-space-m) var(--lumo-space-xl)")
        .set("background-color", "var(--lumo-contrast-5pct)")
        .set("border-top", "2px solid var(--lumo-contrast-10pct)");
    return row;
}

private void addLinkedExperimentCell(Div row, ConnectedDatasetView view) {
    String expName = view.experimentName() != null ? 
        view.experimentName() : view.experimentId();
    
    Component experimentComponent = context.projectId().isPresent() ? 
        createExperimentAnchor(view, expName) : 
        createExperimentSpan(expName);
        
    addDetailCellComponent(row, "Linked Experiment", experimentComponent);
}

private Anchor createExperimentAnchor(ConnectedDatasetView view, String expName) {
    var href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
        context.projectId().get().value(), view.experimentId());
    var anchor = new Anchor(href, expName);
    anchor.setTarget(AnchorTarget.BLANK);
    anchor.addClassName("extra-small-body-text");
    anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
    return anchor;
}

private Span createExperimentSpan(String expName) {
    var span = new Span(expName);
    span.addClassName("extra-small-body-text");
    return span;
}

private void addAttributionCell(Div row, ConnectedDatasetView view) {
    String connectedBy = view.connectedByDisplayName();
    LocalDate connectedOn = view.connectedOn() != null ?
        LocalDate.ofInstant(view.connectedOn(), ZoneOffset.UTC) : null;

    if (connectedBy == null || connectedBy.isBlank()) {
        if (connectedOn != null) {
            row.add(createAttributionDiv("connected on " + connectedOn.format(DATE_FMT)));
        }
        return;
    }

    if (connectedOn != null) {
        row.add(createAttributionDiv("connected on " + 
            connectedOn.format(DATE_FMT) + " by " + connectedBy));
    } else {
        row.add(createAttributionDiv("connected by " + connectedBy));
    }
}

private Div createAttributionDiv(String text) {
    var attribCell = new Div();
    attribCell.addClassName("extra-small-body-text");
    attribCell.getStyle()
        .set("color", SECONDARY_COLOR)
        .set("font-style", "italic");
    attribCell.setText(text);
    return attribCell;
}