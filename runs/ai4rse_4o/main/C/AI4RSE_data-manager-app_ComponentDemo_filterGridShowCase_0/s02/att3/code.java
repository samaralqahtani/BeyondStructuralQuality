private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    var inMemoryConfiguration = createInMemoryConfiguration();

    var personGrid = createFilterGrid(lazyConfiguration, "Persons");
    var contactGrid = createFilterGrid(lazyConfiguration, "Contacts");
    var inMemoryPersonGrid = createFilterGrid(inMemoryConfiguration, "In Memory Persons");

    var tabSheet = createTabSheet(
        new FilterGridTab<>("Persons", personGrid),
        new FilterGridTab<>("Contacts", contactGrid),
        new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid)
    );

    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    return new PseudoDataBackend<>(examples, SimplePersonFilter::test);
}

private <T extends FilterGridConfigurations.Configuration<Person, SimplePersonFilter>> T createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    FetchCallback<Person, SimplePersonFilter> fetchCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.fetch(query.getOffset(), query.getLimit(), filter);
    };

    CountCallback<Person, SimplePersonFilter> countCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };

    return (T) FilterGridConfigurations.lazy(fetchCallback, countCallback);
}

private <T extends FilterGridConfigurations.Configuration<Person, SimplePersonFilter>> T createInMemoryConfiguration() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = SimplePersonFilter::test;
    return (T) FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm);
}

private FilterGrid<Person, SimplePersonFilter> createFilterGrid(
        FilterGridConfigurations.Configuration<Person, SimplePersonFilter> configuration, String label) {
    var grid = createGrid();
    var filterGrid = FilterGrid.create(
            Person.class,
            SimplePersonFilter.class,
            configuration.applyConfiguration(grid),
            SimplePersonFilter::new,
            SimplePersonFilter::new
    );

    configureFilterGrid(filterGrid, label);
    return filterGrid;
}

private void configureFilterGrid(FilterGrid<Person, SimplePersonFilter> filterGrid, String label) {
    filterGrid.addFilterUpdateListener(event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    filterGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    filterGrid.itemDisplayLabel(label.toLowerCase());
}

private Grid<Person> createGrid() {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    return grid;
}

private FilterGridTabSheet createTabSheet(FilterGridTab<Person>... tabs) {
    var tabSheet = new FilterGridTabSheet();

    for (FilterGridTab<Person> tab : tabs) {
        tabSheet.addTab(tab);
        addTabActions(tabSheet, tab);
    }

    return tabSheet;
}

private void addTabActions(FilterGridTabSheet tabSheet, FilterGridTab<Person> tab) {
    TabAction<FilterGridTab<Person>, Person> featureAction = t -> log.info("feature for tab: " + t);
    TabAction<FilterGridTab<Person>, Person> primaryAction = t -> log.info("primary action for tab: " + t);

    tabSheet.addFeatureAction(tab, featureAction);
    tabSheet.addPrimaryAction(tab, primaryAction);
}