private Div filterGridShowCase() {
  var personDataBackend = createPersonDataBackend();
  var lazyConfiguration = FilterGridConfigurations.lazy(
      createFetchCallback(personDataBackend),
      createCountCallback(personDataBackend));

  var personGrid = createFilterGrid(lazyConfiguration::applyConfiguration);
  configurePersonGrid(personGrid);

  var contactGrid = createFilterGrid(lazyConfiguration::applyConfiguration);

  var inMemoryConfiguration = FilterGridConfigurations.inMemory(
      examples,
      (person, filter) -> filter.test(person));
  var inMemoryPersonGrid = createFilterGrid(inMemoryConfiguration::applyConfiguration);

  var personsTab = new FilterGridTab<>("Persons", personGrid);
  var contactsTab = new FilterGridTab<>("Contacts", contactGrid);
  var inMemoryPersonsTab = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);

  var tabSheet = new FilterGridTabSheet();
  tabSheet.addTab(personsTab);
  tabSheet.addTab(contactsTab);
  tabSheet.addTab(inMemoryPersonsTab);

  configureTabActions(tabSheet, personsTab, inMemoryPersonsTab);

  return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
  return new PseudoDataBackend<>(examples, filter -> filter::test);
}

private FetchCallback<Person, SimplePersonFilter> createFetchCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.fetch(
      query.getOffset(),
      query.getLimit(),
      query.getFilter().orElseGet(this::emptyPersonFilter));
}

private CountCallback<Person, SimplePersonFilter> createCountCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.count(
      query.getFilter().orElseGet(this::emptyPersonFilter));
}

private FilterGrid<Person, SimplePersonFilter> createFilterGrid(
    java.util.function.UnaryOperator<Grid<Person>> gridConfiguration) {
  return FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      gridConfiguration.apply(createPersonGrid()),
      this::emptyPersonFilter,
      (searchTerm, currentFilter) -> new SimplePersonFilter(searchTerm));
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

private SimplePersonFilter emptyPersonFilter() {
  return new SimplePersonFilter("");
}

private void configurePersonGrid(
    FilterGrid<Person, SimplePersonFilter> personGrid) {
  personGrid.addFilterUpdateListener(event ->
      log.info("Changed filter to " + event.getUpdatedFilter()));
  personGrid.setSecondaryActionGroup(
      new Button("Edit"),
      new Button("Delete"));
  personGrid.itemDisplayLabel("person");
}

private void configureTabActions(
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