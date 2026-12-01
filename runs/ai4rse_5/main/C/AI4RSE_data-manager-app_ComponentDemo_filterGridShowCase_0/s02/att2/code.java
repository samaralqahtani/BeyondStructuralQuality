private Div filterGridShowCase() {
  var backend = createPersonDataBackend();
  var lazyConfiguration = FilterGridConfigurations.lazy(
      createFetchCallback(backend),
      createCountCallback(backend));

  var personsGrid = createFilterGrid(
      lazyConfiguration.applyConfiguration(createPersonGrid()));
  configurePersonsGrid(personsGrid);

  var personsTab = new FilterGridTab<>("Persons", personsGrid);
  var contactsTab = new FilterGridTab<>(
      "Contacts",
      createFilterGrid(lazyConfiguration.applyConfiguration(createPersonGrid())));

  var inMemoryConfiguration = FilterGridConfigurations.inMemory(
      examples,
      (Person person, SimplePersonFilter filter) -> filter.test(person));
  var inMemoryPersonsTab = new FilterGridTab<>(
      "In Memory Persons",
      createFilterGrid(inMemoryConfiguration.applyConfiguration(createPersonGrid())));

  var tabSheet = new FilterGridTabSheet();
  tabSheet.addTab(personsTab);
  tabSheet.addTab(contactsTab);
  tabSheet.addTab(inMemoryPersonsTab);
  addTabActions(tabSheet, personsTab, inMemoryPersonsTab);

  return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
  return new PseudoDataBackend<>(examples, filter -> filter::test);
}

private FetchCallback<Person, SimplePersonFilter> createFetchCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> {
    var filter = query.getFilter().orElseGet(this::createEmptyPersonFilter);
    return backend.fetch(query.getOffset(), query.getLimit(), filter);
  };
}

private CountCallback<Person, SimplePersonFilter> createCountCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.count(
      query.getFilter().orElseGet(this::createEmptyPersonFilter));
}

private Grid<Person> createPersonGrid() {
  var grid = new Grid<Person>();
  grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
  grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
  grid.addColumn(Person::age).setHeader("Age").setKey("age");
  return grid;
}

private FilterGrid<Person, SimplePersonFilter> createFilterGrid(
    GridConfiguration.ConfiguredGrid<Person, SimplePersonFilter> configuredGrid) {
  return FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      configuredGrid,
      this::createEmptyPersonFilter,
      (searchTerm, currentFilter) -> new SimplePersonFilter(searchTerm));
}

private SimplePersonFilter createEmptyPersonFilter() {
  return new SimplePersonFilter("");
}

private void configurePersonsGrid(
    FilterGrid<Person, SimplePersonFilter> personsGrid) {
  personsGrid.addFilterUpdateListener(
      event -> log.info("Changed filter to " + event.getUpdatedFilter()));
  personsGrid.setSecondaryActionGroup(
      new Button("Edit"),
      new Button("Delete"));
  personsGrid.itemDisplayLabel("person");
}

private void addTabActions(
    FilterGridTabSheet tabSheet,
    FilterGridTab<Person> personsTab,
    FilterGridTab<Person> inMemoryPersonsTab) {
  TabAction<FilterGridTab<Person>, Person> featureAction =
      tab -> log.info("feature for tab: " + tab);
  TabAction<FilterGridTab<Person>, Person> primaryAction =
      tab -> log.info("primary action for tab: " + tab);

  tabSheet.addFeatureAction(personsTab, featureAction);
  tabSheet.addFeatureAction(inMemoryPersonsTab, featureAction);
  tabSheet.addFeatureAction(personsTab, featureAction);

  tabSheet.addPrimaryAction(personsTab, primaryAction);
  tabSheet.addPrimaryAction(inMemoryPersonsTab, primaryAction);
  tabSheet.addPrimaryAction(personsTab, primaryAction);
}