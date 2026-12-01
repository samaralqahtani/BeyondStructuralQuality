private Div buildDetailTier(ConnectedDatasetView view) {
    Div row = createStyledRow();

    addCreatorsDetail(view, row);
    addCommunityDetail(view, row);
    addLinkedExperimentDetail(view, row);
    addAttributionDetail(view, row);

    return row;
}

private Div createStyledRow() {
    Div row = new Div();
    row.addClassNames("flex-horizontal", "items-start");
    row.getStyle().set("padding", "var(--lumo-space-m) var(--lumo-space-m)");
    row.getStyle().set("flex-wrap", "wrap");
    row.getStyle().set("gap", "var(--lumo-space-m) var(--lumo-space-xl)");
    row.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
    row.getStyle().set("border-top", "2px solid var(--lumo-contrast-10pct)");
    return row;
}

private void addCreatorsDetail(ConnectedDatasetView view, Div row) {
    List<String> creators = view.creators();
    if (creators != null && !creators.isEmpty()) {
        addDetailCellCreator(row, creators);
    }
}

private void addCommunityDetail(ConnectedDatasetView view, Div row) {
    String community = view.community();
    if (community != null && !community.isBlank()) {
        addDetailCell(row, "Community", community);
    }
}

private void addLinkedExperimentDetail(ConnectedDatasetView view, Div row) {
    if (view.experimentId() != null) {
        String expName = view.experimentName() != null ? view.experimentName() : view.experimentId();
        Component experimentComponent = createExperimentComponent(view, expName);
        addDetailCellComponent(row, "Linked Experiment", experimentComponent);
    }
}

private Component createExperimentComponent(ConnectedDatasetView view, String expName) {
    if (context.projectId().isPresent()) {
        String href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
            context.projectId().get().value(), view.experimentId());
        Anchor anchor = new Anchor(href, expName);
        anchor.setTarget(AnchorTarget.BLANK);
        anchor.addClassName("extra-small-body-text");
        anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
        return anchor;
    } else {
        Span span = new Span(expName);
        span.addClassName("extra-small-body-text");
        return span;
    }
}

private void addAttributionDetail(ConnectedDatasetView view, Div row) {
    String connectedBy = view.connectedByDisplayName();
    LocalDate connectedOn = view.connectedOn() != null
        ? LocalDate.ofInstant(view.connectedOn(), ZoneOffset.UTC)
        : null;

    if (connectedBy != null && !connectedBy.isBlank() && connectedOn != null) {
        row.add(createAttributionCell("connected on " + connectedOn.format(DATE_FMT) + " by " + connectedBy));
    } else if (connectedBy != null && !connectedBy.isBlank()) {
        row.add(createAttributionCell("connected by " + connectedBy));
    } else if (connectedOn != null) {
        row.add(createAttributionCell("connected on " + connectedOn.format(DATE_FMT)));
    }
}

private Div createAttributionCell(String text) {
    Div attribCell = new Div();
    attribCell.addClassName("extra-small-body-text");
    attribCell.getStyle().set("color", SECONDARY_COLOR);
    attribCell.getStyle().set("font-style", "italic");
    attribCell.setText(text);
    return attribCell;
}