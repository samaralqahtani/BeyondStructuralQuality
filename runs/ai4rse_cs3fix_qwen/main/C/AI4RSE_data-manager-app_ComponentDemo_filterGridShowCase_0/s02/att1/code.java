private Div filterGridShowCase() {
    var tabSheet = new FilterGridTabSheet();
    
    // Create person grids
    var personGrid = createPersonGrid();
    var contactGrid = createContactGrid();
    var inMemoryPersonGrid = createInMemoryPersonGrid();
    
    // Create tabs
    var filterTab = new FilterGridTab<>("Persons", personGrid);
    var filterTabContacts = new FilterGridTab<>("Contacts", contactGrid);
    var filterTabInMemoryPerson = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);
    
    tabSheet.addTab(filterTab);
    tabSheet.addTab(filterTabContacts);
    tabSheet.addTab(filterTabInMemoryPerson);
    
    // Add actions
    addTabActions(tabSheet, filterTab, filterTabInMemoryPerson);
    
    return new Div(tabSheet);
}

private FilterGrid<Person, SimplePersonFilter> createPersonGrid() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);

    PseudoDataBackend<Person, SimplePersonFilter> personDataBackend = new PseudoDataBackend<>(
        examples,
        personFilter -> (personFilter::test));

    FetchCallback<Person, SimplePersonFilter> contactFetchCallback = query -> {
      var filter = query.getFilter().orElse(new SimplePersonFilter(""));
      var offset = query.getOffset();
      var limit = query.getLimit();
      return personDataBackend.fetch(offset, limit, filter);
    };

    CountCallback<Person, SimplePersonFilter> contactCountCallback = query -> {
      var filter = query.getFilter().orElse(new SimplePersonFilter(""));
      return personDataBackend.count(filter);
    };

    var gridPerson = new Grid<Person>();
    configureGridColumns(gridPerson);

    var lazyConfiguration = FilterGridConfigurations.lazy(contactFetchCallback,
        contactCountCallback);
        
    var personGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        lazyConfiguration.applyConfiguration(gridPerson),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );

    personGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    personGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    personGrid.itemDisplayLabel("person");
    
    return personGrid;
}

private FilterGrid<Person, SimplePersonFilter> createContactGrid() {
    var gridContact = new Grid<Person>();
    configureGridColumns(gridContact);

    var lazyConfiguration = FilterGridConfigurations.lazy(
        query -> {
            var filter = query.getFilter().orElse(new SimplePersonFilter(""));
            var offset = query.getOffset();
            var limit = query.getLimit();
            PseudoDataBackend<Person, SimplePersonFilter> personDataBackend = new PseudoDataBackend<>(
                examples,
                personFilter -> (personFilter::test));
            return personDataBackend.fetch(offset, limit, filter);
        },
        query -> {
            var filter = query.getFilter().orElse(new SimplePersonFilter(""));
            PseudoDataBackend<Person, SimplePersonFilter> personDataBackend = new PseudoDataBackend<>(
                examples,
                personFilter -> (personFilter::test));
            return personDataBackend.count(filter);
        }
    );
    
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        lazyConfiguration.applyConfiguration(gridContact),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm));
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryPersonGrid() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);

    var gridMemoryPerson = new Grid<Person>();
    configureGridColumns(gridMemoryPerson);

    var contactInMemoryConfiguration = FilterGridConfigurations.inMemory(
        examples,
        nameContainsFilterTerm
    );

    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        contactInMemoryConfiguration.applyConfiguration(gridMemoryPerson),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm));
}

private void configureGridColumns(Grid<Person> grid) {
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
}

private void addTabActions(FilterGridTabSheet tabSheet, 
                           FilterGridTab<Person> filterTab, 
                           FilterGridTab<Person> filterTabInMemoryPerson) {
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> log.info(
        "feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> log.info(
        "primary action for tab: " + tab);

    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);
    tabSheet.addFeatureAction(filterTab, featureAction);

    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);
    tabSheet.addPrimaryAction(filterTab, primaryAction);
}