private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    var contactInMemoryConfiguration = createInMemoryConfiguration();

    var personGrid = createFilterGrid("Persons", lazyConfiguration, personDataBackend);
    var contactGrid = createFilterGrid("Contacts", lazyConfiguration, personDataBackend);
    var inMemoryPersonGrid = createInMemoryFilterGrid("In Memory Persons", contactInMemoryConfiguration);

    var tabSheet = createTabSheet(personGrid, contactGrid, inMemoryPersonGrid);

    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    return new PseudoDataBackend<>(examples, SimplePersonFilter::test);
}

private FilterGridConfigurations.LazyConfiguration<Person, SimplePersonFilter> createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    FetchCallback<Person, SimplePersonFilter> fetchCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.fetch(query.getOffset(), query.getLimit(), filter);
    };

    CountCallback<Person, SimplePersonFilter> countCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };

    return FilterGridConfigurations.lazy(fetchCallback, countCallback);
}

private FilterGridConfigurations.InMemoryConfiguration<Person, SimplePersonFilter> createInMemoryConfiguration() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = SimplePersonFilter::test;
    return FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm);
}

private FilterGrid<Person, SimplePersonFilter> createFilterGrid(String label,
        FilterGridConfigurations.LazyConfiguration<Person, SimplePersonFilter> configuration,
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    var grid = createGrid();
    var filterGrid = FilterGrid.create(
            Person.class,
            SimplePersonFilter.class,
            configuration.applyConfiguration(grid),
            SimplePersonFilter::new,
            SimplePersonFilter::new
    );

    filterGrid.addFilterUpdateListener(event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    filterGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    filterGrid.itemDisplayLabel("person");

    return filterGrid;
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryFilterGrid(String label,
        FilterGridConfigurations.InMemoryConfiguration<Person, SimplePersonFilter> configuration) {
    var grid = createGrid();
    return FilterGrid.create(
            Person.class,
            SimplePersonFilter.class,
            configuration.applyConfiguration(grid),
            SimplePersonFilter::new,
            SimplePersonFilter::new
    );
}

private Grid<Person> createGrid() {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    return grid;
}

private FilterGridTabSheet createTabSheet(FilterGrid<Person, SimplePersonFilter> personGrid,
        FilterGrid<Person, SimplePersonFilter> contactGrid,
        FilterGrid<Person, SimplePersonFilter> inMemoryPersonGrid) {
    var tabSheet = new FilterGridTabSheet();

    var filterTab = new FilterGridTab<>("Persons", personGrid);
    var filterTabContacts = new FilterGridTab<>("Contacts", contactGrid);
    var filterTabInMemoryPerson = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);

    tabSheet.addTab(filterTab);
    tabSheet.addTab(filterTabContacts);
    tabSheet.addTab(filterTabInMemoryPerson);

    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> log.info("primary action for tab: " + tab);

    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);

    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);

    return tabSheet;
}