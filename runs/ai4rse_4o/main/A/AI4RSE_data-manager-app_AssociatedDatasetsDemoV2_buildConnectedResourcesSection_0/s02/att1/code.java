private Section buildConnectedResourcesSection() {
    Section section = createSection();
    section.setHeader(buildSectionHeader());
    section.setContent(buildSectionContent());
    return section;
}

private Section createSection() {
    return new Section.SectionBuilder().build();
}

private SectionHeader buildSectionHeader() {
    ActionBar actionBar = buildActionBar();
    SectionTitle title = new SectionTitle("Connected Resources");
    SectionNote note = new SectionNote("Datasets connected from InvenioRDM repositories. "
            + "High-priority properties are shown below. Expand a row for details.");
    SectionHeader header = new SectionHeader(title, actionBar, note);
    header.enableControls();
    return header;
}

private ActionBar buildActionBar() {
    connectButton = createButton("Connect Datasets", VaadinIcon.PLUS_CIRCLE, ButtonVariant.LUMO_PRIMARY, e -> openConnectSidebar());
    Button syncAllButton = createButton("Sync All", VaadinIcon.REFRESH, ButtonVariant.LUMO_TERTIARY, e -> syncAllResources());

    ActionBar actionBar = new ActionBar();
    actionBar.addButton(connectButton);
    actionBar.addButton(syncAllButton);
    return actionBar;
}

private Button createButton(String text, VaadinIcon icon, ButtonVariant variant, ComponentEventListener<ClickEvent<Button>> listener) {
    Button button = new Button(text, icon.create());
    button.addThemeVariants(variant);
    button.addClickListener(listener);
    return button;
}

private SectionContent buildSectionContent() {
    SectionContent content = new SectionContent();
    content.add(buildFilterBar());
    content.add(buildResourcesGrid());
    return content;
}

private Div buildFilterBar() {
    Div filterBar = new Div();
    filterBar.addClassNames("flex-horizontal", "gap-03", "items-center");
    filterBar.getStyle().set("margin-bottom", "var(--lumo-space-m)");

    Span filterLabel = createSpan("Show:", "normal-body-text", "font-weight", "500");

    accessFilter = createAccessFilter();
    Span countBadge = createSpan("", "extra-small-body-text", "color-secondary");
    countBadge.getStyle().set("margin-left", "auto");
    updateResourceCount(countBadge);

    filterBar.add(filterLabel, accessFilter, countBadge);
    return filterBar;
}

private RadioButtonGroup<String> createAccessFilter() {
    RadioButtonGroup<String> filter = new RadioButtonGroup<>();
    filter.setItems("All", "Public", "Restricted");
    filter.setValue("All");
    filter.addThemeVariants();
    filter.addValueChangeListener(e -> refreshResourcesGrid());
    return filter;
}

private Span createSpan(String text, String... classNames) {
    Span span = new Span(text);
    for (String className : classNames) {
        span.addClassName(className);
    }
    return span;
}

private Grid<ConnectedResource> buildResourcesGrid() {
    resourcesGrid = new Grid<>();
    resourcesGrid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
    resourcesGrid.setSelectionMode(SelectionMode.NONE);
    resourcesGrid.setWidthFull();
    resourcesGrid.setItemDetailsRenderer(buildDetailsRenderer());
    addGridColumns();
    refreshResourcesGrid();
    return resourcesGrid;
}

private ComponentRenderer<Div, ConnectedResource> buildDetailsRenderer() {
    return new ComponentRenderer<>(resource -> {
        Div detailPanel = createDetailPanel();
        Div detailsGrid = createDetailsGrid(resource);
        detailPanel.add(detailsGrid);
        return detailPanel;
    });
}

private Div createDetailPanel() {
    Div detailPanel = new Div();
    detailPanel.addClassNames("flex-vertical", "gap-03");
    detailPanel.getStyle().set("padding", "var(--lumo-space-s) var(--lumo-space-m)");
    detailPanel.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
    detailPanel.getStyle().set("border-radius", "var(--lumo-border-radius-m)");

    Span detailTitle = createSpan("Additional Information", "normal-body-text");
    detailTitle.getStyle().set("font-weight", "600");
    detailPanel.add(detailTitle);
    return detailPanel;
}

private Div createDetailsGrid(ConnectedResource resource) {
    Div detailsGrid = new Div();
    detailsGrid.addClassNames("flex-vertical", "gap-02");

    addDetailRow(detailsGrid, "Connected By", resource.connectedBy());
    addDetailRow(detailsGrid, "Resource Provider", resource.resourceProvider());
    addDetailRow(detailsGrid, "Creator", resource.creator());
    addDetailRow(detailsGrid, "Resource Type", resource.resourceType());
    addDetailRow(detailsGrid, "Community", resource.community() != null ? resource.community() : "—");
    addDetailRow(detailsGrid, "Linked Experiment", resource.linkedExperiment() != null ? resource.linkedExperiment() : "—");

    return detailsGrid;
}

private void addGridColumns() {
    resourcesGrid.addComponentColumn(this::buildTitleColumn).setHeader("Title").setFlexGrow(3).setKey("title");
    resourcesGrid.addComponentColumn(this::buildPidColumn).setHeader("PID / DOI").setAutoWidth(true).setFlexGrow(1).setKey("pid");
    resourcesGrid.addComponentColumn(this::buildAccessStatusColumn).setHeader("Access Status").setAutoWidth(true).setFlexGrow(0).setKey("access");
    resourcesGrid.addColumn(ConnectedResource::version).setHeader("Version").setAutoWidth(true).setKey("version");
    resourcesGrid.addComponentColumn(this::buildAccessLinkColumn).setHeader("Access Link").setAutoWidth(true).setKey("accessLink");
    resourcesGrid.addComponentColumn(this::buildPublicationDateColumn).setHeader("Published").setAutoWidth(true).setKey("publicationDate");
    resourcesGrid.addComponentColumn(this::buildActionsColumn).setHeader("Actions").setAutoWidth(true).setKey("actions");
}

private Div buildTitleColumn(ConnectedResource resource) {
    Div wrapper = new Div();
    wrapper.addClassNames("flex-vertical", "gap-01");

    Span titleSpan = createSpan(resource.title(), "normal-body-text");
    titleSpan.getStyle().set("font-weight", "500");
    wrapper.add(titleSpan);

    if (resource.updateAvailable()) {
        wrapper.add(buildUpdateHint(resource));
    }
    return wrapper;
}

private Div buildUpdateHint(ConnectedResource resource) {
    Div updateHint = new Div();
    updateHint.addClassNames("inline-flex", "gap-01");
    updateHint.getStyle().set("padding", "var(--lumo-space-xxs) var(--lumo-space-s)");
    updateHint.getStyle().set("border-radius", "var(--lumo-border-radius-m)");
    updateHint.getStyle().set("background-color", "var(--lumo-warning-color-10pct)");
    updateHint.getStyle().set("border", "1px solid var(--lumo-warning-color)");
    updateHint.getStyle().set("cursor", "pointer");

    Icon exclamationIcon = VaadinIcon.EXCLAMATION_CIRCLE_O.create();
    exclamationIcon.getStyle().set("color", "var(--lumo-warning-color)");
    exclamationIcon.getStyle().set("font-size", "var(--lumo-icon-size-s)");

    Span hintText = createSpan("New version available — sync to update", "extra-small-body-text");
    hintText.getStyle().set("color", "var(--lumo-warning-color)");
    hintText.getStyle().set("font-weight", "500");

    updateHint.add(exclamationIcon, hintText);
    updateHint.addClickListener(e -> syncSingleResource(resource));
    return updateHint;
}

private Anchor buildPidColumn(ConnectedResource resource) {
    String pidUrl = resource.pid().startsWith("http") ? resource.pid() : "https://doi.org/" + resource.pid();
    Anchor anchor = new Anchor(pidUrl, resource.pid());
    anchor.setTarget(AnchorTarget.BLANK);
    anchor.addClassName("extra-small-body-text");
    return anchor;
}

private Component buildAccessStatusColumn(ConnectedResource resource) {
    return buildAccessStatusBadge(resource);
}

private Component buildAccessLinkColumn(ConnectedResource resource) {
    if (resource.accessLink() != null && !resource.accessLink().isBlank()) {
        Anchor link = new Anchor(resource.accessLink(), "Open ↗");
        link.setTarget(AnchorTarget.BLANK);
        link.addClassName("extra-small-body-text");
        return link;
    }
    return new Span("—");
}

private Span buildPublicationDateColumn(ConnectedResource resource) {
    return new Span(resource.publicationDate().format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)));
}

private Div buildActionsColumn(ConnectedResource resource) {
    Button syncBtn = createSyncButton(resource);
    Button removeBtn = createRemoveButton(resource);

    Div wrapper = new Div();
    wrapper.addClassNames("flex-horizontal", "gap-01");
    wrapper.add(syncBtn, removeBtn);
    return wrapper;
}

private Button createSyncButton(ConnectedResource resource) {
    Button syncBtn = new Button(VaadinIcon.REFRESH.create());
    if (resource.updateAvailable()) {
        syncBtn.getStyle().set("color", "var(--lumo-warning-color)");
        syncBtn.setTooltipText("New version available on " + resource.resourceProvider() + ". Click to update this connection.");
    } else {
        syncBtn.setTooltipText("Check " + resource.resourceProvider() + " for updates.");
    }
    syncBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    syncBtn.getStyle().set("padding", "var(--lumo-space-s)");
    syncBtn.addClickListener(e -> syncSingleResource(resource));
    return syncBtn;
}

private Button createRemoveButton(ConnectedResource resource) {
    Button removeBtn = new Button(VaadinIcon.TRASH.create());
    removeBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
    removeBtn.setTooltipText("Remove connection");
    removeBtn.getStyle().set("padding", "var(--lumo-space-s)");
    removeBtn.addClickListener(e -> confirmRemoveResource(resource));
    return removeBtn;
}