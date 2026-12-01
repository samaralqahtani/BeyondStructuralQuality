private Div filterGridShowCase() {
  var personDataBackend = new PseudoDataBackend<Person, SimplePersonFilter>(
      examples,
      filter -> filter::test
  );

  var lazyConfiguration = FilterGridConfigurations.lazy(
      createFetchCallback(personDataBackend),
      createCountCallback(personDataBackend)
  );

  var personGrid = FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      lazyConfiguration.applyConfiguration(createPersonGrid()),
      this::emptyFilter,
      this::filterForSearchTerm
  );
  personGrid.addFilterUpdateListener(
      event -> log.info("Changed filter to {}", event.getUpdatedFilter())
  );
  personGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
  personGrid.itemDisplayLabel("person");

  var contactGrid = FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      lazyConfiguration.applyConfiguration(createPersonGrid()),
      this::emptyFilter,
      this::filterForSearchTerm
  );

  var inMemoryConfiguration = FilterGridConfigurations.inMemory(
      examples,
      (person, filter) -> filter.test(person)
  );
  var inMemoryPersonGrid = FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      inMemoryConfiguration.applyConfiguration(createPersonGrid()),
      this::emptyFilter,
      this::filterForSearchTerm
  );

  var personsTab = new FilterGridTab<>("Persons", personGrid);
  var contactsTab = new FilterGridTab<>("Contacts", contactGrid);
  var inMemoryPersonsTab = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);

  var tabSheet = new FilterGridTabSheet();
  tabSheet.addTab(personsTab);
  tabSheet.addTab(contactsTab);
  tabSheet.addTab(inMemoryPersonsTab);

  registerTabActions(tabSheet, personsTab, inMemoryPersonsTab);

  return new Div(tabSheet);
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

private FetchCallback<Person, SimplePersonFilter> createFetchCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.fetch(
      query.getOffset(),
      query.getLimit(),
      query.getFilter().orElseGet(this::emptyFilter)
  );
}

private CountCallback<Person, SimplePersonFilter> createCountCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.count(
      query.getFilter().orElseGet(this::emptyFilter)
  );
}

private SimplePersonFilter emptyFilter() {
  return new SimplePersonFilter("");
}

private SimplePersonFilter filterForSearchTerm(
    String searchTerm,
    SimplePersonFilter currentFilter) {
  return new SimplePersonFilter(searchTerm);
}

private void registerTabActions(
    FilterGridTabSheet tabSheet,
    FilterGridTab<Person> personsTab,
    FilterGridTab<Person> inMemoryPersonsTab) {
  TabAction<FilterGridTab<Person>, Person> featureAction =
      tab -> log.info("feature for tab: {}", tab);
  TabAction<FilterGridTab<Person>, Person> primaryAction =
      tab -> log.info("primary action for tab: {}", tab);

  tabSheet.addFeatureAction(personsTab, featureAction);
  tabSheet.addFeatureAction(inMemoryPersonsTab, featureAction);
  tabSheet.addFeatureAction(personsTab, featureAction);

  tabSheet.addPrimaryAction(personsTab, primaryAction);
  tabSheet.addPrimaryAction(inMemoryPersonsTab, primaryAction);
  tabSheet.addPrimaryAction(personsTab, primaryAction);
}