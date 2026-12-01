private static final DateTimeFormatter PUBLICATION_DATE_FORMAT =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

private Section buildConnectedResourcesSection() {
  var section = new Section.SectionBuilder().build();
  var content = new SectionContent();

  section.setHeader(buildConnectedResourcesHeader());
  content.add(buildAccessFilterBar());

  resourcesGrid = buildResourcesGrid();
  refreshResourcesGrid();

  content.add(resourcesGrid);
  section.setContent(content);
  return section;
}

private SectionHeader buildConnectedResourcesHeader() {
  connectButton = createButton(
      "Connect Datasets",
      VaadinIcon.PLUS_CIRCLE,
      ButtonVariant.LUMO_PRIMARY,
      this::openConnectSidebar);

  var syncAllButton = createButton(
      "Sync All",
      VaadinIcon.REFRESH,
      ButtonVariant.LUMO_TERTIARY,
      this::syncAllResources);

  var actionBar = new ActionBar();
  actionBar.addButton(connectButton);
  actionBar.addButton(syncAllButton);

  var header = new SectionHeader(
      new SectionTitle("Connected Resources"),
      actionBar,
      new SectionNote(
          "Datasets connected from InvenioRDM repositories. "
              + "High-priority properties are shown below. Expand a row for details."));
  header.enableControls();
  return header;
}

private Button createButton(
    String label,
    VaadinIcon icon,
    ButtonVariant variant,
    Runnable action) {

  var button = new Button(label, icon.create());
  button.addThemeVariants(variant);
  button.addClickListener(event -> action.run());
  return button;
}

private Div buildAccessFilterBar() {
  var filterBar = new Div();
  filterBar.addClassNames("flex-horizontal", "gap-03", "items-center");
  filterBar.getStyle().set("margin-bottom", "var(--lumo-space-m)");

  var filterLabel = new Span("Show:");
  filterLabel.addClassName("normal-body-text");
  filterLabel.getStyle().set("font-weight", "500");

  accessFilter = new RadioButtonGroup<>();
  accessFilter.setItems("All", "Public", "Restricted");
  accessFilter.setValue("All");
  accessFilter.addValueChangeListener(event -> refreshResourcesGrid());

  var countBadge = new Span();
  countBadge.addClassNames("extra-small-body-text", "color-secondary");
  countBadge.getStyle().set("margin-left", "auto");
  updateResourceCount(countBadge);

  filterBar.add(filterLabel, accessFilter, countBadge);
  return filterBar;
}

private Grid<ConnectedResource> buildResourcesGrid() {
  var grid = new Grid<ConnectedResource>();
  grid.addThemeVariants(
      GridVariant.LUMO_COMPACT,
      GridVariant.LUMO_ROW_STRIPES);
  grid.setSelectionMode(SelectionMode.NONE);
  grid.setWidthFull();
  grid.setItemDetailsRenderer(new ComponentRenderer<>(this::buildResourceDetails));

  addTitleColumn(grid);
  addPidColumn(grid);
  addAccessStatusColumn(grid);
  addVersionColumn(grid);
  addAccessLinkColumn(grid);
  addPublicationDateColumn(grid);
  addActionsColumn(grid);

  return grid;
}

private Div buildResourceDetails(ConnectedResource resource) {
  var detailPanel = new Div();
  detailPanel.addClassNames("flex-vertical", "gap-03");
  detailPanel.getStyle()
      .set("padding", "var(--lumo-space-s) var(--lumo-space-m)")
      .set("background-color", "var(--lumo-contrast-5pct)")
      .set("border-radius", "var(--lumo-border-radius-m)");

  var detailTitle = new Span("Additional Information");
  detailTitle.addClassName("normal-body-text");
  detailTitle.getStyle().set("font-weight", "600");

  var detailsGrid = new Div();
  detailsGrid.addClassNames("flex-vertical", "gap-02");
  addDetailRow(detailsGrid, "Connected By", resource.connectedBy());
  addDetailRow(detailsGrid, "Resource Provider", resource.resourceProvider());
  addDetailRow(detailsGrid, "Creator", resource.creator());
  addDetailRow(detailsGrid, "Resource Type", resource.resourceType());
  addDetailRow(detailsGrid, "Community", valueOrDash(resource.community()));
  addDetailRow(
      detailsGrid,
      "Linked Experiment",
      valueOrDash(resource.linkedExperiment()));

  detailPanel.add(detailTitle, detailsGrid);
  return detailPanel;
}

private String valueOrDash(String value) {
  return value == null || value.isBlank() ? "—" : value;
}

private void addTitleColumn(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(this::buildTitleCell)
      .setHeader("Title")
      .setFlexGrow(3)
      .setKey("title");
}

private Div buildTitleCell(ConnectedResource resource) {
  var wrapper = new Div();
  wrapper.addClassNames("flex-vertical", "gap-01");

  var title = new Span(resource.title());
  title.addClassName("normal-body-text");
  title.getStyle().set("font-weight", "500");
  wrapper.add(title);

  if (resource.updateAvailable()) {
    wrapper.add(buildUpdateHint(resource));
  }

  return wrapper;
}

private Div buildUpdateHint(ConnectedResource resource) {
  var updateHint = new Div();
  updateHint.getStyle()
      .set("display", "inline-flex")
      .set("align-items", "center")
      .set("gap", "var(--lumo-space-xs)")
      .set("padding", "var(--lumo-space-xxs) var(--lumo-space-s)")
      .set("border-radius", "var(--lumo-border-radius-m)")
      .set("background-color", "var(--lumo-warning-color-10pct)")
      .set("border", "1px solid var(--lumo-warning-color)")
      .set("cursor", "pointer");

  var icon = VaadinIcon.EXCLAMATION_CIRCLE_O.create();
  icon.getStyle()
      .set("color", "var(--lumo-warning-color)")
      .set("font-size", "var(--lumo-icon-size-s)");

  var text = new Span("New version available — sync to update");
  text.addClassName("extra-small-body-text");
  text.getStyle()
      .set("color", "var(--lumo-warning-color)")
      .set("font-weight", "500");

  updateHint.add(icon, text);
  updateHint.addClickListener(event -> syncSingleResource(resource));
  return updateHint;
}

private void addPidColumn(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(this::buildPidLink)
      .setHeader("PID / DOI")
      .setAutoWidth(true)
      .setFlexGrow(1)
      .setKey("pid");
}

private Anchor buildPidLink(ConnectedResource resource) {
  var pid = resource.pid();
  var href = pid.startsWith("http") ? pid : "https://doi.org/" + pid;

  var link = new Anchor(href, pid);
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private void addAccessStatusColumn(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(this::buildAccessStatusBadge)
      .setHeader("Access Status")
      .setAutoWidth(true)
      .setFlexGrow(0)
      .setKey("access");
}

private void addVersionColumn(Grid<ConnectedResource> grid) {
  grid.addColumn(ConnectedResource::version)
      .setHeader("Version")
      .setAutoWidth(true)
      .setKey("version");
}

private void addAccessLinkColumn(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(this::buildAccessLink)
      .setHeader("Access Link")
      .setAutoWidth(true)
      .setKey("accessLink");
}

private Component buildAccessLink(ConnectedResource resource) {
  if (resource.accessLink() == null || resource.accessLink().isBlank()) {
    return new Span("—");
  }

  var link = new Anchor(resource.accessLink(), "Open ↗");
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private void addPublicationDateColumn(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(resource ->
          new Span(PUBLICATION_DATE_FORMAT.format(resource.publicationDate())))
      .setHeader("Published")
      .setAutoWidth(true)
      .setKey("publicationDate");
}

private void addActionsColumn(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(this::buildResourceActions)
      .setHeader("Actions")
      .setAutoWidth(true)
      .setKey("actions");
}

private Div buildResourceActions(ConnectedResource resource) {
  var actions = new Div();
  actions.addClassNames("flex-horizontal", "gap-01");
  actions.add(
      buildSyncButton(resource),
      buildRemoveButton(resource));
  return actions;
}

private Button buildSyncButton(ConnectedResource resource) {
  var button = new Button(VaadinIcon.REFRESH.create());
  button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
  button.getStyle().set("padding", "var(--lumo-space-s)");
  button.addClickListener(event -> syncSingleResource(resource));

  if (resource.updateAvailable()) {
    button.getStyle().set("color", "var(--lumo-warning-color)");
    button.setTooltipText(
        "New version available on "
            + resource.resourceProvider()
            + ". Click to update this connection.");
  } else {
    button.setTooltipText(
        "Check " + resource.resourceProvider() + " for updates.");
  }

  return button;
}

private Button buildRemoveButton(ConnectedResource resource) {
  var button = new Button(VaadinIcon.TRASH.create());
  button.addThemeVariants(
      ButtonVariant.LUMO_ERROR,
      ButtonVariant.LUMO_TERTIARY);
  button.setTooltipText("Remove connection");
  button.getStyle().set("padding", "var(--lumo-space-s)");
  button.addClickListener(event -> confirmRemoveResource(resource));
  return button;
}