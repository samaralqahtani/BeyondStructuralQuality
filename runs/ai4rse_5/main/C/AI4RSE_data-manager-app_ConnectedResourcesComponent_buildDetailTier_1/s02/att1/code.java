private Div buildDetailTier(ConnectedDatasetView view) {
  var row = createDetailRow();

  addCreators(row, view.creators());
  addCommunity(row, view.community());
  addLinkedExperiment(row, view);
  addAttribution(row, view);

  return row;
}

private Div createDetailRow() {
  var row = new Div();
  row.addClassNames("flex-horizontal", "items-start");
  row.getStyle()
      .set("padding", "var(--lumo-space-m)")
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
  String experimentId = view.experimentId();
  if (experimentId == null) {
    return;
  }

  String experimentName = view.experimentName() != null
      ? view.experimentName()
      : experimentId;

  addDetailCellComponent(
      row,
      "Linked Experiment",
      createExperimentComponent(experimentId, experimentName));
}

private Component createExperimentComponent(
    String experimentId,
    String experimentName) {
  Component component;

  if (context.projectId().isPresent()) {
    var projectId = context.projectId().get().value();
    var href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
        projectId, experimentId);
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
  String connectedBy = view.connectedByDisplayName();
  LocalDate connectedOn = view.connectedOn() == null
      ? null
      : LocalDate.ofInstant(view.connectedOn(), ZoneOffset.UTC);

  if (!hasText(connectedBy) && connectedOn == null) {
    return;
  }

  var attribution = new StringBuilder("connected");
  if (connectedOn != null) {
    attribution.append(" on ").append(connectedOn.format(DATE_FMT));
  }
  if (hasText(connectedBy)) {
    attribution.append(" by ").append(connectedBy);
  }

  var cell = new Div();
  cell.addClassName("extra-small-body-text");
  cell.getStyle()
      .set("color", SECONDARY_COLOR)
      .set("font-style", "italic");
  cell.setText(attribution.toString());
  row.add(cell);
}

private boolean hasText(String value) {
  return value != null && !value.isBlank();
}