private Div filterGridShowCase() {
  var backend = createPersonDataBackend();
  var fetchCallback = createPersonFetchCallback(backend);
  var countCallback = createPersonCountCallback(backend);

  var personsGrid = createLazyPersonGrid(fetchCallback, countCallback);
  configurePersonsGrid(personsGrid);

  var personsTab = new FilterGridTab<>("Persons", personsGrid);
  var contactsTab = new FilterGridTab<>(
      "Contacts",
      createLazyPersonGrid(fetchCallback, countCallback));
  var inMemoryPersonsTab = new FilterGridTab<>(
      "In Memory Persons",
      createInMemoryPersonGrid());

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

private FetchCallback<Person, SimplePersonFilter> createPersonFetchCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> {
    var filter = query.getFilter().orElseGet(this::createEmptyPersonFilter);
    return backend.fetch(query.getOffset(), query.getLimit(), filter);
  };
}

private CountCallback<Person, SimplePersonFilter> createPersonCountCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.count(
      query.getFilter().orElseGet(this::createEmptyPersonFilter));
}

private FilterGrid<Person, SimplePersonFilter> createLazyPersonGrid(
    FetchCallback<Person, SimplePersonFilter> fetchCallback,
    CountCallback<Person, SimplePersonFilter> countCallback) {
  var configuration = FilterGridConfigurations.lazy(fetchCallback, countCallback);

  return FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      configuration.applyConfiguration(createPersonGrid()),
      this::createEmptyPersonFilter,
      this::createPersonFilter);
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryPersonGrid() {
  FilterTester<Person, SimplePersonFilter> filterTester =
      (person, filter) -> filter.test(person);
  var configuration = FilterGridConfigurations.inMemory(examples, filterTester);

  return FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      configuration.applyConfiguration(createPersonGrid()),
      this::createEmptyPersonFilter,
      this::createPersonFilter);
}

private Grid<Person> createPersonGrid() {
  var grid = new Grid<Person>();
  grid.addColumn(Person::firstName)
      .setHeader("First Name")
      .setKey("firstName");
  grid.addColumn(Person::lastName)
      .setHeader("Last Name")
      .setKey("lastName");
  grid.addColumn(Person::age)
      .setHeader("Age")
      .setKey("age");
  return grid;
}

private SimplePersonFilter createEmptyPersonFilter() {
  return new SimplePersonFilter("");
}

private SimplePersonFilter createPersonFilter(
    String searchTerm,
    SimplePersonFilter currentFilter) {
  return new SimplePersonFilter(searchTerm);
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