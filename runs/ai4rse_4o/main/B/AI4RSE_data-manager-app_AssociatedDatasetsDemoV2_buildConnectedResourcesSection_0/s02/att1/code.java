private Section buildConnectedResourcesSection() {
    Section section = createSectionWithHeader();
    SectionContent content = new SectionContent();

    content.add(createFilterBar());
    content.add(createResourcesGrid());

    section.setContent(content);
    return section;
}

private Section createSectionWithHeader() {
    connectButton = createButton("Connect Datasets", VaadinIcon.PLUS_CIRCLE, ButtonVariant.LUMO_PRIMARY, this::openConnectSidebar);
    Button syncAllButton = createButton("Sync All", VaadinIcon.REFRESH, ButtonVariant.LUMO_TERTIARY, this::syncAllResources);

    ActionBar actionBar = new ActionBar();
    actionBar.addButton(connectButton);
    actionBar.addButton(syncAllButton);

    SectionHeader header = new SectionHeader(
        new SectionTitle("Connected Resources"),
        actionBar,
        new SectionNote("Datasets connected from InvenioRDM repositories. "
            + "High-priority properties are shown below. Expand a row for details.")
    );
    header.enableControls();

    return new Section.SectionBuilder().header(header).build();
}

private Div createFilterBar() {
    Div filterBar = new Div();
    filterBar.addClassNames("flex-horizontal", "gap-03", "items-center");
    filterBar.getStyle().set("margin-bottom", "var(--lumo-space-m)");

    Span filterLabel = createSpan("Show:", "normal-body-text", "500");
    accessFilter = createAccessFilter();
    Span countBadge = createSpan("", "extra-small-body-text", "color-secondary");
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

private Grid<ConnectedResource> createResourcesGrid() {
    resourcesGrid = new Grid<>();
    resourcesGrid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
    resourcesGrid.setSelectionMode(SelectionMode.NONE);
    resourcesGrid.setWidthFull();
    resourcesGrid.setItemDetailsRenderer(createDetailsRenderer());
    addGridColumns();
    refreshResourcesGrid();
    return resourcesGrid;
}

private ComponentRenderer<Component, ConnectedResource> createDetailsRenderer() {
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

    Span detailTitle = createSpan("Additional Information", "normal-body-text", "600");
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
    resourcesGrid.addComponentColumn(this::createTitleColumn).setHeader("Title").setFlexGrow(3).setKey("title");
    resourcesGrid.addComponentColumn(this::createPidColumn).setHeader("PID / DOI").setAutoWidth(true).setFlexGrow(1).setKey("pid");
    resourcesGrid.addComponentColumn(this::buildAccessStatusBadge).setHeader("Access Status").setAutoWidth(true).setFlexGrow(0).setKey("access");
    resourcesGrid.addColumn(ConnectedResource::version).setHeader("Version").setAutoWidth(true).setKey("version");
    resourcesGrid.addComponentColumn(this::createAccessLinkColumn).setHeader("Access Link").setAutoWidth(true).setKey("accessLink");
    resourcesGrid.addComponentColumn(this::createPublicationDateColumn).setHeader("Published").setAutoWidth(true).setKey("publicationDate");
    resourcesGrid.addComponentColumn(this::createActionsColumn).setHeader("Actions").setAutoWidth(true).setKey("actions");
}

private Component createTitleColumn(ConnectedResource resource) {
    Div wrapper = new Div();
    wrapper.addClassNames("flex-vertical", "gap-01");

    Span titleSpan = createSpan(resource.title(), "normal-body-text", "500");
    wrapper.add(titleSpan);

    if (resource.updateAvailable()) {
        wrapper.add(createUpdateHint(resource));
    }
    return wrapper;
}

private Div createUpdateHint(ConnectedResource resource) {
    Div updateHint = new Div();
    updateHint.getStyle().set("display", "inline-flex");
    updateHint.getStyle().set("align-items", "center");
    updateHint.getStyle().set("gap", "var(--lumo-space-xs)");
    updateHint.getStyle().set("padding", "var(--lumo-space-xxs) var(--lumo-space-s)");
    updateHint.getStyle().set("border-radius", "var(--lumo-border-radius-m)");
    updateHint.getStyle().set("background-color", "var(--lumo-warning-color-10pct)");
    updateHint.getStyle().set("border", "1px solid var(--lumo-warning-color)");
    updateHint.getStyle().set("cursor", "pointer");

    Icon exclamationIcon = VaadinIcon.EXCLAMATION_CIRCLE_O.create();
    exclamationIcon.getStyle().set("color", "var(--lumo-warning-color)");
    exclamationIcon.getStyle().set("font-size", "var(--lumo-icon-size-s)");

    Span hintText = createSpan("New version available — sync to update", "extra-small-body-text", "500");
    hintText.getStyle().set("color", "var(--lumo-warning-color)");

    updateHint.add(exclamationIcon, hintText);
    updateHint.addClickListener(e -> syncSingleResource(resource));
    return updateHint;
}

private Component createPidColumn(ConnectedResource resource) {
    String pidUrl = resource.pid().startsWith("http") ? resource.pid() : "https://doi.org/" + resource.pid();
    Anchor anchor = new Anchor(pidUrl, resource.pid());
    anchor.setTarget(AnchorTarget.BLANK);
    anchor.addClassName("extra-small-body-text");
    return anchor;
}

private Component createAccessLinkColumn(ConnectedResource resource) {
    if (resource.accessLink() != null && !resource.accessLink().isBlank()) {
        Anchor link = new Anchor(resource.accessLink(), "Open ↗");
        link.setTarget(AnchorTarget.BLANK);
        link.addClassName("extra-small-body-text");
        return link;
    }
    return new Span("—");
}

private Component createPublicationDateColumn(ConnectedResource resource) {
    return new Span(resource.publicationDate().format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)));
}

private Component createActionsColumn(ConnectedResource resource) {
    Button syncBtn = createSyncButton(resource);
    Button removeBtn = createButton(VaadinIcon.TRASH, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY, e -> confirmRemoveResource(resource));

    Div wrapper = new Div();
    wrapper.addClassNames("flex-horizontal", "gap-01");
    wrapper.add(syncBtn, removeBtn);
    return wrapper;
}

private Button createSyncButton(ConnectedResource resource) {
    Button syncBtn = createButton(VaadinIcon.REFRESH, ButtonVariant.LUMO_TERTIARY, e -> syncSingleResource(resource));
    syncBtn.getStyle().set("padding", "var(--lumo-space-s)");

    if (resource.updateAvailable()) {
        syncBtn.getStyle().set("color", "var(--lumo-warning-color)");
        syncBtn.setTooltipText("New version available on " + resource.resourceProvider() + ". Click to update this connection.");
    } else {
        syncBtn.setTooltipText("Check " + resource.resourceProvider() + " for updates.");
    }
    return syncBtn;
}

private Button createButton(String text, VaadinIcon icon, ButtonVariant variant, ComponentEventListener<ClickEvent<Button>> listener) {
    Button button = new Button(text, icon.create());
    button.addThemeVariants(variant);
    button.addClickListener(listener);
    return button;
}

private Button createButton(VaadinIcon icon, ButtonVariant... variants) {
    Button button = new Button(icon.create());
    button.addThemeVariants(variants);
    return button;
}

private Span createSpan(String text, String... classNames) {
    Span span = new Span(text);
    for (String className : classNames) {
        span.addClassName(className);
    }
    return span;
}