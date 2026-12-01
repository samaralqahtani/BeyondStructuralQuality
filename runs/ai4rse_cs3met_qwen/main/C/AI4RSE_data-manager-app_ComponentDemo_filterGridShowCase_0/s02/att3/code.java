private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var tabSheet = new FilterGridTabSheet();
    
    // Create and configure tabs
    var personsTab = createPersonsTab(personDataBackend);
    var contactsTab = createContactsTab(personDataBackend);
    var inMemoryTab = createInMemoryTab();
    
    // Add tabs to sheet
    tabSheet.addTab(personsTab);
    tabSheet.addTab(contactsTab);
    tabSheet.addTab(inMemoryTab);
    
    // Configure tab actions
    configureTabActions(tabSheet);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    return new PseudoDataBackend<>(examples, personFilter -> personFilter::test);
}

private FilterGridTab<Person> createPersonsTab(PseudoDataBackend<Person, SimplePersonFilter> backend) {
    var grid = createConfiguredGrid(createLazyConfiguration(backend));
    grid.addFilterUpdateListener(event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    grid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    grid.itemDisplayLabel("person");
    return new FilterGridTab<>("Persons", grid);
}

private FilterGridTab<Person> createContactsTab(PseudoDataBackend<Person, SimplePersonFilter> backend) {
    return new FilterGridTab<>("Contacts", createConfiguredGrid(createLazyConfiguration(backend)));
}

private FilterGridTab<Person> createInMemoryTab() {
    var nameContainsFilterTerm = (FilterTester<Person, SimplePersonFilter>) (person, filter) -> filter.test(person);
    var inMemoryConfig = FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm);
    return new FilterGridTab<>("In Memory Persons", createConfiguredGrid(inMemoryConfig));
}

private void configureTabActions(FilterGridTabSheet tabSheet) {
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> log.info("primary action for tab: " + tab);
    
    tabSheet.getTabs().forEach(tab -> {
        tabSheet.addFeatureAction(tab, featureAction);
        tabSheet.addPrimaryAction(tab, primaryAction);
    });
}

private GridConfiguration createLazyConfiguration(PseudoDataBackend<Person, SimplePersonFilter> backend) {
    FetchCallback<Person, SimplePersonFilter> fetchCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return backend.fetch(query.getOffset(), query.getLimit(), filter);
    };
    
    CountCallback<Person, SimplePersonFilter> countCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return backend.count(filter);
    };
    
    return FilterGridConfigurations.lazy(fetchCallback, countCallback);
}

private Grid<Person> createBasicGrid() {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    return grid;
}

private FilterGrid<Person, SimplePersonFilter> createConfiguredGrid(GridConfiguration config) {
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        config.applyConfiguration(createBasicGrid()),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}