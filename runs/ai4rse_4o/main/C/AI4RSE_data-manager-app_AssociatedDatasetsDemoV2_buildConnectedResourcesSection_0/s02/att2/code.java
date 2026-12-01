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
    Button syncAllButton = createButton("Sync All", VaadinIcon.REFRESH, ButtonVariant.LUMO_TERTIARY, e -> syncAllResources());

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

    return new Section.SectionBuilder().setHeader(header).build();
}

private Div createFilterBar() {
    Div filterBar = new Div();
    filterBar.addClassNames("flex-horizontal", "gap-03", "items-center");
    filterBar.getStyle().set("margin-bottom", "var(--lumo-space-m)");

    Span filterLabel = createStyledSpan("Show:", "normal-body-text", "font-weight", "500");

    accessFilter = new RadioButtonGroup<>();
    accessFilter.setItems("All", "Public", "Restricted");
    accessFilter.setValue("All");
    accessFilter.addValueChangeListener(e -> refreshResourcesGrid());

    Span countBadge = createStyledSpan("", "extra-small-body-text", "color-secondary");
    countBadge.getStyle().set("margin-left", "auto");
    updateResourceCount(countBadge);

    filterBar.add(filterLabel, accessFilter, countBadge);
    return filterBar;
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

private ComponentRenderer<Div, ConnectedResource> createDetailsRenderer() {
    return new ComponentRenderer<>(resource -> {
        Div detailPanel = createStyledDiv("flex-vertical", "gap-03", "padding", "var(--lumo-space-s) var(--lumo-space-m)", "background-color", "var(--lumo-contrast-5pct)", "border-radius", "var(--lumo-border-radius-m)");

        Span detailTitle = createStyledSpan("Additional Information", "normal-body-text", "font-weight", "600");
        detailPanel.add(detailTitle);

        Div detailsGrid = createStyledDiv("flex-vertical", "gap-02");
        addDetailRows(detailsGrid, resource);

        detailPanel.add(detailsGrid);
        return detailPanel;
    });
}

private void addDetailRows(Div detailsGrid, ConnectedResource resource) {
    addDetailRow(detailsGrid, "Connected By", resource.connectedBy());
    addDetailRow(detailsGrid, "Resource Provider", resource.resourceProvider());
    addDetailRow(detailsGrid, "Creator", resource.creator());
    addDetailRow(detailsGrid, "Resource Type", resource.resourceType());
    addDetailRow(detailsGrid, "Community", resource.community() != null ? resource.community() : "—");
    addDetailRow(detailsGrid, "Linked Experiment", resource.linkedExperiment() != null ? resource.linkedExperiment() : "—");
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

private Div createTitleColumn(ConnectedResource resource) {
    Div wrapper = createStyledDiv("flex-vertical", "gap-01");
    Span titleSpan = createStyledSpan(resource.title(), "normal-body-text", "font-weight", "500");
    wrapper.add(titleSpan);

    if (resource.updateAvailable()) {
        Div updateHint = createUpdateHint(resource);
        wrapper.add(updateHint);
    }
    return wrapper;
}

private Div createUpdateHint(ConnectedResource resource) {
    Div updateHint = createStyledDiv("display", "inline-flex", "align-items", "center", "gap", "var(--lumo-space-xs)", "padding", "var(--lumo-space-xxs) var(--lumo-space-s)", "border-radius", "var(--lumo-border-radius-m)", "background-color", "var(--lumo-warning-color-10pct)", "border", "1px solid var(--lumo-warning-color)", "cursor", "pointer");

    Icon exclamationIcon = VaadinIcon.EXCLAMATION_CIRCLE_O.create();
    exclamationIcon.getStyle().set("color", "var(--lumo-warning-color)");
    exclamationIcon.getStyle().set("font-size", "var(--lumo-icon-size-s)");

    Span hintText = createStyledSpan("New version available — sync to update", "extra-small-body-text", "color", "var(--lumo-warning-color)", "font-weight", "500");

    updateHint.add(exclamationIcon, hintText);
    updateHint.addClickListener(e -> syncSingleResource(resource));
    return updateHint;
}

private Anchor createPidColumn(ConnectedResource resource) {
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

private Span createPublicationDateColumn(ConnectedResource resource) {
    return new Span(resource.publicationDate().format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)));
}

private Div createActionsColumn(ConnectedResource resource) {
    Button syncBtn = createSyncButton(resource);
    Button removeBtn = createButton(VaadinIcon.TRASH, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY, e -> confirmRemoveResource(resource));

    Div wrapper = createStyledDiv("flex-horizontal", "gap-01");
    wrapper.add(syncBtn, removeBtn);
    return wrapper;
}

private Button createSyncButton(ConnectedResource resource) {
    Button syncBtn = createButton(VaadinIcon.REFRESH, ButtonVariant.LUMO_TERTIARY, e -> syncSingleResource(resource));
    if (resource.updateAvailable()) {
        syncBtn.getStyle().set("color", "var(--lumo-warning-color)");
        syncBtn.setTooltipText("New version available on " + resource.resourceProvider() + ". Click to update this connection.");
    } else {
        syncBtn.setTooltipText("Check " + resource.resourceProvider() + " for updates.");
    }
    return syncBtn;
}

private Button createButton(String text, VaadinIcon icon, ButtonVariant variant, ComponentEventListener<Button.ClickEvent> listener) {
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

private Span createStyledSpan(String text, String... styles) {
    Span span = new Span(text);
    for (int i = 0; i < styles.length; i += 2) {
        span.getStyle().set(styles[i], styles[i + 1]);
    }
    return span;
}

private Div createStyledDiv(String... styles) {
    Div div = new Div();
    for (int i = 0; i < styles.length; i += 2) {
        div.getStyle().set(styles[i], styles[i + 1]);
    }
    return div;
}