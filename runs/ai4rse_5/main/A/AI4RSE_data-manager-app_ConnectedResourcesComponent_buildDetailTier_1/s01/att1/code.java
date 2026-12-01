private Div buildDetailTier(ConnectedDatasetView view) {
  var row = createDetailRow();

  addCreators(row, view);
  addCommunity(row, view);
  addLinkedExperiment(row, view);
  addAttribution(row, view);

  return row;
}

private Div createDetailRow() {
  var row = new Div();
  row.addClassNames("flex-horizontal", "items-start");
  row.getStyle().set(
      "padding", "var(--lumo-space-m) var(--lumo-space-m)");
  row.getStyle().set("flex-wrap", "wrap");
  row.getStyle().set(
      "gap", "var(--lumo-space-m) var(--lumo-space-xl)");
  row.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
  row.getStyle().set("border-top", "2px solid var(--lumo-contrast-10pct)");
  return row;
}

private void addCreators(Div row, ConnectedDatasetView view) {
  List<String> creators = view.creators();
  if (creators != null && !creators.isEmpty()) {
    addDetailCellCreator(row, creators);
  }
}

private void addCommunity(Div row, ConnectedDatasetView view) {
  String community = view.community();
  if (community != null && !community.isBlank()) {
    addDetailCell(row, "Community", community);
  }
}

private void addLinkedExperiment(Div row, ConnectedDatasetView view) {
  if (view.experimentId() == null) {
    return;
  }

  String experimentName = view.experimentName() != null
      ? view.experimentName()
      : view.experimentId();

  addDetailCellComponent(
      row,
      "Linked Experiment",
      createExperimentComponent(view.experimentId(), experimentName));
}

private Component createExperimentComponent(
    String experimentId, String experimentName) {
  var projectId = context.projectId();

  if (projectId.isEmpty()) {
    var label = new Span(experimentName);
    label.addClassName("extra-small-body-text");
    return label;
  }

  var href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
      projectId.get().value(), experimentId);
  var anchor = new Anchor(href, experimentName);
  anchor.setTarget(AnchorTarget.BLANK);
  anchor.addClassName("extra-small-body-text");
  anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
  return anchor;
}

private void addAttribution(Div row, ConnectedDatasetView view) {
  String attribution = buildAttribution(view);
  if (attribution == null) {
    return;
  }

  var attributionCell = new Div();
  attributionCell.addClassName("extra-small-body-text");
  attributionCell.getStyle().set("color", SECONDARY_COLOR);
  attributionCell.getStyle().set("font-style", "italic");
  attributionCell.setText(attribution);
  row.add(attributionCell);
}

private String buildAttribution(ConnectedDatasetView view) {
  String connectedBy = view.connectedByDisplayName();
  boolean hasConnectedBy = connectedBy != null && !connectedBy.isBlank();
  LocalDate connectedOn = view.connectedOn() == null
      ? null
      : LocalDate.ofInstant(view.connectedOn(), ZoneOffset.UTC);

  if (!hasConnectedBy && connectedOn == null) {
    return null;
  }

  var attribution = new StringBuilder("connected");

  if (connectedOn != null) {
    attribution.append(" on ").append(connectedOn.format(DATE_FMT));
  }
  if (hasConnectedBy) {
    attribution.append(" by ").append(connectedBy);
  }

  return attribution.toString();
}