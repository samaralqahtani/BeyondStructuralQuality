private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = FilterGridConfigurations.lazy(
        createContactFetchCallback(personDataBackend),
        createContactCountCallback(personDataBackend)
    );

    var tabSheet = new FilterGridTabSheet();
    
    // Create and configure tabs
    var filterTab = createFilterTab("Persons", lazyConfiguration);
    var filterTabContacts = createFilterTab("Contacts", lazyConfiguration);
    var filterTabInMemoryPerson = createInMemoryFilterTab();

    // Add tabs to sheet
    tabSheet.addTab(filterTab);
    tabSheet.addTab(filterTabContacts);
    tabSheet.addTab(filterTabInMemoryPerson);

    // Configure actions
    configureTabActions(tabSheet, filterTab, filterTabInMemoryPerson);

    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    return new PseudoDataBackend<>(examples, personFilter -> (personFilter::test));
}

private FetchCallback<Person, SimplePersonFilter> createContactFetchCallback(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    return query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        var offset = query.getOffset();
        var limit = query.getLimit();
        return personDataBackend.fetch(offset, limit, filter);
    };
}

private CountCallback<Person, SimplePersonFilter> createContactCountCallback(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    return query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };
}

private FilterGridTab<Person> createFilterTab(String title, 
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    var grid = new Grid<Person>();
    configureGridColumns(grid);
    
    var personGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );

    personGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    personGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    personGrid.itemDisplayLabel("person");

    return new FilterGridTab<>(title, personGrid);
}

private FilterGridTab<Person> createInMemoryFilterTab() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    
    var gridMemoryPerson = new Grid<Person>();
    configureGridColumns(gridMemoryPerson);

    var contactInMemoryConfiguration = FilterGridConfigurations.inMemory(
        examples,
        nameContainsFilterTerm
    );

    var inMemoryPersonGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        contactInMemoryConfiguration.applyConfiguration(gridMemoryPerson),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );

    return new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);
}

private void configureGridColumns(Grid<Person> grid) {
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
}

private void configureTabActions(FilterGridTabSheet tabSheet, 
        FilterGridTab<Person> filterTab, 
        FilterGridTab<Person> filterTabInMemoryPerson) {
    
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);

    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);
    tabSheet.addFeatureAction(filterTab, featureAction);

    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);
    tabSheet.addPrimaryAction(filterTab, primaryAction);
}