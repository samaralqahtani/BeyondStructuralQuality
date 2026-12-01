private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = FilterGridConfigurations.lazy(
        createContactFetchCallback(personDataBackend),
        createContactCountCallback(personDataBackend)
    );
    
    var tabSheet = new FilterGridTabSheet();
    
    // Create and add tabs
    tabSheet.addTab(createStandardFilterTab("Persons", lazyConfiguration));
    tabSheet.addTab(createStandardFilterTab("Contacts", lazyConfiguration));
    tabSheet.addTab(createInMemoryFilterTab());
    
    // Configure actions
    configureTabActions(tabSheet);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    return new PseudoDataBackend<>(examples, personFilter -> personFilter::test);
}

private FetchCallback<Person, SimplePersonFilter> createContactFetchCallback(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    return query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.fetch(query.getOffset(), query.getLimit(), filter);
    };
}

private CountCallback<Person, SimplePersonFilter> createContactCountCallback(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    return query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };
}

private FilterGridTab<Person> createStandardFilterTab(String title, 
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    var grid = createConfiguredGrid();
    var filterGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
    
    filterGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    filterGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    filterGrid.itemDisplayLabel("person");
    
    return new FilterGridTab<>(title, filterGrid);
}

private FilterGridTab<Person> createInMemoryFilterTab() {
    var grid = createConfiguredGrid();
    var inMemoryConfiguration = FilterGridConfigurations.inMemory(examples, (person, filter) -> filter.test(person));
    
    var filterGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        inMemoryConfiguration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
    
    return new FilterGridTab<>("In Memory Persons", filterGrid);
}

private Grid<Person> createConfiguredGrid() {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    return grid;
}

private void configureTabActions(FilterGridTabSheet tabSheet) {
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);

    var personsTab = tabSheet.getTabs().get(0);
    var inMemoryTab = tabSheet.getTabs().get(2);

    tabSheet.addFeatureAction(personsTab, featureAction);
    tabSheet.addFeatureAction(inMemoryTab, featureAction);
    tabSheet.addFeatureAction(personsTab, featureAction);

    tabSheet.addPrimaryAction(personsTab, primaryAction);
    tabSheet.addPrimaryAction(inMemoryTab, primaryAction);
    tabSheet.addPrimaryAction(personsTab, primaryAction);
}