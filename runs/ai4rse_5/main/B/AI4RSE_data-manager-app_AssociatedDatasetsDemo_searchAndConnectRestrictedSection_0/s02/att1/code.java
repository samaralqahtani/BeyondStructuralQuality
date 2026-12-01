private Section searchAndConnectRestrictedSection() {
  connectRestrictedButton = createRestrictedConnectButton();

  var section = new Section.SectionBuilder().build();
  section.setHeader(createRestrictedSearchHeader(connectRestrictedButton));

  var content = new SectionContent();
  content.add(
      createTokenWarning(),
      createRestrictedSearchBar(),
      createRestrictedSearchResultsGrid(),
      createRestrictedInfoBox());

  section.setContent(content);
  return section;
}

private Button createRestrictedConnectButton() {
  var button = new Button("Connect", VaadinIcon.PLUS_CIRCLE.create());
  button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
  button.addClickListener(event -> connectSelectedRestrictedDatasets());
  button.setEnabled(false);
  return button;
}

private SectionHeader createRestrictedSearchHeader(Button connectButton) {
  var actionBar = new ActionBar();
  actionBar.addButton(connectButton);

  var header = new SectionHeader(
      new SectionTitle("Search and Connect"),
      actionBar,
      new SectionNote(
          "Search for access-restricted datasets on InvenioRDM repositories. "
              + "Requires an authorization token configured in your account."));
  header.enableControls();
  return header;
}

private Component createTokenWarning() {
  var warning = new Div();
  warning.addClassNames(
      "flex-horizontal", "gap-03", "border", "padding-03", "rounded-02");
  warning.getStyle().set("background-color", "var(--lumo-contrast-5pct)");

  var icon = VaadinIcon.EXCLAMATION_CIRCLE.create();
  icon.addClassName("icon-color-warning");

  var text = new Span("No InvenioRDM authorization token configured. ");
  text.addClassName("normal-body-text");

  var configureLink = new Anchor("#/account/tokens", "Configure your token");
  configureLink.addClassName("normal-body-text");

  alignVertically(icon, text, configureLink);
  warning.add(icon, text, configureLink);
  return warning;
}

private void alignVertically(Component... components) {
  for (var component : components) {
    component.addClassNames("margin-top-auto", "margin-bottom-auto");
  }
}

private Component createRestrictedSearchBar() {
  configureRestrictedInstanceSelector();
  configureRestrictedSearchField();

  var searchButton = new Button("Search", VaadinIcon.SEARCH.create());
  searchButton.addClassName("margin-top-auto");
  searchButton.addClickListener(event -> performRestrictedSearch());

  var searchBar = new Div(
      restrictedInstanceSelector,
      restrictedSearchField,
      searchButton);
  searchBar.addClassNames("flex-horizontal", "gap-03", "width-full");
  return searchBar;
}

private void configureRestrictedInstanceSelector() {
  restrictedInstanceSelector.setItems(INVENIO_INSTANCES);
  restrictedInstanceSelector.setPlaceholder("Select repository…");
  restrictedInstanceSelector.setValue(INVENIO_INSTANCES.getFirst());
  restrictedInstanceSelector.setWidth("280px");
  restrictedInstanceSelector.setLabel("Repository");
}

private void configureRestrictedSearchField() {
  restrictedSearchField.setPlaceholder("Search by title, DOI, or author…");
  restrictedSearchField.setWidthFull();
  restrictedSearchField.setLabel("Search Term");
  restrictedSearchField.setClearButtonVisible(true);
}

private Component createRestrictedSearchResultsGrid() {
  restrictedSearchResultsGrid = createSearchResultsGrid();
  populateRestrictedSearchResults("");
  restrictedSearchResultsGrid.addSelectionListener(
      event -> updateRestrictedConnectButton(event.getAllSelectedItems().size()));
  return restrictedSearchResultsGrid;
}

private void updateRestrictedConnectButton(int selectedItemCount) {
  connectRestrictedButton.setEnabled(selectedItemCount > 0);
  connectRestrictedButton.setText(connectButtonText(selectedItemCount));
}

private String connectButtonText(int selectedItemCount) {
  return selectedItemCount == 0
      ? "Connect"
      : "Connect (" + selectedItemCount + ")";
}

private Component createRestrictedInfoBox() {
  return new InfoBox().setInfoText(
      "Restricted datasets require a valid authorization token. "
          + "Connected project members can access them via the provided access link.");
}