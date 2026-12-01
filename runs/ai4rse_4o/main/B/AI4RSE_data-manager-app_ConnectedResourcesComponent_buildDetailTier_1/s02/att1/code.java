private Div buildDetailTier(ConnectedDatasetView view) {
    var row = createStyledRow();

    addCreatorsDetail(row, view.creators());
    addCommunityDetail(row, view.community());
    addLinkedExperimentDetail(row, view);
    addAttributionDetail(row, view.connectedByDisplayName(), view.connectedOn());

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

private void addCreatorsDetail(Div row, List<String> creators) {
    if (creators != null && !creators.isEmpty()) {
        addDetailCellCreator(row, creators);
    }
}

private void addCommunityDetail(Div row, String community) {
    if (community != null && !community.isBlank()) {
        addDetailCell(row, "Community", community);
    }
}

private void addLinkedExperimentDetail(Div row, ConnectedDatasetView view) {
    if (view.experimentId() != null) {
        String expName = view.experimentName() != null ? view.experimentName() : view.experimentId();
        Component experimentComponent = createExperimentComponent(view, expName);
        addDetailCellComponent(row, "Linked Experiment", experimentComponent);
    }
}

private Component createExperimentComponent(ConnectedDatasetView view, String expName) {
    if (context.projectId().isPresent()) {
        var href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
            context.projectId().get().value(), view.experimentId());
        var anchor = new Anchor(href, expName);
        anchor.setTarget(AnchorTarget.BLANK);
        anchor.addClassName("extra-small-body-text");
        anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
        return anchor;
    } else {
        var span = new Span(expName);
        span.addClassName("extra-small-body-text");
        return span;
    }
}

private void addAttributionDetail(Div row, String connectedBy, Instant connectedOnInstant) {
    LocalDate connectedOn = connectedOnInstant != null
        ? LocalDate.ofInstant(connectedOnInstant, ZoneOffset.UTC)
        : null;

    if ((connectedBy != null && !connectedBy.isBlank()) || connectedOn != null) {
        var attribCell = createAttributionCell(connectedBy, connectedOn);
        row.add(attribCell);
    }
}

private Div createAttributionCell(String connectedBy, LocalDate connectedOn) {
    var attribCell = new Div();
    attribCell.addClassName("extra-small-body-text");
    attribCell.getStyle().set("color", SECONDARY_COLOR);
    attribCell.getStyle().set("font-style", "italic");

    if (connectedBy != null && !connectedBy.isBlank() && connectedOn != null) {
        attribCell.setText("connected on " + connectedOn.format(DATE_FMT) + " by " + connectedBy);
    } else if (connectedBy != null && !connectedBy.isBlank()) {
        attribCell.setText("connected by " + connectedBy);
    } else if (connectedOn != null) {
        attribCell.setText("connected on " + connectedOn.format(DATE_FMT));
    }

    return attribCell;
}