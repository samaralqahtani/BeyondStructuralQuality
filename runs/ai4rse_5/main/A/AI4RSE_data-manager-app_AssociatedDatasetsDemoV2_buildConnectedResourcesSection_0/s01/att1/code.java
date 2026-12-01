private static final DateTimeFormatter PUBLICATION_DATE_FORMAT =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

private Section buildConnectedResourcesSection() {
  var section = new Section.SectionBuilder().build();
  section.setHeader(createConnectedResourcesHeader());

  var content = new SectionContent();
  content.add(createResourceFilterBar());

  resourcesGrid = createResourcesGrid();
  refreshResourcesGrid();

  content.add(resourcesGrid);
  section.setContent(content);
  return section;
}

private SectionHeader createConnectedResourcesHeader() {
  var header = new SectionHeader(
      new SectionTitle("Connected Resources"),
      createResourceActionBar(),
      new SectionNote(
          "Datasets connected from InvenioRDM repositories. "
              + "High-priority properties are shown below. Expand a row for details."));
  header.enableControls();
  return header;
}

private ActionBar createResourceActionBar() {
  connectButton = createActionButton(
      "Connect Datasets",
      VaadinIcon.PLUS_CIRCLE.create(),
      ButtonVariant.LUMO_PRIMARY,
      this::openConnectSidebar);

  var syncAllButton = createActionButton(
      "Sync All",
      VaadinIcon.REFRESH.create(),
      ButtonVariant.LUMO_TERTIARY,
      this::syncAllResources);

  var actionBar = new ActionBar();
  actionBar.addButton(connectButton);
  actionBar.addButton(syncAllButton);
  return actionBar;
}

private Button createActionButton(
    String label,
    Icon icon,
    ButtonVariant variant,
    Runnable action) {

  var button = new Button(label, icon);
  button.addThemeVariants(variant);
  button.addClickListener(event -> action.run());
  return button;
}

private Div createResourceFilterBar() {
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

private Grid<ConnectedResource> createResourcesGrid() {
  var grid = new Grid<ConnectedResource>();
  grid.addThemeVariants(
      GridVariant.LUMO_COMPACT,
      GridVariant.LUMO_ROW_STRIPES);
  grid.setSelectionMode(SelectionMode.NONE);
  grid.setWidthFull();
  grid.setItemDetailsRenderer(new ComponentRenderer<>(this::createResourceDetails));

  addResourceColumns(grid);
  return grid;
}

private void addResourceColumns(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(this::createTitleCell)
      .setHeader("Title")
      .setFlexGrow(3)
      .setKey("title");

  grid.addComponentColumn(this::createPidLink)
      .setHeader("PID / DOI")
      .setAutoWidth(true)
      .setFlexGrow(1)
      .setKey("pid");

  grid.addComponentColumn(this::buildAccessStatusBadge)
      .setHeader("Access Status")
      .setAutoWidth(true)
      .setFlexGrow(0)
      .setKey("access");

  grid.addColumn(ConnectedResource::version)
      .setHeader("Version")
      .setAutoWidth(true)
      .setKey("version");

  grid.addComponentColumn(this::createAccessLink)
      .setHeader("Access Link")
      .setAutoWidth(true)
      .setKey("accessLink");

  grid.addComponentColumn(this::createPublicationDate)
      .setHeader("Published")
      .setAutoWidth(true)
      .setKey("publicationDate");

  grid.addComponentColumn(this::createActionsCell)
      .setHeader("Actions")
      .setAutoWidth(true)
      .setKey("actions");
}

private Div createResourceDetails(ConnectedResource resource) {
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

private Div createTitleCell(ConnectedResource resource) {
  var wrapper = new Div();
  wrapper.addClassNames("flex-vertical", "gap-01");

  var title = new Span(resource.title());
  title.addClassName("normal-body-text");
  title.getStyle().set("font-weight", "500");
  wrapper.add(title);

  if (resource.updateAvailable()) {
    wrapper.add(createUpdateHint(resource));
  }

  return wrapper;
}

private Div createUpdateHint(ConnectedResource resource) {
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

  var message = new Span("New version available — sync to update");
  message.addClassName("extra-small-body-text");
  message.getStyle()
      .set("color", "var(--lumo-warning-color)")
      .set("font-weight", "500");

  updateHint.add(icon, message);
  updateHint.addClickListener(event -> syncSingleResource(resource));
  return updateHint;
}

private Anchor createPidLink(ConnectedResource resource) {
  var pid = resource.pid();
  var href = pid.startsWith("http") ? pid : "https://doi.org/" + pid;

  var link = new Anchor(href, pid);
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private Component createAccessLink(ConnectedResource resource) {
  var accessLink = resource.accessLink();
  if (accessLink == null || accessLink.isBlank()) {
    return new Span("—");
  }

  var link = new Anchor(accessLink, "Open ↗");
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private Span createPublicationDate(ConnectedResource resource) {
  return new Span(resource.publicationDate().format(PUBLICATION_DATE_FORMAT));
}

private Div createActionsCell(ConnectedResource resource) {
  var wrapper = new Div();
  wrapper.addClassNames("flex-horizontal", "gap-01");
  wrapper.add(createSyncButton(resource), createRemoveButton(resource));
  return wrapper;
}

private Button createSyncButton(ConnectedResource resource) {
  var button = new Button(VaadinIcon.REFRESH.create());
  button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
  button.getStyle().set("padding", "var(--lumo-space-s)");
  button.setTooltipText(createSyncTooltip(resource));
  button.addClickListener(event -> syncSingleResource(resource));

  if (resource.updateAvailable()) {
    button.getStyle().set("color", "var(--lumo-warning-color)");
  }

  return button;
}

private String createSyncTooltip(ConnectedResource resource) {
  if (resource.updateAvailable()) {
    return "New version available on "
        + resource.resourceProvider()
        + ". Click to update this connection.";
  }

  return "Check " + resource.resourceProvider() + " for updates.";
}

private Button createRemoveButton(ConnectedResource resource) {
  var button = new Button(VaadinIcon.TRASH.create());
  button.addThemeVariants(
      ButtonVariant.LUMO_ERROR,
      ButtonVariant.LUMO_TERTIARY);
  button.setTooltipText("Remove connection");
  button.getStyle().set("padding", "var(--lumo-space-s)");
  button.addClickListener(event -> confirmRemoveResource(resource));
  return button;
}

private String valueOrDash(String value) {
  return value != null ? value : "—";
}