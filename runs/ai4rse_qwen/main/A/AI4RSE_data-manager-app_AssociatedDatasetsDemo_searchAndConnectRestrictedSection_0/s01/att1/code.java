private Section searchAndConnectRestrictedSection() {
    var section = new Section.SectionBuilder().build();
    section.setHeader(createRestrictedSectionHeader());
    section.setContent(createRestrictedSectionContent());
    return section;
}

private SectionHeader createRestrictedSectionHeader() {
    connectRestrictedButton = createConnectRestrictedButton();
    
    var connectActionBar = new ActionBar();
    connectActionBar.addButton(connectRestrictedButton);

    var header = new SectionHeader(
        new SectionTitle("Search and Connect"),
        connectActionBar,
        new SectionNote(
            "Search for access-restricted datasets on InvenioRDM repositories. Requires an authorization token configured in your account.")
    );
    header.enableControls();
    return header;
}

private Button createConnectRestrictedButton() {
    var button = new Button("Connect", VaadinIcon.PLUS_CIRCLE.create());
    button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    button.addClickListener(e -> connectSelectedRestrictedDatasets());
    button.setEnabled(false);
    return button;
}

private SectionContent createRestrictedSectionContent() {
    var content = new SectionContent();
    content.add(createTokenWarningCard());
    content.add(createRestrictedSearchBar());
    content.add(createRestrictedSearchResultsGrid());
    content.add(createRestrictedInfoNote());
    return content;
}

private Component createTokenWarningCard() {
    var tokenWarning = new Div();
    tokenWarning.addClassNames("flex-horizontal", "gap-03", "border", "padding-03", "rounded-02");
    tokenWarning.getStyle().set("background-color", "var(--lumo-contrast-5pct)");

    var warningIcon = VaadinIcon.EXCLAMATION_CIRCLE.create();
    warningIcon.addClassName("icon-color-warning");

    var warningText = new Span("No InvenioRDM authorization token configured. ");
    warningText.addClassName("normal-body-text");

    var configureLink = new Anchor("#/account/tokens", "Configure your token");
    configureLink.addClassName("normal-body-text");

    tokenWarning.add(warningIcon, warningText, configureLink);

    for (Component child : tokenWarning.getChildren().toList()) {
        child.addClassName("margin-top-auto");
        child.addClassName("margin-bottom-auto");
    }

    return tokenWarning;
}

private Div createRestrictedSearchBar() {
    var searchBar = new Div();
    searchBar.addClassNames("flex-horizontal", "gap-03", "width-full");

    setupRestrictedInstanceSelector();
    setupRestrictedSearchField();

    var searchButton = new Button("Search", VaadinIcon.SEARCH.create());
    searchButton.addClassName("margin-top-auto");
    searchButton.addClickListener(e -> performRestrictedSearch());

    searchBar.add(restrictedInstanceSelector, restrictedSearchField, searchButton);
    return searchBar;
}

private void setupRestrictedInstanceSelector() {
    restrictedInstanceSelector.setItems(INVENIO_INSTANCES);
    restrictedInstanceSelector.setPlaceholder("Select repository…");
    restrictedInstanceSelector.setValue(INVENIO_INSTANCES.get(0));
    restrictedInstanceSelector.setWidth("280px");
    restrictedInstanceSelector.setLabel("Repository");
}

private void setupRestrictedSearchField() {
    restrictedSearchField.setPlaceholder("Search by title, DOI, or author…");
    restrictedSearchField.setWidthFull();
    restrictedSearchField.setLabel("Search Term");
    restrictedSearchField.setClearButtonVisible(true);
}

private Grid<RestrictedDataset> createRestrictedSearchResultsGrid() {
    restrictedSearchResultsGrid = createSearchResultsGrid();
    populateRestrictedSearchResults("");
    
    restrictedSearchResultsGrid.addSelectionListener(event -> {
        int count = event.getAllSelectedItems().size();
        updateConnectButtonState(count);
    });
    
    return restrictedSearchResultsGrid;
}

private void updateConnectButtonState(int selectedCount) {
    connectRestrictedButton.setEnabled(selectedCount > 0);
    connectRestrictedButton.setText(getConnectButtonText(selectedCount));
}

private String getConnectButtonText(int count) {
    if (count == 0) return "Connect";
    if (count == 1) return "Connect (1)";
    return "Connect (" + count + ")";
}

private InfoBox createRestrictedInfoNote() {
    return new InfoBox()
        .setInfoText("Restricted datasets require a valid authorization token. Connected project members can access them via the provided access link.");
}