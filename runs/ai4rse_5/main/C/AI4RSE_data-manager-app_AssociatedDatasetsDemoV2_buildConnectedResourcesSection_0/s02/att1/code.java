private static final DateTimeFormatter PUBLICATION_DATE_FORMAT =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

private Section buildConnectedResourcesSection() {
  var section = new Section.SectionBuilder().build();
  section.setHeader(buildConnectedResourcesHeader());

  var content = new SectionContent();
  content.add(buildResourcesFilterBar());

  resourcesGrid = buildResourcesGrid();
  refreshResourcesGrid();

  content.add(resourcesGrid);
  section.setContent(content);
  return section;
}

private SectionHeader buildConnectedResourcesHeader() {
  connectButton = createActionButton(
      "Connect Datasets",
      VaadinIcon.PLUS_CIRCLE,
      ButtonVariant.LUMO_PRIMARY,
      this::openConnectSidebar);

  var syncAllButton = createActionButton(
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

private Button createActionButton(
    String label,
    VaadinIcon icon,
    ButtonVariant variant,
    Runnable action) {
  var button = new Button(label, icon.create());
  button.addThemeVariants(variant);
  button.addClickListener(event -> action.run());
  return button;
}

private Div buildResourcesFilterBar() {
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
  grid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
  grid.setSelectionMode(SelectionMode.NONE);
  grid.setWidthFull();
  grid.setItemDetailsRenderer(new ComponentRenderer<>(this::buildResourceDetails));

  addResourceColumns(grid);
  return grid;
}

private void addResourceColumns(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(this::buildResourceTitle)
      .setHeader("Title")
      .setFlexGrow(3)
      .setKey("title");

  grid.addComponentColumn(this::buildPidLink)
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

  grid.addComponentColumn(this::buildAccessLink)
      .setHeader("Access Link")
      .setAutoWidth(true)
      .setKey("accessLink");

  grid.addComponentColumn(this::buildPublicationDate)
      .setHeader("Published")
      .setAutoWidth(true)
      .setKey("publicationDate");

  grid.addComponentColumn(this::buildResourceActions)
      .setHeader("Actions")
      .setAutoWidth(true)
      .setKey("actions");
}

private Component buildResourceDetails(ConnectedResource resource) {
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
  addDetailRow(detailsGrid, "Community", valueOrPlaceholder(resource.community()));
  addDetailRow(
      detailsGrid,
      "Linked Experiment",
      valueOrPlaceholder(resource.linkedExperiment()));

  detailPanel.add(detailTitle, detailsGrid);
  return detailPanel;
}

private String valueOrPlaceholder(String value) {
  return value == null || value.isBlank() ? "—" : value;
}

private Component buildResourceTitle(ConnectedResource resource) {
  var wrapper = new Div();
  wrapper.addClassNames("flex-vertical", "gap-01");

  var title = new Span(resource.title());
  title.addClassName("normal-body-text");
  title.getStyle().set("font-weight", "500");
  wrapper.add(title);

  if (resource.updateAvailable()) {
    wrapper.add(buildUpdateAvailableHint(resource));
  }
  return wrapper;
}

private Component buildUpdateAvailableHint(ConnectedResource resource) {
  var hint = new Div();
  hint.getStyle()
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

  hint.add(icon, text);
  hint.addClickListener(event -> syncSingleResource(resource));
  return hint;
}

private Component buildPidLink(ConnectedResource resource) {
  var pid = resource.pid();
  var target = pid.startsWith("http") ? pid : "https://doi.org/" + pid;

  var link = new Anchor(target, pid);
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private Component buildAccessLink(ConnectedResource resource) {
  var accessLink = resource.accessLink();
  if (accessLink == null || accessLink.isBlank()) {
    return new Span("—");
  }

  var link = new Anchor(accessLink, "Open ↗");
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private Component buildPublicationDate(ConnectedResource resource) {
  return new Span(resource.publicationDate().format(PUBLICATION_DATE_FORMAT));
}

private Component buildResourceActions(ConnectedResource resource) {
  var wrapper = new Div();
  wrapper.addClassNames("flex-horizontal", "gap-01");
  wrapper.add(createSyncButton(resource), createRemoveButton(resource));
  return wrapper;
}

private Button createSyncButton(ConnectedResource resource) {
  var button = createIconButton(
      VaadinIcon.REFRESH,
      ButtonVariant.LUMO_TERTIARY,
      () -> syncSingleResource(resource));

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

private Button createRemoveButton(ConnectedResource resource) {
  var button = createIconButton(
      VaadinIcon.TRASH,
      ButtonVariant.LUMO_TERTIARY,
      () -> confirmRemoveResource(resource));
  button.addThemeVariants(ButtonVariant.LUMO_ERROR);
  button.setTooltipText("Remove connection");
  return button;
}

private Button createIconButton(
    VaadinIcon icon,
    ButtonVariant variant,
    Runnable action) {
  var button = new Button(icon.create());
  button.addThemeVariants(variant);
  button.getStyle().set("padding", "var(--lumo-space-s)");
  button.addClickListener(event -> action.run());
  return button;
}