private Section searchAndConnectRestrictedSection() {
    Section section = createSectionWithHeader();
    SectionContent content = new SectionContent();

    content.add(createTokenWarning());
    content.add(createSearchBar());
    content.add(createSearchResultsGrid());
    content.add(createInfoNote());

    section.setContent(content);
    return section;
}

private Section createSectionWithHeader() {
    Section section = new Section.SectionBuilder().build();

    connectRestrictedButton = createConnectRestrictedButton();
    ActionBar connectActionBar = createConnectActionBar(connectRestrictedButton);

    SectionHeader header = new SectionHeader(
        new SectionTitle("Search and Connect"),
        connectActionBar,
        new SectionNote("Search for access-restricted datasets on InvenioRDM repositories. Requires an authorization token configured in your account.")
    );
    header.enableControls();
    section.setHeader(header);

    return section;
}

private Button createConnectRestrictedButton() {
    Button button = new Button("Connect", VaadinIcon.PLUS_CIRCLE.create());
    button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    button.addClickListener(e -> connectSelectedRestrictedDatasets());
    button.setEnabled(false);
    return button;
}

private ActionBar createConnectActionBar(Button connectButton) {
    ActionBar actionBar = new ActionBar();
    actionBar.addButton(connectButton);
    return actionBar;
}

private Div createTokenWarning() {
    Div tokenWarning = new Div();
    tokenWarning.addClassNames("flex-horizontal", "gap-03", "border", "padding-03", "rounded-02");
    tokenWarning.getStyle().set("background-color", "var(--lumo-contrast-5pct)");

    Icon warningIcon = VaadinIcon.EXCLAMATION_CIRCLE.create();
    warningIcon.addClassName("icon-color-warning");

    Span warningText = new Span("No InvenioRDM authorization token configured. ");
    warningText.addClassName("normal-body-text");

    Anchor configureLink = new Anchor("#/account/tokens", "Configure your token");
    configureLink.addClassName("normal-body-text");

    tokenWarning.add(warningIcon, warningText, configureLink);
    tokenWarning.getChildren().forEach(child -> {
        child.addClassName("margin-top-auto");
        child.addClassName("margin-bottom-auto");
    });

    return tokenWarning;
}

private Div createSearchBar() {
    Div searchBar = new Div();
    searchBar.addClassNames("flex-horizontal", "gap-03", "width-full");

    restrictedInstanceSelector.setItems(INVENIO_INSTANCES);
    restrictedInstanceSelector.setPlaceholder("Select repository…");
    restrictedInstanceSelector.setValue(INVENIO_INSTANCES.get(0));
    restrictedInstanceSelector.setWidth("280px");
    restrictedInstanceSelector.setLabel("Repository");

    restrictedSearchField.setPlaceholder("Search by title, DOI, or author…");
    restrictedSearchField.setWidthFull();
    restrictedSearchField.setLabel("Search Term");
    restrictedSearchField.setClearButtonVisible(true);

    Button searchButton = new Button("Search", VaadinIcon.SEARCH.create());
    searchButton.addClassName("margin-top-auto");
    searchButton.addClickListener(e -> performRestrictedSearch());

    searchBar.add(restrictedInstanceSelector, restrictedSearchField, searchButton);
    return searchBar;
}

private Grid<?> createSearchResultsGrid() {
    restrictedSearchResultsGrid = createSearchResultsGrid();
    populateRestrictedSearchResults("");

    restrictedSearchResultsGrid.addSelectionListener(event -> {
        int count = event.getAllSelectedItems().size();
        connectRestrictedButton.setEnabled(count > 0);
        connectRestrictedButton.setText(count == 0 ? "Connect" : "Connect (" + count + ")");
    });

    return restrictedSearchResultsGrid;
}

private InfoBox createInfoNote() {
    return new InfoBox().setInfoText("Restricted datasets require a valid authorization token. Connected project members can access them via the provided access link.");
}