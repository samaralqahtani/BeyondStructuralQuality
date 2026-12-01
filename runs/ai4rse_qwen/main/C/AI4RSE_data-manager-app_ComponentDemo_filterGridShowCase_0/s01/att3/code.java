private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    
    var personGrid = createConfiguredGrid(lazyConfiguration, true);
    var contactGrid = createConfiguredGrid(lazyConfiguration, false);
    var inMemoryPersonGrid = createInMemoryGrid();
    
    var filterTab = new FilterGridTab<>("Persons", personGrid);
    var filterTabContacts = new FilterGridTab<>("Contacts", contactGrid);
    var filterTabInMemoryPerson = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);
    
    var tabSheet = configureTabSheet(filterTab, filterTabContacts, filterTabInMemoryPerson);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);
    
    return new PseudoDataBackend<>(examples, personFilter -> (personFilter::test));
}

private FilterGridConfigurations.LazyConfiguration<Person, SimplePersonFilter> createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    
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

    return FilterGridConfigurations.lazy(contactFetchCallback, contactCountCallback);
}

private FilterGrid<Person, SimplePersonFilter> createConfiguredGrid(
        FilterGridConfigurations.LazyConfiguration<Person, SimplePersonFilter> configuration, 
        boolean isPrimary) {
    
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");

    var filterGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );

    if (isPrimary) {
        filterGrid.addFilterUpdateListener(
            event -> log.info("Changed filter to " + event.getUpdatedFilter()));
        filterGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
        filterGrid.itemDisplayLabel("person");
    }
    
    return filterGrid;
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryGrid() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);
        
    var contactInMemoryConfiguration = FilterGridConfigurations.inMemory(
        examples,
        nameContainsFilterTerm
    );
    
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");

    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        contactInMemoryConfiguration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}

private FilterGridTabSheet configureTabSheet(FilterGridTab<Person> filterTab,
                                           FilterGridTab<Person> filterTabContacts,
                                           FilterGridTab<Person> filterTabInMemoryPerson) {
    var tabSheet = new FilterGridTabSheet();
    tabSheet.addTab(filterTab);
    tabSheet.addTab(filterTabContacts);
    tabSheet.addTab(filterTabInMemoryPerson);
    
    TabAction<FilterGridTab<Person>, Person> featureAction = 
        tab -> log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = 
        tab -> log.info("primary action for tab: " + tab);

    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);

    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);
    
    return tabSheet;
}