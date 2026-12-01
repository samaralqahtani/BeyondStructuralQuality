private Div buildDetailTier(ConnectedDatasetView view) {
  var row = createDetailTierRow();

  addCreators(row, view.creators());
  addCommunity(row, view.community());
  addLinkedExperiment(row, view);
  addAttribution(row, view);

  return row;
}

private Div createDetailTierRow() {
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

private void addCreators(Div row, List<String> creators) {
  if (creators != null && !creators.isEmpty()) {
    addDetailCellCreator(row, creators);
  }
}

private void addCommunity(Div row, String community) {
  if (hasText(community)) {
    addDetailCell(row, "Community", community);
  }
}

private void addLinkedExperiment(Div row, ConnectedDatasetView view) {
  var experimentId = view.experimentId();
  if (experimentId == null) {
    return;
  }

  var experimentName = hasText(view.experimentName())
      ? view.experimentName()
      : experimentId;

  addDetailCellComponent(
      row,
      "Linked Experiment",
      createExperimentComponent(experimentId, experimentName));
}

private Component createExperimentComponent(
    String experimentId, String experimentName) {
  var projectId = context.projectId();
  Component component;

  if (projectId.isPresent()) {
    var href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
        projectId.get().value(), experimentId);
    var anchor = new Anchor(href, experimentName);
    anchor.setTarget(AnchorTarget.BLANK);
    anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
    component = anchor;
  } else {
    component = new Span(experimentName);
  }

  component.addClassName("extra-small-body-text");
  return component;
}

private void addAttribution(Div row, ConnectedDatasetView view) {
  var attribution = buildAttribution(view);
  if (attribution == null) {
    return;
  }

  var attributionCell = new Div();
  attributionCell.addClassName("extra-small-body-text");
  attributionCell.getStyle()
      .set("color", SECONDARY_COLOR)
      .set("font-style", "italic");
  attributionCell.setText(attribution);
  row.add(attributionCell);
}

private String buildAttribution(ConnectedDatasetView view) {
  var connectedBy = view.connectedByDisplayName();
  var connectedOn = view.connectedOn() == null
      ? null
      : LocalDate.ofInstant(view.connectedOn(), ZoneOffset.UTC);

  if (connectedOn != null && hasText(connectedBy)) {
    return "connected on %s by %s".formatted(
        connectedOn.format(DATE_FMT), connectedBy);
  }
  if (connectedOn != null) {
    return "connected on " + connectedOn.format(DATE_FMT);
  }
  if (hasText(connectedBy)) {
    return "connected by " + connectedBy;
  }
  return null;
}

private boolean hasText(String value) {
  return value != null && !value.isBlank();
}