private Div filterGridShowCase() {
    var personDataBackend = new PseudoDataBackend<>(examples, personFilter -> personFilter::test);
    
    var lazyConfig = createLazyConfiguration(personDataBackend);
    var inMemoryConfig = FilterGridConfigurations.inMemory(examples, (person, filter) -> filter.test(person));
    
    var tabSheet = new FilterGridTabSheet();
    
    // Persons tab
    var personsGrid = configureGrid(createBasicGrid(), lazyConfig);
    personsGrid.addFilterUpdateListener(event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    personsGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    personsGrid.itemDisplayLabel("person");
    tabSheet.addTab(new FilterGridTab<>("Persons", personsGrid));
    
    // Contacts tab
    var contactsGrid = configureGrid(createBasicGrid(), lazyConfig);
    tabSheet.addTab(new FilterGridTab<>("Contacts", contactsGrid));
    
    // In Memory Persons tab
    var inMemoryGrid = configureGrid(createBasicGrid(), inMemoryConfig);
    tabSheet.addTab(new FilterGridTab<>("In Memory Persons", inMemoryGrid));
    
    // Add actions to all tabs
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> log.info("primary action for tab: " + tab);
    
    tabSheet.getTabs().forEach(tab -> {
        tabSheet.addFeatureAction(tab, featureAction);
        tabSheet.addPrimaryAction(tab, primaryAction);
    });
    
    return new Div(tabSheet);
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

private FilterGrid<Person, SimplePersonFilter> configureGrid(
        Grid<Person> grid, 
        GridConfiguration config) {
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        config.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}