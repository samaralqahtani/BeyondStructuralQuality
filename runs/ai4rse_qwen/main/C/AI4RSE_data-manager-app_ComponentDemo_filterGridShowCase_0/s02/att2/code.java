private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    
    var personGrid = createPersonGrid(lazyConfiguration);
    configurePersonGrid(personGrid);
    
    var contactGrid = createContactGrid(lazyConfiguration);
    
    var inMemoryConfiguration = FilterGridConfigurations.inMemory(examples, this::nameContainsFilter);
    var inMemoryPersonGrid = createInMemoryPersonGrid(inMemoryConfiguration);
    
    var tabSheet = createTabSheet(personGrid, contactGrid, inMemoryPersonGrid);
    addTabActions(tabSheet);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    return new PseudoDataBackend<>(examples, personFilter -> personFilter::test);
}

private FilterGridConfiguration<Person, SimplePersonFilter> createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> backend) {
    return FilterGridConfigurations.lazy(
        query -> {
            var filter = query.getFilter().orElse(new SimplePersonFilter(""));
            return backend.fetch(query.getOffset(), query.getLimit(), filter);
        },
        query -> {
            var filter = query.getFilter().orElse(new SimplePersonFilter(""));
            return backend.count(filter);
        }
    );
}

private FilterGrid<Person, SimplePersonFilter> createPersonGrid(
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}

private FilterGrid<Person, SimplePersonFilter> createContactGrid(
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryPersonGrid(
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}

private boolean nameContainsFilter(Person person, SimplePersonFilter filter) {
    return filter.test(person);
}

private void configurePersonGrid(FilterGrid<Person, SimplePersonFilter> grid) {
    grid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    grid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    grid.itemDisplayLabel("person");
}

private FilterGridTabSheet createTabSheet(
        FilterGrid<Person, SimplePersonFilter> personGrid,
        FilterGrid<Person, SimplePersonFilter> contactGrid,
        FilterGrid<Person, SimplePersonFilter> inMemoryPersonGrid) {
    
    var tabSheet = new FilterGridTabSheet();
    
    var filterTab = new FilterGridTab<>("Persons", personGrid);
    var filterTabContacts = new FilterGridTab<>("Contacts", contactGrid);
    var filterTabInMemoryPerson = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);
    
    tabSheet.addTab(filterTab);
    tabSheet.addTab(filterTabContacts);
    tabSheet.addTab(filterTabInMemoryPerson);
    
    return tabSheet;
}

private void addTabActions(FilterGridTabSheet tabSheet) {
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);
    
    var tabs = tabSheet.getTabs().toList();
    if (tabs.size() >= 3) {
        var personsTab = tabs.get(0);
        var contactsTab = tabs.get(1);
        var inMemoryTab = tabs.get(2);
        
        tabSheet.addFeatureAction(personsTab, featureAction);
        tabSheet.addFeatureAction(inMemoryTab, featureAction);
        tabSheet.addFeatureAction(personsTab, featureAction);
        
        tabSheet.addPrimaryAction(personsTab, primaryAction);
        tabSheet.addPrimaryAction(inMemoryTab, primaryAction);
        tabSheet.addPrimaryAction(personsTab, primaryAction);
    }
}