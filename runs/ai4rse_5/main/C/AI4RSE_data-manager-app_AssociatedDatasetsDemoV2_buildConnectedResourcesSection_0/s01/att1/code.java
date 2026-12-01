private static final DateTimeFormatter PUBLICATION_DATE_FORMATTER =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

private Section buildConnectedResourcesSection() {
  var section = new Section.SectionBuilder().build();
  section.setHeader(buildConnectedResourcesHeader());

  var content = new SectionContent();
  content.add(buildResourceFilterBar());

  resourcesGrid = buildResourcesGrid();
  refreshResourcesGrid();

  content.add(resourcesGrid);
  section.setContent(content);
  return section;
}

private SectionHeader buildConnectedResourcesHeader() {
  connectButton = createConnectButton();

  var actionBar = new ActionBar();
  actionBar.addButton(connectButton);
  actionBar.addButton(createSyncAllButton());

  var header = new SectionHeader(
      new SectionTitle("Connected Resources"),
      actionBar,
      new SectionNote(
          "Datasets connected from InvenioRDM repositories. "
              + "High-priority properties are shown below. Expand a row for details."));
  header.enableControls();
  return header;
}

private Button createConnectButton() {
  var button = new Button("Connect Datasets", VaadinIcon.PLUS_CIRCLE.create());
  button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
  button.addClickListener(event -> openConnectSidebar());
  return button;
}

private Button createSyncAllButton() {
  var button = new Button("Sync All", VaadinIcon.REFRESH.create());
  button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
  button.addClickListener(event -> syncAllResources());
  return button;
}

private Div buildResourceFilterBar() {
  var filterBar = new Div();
  filterBar.addClassNames("flex-horizontal", "gap-03", "items-center");
  filterBar.getStyle().set("margin-bottom", "var(--lumo-space-m)");

  var countBadge = new Span();
  countBadge.addClassNames("extra-small-body-text", "color-secondary");
  countBadge.getStyle().set("margin-left", "auto");
  updateResourceCount(countBadge);

  filterBar.add(createFilterLabel(), createAccessFilter(), countBadge);
  return filterBar;
}

private Span createFilterLabel() {
  var label = new Span("Show:");
  label.addClassName("normal-body-text");
  label.getStyle().set("font-weight", "500");
  return label;
}

private RadioButtonGroup<String> createAccessFilter() {
  accessFilter = new RadioButtonGroup<>();
  accessFilter.setItems("All", "Public", "Restricted");
  accessFilter.setValue("All");
  accessFilter.addValueChangeListener(event -> refreshResourcesGrid());
  return accessFilter;
}

private Grid<ConnectedResource> buildResourcesGrid() {
  var grid = new Grid<ConnectedResource>();
  grid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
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
  detailPanel.getStyle().set("padding", "var(--lumo-space-s) var(--lumo-space-m)");
  detailPanel.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
  detailPanel.getStyle().set("border-radius", "var(--lumo-border-radius-m)");

  var title = new Span("Additional Information");
  title.addClassName("normal-body-text");
  title.getStyle().set("font-weight", "600");

  var details = new Div();
  details.addClassNames("flex-vertical", "gap-02");
  addDetailRow(details, "Connected By", resource.connectedBy());
  addDetailRow(details, "Resource Provider", resource.resourceProvider());
  addDetailRow(details, "Creator", resource.creator());
  addDetailRow(details, "Resource Type", resource.resourceType());
  addDetailRow(details, "Community", displayValue(resource.community()));
  addDetailRow(details, "Linked Experiment", displayValue(resource.linkedExperiment()));

  detailPanel.add(title, details);
  return detailPanel;
}

private String displayValue(String value) {
  return value == null ? "—" : value;
}

private void addTitleColumn(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(this::buildResourceTitle)
      .setHeader("Title")
      .setFlexGrow(3)
      .setKey("title");
}

private Div buildResourceTitle(ConnectedResource resource) {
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

private Div buildUpdateAvailableHint(ConnectedResource resource) {
  var hint = new Div();
  hint.getStyle().set("display", "inline-flex");
  hint.getStyle().set("align-items", "center");
  hint.getStyle().set("gap", "var(--lumo-space-xs)");
  hint.getStyle().set("padding", "var(--lumo-space-xxs) var(--lumo-space-s)");
  hint.getStyle().set("border-radius", "var(--lumo-border-radius-m)");
  hint.getStyle().set("background-color", "var(--lumo-warning-color-10pct)");
  hint.getStyle().set("border", "1px solid var(--lumo-warning-color)");
  hint.getStyle().set("cursor", "pointer");
  hint.addClickListener(event -> syncSingleResource(resource));

  var icon = VaadinIcon.EXCLAMATION_CIRCLE_O.create();
  icon.getStyle().set("color", "var(--lumo-warning-color)");
  icon.getStyle().set("font-size", "var(--lumo-icon-size-s)");

  var text = new Span("New version available — sync to update");
  text.addClassName("extra-small-body-text");
  text.getStyle().set("color", "var(--lumo-warning-color)");
  text.getStyle().set("font-weight", "500");

  hint.add(icon, text);
  return hint;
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
  var target = pid.startsWith("http") ? pid : "https://doi.org/" + pid;

  var link = new Anchor(target, pid);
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
  var accessLink = resource.accessLink();
  if (accessLink == null || accessLink.isBlank()) {
    return new Span("—");
  }

  var link = new Anchor(accessLink, "Open ↗");
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private void addPublicationDateColumn(Grid<ConnectedResource> grid) {
  grid.addComponentColumn(resource ->
          new Span(PUBLICATION_DATE_FORMATTER.format(resource.publicationDate())))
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
  actions.add(createResourceSyncButton(resource), createResourceRemoveButton(resource));
  return actions;
}

private Button createResourceSyncButton(ConnectedResource resource) {
  var button = new Button(VaadinIcon.REFRESH.create());
  button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
  button.getStyle().set("padding", "var(--lumo-space-s)");
  button.setTooltipText(buildSyncTooltip(resource));
  button.addClickListener(event -> syncSingleResource(resource));

  if (resource.updateAvailable()) {
    button.getStyle().set("color", "var(--lumo-warning-color)");
  }

  return button;
}

private String buildSyncTooltip(ConnectedResource resource) {
  if (resource.updateAvailable()) {
    return "New version available on " + resource.resourceProvider()
        + ". Click to update this connection.";
  }
  return "Check " + resource.resourceProvider() + " for updates.";
}

private Button createResourceRemoveButton(ConnectedResource resource) {
  var button = new Button(VaadinIcon.TRASH.create());
  button.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
  button.setTooltipText("Remove connection");
  button.getStyle().set("padding", "var(--lumo-space-s)");
  button.addClickListener(event -> confirmRemoveResource(resource));
  return button;
}